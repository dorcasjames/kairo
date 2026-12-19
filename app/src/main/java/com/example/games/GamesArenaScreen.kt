package com.example.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ArenaGame {
    CHESS,
    CARDS,
    WHEEL
}

@Composable
fun GamesArenaScreen(
    initialGame: ArenaGame,
    onSpeakAnnouncement: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGame by remember(initialGame) { mutableStateOf(initialGame) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Text(
                text = "Kairo Games Arena",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                text = "Play strategy games against Kairo AI with spoken move commentary (score-based, zero real-money wagering).",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = selectedGame == ArenaGame.CHESS,
                    onClick = { selectedGame = ArenaGame.CHESS },
                    label = { Text("Chess") },
                    leadingIcon = { Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("game_tab_chess")
                )
                FilterChip(
                    selected = selectedGame == ArenaGame.CARDS,
                    onClick = { selectedGame = ArenaGame.CARDS },
                    label = { Text("Strategy Cards") },
                    leadingIcon = { Icon(Icons.Default.Style, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("game_tab_cards")
                )
                FilterChip(
                    selected = selectedGame == ArenaGame.WHEEL,
                    onClick = { selectedGame = ArenaGame.WHEEL },
                    label = { Text("Spin Wheel") },
                    leadingIcon = { Icon(Icons.Default.Casino, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("game_tab_wheel")
                )
            }
        }

        item {
            when (selectedGame) {
                ArenaGame.CHESS -> ChessOpponentPanel(onSpeak = onSpeakAnnouncement)
                ArenaGame.CARDS -> StrategyCardsPanel(onSpeak = onSpeakAnnouncement)
                ArenaGame.WHEEL -> ProbabilityWheelPanel(onSpeak = onSpeakAnnouncement)
            }
        }
    }
}

@Composable
private fun ChessOpponentPanel(onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var gameState by remember { mutableStateOf(ChessEngine.initialState()) }
    var selectedSquare by remember { mutableStateOf<ChessPos?>(null) }
    var legalTargets by remember { mutableStateOf<List<ChessPos>>(emptyList()) }
    var moveInput by remember { mutableStateOf("") }
    var kairoThinking by remember { mutableStateOf(false) }

    fun triggerAiTurn(afterPlayerState: ChessGameState) {
        if (afterPlayerState.gameOverMessage != null || afterPlayerState.turn != PieceColor.BLACK) return
        kairoThinking = true
        scope.launch {
            delay(350L)
            val replyMove = ChessEngine.pickBestMoveForBlack(afterPlayerState)
            val updated = if (replyMove != null) {
                ChessEngine.makeMove(afterPlayerState, replyMove)
            } else {
                afterPlayerState
            }
            gameState = updated
            kairoThinking = false
            onSpeak(updated.lastMoveText)
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Chess vs Kairo AI", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = if (kairoThinking) "Kairo is calculating…" else gameState.lastMoveText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (gameState.isCheck) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        gameState = ChessEngine.initialState()
                        selectedSquare = null
                        legalTargets = emptyList()
                    },
                    modifier = Modifier.testTag("chess_reset_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset chess game")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("You (White): +${gameState.whiteScore}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text("Kairo (Black): +${gameState.blackScore}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            }

            // 8x8 Interactive Chessboard
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
            ) {
                for (r in 0..7) {
                    Row(modifier = Modifier.weight(1f)) {
                        for (c in 0..7) {
                            val pos = ChessPos(r, c)
                            val piece = gameState.board[r][c]
                            val isLight = (r + c) % 2 == 0
                            val isSelected = selectedSquare == pos
                            val isLegalTarget = pos in legalTargets

                            val squareColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                                isLegalTarget -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                                isLight -> Color(0xFF28344A)
                                else -> Color(0xFF151C29)
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .background(squareColor)
                                    .clickable(enabled = !kairoThinking && gameState.gameOverMessage == null) {
                                        if (pos in legalTargets && selectedSquare != null) {
                                            val moved = ChessEngine.makeMove(
                                                gameState,
                                                ChessMove(selectedSquare!!, pos)
                                            )
                                            gameState = moved
                                            selectedSquare = null
                                            legalTargets = emptyList()
                                            triggerAiTurn(moved)
                                        } else if (piece?.color == PieceColor.WHITE) {
                                            selectedSquare = pos
                                            legalTargets = ChessEngine.legalMovesFrom(gameState.board, pos)
                                        } else {
                                            selectedSquare = null
                                            legalTargets = emptyList()
                                        }
                                    }
                            ) {
                                if (piece != null) {
                                    Text(
                                        text = piece.symbol(),
                                        fontSize = 24.sp,
                                        color = if (piece.color == PieceColor.WHITE) Color(0xFFF8FAFC) else Color(0xFFF59E0B)
                                    )
                                } else if (isLegalTarget) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Coordinate Move Input (Accessible / Keyboard / Voice friendly)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = moveInput,
                    onValueChange = { moveInput = it },
                    label = { Text("Move (e.g., e2 e4)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val tokens = moveInput.trim().lowercase().replace("to", " ").split(Regex("\\s+")).filter { it.length == 2 }
                        if (tokens.size >= 2) {
                            val from = ChessPos.fromAlgebraic(tokens[0])
                            val to = ChessPos.fromAlgebraic(tokens[1])
                            if (from != null && to != null) {
                                val next = ChessEngine.makeMove(gameState, ChessMove(from, to))
                                if (next != gameState) {
                                    gameState = next
                                    moveInput = ""
                                    triggerAiTurn(next)
                                }
                            }
                        }
                    },
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("Play")
                }
            }
        }
    }
}

private data class PlayingCard(val rank: String, val suit: String, val value: Int) {
    override fun toString(): String = "$rank$suit"
}

@Composable
private fun StrategyCardsPanel(onSpeak: (String) -> Unit) {
    fun newDeck(): MutableList<PlayingCard> {
        val suits = listOf("♠", "♥", "♦", "♣")
        val ranks = listOf(
            "A" to 11, "2" to 2, "3" to 3, "4" to 4, "5" to 5, "6" to 6,
            "7" to 7, "8" to 8, "9" to 9, "10" to 10, "J" to 10, "Q" to 10, "K" to 10
        )
        return suits.flatMap { s -> ranks.map { (r, v) -> PlayingCard(r, s, v) } }.shuffled().toMutableList()
    }

    fun handTotal(hand: List<PlayingCard>): Int {
        var total = hand.sumOf { it.value }
        var aces = hand.count { it.rank == "A" }
        while (total > 21 && aces > 0) {
            total -= 10
            aces -= 1
        }
        return total
    }

    var deck by remember { mutableStateOf(newDeck()) }
    var playerHand by remember { mutableStateOf(listOf(deck.removeAt(0), deck.removeAt(0))) }
    var kairoHand by remember { mutableStateOf(listOf(deck.removeAt(0), deck.removeAt(0))) }
    var roundFinished by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Reach 21 points or beat Kairo's hand without going over.") }
    var playerWins by remember { mutableIntStateOf(0) }
    var kairoWins by remember { mutableIntStateOf(0) }

    fun resetRound() {
        val fresh = newDeck()
        playerHand = listOf(fresh.removeAt(0), fresh.removeAt(0))
        kairoHand = listOf(fresh.removeAt(0), fresh.removeAt(0))
        deck = fresh
        roundFinished = false
        statusText = "New hand dealt. Draw a card or Hold."
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Strategy 21 Cards vs Kairo", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Scoreboard · You $playerWins — $kairoWins Kairo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (roundFinished) {
                            "Kairo's Hand (${handTotal(kairoHand)}): ${kairoHand.joinToString("  ")}"
                        } else {
                            "Kairo's Hand: ${kairoHand.first()}  [Hidden]"
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Your Hand (${handTotal(playerHand)}): ${playerHand.joinToString("  ")}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(statusText, style = MaterialTheme.typography.bodyLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = {
                        if (deck.isNotEmpty()) {
                            val next = playerHand + deck.removeAt(0)
                            playerHand = next
                            val total = handTotal(next)
                            if (total > 21) {
                                roundFinished = true
                                kairoWins += 1
                                statusText = "You drew to $total (over 21). Kairo takes this round!"
                                onSpeak(statusText)
                            }
                        }
                    },
                    enabled = !roundFinished,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cards_draw_button")
                ) {
                    Text("Draw Card")
                }

                OutlinedButton(
                    onClick = {
                        var ai = kairoHand
                        while (handTotal(ai) < 17 && deck.isNotEmpty()) {
                            ai = ai + deck.removeAt(0)
                        }
                        kairoHand = ai
                        roundFinished = true
                        val pTotal = handTotal(playerHand)
                        val kTotal = handTotal(ai)
                        statusText = when {
                            kTotal > 21 || pTotal > kTotal -> {
                                playerWins += 1
                                "You win $pTotal to $kTotal!"
                            }
                            kTotal > pTotal -> {
                                kairoWins += 1
                                "Kairo wins $kTotal to $pTotal!"
                            }
                            else -> "Tie round at $pTotal points!"
                        }
                        onSpeak(statusText)
                    },
                    enabled = !roundFinished,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("cards_hold_button")
                ) {
                    Text("Hold")
                }
            }

            if (roundFinished) {
                Button(
                    onClick = ::resetRound,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Deal Next Hand")
                }
            }
        }
    }
}

@Composable
private fun ProbabilityWheelPanel(onSpeak: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val sectors = remember {
        listOf(
            "Cyan 1" to Color(0xFF0891B2),
            "Amber 2" to Color(0xFFD97706),
            "Cyan 3" to Color(0xFF0E7490),
            "Amber 4" to Color(0xFFB45309),
            "Cyan 5" to Color(0xFF0891B2),
            "Amber 6" to Color(0xFFD97706),
            "Emerald 0" to Color(0xFF059669),
            "Cyan 7" to Color(0xFF0E7490),
            "Amber 8" to Color(0xFFB45309),
            "Cyan 9" to Color(0xFF0891B2),
            "Amber 10" to Color(0xFFD97706),
            "Cyan 11" to Color(0xFF0E7490)
        )
    }

    val rotation = remember { Animatable(0f) }
    var playerPick by remember { mutableStateOf("Cyan") }
    var kairoPick by remember { mutableStateOf("Amber") }
    var resultText by remember { mutableStateOf("Pick Cyan, Amber, or Emerald 0 and spin against Kairo!") }
    var playerPoints by remember { mutableIntStateOf(0) }
    var kairoPoints by remember { mutableIntStateOf(0) }
    var spinning by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text("Kairo Probability Wheel", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Friendly Score · You $playerPoints — $kairoPoints Kairo (Zero-Wager Strategy)",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Box(
                contentAlignment = Alignment.TopCenter,
                modifier = Modifier.size(210.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .size(200.dp)
                        .align(Alignment.Center)
                ) {
                    val sweep = 360f / sectors.size
                    rotate(degrees = rotation.value) {
                        sectors.forEachIndexed { index, (_, color) ->
                            drawArc(
                                color = color,
                                startAngle = index * sweep - 90f,
                                sweepAngle = sweep,
                                useCenter = true,
                                topLeft = Offset.Zero,
                                size = Size(size.width, size.height)
                            )
                        }
                    }
                    drawCircle(
                        color = Color(0xFF0B0E14),
                        radius = size.minDimension * 0.16f
                    )
                }
                // Top pointer triangle
                Canvas(modifier = Modifier.size(20.dp)) {
                    val path = Path().apply {
                        moveTo(size.width / 2f, size.height)
                        lineTo(0f, 0f)
                        lineTo(size.width, 0f)
                        close()
                    }
                    drawPath(path, color = Color(0xFFF8FAFC))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Cyan", "Amber", "Emerald").forEach { choice ->
                    FilterChip(
                        selected = playerPick == choice,
                        onClick = {
                            playerPick = choice
                            kairoPick = if (choice == "Cyan") "Amber" else "Cyan"
                        },
                        label = { Text(choice) }
                    )
                }
            }

            Text(
                text = "You picked $playerPick · Kairo picked $kairoPick",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = resultText,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Medium
            )

            Button(
                onClick = {
                    if (spinning) return@Button
                    spinning = true
                    scope.launch {
                        val winningIndex = Random.nextInt(sectors.size)
                        val sweep = 360f / sectors.size
                        val targetAngle = rotation.value + 1080f + (360f - (winningIndex * sweep + sweep / 2f))
                        rotation.animateTo(
                            targetValue = targetAngle,
                            animationSpec = tween(durationMillis = 1800, easing = FastOutSlowInEasing)
                        )
                        val winnerLabel = sectors[winningIndex].first
                        val wonPlayer = winnerLabel.startsWith(playerPick)
                        val wonKairo = winnerLabel.startsWith(kairoPick)
                        if (wonPlayer) playerPoints += if (playerPick == "Emerald") 5 else 1
                        if (wonKairo) kairoPoints += 1
                        resultText = when {
                            wonPlayer -> "Landed on $winnerLabel! You scored against Kairo!"
                            wonKairo -> "Landed on $winnerLabel! Kairo guessed right!"
                            else -> "Landed on $winnerLabel! Spin again!"
                        }
                        spinning = false
                        onSpeak(resultText)
                    }
                },
                enabled = !spinning,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("wheel_spin_button")
            ) {
                Text(if (spinning) "Spinning…" else "Spin Wheel")
            }
        }
    }
}
