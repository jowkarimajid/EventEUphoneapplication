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

    // A pixel grid stands in for the bitmap: grid[row][col], rows top to bottom.
    private fun rotateClockwise(g: List<List<Int>>, degrees: Int): List<List<Int>> {
        var out = g
        repeat((degrees / 90) % 4) {
            val h = out.size
            val w = out[0].size
            val src = out
            out = List(w) { r -> List(h) { c -> src[h - 1 - c][r] } }
        }
        return out
    }

    private fun mirror(g: List<List<Int>>) = g.map { it.reversed() }

    private fun apply(fix: ImagePreparer.OrientationFix, g: List<List<Int>>) =
        rotateClockwise(g, fix.degrees).let { if (fix.mirror) mirror(it) else it }

    @Test
    fun `every EXIF orientation produces the upright image`() {
        // Upright picture, 2 rows x 3 columns, every pixel distinct.
        val upright = listOf(listOf(1, 2, 3), listOf(4, 5, 6))
        val h = upright.size
        val w = upright[0].size
        // How a camera stores the upright picture for each EXIF value (inverse of the EXIF display rule).
        val stored = mapOf(
            1 to upright,
            2 to mirror(upright),
            3 to rotateClockwise(upright, 180),
            4 to upright.reversed(),
            5 to List(w) { r -> List(h) { c -> upright[c][r] } }, // transpose
            6 to rotateClockwise(upright, 270),
            7 to List(w) { r -> List(h) { c -> upright[h - 1 - c][w - 1 - r] } }, // transverse
            8 to rotateClockwise(upright, 90),
        )
        for ((orientation, image) in stored) {
            assertEquals("orientation $orientation", upright, apply(ImagePreparer.orientationFix(orientation), image))
        }
    }

    @Test
    fun `unknown orientation leaves the image alone`() {
        assertEquals(ImagePreparer.OrientationFix(0, false), ImagePreparer.orientationFix(0))
        assertEquals(ImagePreparer.OrientationFix(0, false), ImagePreparer.orientationFix(99))
    }
}
