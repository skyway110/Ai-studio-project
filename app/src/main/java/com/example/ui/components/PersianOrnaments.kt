package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PersianTurquoise
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun GoldenDivider(modifier: Modifier = Modifier) {
    val gold = MaterialTheme.colorScheme.primary
    val turq = MaterialTheme.colorScheme.secondary
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        drawLine(
            brush = Brush.horizontalGradient(
                listOf(Color.Transparent, gold.copy(alpha = 0.7f), Color.Transparent)
            ),
            start = Offset(0f, midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        val diamond = Path().apply {
            moveTo(midX, midY - 7f)
            lineTo(midX + 10f, midY)
            lineTo(midX, midY + 7f)
            lineTo(midX - 10f, midY)
            close()
        }
        drawPath(diamond, color = gold)
        drawCircle(color = turq, radius = 3.2f, center = Offset(midX, midY))
        drawCircle(color = gold.copy(alpha = 0.7f), radius = 2.4f, center = Offset(midX - 24f, midY))
        drawCircle(color = gold.copy(alpha = 0.7f), radius = 2.4f, center = Offset(midX + 24f, midY))
    }
}

private data class StarMote(val x: Float, val y: Float, val radius: Float, val speed: Float, val phase: Float)

@Composable
fun GoldenParticleBackground(
    modifier: Modifier = Modifier,
    darkTheme: Boolean = true,
    reducedMotion: Boolean = false
) {
    val motes = remember {
        val rng = Random(711)
        List(28) {
            StarMote(
                x = rng.nextFloat(),
                y = rng.nextFloat(),
                radius = 1.5f + rng.nextFloat() * 2.8f,
                speed = 0.4f + rng.nextFloat() * 0.8f,
                phase = rng.nextFloat() * 6.28f
            )
        }
    }

    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "gold_dust")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 6.28318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 12000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "dust_phase"
        )
        anim
    }

    val bgBrush = if (darkTheme) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF061224),
                Color(0xFF0B1F37),
                Color(0xFF0A242D),
                Color(0xFF071426)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFFAF4E6),
                Color(0xFFF3E9D3),
                Color(0xFFEFE3C8)
            )
        )
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        if (darkTheme) {
            // Subtle celestial lantern glow at top-center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AntiqueGold.copy(alpha = 0.14f),
                        PersianTurquoise.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height * 0.28f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width / 2f, size.height * 0.28f)
            )
        }
        val moteColor = if (darkTheme) AntiqueGoldLight else AntiqueGold
        motes.forEach { m ->
            val twinkle = 0.22f + 0.55f * ((sin(phase * m.speed + m.phase) + 1f) / 2f)
            val driftY = if (reducedMotion) 0f else sin(phase * 0.5f + m.phase) * 14f
            drawCircle(
                color = moteColor.copy(alpha = if (darkTheme) twinkle * 0.65f else twinkle * 0.25f),
                radius = m.radius,
                center = Offset(m.x * size.width, m.y * size.height + driftY)
            )
        }
    }
}

@Composable
fun PersianScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "بازگشت",
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp)
        )
        Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            trailing?.invoke()
        }
    }
}

@Composable
fun OrnamentalCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .background(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                shape = RoundedCornerShape(18.dp)
            )
            .padding(16.dp)
    ) {
        content()
    }
}
