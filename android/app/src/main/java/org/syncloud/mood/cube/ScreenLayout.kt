package org.syncloud.mood.cube

data class ScreenLayout(
    val mapTop: Float,
    val statusTop: Float,
    val areaTop: Float,
    val areaBottom: Float,
    val cube: CubeLayout,
) {
    companion object {
        fun compute(
            width: Float,
            height: Float,
            safeTop: Float,
            safeBottom: Float,
            mapHeight: Float,
            statusHeight: Float,
            stripHeight: Float,
            margin: Float,
        ): ScreenLayout {
            val mapTop = safeTop + margin / 2f
            val statusTop = if (mapHeight > 0f) mapTop + mapHeight + margin / 2f else mapTop
            val areaTop = statusTop + statusHeight + margin / 2f
            val reserved = safeBottom + stripHeight + margin
            return ScreenLayout(
                mapTop = mapTop,
                statusTop = statusTop,
                areaTop = areaTop,
                areaBottom = height - reserved,
                cube = CubeLayout.fit(width, height, margin, areaTop, reserved),
            )
        }
    }
}
