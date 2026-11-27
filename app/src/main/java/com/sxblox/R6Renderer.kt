package com.sxblox

import kotlin.math.abs
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class R6Renderer : GLSurfaceView.Renderer {
    companion object {
        val MODES = listOf("idle", "walk", "run", "jump", "fall", "climb", "swim", "swim_idle", "sit", "tool", "land")
    }
    @Volatile private var mode = "idle"
    fun setMode(value: String) { if (value in MODES) mode = value }
    private var program = 0
    private var cube: FloatBuffer? = null
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val vp = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private var started = System.nanoTime()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0.40f, 0.62f, 0.82f, 1f)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        program = GLES30.glCreateProgram()
        val vs = compile(GLES30.GL_VERTEX_SHADER, VERTEX)
        val fs = compile(GLES30.GL_FRAGMENT_SHADER, FRAGMENT)
        GLES30.glAttachShader(program, vs); GLES30.glAttachShader(program, fs)
        GLES30.glLinkProgram(program)
        val status = IntArray(1); GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) throw RuntimeException("Shader link failed: " + GLES30.glGetProgramInfoLog(program))
        cube = makeCube()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES30.glViewport(0, 0, width, height)
        Matrix.perspectiveM(projection, 0, 38f, width.toFloat() / height.coerceAtLeast(1), 0.1f, 40f)
        Matrix.setLookAtM(view, 0, 4.1f, 3.0f, 6.6f, 0f, 1.05f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vp, 0, projection, 0, view, 0)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(program)
        val t = (System.nanoTime() - started) / 1_000_000_000f
        val p = (t * speed()).toDouble() * 2.0 * PI
        val wave = sin(p).toFloat()
        val bob = when (mode) {
            "walk" -> abs(wave) * 0.045f
            "run" -> abs(wave) * 0.10f
            "jump" -> 0.40f + 0.13f * sin(t * 3.2f)
            "fall" -> 0.12f
            "land" -> 0.02f
            else -> 0.012f * sin(t * 2.0f)
        }
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, 0f, bob, 0f)
        if (mode == "fall") Matrix.rotateM(model, 0, -12f, 0f, 0f, 1f)
        drawBox(model, 0f, -0.13f, 0f, 7f, 0.18f, 7f, floatArrayOf(0.24f, 0.34f, 0.28f))
        drawRig(t, wave)
    }

    private fun speed() = when (mode) { "run" -> 2.7f; "walk" -> 1.45f; "climb" -> 1.8f; "swim" -> 1.2f; else -> 1f }

    private fun drawRig(t: Float, w: Float) {
        val torso = FloatArray(16); Matrix.setIdentityM(torso, 0)
        Matrix.translateM(torso, 0, 0f, 1.43f, 0f)
        val armL: Float; val armR: Float; val elbowL: Float; val elbowR: Float
        val legL: Float; val legR: Float; val kneeL: Float; val kneeR: Float
        when (mode) {
            "walk", "run" -> {
                val a = if (mode == "run") 48f else 30f
                armL = w * a; armR = -w * a; elbowL = if (mode == "run") 22f else 8f; elbowR = elbowL
                legL = -w * a; legR = w * a
                kneeL = maxOf(0f, w) * if (mode == "run") 62f else 28f
                kneeR = maxOf(0f, -w) * if (mode == "run") 62f else 28f
            }
            "jump" -> { armL = -145f; armR = -145f; elbowL = -25f; elbowR = -25f; legL = 18f; legR = -18f; kneeL = 42f; kneeR = 42f }
            "fall" -> { armL = -95f; armR = -95f; elbowL = 12f; elbowR = -12f; legL = 18f; legR = -18f; kneeL = 24f; kneeR = 24f }
            "climb" -> { armL = w * 48f; armR = -w * 48f; elbowL = -28f; elbowR = -28f; legL = -w * 38f; legR = w * 38f; kneeL = 32f; kneeR = 32f }
            "swim" -> { armL = w * 55f - 25f; armR = -w * 55f - 25f; elbowL = -35f; elbowR = -35f; legL = -w * 28f; legR = w * 28f; kneeL = 20f; kneeR = 20f }
            "swim_idle" -> { armL = -28f; armR = -28f; elbowL = -35f; elbowR = -35f; legL = 8f; legR = -8f; kneeL = 18f; kneeR = 18f }
            "sit" -> { armL = -8f; armR = -8f; elbowL = -18f; elbowR = -18f; legL = -82f; legR = -82f; kneeL = 88f; kneeR = 88f }
            "tool" -> { armL = 0f; armR = -72f; elbowL = 0f; elbowR = -42f; legL = 0f; legR = 0f; kneeL = 0f; kneeR = 0f }
            "land" -> { armL = -18f; armR = -18f; elbowL = -12f; elbowR = -12f; legL = 0f; legR = 0f; kneeL = 42f; kneeR = 42f }
            else -> { armL = 2f * sin(t * 1.7f); armR = -armL; elbowL = 4f; elbowR = 4f; legL = 0f; legR = 0f; kneeL = 0f; kneeR = 0f }
        }
        val torsoRot = when (mode) { "walk" -> w * 3f; "run" -> w * 5f; "swim", "swim_idle" -> -12f; "sit" -> -4f; else -> 0f }
        Matrix.rotateM(torso, 0, torsoRot, 0f, 1f, 0f)
        drawBox(torso, 0f, 0.16f, 0f, 0.72f, 0.82f, 0.38f, floatArrayOf(0.12f, 0.42f, 0.86f))
        drawBox(torso, 0f, 0.79f, 0f, 0.48f, 0.48f, 0.46f, floatArrayOf(0.91f, 0.76f, 0.61f))
        drawBox(torso, 0f, 0.91f, 0f, 0.54f, 0.54f, 0.54f, floatArrayOf(0.91f, 0.76f, 0.61f))
        drawBox(torso, 0f, 0.96f, 0.278f, 0.25f, 0.10f, 0.035f, floatArrayOf(0.16f, 0.16f, 0.18f))
        val shoulderL = segment(torso, -0.43f, 0.48f, 0.16f, armL, 0f, floatArrayOf(0.91f, 0.76f, 0.61f))
        segment(shoulderL, 0f, 0.42f, 0.135f, elbowL, 0f, floatArrayOf(0.91f, 0.76f, 0.61f))
        val shoulderR = segment(torso, 0.43f, 0.48f, 0.16f, armR, 0f, floatArrayOf(0.91f, 0.76f, 0.61f))
        segment(shoulderR, 0f, 0.42f, 0.135f, elbowR, 0f, floatArrayOf(0.91f, 0.76f, 0.61f))
        val hipL = segment(torso, -0.19f, -0.40f, 0.22f, legL, 0f, floatArrayOf(0.12f, 0.42f, 0.86f))
        segment(hipL, 0f, 0.48f, 0.19f, kneeL, 0f, floatArrayOf(0.18f, 0.20f, 0.24f))
        val hipR = segment(torso, 0.19f, -0.40f, 0.22f, legR, 0f, floatArrayOf(0.12f, 0.42f, 0.86f))
        segment(hipR, 0f, 0.48f, 0.19f, kneeR, 0f, floatArrayOf(0.18f, 0.20f, 0.24f))
    }

    private fun segment(parent: FloatArray, x: Float, y: Float, length: Float, angleX: Float, angleZ: Float, color: FloatArray): FloatArray {
        val joint = parent.copyOf()
        Matrix.translateM(joint, 0, x, y, 0f)
        Matrix.rotateM(joint, 0, angleZ, 0f, 0f, 1f)
        Matrix.rotateM(joint, 0, angleX, 1f, 0f, 0f)
        val part = joint.copyOf()
        Matrix.translateM(part, 0, 0f, -length * 0.5f, 0f)
        drawBox(part, 0f, 0f, 0f, 0.30f, length, 0.30f, color)
        val end = joint.copyOf()
        Matrix.translateM(end, 0, 0f, -length, 0f)
        return end
    }

    private fun drawBox(parent: FloatArray, x: Float, y: Float, z: Float, sx: Float, sy: Float, sz: Float, color: FloatArray) {
        val m = parent.copyOf()
        Matrix.translateM(m, 0, x, y, z); Matrix.scaleM(m, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, vp, 0, m, 0)
        val uMvp = GLES30.glGetUniformLocation(program, "uMVP")
        val uModel = GLES30.glGetUniformLocation(program, "uModel")
        val uColor = GLES30.glGetUniformLocation(program, "uColor")
        GLES30.glUniformMatrix4fv(uMvp, 1, false, mvp, 0)
        GLES30.glUniformMatrix4fv(uModel, 1, false, m, 0)
        GLES30.glUniform3fv(uColor, 1, color, 0)
        val pos = GLES30.glGetAttribLocation(program, "aPosition")
        val norm = GLES30.glGetAttribLocation(program, "aNormal")
        val data = cube ?: return
        data.position(0); GLES30.glEnableVertexAttribArray(pos)
        GLES30.glVertexAttribPointer(pos, 3, GLES30.GL_FLOAT, false, 24, data)
        data.position(3); GLES30.glEnableVertexAttribArray(norm)
        GLES30.glVertexAttribPointer(norm, 3, GLES30.GL_FLOAT, false, 24, data)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 36)
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source); GLES30.glCompileShader(shader)
        val ok = IntArray(1); GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) throw RuntimeException("Shader compile failed: " + GLES30.glGetShaderInfoLog(shader))
        return shader
    }

    private fun makeCube(): FloatBuffer {
        val faces = arrayOf(
            floatArrayOf(0f,0f,1f, -0.5f,-0.5f,0.5f, 0.5f,-0.5f,0.5f, 0.5f,0.5f,0.5f, -0.5f,0.5f,0.5f),
            floatArrayOf(0f,0f,-1f, 0.5f,-0.5f,-0.5f, -0.5f,-0.5f,-0.5f, -0.5f,0.5f,-0.5f, 0.5f,0.5f,-0.5f),
            floatArrayOf(1f,0f,0f, 0.5f,-0.5f,0.5f, 0.5f,-0.5f,-0.5f, 0.5f,0.5f,-0.5f, 0.5f,0.5f,0.5f),
            floatArrayOf(-1f,0f,0f, -0.5f,-0.5f,-0.5f, -0.5f,-0.5f,0.5f, -0.5f,0.5f,0.5f, -0.5f,0.5f,-0.5f),
            floatArrayOf(0f,1f,0f, -0.5f,0.5f,0.5f, 0.5f,0.5f,0.5f, 0.5f,0.5f,-0.5f, -0.5f,0.5f,-0.5f),
            floatArrayOf(0f,-1f,0f, -0.5f,-0.5f,-0.5f, 0.5f,-0.5f,-0.5f, 0.5f,-0.5f,0.5f, -0.5f,-0.5f,0.5f)
        )
        val out = ArrayList<Float>(36 * 6)
        faces.forEach { f ->
            val n = floatArrayOf(f[0], f[1], f[2])
            val v = (0..3).map { i -> floatArrayOf(f[3+i*3], f[4+i*3], f[5+i*3]) }
            val order = intArrayOf(0,1,2,0,2,3)
            order.forEach { i -> out.add(v[i][0]); out.add(v[i][1]); out.add(v[i][2]); out.add(n[0]); out.add(n[1]); out.add(n[2]) }
        }
        return ByteBuffer.allocateDirect(out.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { out.forEach { put(it) }; position(0) }
    }

    private val VERTEX = """#version 300 es
        in vec3 aPosition;
        in vec3 aNormal;
        uniform mat4 uMVP;
        uniform mat4 uModel;
        out vec3 vNormal;
        void main() {
            gl_Position = uMVP * vec4(aPosition, 1.0);
            vNormal = mat3(uModel) * aNormal;
        }
    """
    private val FRAGMENT = """#version 300 es
        precision mediump float;
        in vec3 vNormal;
        uniform vec3 uColor;
        out vec4 fragColor;
        void main() {
            vec3 n = normalize(vNormal);
            float light = 0.42 + 0.58 * max(dot(n, normalize(vec3(-0.4, 0.8, 0.5))), 0.0);
            fragColor = vec4(uColor * light, 1.0);
        }
    """
}
