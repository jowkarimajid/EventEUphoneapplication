package online.eventeu.app.data.outbox

import android.util.Log
import androidx.room.withTransaction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import online.eventeu.app.data.api.ApiException
import online.eventeu.app.data.api.ApiJson
import online.eventeu.app.data.api.ListingDto
import online.eventeu.app.data.api.ListingInputDto
import online.eventeu.app.data.api.UploadedImageDto
import online.eventeu.app.data.bestEffort
import online.eventeu.app.data.db.AppDatabase
import online.eventeu.app.data.db.OutboxEntity
import online.eventeu.app.data.log.ErrorCode
import online.eventeu.app.data.log.withCode
import java.io.File
import java.util.UUID

/** The part of the API the outbox needs (lets tests supply a fake server). */
interface OutboxRemote {
    suspend fun uploadImage(bytes: ByteArray): UploadedImageDto
    /** Creates the listing once: repeating the call with the same [key] returns the same listing. */
    suspend fun create(input: ListingInputDto, key: String): ListingDto
    suspend fun update(id: String, input: ListingInputDto): ListingDto
}

/** A listing as the person finished it, before the server has seen it. */
data class OutgoingListing(
    val input: ListingInputDto,
    /** The published listing this changes; null for a new one. */
    val listingId: String?,
    val imageFile: File?,
    val countryName: String,
    val cityName: String,
    val categoryName: String,
)

sealed interface SendResult {
    data class Sent(val listing: ListingDto) : SendResult
    /** Still on the phone: no connection, or the server is busy or wants a new sign-in. */
    data object Waiting : SendResult
    data class Rejected(val message: String, val fields: Map<String, String>) : SendResult
}

/**
 * Listings people publish or edit are stored on the phone first and sent to the server afterwards,
 * so nothing is lost without a connection. The server stays the judge: what it refuses is kept
 * with its answer until the person corrects or removes it.
 */
class OutboxRepository(
    private val db: AppDatabase,
    private val remote: OutboxRemote,
    /** Where pictures wait for their listing; only this class deletes files in it. */
    private val imageDir: File,
    private val currentUser: () -> String?,
    private val onSent: suspend (ListingDto) -> Unit,
    /** Logs why sending failed and returns the code; the first argument is what failed. */
    private val report: (ErrorCode, Exception) -> ErrorCode? = { _, _ -> null },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val dao = db.outbox()
    /** Sending and editing exclude each other, so an entry never changes while it is on its way. */
    private val lock = Mutex()
    /** What became of entries sent since the app started, for a form that was open meanwhile. */
    private val sentAs = HashMap<String, String>()

    fun observe(userId: String): Flow<List<OutboxEntity>> = dao.observe(userId)

    /** The entry with this ID, or the waiting change of the published listing with this ID. */
    suspend fun find(id: String): OutboxEntity? = dao.byId(id) ?: dao.byListing(id)

    suspend fun storeImage(bytes: ByteArray): File = withContext(Dispatchers.IO) {
        imageDir.mkdirs()
        File(imageDir, "${UUID.randomUUID()}.jpg").apply { writeBytes(bytes) }
    }

    suspend fun discardImage(file: File) = lock.withLock {
        if (dao.all().none { it.imagePath == file.path }) withContext(Dispatchers.IO) { file.delete() }
    }

    /** Removes pictures of forms that were never finished. Only safe before any form is open. */
    suspend fun deleteUnusedImages() = lock.withLock {
        val used = dao.all().mapNotNull { it.imagePath }.toSet()
        withContext(Dispatchers.IO) { imageDir.listFiles().orEmpty().filter { it.path !in used }.forEach { it.delete() } }
    }

    /** Stores [listing] on the phone, in place of the entry [replaces] if given. Returns the entry's ID. */
    suspend fun put(userId: String, listing: OutgoingListing, replaces: String? = null): String = lock.withLock {
        val previous = replaces?.let { dao.byId(it) }
        // The entry was sent while its form was open: this is now a change of the published listing.
        val listingId = listing.listingId ?: replaces?.takeIf { previous == null }?.let(sentAs::get)
        val entry = OutboxEntity(
            id = previous?.id ?: UUID.randomUUID().toString(),
            userId = userId,
            listingId = listingId,
            inputJson = ApiJson.encodeToString(ListingInputDto.serializer(), listing.input),
            imagePath = listing.imageFile?.path,
            countryName = listing.countryName,
            cityName = listing.cityName,
            categoryName = listing.categoryName,
            rejection = null,
            rejectedFields = null,
            attempted = previous?.attempted == true,
            createdAt = previous?.createdAt ?: clock(),
        )
        db.withTransaction {
            if (listingId != null) dao.deleteByListing(userId, listingId)
            dao.put(entry)
        }
        previous?.imagePath?.takeIf { it != entry.imagePath }?.let(::deleteFile)
        entry.id
    }

    suspend fun remove(id: String) = lock.withLock {
        val entry = dao.byId(id) ?: return@withLock
        dao.delete(id)
        entry.imagePath?.let(::deleteFile)
    }

    suspend fun removeAll(userId: String) = lock.withLock {
        dao.all().filter { it.userId == userId }.forEach { entry ->
            dao.delete(entry.id)
            entry.imagePath?.let(::deleteFile)
        }
    }

    /** Sends one entry now. */
    suspend fun send(id: String): SendResult = lock.withLock {
        val entry = dao.byId(id) ?: return@withLock SendResult.Waiting
        sendLocked(entry)
    }

    /** Sends everything the signed-in person has waiting. Returns false when some of it must wait longer. */
    suspend fun sendAll(): Boolean {
        val user = currentUser() ?: return true
        for (entry in dao.waiting(user)) {
            // Only a connection problem stops the rest; a refused listing does not hold up the others.
            if (send(entry.id) == SendResult.Waiting && dao.byId(entry.id) != null) return false
        }
        return true
    }

    private suspend fun sendLocked(entry: OutboxEntity): SendResult {
        // Never publish under another account than the one the listing was written with.
        if (currentUser() != entry.userId) return SendResult.Waiting
        var step = ErrorCode.LISTING_NOT_SAVED
        return try {
            val input = ApiJson.decodeFromString(ListingInputDto.serializer(), entry.inputJson)
            val image = entry.imagePath?.let(::File)?.let { file ->
                step = ErrorCode.STORED_PICTURE_LOST
                val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                step = ErrorCode.PICTURE_NOT_SENT
                remote.uploadImage(bytes)
            }
            step = ErrorCode.LISTING_REFUSED
            val complete = if (image == null) input else input.copy(imageId = image.id)
            val saved = if (entry.listingId != null) remote.update(entry.listingId, complete) else create(entry, complete)
            step = ErrorCode.LISTING_NOT_SAVED
            dao.delete(entry.id)
            sentAs[entry.id] = saved.id
            entry.imagePath?.let(::deleteFile)
            bestEffort({
                Log.w(TAG, "Sent, but the local copy was not updated", it)
                report(ErrorCode.LOCAL_COPY, it)
            }) { onSent(saved) }
            SendResult.Sent(saved)
        } catch (e: ApiException) {
            val code = report(step, e)
            // 401: the session ended; the entry waits for the next sign-in.
            if (e.isNetwork || e.status >= 500 || e.status in setOf(401, 408, 429)) SendResult.Waiting
            else reject(entry, e.message.withCode(code), e.fields)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Could not send a stored listing", e)
            reject(entry, (e.message ?: e.javaClass.simpleName).withCode(report(step, e)), emptyMap())
        }
    }

    private suspend fun create(entry: OutboxEntity, input: ListingInputDto): ListingDto {
        if (!entry.attempted) {
            dao.put(entry.copy(attempted = true))
            return remote.create(input, key = entry.id)
        }
        // An earlier attempt may have arrived although its answer did not. The server then returns
        // that listing, which can be older than what the person has written since.
        val saved = remote.create(input, key = entry.id)
        val hasNewImage = input.imageId != null && saved.image?.id != input.imageId
        return remote.update(
            saved.id,
            input.copy(
                imageId = input.imageId.takeIf { hasNewImage },
                removeImage = if (input.imageId == null && saved.image != null) true else null,
            ),
        )
    }

    private suspend fun reject(entry: OutboxEntity, message: String, fields: Map<String, String>): SendResult {
        dao.put(entry.copy(rejection = message, rejectedFields = ApiJson.encodeToString(FIELDS, fields)))
        return SendResult.Rejected(message, fields)
    }

    private fun deleteFile(path: String) {
        File(path).delete()
    }

    private companion object {
        const val TAG = "Outbox"
        val FIELDS = MapSerializer(String.serializer(), String.serializer())
    }
}

/** The entry in the shape of a published listing, for the form and My Listings. */
fun OutboxEntity.toListing(): ListingDto {
    val input = ApiJson.parseToJsonElement(inputJson).jsonObject
    val shown = buildJsonObject {
        input.forEach { (key, value) -> put(key, value) }
        put("id", listingId ?: id)
        put("country_name", countryName)
        put("city_name", cityName)
        put("category_name", categoryName)
        imagePath?.let { path ->
            put("image", buildJsonObject {
                put("id", "")
                put("url", File(path).toURI().toString())
                input["image_alt_text"]?.let { put("alt_text", it) }
                input["image_caption"]?.let { put("caption", it) }
            })
        }
    }
    return ApiJson.decodeFromJsonElement(ListingDto.serializer(), JsonObject(shown))
}
