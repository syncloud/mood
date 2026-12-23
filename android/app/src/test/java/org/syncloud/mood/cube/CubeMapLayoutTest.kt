package org.syncloud.mood.cube

import org.junit.Assert.assertEquals
import org.junit.Test

class CubeMapLayoutTest {

    private val layout = CubeMapLayout(size = 7, cell = 40f, gap = 8f, rowHeader = 150f, columnHeader = 150f, headerGap = 16f)

    @Test
    fun sizesAddUp() {
        assertEquals(7 * 40f + 6 * 8f, layout.grid, 0f)
        assertEquals(150f + 16f + 328f, layout.width, 0f)
        assertEquals(150f + 16f + 328f, layout.height, 0f)
    }

    @Test
    fun cellsStepByCellAndGap() {
        assertEquals(MapRect(166f, 166f, 40f, 40f), layout.cell(0f, 0f))
        assertEquals(MapRect(166f + 3 * 48f, 166f + 48f, 40f, 40f), layout.cell(3f, 1f))
        assertEquals(166f + 7 * 48f, layout.cell(7f, 0f).left, 0f)
    }

    @Test
    fun selectionSitsAtTheChosenSpotInsideItsCell() {
        val cell = layout.cell(3f, 1f)

        assertEquals(MapPoint(cell.left, cell.bottom), layout.marker(3, 1, PlatePoint(0f, 0f)))
        assertEquals(MapPoint(cell.right, cell.top), layout.marker(3, 1, PlatePoint(1f, 1f)))
        assertEquals(MapPoint(cell.left + 0.25f * 40f, cell.bottom - 0.75f * 40f), layout.marker(3, 1, PlatePoint(0.25f, 0.75f)))
        assertEquals(MapPoint(cell.right, cell.bottom), layout.marker(3, 1, PlatePoint(2f, -1f)))
    }

    @Test
    fun headersLineUpWithTheirColumnsAndRows() {
        assertEquals(layout.cell(2f, 0f).centreX, layout.columnHeader(2).centreX, 0f)
        assertEquals(0f, layout.columnHeader(2).top, 0f)
        assertEquals(layout.cell(0f, 4f).centreY, layout.rowHeader(4).centreY, 0f)
        assertEquals(150f, layout.rowHeader(4).right, 0f)
    }
}
