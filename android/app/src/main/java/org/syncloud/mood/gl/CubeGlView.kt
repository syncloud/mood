package org.syncloud.mood.gl

import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.syncloud.mood.cube.CubeFrameSource
import org.syncloud.mood.engine.log.EngineLog

@Composable
fun CubeGlView(source: CubeFrameSource, requester: GlRequester, log: EngineLog, modifier: Modifier = Modifier) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    AndroidView(
        factory = { context ->
            GLSurfaceView(context).apply {
                setEGLContextClientVersion(3)
                setEGLConfigChooser(MsaaConfigChooser())
                preserveEGLContextOnPause = true
                setRenderer(CubeRenderer(source, log))
                renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
                requester.attach(this)
            }
        },
        modifier = modifier,
        onRelease = { requester.detach(it) },
    )
    DisposableEffect(lifecycle, requester) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> requester.resume()
                Lifecycle.Event.ON_PAUSE -> requester.pause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
}
