package org.syncloud.mood.gl

import android.opengl.EGLExt
import android.opengl.GLSurfaceView
import javax.microedition.khronos.egl.EGL10
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.egl.EGLDisplay

class MsaaConfigChooser(private val samples: Int = DEFAULT_SAMPLES) : GLSurfaceView.EGLConfigChooser {

    override fun chooseConfig(egl: EGL10, display: EGLDisplay): EGLConfig =
        choose(egl, display, samples) ?: choose(egl, display, 0) ?: throw IllegalStateException("No OpenGL ES 3 config available")

    private fun choose(egl: EGL10, display: EGLDisplay, sampleCount: Int): EGLConfig? {
        val base = intArrayOf(
            EGL10.EGL_RED_SIZE, 8,
            EGL10.EGL_GREEN_SIZE, 8,
            EGL10.EGL_BLUE_SIZE, 8,
            EGL10.EGL_DEPTH_SIZE, 16,
            EGL10.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR,
        )
        val multisample = if (sampleCount > 0) intArrayOf(EGL10.EGL_SAMPLE_BUFFERS, 1, EGL10.EGL_SAMPLES, sampleCount) else IntArray(0)
        val attributes = base + multisample + intArrayOf(EGL10.EGL_NONE)
        val count = IntArray(1)
        if (!egl.eglChooseConfig(display, attributes, null, 0, count) || count[0] <= 0) return null
        val configs = arrayOfNulls<EGLConfig>(count[0])
        if (!egl.eglChooseConfig(display, attributes, configs, count[0], count)) return null
        return configs.filterNotNull().firstOrNull { config ->
            value(egl, display, config, EGL10.EGL_RED_SIZE) == 8 &&
                value(egl, display, config, EGL10.EGL_GREEN_SIZE) == 8 &&
                value(egl, display, config, EGL10.EGL_BLUE_SIZE) == 8
        } ?: configs.filterNotNull().firstOrNull()
    }

    private fun value(egl: EGL10, display: EGLDisplay, config: EGLConfig, attribute: Int): Int {
        val result = IntArray(1)
        return if (egl.eglGetConfigAttrib(display, config, attribute, result)) result[0] else 0
    }

    private companion object {
        const val DEFAULT_SAMPLES = 4
    }
}
