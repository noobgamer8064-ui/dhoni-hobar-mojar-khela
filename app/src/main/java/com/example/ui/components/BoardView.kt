package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import com.example.ui.theme.*

/**
 * Full-Screen Board-Centric 40-Tile Emerald Perimeter Board:
 * - Portrait-first adaptive sizing (~85–90% usable screen space) with larger, spacious property tiles.
 * - Full Bengali city names (never abbreviated/upside-down/clipped) + landmark icons + prices + color sets.
 * - Center Game Area: Local Player Info Card, Interactive 3D Dice + Turn Control, and 2 Tappable Card Decks.
 */
@Composable
fun BoardView(
    state: GameState,
    onTileClick: (Int) -> Unit,
    onCenterDiceRoll: (() -> Unit)? = null,
    onCenterEndTurn: (() -> Unit)? = null,
    onPayJailBail: (() -> Unit)? = null,
    onUseJailFreeCard: (() -> Unit)? = null,
    onDeckClick: ((CardDeckType) -> Unit)? = null,
    onDismissBigEvent: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        val isPortrait = maxHeight >= maxWidth
        val boardW: Dp
        val boardH: Dp
        if (isPortrait) {
            boardW = maxWidth.coerceAtMost(580.dp)
            boardH = minOf(maxHeight, boardW * 1.56f).coerceAtLeast(minOf(maxWidth, maxHeight))
        } else {
            boardH = maxHeight.coerceAtMost(580.dp)
            boardW = minOf(maxWidth, boardH * 1.24f)
        }

        // Spacious perimeter tiles: 2 * corner + 9 * unit
        val unitW = boardW / 12.80f
        val cornerW = unitW * 1.90f
        val unitH = boardH / 12.50f
        val cornerH = unitH * 1.75f

        Box(
            modifier = Modifier
                .size(width = boardW, height = boardH)
                .shadow(14.dp, RoundedCornerShape(16.dp))
                .background(FrameElevated, RoundedCornerShape(16.dp))
                .border(2.5.dp, GoldDeep.copy(alpha = 0.88f), RoundedCornerShape(16.dp))
                .padding(3.dp)
        ) {
            val innerW = boardW - 6.dp
            val innerH = boardH - 6.dp
            val uW = innerW / 12.80f
            val cW = uW * 1.90f
            val uH = innerH / 12.50f
            val cH = uH * 1.75f

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(EmeraldFeltBright, EmeraldFeltMid, EmeraldFeltDeep)
                        )
                    )
            ) {
                // Decorative gold arena frame
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val insetX = cW.toPx() + 3f
                    val insetY = cH.toPx() + 3f
                    val spanW = size.width - insetX * 2f
                    val spanH = size.height - insetY * 2f
                    if (spanW > 0f && spanH > 0f) {
                        drawRect(
                            color = GoldBright.copy(alpha = 0.24f),
                            topLeft = Offset(insetX, insetY),
                            size = androidx.compose.ui.geometry.Size(spanW, spanH),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f)
                        )
                    }
                }

                // Center Game Area (Player Info, Twin 3D Dice, Card Decks)
                val arenaW = (innerW - cW * 2f - 4.dp).coerceAtLeast(120.dp)
                val arenaH = (innerH - cH * 2f - 4.dp).coerceAtLeast(140.dp)
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(width = arenaW, height = arenaH),
                    contentAlignment = Alignment.Center
                ) {
                    CenterArena(
                        state = state,
                        arenaW = arenaW,
                        arenaH = arenaH,
                        onTapDiceRoll = onCenterDiceRoll,
                        onEndTurn = onCenterEndTurn,
                        onPayJailBail = onPayJailBail,
                        onUseJailFreeCard = onUseJailFreeCard,
                        onDeckClick = onDeckClick
                    )
                }

                // 40 Perimeter Tiles
                state.tiles.forEach { tile ->
                    val rect = tileRect(tile.index, innerW, innerH, cW, cH, uW, uH)
                    val orientation = tileOrientation(tile.index)
                    val ownership = state.ownership[tile.index]
                    val owner = ownership?.let { state.players.getOrNull(it.ownerId) }
                    val isOnPath = tile.index in state.lastMovePath
                    val buildFx = state.buildEffects.firstOrNull { it.tileIndex == tile.index }

                    BoardTileCell(
                        tile = tile,
                        orientation = orientation,
                        ownership = ownership,
                        ownerColor = owner?.colorOption?.color,
                        isOnPath = isOnPath,
                        buildEffect = buildFx,
                        onClick = { onTileClick(tile.index) },
                        modifier = Modifier
                            .offset(x = rect.x, y = rect.y)
                            .size(width = rect.w, height = rect.h)
                            .testTag("board_tile_${tile.index}")
                    )
                }

                // Active Pet Tokens arranged cleanly per tile
                val petsByTile = state.players
                    .filter { !it.isBankrupt }
                    .groupBy { it.position }

                petsByTile.forEach { (tileIdx, occupants) ->
                    val rect = tileRect(tileIdx, innerW, innerH, cW, cH, uW, uH)
                    val count = occupants.size
                    val isSide = tileIdx in 11..19 || tileIdx in 31..39
                    val cols = if (count <= 1) 1 else if (isSide) minOf(count, 3) else if (count <= 4) 2 else 3
                    val rows = (count + cols - 1) / cols
                    val minDim = minOf(rect.w, rect.h)
                    val petSize = when {
                        count == 1 -> (minDim * 0.72f).coerceIn(18.dp, 26.dp)
                        count <= 4 -> (minDim * 0.52f).coerceIn(13.dp, 19.dp)
                        else -> (minDim * 0.42f).coerceIn(11.dp, 15.dp)
                    }

                    occupants.forEachIndexed { occIdx, player ->
                        val col = occIdx % cols
                        val row = occIdx / cols
                        val cellW = rect.w / cols
                        val cellH = rect.h / rows
                        val centerX = rect.x + cellW * col + cellW / 2f
                        val centerY = rect.y + cellH * row + cellH / 2f
                        val isActive = player.id == state.activePlayer?.id
                        val showTag = count <= 2 && !isSide

                        Box(
                            modifier = Modifier
                                .offset(
                                    x = centerX - (petSize + 8.dp) / 2f,
                                    y = centerY - (if (showTag) petSize + 10.dp else petSize) / 2f
                                )
                                .width(petSize + 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            PetTokenWithTag(
                                pet = player.pet,
                                ringColor = player.colorOption.color,
                                nameTag = if (showTag) player.name else null,
                                isActive = isActive,
                                size = petSize
                            )
                        }
                    }
                }

                // Animated Big Event Popup over arena
                BigEventPopupOverlay(
                    event = state.activeBigEvent,
                    gameSpeed = state.gameSpeed,
                    onDismiss = onDismissBigEvent,
                    modifier = Modifier.fillMaxSize()
                )

                // Flying Money overlay scaled by gameSpeed
                FlyingMoneyOverlay(
                    events = state.flyingMoneyEvents,
                    gameSpeed = state.gameSpeed,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

private enum class TileOrientation { CORNER, VERTICAL, LEFT_SIDE, RIGHT_SIDE }

private fun tileOrientation(index: Int): TileOrientation = when (index) {
    0, 10, 20, 30 -> TileOrientation.CORNER
    in 11..19 -> TileOrientation.LEFT_SIDE
    in 31..39 -> TileOrientation.RIGHT_SIDE
    else -> TileOrientation.VERTICAL
}

private data class TilePlacement(val x: Dp, val y: Dp, val w: Dp, val h: Dp)

private fun tileRect(
    index: Int,
    boardW: Dp,
    boardH: Dp,
    cornerW: Dp,
    cornerH: Dp,
    unitW: Dp,
    unitH: Dp
): TilePlacement {
    return when (index) {
        0 -> TilePlacement(boardW - cornerW, boardH - cornerH, cornerW, cornerH)
        in 1..9 -> TilePlacement(
            x = boardW - cornerW - unitW * index,
            y = boardH - cornerH,
            w = unitW,
            h = cornerH
        )
        10 -> TilePlacement(0.dp, boardH - cornerH, cornerW, cornerH)
        in 11..19 -> TilePlacement(
            x = 0.dp,
            y = boardH - cornerH - unitH * (index - 10),
            w = cornerW,
            h = unitH
        )
        20 -> TilePlacement(0.dp, 0.dp, cornerW, cornerH)
        in 21..29 -> TilePlacement(
            x = cornerW + unitW * (index - 21),
            y = 0.dp,
            w = unitW,
            h = cornerH
        )
        30 -> TilePlacement(boardW - cornerW, 0.dp, cornerW, cornerH)
        else -> TilePlacement(
            x = boardW - cornerW,
            y = cornerH + unitH * (index - 31),
            w = cornerW,
            h = unitH
        )
    }
}

@Composable
private fun BoardTileCell(
    tile: BoardTile,
    orientation: TileOrientation,
    ownership: TileOwnership?,
    ownerColor: Color?,
    isOnPath: Boolean,
    buildEffect: BuildEffectEvent?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isCorner = orientation == TileOrientation.CORNER
    val isHorizontalSide = orientation == TileOrientation.LEFT_SIDE || orientation == TileOrientation.RIGHT_SIDE
    val isMortgaged = ownership?.isMortgaged == true

    val bgTint = when (tile.type) {
        TileType.START -> CornerStartTint
        TileType.JAIL -> CornerJailTint
        TileType.REST_HOUSE -> CornerRestTint
        TileType.GO_TO_JAIL -> CornerGoJailTint
        TileType.STATION -> StationTint
        TileType.UTILITY -> UtilityTint
        TileType.FORTUNE -> FortuneTint
        TileType.CHANCE -> ChanceTint
        TileType.TAX -> TaxTint
        TileType.PROPERTY -> if (tile.index % 2 == 0) TileIvory else TileIvoryAlt
    }

    val buildPopScale by animateFloatAsState(
        targetValue = if (buildEffect != null) 1.15f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = Spring.StiffnessMedium),
        label = "build_pop"
    )

    val borderColor = when {
        ownerColor != null -> ownerColor
        isOnPath -> GoldBright
        else -> TileBorderColor.copy(alpha = 0.7f)
    }
    val borderWidth = when {
        ownerColor != null -> 2.4.dp
        isOnPath -> 2.dp
        else -> 0.85.dp
    }

    val landmarkIcon = tileLandmarkIcon(tile)
    val iconTint = tileIconTint(tile)
    val isLongName = tile.shortNameBn.length > 9

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = buildPopScale
                scaleY = buildPopScale
            }
            .padding(0.6.dp)
            .clip(RoundedCornerShape(if (isCorner) 7.dp else 4.dp))
            .background(if (isMortgaged) bgTint.copy(alpha = 0.55f) else bgTint)
            .border(borderWidth, borderColor, RoundedCornerShape(if (isCorner) 7.dp else 4.dp))
            .clickable(onClick = onClick)
    ) {
        if (isOnPath) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GoldBright.copy(alpha = 0.24f))
            )
        }

        if (isHorizontalSide) {
            // LEFT / RIGHT SIDE TILES (wide & tall in portrait!) — upright horizontal layout
            val stripOnRight = orientation == TileOrientation.LEFT_SIDE
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (!stripOnRight && tile.type == TileType.PROPERTY && tile.colorGroup != null) {
                    SideColorBar(color = tile.colorGroup.color, ownership = ownership)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp, vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = landmarkIcon,
                            contentDescription = tile.nameBn,
                            tint = iconTint,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = tile.shortNameBn,
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = if (isLongName) 7.2.sp else 7.9.sp,
                            lineHeight = 8.6.sp,
                            fontWeight = FontWeight.Bold,
                            color = TileInk,
                            maxLines = 2,
                            textAlign = TextAlign.Center,
                            overflow = TextOverflow.Clip
                        )
                    }
                    if (tile.price > 0) {
                        Text(
                            text = "৳${tile.price}",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 7.4.sp,
                            lineHeight = 8.2.sp,
                            fontWeight = FontWeight.Bold,
                            color = ownerColor ?: TileSubInk,
                            maxLines = 1
                        )
                    }
                }
                if (stripOnRight && tile.type == TileType.PROPERTY && tile.colorGroup != null) {
                    SideColorBar(color = tile.colorGroup.color, ownership = ownership)
                }
            }
        } else {
            // CORNERS + TOP/BOTTOM TILES (tall portrait proportion — full Bengali names never clipped!)
            if (tile.type == TileType.PROPERTY && tile.colorGroup != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .background(tile.colorGroup.color)
                        .align(Alignment.TopCenter),
                    contentAlignment = Alignment.Center
                ) {
                    HouseHotelRow(ownership = ownership)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        top = if (tile.type == TileType.PROPERTY) 11.5.dp else 4.dp,
                        bottom = 3.dp,
                        start = 1.dp,
                        end = 1.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(
                    imageVector = landmarkIcon,
                    contentDescription = tile.nameBn,
                    tint = iconTint,
                    modifier = Modifier.size(if (isCorner) 22.dp else 13.dp)
                )

                Text(
                    text = tile.shortNameBn,
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = when {
                        isCorner -> 9.sp
                        isLongName -> 6.3.sp
                        else -> 7.1.sp
                    },
                    lineHeight = when {
                        isCorner -> 10.2.sp
                        isLongName -> 7.4.sp
                        else -> 8.2.sp
                    },
                    fontWeight = FontWeight.Bold,
                    color = TileInk,
                    textAlign = TextAlign.Center,
                    maxLines = if (isCorner) 2 else 3,
                    softWrap = true,
                    overflow = TextOverflow.Clip
                )

                if (tile.price > 0) {
                    Text(
                        text = "৳${tile.price}",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 7.3.sp,
                        lineHeight = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = ownerColor ?: TileSubInk,
                        maxLines = 1
                    )
                } else if (tile.type == TileType.START) {
                    Text(
                        text = "+৳200",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoneyGainGreen,
                        maxLines = 1
                    )
                } else {
                    Spacer(modifier = Modifier.height(2.dp))
                }
            }
        }

        // Dual-color ownership corner pin badge
        if (ownerColor != null && !isCorner) {
            Box(
                modifier = Modifier
                    .align(if (orientation == TileOrientation.LEFT_SIDE) Alignment.TopStart else Alignment.TopEnd)
                    .padding(1.5.dp)
                    .size(7.5.dp)
                    .background(ownerColor, CircleShape)
                    .border(0.8.dp, Color.White, CircleShape)
            )
        }

        // Mortgaged stamp overlay
        if (isMortgaged) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.44f)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .graphicsLayer { rotationZ = -14f }
                        .background(MoneyLossRed, RoundedCornerShape(3.dp))
                        .padding(horizontal = 3.5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "বন্ধক",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Golden burst when building a house/hotel
        if (buildEffect != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(GoldBright.copy(alpha = 0.42f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SideColorBar(color: Color, ownership: TileOwnership?) {
    Box(
        modifier = Modifier
            .width(8.5.dp)
            .fillMaxHeight()
            .background(color),
        contentAlignment = Alignment.Center
    ) {
        if (ownership != null && ownership.houses > 0) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                if (ownership.hasHotel) {
                    Box(
                        modifier = Modifier
                            .size(width = 6.dp, height = 8.dp)
                            .background(HotelRed, RoundedCornerShape(1.5.dp))
                            .border(0.6.dp, Color.White, RoundedCornerShape(1.5.dp))
                    )
                } else {
                    repeat(ownership.houses) {
                        Box(
                            modifier = Modifier
                                .size(4.5.dp)
                                .background(HouseGreen, RoundedCornerShape(1.dp))
                                .border(0.5.dp, Color.White, RoundedCornerShape(1.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HouseHotelRow(ownership: TileOwnership?) {
    if (ownership == null || ownership.houses <= 0) return
    Row(
        horizontalArrangement = Arrangement.spacedBy(1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (ownership.hasHotel) {
            Box(
                modifier = Modifier
                    .size(width = 10.dp, height = 6.dp)
                    .background(HotelRed, RoundedCornerShape(1.5.dp))
                    .border(0.6.dp, Color.White, RoundedCornerShape(1.5.dp))
            )
        } else {
            repeat(ownership.houses) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(HouseGreen, RoundedCornerShape(1.dp))
                        .border(0.5.dp, Color.White, RoundedCornerShape(1.dp))
                )
            }
        }
    }
}

private fun tileLandmarkIcon(tile: BoardTile): ImageVector = when (tile.type) {
    TileType.START -> Icons.Filled.Flag
    TileType.JAIL -> Icons.Filled.Lock
    TileType.REST_HOUSE -> Icons.Filled.Weekend
    TileType.GO_TO_JAIL -> Icons.Filled.Gavel
    TileType.STATION -> Icons.Filled.Train
    TileType.UTILITY -> if (tile.index == 12) Icons.Filled.Bolt else Icons.Filled.WaterDrop
    TileType.FORTUNE -> Icons.Filled.Casino
    TileType.CHANCE -> Icons.Filled.AutoAwesome
    TileType.TAX -> Icons.Filled.ReceiptLong
    TileType.PROPERTY -> when (tile.index) {
        16, 17, 18 -> Icons.Filled.DirectionsBoat // Barishal / Patuakhali / Bhola
        27, 29, 31 -> Icons.Filled.Park // Sylhet / Moulvibazar / Srimangal tea & nature
        33, 34 -> Icons.Filled.Landscape // Cox's Bazar / Bandarban
        36, 37, 39 -> Icons.Filled.Apartment // Dhanmondi / Banani / Gulshan
        else -> Icons.Filled.LocationCity
    }
}

private fun tileIconTint(tile: BoardTile): Color = when (tile.type) {
    TileType.START -> Color(0xFFB45309)
    TileType.JAIL -> Color(0xFF991B1B)
    TileType.REST_HOUSE -> Color(0xFF0369A1)
    TileType.GO_TO_JAIL -> Color(0xFF9D174D)
    TileType.STATION -> Color(0xFF5B21B6)
    TileType.UTILITY -> Color(0xFF0E7490)
    TileType.FORTUNE -> Color(0xFF15803D)
    TileType.CHANCE -> Color(0xFFC2410C)
    TileType.TAX -> Color(0xFFB91C1C)
    TileType.PROPERTY -> tile.colorGroup?.color?.copy(alpha = 0.88f) ?: TileInk
}

@Composable
private fun CenterArena(
    state: GameState,
    arenaW: Dp,
    arenaH: Dp,
    onTapDiceRoll: (() -> Unit)?,
    onEndTurn: (() -> Unit)?,
    onPayJailBail: (() -> Unit)?,
    onUseJailFreeCard: (() -> Unit)?,
    onDeckClick: ((CardDeckType) -> Unit)?
) {
    val active = state.activePlayer
    val local = state.localPlayer
    val isMyTurn = active != null && local != null && active.id == local.id && !active.isBot && !active.isBankrupt
    val canRoll = isMyTurn && state.turnPhase == TurnPhase.WAITING_ROLL
    val canEndTurn = isMyTurn && state.turnPhase == TurnPhase.TURN_READY_TO_END
    val compact = arenaH < 280.dp || arenaW < 210.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // 1. My Player Information Card (ONLY this device's human player!)
        if (local != null) {
            LocalPlayerCenterCard(
                player = local,
                ownedCount = GameEngine.ownedTileCount(state, local.id),
                activePlayer = active,
                isMyTurn = isMyTurn,
                compact = compact
            )
        }

        // Contextual Jail quick actions when it's local human's turn in Jail
        if (isMyTurn && local != null && local.inJail && state.turnPhase == TurnPhase.WAITING_ROLL) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (local.jailFreeCards > 0 && onUseJailFreeCard != null) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MoneyGainGreen)
                            .clickable(onClick = onUseJailFreeCard)
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("center_use_jail_card")
                    ) {
                        Text(
                            text = "মুক্তি পাস",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                if (onPayJailBail != null) {
                    val canPay = local.cash >= BoardData.JAIL_BAIL
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (canPay) GoldPrimary else FrameElevated)
                            .clickable(enabled = canPay, onClick = onPayJailBail)
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("center_pay_jail_bail")
                    ) {
                        Text(
                            text = "জামিন ৳50",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (canPay) GoldInk else MutedSlate
                        )
                    }
                }
            }
        }

        // 2. Center Dice System & Live Status
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Twin3DDiceArena(
                die1 = state.die1,
                die2 = state.die2,
                isRolling = state.turnPhase == TurnPhase.ROLLING_DICE,
                showDoublesBanner = state.showDoublesBanner,
                gameSpeed = state.gameSpeed,
                canTapToRoll = canRoll,
                onTapRoll = onTapDiceRoll,
                diceSize = if (compact) 34.dp else 44.dp
            )

            AnimatedVisibility(
                visible = canEndTurn && onEndTurn != null,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut()
            ) {
                Button(
                    onClick = { onEndTurn?.invoke() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.bonusTurnAvailable) GoldPrimary else EmeraldFeltBright,
                        contentColor = if (state.bonusTurnAvailable) GoldInk else Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .border(1.5.dp, GoldBright, RoundedCornerShape(14.dp))
                        .testTag("center_end_turn_button")
                ) {
                    Icon(
                        imageVector = if (state.bonusTurnAvailable) Icons.Filled.Casino else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.bonusTurnAvailable) "বোনাস চাল নিন" else "চাল শেষ করুন",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (state.statusBannerBn.isNotBlank() && !canEndTurn) {
                Box(
                    modifier = Modifier
                        .background(FrameDark.copy(alpha = 0.65f), RoundedCornerShape(9.dp))
                        .border(0.8.dp, GoldPrimary.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = state.statusBannerBn,
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = if (compact) 9.sp else 10.5.sp,
                        lineHeight = 13.sp,
                        color = WarmCreamText,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // 3. Two Tappable Styled Card Decks (ভাগ্য পরীক্ষা & সুযোগ গ্রহণ)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CenterCardDeckButton(
                label = "ভাগ্য পরীক্ষা",
                count = state.fortuneDeck.size,
                color = Color(0xFFB45309),
                icon = Icons.Filled.Casino,
                onClick = { onDeckClick?.invoke(CardDeckType.FORTUNE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("center_deck_fortune")
            )
            CenterCardDeckButton(
                label = "সুযোগ গ্রহণ",
                count = state.chanceDeck.size,
                color = Color(0xFF047857),
                icon = Icons.Filled.AutoAwesome,
                onClick = { onDeckClick?.invoke(CardDeckType.CHANCE) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("center_deck_chance")
            )
        }
    }
}

@Composable
private fun LocalPlayerCenterCard(
    player: PlayerState,
    ownedCount: Int,
    activePlayer: PlayerState?,
    isMyTurn: Boolean,
    compact: Boolean
) {
    val turnLabel = when {
        player.isBankrupt -> "আপনি দেউলিয়া"
        isMyTurn -> "আপনার চাল"
        activePlayer != null -> "${activePlayer.name}-এর চাল"
        else -> "অপেক্ষা করুন"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(FrameSurface.copy(alpha = 0.94f))
            .border(
                width = if (isMyTurn) 2.dp else 1.2.dp,
                color = if (isMyTurn) GoldBright else player.colorOption.color,
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = if (compact) 5.dp else 8.dp)
            .testTag("local_player_center_card"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(if (compact) 32.dp else 38.dp)
                    .background(TileIvory, CircleShape)
                    .border(2.2.dp, player.colorOption.color, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                PetAvatarIcon(pet = player.pet, size = if (compact) 25.dp else 30.dp)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = if (compact) 12.sp else 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = WarmCreamText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = GameEngine.formatTaka(player.cash),
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = if (compact) 13.sp else 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldBright
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .background(
                            if (isMyTurn) GoldPrimary else FrameElevated,
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = turnLabel,
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isMyTurn) GoldInk else WarmCreamText,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "জমি: $ownedCount",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 10.sp,
                    color = MutedSlate
                )
            }
        }
    }
}

@Composable
private fun CenterCardDeckButton(
    label: String,
    count: Int,
    color: Color,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 3D layered card deck appearance with >= 48dp height touch target
    Box(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color.copy(alpha = 0.94f))
            .border(1.5.dp, GoldBright.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = GoldBright,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = label,
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1
                )
            }
            Text(
                text = "$count কার্ড • দেখুন",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 8.5.sp,
                color = Color.White.copy(alpha = 0.88f),
                maxLines = 1
            )
        }
    }
}
