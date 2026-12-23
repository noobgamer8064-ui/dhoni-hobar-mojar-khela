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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import com.example.ui.theme.*

@Composable
fun LobbyScreen(
    lobby: LobbyState,
    onSetGameMode: (GameMode) -> Unit,
    onSetDifficulty: (AiDifficulty) -> Unit,
    onSetWinCondition: (WinConditionType) -> Unit,
    onSetRoundLimit: (Int) -> Unit,
    onSetStartingCash: (Int) -> Unit,
    onSetTaxRule: (TaxRule) -> Unit,
    onSetGameSpeed: (GameSpeed) -> Unit,
    onToggleSound: () -> Unit,
    onAddSeat: () -> Unit,
    onRemoveSeat: (Int) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onSelectPet: (Int, PetType) -> Unit,
    onSelectColor: (Int, PlayerColorOption) -> Unit,
    onStartGame: () -> Unit
) {
    val usedPets = remember(lobby.seats) { lobby.seats.associate { it.pet to it.seatIndex } }
    val usedColors = remember(lobby.seats) { lobby.seats.associate { it.colorOption to it.seatIndex } }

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
            // Hero Header Bar
            LobbyHeroHeader(
                soundEnabled = lobby.soundEnabled,
                onToggleSound = onToggleSound
            )

            // Main Scrollable Setup Content
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Mode Selection
                item {
                    LobbySectionCard(title = "খেলার মোড নির্বাচন", icon = Icons.Filled.SportsEsports) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GameMode.entries.forEach { mode ->
                                val selected = lobby.gameMode == mode
                                ModeOptionChip(
                                    title = mode.labelBn,
                                    subtitle = mode.subtitleBn,
                                    selected = selected,
                                    onClick = { onSetGameMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("mode_${mode.name.lowercase()}")
                                )
                            }
                        }

                        AnimatedVisibility(visible = lobby.gameMode == GameMode.SOLO_VS_AI) {
                            Column(modifier = Modifier.padding(top = 10.dp)) {
                                Text(
                                    text = "এআই বটের দক্ষতা",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.sp,
                                    color = MutedSlate
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AiDifficulty.entries.forEach { diff ->
                                        val selected = lobby.aiDifficulty == diff
                                        SelectablePill(
                                            text = diff.labelBn,
                                            selected = selected,
                                            onClick = { onSetDifficulty(diff) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Win Condition & Economy Presets
                item {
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
                                Text(
                                    text = "সর্বোচ্চ রাউন্ড সীমা",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 12.sp,
                                    color = MutedSlate
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(15, 25, 35).forEach { r ->
                                        SelectablePill(
                                            text = "$r রাউন্ড",
                                            selected = lobby.roundLimit == r,
                                            onClick = { onSetRoundLimit(r) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "প্রারম্ভিক মূলধন",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 12.sp,
                            color = MutedSlate
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1500, 2000, 2500).forEach { cash ->
                                SelectablePill(
                                    text = GameEngine.formatTaka(cash),
                                    selected = lobby.startingCash == cash,
                                    onClick = { onSetStartingCash(cash) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "কর পরিশোধের নিয়ম",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 12.sp,
                            color = MutedSlate
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TaxRule.entries.forEach { rule ->
                                SelectablePill(
                                    text = rule.labelBn,
                                    selected = lobby.taxRule == rule,
                                    onClick = { onSetTaxRule(rule) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "খেলার গতি",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 12.sp,
                            color = MutedSlate
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GameSpeed.entries.forEach { spd ->
                                SelectablePill(
                                    text = spd.labelBn,
                                    selected = lobby.gameSpeed == spd,
                                    onClick = { onSetGameSpeed(spd) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }

                // 3. Seats Header
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 2.dp, end = 2.dp, top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "খেলোয়াড় তালিকা (${lobby.seats.size}/6)",
                                fontFamily = NotoSerifBengaliFontFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarmCreamText
                            )
                        }
                        if (lobby.seats.size < 6) {
                            TextButton(
                                onClick = onAddSeat,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("add_seat_button")
                            ) {
                                Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "যোগ করুন",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = GoldBright
                                )
                            }
                        }
                    }
                }

                // 4. Individual Seat Cards
                items(lobby.seats, key = { it.seatIndex }) { seat ->
                    SeatConfigCard(
                        seat = seat,
                        canRemove = lobby.seats.size > 2,
                        canToggleBot = !(lobby.gameMode == GameMode.SOLO_VS_AI && seat.seatIndex == 0),
                        usedPets = usedPets,
                        usedColors = usedColors,
                        onRemove = { onRemoveSeat(seat.seatIndex) },
                        onNameChange = { onUpdateSeatName(seat.seatIndex, it) },
                        onToggleBot = { onToggleSeatBot(seat.seatIndex) },
                        onSelectPet = { onSelectPet(seat.seatIndex, it) },
                        onSelectColor = { onSelectColor(seat.seatIndex, it) }
                    )
                }

                item { Spacer(modifier = Modifier.height(10.dp)) }
            }

            // Sticky Bottom Start Game CTA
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = GoldPrimary,
                            contentColor = GoldInk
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
                            text = "খেলা শুরু করুন",
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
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
                    .background(
                        Brush.linearGradient(listOf(GoldBright, GoldDeep)),
                        CircleShape
                    )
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
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                Text(
                    text = "৪০ ঘরের সম্পত্তি বাণিজ্য বোর্ড গেম",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 12.sp,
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            .heightIn(min = 44.dp)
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

@Composable
private fun SeatConfigCard(
    seat: PlayerSeatConfig,
    canRemove: Boolean,
    canToggleBot: Boolean,
    usedPets: Map<PetType, Int>,
    usedColors: Map<PlayerColorOption, Int>,
    onRemove: () -> Unit,
    onNameChange: (String) -> Unit,
    onToggleBot: () -> Unit,
    onSelectPet: (PetType) -> Unit,
    onSelectColor: (PlayerColorOption) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(FrameSurface.copy(alpha = 0.96f))
            .border(2.dp, seat.colorOption.color.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(TileIvory, CircleShape)
                    .border(2.5.dp, seat.colorOption.color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PetAvatarIcon(pet = seat.pet, size = 32.dp)
            }

            OutlinedTextField(
                value = seat.name,
                onValueChange = onNameChange,
                singleLine = true,
                label = {
                    Text(
                        text = "খেলোয়াড় ${seat.seatIndex + 1}",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 11.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = seat.colorOption.color,
                    unfocusedBorderColor = FrameBorder,
                    focusedTextColor = WarmCreamText,
                    unfocusedTextColor = WarmCreamText,
                    focusedLabelColor = GoldBright,
                    unfocusedLabelColor = MutedSlate
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("seat_name_input_${seat.seatIndex}")
            )

            if (canToggleBot) {
                FilterChip(
                    selected = seat.isBot,
                    onClick = onToggleBot,
                    label = {
                        Text(
                            text = if (seat.isBot) "এআই" else "মানুষ",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = if (seat.isBot) Icons.Filled.SmartToy else Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = GoldPrimary.copy(alpha = 0.25f),
                        selectedLabelColor = GoldBright,
                        selectedLeadingIconColor = GoldBright
                    )
                )
            }

            if (canRemove) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "খেলোয়াড় সরান",
                        tint = MutedSlate,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Unique Pet Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PetType.entries.forEach { pet ->
                val ownerIdx = usedPets[pet]
                val isMine = seat.pet == pet
                val isTaken = ownerIdx != null && ownerIdx != seat.seatIndex
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .alpha(if (isTaken) 0.35f else 1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isMine) seat.colorOption.color.copy(alpha = 0.28f) else FrameElevated)
                        .border(
                            width = if (isMine) 2.dp else 1.dp,
                            color = if (isMine) GoldBright else FrameBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable(enabled = !isTaken) { onSelectPet(pet) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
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

        // Unique Color Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "রঙ:",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 11.5.sp,
                color = MutedSlate
            )
            PlayerColorOption.entries.forEach { col ->
                val ownerIdx = usedColors[col]
                val isMine = seat.colorOption == col
                val isTaken = ownerIdx != null && ownerIdx != seat.seatIndex
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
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
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = col.labelBn,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    } else if (isTaken) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = "ব্যবহৃত",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
