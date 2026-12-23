package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PetType
import com.example.ui.theme.HindSiliguriFontFamily

/**
 * Distinct, lively animated Pet token rendered with custom vector drawing.
 * Supports subtle idle breathing/bounce, active highlight glow, and optional
 * floating Bengali name tag above the pet's head.
 */
@Composable
fun PetTokenWithTag(
    pet: PetType,
    ringColor: Color,
    nameTag: String?,
    isActive: Boolean,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pet_idle")
    val bounce by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (isActive) -3.5f else -1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isActive) 480 else 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pet_bounce"
    )
    val tilt by infinite.animateFloat(
        initialValue = if (isActive) -5f else 0f,
        targetValue = if (isActive) 5f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pet_tilt"
    )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!nameTag.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .background(
                        color = ringColor.copy(alpha = 0.96f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .border(0.75.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 3.dp, vertical = 0.5.dp)
            ) {
                Text(
                    text = nameTag.take(6),
                    fontFamily = HindSiliguriFontFamily,
                    fontSize = 7.5.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            Spacer(modifier = Modifier.height(1.dp))
        }
        Box(
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    translationY = bounce
                    rotationZ = tilt
                    scaleX = if (isActive) 1.08f else 1f
                    scaleY = if (isActive) 1.08f else 1f
                }
                .shadow(elevation = if (isActive) 5.dp else 2.dp, shape = CircleShape)
                .background(Color(0xFFFFFDF7), CircleShape)
                .border(width = if (isActive) 2.5.dp else 1.8.dp, color = ringColor, shape = CircleShape),
            contentAlignment = Alignment.Center
        ) {
            PetAvatarIcon(pet = pet, size = size * 0.82f)
        }
    }
}

@Composable
fun PetAvatarIcon(
    pet: PetType,
    size: Dp = 32.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        when (pet) {
            PetType.TIGER -> drawTiger(cx, cy, w)
            PetType.CAT -> drawCat(cx, cy, w)
            PetType.DOG -> drawDog(cx, cy, w)
            PetType.ELEPHANT -> drawElephant(cx, cy, w)
            PetType.RABBIT -> drawRabbit(cx, cy, w)
            PetType.PANDA -> drawPanda(cx, cy, w)
            PetType.BIRD -> drawBird(cx, cy, w)
        }
    }
}

private fun DrawScope.drawEyesAndSmile(cx: Float, cy: Float, w: Float, noseColor: Color) {
    // Eyes
    drawCircle(Color(0xFF1F2937), radius = w * 0.065f, center = Offset(cx - w * 0.14f, cy - w * 0.04f))
    drawCircle(Color(0xFF1F2937), radius = w * 0.065f, center = Offset(cx + w * 0.14f, cy - w * 0.04f))
    // Eye highlights
    drawCircle(Color.White, radius = w * 0.025f, center = Offset(cx - w * 0.16f, cy - w * 0.065f))
    drawCircle(Color.White, radius = w * 0.025f, center = Offset(cx + w * 0.12f, cy - w * 0.065f))
    // Nose
    drawCircle(noseColor, radius = w * 0.06f, center = Offset(cx, cy + w * 0.09f))
}

private fun DrawScope.drawTiger(cx: Float, cy: Float, w: Float) {
    val fur = Color(0xFFF59E0B)
    val dark = Color(0xFF78350F)
    // Ears
    drawCircle(fur, w * 0.15f, Offset(cx - w * 0.25f, cy - w * 0.24f))
    drawCircle(fur, w * 0.15f, Offset(cx + w * 0.25f, cy - w * 0.24f))
    drawCircle(Color(0xFFFDE68A), w * 0.08f, Offset(cx - w * 0.25f, cy - w * 0.24f))
    drawCircle(Color(0xFFFDE68A), w * 0.08f, Offset(cx + w * 0.25f, cy - w * 0.24f))
    // Head
    drawCircle(fur, w * 0.34f, Offset(cx, cy + w * 0.03f))
    // Cheek cream patch
    drawOval(Color(0xFFFEF3C7), Offset(cx - w * 0.22f, cy + w * 0.03f), Size(w * 0.44f, w * 0.26f))
    // Stripes
    drawLine(dark, Offset(cx, cy - w * 0.29f), Offset(cx, cy - w * 0.15f), strokeWidth = w * 0.06f)
    drawLine(dark, Offset(cx - w * 0.11f, cy - w * 0.26f), Offset(cx - w * 0.07f, cy - w * 0.17f), strokeWidth = w * 0.05f)
    drawLine(dark, Offset(cx + w * 0.11f, cy - w * 0.26f), Offset(cx + w * 0.07f, cy - w * 0.17f), strokeWidth = w * 0.05f)
    drawEyesAndSmile(cx, cy, w, Color(0xFFDC2626))
}

private fun DrawScope.drawCat(cx: Float, cy: Float, w: Float) {
    val fur = Color(0xFF94A3B8)
    val leftEar = Path().apply {
        moveTo(cx - w * 0.30f, cy - w * 0.08f)
        lineTo(cx - w * 0.24f, cy - w * 0.39f)
        lineTo(cx - w * 0.06f, cy - w * 0.22f)
        close()
    }
    val rightEar = Path().apply {
        moveTo(cx + w * 0.30f, cy - w * 0.08f)
        lineTo(cx + w * 0.24f, cy - w * 0.39f)
        lineTo(cx + w * 0.06f, cy - w * 0.22f)
        close()
    }
    drawPath(leftEar, fur)
    drawPath(rightEar, fur)
    drawCircle(fur, w * 0.33f, Offset(cx, cy + w * 0.04f))
    drawCircle(Color(0xFFFBCFE8), w * 0.09f, Offset(cx - w * 0.2f, cy + w * 0.09f))
    drawCircle(Color(0xFFFBCFE8), w * 0.09f, Offset(cx + w * 0.2f, cy + w * 0.09f))
    // Whiskers
    drawLine(Color(0xFF334155), Offset(cx - w * 0.36f, cy + w * 0.08f), Offset(cx - w * 0.14f, cy + w * 0.1f), strokeWidth = w * 0.03f)
    drawLine(Color(0xFF334155), Offset(cx + w * 0.14f, cy + w * 0.1f), Offset(cx + w * 0.36f, cy + w * 0.08f), strokeWidth = w * 0.03f)
    drawEyesAndSmile(cx, cy + w * 0.02f, w, Color(0xFFEC4899))
}

private fun DrawScope.drawDog(cx: Float, cy: Float, w: Float) {
    val fur = Color(0xFFD97706)
    val ear = Color(0xFF92400E)
    // Floppy ears
    drawRoundRect(ear, Offset(cx - w * 0.42f, cy - w * 0.12f), Size(w * 0.18f, w * 0.40f), CornerRadius(w * 0.09f))
    drawRoundRect(ear, Offset(cx + w * 0.24f, cy - w * 0.12f), Size(w * 0.18f, w * 0.40f), CornerRadius(w * 0.09f))
    drawCircle(fur, w * 0.33f, Offset(cx, cy + w * 0.01f))
    // Muzzle
    drawOval(Color(0xFFFEF3C7), Offset(cx - w * 0.18f, cy + w * 0.04f), Size(w * 0.36f, w * 0.24f))
    // Tongue
    drawRoundRect(Color(0xFFFB7185), Offset(cx - w * 0.055f, cy + w * 0.19f), Size(w * 0.11f, w * 0.12f), CornerRadius(w * 0.05f))
    drawEyesAndSmile(cx, cy, w, Color(0xFF1F2937))
}

private fun DrawScope.drawElephant(cx: Float, cy: Float, w: Float) {
    val skin = Color(0xFF60A5FA)
    val innerEar = Color(0xFFBFDBFE)
    // Big round ears
    drawCircle(skin, w * 0.22f, Offset(cx - w * 0.27f, cy - w * 0.03f))
    drawCircle(skin, w * 0.22f, Offset(cx + w * 0.27f, cy - w * 0.03f))
    drawCircle(innerEar, w * 0.14f, Offset(cx - w * 0.27f, cy - w * 0.03f))
    drawCircle(innerEar, w * 0.14f, Offset(cx + w * 0.27f, cy - w * 0.03f))
    // Head
    drawCircle(skin, w * 0.30f, Offset(cx, cy - w * 0.02f))
    // Trunk
    drawRoundRect(Color(0xFF3B82F6), Offset(cx - w * 0.08f, cy + w * 0.06f), Size(w * 0.16f, w * 0.32f), CornerRadius(w * 0.08f))
    // Eyes
    drawCircle(Color(0xFF1E3A8A), w * 0.06f, Offset(cx - w * 0.13f, cy - w * 0.07f))
    drawCircle(Color(0xFF1E3A8A), w * 0.06f, Offset(cx + w * 0.13f, cy - w * 0.07f))
    drawCircle(Color.White, w * 0.022f, Offset(cx - w * 0.15f, cy - w * 0.09f))
    drawCircle(Color.White, w * 0.022f, Offset(cx + w * 0.11f, cy - w * 0.09f))
}

private fun DrawScope.drawRabbit(cx: Float, cy: Float, w: Float) {
    val fur = Color(0xFFE2E8F0)
    // Tall ears
    drawRoundRect(fur, Offset(cx - w * 0.24f, cy - w * 0.44f), Size(w * 0.16f, w * 0.38f), CornerRadius(w * 0.08f))
    drawRoundRect(fur, Offset(cx + w * 0.08f, cy - w * 0.44f), Size(w * 0.16f, w * 0.38f), CornerRadius(w * 0.08f))
    drawRoundRect(Color(0xFFFDA4AF), Offset(cx - w * 0.20f, cy - w * 0.39f), Size(w * 0.08f, w * 0.28f), CornerRadius(w * 0.04f))
    drawRoundRect(Color(0xFFFDA4AF), Offset(cx + w * 0.12f, cy - w * 0.39f), Size(w * 0.08f, w * 0.28f), CornerRadius(w * 0.04f))
    // Head
    drawCircle(fur, w * 0.31f, Offset(cx, cy + w * 0.08f))
    drawCircle(Color(0xFFFECDD3), w * 0.07f, Offset(cx - w * 0.19f, cy + w * 0.15f))
    drawCircle(Color(0xFFFECDD3), w * 0.07f, Offset(cx + w * 0.19f, cy + w * 0.15f))
    drawEyesAndSmile(cx, cy + w * 0.06f, w, Color(0xFFFB7185))
}

private fun DrawScope.drawPanda(cx: Float, cy: Float, w: Float) {
    val black = Color(0xFF1F2937)
    // Black ears
    drawCircle(black, w * 0.15f, Offset(cx - w * 0.24f, cy - w * 0.25f))
    drawCircle(black, w * 0.15f, Offset(cx + w * 0.24f, cy - w * 0.25f))
    // White face
    drawCircle(Color(0xFFF8FAFC), w * 0.34f, Offset(cx, cy + w * 0.03f))
    drawCircle(Color(0xFFCBD5E1), w * 0.34f, Offset(cx, cy + w * 0.03f), style = Stroke(w * 0.03f))
    // Black eye patches
    drawOval(black, Offset(cx - w * 0.24f, cy - w * 0.11f), Size(w * 0.18f, w * 0.22f))
    drawOval(black, Offset(cx + w * 0.06f, cy - w * 0.11f), Size(w * 0.18f, w * 0.22f))
    // White pupils
    drawCircle(Color.White, w * 0.045f, Offset(cx - w * 0.14f, cy - w * 0.02f))
    drawCircle(Color.White, w * 0.045f, Offset(cx + w * 0.14f, cy - w * 0.02f))
    drawCircle(black, w * 0.06f, Offset(cx, cy + w * 0.13f))
}

private fun DrawScope.drawBird(cx: Float, cy: Float, w: Float) {
    val body = Color(0xFF10B981)
    // Wing tuft
    drawCircle(Color(0xFF059669), w * 0.14f, Offset(cx, cy - w * 0.29f))
    // Round body-head
    drawCircle(body, w * 0.33f, Offset(cx, cy + w * 0.03f))
    // Belly patch
    drawOval(Color(0xFFD1FAE5), Offset(cx - w * 0.20f, cy + w * 0.04f), Size(w * 0.40f, w * 0.26f))
    // Beak
    val beak = Path().apply {
        moveTo(cx - w * 0.10f, cy + w * 0.05f)
        lineTo(cx + w * 0.10f, cy + w * 0.05f)
        lineTo(cx, cy + w * 0.21f)
        close()
    }
    drawPath(beak, Color(0xFFF59E0B))
    // Eyes
    drawCircle(Color(0xFF111827), w * 0.06f, Offset(cx - w * 0.14f, cy - w * 0.05f))
    drawCircle(Color(0xFF111827), w * 0.06f, Offset(cx + w * 0.14f, cy - w * 0.05f))
    drawCircle(Color.White, w * 0.024f, Offset(cx - w * 0.16f, cy - w * 0.07f))
    drawCircle(Color.White, w * 0.024f, Offset(cx + w * 0.12f, cy - w * 0.07f))
}
