package com.example.ui.games

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCard
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material.icons.rounded.SportsCricket
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Train
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppNotification
import com.example.model.EightGamesCatalog
import com.example.model.SkillGame
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.ForestGreenDeep
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldReward
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintContainerSoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesTabScreen(
    profileState: UiState<UserProfile?>,
    notifications: List<AppNotification>,
    isBusy: Boolean,
    onAddBalanceClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onClaimThreePointsClick: () -> Unit,
    onOpenContestsClick: (String?) -> Unit,
    onMarkNotificationsRead: () -> Unit,
    onPlayGameClick: (SkillGame) -> Unit
) {
    val context = LocalContext.current
    val profile = (profileState as? UiState.Success)?.data
    var selectedRulesGame by remember { mutableStateOf<SkillGame?>(null) }
    var showNotificationsSheet by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. My Wallet Gradient Card
            item {
                MyWalletCard(
                    balanceRs = profile?.walletBalanceRs ?: 0.0,
                    freePoints = profile?.freePoints ?: 0L,
                    winningPoints = profile?.winningPoints ?: 0.0,
                    lastClaimEpochMs = profile?.lastClaimEpochMs ?: 0L,
                    displayName = profile?.displayName ?: "ArenaPlayer",
                    unreadCount = notifications.count { it.isUnread },
                    isBusy = isBusy,
                    onAddBalanceClick = onAddBalanceClick,
                    onWithdrawClick = onWithdrawClick,
                    onClaimThreePointsClick = onClaimThreePointsClick,
                    onNotificationsClick = {
                        onMarkNotificationsRead()
                        showNotificationsSheet = true
                    }
                )
            }

            // 2. Game Contests Highlight Banner
            item {
                GameContestsHighlightBanner(
                    onOpenClick = { onOpenContestsClick(null) }
                )
            }

            // 3. Connect with ArenaMint Social Sharing Section
            item {
                ConnectSocialCard(
                    onShareClick = { shareArenaMint(context) },
                    onMessengerClick = { openSocialLink(context, "https://m.me/") },
                    onTikTokClick = { openSocialLink(context, "https://www.tiktok.com/") }
                )
            }

            // 4. Explore All Eight Games Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Explore all eight games",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Play free skill rounds or join live contests",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MintContainer
                    ) {
                        Text(
                            text = "8 TITLES",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestGreenPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // 5. Eight Rich Game Cards
            items(EightGamesCatalog.games, key = { it.id }) { game ->
                SkillGameCard(
                    game = game,
                    onRulesClick = { selectedRulesGame = game },
                    onContestsClick = { onOpenContestsClick(game.id) },
                    onFreePlayClick = { onPlayGameClick(game) }
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (selectedRulesGame != null) {
        val game = selectedRulesGame!!
        ModalBottomSheet(
            onDismissRequest = { selectedRulesGame = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GameIconBadge(gameId = game.id, size = 48.dp)
                    Column {
                        Text(
                            text = "${game.title} Rules",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${game.playersRange} • ${game.durationFormat}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MintContainerSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "HOW TO WIN",
                            style = MaterialTheme.typography.labelSmall,
                            color = ForestGreenPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = game.howToWin,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                game.rules.forEachIndexed { idx, rule ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = ForestGreenPrimary,
                            modifier = Modifier.size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                        Text(
                            text = rule,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            selectedRulesGame = null
                            onOpenContestsClick(game.id)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("View Contests")
                    }
                    Button(
                        onClick = {
                            selectedRulesGame = null
                            onPlayGameClick(game)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Free Play")
                    }
                }
            }
        }
    }

    if (showNotificationsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showNotificationsSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Notifications",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (notifications.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MintContainerSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No notifications yet. Wallet deposits, free point claims, contests, and match updates will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    notifications.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MintContainerSoft,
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
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ForestGreenDeep
                                    )
                                    Text(
                                        text = item.timestampLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = item.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MyWalletCard(
    balanceRs: Double,
    freePoints: Long,
    winningPoints: Double,
    lastClaimEpochMs: Long,
    displayName: String,
    unreadCount: Int,
    isBusy: Boolean,
    onAddBalanceClick: () -> Unit,
    onWithdrawClick: () -> Unit,
    onClaimThreePointsClick: () -> Unit,
    onNotificationsClick: () -> Unit
) {
    val dailyCooldownMs = 24L * 60L * 60L * 1000L
    var cooldownRemainingSec by remember(lastClaimEpochMs) {
        val elapsed = (System.currentTimeMillis() - lastClaimEpochMs).coerceAtLeast(0L)
        val initial = if (lastClaimEpochMs > 0L && elapsed < dailyCooldownMs) {
            ((dailyCooldownMs - elapsed + 999L) / 1000L).coerceAtLeast(1L)
        } else {
            0L
        }
        mutableLongStateOf(initial)
    }

    LaunchedEffect(lastClaimEpochMs) {
        if (lastClaimEpochMs <= 0L) {
            cooldownRemainingSec = 0L
            return@LaunchedEffect
        }
        while (true) {
            val elapsed = (System.currentTimeMillis() - lastClaimEpochMs).coerceAtLeast(0L)
            if (elapsed >= dailyCooldownMs) {
                cooldownRemainingSec = 0L
                break
            }
            cooldownRemainingSec = ((dailyCooldownMs - elapsed + 999L) / 1000L).coerceAtLeast(1L)
            delay(1000L)
        }
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(ForestGreenPrimary, ForestGreenDark, ForestGreenDeep)
                    )
                )
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "My Wallet",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Offline Wallet • $displayName",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onNotificationsClick,
                        modifier = Modifier.testTag("notifications_button")
                    ) {
                        Box {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                            if (unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .align(Alignment.TopEnd)
                                        .clip(CircleShape)
                                        .background(EmeraldBright)
                                )
                            }
                        }
                    }
                }

                // Balance and Free Points split strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Balance",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = "Rs ${"%.2f".format(balanceRs)}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                modifier = Modifier.testTag("wallet_balance_text")
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Free Points",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Text(
                                text = "$freePoints",
                                style = MaterialTheme.typography.headlineSmall,
                                color = EmeraldBright,
                                modifier = Modifier.testTag("wallet_points_text")
                            )
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddBalanceClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = ForestGreenPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_balance_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddCard,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Add balance",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Button(
                        onClick = onClaimThreePointsClick,
                        enabled = !isBusy && cooldownRemainingSec == 0L,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldBright,
                            contentColor = ForestGreenDeep,
                            disabledContainerColor = Color.White.copy(alpha = 0.18f),
                            disabledContentColor = Color.White.copy(alpha = 0.88f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("claim_points_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val claimLabel = if (cooldownRemainingSec > 0L) {
                            val h = cooldownRemainingSec / 3600L
                            val m = (cooldownRemainingSec % 3600L) / 60L
                            val s = cooldownRemainingSec % 60L
                            "Next %02d:%02d:%02d".format(h, m, s)
                        } else {
                            "Claim 3 points"
                        }
                        Text(
                            text = claimLabel,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                OutlinedButton(
                    onClick = onWithdrawClick,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.08f),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("wallet_withdraw_balance_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = EmeraldBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Withdraw balance",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "Win: ${"%.2f".format(winningPoints)} Pts",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldBright
                    )
                }
            }
        }
    }
}

@Composable
private fun GameContestsHighlightBanner(
    onOpenClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MintContainer),
        border = BorderStroke(1.dp, EmeraldVibrant.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_contests_banner),
                        contentDescription = "Game contests banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Game contests",
                        style = MaterialTheme.typography.titleMedium,
                        color = ForestGreenDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Challenge friends & win Rs or Points",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onOpenClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForestGreenPrimary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("open_contests_banner_button")
            ) {
                Text("Open", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun ConnectSocialCard(
    onShareClick: () -> Unit,
    onMessengerClick: () -> Unit,
    onTikTokClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Connect with ArenaMint",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SocialQuickButton(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    onClick = onShareClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("social_share_button")
                )
                SocialQuickButton(
                    icon = Icons.Rounded.ChatBubbleOutline,
                    label = "Messenger",
                    onClick = onMessengerClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("social_messenger_button")
                )
                SocialQuickButton(
                    icon = Icons.Rounded.MusicNote,
                    label = "TikTok",
                    onClick = onTikTokClick,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("social_tiktok_button")
                )
            }
        }
    }
}

@Composable
private fun SocialQuickButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MintContainerSoft,
            contentColor = ForestGreenPrimary
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
        modifier = modifier.height(48.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SkillGameCard(
    game: SkillGame,
    onRulesClick: () -> Unit,
    onContestsClick: () -> Unit,
    onFreePlayClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("game_card_${game.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameIconBadge(gameId = game.id, size = 54.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = game.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        if (game.miniGameKind != com.example.model.MiniGameKind.MATCH_PREVIEW) {
                            Surface(
                                shape = CircleShape,
                                color = GoldContainer
                            ) {
                                Text(
                                    text = "PLAYABLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldReward,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = game.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetadataPill(icon = Icons.Rounded.Groups, text = game.playersRange)
                        MetadataPill(icon = Icons.Rounded.Timer, text = game.durationFormat)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRulesClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(48.dp)
                        .testTag("rules_btn_${game.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rules", style = MaterialTheme.typography.labelMedium)
                }
                FilledTonalButton(
                    onClick = onContestsClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MintContainer,
                        contentColor = ForestGreenPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1.05f)
                        .height(48.dp)
                        .testTag("contests_btn_${game.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Contests", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                    onClick = onFreePlayClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForestGreenPrimary,
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.15f)
                        .height(48.dp)
                        .testTag("free_play_btn_${game.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "Free Play",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MetadataPill(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ForestGreenPrimary,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun GameIconBadge(gameId: String, size: androidx.compose.ui.unit.Dp = 48.dp) {
    val (icon, tint, bg) = when (gameId) {
        "rail_rush_3d" -> Triple(Icons.Rounded.Train, Color(0xFF0F4C3A), Color(0xFFD8F3DC))
        "hill_rush" -> Triple(Icons.Rounded.DirectionsCar, Color(0xFFB45309), Color(0xFFFEF3C7))
        "8_ball_pool" -> Triple(Icons.Rounded.RadioButtonChecked, Color(0xFF1E293B), Color(0xFFE2E8F0))
        "carrom_freestyle" -> Triple(Icons.Rounded.SportsBaseball, Color(0xFF9F1239), Color(0xFFFFE4E6))
        "knife_up" -> Triple(Icons.Rounded.Bolt, Color(0xFF047857), Color(0xFFD1FAE5))
        "ludo_blitz" -> Triple(Icons.Rounded.Casino, Color(0xFF6D28D9), Color(0xFFEDE9FE))
        "archery_pro" -> Triple(Icons.Rounded.TrackChanges, Color(0xFF0369A1), Color(0xFFE0F2FE))
        "cricket_clash" -> Triple(Icons.Rounded.SportsCricket, Color(0xFF15803D), Color(0xFFDCFCE7))
        else -> Triple(Icons.Rounded.SportsEsports, ForestGreenPrimary, MintContainer)
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        modifier = Modifier.size(size)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(size * 0.52f)
            )
        }
    }
}

private fun shareArenaMint(context: Context) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(
            Intent.EXTRA_TEXT,
            "Join me on ArenaMint! Play 8 skill games, join Free Fire custom rooms, and win points."
        )
    }
    context.startActivity(Intent.createChooser(intent, "Share ArenaMint"))
}

private fun openSocialLink(context: Context, url: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    runCatching { context.startActivity(intent) }
}
