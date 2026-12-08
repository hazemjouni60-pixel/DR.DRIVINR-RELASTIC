package com.example.renderer

import android.content.Context
import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

class DrivingGLSurfaceView(context: Context) : GLSurfaceView(context) {
    val renderer = DrivingGLRenderer()

    init {
        setEGLContextClientVersion(2)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
}

@Composable
fun DrivingViewport3D(
    onRendererReady: (DrivingGLRenderer) -> Unit,
    modifier: Modifier = Modifier
) {
    var glViewRef: DrivingGLSurfaceView? = null
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            DrivingGLSurfaceView(ctx).also { view ->
                glViewRef = view
                onRendererReady(view.renderer)
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            glViewRef?.onPause()
        }
    }
}
