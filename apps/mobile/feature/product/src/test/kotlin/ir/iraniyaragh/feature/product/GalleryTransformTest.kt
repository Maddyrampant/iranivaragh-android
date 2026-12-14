package ir.iraniyaragh.feature.product

import org.junit.Assert.assertEquals
import org.junit.Test

class GalleryTransformTest {
    @Test fun `range and pan bounds are limited and neutral state cannot pan`() {
        assertEquals(1f, galleryZoom(0.25f), 0f)
        assertEquals(4f, galleryZoom(8f), 0f)
        assertEquals(1f, galleryZoom(Float.NaN), 0f)
        assertEquals(0f, galleryPanLimit(400, 1f), 0f)
        assertEquals(200f, galleryPanLimit(400, 2f), 0f)
        assertEquals(0f, galleryPanLimit(-1, 2f), 0f)
    }
}
