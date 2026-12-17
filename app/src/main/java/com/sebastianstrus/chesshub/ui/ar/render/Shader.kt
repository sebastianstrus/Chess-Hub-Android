package com.sebastianstrus.chesshub.ui.ar.render

import android.content.res.AssetManager
import android.opengl.GLES30.*
import com.sebastianstrus.chesshub.ui.ar.scene.Vec3

/** A program on the graphics processor. Its uniforms are set by name, after a call of [use]. */
internal class Shader(vertexSource: String, fragmentSource: String) {

    private val program = glCreateProgram()
    private val locations = HashMap<String, Int>()

    init {
        val parts = listOf(compile(GL_VERTEX_SHADER, vertexSource), compile(GL_FRAGMENT_SHADER, fragmentSource))
        parts.forEach { glAttachShader(program, it) }
        glLinkProgram(program)
        val status = IntArray(1)
        glGetProgramiv(program, GL_LINK_STATUS, status, 0)
        check(status[0] == GL_TRUE) { "Shader does not link: ${glGetProgramInfoLog(program)}" }
        parts.forEach(::glDeleteShader)
    }

    private fun compile(type: Int, source: String): Int {
        val shader = glCreateShader(type)
        glShaderSource(shader, source)
        glCompileShader(shader)
        val status = IntArray(1)
        glGetShaderiv(shader, GL_COMPILE_STATUS, status, 0)
        check(status[0] == GL_TRUE) { "Shader does not compile: ${glGetShaderInfoLog(shader)}" }
        return shader
    }

    private fun location(name: String) = locations.getOrPut(name) { glGetUniformLocation(program, name) }

    fun use() = glUseProgram(program)

    operator fun set(name: String, value: Int) = glUniform1i(location(name), value)
    operator fun set(name: String, value: Float) = glUniform1f(location(name), value)
    operator fun set(name: String, value: Vec3) = glUniform3f(location(name), value.x, value.y, value.z)

    /** The color of everything that is drawn, with its opacity. */
    fun setColor(color: Vec3, opacity: Float) = glUniform4f(location("color"), color.x, color.y, color.z, opacity)

    fun setMatrix(name: String, matrix: FloatArray) = glUniformMatrix4fv(location(name), 1, false, matrix, 0)

    /** An array of three-dimensional vectors. */
    fun setVectors(name: String, values: FloatArray) = glUniform3fv(location(name), values.size / 3, values, 0)

    companion object {
        /**
         * Builds a shader from the files `shaders/<vertex>.vert` and `shaders/<fragment>.frag`.
         * The [features] switch parts of them on.
         */
        fun load(assets: AssetManager, vertex: String, fragment: String, vararg features: String): Shader {
            val header = "#version 300 es\n" + features.joinToString("") { "#define $it\n" }
            fun read(file: String) = assets.open("shaders/$file").bufferedReader().use { it.readText() }
            return Shader(header + read("$vertex.vert"), header + read("$fragment.frag"))
        }
    }
}
