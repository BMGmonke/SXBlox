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

    private fun speed() = when (mode) { "run" -> 1.65f; "walk" -> 0.95f; "climb" -> 1.05f; "swim" -> 0.8f; else -> 1f }

    private fun drawRig(t: Float, w: Float) {
        val root = FloatArray(16)
        Matrix.setIdentityM(root, 0)
        Matrix.translateM(root, 0, 0f, 1.40f, 0f)

        val blue = floatArrayOf(0.035f, 0.34f, 0.82f)
        val yellow = floatArrayOf(1.0f, 0.82f, 0.035f)
        val green = floatArrayOf(0.48f, 0.68f, 0.15f)
        val black = floatArrayOf(0.018f, 0.018f, 0.014f)

        var armL = 0f
        var armR = 0f
        var legL = 0f
        var legR = 0f
        var torsoPitch = 0f
        var torsoRoll = 0f

        when (mode) {
            "walk" -> {
                armL = w * 28f; armR = -w * 28f
                legL = -w * 28f; legR = w * 28f
                torsoPitch = 2f
            }
            "run" -> {
                armL = w * 42f - 8f; armR = -w * 42f - 8f
                legL = -w * 43f; legR = w * 43f
                torsoPitch = 7f
            }
            "jump" -> {
                armL = -145f; armR = -145f
                legL = 18f; legR = -18f
                torsoPitch = -5f
            }
            "fall" -> {
                armL = -100f; armR = -100f
                legL = 22f; legR = -22f
                torsoPitch = -12f
            }
            "climb" -> {
                armL = -w * 42f - 35f; armR = w * 42f - 35f
                legL = w * 30f; legR = -w * 30f
                torsoPitch = -8f
            }
            "swim" -> {
                armL = w * 52f - 55f; armR = -w * 52f - 55f
                legL = -w * 32f; legR = w * 32f
                torsoPitch = -68f
            }
            "swim_idle" -> {
                armL = -58f; armR = -58f
                legL = 8f; legR = -8f
                torsoPitch = -62f
            }
            "sit" -> {
                armL = -12f; armR = -12f
                legL = -82f; legR = -82f
                torsoPitch = -4f
            }
            "tool" -> {
                armL = 0f; armR = -78f
            }
            "land" -> {
                armL = -20f; armR = -20f
                torsoPitch = 8f
            }
            else -> {
                armL = sin(t * 1.4f) * 2f
                armR = -armL
                torsoRoll = sin(t * 1.1f) * 0.6f
            }
        }

        // Rigid classic block legs, each pivoting independently at the hip.
        drawLimb(root, -0.225f, -0.34f, 0.43f, 1.02f, legL, green, 0.42f)
        drawLimb(root, 0.225f, -0.34f, 0.43f, 1.02f, legR, green, 0.42f)

        val upper = root.copyOf()
        Matrix.rotateM(upper, 0, torsoPitch, 1f, 0f, 0f)
        Matrix.rotateM(upper, 0, torsoRoll, 0f, 0f, 1f)

        drawBox(upper, 0f, 0.12f, 0f, 0.90f, 0.90f, 0.42f, blue)
        drawBox(upper, 0f, 0.91f, 0f, 0.60f, 0.60f, 0.58f, yellow)

        // Original simple smiley face on the front (+Z) of the head.
        drawBox(upper, -0.115f, 0.96f, 0.296f, 0.035f, 0.105f, 0.012f, black)
        drawBox(upper, 0.115f, 0.96f, 0.296f, 0.035f, 0.105f, 0.012f, black)
        drawBox(upper, -0.075f, 0.815f, 0.298f, 0.055f, 0.025f, 0.012f, black)
        drawBox(upper, 0f, 0.795f, 0.298f, 0.12f, 0.025f, 0.012f, black)
        drawBox(upper, 0.075f, 0.815f, 0.298f, 0.055f, 0.025f, 0.012f, black)

        // One solid yellow arm per side, without a fake elbow seam.
        drawLimb(upper, -0.65f, 0.51f, 0.42f, 0.98f, armL, yellow, 0.42f)
        drawLimb(upper, 0.65f, 0.51f, 0.42f, 0.98f, armR, yellow, 0.42f)
    }

    private fun drawLimb(
        parent: FloatArray,
        x: Float,
        y: Float,
        width: Float,
        length: Float,
        angle: Float,
        color: FloatArray,
        depth: Float
    ) {
        val joint = parent.copyOf()
        Matrix.translateM(joint, 0, x, y, 0f)
        Matrix.rotateM(joint, 0, angle, 1f, 0f, 0f)
        val part = joint.copyOf()
        Matrix.translateM(part, 0, 0f, -length * 0.5f, 0f)
        drawBox(part, 0f, 0f, 0f, width, length, depth, color)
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
