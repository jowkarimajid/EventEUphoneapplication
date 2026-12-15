package online.eventeu.app.data.image

import org.junit.Assert.assertEquals
import org.junit.Test

class ImagePreparerTest {
    @Test
    fun `large photos are scaled to 1600 px on the longest side`() {
        assertEquals(1600 to 1200, ImagePreparer.scaledSize(4000, 3000, 1600))
        assertEquals(900 to 1600, ImagePreparer.scaledSize(2700, 4800, 1600))
    }

    @Test
    fun `small images are never upscaled`() {
        assertEquals(800 to 600, ImagePreparer.scaledSize(800, 600, 1600))
    }

    @Test
    fun `subsampling keeps at least the target size`() {
        assertEquals(2, ImagePreparer.sampleSize(4000, 3000, 1600))
        assertEquals(1, ImagePreparer.sampleSize(3000, 2000, 1600))
        assertEquals(4, ImagePreparer.sampleSize(8000, 6000, 1600))
    }
}
