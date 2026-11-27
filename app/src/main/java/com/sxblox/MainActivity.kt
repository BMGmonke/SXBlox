package com.sxblox

import android.app.Activity
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {
    private lateinit var renderer: R6Renderer
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        renderer = R6Renderer()
        val surface = GLSurfaceView(this).apply {
            setEGLContextClientVersion(3)
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
        val root = android.widget.FrameLayout(this)
        root.addView(surface, android.widget.FrameLayout.LayoutParams(-1, -1))
        val controls = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            setBackgroundColor(0xAA101522.toInt())
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setPadding(8, 8, 8, 8) }
        R6Renderer.MODES.forEach { mode ->
            val button = TextView(this).apply {
                text = mode.replace('_', ' ').uppercase()
                textSize = 12f
                setTextColor(Color.WHITE)
                setPadding(14, 12, 14, 12)
                setBackgroundColor(0xFF26364B.toInt())
                setOnClickListener { renderer.setMode(mode) }
            }
            val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            lp.setMargins(4, 0, 4, 0)
            row.addView(button, lp)
        }
        controls.addView(row)
        val overlay = android.widget.FrameLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM)
        root.addView(controls, overlay)
        setContentView(root)
    }
    override fun onResume() { super.onResume(); if (::renderer.isInitialized) findSurface()?.onResume() }
    override fun onPause() { findSurface()?.onPause(); super.onPause() }
    private fun findSurface(): GLSurfaceView? {
        val root = (window.decorView as? ViewGroup) ?: return null
        fun walk(v: android.view.View): GLSurfaceView? {
            if (v is GLSurfaceView) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))?.let { return it }
            return null
        }
        return walk(root)
    }
}
