package com.example.ui.contests

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ContestStatus
import com.example.model.EightGamesCatalog
import com.example.model.EntryType
import com.example.model.SkillContest
import com.example.model.SkillGame
import com.example.model.UiState
import com.example.ui.games.GameIconBadge
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldVibrant
import com.example.ui.theme.ForestGreenDark
import com.example.ui.theme.ForestGreenDeep
import com.example.ui.theme.ForestGreenPrimary
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldReward
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintContainerSoft
import com.example.viewmodel.ConnectionStatus
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameContestsScreen(
    currentUserId: String,
    initialGameFilterId: String?,
    connectionStatus: ConnectionStatus,
    openContestsState: UiState<List<SkillContest>>,
    myContestsState: UiState<List<SkillContest>>,
    isBusy: Boolean,
    onBackClick: () -> Unit,
    onCreateContest: (SkillGame, EntryType, String, Int, String, () -> Unit) -> Unit,
    onJoinContest: (SkillContest) -> Unit,
    onSettleContest: (SkillContest) -> Unit
) {
    BackHandler { onBackClick() }

    val context = LocalContext.current
    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = Find contests, 1 = My contests
    var gameFilterId by remember(initialGameFilterId) { mutableStateOf(initialGameFilterId) }
    var showCreateSheet by remember { mutableStateOf(false) }

    // Live countdown ticker
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            nowMs = System.currentTimeMillis()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Game Contests",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("contests_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header banner with live connection status
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.linearGradient(listOf(ForestGreenPrimary, ForestGreenDark))
                                )
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_contests_banner),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                alpha = 0.25f,
                                modifier = Modifier.matchParentSize()
                            )
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (connectionStatus == ConnectionStatus.READY) EmeraldBright else GoldReward
                                                )
                                        )
                                        Text(
                                            text = if (connectionStatus == ConnectionStatus.READY) "Ready to play" else "Connecting...",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                                Text(
                                    text = "Play your favorite games together",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White
                                )
                                Text(
                                    text = "Create custom prize contests or join open lobbies across all 8 skill games.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // Create a Contest Card
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MintContainer),
                        border = BorderStroke(1.dp, EmeraldVibrant.copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Create a contest",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ForestGreenDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Pick game, set Paid or Free Points & invite friends",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = { showCreateSheet = true },
                                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("create_contest_open_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Create")
                            }
                        }
                    }
                }

                // Sub-tabs: Find contests | My contests
                item {
                    TabRow(
                        selectedTabIndex = selectedSubTab,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = ForestGreenPrimary,
                        modifier = Modifier.clip(RoundedCornerShape(14.dp))
                    ) {
                        Tab(
                            selected = selectedSubTab == 0,
                            onClick = { selectedSubTab = 0 },
                            text = { Text("Find contests", style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.testTag("subtab_find_contests")
                        )
                        Tab(
                            selected = selectedSubTab == 1,
                            onClick = { selectedSubTab = 1 },
                            text = { Text("My contests", style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.testTag("subtab_my_contests")
                        )
                    }
                }

                // Game Filter Chips
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = gameFilterId == null,
                            onClick = { gameFilterId = null },
                            label = { Text("All Games") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForestGreenPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                        EightGamesCatalog.games.forEach { game ->
                            FilterChip(
                                selected = gameFilterId == game.id,
                                onClick = { gameFilterId = if (gameFilterId == game.id) null else game.id },
                                label = { Text(game.title) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ForestGreenPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                val activeState = if (selectedSubTab == 0) openContestsState else myContestsState
                when (activeState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = ForestGreenPrimary)
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.errorContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = activeState.message,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }

                    is UiState.Success -> {
                        val filtered = activeState.data.filter { contest ->
                            gameFilterId == null || contest.gameId == gameFilterId
                        }
                        if (filtered.isEmpty()) {
                            item {
                                EmptyContestsState(
                                    isMyTab = selectedSubTab == 1,
                                    onCreateClick = { showCreateSheet = true }
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { contest ->
                                ContestCard(
                                    contest = contest,
                                    currentUserId = currentUserId,
                                    nowMs = nowMs,
                                    isBusy = isBusy,
                                    onJoinClick = { onJoinContest(contest) },
                                    onSettleClick = { onSettleContest(contest) },
                                    onShareInvite = {
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Join my ${contest.gameTitle} contest on ArenaMint! Invite code: ${contest.inviteCode}"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Invite Players"))
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        CreateContestBottomSheet(
            initialGameId = gameFilterId,
            isBusy = isBusy,
            onDismiss = { showCreateSheet = false },
            onSubmit = { game, entryType, entryFee, maxPlayers, note ->
                onCreateContest(game, entryType, entryFee, maxPlayers, note) {
                    showCreateSheet = false
                    selectedSubTab = 1
                }
            }
        )
    }
}

@Composable
private fun ContestCard(
    contest: SkillContest,
    currentUserId: String,
    nowMs: Long,
    isBusy: Boolean,
    onJoinClick: () -> Unit,
    onSettleClick: () -> Unit,
    onShareInvite: () -> Unit
) {
    val alreadyJoined = currentUserId in contest.participantIds
    val remainingSec = ((contest.endsAtEpochMs - nowMs) / 1000L).coerceAtLeast(0L)
    val mins = remainingSec / 60L
    val secs = remainingSec % 60L
    val timeText = "${mins}:${secs.toString().padStart(2, '0')} left"
    val entryLabel = if (contest.entryTypeEnum == EntryType.PAID) {
        "Rs ${"%.0f".format(contest.entryFee)}"
    } else {
        "${"%.0f".format(contest.entryFee)} points"
    }
    val prizeLabel = if (contest.entryTypeEnum == EntryType.PAID) {
        "Rs ${"%.2f".format(contest.topPrize)}"
    } else {
        "${"%.0f".format(contest.topPrize)} points"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contest_card_${contest.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    GameIconBadge(gameId = contest.gameId, size = 44.dp)
                    Column {
                        Text(
                            text = contest.gameTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Host: ${contest.creatorName} • ${contest.inviteCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (contest.statusEnum == ContestStatus.OPEN) MintContainer else GoldContainer
                ) {
                    Text(
                        text = contest.statusEnum.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (contest.statusEnum == ContestStatus.OPEN) ForestGreenPrimary else GoldReward,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // HOW TO WIN summary
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MintContainerSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "HOW TO WIN",
                        style = MaterialTheme.typography.labelSmall,
                        color = ForestGreenPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = contest.howToWin,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Entry & Top Prize row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Entry fee", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(entryLabel, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Top prize", style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E))
                        Text(prizeLabel, style = MaterialTheme.typography.titleSmall, color = GoldReward, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Slot progress + countdown
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Groups, contentDescription = null, tint = ForestGreenPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            text = "${contest.currentPlayers} / ${contest.maxPlayers} players",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Rounded.Timer, contentDescription = null, tint = ForestGreenPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = ForestGreenPrimary
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = {
                        if (contest.maxPlayers > 0) contest.currentPlayers.toFloat() / contest.maxPlayers else 0f
                    },
                    color = ForestGreenPrimary,
                    trackColor = MintContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(CircleShape)
                )
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onShareInvite,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = "Invite", modifier = Modifier.size(18.dp))
                }
                if (alreadyJoined) {
                    Button(
                        onClick = onSettleClick,
                        enabled = !isBusy && contest.statusEnum != ContestStatus.COMPLETED,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldVibrant),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (contest.statusEnum == ContestStatus.COMPLETED) "Settled" else "Play & Claim Prize",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Button(
                        onClick = onJoinClick,
                        enabled = !isBusy && contest.statusEnum == ContestStatus.OPEN && contest.currentPlayers < contest.maxPlayers,
                        colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("join_contest_btn_${contest.id}")
                    ) {
                        Text("Join this contest", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyContestsState(
    isMyTab: Boolean,
    onCreateClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = ForestGreenPrimary,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (isMyTab) "No joined contests yet" else "No open contests match this filter",
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isMyTab) "Join an open contest or host your own match to track it here." else "Create a new contest and invite players to compete.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onCreateClick,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Create a contest")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateContestBottomSheet(
    initialGameId: String?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (SkillGame, EntryType, String, Int, String) -> Unit
) {
    var selectedGame by remember {
        mutableStateOf(
            if (initialGameId != null) EightGamesCatalog.byId(initialGameId) else EightGamesCatalog.games.first()
        )
    }
    var entryType by remember { mutableStateOf(EntryType.FREE_POINTS) }
    var entryFeeText by remember { mutableStateOf("1") }
    var maxPlayers by remember { mutableIntStateOf(2) }
    var inviteNote by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Create a Contest",
                style = MaterialTheme.typography.titleLarge
            )

            Text("Select Game", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EightGamesCatalog.games.forEach { game ->
                    FilterChip(
                        selected = selectedGame.id == game.id,
                        onClick = { selectedGame = game },
                        label = { Text(game.title) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Text("Entry Currency", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = entryType == EntryType.FREE_POINTS,
                    onClick = {
                        entryType = EntryType.FREE_POINTS
                        if (entryFeeText == "5" || entryFeeText.isBlank()) entryFeeText = "1"
                    },
                    label = { Text("Free Points") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ForestGreenPrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = entryType == EntryType.PAID,
                    onClick = {
                        entryType = EntryType.PAID
                        if (entryFeeText == "1" || entryFeeText.isBlank()) entryFeeText = "5"
                    },
                    label = { Text("Paid (Rs)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ForestGreenPrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = entryFeeText,
                    onValueChange = { entryFeeText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(if (entryType == EntryType.PAID) "Entry (Rs)" else "Entry (Points)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Players: $maxPlayers", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4, 8).forEach { count ->
                            FilterChip(
                                selected = maxPlayers == count,
                                onClick = { maxPlayers = count },
                                label = { Text("$count") }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = inviteNote,
                onValueChange = { inviteNote = it.take(50) },
                label = { Text("Invite note (optional)") },
                placeholder = { Text("e.g., Winner takes all!") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSubmit(selectedGame, entryType, entryFeeText, maxPlayers, inviteNote) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_create_contest_button")
            ) {
                Text("Create & Publish Contest")
            }
        }
    }
}
