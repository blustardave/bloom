package app.blush.tv

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.remember
import app.blush.tv.ui.AppState
import app.blush.tv.ui.BlushApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repo = (application as BlushApplication).repo
        setContent {
            val app = remember { AppState(repo) }
            BlushApp(app, onExit = { finish() })
        }
        // The theme's background only covers the moment before Bloom draws. After that every screen paints its own, so the
        // window's coat underneath was a whole extra full-screen paint on every frame (the stick's graphics chip is the
        // bottleneck while moving along Home). Dropped once the first frame is up.
        window.decorView.post { window.setBackgroundDrawable(null) }
    }
}
