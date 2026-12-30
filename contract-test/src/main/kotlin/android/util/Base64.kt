package android.util

/** JVM stand-in for android.util.Base64 (only what Session.kt uses). */
object Base64 {
    const val NO_WRAP = 2
    fun encode(input: ByteArray, @Suppress("UNUSED_PARAMETER") flags: Int): ByteArray = java.util.Base64.getEncoder().encode(input)
    fun decode(input: ByteArray, @Suppress("UNUSED_PARAMETER") flags: Int): ByteArray = java.util.Base64.getDecoder().decode(input)
}
