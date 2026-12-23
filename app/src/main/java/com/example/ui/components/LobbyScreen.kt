package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import com.example.ui.theme.*

@Composable
fun LobbyScreen(
    lobby: LobbyState,
    onSetGameMode: (GameMode) -> Unit,
    onSetLocalName: (String) -> Unit,
    onSetLocalPet: (PetType) -> Unit,
    onSetLocalColor: (PlayerColorOption) -> Unit,
    onSetBotCount: (Int) -> Unit,
    onSetDifficulty: (AiDifficulty) -> Unit,
    onSetWinCondition: (WinConditionType) -> Unit,
    onSetRoundLimit: (Int) -> Unit,
    onSetStartingCash: (Int) -> Unit,
    onSetTaxRule: (TaxRule) -> Unit,
    onSetGameSpeed: (GameSpeed) -> Unit,
    onToggleSound: () -> Unit,
    onSetRoomName: (String) -> Unit,
    onStartHostingRoom: () -> Unit,
    onStopHostingRoom: () -> Unit,
    onAddHostBot: () -> Unit,
    onRemoveHostSeat: (Int) -> Unit,
    onResumeSavedHostMatch: () -> Unit,
    onRefreshRooms: () -> Unit,
    onJoinWifiRoom: (DiscoveredWifiRoom) -> Unit,
    onJoinWifiByIp: (String, String) -> Unit,
    onLeaveJoinedRoom: () -> Unit,
    onStartGame: () -> Unit
) {
    val mySeatIdx = if (lobby.isHostingRoom) 0 else lobby.assignedClientPlayerId
    val lockedPets = remember(lobby.wifiSeats, mySeatIdx) {
        lobby.wifiSeats.filter { it.seatIndex != mySeatIdx }.map { it.pet }.toSet()
    }
    val lockedColors = remember(lobby.wifiSeats, mySeatIdx) {
        lobby.wifiSeats.filter { it.seatIndex != mySeatIdx }.map { it.colorOption }.toSet()
    }

    var manualIp by remember { mutableStateOf("192.168.43.1") }
    var manualPort by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(FrameDark, EmeraldFeltDeep, FrameDark)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            LobbyHeroHeader(
                soundEnabled = lobby.soundEnabled,
                onToggleSound = onToggleSound
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Single Human Player Profile (One Mobile = One Human Player)
                item {
                    LocalProfileCard(
                        name = lobby.localPlayerName,
                        selectedPet = lobby.localPet,
                        selectedColor = lobby.localColor,
                        lockedPets = lockedPets,
                        lockedColors = lockedColors,
                        onNameChange = onSetLocalName,
                        onSelectPet = onSetLocalPet,
                        onSelectColor = onSetLocalColor
                    )
                }

                // 2. Mode Selector (Solo vs AI / Host on This Wi-Fi / Find Local Rooms)
                item {
                    LobbySectionCard(title = "খেলার মোড নির্বাচন", icon = Icons.Filled.SportsEsports) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameMode.entries.forEach { mode ->
                                val selected = lobby.gameMode == mode
                                ModeOptionRowChip(
                                    title = mode.labelBn,
                                    subtitle = mode.subtitleBn,
                                    icon = when (mode) {
                                        GameMode.SOLO_VS_AI -> Icons.Filled.SmartToy
                                        GameMode.HOST_WIFI -> Icons.Filled.WifiTethering
                                        GameMode.JOIN_WIFI -> Icons.Filled.WifiFind
                                    },
                                    selected = selected,
                                    onClick = { onSetGameMode(mode) },
                                    modifier = Modifier.testTag("mode_${mode.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Error Banner if any
                if (!lobby.wifiErrorBn.isNullOrBlank()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MoneyLossRed.copy(alpha = 0.22f))
                                .border(1.dp, MoneyLossRed, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                            Text(
                                text = lobby.wifiErrorBn,
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 12.5.sp,
                                color = WarmCreamText
                            )
                        }
                    }
                }

                // 3A. SOLO VS AI SETUP
                if (lobby.gameMode == GameMode.SOLO_VS_AI) {
                    item {
                        LobbySectionCard(title = "এআই প্রতিপক্ষ (১–৫টি বট)", icon = Icons.Filled.SmartToy) {
                            Text(
                                text = "এআই বটের সংখ্যা: ${lobby.botCount}টি (মোট ${lobby.botCount + 1} জন)",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 12.5.sp,
                                color = GoldBright
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                (1..5).forEach { cnt ->
                                    SelectablePill(
                                        text = "$cnt বট",
                                        selected = lobby.botCount == cnt,
                                        onClick = { onSetBotCount(cnt) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("bot_count_$cnt")
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "এআই বটের দক্ষতা",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 12.sp,
                                color = MutedSlate
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AiDifficulty.entries.forEach { diff ->
                                    SelectablePill(
                                        text = diff.labelBn,
                                        selected = lobby.aiDifficulty == diff,
                                        onClick = { onSetDifficulty(diff) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // 3B. HOST ON THIS WI-FI
                if (lobby.gameMode == GameMode.HOST_WIFI) {
                    item {
                        HostWifiCard(
                            lobby = lobby,
                            onRoomNameChange = onSetRoomName,
                            onStartHosting = onStartHostingRoom,
                            onStopHosting = onStopHostingRoom,
                            onAddBot = onAddHostBot,
                            onRemoveSeat = onRemoveHostSeat,
                            onResumeSaved = onResumeSavedHostMatch
                        )
                    }
                }

                // 3C. FIND LOCAL ROOMS
                if (lobby.gameMode == GameMode.JOIN_WIFI) {
                    item {
                        JoinWifiCard(
                            lobby = lobby,
                            manualIp = manualIp,
                            manualPort = manualPort,
                            onManualIpChange = { manualIp = it },
                            onManualPortChange = { manualPort = it },
                            onRefreshRooms = onRefreshRooms,
                            onJoinRoom = onJoinWifiRoom,
                            onJoinByIp = { onJoinWifiByIp(manualIp, manualPort) },
                            onLeaveRoom = onLeaveJoinedRoom
                        )
                    }
                }

                // 4. Rules & Economy Presets (shown for Solo or Host before starting)
                if (lobby.gameMode != GameMode.JOIN_WIFI) {
                    item {
                        RulesAndEconomyCard(
                            lobby = lobby,
                            onSetWinCondition = onSetWinCondition,
                            onSetRoundLimit = onSetRoundLimit,
                            onSetStartingCash = onSetStartingCash,
                            onSetTaxRule = onSetTaxRule,
                            onSetGameSpeed = onSetGameSpeed
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }

            // Sticky Bottom CTA
            val showStartCta = when (lobby.gameMode) {
                GameMode.SOLO_VS_AI -> true
                GameMode.HOST_WIFI -> lobby.isHostingRoom
                GameMode.JOIN_WIFI -> false
            }
            if (showStartCta) {
                val canStart = if (lobby.gameMode == GameMode.HOST_WIFI) lobby.wifiSeats.size >= 2 else true
                Surface(
                    color = FrameSurface,
                    tonalElevation = 8.dp,
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(width = 1.dp, color = GoldDeep.copy(alpha = 0.4f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = onStartGame,
                            enabled = canStart,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = GoldInk,
                                disabledContainerColor = FrameElevated,
                                disabledContentColor = MutedSlate
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .height(54.dp)
                                .shadow(8.dp, RoundedCornerShape(16.dp))
                                .testTag("start_game_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (lobby.gameMode == GameMode.HOST_WIFI && !canStart)
                                    "কমপক্ষে ২ জন খেলোয়াড় প্রয়োজন"
                                else
                                    "খেলা শুরু করুন",
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalProfileCard(
    name: String,
    selectedPet: PetType,
    selectedColor: PlayerColorOption,
    lockedPets: Set<PetType>,
    lockedColors: Set<PlayerColorOption>,
    onNameChange: (String) -> Unit,
    onSelectPet: (PetType) -> Unit,
    onSelectColor: (PlayerColorOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FrameSurface.copy(alpha = 0.96f))
            .border(2.dp, selectedColor.color.copy(alpha = 0.85f), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(TileIvory, CircleShape)
                    .border(2.5.dp, selectedColor.color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PetAvatarIcon(pet = selectedPet, size = 34.dp)
            }
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                singleLine = true,
                label = {
                    Text("আপনার নাম (১ মোবাইল = ১ জন)", fontFamily = HindSiliguriFontFamily, fontSize = 11.5.sp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = selectedColor.color,
                    unfocusedBorderColor = FrameBorder,
                    focusedTextColor = WarmCreamText,
                    unfocusedTextColor = WarmCreamText,
                    focusedLabelColor = GoldBright,
                    unfocusedLabelColor = MutedSlate
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("local_player_name_input")
            )
        }

        // Pet Picker
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PetType.entries.forEach { pet ->
                val isMine = selectedPet == pet
                val isTaken = pet in lockedPets
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .alpha(if (isTaken) 0.35f else 1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isMine) selectedColor.color.copy(alpha = 0.28f) else FrameElevated)
                        .border(
                            width = if (isMine) 2.dp else 1.dp,
                            color = if (isMine) GoldBright else FrameBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable(enabled = !isTaken) { onSelectPet(pet) }
                        .padding(horizontal = 7.dp, vertical = 5.dp)
                ) {
                    PetAvatarIcon(pet = pet, size = 26.dp)
                    Text(
                        text = pet.labelBn,
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 9.5.sp,
                        color = if (isMine) GoldBright else WarmCreamText
                    )
                }
            }
        }

        // Color Picker
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "রঙ:",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 12.sp,
                color = MutedSlate
            )
            PlayerColorOption.entries.forEach { col ->
                val isMine = selectedColor == col
                val isTaken = col in lockedColors
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                        .alpha(if (isTaken) 0.28f else 1f)
                        .clip(CircleShape)
                        .background(col.color)
                        .border(
                            width = if (isMine) 3.dp else 1.dp,
                            color = if (isMine) WarmCreamText else Color.Transparent,
                            shape = CircleShape
                        )
                        .clickable(enabled = !isTaken) { onSelectColor(col) },
                    contentAlignment = Alignment.Center
                ) {
                    if (isMine) {
                        Icon(Icons.Filled.Check, contentDescription = col.labelBn, tint = Color.White, modifier = Modifier.size(16.dp))
                    } else if (isTaken) {
                        Icon(Icons.Filled.Lock, contentDescription = "ব্যবহৃত", tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun HostWifiCard(
    lobby: LobbyState,
    onRoomNameChange: (String) -> Unit,
    onStartHosting: () -> Unit,
    onStopHosting: () -> Unit,
    onAddBot: () -> Unit,
    onRemoveSeat: (Int) -> Unit,
    onResumeSaved: () -> Unit
) {
    LobbySectionCard(title = "Host on This Wi-Fi", icon = Icons.Filled.WifiTethering) {
        if (!lobby.isHostingRoom) {
            OutlinedTextField(
                value = lobby.roomName,
                onValueChange = onRoomNameChange,
                singleLine = true,
                label = { Text("রুমের নাম", fontFamily = HindSiliguriFontFamily, fontSize = 12.sp) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = GoldPrimary,
                    unfocusedBorderColor = FrameBorder,
                    focusedTextColor = WarmCreamText,
                    unfocusedTextColor = WarmCreamText,
                    focusedLabelColor = GoldBright,
                    unfocusedLabelColor = MutedSlate
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onStartHosting,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldFeltBright, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("host_create_room_button")
            ) {
                Icon(Icons.Filled.WifiTethering, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Host on This Wi-Fi — রুম খুলুন", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
            }
            if (lobby.hasSavedHostMatch) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onResumeSaved,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = GoldBright)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("সংরক্ষিত ম্যাচ পুনরায় চালু করুন", fontFamily = HindSiliguriFontFamily, color = GoldBright, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            // Live Room Info Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(EmeraldFeltMid, RoundedCornerShape(12.dp))
                    .border(1.dp, GoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "রুম: ${lobby.roomName}",
                        fontFamily = NotoSerifBengaliFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright
                    )
                    Text(
                        text = "IP: ${lobby.hostIpAddress} • পোর্ট: ${lobby.hostPort}",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 12.sp,
                        color = WarmCreamText
                    )
                }
                TextButton(
                    onClick = onStopHosting,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("বন্ধ করুন", fontFamily = HindSiliguriFontFamily, color = MoneyLossRed, fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "যোগ দেওয়া খেলোয়াড় (${lobby.wifiSeats.size}/6)",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmCreamText
                )
                if (lobby.wifiSeats.size < 6) {
                    TextButton(
                        onClick = onAddBot,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Filled.SmartToy, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("এআই বট যোগ", fontFamily = HindSiliguriFontFamily, color = GoldBright, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                lobby.wifiSeats.forEach { seat ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FrameElevated, RoundedCornerShape(10.dp))
                            .border(1.dp, seat.colorOption.color.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(TileIvory, CircleShape)
                                    .border(1.5.dp, seat.colorOption.color, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                PetAvatarIcon(pet = seat.pet, size = 22.dp)
                            }
                            Column {
                                Text(
                                    text = seat.name + if (seat.seatIndex == 0) " (হোস্ট)" else "",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmCreamText
                                )
                                Text(
                                    text = if (seat.isBot) "এআই বট" else "Wi-Fi খেলোয়াড়",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 10.5.sp,
                                    color = MutedSlate
                                )
                            }
                        }
                        if (seat.seatIndex > 0) {
                            IconButton(onClick = { onRemoveSeat(seat.seatIndex) }) {
                                Icon(Icons.Filled.Close, contentDescription = "সরান", tint = MutedSlate, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JoinWifiCard(
    lobby: LobbyState,
    manualIp: String,
    manualPort: String,
    onManualIpChange: (String) -> Unit,
    onManualPortChange: (String) -> Unit,
    onRefreshRooms: () -> Unit,
    onJoinRoom: (DiscoveredWifiRoom) -> Unit,
    onJoinByIp: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    LobbySectionCard(title = "Find Local Rooms", icon = Icons.Filled.WifiFind) {
        if (lobby.joinedRoom != null) {
            // Waiting room view while joined
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(EmeraldFeltMid, RoundedCornerShape(12.dp))
                        .border(1.dp, GoldBright, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "সংযুক্ত: ${lobby.joinedRoom.roomName}",
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldBright
                        )
                        Text(
                            text = "হোস্ট খেলা শুরু করার অপেক্ষায়...",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 11.5.sp,
                            color = WarmCreamText
                        )
                    }
                    TextButton(
                        onClick = onLeaveRoom,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("বের হন", fontFamily = HindSiliguriFontFamily, color = MoneyLossRed, fontWeight = FontWeight.Bold)
                    }
                }

                lobby.wifiSeats.forEach { seat ->
                    val isMe = seat.seatIndex == lobby.assignedClientPlayerId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(FrameElevated, RoundedCornerShape(10.dp))
                            .border(1.dp, seat.colorOption.color.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PetAvatarIcon(pet = seat.pet, size = 24.dp)
                        Text(
                            text = seat.name + if (isMe) " (আপনি)" else if (seat.seatIndex == 0) " (হোস্ট)" else "",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isMe) GoldBright else WarmCreamText
                        )
                    }
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "একই Wi-Fi / Hotspot-এ চালু রুম:",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 12.5.sp,
                    color = MutedSlate
                )
                TextButton(
                    onClick = onRefreshRooms,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "খুঁজুন", tint = GoldBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("রিফ্রেশ", fontFamily = HindSiliguriFontFamily, color = GoldBright, fontWeight = FontWeight.Bold)
                }
            }

            if (lobby.discoveredRooms.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(FrameElevated, RoundedCornerShape(12.dp))
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "স্থানীয় Wi-Fi-এ কোনো রুম খুঁজে পাওয়া যায়নি।\nঅথবা নিচে হোস্টের IP ও পোর্ট দিয়ে যোগ দিন।",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 12.sp,
                        color = MutedSlate,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    lobby.discoveredRooms.forEach { room ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(FrameElevated)
                                .border(1.dp, GoldPrimary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = room.roomName,
                                    fontFamily = NotoSerifBengaliFontFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "হোস্ট: ${room.hostName} • ${room.joinedPlayers}/${room.maxPlayers} জন (${room.availableSeats} খালি)",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 11.5.sp,
                                    color = WarmCreamText
                                )
                                Text(
                                    text = if (room.inGame) "অবস্থা: চলমান (পুনঃসংযোগ)" else "অবস্থা: লবিতে",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 10.5.sp,
                                    color = if (room.inGame) InfoAmber else MoneyGainGreen
                                )
                            }
                            Button(
                                onClick = { onJoinRoom(room) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldInk),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("যোগ দিন", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = FrameBorder)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "সরাসরি IP ও পোর্ট দিয়ে যোগ দিন (Hotspot বিকল্প)",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 11.5.sp,
                color = MutedSlate
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = manualIp,
                    onValueChange = onManualIpChange,
                    singleLine = true,
                    label = { Text("IP", fontFamily = HindSiliguriFontFamily, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = FrameBorder,
                        focusedTextColor = WarmCreamText,
                        unfocusedTextColor = WarmCreamText
                    ),
                    modifier = Modifier.weight(1.4f)
                )
                OutlinedTextField(
                    value = manualPort,
                    onValueChange = onManualPortChange,
                    singleLine = true,
                    label = { Text("পোর্ট", fontFamily = HindSiliguriFontFamily, fontSize = 11.sp) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldPrimary,
                        unfocusedBorderColor = FrameBorder,
                        focusedTextColor = WarmCreamText,
                        unfocusedTextColor = WarmCreamText
                    ),
                    modifier = Modifier.weight(0.9f)
                )
                Button(
                    onClick = onJoinByIp,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldFeltBright, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(52.dp)
                ) {
                    Text("যুক্ত", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RulesAndEconomyCard(
    lobby: LobbyState,
    onSetWinCondition: (WinConditionType) -> Unit,
    onSetRoundLimit: (Int) -> Unit,
    onSetStartingCash: (Int) -> Unit,
    onSetTaxRule: (TaxRule) -> Unit,
    onSetGameSpeed: (GameSpeed) -> Unit
) {
    LobbySectionCard(title = "নিয়ম ও মূলধন", icon = Icons.Filled.Tune) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WinConditionType.entries.forEach { wc ->
                ModeOptionChip(
                    title = wc.labelBn,
                    subtitle = wc.subtitleBn,
                    selected = lobby.winCondition == wc,
                    onClick = { onSetWinCondition(wc) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        AnimatedVisibility(visible = lobby.winCondition == WinConditionType.TARGET) {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Text("সর্বোচ্চ রাউন্ড সীমা", fontFamily = HindSiliguriFontFamily, fontSize = 12.sp, color = MutedSlate)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15, 25, 35).forEach { r ->
                        SelectablePill("$r রাউন্ড", lobby.roundLimit == r, { onSetRoundLimit(r) }, Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("প্রারম্ভিক মূলধন", fontFamily = HindSiliguriFontFamily, fontSize = 12.sp, color = MutedSlate)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(1500, 2000, 2500).forEach { cash ->
                SelectablePill(GameEngine.formatTaka(cash), lobby.startingCash == cash, { onSetStartingCash(cash) }, Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("কর পরিশোধের নিয়ম", fontFamily = HindSiliguriFontFamily, fontSize = 12.sp, color = MutedSlate)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TaxRule.entries.forEach { rule ->
                SelectablePill(rule.labelBn, lobby.taxRule == rule, { onSetTaxRule(rule) }, Modifier.weight(1f))
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text("খেলার গতি (0.5x / 1x / 2x)", fontFamily = HindSiliguriFontFamily, fontSize = 12.sp, color = MutedSlate)
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameSpeed.entries.forEach { spd ->
                SelectablePill(spd.labelBn, lobby.gameSpeed == spd, { onSetGameSpeed(spd) }, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LobbyHeroHeader(
    soundEnabled: Boolean,
    onToggleSound: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(6.dp, CircleShape)
                    .background(Brush.linearGradient(listOf(GoldBright, GoldDeep)), CircleShape)
                    .border(2.dp, WarmCreamText, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.WorkspacePremium,
                    contentDescription = "ধনী হওয়ার মজার খেলা",
                    tint = GoldInk,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text(
                    text = "ধনী হওয়ার মজার খেলা",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                Text(
                    text = "৪০ ঘরের সম্পত্তি বাণিজ্য বোর্ড গেম",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 11.5.sp,
                    color = MutedSlate
                )
            }
        }

        IconButton(
            onClick = onToggleSound,
            modifier = Modifier.testTag("lobby_sound_toggle")
        ) {
            Icon(
                imageVector = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                contentDescription = if (soundEnabled) "শব্দ বন্ধ করুন" else "শব্দ চালু করুন",
                tint = if (soundEnabled) GoldBright else MutedSlate,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun LobbySectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(FrameSurface.copy(alpha = 0.94f))
            .border(1.dp, FrameBorder, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.padding(bottom = 10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
            Text(
                text = title,
                fontFamily = NotoSerifBengaliFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = WarmCreamText
            )
        }
        content()
    }
}

@Composable
private fun ModeOptionRowChip(
    title: String,
    subtitle: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) EmeraldFeltBright else FrameElevated)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) GoldPrimary else FrameBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) GoldBright else MutedSlate,
            modifier = Modifier.size(22.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) GoldBright else WarmCreamText
            )
            Text(
                text = subtitle,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 11.sp,
                color = if (selected) WarmCreamText.copy(alpha = 0.9f) else MutedSlate
            )
        }
        if (selected) {
            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = GoldBright, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun ModeOptionChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) EmeraldFeltBright else FrameElevated)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) GoldPrimary else FrameBorder,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            fontFamily = HindSiliguriFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) GoldBright else WarmCreamText,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            fontFamily = HindSiliguriFontFamily,
            fontSize = 10.5.sp,
            color = if (selected) WarmCreamText.copy(alpha = 0.9f) else MutedSlate,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
fun SelectablePill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) GoldPrimary else FrameElevated)
            .border(1.dp, if (selected) GoldBright else FrameBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontFamily = HindSiliguriFontFamily,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) GoldInk else WarmCreamText,
            maxLines = 1
        )
    }
}
