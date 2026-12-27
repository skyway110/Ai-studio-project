package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HafezPoem
import com.example.share.CardAspectRatio
import com.example.share.CardTemplate
import com.example.share.FortuneCardGenerator
import com.example.ui.components.OrnamentalCard
import com.example.ui.components.PersianScreenHeader
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.MidnightNavy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShareCardScreen(
    poem: HafezPoem,
    shortInterpretation: String,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedTemplate by remember { mutableStateOf(CardTemplate.MIDNIGHT_GOLD) }
    var selectedRatio by remember { mutableStateOf(CardAspectRatio.PORTRAIT_4_5) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(poem.id, shortInterpretation, selectedTemplate, selectedRatio) {
        val rendered = withContext(Dispatchers.Default) {
            FortuneCardGenerator.renderCardBitmap(
                context = context,
                poem = poem,
                shortInterpretation = shortInterpretation,
                template = selectedTemplate,
                ratio = selectedRatio
            )
        }
        previewBitmap = rendered
    }

    val caption = "${poem.verses.firstOrNull()?.fullLine.orEmpty()}\n\n$shortInterpretation\n\n— حافظ شیرازی"

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersianScreenHeader(title = "ساخت کارت فال", onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                val aspectFloat = selectedRatio.widthPx.toFloat() / selectedRatio.heightPx.toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxWidth(if (selectedRatio == CardAspectRatio.STORY_9_16) 0.72f else 0.92f)
                        .aspectRatio(aspectFloat)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, AntiqueGold.copy(alpha = 0.6f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    previewBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "پیش‌نمایش کارت فال حافظ",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            item {
                OrnamentalCard {
                    Column {
                        Text(
                            text = "قالب هنری",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardTemplate.entries.forEach { tpl ->
                                FilterChip(
                                    selected = tpl == selectedTemplate,
                                    onClick = { selectedTemplate = tpl },
                                    label = { Text(tpl.labelFa, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AntiqueGold,
                                        selectedLabelColor = MidnightNavy
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("card_template_${tpl.key}")
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "ابعاد تصویر",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CardAspectRatio.entries.forEach { ratio ->
                                FilterChip(
                                    selected = ratio == selectedRatio,
                                    onClick = { selectedRatio = ratio },
                                    label = { Text(ratio.labelFa, style = MaterialTheme.typography.labelMedium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AntiqueGold,
                                        selectedLabelColor = MidnightNavy
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("card_ratio_${ratio.key}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        val bmp = previewBitmap ?: return@Button
                        scope.launch {
                            val uri = withContext(Dispatchers.IO) {
                                FortuneCardGenerator.cacheBitmapForSharing(
                                    context, bmp, "hafez_${poem.id}_${selectedTemplate.key}_${selectedRatio.key}"
                                )
                            }
                            FortuneCardGenerator.shareImage(context, uri, caption)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = MidnightNavy
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("share_card_system_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("اشتراک‌گذاری تصویر کارت", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@OutlinedButton
                            scope.launch {
                                val uri = withContext(Dispatchers.IO) {
                                    FortuneCardGenerator.cacheBitmapForSharing(context, bmp, "hafez_wa_${poem.id}")
                                }
                                FortuneCardGenerator.shareImage(context, uri, caption, "com.whatsapp")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_whatsapp_button")
                    ) { Text("واتس‌اپ") }

                    OutlinedButton(
                        onClick = {
                            val bmp = previewBitmap ?: return@OutlinedButton
                            scope.launch {
                                val uri = withContext(Dispatchers.IO) {
                                    FortuneCardGenerator.cacheBitmapForSharing(context, bmp, "hafez_tg_${poem.id}")
                                }
                                FortuneCardGenerator.shareImage(context, uri, caption, "org.telegram.messenger")
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("share_telegram_button")
                    ) { Text("تلگرام") }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedButton(
                    onClick = {
                        val bmp = previewBitmap ?: return@OutlinedButton
                        scope.launch {
                            val result = withContext(Dispatchers.IO) {
                                FortuneCardGenerator.savePngToGallery(
                                    context, bmp, "fal_hafez_${poem.ghazalNumber}_${System.currentTimeMillis()}"
                                )
                            }
                            result.fold(
                                onSuccess = { onShowMessage(it) },
                                onFailure = { onShowMessage("ذخیره تصویر ناموفق بود: ${it.localizedMessage}") }
                            )
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("download_card_png_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("دانلود با کیفیت بالا (PNG)")
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}
