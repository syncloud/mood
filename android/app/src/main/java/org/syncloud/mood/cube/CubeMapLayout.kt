package org.syncloud.mood.cube

data class CubeMapLayout(
    val size: Int,
    val cell: Float,
    val gap: Float,
    val rowHeader: Float,
    val columnHeader: Float,
    val headerGap: Float,
) {
    val grid: Float
        get() = size * cell + (size - 1) * gap

    val width: Float
        get() = rowHeader + headerGap + grid

    val height: Float
        get() = columnHeader + headerGap + grid

    val gridLeft: Float
        get() = rowHeader + headerGap

    val gridTop: Float
        get() = columnHeader + headerGap

    fun cell(column: Float, row: Float): MapRect =
        MapRect(gridLeft + column * (cell + gap), gridTop + row * (cell + gap), cell, cell)

    fun marker(column: Int, row: Int, point: PlatePoint): MapPoint {
        val rect = cell(column.toFloat(), row.toFloat())
        return MapPoint(rect.left + point.u.coerceIn(0f, 1f) * rect.width, rect.bottom - point.v.coerceIn(0f, 1f) * rect.height)
    }

    fun columnHeader(column: Int): MapRect =
        MapRect(gridLeft + column * (cell + gap), 0f, cell, columnHeader)

    fun rowHeader(row: Int): MapRect =
        MapRect(0f, gridTop + row * (cell + gap), rowHeader, cell)
}
