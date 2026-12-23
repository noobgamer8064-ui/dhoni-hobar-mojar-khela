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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

/**
 * Compact Twin 3D dice with perspective spin, collision bounce, ready-to-roll pulse,
 * and doubles golden sparkle ring. Animation speed scales with GameSpeed (0.5x / 1x / 2x).
 */
@Composable
fun Twin3DDiceArena(
    die1: Int,
    die2: Int,
    isRolling: Boolean,
    showDoublesBanner: Boolean,
    gameSpeed: GameSpeed = GameSpeed.NORMAL,
    canTapToRoll: Boolean = false,
    onTapRoll: (() -> Unit)? = null,
    diceSize: Dp = 34.dp,
    modifier: Modifier = Modifier
) {
    val speedFactor = gameSpeed.delayFactor
    val spinDuration = (260 * speedFactor).toInt().coerceIn(130, 560)
    val tickDelay = (75 * speedFactor).toLong().coerceIn(40L, 160L)

    val infinite = rememberInfiniteTransition(label = "dice_spin")
    val spinX by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(spinDuration, easing = LinearEasing)),
        label = "spinX"
    )
    val spinY by infinite.animateFloat(
        initialValue = 0f,
        targetValue = -360f,
        animationSpec = infiniteRepeatable(tween((spinDuration * 1.18f).toInt(), easing = LinearEasing)),
        label = "spinY"
    )
    val readyPulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (canTapToRoll && !isRolling) 1.07f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ready_pulse"
    )
    val settleScale by animateFloatAsState(
        targetValue = if (isRolling) 1.14f else 1f,
        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow),
        label = "dice_scale"
    )
    var displayD1 by remember { mutableIntStateOf(die1) }
    var displayD2 by remember { mutableIntStateOf(die2) }

    LaunchedEffect(isRolling, die1, die2, tickDelay) {
        if (isRolling) {
            while (true) {
                displayD1 = (displayD1 % 6) + 1
                displayD2 = ((displayD2 + 2) % 6) + 1
                delay(tickDelay)
            }
        } else {
            displayD1 = die1
            displayD2 = die2
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .then(
                    if (canTapToRoll && onTapRoll != null) {
                        Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onTapRoll)
                            .testTag("center_dice_roll_button")
                    } else {
                        Modifier
                    }
                )
                .background(
                    if (canTapToRoll && !isRolling) GoldPrimary.copy(alpha = 0.14f)
                    else Color.Transparent,
                    RoundedCornerShape(18.dp)
                )
                .border(
                    width = if (showDoublesBanner && !isRolling) 2.2.dp else if (canTapToRoll && !isRolling) 1.2.dp else 0.dp,
                    color = if (showDoublesBanner && !isRolling) GoldBright else if (canTapToRoll && !isRolling) GoldPrimary.copy(alpha = 0.6f) else Color.Transparent,
                    shape = RoundedCornerShape(18.dp)
                )
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer {
                    scaleX = settleScale * readyPulse
                    scaleY = settleScale * readyPulse
                }
            ) {
                Single3DDie(
                    value = displayD1,
                    size = diceSize,
                    isRolling = isRolling,
                    rotX = if (isRolling) spinX else 0f,
                    rotY = if (isRolling) spinY else 0f,
                    tiltZ = if (isRolling) -18f else -4f
                )
                Single3DDie(
                    value = displayD2,
                    size = diceSize,
                    isRolling = isRolling,
                    rotX = if (isRolling) -spinY else 0f,
                    rotY = if (isRolling) spinX else 0f,
                    tiltZ = if (isRolling) 20f else 5f
                )
            }
        }

        if (canTapToRoll && !isRolling && !showDoublesBanner) {
            Text(
                text = "ট্যাপ করে ছক্কা চালুন",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = GoldBright,
                modifier = Modifier.padding(top = 3.dp)
            )
        }

        AnimatedVisibility(
            visible = showDoublesBanner && !isRolling,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .background(
                        Brush.horizontalGradient(listOf(GoldDeep, GoldPrimary, GoldDeep)),
                        RoundedCornerShape(10.dp)
                    )
                    .border(1.dp, GoldBright, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = GoldInk,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = "ডাবল! বোনাস চাল",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = GoldInk
                )
            }
        }
    }
}

@Composable
private fun Single3DDie(
    value: Int,
    size: Dp,
    isRolling: Boolean,
    rotX: Float,
    rotY: Float,
    tiltZ: Float
) {
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                rotationX = rotX
                rotationY = rotY
                rotationZ = tiltZ
                cameraDistance = 14f * density
            }
            .shadow(if (isRolling) 10.dp else 5.dp, RoundedCornerShape(size * 0.22f))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFFFFEFA), Color(0xFFECE2CA))
                ),
                RoundedCornerShape(size * 0.22f)
            )
            .border(
                width = 1.4.dp,
                color = if (isRolling) GoldPrimary else Color(0xFFB8AA8C),
                shape = RoundedCornerShape(size * 0.22f)
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val r = w * 0.098f
            val pipColor = if (value == 1) Color(0xFFDC2626) else Color(0xFF18221D)
            val l = w * 0.26f
            val m = w * 0.50f
            val rt = w * 0.74f
            val t = h * 0.26f
            val c = h * 0.50f
            val b = h * 0.74f

            val pips = when (value) {
                1 -> listOf(Offset(m, c))
                2 -> listOf(Offset(l, t), Offset(rt, b))
                3 -> listOf(Offset(l, t), Offset(m, c), Offset(rt, b))
                4 -> listOf(Offset(l, t), Offset(rt, t), Offset(l, b), Offset(rt, b))
                5 -> listOf(Offset(l, t), Offset(rt, t), Offset(m, c), Offset(l, b), Offset(rt, b))
                else -> listOf(Offset(l, t), Offset(rt, t), Offset(l, c), Offset(rt, c), Offset(l, b), Offset(rt, b))
            }
            pips.forEach { pt ->
                drawCircle(color = pipColor, radius = r, center = pt)
            }
        }
    }
}

/**
 * Floating flying money indicator chips (+৳ green / -৳ red) animating smoothly over the board.
 */
@Composable
fun FlyingMoneyOverlay(
    events: List<FlyingMoneyEvent>,
    gameSpeed: GameSpeed = GameSpeed.NORMAL,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        events.takeLast(3).forEachIndexed { idx, ev ->
            FlyingMoneyBadge(event = ev, offsetIndex = idx, gameSpeed = gameSpeed)
        }
    }
}

@Composable
private fun FlyingMoneyBadge(
    event: FlyingMoneyEvent,
    offsetIndex: Int,
    gameSpeed: GameSpeed
) {
    val duration = (1350 * gameSpeed.delayFactor).toInt().coerceIn(650, 2600)
    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id, duration) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = duration, easing = FastOutSlowInEasing)
        )
    }
    val p = progress.value
    val yOffset = (-30f - p * 92f - offsetIndex * 32f)
    val alpha = when {
        p < 0.14f -> p / 0.14f
        p > 0.72f -> (1f - p) / 0.28f
        else -> 1f
    }.coerceIn(0f, 1f)

    val bg = if (event.isGain) MoneyGainGreen else MoneyLossRed
    val sign = if (event.isGain) "+" else "-"

    Row(
        modifier = Modifier
            .graphicsLayer {
                translationY = yOffset
                this.alpha = alpha
                scaleX = 0.86f + (1f - kotlin.math.abs(p - 0.3f)) * 0.2f
                scaleY = 0.86f + (1f - kotlin.math.abs(p - 0.3f)) * 0.2f
            }
            .shadow(6.dp, RoundedCornerShape(20.dp))
            .background(bg, RoundedCornerShape(20.dp))
            .border(1.2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(20.dp))
            .padding(horizontal = 11.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.MonetizationOn,
            contentDescription = null,
            tint = GoldBright,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = "$sign${GameEngine.formatTaka(event.amount)}",
            fontFamily = HindSiliguriFontFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
        Text(
            text = event.labelBn,
            fontFamily = HindSiliguriFontFamily,
            fontSize = 10.5.sp,
            color = Color.White.copy(alpha = 0.92f)
        )
    }
}

/**
 * Prominent animated Bengali Big Event Popup for property buys, rent transfers,
 * bank bonuses/penalties, double rolls, jail, auctions, trades, and bankruptcy.
 * Tap anywhere on the banner to dismiss immediately.
 */
@Composable
fun BigEventPopupOverlay(
    event: BigEventPopup?,
    gameSpeed: GameSpeed = GameSpeed.NORMAL,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val enterMs = (240 * gameSpeed.delayFactor).toInt().coerceIn(120, 480)
    val exitMs = (200 * gameSpeed.delayFactor).toInt().coerceIn(100, 380)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        AnimatedVisibility(
            visible = event != null,
            enter = scaleIn(
                initialScale = 0.65f,
                animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium)
            ) + fadeIn(tween(enterMs)),
            exit = scaleOut(targetScale = 0.8f, animationSpec = tween(exitMs)) + fadeOut(tween(exitMs))
        ) {
            event?.let { ev ->
                val icon: ImageVector = when (ev.type) {
                    BigEventType.PROPERTY_BOUGHT -> Icons.Filled.HomeWork
                    BigEventType.RENT_PAID -> Icons.Filled.SwapHoriz
                    BigEventType.BANK_GAIN -> Icons.Filled.Savings
                    BigEventType.BANK_LOSS -> Icons.Filled.ReceiptLong
                    BigEventType.DOUBLE_BONUS -> Icons.Filled.AutoAwesome
                    BigEventType.GO_TO_JAIL -> Icons.Filled.Lock
                    BigEventType.AUCTION_WON -> Icons.Filled.Gavel
                    BigEventType.TRADE_DONE -> Icons.Filled.Handshake
                    BigEventType.BANKRUPT -> Icons.Filled.Warning
                }
                val pulse = remember(ev.id) { Animatable(0.92f) }
                LaunchedEffect(ev.id) {
                    pulse.animateTo(
                        1f,
                        spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow)
                    )
                }

                Column(
                    modifier = Modifier
                        .widthIn(min = 210.dp, max = 278.dp)
                        .graphicsLayer {
                            scaleX = pulse.value
                            scaleY = pulse.value
                        }
                        .shadow(18.dp, RoundedCornerShape(22.dp))
                        .clip(RoundedCornerShape(22.dp))
                        .background(TileIvory.copy(alpha = 0.98f))
                        .border(3.dp, ev.accentColor, RoundedCornerShape(22.dp))
                        .clickable(onClick = onDismiss)
                        .testTag("big_event_popup"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Header accent strip
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(ev.accentColor)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = ev.titleBn,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = ev.badgeTextBn ?: ev.titleBn,
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = ev.titleBn,
                            fontFamily = NotoSerifBengaliFontFamily,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = TileInk,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = ev.subtitleBn,
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 13.sp,
                            color = TileSubInk,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                        if (ev.amount != null && ev.amount > 0) {
                            val isGain = ev.isGain == true
                            val pillBg = if (isGain) MoneyGainGreen else MoneyLossRed
                            val sign = if (ev.type == BigEventType.RENT_PAID) "" else if (isGain) "+" else "-"
                            Row(
                                modifier = Modifier
                                    .padding(top = 3.dp)
                                    .background(pillBg, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MonetizationOn,
                                    contentDescription = null,
                                    tint = GoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "$sign${GameEngine.formatTaka(ev.amount)}",
                                    fontFamily = HindSiliguriFontFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3D Flipping Event Card Reveal Popup for ভাগ্য পরীক্ষা (Fortune) & সুযোগ গ্রহণ (Chance).
 */
@Composable
fun FlippingEventCardOverlay(
    drawn: DrawnCardInfo,
    playerName: String,
    isBotTurn: Boolean,
    gameSpeed: GameSpeed = GameSpeed.NORMAL,
    onConfirm: () -> Unit
) {
    val flipDuration = (340 * gameSpeed.delayFactor).toInt().coerceIn(170, 680)
    val flip = remember(drawn.card.id) { Animatable(90f) }
    val scale = remember(drawn.card.id) { Animatable(0.65f) }
    LaunchedEffect(drawn.card.id, flipDuration) {
        scale.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
        flip.animateTo(0f, tween(flipDuration, easing = FastOutSlowInEasing))
    }

    val isFortune = drawn.card.deckType == CardDeckType.FORTUNE
    val headerColor = if (isFortune) Color(0xFFB45309) else Color(0xFF047857)
    val badgeBg = if (isFortune) Color(0xFFFFFBEB) else Color(0xFFECFDF5)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 315.dp)
                .fillMaxWidth(0.85f)
                .graphicsLayer {
                    rotationY = flip.value
                    scaleX = scale.value
                    scaleY = scale.value
                    cameraDistance = 16f * density
                }
                .shadow(18.dp, RoundedCornerShape(22.dp))
                .background(TileIvory, RoundedCornerShape(22.dp))
                .border(3.dp, headerColor, RoundedCornerShape(22.dp))
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        headerColor,
                        RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isFortune) Icons.Filled.Casino else Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = GoldBright,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = drawn.card.deckType.labelBn,
                        fontFamily = NotoSerifBengaliFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .background(badgeBg, RoundedCornerShape(10.dp))
                    .border(1.dp, headerColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = playerName,
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = headerColor
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = drawn.card.titleBn,
                fontFamily = NotoSerifBengaliFontFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TileInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 18.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = drawn.card.descriptionBn,
                fontFamily = HindSiliguriFontFamily,
                fontSize = 15.sp,
                lineHeight = 22.sp,
                color = TileSubInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            if (!isBotTurn) {
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = headerColor,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .fillMaxWidth(0.75f)
                        .testTag("card_ack_button")
                ) {
                    Text(
                        text = "ঠিক আছে",
                        fontFamily = HindSiliguriFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = "বট সিদ্ধান্ত কার্যকর হচ্ছে...",
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 12.sp,
                    color = headerColor
                )
            }
        }
    }
}

/**
 * Interactive 3D flip preview when a player taps either center Card Deck (ভাগ্য পরীক্ষা or সুযোগ গ্রহণ).
 */
@Composable
fun DeckPreview3DOverlay(
    deckType: CardDeckType,
    remainingCount: Int,
    onDismiss: () -> Unit
) {
    val flip = remember(deckType) { Animatable(180f) }
    LaunchedEffect(deckType) {
        flip.animateTo(0f, tween(420, easing = FastOutSlowInEasing))
    }
    val isFortune = deckType == CardDeckType.FORTUNE
    val accent = if (isFortune) Color(0xFFB45309) else Color(0xFF047857)
    val sampleCards = remember(deckType) {
        if (isFortune) BoardData.fortuneCards else BoardData.chanceCards
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 315.dp)
                .fillMaxWidth(0.86f)
                .graphicsLayer {
                    rotationY = flip.value
                    cameraDistance = 16f * density
                }
                .shadow(18.dp, RoundedCornerShape(22.dp))
                .clip(RoundedCornerShape(22.dp))
                .background(TileIvory)
                .border(3.dp, accent, RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = if (isFortune) Icons.Filled.Casino else Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = GoldBright,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${deckType.labelBn} ($remainingCount কার্ড)",
                    fontFamily = NotoSerifBengaliFontFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isFortune)
                    "বোর্ডের 'ভাগ্য পরীক্ষা' ঘরে পড়লে এই ডেক থেকে উপরের কার্ডটি উঠবে।"
                else
                    "বোর্ডের 'সুযোগ গ্রহণ' ঘরে পড়লে এই ডেক থেকে উপরের কার্ডটি উঠবে।",
                fontFamily = HindSiliguriFontFamily,
                fontSize = 12.5.sp,
                color = TileSubInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                sampleCards.take(4).forEach { card ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White, RoundedCornerShape(8.dp))
                            .border(1.dp, accent.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .background(accent, CircleShape)
                        )
                        Text(
                            text = card.titleBn,
                            fontFamily = HindSiliguriFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TileInk
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .fillMaxWidth(0.65f)
            ) {
                Text("ঠিক আছে", fontFamily = HindSiliguriFontFamily, fontWeight = FontWeight.Bold)
            }
        }
    }
}

