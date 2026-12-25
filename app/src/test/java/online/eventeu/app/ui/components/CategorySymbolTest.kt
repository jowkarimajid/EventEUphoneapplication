package online.eventeu.app.ui.components

import online.eventeu.app.data.api.CategoryDto
import org.junit.Assert.assertEquals
import org.junit.Test

class CategorySymbolTest {
    @Test
    fun `symbols follow the backend's category IDs`() {
        assertEquals("♫", CategoryDto("music_concerts", "music-concerts", "Music & Concerts").symbol())
        assertEquals("S", CategoryDto("sports_competitions", "sports-competitions", "Sports").symbol())
    }
}
