package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.AntiqueGoldLight
import com.example.ui.theme.InkNavy
import com.example.ui.theme.WarmIvory
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interactive 3D-perspective Divan of Hafez book rendered with real drag-tilt response,
 * gilded page block thickness, cinematic opening cover swing, staggered page-turning leaves,
 * illuminated parchment interior, and golden particle burst.
 */
@Composable
fun InteractiveHafezBook(
    isOpening: Boolean,
    reducedMotion: Boolean = false,
    previewVerse: String = "یوسف گمگشته بازآید به کنعان غم مخور",
    onBookTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    var dragTiltY by remember { mutableFloatStateOf(-12f) }
    var dragTiltX by remember { mutableFloatStateOf(7f) }

    val idleBob = if (reducedMotion || isOpening) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "book_idle")
        val anim by transition.animateFloat(
            initialValue = -6f,
            targetValue = 6f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "book_bob"
        )
        anim
    }

    val openProgress by animateFloatAsState(
        targetValue = if (isOpening) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 180 else 1100,
            easing = FastOutSlowInEasing
        ),
        label = "cover_open"
    )

    val burstProgress by animateFloatAsState(
        targetValue = if (isOpening) 1f else 0f,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "gold_burst"
    )

    val smoothTiltY by animateFloatAsState(
        targetValue = if (isOpening) 0f else dragTiltY,
        animationSpec = tween(220),
        label = "tilt_y"
    )
    val smoothTiltX by animateFloatAsState(
        targetValue = if (isOpening) 4f else dragTiltX,
        animationSpec = tween(220),
        label = "tilt_x"
    )

    val coverPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_book_cover) else null
    val pagePainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_manuscript_page) else null

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        dragTiltY = -10f
                        dragTiltX = 6f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragTiltY = (dragTiltY + dragAmount.x * 0.14f).coerceIn(-30f, 30f)
                        dragTiltX = (dragTiltX - dragAmount.y * 0.12f).coerceIn(-18f, 22f)
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onBookTap
            )
            .testTag("interactive_hafez_book"),
        contentAlignment = Alignment.Center
    ) {
        // Golden ambient aura behind book
        Canvas(
            modifier = Modifier
                .width(290.dp)
                .height(340.dp)
        ) {
            val auraAlpha = 0.22f + burstProgress * 0.35f
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(
                        AntiqueGoldLight.copy(alpha = auraAlpha),
                        Color(0xFF16A0A6).copy(alpha = 0.08f + burstProgress * 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.width * (0.58f + burstProgress * 0.22f)
                ),
                radius = size.width * (0.58f + burstProgress * 0.22f),
                center = Offset(size.width / 2f, size.height / 2f)
            )

            // Burst particles during book opening
            if (burstProgress > 0.02f && !reducedMotion) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                for (i in 0 until 20) {
                    val angle = (i / 20f) * 6.28318f
                    val dist = 50f + burstProgress * (160f + (i % 3) * 45f)
                    val px = cx + cos(angle) * dist
                    val py = cy + sin(angle) * dist * 0.85f
                    drawCircle(
                        color = AntiqueGoldLight.copy(alpha = (1f - burstProgress) * 0.9f),
                        radius = 3.5f + (i % 4) * 1.4f,
                        center = Offset(px, py)
                    )
                }
            }
        }

        // 3D Book Assembly
        Box(
            modifier = Modifier
                .width(226.dp)
                .aspectRatio(3f / 4f)
                .offset(y = idleBob.dp)
                .graphicsLayer {
                    cameraDistance = 14f * density
                    rotationY = smoothTiltY
                    rotationX = smoothTiltX
                },
            contentAlignment = Alignment.Center
        ) {
            // Back leather board
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = (-8).dp, y = 8.dp)
                    .shadow(18.dp, RoundedCornerShape(10.dp), ambientColor = Color.Black)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF0A2A22), Color(0xFF06161B))
                        )
                    )
                    .border(1.5.dp, AntiqueGoldDark, RoundedCornerShape(10.dp))
            )

            // Gilded page stack thickness layers
            for (layer in 3 downTo 1) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .offset(x = (-layer * 2.1).dp, y = (layer * 1.9).dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFD8C294),
                                    Color(0xFFF3E7CB),
                                    Color(0xFFC5A45C)
                                )
                            )
                        )
                        .border(0.6.dp, AntiqueGoldDark.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                )
            }

            // Illuminated manuscript interior page (revealed when cover opens!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 4.dp, bottomEnd = 4.dp))
                    .background(WarmIvory),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = R.drawable.img_manuscript_page,
                    contentDescription = "صفحه مذهب دیوان حافظ",
                    placeholder = pagePainter,
                    error = pagePainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "فال حافظ",
                        style = MaterialTheme.typography.labelLarge,
                        color = AntiqueGoldDark
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    GoldenDivider(modifier = Modifier.width(120.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = previewVerse,
                        style = MaterialTheme.typography.bodyLarge,
                        color = InkNavy,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Staggered flipping parchment leaves during opening
            if (!reducedMotion && openProgress > 0.02f && openProgress < 0.98f) {
                for (leaf in 0 until 3) {
                    val leafProgress = ((openProgress - leaf * 0.12f) / 0.65f).coerceIn(0f, 1f)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                cameraDistance = 14f * density
                                transformOrigin = TransformOrigin(1f, 0.5f)
                                rotationY = leafProgress * 155f
                                alpha = (1f - leafProgress * 0.55f).coerceIn(0.25f, 1f)
                            }
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFFE7D7B2), Color(0xFFF9F2E3), Color(0xFFDDC89C))
                                )
                            )
                            .border(0.8.dp, AntiqueGold.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    )
                }
            }

            // Front embossed leather cover swinging open around the right spine (RTL book!)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        cameraDistance = 14f * density
                        transformOrigin = TransformOrigin(1f, 0.5f)
                        rotationY = openProgress * 162f
                    }
                    .shadow(16.dp, RoundedCornerShape(8.dp), ambientColor = Color.Black)
                    .clip(RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp, topEnd = 3.dp, bottomEnd = 3.dp))
                    .border(2.dp, AntiqueGoldLight.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_book_cover,
                    contentDescription = "جلد چرمی و تذهیب‌شده دیوان حافظ",
                    placeholder = coverPainter,
                    error = coverPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                // Soft warm specular sheen moving with drag tilt
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.25f)
                                ),
                                start = Offset(
                                    x = (smoothTiltY + 30f) * 8f,
                                    y = 0f
                                ),
                                end = Offset(600f, 900f)
                            )
                        )
                )
                // Subtle spine shadow edge on RTL binding side
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(12.dp)
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.45f))
                            )
                        )
                )
            }
        }
    }
}
