package com.example.gl

import android.content.Context
import android.opengl.GLSurfaceView
import com.example.engine.GameSimulation

class BattleRoyaleGLSurfaceView(
    context: Context,
    simulation: GameSimulation
) : GLSurfaceView(context) {

    private val battleRenderer = BattleRoyaleRenderer(simulation)

    init {
        setEGLContextClientVersion(3)
        setRenderer(battleRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onDetachedFromWindow() {
        queueEvent { battleRenderer.release() }
        super.onDetachedFromWindow()
    }
}
