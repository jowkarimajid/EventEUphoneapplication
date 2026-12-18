package online.eventeu.app.data.db

import online.eventeu.app.data.api.ListingDto
import org.junit.Assert.assertEquals
import org.junit.Test

class StructuredAddressMappingTest {
    @Test
    fun `structured venue address fields survive API to Room mapping`() {
        val listing = ListingDto(
            id = "listing-1",
            listingType = "event",
            categoryId = "music",
            title = "Live music",
            countryCode = "CY",
            regionName = "Nicosia",
            districtName = "Strovolos",
            neighborhood = "Agios Dimitrios",
            streetName = "Makariou",
            streetType = "Avenue",
            streetNumber = "12",
            buildingName = "Event Tower",
            blockName = "Block A",
            entrance = "North entrance",
            floorNumber = "2",
            unitNumber = "Suite 4",
            postalCode = "2018",
            poBox = "P.O. Box 123",
            landmark = "Town Hall",
            landmarkDetails = "Opposite the main entrance",
            directions = "Walk past the fountain",
            accessInstructions = "Use the side gate",
            addressNotes = "Call the organiser on arrival",
            formattedAddress = "12 Makariou Avenue, Nicosia, Cyprus",
            addressLanguage = "en",
            plusCode = "8F8M+2X",
            what3wordsAddress = "filled.count.soap",
        )

        val entity = listing.toEntity(synced = true, now = 123L) { it }

        assertEquals(
            listOf(
                "Nicosia", "Strovolos", "Agios Dimitrios", "Makariou", "Avenue", "12",
                "Event Tower", "Block A", "North entrance", "2", "Suite 4", "2018",
                "P.O. Box 123", "Town Hall", "Opposite the main entrance",
                "Walk past the fountain", "Use the side gate", "Call the organiser on arrival",
                "12 Makariou Avenue, Nicosia, Cyprus", "en", "8F8M+2X", "filled.count.soap",
            ),
            listOf(
                entity.regionName, entity.districtName, entity.neighborhood, entity.streetName,
                entity.streetType, entity.streetNumber, entity.buildingName, entity.blockName,
                entity.entrance, entity.floorNumber, entity.unitNumber, entity.postalCode,
                entity.poBox, entity.landmark, entity.landmarkDetails, entity.directions,
                entity.accessInstructions, entity.addressNotes, entity.formattedAddress,
                entity.addressLanguage, entity.plusCode, entity.what3wordsAddress,
            ),
        )
    }
}
