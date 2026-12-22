package org.syncloud.mood.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.os.SystemClock
import org.syncloud.mood.cube.BoxFace
import org.syncloud.mood.cube.CubeCamera
import org.syncloud.mood.cube.CubeFrameSource
import org.syncloud.mood.cube.FaceSurfaces
import org.syncloud.mood.cube.GlMatrices
import org.syncloud.mood.cube.LabelLayout
import org.syncloud.mood.cube.MeshData
import org.syncloud.mood.cube.RoundedBoxMesh
import org.syncloud.mood.cube.SurfaceDecor
import org.syncloud.mood.engine.log.EngineLog
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class CubeRenderer(private val source: CubeFrameSource, private val log: EngineLog) : GLSurfaceView.Renderer {

    private val startMillis = SystemClock.elapsedRealtime()
    private val view = GlMatrices.view(CubeCamera.DEFAULT_DISTANCE)
    private var width = 1
    private var height = 1
    private var background: ShaderProgram? = null
    private var cube: ShaderProgram? = null
    private var emptyVao = 0
    private var cubeVao = 0
    private var indicesPerFace = 0
    private var labels: LabelTextures? = null

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        background = ShaderProgram.create(CubeShaders.FULLSCREEN_VERTEX, CubeShaders.BACKGROUND_FRAGMENT, log)
        cube = ShaderProgram.create(CubeShaders.CUBE_VERTEX, CubeShaders.CUBE_FRAGMENT, log)
        val arrays = IntArray(2)
        GLES30.glGenVertexArrays(2, arrays, 0)
        emptyVao = arrays[0]
        cubeVao = arrays[1]
        upload(RoundedBoxMesh().build())
        labels?.forget()
        labels = LabelTextures(maxAnisotropy())
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width.coerceAtLeast(1)
        this.height = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, this.width, this.height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val time = ((SystemClock.elapsedRealtime() - startMillis) % TIME_WRAP_MILLIS) / 1000f
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glClearColor(0f, 0f, 0f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        background?.let { program ->
            program.use()
            GLES30.glUniform2f(program.uniform("uResolution"), width.toFloat(), height.toFloat())
            GLES30.glUniform1f(program.uniform("uTime"), time)
            GLES30.glBindVertexArray(emptyVao)
            GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 3)
        }
        val frame = source.latest() ?: return
        val program = cube ?: return
        if (frame.layout.half <= 0f) return
        val textures = labels
        val size = LabelLayout.textureSize(frame.layout)
        val textPx = frame.textPx * size / (2f * frame.layout.half)
        if (textures != null) textures.prepare(FaceSurfaces.labelled(frame.surfaces).map { textures.key(it, size, textPx) })
        program.use()
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glFrontFace(GLES30.GL_CCW)
        GLES30.glUniformMatrix4fv(
            program.uniform("uProjection"),
            1,
            false,
            GlMatrices.projection(frame.layout, width.toFloat(), height.toFloat(), CubeCamera.DEFAULT_DISTANCE),
            0,
        )
        GLES30.glUniformMatrix4fv(program.uniform("uView"), 1, false, view, 0)
        GLES30.glUniformMatrix4fv(program.uniform("uModel"), 1, false, GlMatrices.model(frame.axis, frame.angle), 0)
        GLES30.glUniform1f(program.uniform("uTime"), time)
        GLES30.glUniform1f(program.uniform("uUvPerDp"), frame.dpPx / (2f * frame.layout.half))
        GLES30.glUniform1i(program.uniform("uLabel"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindVertexArray(cubeVao)
        frame.surfaces.forEach { surface ->
            val texture = if (surface.box == BoxFace.BACK || textures == null) null else textures.texture(textures.key(surface, size, textPx))
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture ?: 0)
            GLES30.glUniform1f(program.uniform("uHasLabel"), if (texture != null) 1f else 0f)
            GLES30.glUniform1f(program.uniform("uHue"), surface.hue)
            val mark = SurfaceDecor.mark(surface, frame.choice)
            GLES30.glUniform4f(program.uniform("uMark"), mark?.u ?: 0f, mark?.v ?: 0f, if (mark != null) 1f else 0f, if (frame.loading) 1f else 0f)
            val ripple = SurfaceDecor.ripple(surface, frame.ripple)
            GLES30.glUniform4f(
                program.uniform("uRipple"),
                ripple?.point?.u ?: 0f,
                ripple?.point?.v ?: 0f,
                ripple?.ageSeconds ?: 0f,
                if (ripple != null) 1f else 0f,
            )
            GLES30.glDrawElements(
                GLES30.GL_TRIANGLES,
                indicesPerFace,
                GLES30.GL_UNSIGNED_SHORT,
                surface.box.ordinal * indicesPerFace * SHORT_BYTES,
            )
        }
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        GLES30.glBindVertexArray(0)
    }

    private fun maxAnisotropy(): Float {
        val extensions = GLES30.glGetString(GLES30.GL_EXTENSIONS).orEmpty()
        if (!extensions.contains(ANISOTROPY_EXTENSION)) return 1f
        val value = FloatArray(1)
        GLES30.glGetFloatv(LabelTextures.MAX_ANISOTROPY, value, 0)
        return value[0].coerceIn(1f, MAX_WANTED_ANISOTROPY)
    }

    private fun upload(mesh: MeshData) {
        val buffers = IntArray(2)
        GLES30.glGenBuffers(2, buffers, 0)
        GLES30.glBindVertexArray(cubeVao)

        val vertices = ByteBuffer.allocateDirect(mesh.vertices.size * FLOAT_BYTES).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vertices.put(mesh.vertices)
        vertices.position(0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, mesh.vertices.size * FLOAT_BYTES, vertices, GLES30.GL_STATIC_DRAW)
        val stride = MeshData.STRIDE * FLOAT_BYTES
        attribute(0, 3, stride, 0)
        attribute(1, 3, stride, 3 * FLOAT_BYTES)
        attribute(2, 2, stride, 6 * FLOAT_BYTES)

        val indices = ByteBuffer.allocateDirect(mesh.indices.size * SHORT_BYTES).order(ByteOrder.nativeOrder()).asShortBuffer()
        indices.put(mesh.indices)
        indices.position(0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, buffers[1])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, mesh.indices.size * SHORT_BYTES, indices, GLES30.GL_STATIC_DRAW)

        GLES30.glBindVertexArray(0)
        indicesPerFace = mesh.indicesPerFace
    }

    private fun attribute(location: Int, size: Int, stride: Int, offset: Int) {
        GLES30.glEnableVertexAttribArray(location)
        GLES30.glVertexAttribPointer(location, size, GLES30.GL_FLOAT, false, stride, offset)
    }

    private companion object {
        const val FLOAT_BYTES = 4
        const val SHORT_BYTES = 2
        const val TIME_WRAP_MILLIS = 3_600_000L
        const val ANISOTROPY_EXTENSION = "GL_EXT_texture_filter_anisotropic"
        const val MAX_WANTED_ANISOTROPY = 8f
    }
}
