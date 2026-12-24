package org.syncloud.mood.cube

import java.util.concurrent.atomic.AtomicReference

class CubeFrameSource {

    private val frame = AtomicReference<CubeFrame?>(null)

    fun publish(next: CubeFrame) {
        frame.set(next)
    }

    fun latest(): CubeFrame? = frame.get()
}
