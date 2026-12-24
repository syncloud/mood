package org.syncloud.mood.ui.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class CubePaletteTest {

    @Test
    fun panelHidesWhatIsDrawnBehindIt() {
        assertEquals(1f, CubePalette.panel.alpha, 0f)
    }

    @Test
    fun panelIsTheSurfaceColourMadeOpaque() {
        assertEquals(CubePalette.surface.copy(alpha = 1f), CubePalette.panel)
    }
}
