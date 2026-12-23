package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.game.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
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
    onPauseSaveHost: () -> Unit,
    onResumeHost: () -> Unit,
    onTakeOverDisconnectedWithBot: (Int) -> Unit,
    onDismissBigEvent: () -> Unit,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val active = state.activePlayer
    val local = state.localPlayer
    val isMyTurn = active != null && local != null && active.id == local.id && !active.isBot && !active.isBankrupt

    var showMenuSheet by remember { mutableStateOf(false) }
    var showAssetManager by remember { mutableStateOf(false) }
    var assetTab by remember { mutableIntStateOf(0) }
    var showTradeDialog by remember { mutableStateOf(false) }
    var showLogDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var previewDeckType by remember { mutableStateOf<CardDeckType?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(FrameDark, Color(0xFF0E261C), FrameDark)
                )
            )
    ) {
        // Full-Screen Board-Centric Layout (occupies ~88% of screen space!)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                BoardView(
                    state = state,
                    onTileClick = { onSelectTile(it) },
                    onCenterDiceRoll = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRollDice()
                    },
                    onCenterEndTurn = onEndTurn,
                    onPayJailBail = onPayJailBail,
                    onUseJailFreeCard = onUseJailFreeCard,
                    onDeckClick = { deckType -> previewDeckType = deckType },
                    onDismissBigEvent = onDismissBigEvent
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Single Small, Premium Floating Menu Button
            FloatingMenuButton(
                onClick = { showMenuSheet = true },
                modifier = Modifier.testTag("floating_menu_button")
            )
        }

        // Interactive 3D Deck Preview Overlay (when center deck tapped)
        previewDeckType?.let { deckType ->
            val count = if (deckType == CardDeckType.FORTUNE) state.fortuneDeck.size else state.chanceDeck.size
            DeckPreview3DOverlay(
                deckType = deckType,
                remainingCount = count,
                onDismiss = { previewDeckType = null }
            )
        }

        // 3D Flipping Event Card Overlay (gameplay draw)
        state.drawnCard?.let { drawn ->
            val ownerName = state.players.getOrNull(drawn.playerId)?.name.orEmpty()
            val isRemoteOrBot = drawn.playerId != state.localPlayerId
            FlippingEventCardOverlay(
                drawn = drawn,
                playerName = ownerName,
                isBotTurn = isRemoteOrBot,
                gameSpeed = state.gameSpeed,
                onConfirm = onAcknowledgeCard
            )
        }

        // Host Paused / Host Disconnected Banner Overlay
        if (state.isHostPaused || state.hostDisconnected) {
            WifiInterruptionOverlay(
                state = state,
                onResumeHost = onResumeHost,
                onBackToLobby = onBackToLobby
            )
        }
    }

    // Bottom Menu ModalBottomSheet (9 structured items)
    if (showMenuSheet) {
        val canBuyPending = isMyTurn && state.turnPhase == TurnPhase.AWAITING_BUY_DECISION && state.pendingBuy != null
        val hasOwnedProps = local != null && GameEngine.ownedTileCount(state, local.id) > 0
        val canTrade = isMyTurn && GameEngine.activePlayers(state).size >= 2

        GameMenuBottomSheet(
            state = state,
            canBuyPending = canBuyPending,
            hasOwnedProps = hasOwnedProps,
            canTrade = canTrade,
            onDismiss = { showMenuSheet = false },
            onBuyProperty = {
                showMenuSheet = false
                onBuyPending()
            },
            onMortgageProperty = {
                showMenuSheet = false
                assetTab = 1
                showAssetManager = true
            },
            onBuildHouse = {
                showMenuSheet = false
                assetTab = 0
                showAssetManager = true
            },
            onBuildHotel = {
                showMenuSheet = false
                assetTab = 0
                showAssetManager = true
            },
            onSellProperty = {
                showMenuSheet = false
                assetTab = 1
                showAssetManager = true
            },
            onOpenTrade = {
                showMenuSheet = false
                showTradeDialog = true
            },
            onOpenLogs = {
                showMenuSheet = false
                showLogDialog = true
            },
            onToggleSound = onToggleSound,
            onOpenSettings = {
                showMenuSheet = false
                showSettingsDialog = true
            }
        )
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

    // Unowned Property Buy Prompt (only shown on the device of the buying human player!)
    state.pendingBuy?.let { pending ->
        val p = state.players.getOrNull(pending.playerId)
        val tile = state.tiles.getOrNull(pending.tileIndex)
        if (p != null && tile != null && p.id == state.localPlayerId && !p.isBot) {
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
    if (showTradeDialog && isMyTurn) {
        TradeBuilderDialog(
            state = state,
            onSubmit = onSubmitTrade,
            onDismiss = { showTradeDialog = false }
        )
    }

    // Trade Confirmation Modal (only shown to the recipient human device!)
    state.pendingTrade?.let { offer ->
        if (offer.toPlayerId == state.localPlayerId) {
            TradeConfirmDialog(
                state = state,
                offer = offer,
                onAccept = { onRespondTrade(true) },
                onDecline = { onRespondTrade(false) }
            )
        }
    }

    // Match Log + Players Status Sheet
    if (showLogDialog) {
        MatchLogDialog(
            state = state,
            onDismiss = { showLogDialog = false }
        )
    }

    // Game Settings Modal (0.5x / 1x / 2x Speed, Wi-Fi Host Controls, Exit to Lobby)
    if (showSettingsDialog) {
        GameSettingsDialog(
            state = state,
            onSetSpeed = onSetGameSpeed,
            onPauseSaveHost = {
                showSettingsDialog = false
                onPauseSaveHost()
            },
            onTakeOverDisconnectedWithBot = onTakeOverDisconnectedWithBot,
            onBackToLobby = {
                showSettingsDialog = false
                onBackToLobby()
            },
            onDismiss = { showSettingsDialog = false }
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
private fun FloatingMenuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = FrameSurface,
        shadowElevation = 10.dp,
        tonalElevation = 6.dp,
        modifier = modifier
            .heightIn(min = 48.dp)
            .border(1.5.dp, GoldPrimary, RoundedCornerShape(26.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 22.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Menu,
                contentDescription = "মেনু খুলুন",
                tint = GoldBright,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = "মেনু",
                fontFamily = NotoSerifBengaliFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = WarmCreamText
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GameMenuBottomSheet(
    state: GameState,
    canBuyPending: Boolean,
    hasOwnedProps: Boolean,
    canTrade: Boolean,
    onDismiss: () -> Unit,
    onBuyProperty: () -> Unit,
    onMortgageProperty: () -> Unit,
    onBuildHouse: () -> Unit,
    onBuildHotel: () -> Unit,
    onSellProperty: () -> Unit,
    onOpenTrade: () -> Unit,
    onOpenLogs: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = FrameSurface,
        contentColor = WarmCreamText,
        dragHandle = { BottomSheetDefaults.DragHandle(color = GoldPrimary.copy(alpha = 0.6f)) }
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "খেলার মেনু",
                        fontFamily = NotoSerifBengaliFontFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = GoldBright
                    )
                    Text(
                        text = "গতি: ${state.gameSpeed.labelBn}",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 12.sp,
                        color = MutedSlate
                    )
                }
            }

            // 1. Property Buy
            item {
                MenuSheetItem(
                    icon = Icons.Filled.ShoppingCart,
                    title = "সম্পত্তি ক্রয়",
                    subtitle = if (canBuyPending) "বর্তমান সম্পত্তিটি কিনুন" else "বর্তমানে কোনো ক্রয় অপেক্ষমাণ নেই",
                    enabled = canBuyPending,
                    accentColor = MoneyGainGreen,
                    onClick = onBuyProperty,
                    testTag = "menu_buy_property"
                )
            }
            // 2. Property Mortgage
            item {
                MenuSheetItem(
                    icon = Icons.Filled.AccountBalance,
                    title = "সম্পত্তি বন্ধক",
                    subtitle = "সম্পত্তি বন্ধক রাখুন বা মুক্ত করুন",
                    enabled = hasOwnedProps,
                    accentColor = InfoAmber,
                    onClick = onMortgageProperty,
                    testTag = "menu_mortgage_property"
                )
            }
            // 3. House Construction
            item {
                MenuSheetItem(
                    icon = Icons.Filled.AddHome,
                    title = "বাড়ি নির্মাণ",
                    subtitle = "পূর্ণ রঙের সেটে বাড়ি তৈরি করুন",
                    enabled = hasOwnedProps,
                    accentColor = HouseGreen,
                    onClick = onBuildHouse,
                    testTag = "menu_build_house"
                )
            }
            // 4. Hotel Construction
            item {
                MenuSheetItem(
                    icon = Icons.Filled.Apartment,
                    title = "হোটেল নির্মাণ",
                    subtitle = "৪টি বাড়ির পর হোটেল উন্নীত করুন",
                    enabled = hasOwnedProps,
                    accentColor = HotelRed,
                    onClick = onBuildHotel,
                    testTag = "menu_build_hotel"
                )
            }
            // 5. Sell Property
            item {
                MenuSheetItem(
                    icon = Icons.Filled.Sell,
                    title = "সম্পত্তি বিক্রি",
                    subtitle = "ব্যাংকে সম্পত্তি বা বাড়ি বিক্রি করুন",
                    enabled = hasOwnedProps,
                    accentColor = MoneyLossRed,
                    onClick = onSellProperty,
                    testTag = "menu_sell_property"
                )
            }
            // 6. Player-to-Player Trade
            item {
                MenuSheetItem(
                    icon = Icons.Filled.SwapHoriz,
                    title = "খেলোয়াড় লেনদেন",
                    subtitle = "অন্য খেলোয়াড়ের সাথে জমি/টাকা বিনিময়",
                    enabled = canTrade,
                    accentColor = GoldPrimary,
                    onClick = onOpenTrade,
                    testTag = "menu_trade"
                )
            }
            // 7. Game History / Logs + All Players
            item {
                MenuSheetItem(
                    icon = Icons.Filled.History,
                    title = "খেলার ইতিহাস ও খেলোয়াড়",
                    subtitle = "সকল খেলোয়াড়ের অবস্থা ও লগ দেখুন",
                    enabled = true,
                    accentColor = GoldBright,
                    onClick = onOpenLogs,
                    testTag = "menu_logs"
                )
            }
            // 8. Sound Settings
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(FrameElevated)
                        .border(1.dp, FrameBorder, RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleSound)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("menu_sound_toggle"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(EmeraldFeltMid, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = "সাউন্ড সেটিংস",
                                tint = GoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "সাউন্ড সেটিংস",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = WarmCreamText
                            )
                            Text(
                                text = if (state.soundEnabled) "গেম সাউন্ড চালু আছে" else "গেম সাউন্ড বন্ধ আছে",
                                fontFamily = HindSiliguriFontFamily,
                                fontSize = 11.5.sp,
                                color = MutedSlate
                            )
                        }
                    }
                    Switch(
                        checked = state.soundEnabled,
                        onCheckedChange = { onToggleSound() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GoldInk,
                            checkedTrackColor = GoldPrimary
                        )
                    )
                }
            }
            // 9. Game Settings
            item {
                MenuSheetItem(
                    icon = Icons.Filled.Settings,
                    title = "গেম সেটিংস",
                    subtitle = "গতি (0.5x / 1x / 2x), Wi-Fi নিয়ন্ত্রণ ও লবি",
                    enabled = true,
                    accentColor = EmeraldFeltBright,
                    onClick = onOpenSettings,
                    testTag = "menu_game_settings"
                )
            }
        }
    }
}

@Composable
private fun MenuSheetItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(RoundedCornerShape(14.dp))
            .background(FrameElevated)
            .border(1.dp, if (enabled) accentColor.copy(alpha = 0.55f) else FrameBorder, RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .background(accentColor.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = WarmCreamText
            )
            Text(
                text = subtitle,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 11.5.sp,
                color = MutedSlate
            )
        }
        Icon(
            imageVector = Icons.Filled.ChevronRight,
            contentDescription = null,
            tint = GoldBright.copy(alpha = if (enabled) 0.9f else 0.35f)
        )
    }
}

@Composable
private fun GameSettingsDialog(
    state: GameState,
    onSetSpeed: (GameSpeed) -> Unit,
    onPauseSaveHost: () -> Unit,
    onTakeOverDisconnectedWithBot: (Int) -> Unit,
    onBackToLobby: () -> Unit,
    onDismiss: () -> Unit
) {
    val disconnectedHumans = state.players.filter {
        !it.isBot && !it.isBankrupt && it.id != state.localPlayerId &&
            it.connectionStatus == ConnectionStatus.DISCONNECTED
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(FrameSurface)
                .border(2.dp, GoldPrimary, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "গেম সেটিংস",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "বন্ধ করুন", tint = WarmCreamText)
                }
            }

            // 0.5x / 1x / 2x Speed Control (moved from top bar into Game Settings!)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "খেলার ও বটের গতি (0.5x / 1x / 2x)",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 12.5.sp,
                    color = MutedSlate
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameSpeed.entries.forEach { spd ->
                        SelectablePill(
                            text = spd.labelBn,
                            selected = state.gameSpeed == spd,
                            onClick = { onSetSpeed(spd) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_speed_${spd.labelBn}")
                        )
                    }
                }
            }

            // Host Wi-Fi Pause & Save + Disconnected Player Bot Takeover
            if (state.wifiRole == WifiSessionRole.HOST) {
                HorizontalDivider(color = FrameBorder)
                Button(
                    onClick = onPauseSaveHost,
                    colors = ButtonDefaults.buttonColors(containerColor = InfoAmber, contentColor = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.PauseCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("বিরতি দিন ও সংরক্ষণ করুন", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                }

                if (disconnectedHumans.isNotEmpty()) {
                    Text(
                        text = "বিচ্ছিন্ন খেলোয়াড় (বট দায়িত্ব দিতে পারেন):",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 12.sp,
                        color = MoneyLossRed
                    )
                    disconnectedHumans.forEach { p ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(FrameElevated, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(p.name, fontFamily = HindSiliguriFontFamily, color = WarmCreamText, fontWeight = FontWeight.Bold)
                            TextButton(
                                onClick = { onTakeOverDisconnectedWithBot(p.id) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text("এআই বট চালু", fontFamily = HindSiliguriFontFamily, color = GoldBright, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = FrameBorder)

            OutlinedButton(
                onClick = onBackToLobby,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("settings_exit_to_lobby")
            ) {
                Icon(Icons.Filled.ExitToApp, contentDescription = null, tint = MoneyLossRed)
                Spacer(modifier = Modifier.width(6.dp))
                Text("লবিতে ফিরে যান", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold, color = MoneyLossRed)
            }
        }
    }
}

@Composable
private fun WifiInterruptionOverlay(
    state: GameState,
    onResumeHost: () -> Unit,
    onBackToLobby: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 320.dp)
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(22.dp))
                .background(FrameSurface)
                .border(2.5.dp, GoldBright, RoundedCornerShape(22.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (state.hostDisconnected) Icons.Filled.WifiOff else Icons.Filled.PauseCircle,
                contentDescription = null,
                tint = if (state.hostDisconnected) MoneyLossRed else GoldBright,
                modifier = Modifier.size(46.dp)
            )
            Text(
                text = if (state.hostDisconnected) "হোস্টের সংযোগ বিচ্ছিন্ন!" else "খেলা সাময়িকভাবে বিরত",
                fontFamily = NotoSerifBengaliFontFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (state.hostDisconnected)
                    "হোস্ট পুনরায় খেলা চালু করলে আপনি একই Wi-Fi রুমে আবার সংযুক্ত হতে পারবেন।"
                else
                    "হোস্ট খেলাটি স্থানীয়ভাবে সংরক্ষণ করেছেন। পুনরায় চালু হলে খেলা চলবে।",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 13.sp,
                color = WarmCreamText,
                textAlign = TextAlign.Center
            )
            if (state.wifiRole == WifiSessionRole.HOST && state.isHostPaused) {
                Button(
                    onClick = onResumeHost,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = GoldInk),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("খেলা পুনরায় চালু করুন", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
                }
            }
            OutlinedButton(
                onClick = onBackToLobby,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("লবিতে ফিরে যান", fontFamily = HindSiliguriFontFamily, color = WarmCreamText, fontWeight = FontWeight.Bold)
            }
        }
    }
}
