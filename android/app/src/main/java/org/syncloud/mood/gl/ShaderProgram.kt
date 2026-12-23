package org.syncloud.mood.gl

import android.opengl.GLES30
import org.syncloud.mood.engine.log.EngineLog

class ShaderProgram private constructor(private val handle: Int) {

    private val uniforms = HashMap<String, Int>()

    fun use() {
        GLES30.glUseProgram(handle)
    }

    fun uniform(name: String): Int = uniforms.getOrPut(name) { GLES30.glGetUniformLocation(handle, name) }

    companion object {
        fun create(vertexSource: String, fragmentSource: String, log: EngineLog): ShaderProgram? {
            val vertex = compile(GLES30.GL_VERTEX_SHADER, vertexSource, log) ?: return null
            val fragment = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSource, log) ?: return null
            val program = GLES30.glCreateProgram()
            GLES30.glAttachShader(program, vertex)
            GLES30.glAttachShader(program, fragment)
            GLES30.glLinkProgram(program)
            GLES30.glDeleteShader(vertex)
            GLES30.glDeleteShader(fragment)
            val status = IntArray(1)
            GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                log.error("gl: shader program link failed", "info", GLES30.glGetProgramInfoLog(program))
                GLES30.glDeleteProgram(program)
                return null
            }
            return ShaderProgram(program)
        }

        private fun compile(type: Int, source: String, log: EngineLog): Int? {
            val shader = GLES30.glCreateShader(type)
            GLES30.glShaderSource(shader, source)
            GLES30.glCompileShader(shader)
            val status = IntArray(1)
            GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) {
                log.error("gl: shader compile failed", "info", GLES30.glGetShaderInfoLog(shader))
                GLES30.glDeleteShader(shader)
                return null
            }
            return shader
        }
    }
}
