package com.cubematrix.render.gl

import android.opengl.GLES20
import android.util.Log

object ShaderSources {
    const val LIT_VS = """
        uniform mat4 uMVP;
        uniform mat4 uMV;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        varying vec3 vN;
        void main() {
            gl_Position = uMVP * vec4(aPos, 1.0);
            vN = normalize(mat3(uMV) * aNormal);
        }
    """

    const val LIT_FS = """
        precision mediump float;
        uniform vec4 uColor;
        uniform vec3 uLightDir;
        varying vec3 vN;
        void main() {
            float diff = max(dot(normalize(vN), normalize(uLightDir)), 0.0);
            float ambient = 0.45;
            vec3 col = uColor.rgb * (ambient + (1.0 - ambient) * diff);
            gl_FragColor = vec4(col, uColor.a);
        }
    """

    const val FLAT_VS = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec4 aColor;
        varying vec4 vColor;
        void main() {
            gl_Position = uMVP * vec4(aPos, 1.0);
            vColor = aColor;
        }
    """

    const val FLAT_FS = """
        precision mediump float;
        varying vec4 vColor;
        void main() {
            gl_FragColor = vColor;
        }
    """

    const val FLAT_U_VS = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        void main() {
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val FLAT_U_FS = """
        precision mediump float;
        uniform vec4 uColor;
        void main() {
            gl_FragColor = uColor;
        }
    """
}

class ShaderProgram(vertexSrc: String, fragmentSrc: String) {
    val program: Int

    init {
        val vs = compile(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] != GLES20.GL_TRUE) {
            val log = GLES20.glGetProgramInfoLog(program)
            Log.e("ShaderProgram", log)
            GLES20.glDeleteProgram(program)
            throw RuntimeException("Shader link failed: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] != GLES20.GL_TRUE) {
            val log = GLES20.glGetShaderInfoLog(shader)
            Log.e("ShaderProgram", log)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $log")
        }
        return shader
    }

    fun use() = GLES20.glUseProgram(program)
    fun attrib(name: String): Int = GLES20.glGetAttribLocation(program, name)
    fun uniform(name: String): Int = GLES20.glGetUniformLocation(program, name)
}
