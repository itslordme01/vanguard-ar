package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.Rarity
import com.example.data.model.WeaponSkinSpec
import com.example.data.model.WeaponSpec
import com.example.ui.theme.BlueTeam
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSafe
import com.example.ui.theme.HairlineBorder
import com.example.ui.theme.RedTeam
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TacticalWhite
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RarityBadge(rarity: Rarity, modifier: Modifier = Modifier) {
    Surface(
        color = rarity.color.copy(alpha = 0.16f),
        shape = RoundedCornerShape(6.dp),
        border = BorderStroke(1.dp, rarity.color.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Text(
            text = rarity.label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = rarity.color,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatBar(
    label: String,
    valueText: String,
    progress: Float,
    accent: Color = ElectricBlue,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = TacticalWhite)
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF1F2B38))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.04f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.6f), accent)))
            )
        }
    }
}

/**
 * Interactive pseudo-3D weapon preview with drag-to-rotate (yaw/pitch perspective),
 * pinch-to-zoom, and live skin finish/animated shader overlay.
 */
@Composable
fun InteractiveWeaponShowcase(
    weapon: WeaponSpec,
    skin: WeaponSkinSpec,
    modifier: Modifier = Modifier
) {
    var rotY by remember(weapon.id) { mutableFloatStateOf(0f) }
    var rotX by remember(weapon.id) { mutableFloatStateOf(0f) }
    var scale by remember(weapon.id) { mutableFloatStateOf(1f) }

    val transition = rememberInfiniteTransition(label = "skinSheen")
    val sheen by transition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart),
        label = "sheenOffset"
    )

    val previewPainter = if (LocalInspectionMode.current) painterResource(weapon.previewRes) else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(skin.accentColor.copy(alpha = 0.22f), CharcoalSurface),
                    radius = 520f
                )
            )
            .border(1.dp, skin.accentColor.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    rotY = (rotY + pan.x * 0.28f).coerceIn(-38f, 38f)
                    rotX = (rotX - pan.y * 0.16f).coerceIn(-18f, 18f)
                    scale = (scale * zoom).coerceIn(0.85f, 1.85f)
                }
            }
    ) {
        // Subtle 3D floor grid
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val gridColor = skin.accentColor.copy(alpha = 0.11f)
            for (i in 0..8) {
                val x = w * i / 8f
                drawLine(gridColor, Offset(x, h * 0.65f), Offset(w / 2f + (x - w / 2f) * 1.4f, h), strokeWidth = 1f)
            }
            drawLine(gridColor, Offset(0f, h * 0.65f), Offset(w, h * 0.65f), strokeWidth = 1.2f)
            drawLine(gridColor, Offset(0f, h * 0.82f), Offset(w, h * 0.82f), strokeWidth = 1f)
        }

        // Rotated & zoomed weapon render
        AsyncImage(
            model = weapon.previewRes,
            contentDescription = weapon.name,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
                .graphicsLayer {
                    rotationY = rotY
                    rotationX = rotX
                    scaleX = scale
                    scaleY = scale
                    cameraDistance = 12f * density
                }
        )

        // Skin finish tint / animated plasma sheen
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (skin.animated) {
                val startX = w * sheen
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            skin.accentColor.copy(alpha = 0.34f),
                            Color(0xFFA78BFA).copy(alpha = 0.25f),
                            Color.Transparent
                        ),
                        start = Offset(startX - 180f, 0f),
                        end = Offset(startX + 180f, h)
                    )
                )
            } else if (skin.id != "skin_default") {
                drawRect(color = skin.accentColor.copy(alpha = 0.09f))
            }
        }

        // Top badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RarityBadge(skin.rarity)
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { scale = if (scale > 1.2f) 1f else 1.45f }
                ) {
                    Icon(Icons.Rounded.ZoomIn, contentDescription = "Toggle zoom", tint = TacticalWhite)
                }
                IconButton(
                    onClick = { rotX = 0f; rotY = 0f; scale = 1f }
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset preview angle", tint = TacticalWhite)
                }
            }
        }

        // Bottom hint
        Text(
            text = "DRAG TO ROTATE • PINCH TO ZOOM • ${skin.finishLabel.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
        )
    }
}

data class RadarBlip(
    val relX: Float,
    val relZ: Float,
    val isAlly: Boolean,
    val label: String = ""
)

@Composable
fun TacticalRadar(
    blips: List<RadarBlip>,
    aimYawDeg: Float,
    rangeMeters: Float = 50f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(104.dp)
            .clip(CircleShape)
            .background(Color(0xCC091017))
            .border(1.5.dp, ElectricBlue.copy(alpha = 0.65f), CircleShape)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val r = size.minDimension / 2f - 4f

            // Range rings
            drawCircle(ElectricBlue.copy(alpha = 0.18f), radius = r * 0.35f, center = c, style = Stroke(1f))
            drawCircle(ElectricBlue.copy(alpha = 0.22f), radius = r * 0.7f, center = c, style = Stroke(1f))
            drawLine(ElectricBlue.copy(alpha = 0.18f), Offset(c.x, 0f), Offset(c.x, size.height), strokeWidth = 1f)
            drawLine(ElectricBlue.copy(alpha = 0.18f), Offset(0f, c.y), Offset(size.width, c.y), strokeWidth = 1f)

            // Aim FOV cone
            val coneRad = Math.toRadians(aimYawDeg.toDouble() - 90.0)
            val spread = 0.38
            val p1 = Offset(
                c.x + (cos(coneRad - spread) * r * 0.92f).toFloat(),
                c.y + (sin(coneRad - spread) * r * 0.92f).toFloat()
            )
            val p2 = Offset(
                c.x + (cos(coneRad + spread) * r * 0.92f).toFloat(),
                c.y + (sin(coneRad + spread) * r * 0.92f).toFloat()
            )
            val conePath = Path().apply {
                moveTo(c.x, c.y)
                lineTo(p1.x, p1.y)
                lineTo(p2.x, p2.y)
                close()
            }
            drawPath(conePath, color = ElectricBlue.copy(alpha = 0.16f))

            // Blips
            blips.forEach { b ->
                val nx = (b.relX / rangeMeters).coerceIn(-0.92f, 0.92f)
                val nz = (b.relZ / rangeMeters).coerceIn(-0.92f, 0.92f)
                val bx = c.x + nx * r
                val by = c.y - nz * r
                drawCircle(
                    color = if (b.isAlly) BlueTeam else RedTeam,
                    radius = 5f,
                    center = Offset(bx, by)
                )
            }

            // Local player dot
            drawCircle(EmeraldSafe, radius = 4.5f, center = c)
            drawCircle(TacticalWhite, radius = 2f, center = c)
        }
    }
}

/**
 * First-person stylized virtual weapon viewmodel shown at bottom-center during AR gameplay.
 */
@Composable
fun FirstPersonWeaponOverlay(
    weapon: WeaponSpec,
    skin: WeaponSkinSpec,
    muzzleFlash: Boolean,
    recoil: Float,
    modifier: Modifier = Modifier
) {
    val bodyColor = skin.primaryColor
    val accent = skin.accentColor

    Canvas(
        modifier = modifier
            .graphicsLayer {
                translationY = recoil * 22f
                rotationZ = -recoil * 2.5f
            }
    ) {
        val w = size.width
        val h = size.height
        val cx = w * 0.54f
        val baseY = h * 0.98f

        // Muzzle flash burst
        if (muzzleFlash) {
            val flashCenter = Offset(cx - w * 0.03f, h * 0.24f)
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White, accent.copy(alpha = 0.9f), Color.Transparent),
                    center = flashCenter,
                    radius = w * 0.28f
                ),
                radius = w * 0.28f,
                center = flashCenter
            )
            for (angle in listOf(0f, 45f, 90f, 135f, 180f, 225f, 270f, 315f)) {
                val rad = Math.toRadians(angle.toDouble())
                drawLine(
                    color = accent,
                    start = flashCenter,
                    end = Offset(
                        flashCenter.x + (cos(rad) * w * 0.26f).toFloat(),
                        flashCenter.y + (sin(rad) * w * 0.26f).toFloat()
                    ),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Stylized isometric futuristic receiver converging toward crosshair
        val gunBody = Path().apply {
            moveTo(cx - w * 0.24f, baseY)
            lineTo(cx - w * 0.08f, h * 0.30f)
            lineTo(cx + w * 0.06f, h * 0.30f)
            lineTo(cx + w * 0.22f, baseY)
            close()
        }
        drawPath(gunBody, color = bodyColor)
        drawPath(gunBody, color = accent.copy(alpha = 0.8f), style = Stroke(width = 3f))

        // Barrel rail accent strip
        drawLine(
            color = accent,
            start = Offset(cx - w * 0.01f, h * 0.32f),
            end = Offset(cx - w * 0.01f, h * 0.82f),
            strokeWidth = 4f
        )

        // Reflex sight frame
        val opticTop = h * 0.26f
        val opticLeft = cx - w * 0.07f
        val opticRight = cx + w * 0.05f
        drawLine(accent.copy(alpha = 0.9f), Offset(opticLeft, h * 0.42f), Offset(opticLeft, opticTop), strokeWidth = 4f)
        drawLine(accent.copy(alpha = 0.9f), Offset(opticRight, h * 0.42f), Offset(opticRight, opticTop), strokeWidth = 4f)
        drawLine(accent.copy(alpha = 0.9f), Offset(opticLeft, opticTop), Offset(opticRight, opticTop), strokeWidth = 4f)
        drawCircle(accent, radius = 3.5f, center = Offset((opticLeft + opticRight) / 2f, h * 0.33f))
    }
}

@Composable
fun SectionHeader(title: String, trailing: @Composable (() -> Unit)? = null) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .background(ElectricBlue, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.width(8.dp))
            Text(title.uppercase(), style = MaterialTheme.typography.labelLarge, color = TacticalWhite)
        }
        trailing?.invoke()
    }
}

@Composable
fun TacticalCard(
    modifier: Modifier = Modifier,
    borderColor: Color = HairlineBorder,
    containerColor: Color = SlateCard,
    content: @Composable () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        content()
    }
}
