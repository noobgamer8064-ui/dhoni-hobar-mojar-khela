package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import com.example.ui.theme.*

@Composable
fun GameScreen(
    state: GameState,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onBuyPending: () -> Unit,
    onSkipPendingBuy: () -> Unit,
    onAuctionBid: (Int) -> Unit,
    onAuctionPass: () -> Unit,
    onAcknowledgeCard: () -> Unit,
    onPayJailBail: () -> Unit,
    onUseJailFreeCard: () -> Unit,
    onSelectTile: (Int?) -> Unit,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onRedeem: (Int) -> Unit,
    onSellToBank: (Int) -> Unit,
    onSubmitTrade: (TradeOffer) -> Unit,
    onRespondTrade: (Boolean) -> Unit,
    onToggleSound: () -> Unit,
    onSetGameSpeed: (GameSpeed) -> Unit,
    onDismissBigEvent: () -> Unit,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val active = state.activePlayer
    val isHumanTurn = active != null && !active.isBot && !active.isBankrupt

    var showAssetManager by remember { mutableStateOf(false) }
    var assetTab by remember { mutableIntStateOf(0) }
    var showTradeDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(FrameDark, Color(0xFF0E261C), FrameDark)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Compact Top Header
            GameTopBar(
                state = state,
                onSetSpeed = onSetGameSpeed,
                onToggleSound = onToggleSound,
                onBackToLobby = onBackToLobby
            )

            // Player Status Cards Strip
            PlayerStatusStrip(
                state = state,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            // Centered 40-Tile Emerald Board
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                BoardView(
                    state = state,
                    onTileClick = { onSelectTile(it) },
                    onCenterDiceRoll = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRollDice()
                    },
                    onDismissBigEvent = onDismissBigEvent,
                    modifier = Modifier.widthIn(max = 580.dp)
                )
            }

            // Contextual Jail Strip when active human is trapped in Jail
            AnimatedVisibility(
                visible = isHumanTurn && active.inJail && state.turnPhase == TurnPhase.WAITING_ROLL
            ) {
                if (active != null) {
                    JailActionBanner(
                        player = active,
                        onPayBail = onPayJailBail,
                        onUseCard = onUseJailFreeCard
                    )
                }
            }

            // Persistent Bottom Action Dock (Bengali primary controls + Roll/End Turn)
            BottomActionDock(
                state = state,
                isHumanTurn = isHumanTurn,
                onRollDice = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onRollDice()
                },
                onEndTurn = onEndTurn,
                onBuyClick = { onBuyPending() },
                onMortgageClick = {
                    assetTab = 1
                    showAssetManager = true
                },
                onBuildClick = {
                    assetTab = 0
                    showAssetManager = true
                },
                onTradeClick = { showTradeDialog = true },
                onLogClick = { showLogDialog = true }
            )
        }

        // 3D Flipping Event Card Overlay
        state.drawnCard?.let { drawn ->
            val ownerName = state.players.getOrNull(drawn.playerId)?.name.orEmpty()
            val isBot = state.players.getOrNull(drawn.playerId)?.isBot == true
            FlippingEventCardOverlay(
                drawn = drawn,
                playerName = ownerName,
                isBotTurn = isBot,
                gameSpeed = state.gameSpeed,
                onConfirm = onAcknowledgeCard
            )
        }
    }

    // Tile / Property Inspector Popup
    state.selectedTileIndex?.let { idx ->
        PropertyInspectorDialog(
            state = state,
            tileIndex = idx,
            onBuildHouse = { onBuildHouse(idx) },
            onSellHouse = { onSellHouse(idx) },
            onMortgage = { onMortgage(idx) },
            onRedeem = { onRedeem(idx) },
            onSellToBank = { onSellToBank(idx) },
            onDismiss = { onSelectTile(null) }
        )
    }

    // Unowned Property Buy Prompt (for human player)
    state.pendingBuy?.let { pending ->
        val p = state.players.getOrNull(pending.playerId)
        val tile = state.tiles.getOrNull(pending.tileIndex)
        if (p != null && tile != null && !p.isBot) {
            BuyPropertyDialog(
                tile = tile,
                player = p,
                onBuy = onBuyPending,
                onAuction = onSkipPendingBuy
            )
        }
    }

    // Live Auction Dialog
    state.auction?.let { auc ->
        AuctionDialog(
            state = state,
            auction = auc,
            onBid = onAuctionBid,
            onPass = onAuctionPass
        )
    }

    // Asset Manager (Build / Mortgage hub)
    if (showAssetManager) {
        AssetManagerDialog(
            state = state,
            initialTab = assetTab,
            onSelectTile = { idx ->
                showAssetManager = false
                onSelectTile(idx)
            },
            onDismiss = { showAssetManager = false }
        )
    }

    // Trade Builder
    if (showTradeDialog && isHumanTurn) {
        TradeBuilderDialog(
            state = state,
            onSubmit = onSubmitTrade,
            onDismiss = { showTradeDialog = false }
        )
    }

    // Trade Confirmation Modal (for Pass & Play recipient)
    state.pendingTrade?.let { offer ->
        TradeConfirmDialog(
            state = state,
            offer = offer,
            onAccept = { onRespondTrade(true) },
            onDecline = { onRespondTrade(false) }
        )
    }

    // Match Log Sheet
    if (showLogDialog) {
        MatchLogDialog(
            logs = state.logs,
            onDismiss = { showLogDialog = false }
        )
    }

    // Victory / Game Over Dialog
    if (state.turnPhase == TurnPhase.GAME_OVER) {
        GameOverDialog(
            state = state,
            onPlayAgain = onPlayAgain,
            onBackToLobby = onBackToLobby
        )
    }
}

@Composable
private fun GameTopBar(
    state: GameState,
    onSetSpeed: (GameSpeed) -> Unit,
    onToggleSound: () -> Unit,
    onBackToLobby: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBackToLobby,
                modifier = Modifier.testTag("back_to_lobby_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "লবিতে ফিরুন",
                    tint = WarmCreamText
                )
            }
            Column {
                Text(
                    text = "রাউন্ড ${state.roundNumber}" +
                        if (state.winCondition == WinConditionType.TARGET) " / ${state.roundLimit}" else "",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                Text(
                    text = if (state.winCondition == WinConditionType.TARGET)
                        "লক্ষ্য: ${GameEngine.formatTaka(state.targetNetWorth)}"
                    else state.gameMode.labelBn,
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 9.5.sp,
                    color = MutedSlate
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            // Segmented 0.5x / 1x / 2x Game Speed Selector
            Row(
                modifier = Modifier
                    .background(FrameElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, FrameBorder, RoundedCornerShape(12.dp))
                    .padding(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GameSpeed.entries.forEach { spd ->
                    val selected = state.gameSpeed == spd
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) GoldPrimary else Color.Transparent)
                            .clickable { onSetSpeed(spd) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("speed_chip_${spd.labelBn}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = spd.labelBn,
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) GoldInk else WarmCreamText
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleSound,
                modifier = Modifier.testTag("game_sound_toggle")
            ) {
                Icon(
                    imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                    contentDescription = if (state.soundEnabled) "শব্দ বন্ধ করুন" else "শব্দ চালু করুন",
                    tint = if (state.soundEnabled) GoldBright else MutedSlate
                )
            }
        }
    }
}

@Composable
private fun PlayerStatusStrip(
    state: GameState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        state.players.forEach { player ->
            val isActive = player.id == state.activePlayer?.id && !player.isBankrupt
            val propCount = GameEngine.ownedTileCount(state, player.id)

            Box(
                modifier = Modifier
                    .width(122.dp)
                    .alpha(if (player.isBankrupt) 0.55f else 1f)
                    .shadow(if (isActive) 8.dp else 2.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isActive) TileIvory else FrameSurface)
                    .border(
                        width = if (isActive) 2.5.dp else 1.5.dp,
                        color = if (isActive) GoldBright else player.colorOption.color.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(14.dp)
                    )
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .background(Color.White, CircleShape)
                            .border(2.dp, player.colorOption.color, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        PetAvatarIcon(pet = player.pet, size = 24.dp)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = player.name,
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) TileInk else WarmCreamText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = GameEngine.formatTaka(player.cash),
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isActive) EmeraldFeltMid else GoldBright
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$propCount জমি",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 9.5.sp,
                                color = if (isActive) TileSubInk else MutedSlate
                            )
                            if (player.inJail) {
                                Text("জেল", fontFamily = HindSiliguriFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = MoneyLossRed)
                            }
                            if (player.jailFreeCards > 0) {
                                Icon(Icons.Filled.VpnKey, contentDescription = "মুক্তি পাস", tint = InfoAmber, modifier = Modifier.size(11.dp))
                            }
                            if (player.hasUtilityDiscount) {
                                Icon(Icons.Filled.Bolt, contentDescription = "ছাড়", tint = MoneyGainGreen, modifier = Modifier.size(11.dp))
                            }
                        }
                    }
                }

                // Eliminated / Bankruptcy Stamp Overlay (PDF page 5!)
                if (player.isBankrupt) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .graphicsLayer { rotationZ = -14f }
                            .background(MoneyLossRed, RoundedCornerShape(6.dp))
                            .border(1.dp, Color.White, RoundedCornerShape(6.dp))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "দেউলিয়া!",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JailActionBanner(
    player: PlayerState,
    onPayBail: () -> Unit,
    onUseCard: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .background(Color(0xFF450A0A), RoundedCornerShape(12.dp))
            .border(1.dp, MoneyLossRed, RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = GoldBright, modifier = Modifier.size(18.dp))
        Text(
            text = "জেলে আটক (${player.jailTurns}/3)",
            fontFamily = HindSiliguriFontFamily,
            fontSize = 11.5.sp,
            color = WarmCreamText,
            modifier = Modifier.weight(1f)
        )
        if (player.jailFreeCards > 0) {
            Button(
                onClick = onUseCard,
                colors = ButtonDefaults.buttonColors(containerColor = MoneyGainGreen, contentColor = Color.White),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                modifier = Modifier.heightIn(min = 48.dp)
            ) {
                Text("পাস ব্যবহার", fontFamily = HindSiliguriFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        Button(
            onClick = onPayBail,
            enabled = player.cash >= BoardData.JAIL_BAIL,
            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldInk),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
            modifier = Modifier.heightIn(min = 48.dp)
        ) {
            Text("জামিন ৳50", fontFamily = HindSiliguriFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun BottomActionDock(
    state: GameState,
    isHumanTurn: Boolean,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onBuyClick: () -> Unit,
    onMortgageClick: () -> Unit,
    onBuildClick: () -> Unit,
    onTradeClick: () -> Unit,
    onLogClick: () -> Unit
) {
    val active = state.activePlayer
    val canBuy = isHumanTurn && state.turnPhase == TurnPhase.AWAITING_BUY_DECISION && state.pendingBuy != null
    val hasOwned = active != null && GameEngine.ownedTileCount(state, active.id) > 0
    val canBuildAny = isHumanTurn && active != null && state.tiles.any { GameEngine.canBuildHouse(state, active.id, it.index) }
    val canMortgage = isHumanTurn && hasOwned
    val canTrade = isHumanTurn && GameEngine.activePlayers(state).size >= 2
    val canRoll = isHumanTurn && state.turnPhase == TurnPhase.WAITING_ROLL
    val canEnd = isHumanTurn && state.turnPhase == TurnPhase.TURN_READY_TO_END

    Surface(
        color = FrameSurface,
        tonalElevation = 8.dp,
        shadowElevation = 14.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = GoldDeep.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Contextual Action Chips Row: ক্রয়, বন্ধক, নির্মাণ, লেনদেন, লগ
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DockMiniButton("ক্রয়", Icons.Filled.ShoppingCart, canBuy, onBuyClick, Modifier.weight(1f), "dock_buy")
                DockMiniButton("বন্ধক", Icons.Filled.AccountBalance, canMortgage, onMortgageClick, Modifier.weight(1f), "dock_mortgage")
                DockMiniButton("নির্মাণ", Icons.Filled.AddHome, canBuildAny, onBuildClick, Modifier.weight(1f), "dock_build")
                DockMiniButton("লেনদেন", Icons.Filled.SwapHoriz, canTrade, onTradeClick, Modifier.weight(1f), "dock_trade")
                DockMiniButton("লগ", Icons.Filled.History, true, onLogClick, Modifier.weight(1f), "dock_log")
            }

            // Primary Roll Dice / End Turn / Bot Status Button
            val btnLabel = when {
                state.turnPhase == TurnPhase.GAME_OVER -> "খেলা সমাপ্ত"
                active?.isBot == true -> "${active.name} খেলছে..."
                state.turnPhase == TurnPhase.ROLLING_DICE -> "ছক্কা ঘুরছে..."
                state.turnPhase == TurnPhase.MOVING_PET -> "এগিয়ে যাচ্ছে..."
                canEnd && state.bonusTurnAvailable -> "বোনাস চাল নিন"
                canEnd -> "চাল শেষ করুন"
                else -> "ছক্কা চালুন"
            }
            val btnColor = when {
                canEnd -> EmeraldFeltBright
                canRoll -> GoldPrimary
                else -> FrameElevated
            }
            val btnTextColor = when {
                canEnd -> Color.White
                canRoll -> GoldInk
                else -> MutedSlate
            }

            Button(
                onClick = {
                    if (canRoll) onRollDice() else if (canEnd) onEndTurn()
                },
                enabled = canRoll || canEnd,
                colors = ButtonDefaults.buttonColors(
                    containerColor = btnColor,
                    contentColor = btnTextColor,
                    disabledContainerColor = FrameElevated,
                    disabledContentColor = MutedSlate
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("primary_turn_button")
            ) {
                Icon(
                    imageVector = if (canEnd) Icons.Filled.SkipNext else Icons.Filled.Casino,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = btnLabel,
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DockMiniButton(
    label: String,
    icon: ImageVector,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String
) {
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (highlighted) EmeraldFeltMid else FrameElevated)
            .border(
                width = if (highlighted) 1.5.dp else 1.dp,
                color = if (highlighted) GoldPrimary else FrameBorder,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(enabled = highlighted, onClick = onClick)
            .padding(vertical = 5.dp, horizontal = 2.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (highlighted) GoldBright else MutedSlate.copy(alpha = 0.55f),
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            fontFamily = HindSiliguriFontFamily,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (highlighted) WarmCreamText else MutedSlate.copy(alpha = 0.55f),
            maxLines = 1
        )
    }
}
