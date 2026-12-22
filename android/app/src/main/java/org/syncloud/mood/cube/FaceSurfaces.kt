package org.syncloud.mood.cube

object FaceSurfaces {

    fun of(carousel: Carousel, face: FaceAxes): List<FaceSurface> =
        BoxFace.entries.zip(FaceHues.faces(carousel, face)).map { (box, shown) ->
            FaceSurface(
                box = box,
                face = shown,
                hue = PairHue.of(shown),
                labels = SideLabels.of(carousel.dimension(shown.xKey), carousel.dimension(shown.yKey)),
            )
        }

    fun labelled(surfaces: List<FaceSurface>): List<FaceSurface> =
        surfaces.filter { it.box != BoxFace.BACK }.sortedBy { if (it.box == BoxFace.FRONT) 0 else 1 }
}
