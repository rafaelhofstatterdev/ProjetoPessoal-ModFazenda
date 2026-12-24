package dev.rafaelhofstatter.passatempos

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class PreviewCameraTest {
    @Test
    fun manualMotionPausesUntilResumed() {
        val camera = PreviewCamera()
        assertTrue(camera.running)
        camera.drag(20.0, 8.0)
        assertFalse(camera.running)
        val paused = camera.angle()
        assertEquals(25f, camera.pitch)
        camera.drag(-10.0, 999.0)
        assertEquals(paused - 6f, camera.angle(), 0.001f)
        assertEquals(85f, camera.pitch)
        camera.toggle()
        assertTrue(camera.running)
        camera.scroll(2.0)
        assertFalse(camera.running)
        assertTrue(camera.zoom > 1)
    }

    @Test
    fun resetRestoresFramingAndKeepsManualMode() {
        val camera = PreviewCamera()
        camera.scroll(99.0)
        assertEquals(3f, camera.zoom)
        camera.scroll(-999.0)
        assertEquals(0.5f, camera.zoom)
        camera.drag(300.0,-900.0)
        assertEquals(-80f, camera.pitch)
        camera.reset()
        assertEquals(26f, camera.angle())
        assertEquals(21f, camera.pitch)
        assertEquals(1f, camera.zoom)
        assertFalse(camera.running)
    }
}
