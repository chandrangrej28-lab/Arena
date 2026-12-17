package com.example.ui.freefire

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Save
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EntryType
import com.example.model.FreeFireRoom
import com.example.model.RoomCategory
import com.example.model.RoomStatus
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

@Composable
fun FreeFireTabScreen(
    currentUserId: String,
    profileState: UiState<UserProfile?>,
    openRoomsState: UiState<List<FreeFireRoom>>,
    myRoomsState: UiState<List<FreeFireRoom>>,
    isBusy: Boolean,
    onSaveUid: (String, () -> Unit) -> Unit,
    onCreateRoom: (RoomCategory, String, String, EntryType, String, Int, () -> Unit) -> Unit,
    onJoinRoom: (FreeFireRoom) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val savedUid = profile?.freeFireUid ?: ""
    var uidInput by remember(savedUid) { mutableStateOf(savedUid) }
    var isEditingUid by remember { mutableStateOf(savedUid.isBlank()) }

    LaunchedEffect(savedUid) {
        if (savedUid.isNotBlank()) {
            uidInput = savedUid
            isEditingUid = false
        }
    }

    var selectedSubTab by remember { mutableIntStateOf(0) } // 0 = CS Rooms, 1 = Full Map Rooms
    var showCreateSheet by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header Banner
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
                            painter = painterResource(id = R.drawable.img_freefire_banner),
                            contentDescription = "Free Fire Matches banner",
                            contentScale = ContentScale.Crop,
                            alpha = 0.28f,
                            modifier = Modifier.matchParentSize()
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Free Fire Matches",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Create, join and settle skill contests",
                                style = MaterialTheme.typography.bodyMedium,
                                color = EmeraldBright
                            )
                        }
                    }
                }
            }

            // 2. Free Fire UID Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Free Fire UID",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (savedUid.isBlank()) "Required to enter custom rooms" else "Synced to your ArenaMint profile",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!isEditingUid && savedUid.isNotBlank()) {
                                IconButton(
                                    onClick = { isEditingUid = true },
                                    modifier = Modifier.testTag("edit_ff_uid_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "Edit Free Fire UID",
                                        tint = ForestGreenPrimary
                                    )
                                }
                            }
                        }

                        if (isEditingUid || savedUid.isBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = uidInput,
                                    onValueChange = { uidInput = it.filter { ch -> ch.isDigit() }.take(20) },
                                    placeholder = { Text("Enter 8-12 digit UID") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("ff_uid_input")
                                )
                                Button(
                                    onClick = {
                                        onSaveUid(uidInput) { isEditingUid = false }
                                    },
                                    enabled = !isBusy && uidInput.length >= 5,
                                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("save_ff_uid_button")
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Save")
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MintContainerSoft,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldVibrant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "UID: $savedUid",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ForestGreenDeep
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Create a contest CTA
            item {
                Button(
                    onClick = { showCreateSheet = true },
                    colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_ff_contest_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create a contest", style = MaterialTheme.typography.titleSmall)
                }
            }

            // 4. Sub-tabs: CS Rooms | Full Map Rooms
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
                        text = { Text("CS Rooms", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("ff_tab_cs_rooms")
                    )
                    Tab(
                        selected = selectedSubTab == 1,
                        onClick = { selectedSubTab = 1 },
                        text = { Text("Full Map Rooms", style = MaterialTheme.typography.labelLarge) },
                        modifier = Modifier.testTag("ff_tab_full_map")
                    )
                }
            }

            // 5. Match Listings
            val targetCategory = if (selectedSubTab == 0) RoomCategory.CS_ROOM else RoomCategory.FULL_MAP
            when (openRoomsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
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
                                text = openRoomsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    val myRooms = (myRoomsState as? UiState.Success)?.data ?: emptyList()
                    val combined = (openRoomsState.data + myRooms)
                        .distinctBy { it.id }
                        .filter { it.categoryEnum == targetCategory }

                    if (combined.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.MilitaryTech,
                                        contentDescription = null,
                                        tint = ForestGreenPrimary,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text("No ${targetCategory.label} open yet", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Tap \"Create a contest\" above to host a custom match.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(combined, key = { it.id }) { room ->
                            FreeFireMatchCard(
                                room = room,
                                currentUserId = currentUserId,
                                isBusy = isBusy,
                                onJoinClick = { onJoinRoom(room) }
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(10.dp)) }
        }
    }

    if (showCreateSheet) {
        CreateFreeFireRoomSheet(
            initialCategory = if (selectedSubTab == 0) RoomCategory.CS_ROOM else RoomCategory.FULL_MAP,
            isBusy = isBusy,
            onDismiss = { showCreateSheet = false },
            onSubmit = { category, mode, format, entryType, entryPts, maxPlayers ->
                onCreateRoom(category, mode, format, entryType, entryPts, maxPlayers) {
                    showCreateSheet = false
                    selectedSubTab = if (category == RoomCategory.CS_ROOM) 0 else 1
                }
            }
        )
    }
}

@Composable
private fun FreeFireMatchCard(
    room: FreeFireRoom,
    currentUserId: String,
    isBusy: Boolean,
    onJoinClick: () -> Unit
) {
    val alreadyJoined = currentUserId in room.participantIds
    val isPaid = room.entryTypeEnum == EntryType.PAID

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ff_room_card_${room.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tag + Status Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (isPaid) GoldContainer else MintContainer
                    ) {
                        Text(
                            text = room.entryTypeEnum.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isPaid) GoldReward else ForestGreenPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MintContainerSoft
                    ) {
                        Text(
                            text = room.statusEnum.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldVibrant,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = room.creatorHandle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Mode & Format
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${room.modeTitle} • ${room.formatLabel}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Room Code: ${room.roomCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = ForestGreenPrimary
                )
            }

            // Entry & Prize Points + Slots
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
                        Text("Entry", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.2f".format(room.entryPoints)} Points", style = MaterialTheme.typography.titleSmall)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GoldContainer,
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("Prize", style = MaterialTheme.typography.labelSmall, color = Color(0xFF92400E))
                        Text("${"%.2f".format(room.prizePoints)} Points", style = MaterialTheme.typography.titleSmall, color = GoldReward, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = ForestGreenPrimary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "${room.currentPlayers}/${room.maxPlayers} joined",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Button(
                    onClick = onJoinClick,
                    enabled = !isBusy && !alreadyJoined && room.statusEnum == RoomStatus.OPEN && room.currentPlayers < room.maxPlayers,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (alreadyJoined) EmeraldVibrant else ForestGreenPrimary
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("join_ff_room_btn_${room.id}")
                ) {
                    Text(
                        text = if (alreadyJoined) "Joined" else "Join Match",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreateFreeFireRoomSheet(
    initialCategory: RoomCategory,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (RoomCategory, String, String, EntryType, String, Int) -> Unit
) {
    var category by remember { mutableStateOf(initialCategory) }
    var modeTitle by remember(category) {
        mutableStateOf(if (category == RoomCategory.CS_ROOM) "Clash Squad" else "Bermuda Classic")
    }
    var formatLabel by remember(category) {
        mutableStateOf(if (category == RoomCategory.CS_ROOM) "4v4 / 3v3 / 2v2 • Match Winner" else "Squad • Booyah Winner")
    }
    var entryType by remember { mutableStateOf(EntryType.PAID) }
    var entryPointsText by remember { mutableStateOf("10") }
    var maxPlayers by remember { mutableIntStateOf(2) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Host Free Fire Match", style = MaterialTheme.typography.titleLarge)

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                RoomCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ForestGreenPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val modes = if (category == RoomCategory.CS_ROOM) {
                    listOf("Clash Squad" to "4v4 / 3v3 / 2v2 • Match Winner", "Lone Wolf" to "1v1 • Match Winner")
                } else {
                    listOf("Bermuda Classic" to "Squad • Booyah Winner", "Purgatory Solo" to "Solo • Top 3 Kills + Rank")
                }
                modes.forEach { (m, f) ->
                    FilterChip(
                        selected = modeTitle == m,
                        onClick = {
                            modeTitle = m
                            formatLabel = f
                        },
                        label = { Text(m) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = entryType == EntryType.PAID,
                    onClick = { entryType = EntryType.PAID },
                    label = { Text("PAID") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ForestGreenPrimary,
                        selectedLabelColor = Color.White
                    )
                )
                FilterChip(
                    selected = entryType == EntryType.FREE_POINTS,
                    onClick = { entryType = EntryType.FREE_POINTS },
                    label = { Text("FREE POINTS") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ForestGreenPrimary,
                        selectedLabelColor = Color.White
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = entryPointsText,
                    onValueChange = { entryPointsText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Entry Points") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Slots: $maxPlayers", style = MaterialTheme.typography.labelMedium)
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

            Button(
                onClick = { onSubmit(category, modeTitle, formatLabel, entryType, entryPointsText, maxPlayers) },
                enabled = !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = ForestGreenPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_ff_room_button")
            ) {
                Text("Create Custom Match")
            }
        }
    }
}
