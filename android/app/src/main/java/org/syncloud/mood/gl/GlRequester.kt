package org.syncloud.mood.gl

import android.opengl.GLSurfaceView

class GlRequester {

    private var view: GLSurfaceView? = null

    fun attach(next: GLSurfaceView) {
        view = next
    }

    fun detach(old: GLSurfaceView) {
        if (view === old) view = null
    }

    fun request() {
        view?.requestRender()
    }

    fun resume() {
        view?.onResume()
    }

    fun pause() {
        view?.onPause()
    }
}
