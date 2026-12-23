package org.syncloud.mood.cube

object SurfaceDecor {

    fun mark(surface: FaceSurface, choice: FaceChoice?): PlatePoint? = choice?.takeIf { it.face == surface.face }?.point

    fun ripple(surface: FaceSurface, ripple: FaceRipple?): FaceRipple? = ripple?.takeIf { it.face == surface.face }

    fun marks(surfaces: List<FaceSurface>, choice: FaceChoice?): List<PlatePoint?> = surfaces.map { mark(it, choice) }
}
