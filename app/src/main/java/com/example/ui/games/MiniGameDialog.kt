package com.example.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.MiniGameKind
import com.example.model.SkillGame
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.GoldReward
import com.example.ui.theme.MintContainer
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun MiniGamePlayOverlay(
    game: SkillGame,
    onClose: () -> Unit,
    onWinReward: (String, Double) -> Unit
) {
    BackHandler { onClose() }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GameIconBadge(gameId = game.id, size = 42.dp)
                        Column {
                            Text(
                                text = game.title,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Free Play • Win +15 Winning Points",
                                style = MaterialTheme.typography.bodySmall,
                                color = ForestGreenPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_minigame_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close mini-game"
                        )
                    }
                }

                when (game.miniGameKind) {
                    MiniGameKind.KNIFE_UP -> KnifeUpMiniGame(
                        onWin = { onWinReward(game.title, 15.0) },
                        onExit = onClose
                    )
                    MiniGameKind.EIGHT_BALL_TARGET -> EightBallMiniGame(
                        onWin = { onWinReward(game.title, 15.0) },
                        onExit = onClose
                    )
                    MiniGameKind.CARROM_FLICK -> CarromFlickMiniGame(
                        onWin = { onWinReward(game.title, 15.0) },
                        onExit = onClose
                    )
                    MiniGameKind.RAIL_RUSH_DODGE -> RailRushMiniGame(
                        onWin = { onWinReward(game.title, 15.0) },
                        onExit = onClose
                    )
                    MiniGameKind.MATCH_PREVIEW -> MatchPreviewSimulator(
                        game = game,
                        onWin = { onWinReward(game.title, 15.0) },
                        onExit = onClose
                    )
                }
            }
        }
    }
}

@Composable
private fun KnifeUpMiniGame(
    onWin: () -> Unit,
    onExit: () -> Unit
) {
    var wheelAngle by remember { mutableFloatStateOf(0f) }
    val embeddedAngles = remember { mutableStateListOf<Float>() }
    var score by remember { mutableIntStateOf(0) }
    var knivesRemaining by remember { mutableIntStateOf(7) }
    var status by remember { mutableStateOf("PLAYING") } // PLAYING, WON, LOST
    var rewarded by remember { mutableStateOf(false) }

    LaunchedEffect(status) {
        while (status == "PLAYING") {
            wheelAngle = (wheelAngle + 3.2f) % 360f
            delay(16L)
        }
    }

    fun reset() {
        embeddedAngles.clear()
        score = 0
        knivesRemaining = 7
        status = "PLAYING"
        rewarded = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScoreBanner(
            leftLabel = "Score: $score",
            rightLabel = "Knives Left: $knivesRemaining",
            hint = "Tap the board to land 7 knives without colliding!"
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = ForestGreenDark),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(status) {
                    detectTapGestures {
                        if (status != "PLAYING") return@detectTapGestures
                        val hitAngle = ((90f - wheelAngle) % 360f + 360f) % 360f
                        val collision = embeddedAngles.any { existing ->
                            val diff = abs(existing - hitAngle).let { if (it > 180f) 360f - it else it }
                            diff < 22f
                        }
                        if (collision) {
                            status = "LOST"
                        } else {
                            embeddedAngles.add(hitAngle)
                            score += 10
                            knivesRemaining -= 1
                            if (knivesRemaining <= 0) {
                                status = "WON"
                                if (!rewarded) {
                                    rewarded = true
                                    onWin()
                                }
                            }
                        }
                    }
                }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height * 0.42f)
                    val radius = size.minDimension * 0.22f

                    // Embedded knives
                    embeddedAngles.forEach { relAngle ->
                        val rad = Math.toRadians((relAngle + wheelAngle).toDouble())
                        val start = Offset(
                            center.x + (radius * 0.85f * cos(rad)).toFloat(),
                            center.y + (radius * 0.85f * sin(rad)).toFloat()
                        )
                        val end = Offset(
                            center.x + ((radius + 78f) * cos(rad)).toFloat(),
                            center.y + ((radius + 78f) * sin(rad)).toFloat()
                        )
                        drawLine(color = Color.White, start = start, end = end, strokeWidth = 10f)
                    }

                    // Spinning timber-mint target
                    drawCircle(color = EmeraldBright, radius = radius, center = center)
                    drawCircle(color = ForestGreenPrimary, radius = radius * 0.72f, center = center)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.4f),
                        radius = radius,
                        center = center,
                        style = Stroke(width = 6f)
                    )

                    // Next knife ready at bottom
                    if (status == "PLAYING") {
                        val knifeTop = Offset(size.width / 2f, size.height * 0.82f)
                        val knifeBottom = Offset(size.width / 2f, size.height * 0.92f)
                        drawLine(color = GoldReward, start = knifeTop, end = knifeBottom, strokeWidth = 14f)
                    }
                }
            }
        }

        if (status != "PLAYING") {
            MiniGameResultBar(
                won = status == "WON",
                summary = if (status == "WON") "All 7 knives landed! +15 Winning Points added." else "Knife collided! Scored $score pts.",
                onPlayAgain = ::reset,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun EightBallMiniGame(
    onWin: () -> Unit,
    onExit: () -> Unit
) {
    var aimAngle by remember { mutableFloatStateOf(-90f) }
    var aimDir by remember { mutableFloatStateOf(1f) }
    var shotsLeft by remember { mutableIntStateOf(6) }
    var potted by remember { mutableIntStateOf(0) }
    var targetX by remember { mutableFloatStateOf(0.5f) }
    var status by remember { mutableStateOf("PLAYING") }
    var rewarded by remember { mutableStateOf(false) }

    LaunchedEffect(status) {
        while (status == "PLAYING") {
            aimAngle += aimDir * 2.2f
            if (aimAngle > -42f) aimDir = -1f
            if (aimAngle < -138f) aimDir = 1f
            delay(16L)
        }
    }

    fun reset() {
        shotsLeft = 6
        potted = 0
        targetX = 0.5f
        status = "PLAYING"
        rewarded = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScoreBanner(
            leftLabel = "Potted: $potted / 3",
            rightLabel = "Shots Left: $shotsLeft",
            hint = "Tap Shoot when the cue line aligns with the 8-ball!"
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0B462E)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Table rails & pockets
                drawRoundRect(
                    color = Color(0xFF3E2723),
                    size = size,
                    cornerRadius = CornerRadius(32f, 32f),
                    style = Stroke(width = 24f)
                )
                drawCircle(color = Color.Black, radius = 30f, center = Offset(38f, 38f))
                drawCircle(color = Color.Black, radius = 30f, center = Offset(size.width - 38f, 38f))
                drawCircle(color = Color.Black, radius = 30f, center = Offset(size.width / 2f, 32f))

                // Target 8-ball
                val targetCenter = Offset(size.width * targetX, size.height * 0.28f)
                drawCircle(color = Color.Black, radius = 32f, center = targetCenter)
                drawCircle(color = Color.White, radius = 12f, center = targetCenter)

                // Cue ball + aim line
                val cueCenter = Offset(size.width / 2f, size.height * 0.78f)
                val rad = Math.toRadians(aimAngle.toDouble())
                val aimEnd = Offset(
                    cueCenter.x + (size.height * 0.55f * cos(rad)).toFloat(),
                    cueCenter.y + (size.height * 0.55f * sin(rad)).toFloat()
                )
                drawLine(color = EmeraldBright.copy(alpha = 0.75f), start = cueCenter, end = aimEnd, strokeWidth = 5f)
                drawCircle(color = Color.White, radius = 26f, center = cueCenter)
            }
        }

        if (status == "PLAYING") {
            Button(
                onClick = {
                    val idealAngle = Math.toDegrees(
                        kotlin.math.atan2(
                            (0.28f - 0.78f).toDouble(),
                            (targetX - 0.5f).toDouble()
                        )
                    ).toFloat()
                    val diff = abs(aimAngle - idealAngle)
                    shotsLeft -= 1
                    if (diff < 14f) {
                        potted += 1
                        targetX = listOf(0.25f, 0.5f, 0.75f).random()
                    }
                    if (potted >= 3) {
                        status = "WON"
                        if (!rewarded) {
                            rewarded = true
                            onWin()
                        }
                    } else if (shotsLeft <= 0) {
                        status = "LOST"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Shoot Cue Ball", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            MiniGameResultBar(
                won = status == "WON",
                summary = if (status == "WON") "Clean 3-ball clearance! +15 Winning Points added." else "Out of shots ($potted/3 potted).",
                onPlayAgain = ::reset,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun CarromFlickMiniGame(
    onWin: () -> Unit,
    onExit: () -> Unit
) {
    var strikerPos by remember { mutableFloatStateOf(0.5f) }
    var sliderDir by remember { mutableFloatStateOf(1f) }
    var score by remember { mutableIntStateOf(0) }
    var turnsLeft by remember { mutableIntStateOf(5) }
    var status by remember { mutableStateOf("PLAYING") }
    var rewarded by remember { mutableStateOf(false) }

    LaunchedEffect(status) {
        while (status == "PLAYING") {
            strikerPos += sliderDir * 0.02f
            if (strikerPos > 0.85f) sliderDir = -1f
            if (strikerPos < 0.15f) sliderDir = 1f
            delay(20L)
        }
    }

    fun reset() {
        score = 0
        turnsLeft = 5
        status = "PLAYING"
        rewarded = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScoreBanner(
            leftLabel = "Score: $score / 60",
            rightLabel = "Strikes Left: $turnsLeft",
            hint = "Flick when the striker aligns with the Red Queen or center cluster!"
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF5E6CA)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRoundRect(
                    color = Color(0xFF5D4037),
                    size = size,
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 24f)
                )
                // Center circle & coins
                val center = Offset(size.width / 2f, size.height * 0.45f)
                drawCircle(color = Color(0xFFB91C1C), radius = 84f, center = center, style = Stroke(width = 4f))
                drawCircle(color = Color(0xFFDC2626), radius = 26f, center = center) // Red Queen
                drawCircle(color = Color.White, radius = 22f, center = Offset(center.x - 42f, center.y - 24f))
                drawCircle(color = Color(0xFF1F2937), radius = 22f, center = Offset(center.x + 42f, center.y - 24f))

                // Baseline & striker
                val baseY = size.height * 0.82f
                drawLine(
                    color = Color(0xFF78350F),
                    start = Offset(size.width * 0.14f, baseY),
                    end = Offset(size.width * 0.86f, baseY),
                    strokeWidth = 6f
                )
                drawCircle(
                    color = ForestGreenPrimary,
                    radius = 28f,
                    center = Offset(size.width * strikerPos, baseY)
                )
            }
        }

        if (status == "PLAYING") {
            Button(
                onClick = {
                    turnsLeft -= 1
                    val dist = abs(strikerPos - 0.5f)
                    score += when {
                        dist < 0.08f -> 30
                        dist < 0.18f -> 20
                        else -> 10
                    }
                    if (score >= 60) {
                        status = "WON"
                        if (!rewarded) {
                            rewarded = true
                            onWin()
                        }
                    } else if (turnsLeft <= 0) {
                        status = "LOST"
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
            ) {
                Text("Flick Striker", style = MaterialTheme.typography.titleMedium)
            }
        } else {
            MiniGameResultBar(
                won = status == "WON",
                summary = if (status == "WON") "Queen covered! Scored $score pts (+15 Winning Points)." else "Scored $score/60 pts.",
                onPlayAgain = ::reset,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun RailRushMiniGame(
    onWin: () -> Unit,
    onExit: () -> Unit
) {
    var playerLane by remember { mutableIntStateOf(1) } // 0, 1, 2
    var obstacleLane by remember { mutableIntStateOf(0) }
    var coinLane by remember { mutableIntStateOf(2) }
    var obstacleY by remember { mutableFloatStateOf(0f) }
    var score by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(15) }
    var status by remember { mutableStateOf("PLAYING") }
    var rewarded by remember { mutableStateOf(false) }

    LaunchedEffect(status) {
        var tick = 0
        while (status == "PLAYING") {
            obstacleY += 0.032f
            if (obstacleY in 0.72f..0.86f) {
                if (playerLane == obstacleLane) {
                    status = "LOST"
                } else if (playerLane == coinLane) {
                    score += 10
                    coinLane = -1
                }
            }
            if (obstacleY > 1f) {
                obstacleY = 0f
                obstacleLane = Random.nextInt(3)
                coinLane = (obstacleLane + 1) % 3
                score += 5
            }
            tick += 1
            if (tick % 30 == 0) {
                secondsLeft -= 1
                if (secondsLeft <= 0) {
                    status = "WON"
                    if (!rewarded) {
                        rewarded = true
                        onWin()
                    }
                }
            }
            delay(33L)
        }
    }

    fun reset() {
        playerLane = 1
        obstacleY = 0f
        score = 0
        secondsLeft = 15
        status = "PLAYING"
        rewarded = false
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScoreBanner(
            leftLabel = "Score: $score",
            rightLabel = "${secondsLeft}s left",
            hint = "Switch rails to dodge red barriers and grab gold mints!"
        )

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF102A20)),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val laneWidth = size.width / 3f
                for (i in 1..2) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.25f),
                        start = Offset(laneWidth * i, 0f),
                        end = Offset(laneWidth * i, size.height),
                        strokeWidth = 4f
                    )
                }

                // Barrier
                drawRoundRect(
                    color = Color(0xFFEF4444),
                    topLeft = Offset(obstacleLane * laneWidth + 24f, obstacleY * size.height),
                    size = Size(laneWidth - 48f, 34f),
                    cornerRadius = CornerRadius(12f, 12f)
                )

                // Gold Mint
                if (coinLane in 0..2) {
                    drawCircle(
                        color = GoldReward,
                        radius = 22f,
                        center = Offset(coinLane * laneWidth + laneWidth / 2f, obstacleY * size.height + 17f)
                    )
                }

                // Player Cart
                drawRoundRect(
                    color = EmeraldBright,
                    topLeft = Offset(playerLane * laneWidth + 26f, size.height * 0.78f),
                    size = Size(laneWidth - 52f, 64f),
                    cornerRadius = CornerRadius(16f, 16f)
                )
            }
        }

        if (status == "PLAYING") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Left", "Center", "Right").forEachIndexed { idx, label ->
                    Button(
                        onClick = { playerLane = idx },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (playerLane == idx) ForestGreenPrimary else MintContainer,
                            contentColor = if (playerLane == idx) Color.White else ForestGreenPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                    ) {
                        Text(label)
                    }
                }
            }
        } else {
            MiniGameResultBar(
                won = status == "WON",
                summary = if (status == "WON") "Survived the 15s rush with $score pts! +15 Winning Points." else "Hit a rail barrier at $score pts.",
                onPlayAgain = ::reset,
                onExit = onExit
            )
        }
    }
}

@Composable
private fun MatchPreviewSimulator(
    game: SkillGame,
    onWin: () -> Unit,
    onExit: () -> Unit
) {
    var yourScore by remember { mutableIntStateOf(0) }
    var rivalScore by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    var status by remember { mutableStateOf("READY") } // READY, PLAYING, WON, LOST
    var rewarded by remember { mutableStateOf(false) }

    LaunchedEffect(status) {
        if (status == "PLAYING") {
            while (progress < 1f && status == "PLAYING") {
                delay(120L)
                progress = (progress + 0.04f).coerceAtMost(1f)
                rivalScore += Random.nextInt(1, 5)
            }
            if (status == "PLAYING") {
                if (yourScore >= rivalScore) {
                    status = "WON"
                    if (!rewarded) {
                        rewarded = true
                        onWin()
                    }
                } else {
                    status = "LOST"
                }
            }
        }
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(shape = CircleShape, color = MintContainer) {
                Text(
                    text = "PRACTICE DUEL PREVIEW",
                    style = MaterialTheme.typography.labelSmall,
                    color = ForestGreenPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
            Text(
                text = game.howToWin,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("You", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "$yourScore",
                        style = MaterialTheme.typography.displaySmall,
                        color = ForestGreenPrimary
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Rival Bot", style = MaterialTheme.typography.labelMedium)
                    Text(
                        "$rivalScore",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                color = ForestGreenPrimary,
                trackColor = MintContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
            )

            when (status) {
                "READY" -> Button(
                    onClick = {
                        yourScore = 0
                        rivalScore = 0
                        progress = 0f
                        rewarded = false
                        status = "PLAYING"
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text("Start 3-Second Skill Sprint")
                }

                "PLAYING" -> Button(
                    onClick = { yourScore += Random.nextInt(4, 9) },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBright, contentColor = ForestGreenDark),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                ) {
                    Text("TAP TO SCORE!", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                else -> MiniGameResultBar(
                    won = status == "WON",
                    summary = if (status == "WON") "Victory $yourScore - $rivalScore! +15 Winning Points added." else "Rival edged ahead $rivalScore - $yourScore.",
                    onPlayAgain = {
                        yourScore = 0
                        rivalScore = 0
                        progress = 0f
                        rewarded = false
                        status = "PLAYING"
                    },
                    onExit = onExit
                )
            }
        }
    }
}

@Composable
private fun ScoreBanner(
    leftLabel: String,
    rightLabel: String,
    hint: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MintContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(leftLabel, style = MaterialTheme.typography.titleSmall, color = ForestGreenPrimary)
                Text(rightLabel, style = MaterialTheme.typography.titleSmall, color = ForestGreenDark)
            }
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun MiniGameResultBar(
    won: Boolean,
    summary: String,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (won) MintContainer else MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = null,
                    tint = if (won) ForestGreenPrimary else MaterialTheme.colorScheme.error
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (won) ForestGreenDark else MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onExit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Back to Games")
                }
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Play Again")
                }
            }
        }
    }
}
