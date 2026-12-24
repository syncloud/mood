package org.syncloud.mood.cube

object FaceHues {

    fun faces(carousel: Carousel, face: FaceAxes): List<FaceAxes> = BoxFace.entries.map { box ->
        when (box) {
            BoxFace.FRONT -> face
            BoxFace.BACK -> carousel.turn(carousel.turn(face, DragAxis.HORIZONTAL, 1), DragAxis.HORIZONTAL, 1)
            BoxFace.LEFT -> carousel.turn(face, DragAxis.HORIZONTAL, 1)
            BoxFace.RIGHT -> carousel.turn(face, DragAxis.HORIZONTAL, -1)
            BoxFace.TOP -> carousel.turn(face, DragAxis.VERTICAL, 1)
            BoxFace.BOTTOM -> carousel.turn(face, DragAxis.VERTICAL, -1)
        }
    }

    fun of(carousel: Carousel, face: FaceAxes): List<Float> = faces(carousel, face).map { PairHue.of(it) }
}
