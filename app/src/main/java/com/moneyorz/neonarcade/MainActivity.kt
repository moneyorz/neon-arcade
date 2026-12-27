package com.moneyorz.neonarcade

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.*
import com.moneyorz.neonarcade.audio.FeedbackEngine
import com.moneyorz.neonarcade.data.ArcadeStorage
import com.moneyorz.neonarcade.games.memory.MemoryGameScreen
import com.moneyorz.neonarcade.games.number.NumberMemoryScreen
import com.moneyorz.neonarcade.games.pattern.PatternMemoryScreen
import com.moneyorz.neonarcade.games.simon.SimonGameScreen
import com.moneyorz.neonarcade.ui.ArcadeDestination
import com.moneyorz.neonarcade.ui.HomeScreen
import com.moneyorz.neonarcade.ui.theme.NeonArcadeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val storage = ArcadeStorage(applicationContext)
        val feedback = FeedbackEngine(applicationContext, storage)

        setContent {
            NeonArcadeTheme {
                var destination by remember { mutableStateOf(ArcadeDestination.HOME) }

                BackHandler(enabled = destination != ArcadeDestination.HOME) {
                    feedback.playTap()
                    destination = ArcadeDestination.HOME
                }

                Crossfade(
                    targetState = destination,
                    animationSpec = tween(durationMillis = 220),
                    label = "screenTransition"
                ) { screen ->
                    when (screen) {
                        ArcadeDestination.HOME -> HomeScreen(
                            storage = storage,
                            feedback = feedback,
                            onSelectGame = { destination = it }
                        )
                        ArcadeDestination.MEMORY_FLIP -> MemoryGameScreen(
                            storage = storage,
                            feedback = feedback,
                            onBack = {
                                feedback.playTap()
                                destination = ArcadeDestination.HOME
                            }
                        )
                        ArcadeDestination.SIMON_SAYS -> SimonGameScreen(
                            storage = storage,
                            feedback = feedback,
                            onBack = {
                                feedback.playTap()
                                destination = ArcadeDestination.HOME
                            }
                        )
                        ArcadeDestination.NUMBER_FLASH -> NumberMemoryScreen(
                            storage = storage,
                            feedback = feedback,
                            onBack = {
                                feedback.playTap()
                                destination = ArcadeDestination.HOME
                            }
                        )
                        ArcadeDestination.GRID_PATTERN -> PatternMemoryScreen(
                            storage = storage,
                            feedback = feedback,
                            onBack = {
                                feedback.playTap()
                                destination = ArcadeDestination.HOME
                            }
                        )
                    }
                }
            }
        }
    }
}
