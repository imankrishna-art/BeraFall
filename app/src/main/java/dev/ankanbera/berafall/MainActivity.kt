package dev.ankanbera.berafall

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.ankanbera.berafall.ui.navigation.BeraFallNavGraph
import dev.ankanbera.berafall.ui.theme.BeraFallTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BeraFallTheme {
                BeraFallNavGraph()
            }
        }
    }
}
