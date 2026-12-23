package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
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
 * 40-Tile Square Emerald Board Perimeter Layout with ENLARGED outer property tiles
 * and a tighter, compact center arena:
 * - Corner/outer strip thickness = 2.24x regular tile width (significantly thicker than before!).
 * - Bottom row (right -> left): 0..10
 * - Left column (bottom -> top): 11..19 (horizontal upright layout!)
 * - Top row (left -> right): 20..30 (upright, never upside-down or clipped!)
 * - Right column (top -> bottom): 31..39 (horizontal upright layout!)
 */
@Composable
fun BoardView(
    state: GameState,
    onTileClick: (Int) -> Unit,
    onCenterDiceRoll: (() -> Unit)? = null,
    onDismissBigEvent: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(16.dp))
            .background(FrameElevated, RoundedCornerShape(16.dp))
            .border(2.5.dp, GoldDeep.copy(alpha = 0.88f), RoundedCornerShape(16.dp))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        val boardSize = minOf(maxWidth, maxHeight)
        // Enlarged outer tiles! 2 * 2.24 + 9 * 1.0 = 13.48 * unitSize
        // At ~370dp board: unitSize ~27.5dp, outer strip thickness (cornerSize) ~61.5dp (+40% larger!)
        val unitSize = boardSize / 13.48f
        val cornerSize = unitSize * 2.24f

        Box(
            modifier = Modifier
                .size(boardSize)
                .clip(RoundedCornerShape(12.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(EmeraldFeltBright, EmeraldFeltMid, EmeraldFeltDeep)
                    )
                )
        ) {
            // Subtle decorative center arena border frame
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = cornerSize.toPx() + 3f
                val span = size.width - inset * 2f
                if (span > 0f) {
                    drawRect(
                        color = GoldBright.copy(alpha = 0.20f),
                        topLeft = Offset(inset, inset),
                        size = androidx.compose.ui.geometry.Size(span, span),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6f)
                    )
                }
            }

            // Compact Center Arena Content
            val arenaSize = boardSize - cornerSize * 2f - 4.dp
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(arenaSize),
                contentAlignment = Alignment.Center
            ) {
                CenterArena(
                    state = state,
                    arenaSize = arenaSize,
                    onTapDiceRoll = onCenterDiceRoll
                )
            }

            // Render all 40 enlarged tiles around perimeter
            state.tiles.forEach { tile ->
                val rect = tileRect(tile.index, boardSize, cornerSize, unitSize)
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

            // Render all active Pets grouped by tile in a non-overlapping mini-grid
            val petsByTile = state.players
                .filter { !it.isBankrupt }
                .groupBy { it.position }

            petsByTile.forEach { (tileIdx, occupants) ->
                val rect = tileRect(tileIdx, boardSize, cornerSize, unitSize)
                val count = occupants.size
                val isSide = tileIdx in 11..19 || tileIdx in 31..39
                val cols = if (count <= 1) 1 else if (isSide) minOf(count, 3) else if (count <= 4) 2 else 3
                val rows = (count + cols - 1) / cols
                val minDim = minOf(rect.w, rect.h)
                val petSize = when {
                    count == 1 -> (minDim * 0.78f).coerceIn(19.dp, 28.dp)
                    count <= 4 -> (minDim * 0.56f).coerceIn(14.dp, 20.dp)
                    else -> (minDim * 0.44f).coerceIn(12.dp, 16.dp)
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

            // Prominent Animated Big Event Popup centered over arena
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

private enum class TileOrientation { CORNER, VERTICAL, LEFT_SIDE, RIGHT_SIDE }

private fun tileOrientation(index: Int): TileOrientation = when (index) {
    0, 10, 20, 30 -> TileOrientation.CORNER
    in 11..19 -> TileOrientation.LEFT_SIDE
    in 31..39 -> TileOrientation.RIGHT_SIDE
    else -> TileOrientation.VERTICAL
}

private data class TilePlacement(val x: Dp, val y: Dp, val w: Dp, val h: Dp)

private fun tileRect(index: Int, board: Dp, corner: Dp, unit: Dp): TilePlacement {
    return when (index) {
        0 -> TilePlacement(board - corner, board - corner, corner, corner)
        in 1..9 -> TilePlacement(
            x = board - corner - unit * index,
            y = board - corner,
            w = unit,
            h = corner
        )
        10 -> TilePlacement(0.dp, board - corner, corner, corner)
        in 11..19 -> TilePlacement(
            x = 0.dp,
            y = board - corner - unit * (index - 10),
            w = corner,
            h = unit
        )
        20 -> TilePlacement(0.dp, 0.dp, corner, corner)
        in 21..29 -> TilePlacement(
            x = corner + unit * (index - 21),
            y = 0.dp,
            w = unit,
            h = corner
        )
        30 -> TilePlacement(board - corner, 0.dp, corner, corner)
        else -> TilePlacement(
            x = board - corner,
            y = corner + unit * (index - 31),
            w = corner,
            h = unit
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
            // LEFT / RIGHT SIDE TILES (wide ~61.5dp x tall ~27.5dp) — upright horizontal layout!
            val stripOnRight = orientation == TileOrientation.LEFT_SIDE
            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                if (!stripOnRight && tile.type == TileType.PROPERTY && tile.colorGroup != null) {
                    SideColorBar(color = tile.colorGroup.color, ownership = ownership)
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(horizontal = 2.dp, vertical = 1.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val icon = tileIcon(tile.type, tile.index)
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tile.nameBn,
                                tint = tileIconTint(tile.type),
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        Text(
                            text = tile.shortNameBn,
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 7.4.sp,
                            lineHeight = 8.4.sp,
                            fontWeight = FontWeight.Bold,
                            color = TileInk,
                            maxLines = 1,
                            overflow = TextOverflow.Clip
                        )
                    }
                    if (tile.price > 0) {
                        Text(
                            text = "৳${tile.price}",
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 6.7.sp,
                            lineHeight = 7.5.sp,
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
            // CORNERS + TOP/BOTTOM TILES (tall ~61.5dp) — thick horizontal color bar + big crisp labels
            if (tile.type == TileType.PROPERTY && tile.colorGroup != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.5.dp)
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
                        top = if (tile.type == TileType.PROPERTY) 10.5.dp else 3.dp,
                        bottom = 2.dp,
                        start = 1.dp,
                        end = 1.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val icon = tileIcon(tile.type, tile.index)
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tile.nameBn,
                        tint = tileIconTint(tile.type),
                        modifier = Modifier.size(if (isCorner) 20.dp else 13.dp)
                    )
                }

                Text(
                    text = tile.shortNameBn,
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = if (isCorner) 8.8.sp else 6.6.sp,
                    lineHeight = if (isCorner) 10.2.sp else 7.8.sp,
                    fontWeight = FontWeight.Bold,
                    color = TileInk,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Clip
                )

                if (tile.price > 0) {
                    Text(
                        text = "৳${tile.price}",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 6.7.sp,
                        lineHeight = 7.6.sp,
                        fontWeight = FontWeight.Bold,
                        color = ownerColor ?: TileSubInk,
                        maxLines = 1
                    )
                } else if (tile.type == TileType.START) {
                    Text(
                        text = "+৳200",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = MoneyGainGreen,
                        maxLines = 1
                    )
                }
            }
        }

        // Dual-color ownership corner pin badge
        if (ownerColor != null && !isCorner) {
            Box(
                modifier = Modifier
                    .align(if (orientation == TileOrientation.LEFT_SIDE) Alignment.TopStart else Alignment.TopEnd)
                    .padding(1.5.dp)
                    .size(7.dp)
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
                        fontSize = 6.sp,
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
                    .size(width = 9.5.dp, height = 6.dp)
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

private fun tileIcon(type: TileType, index: Int): ImageVector? = when (type) {
    TileType.START -> Icons.Filled.Flag
    TileType.JAIL -> Icons.Filled.Lock
    TileType.REST_HOUSE -> Icons.Filled.Weekend
    TileType.GO_TO_JAIL -> Icons.Filled.Gavel
    TileType.STATION -> Icons.Filled.Train
    TileType.UTILITY -> if (index == 12) Icons.Filled.Bolt else Icons.Filled.WaterDrop
    TileType.FORTUNE -> Icons.Filled.Casino
    TileType.CHANCE -> Icons.Filled.AutoAwesome
    TileType.TAX -> Icons.Filled.ReceiptLong
    TileType.PROPERTY -> null
}

private fun tileIconTint(type: TileType): Color = when (type) {
    TileType.START -> Color(0xFFB45309)
    TileType.JAIL -> Color(0xFF991B1B)
    TileType.REST_HOUSE -> Color(0xFF0369A1)
    TileType.GO_TO_JAIL -> Color(0xFF9D174D)
    TileType.STATION -> Color(0xFF5B21B6)
    TileType.UTILITY -> Color(0xFF0E7490)
    TileType.FORTUNE -> Color(0xFF15803D)
    TileType.CHANCE -> Color(0xFFC2410C)
    TileType.TAX -> Color(0xFFB91C1C)
    TileType.PROPERTY -> TileInk
}

@Composable
private fun CenterArena(
    state: GameState,
    arenaSize: Dp,
    onTapDiceRoll: (() -> Unit)?
) {
    val active = state.activePlayer
    val canRoll = active != null && !active.isBot && !active.isBankrupt && state.turnPhase == TurnPhase.WAITING_ROLL

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Compact Title & Active Turn Status Chip
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "ধনী হওয়ার মজার খেলা",
                fontFamily = NotoSerifBengaliFontFamily,
                fontSize = if (arenaSize < 220.dp) 11.sp else 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = GoldBright,
                textAlign = TextAlign.Center
            )
            if (state.statusBannerBn.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .background(FrameDark.copy(alpha = 0.62f), RoundedCornerShape(8.dp))
                        .border(0.75.dp, GoldPrimary.copy(alpha = 0.48f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = state.statusBannerBn,
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 9.sp,
                        lineHeight = 11.sp,
                        color = WarmCreamText,
                        maxLines = 2,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Compact Centered 3D Dice (clickable when it's human's turn!)
        Twin3DDiceArena(
            die1 = state.die1,
            die2 = state.die2,
            isRolling = state.turnPhase == TurnPhase.ROLLING_DICE,
            showDoublesBanner = state.showDoublesBanner,
            gameSpeed = state.gameSpeed,
            canTapToRoll = canRoll,
            onTapRoll = onTapDiceRoll,
            diceSize = if (arenaSize < 220.dp) 30.dp else 35.dp
        )

        // Compact Event Deck Badges (Deck A: ভাগ্য & Deck B: সুযোগ)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            DeckMiniStack(
                label = "ভাগ্য পরীক্ষা",
                count = state.fortuneDeck.size,
                color = Color(0xFFB45309),
                icon = Icons.Filled.Casino
            )
            DeckMiniStack(
                label = "সুযোগ গ্রহণ",
                count = state.chanceDeck.size,
                color = Color(0xFF047857),
                icon = Icons.Filled.AutoAwesome
            )
        }
    }
}

@Composable
private fun DeckMiniStack(
    label: String,
    count: Int,
    color: Color,
    icon: ImageVector
) {
    Column(
        modifier = Modifier
            .shadow(3.dp, RoundedCornerShape(7.dp))
            .background(color.copy(alpha = 0.92f), RoundedCornerShape(7.dp))
            .border(1.dp, GoldBright.copy(alpha = 0.72f), RoundedCornerShape(7.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = GoldBright,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
        }
        Text(
            text = "$count কার্ড",
            fontFamily = HindSiliguriFontFamily,
            fontSize = 6.8.sp,
            color = Color.White.copy(alpha = 0.88f)
        )
    }
}
