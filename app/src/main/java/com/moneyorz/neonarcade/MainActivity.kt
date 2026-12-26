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
import com.moneyorz.neonarcade.games.game2048.Game2048Screen
import com.moneyorz.neonarcade.games.memory.MemoryGameScreen
import com.moneyorz.neonarcade.games.snake.SnakeGameScreen
import com.moneyorz.neonarcade.games.tetris.TetrisGameScreen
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
                        ArcadeDestination.GAME_2048 -> Game2048Screen(
                            storage = storage,
                            feedback = feedback,
                            onBack = {
                                feedback.playTap()
                                destination = ArcadeDestination.HOME
                            }
                        )
                        ArcadeDestination.SNAKE -> SnakeGameScreen(
                            storage = storage,
                            feedback = feedback,
                            onBack = {
                                feedback.playTap()
                                destination = ArcadeDestination.HOME
                            }
                        )
                        ArcadeDestination.TETRIS -> TetrisGameScreen(
                            storage = storage,
                            feedback = feedback,
                            onBack = {
                                feedback.playTap()
                                destination = ArcadeDestination.HOME
                            }
                        )
                        ArcadeDestination.MEMORY -> MemoryGameScreen(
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
