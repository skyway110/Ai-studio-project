package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.SavedFortuneEntity
import com.example.data.model.FortuneInterpretation
import com.example.data.model.HafezPoem
import com.example.data.model.IntentionCategory
import com.example.data.model.InterpretationUiState
import com.example.media.NarratorState
import com.example.ui.components.GoldenDivider
import com.example.ui.components.OrnamentalCard
import com.example.ui.components.PersianScreenHeader
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AntiqueGoldDark
import com.example.ui.theme.InkNavy
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PersianTurquoise

@Composable
fun FortuneResultScreen(
    poem: HafezPoem,
    intention: IntentionCategory,
    savedFortune: SavedFortuneEntity?,
    isPoemFavorite: Boolean,
    interpretationState: InterpretationUiState,
    narratorState: NarratorState,
    onBack: () -> Unit,
    onRetryAiInterpretation: () -> Unit,
    onToggleFavoritePoem: () -> Unit,
    onToggleFavoriteFortune: () -> Unit,
    onSaveNote: (String) -> Unit,
    onPlayPauseVoice: () -> Unit,
    onToggleRepeatVerse: () -> Unit,
    onOpenShareCard: (String) -> Unit,
    onInstallPersianVoice: () -> Unit,
    onRecheckVoice: () -> Unit,
    onInstantNewRandom: () -> Unit,
    onDrawAnother: () -> Unit
) {
    BackHandler { onBack() }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRecheckVoice()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showNoteDialog by remember { mutableStateOf(false) }
    var noteText by remember(savedFortune?.note) { mutableStateOf(savedFortune?.note.orEmpty()) }

    val pagePainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_manuscript_page) else null

    val resolvedInterp: FortuneInterpretation? = when (interpretationState) {
        is InterpretationUiState.Ready -> interpretationState.interpretation
        is InterpretationUiState.Error -> interpretationState.fallbackInterpretation
        else -> null
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersianScreenHeader(
            title = "غزل ${poem.ghazalNumber} دیوان حافظ",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onToggleFavoritePoem,
                    modifier = Modifier.testTag("favorite_poem_button")
                ) {
                    Icon(
                        imageVector = if (isPoemFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = "نشان کردن غزل",
                        tint = if (isPoemFavorite) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Illuminated manuscript card showing COMPLETE authentic poem
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .border(2.dp, AntiqueGold.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_manuscript_page,
                        contentDescription = "برگ مذهب دیوان حافظ",
                        placeholder = pagePainter,
                        error = pagePainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = null,
                                tint = AntiqueGoldDark,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "متن اصیل • ${poem.source}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AntiqueGoldDark
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = poem.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkNavy,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        GoldenDivider(modifier = Modifier.width(150.dp))
                        Spacer(modifier = Modifier.height(14.dp))

                        poem.verses.forEachIndexed { idx, couplet ->
                            val isActiveVerse = narratorState.activePoemId == poem.id &&
                                narratorState.currentVerseIndex == idx
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isActiveVerse) AntiqueGold.copy(alpha = 0.24f)
                                        else androidx.compose.ui.graphics.Color.Transparent
                                    )
                                    .padding(vertical = 7.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = couplet.firstHemistich,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InkNavy,
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (isActiveVerse) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = couplet.secondHemistich,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InkNavy.copy(alpha = 0.92f),
                                    textAlign = TextAlign.Center,
                                    fontWeight = if (isActiveVerse) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "نیت انتخاب‌شده: ${intention.labelFa}",
                            style = MaterialTheme.typography.labelMedium,
                            color = AntiqueGoldDark
                        )
                    }
                }
            }

            // Voice of Hafez compact player
            item {
                OrnamentalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "آوای حافظ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = narratorState.statusNote ?: "شعرخوانی بیت‌به‌بیت با صدای آرام",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onToggleRepeatVerse,
                                modifier = Modifier.testTag("result_repeat_verse_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Repeat,
                                    contentDescription = "تکرار بیت جاری",
                                    tint = if (narratorState.repeatCurrentVerse) PersianTurquoise
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = onPlayPauseVoice,
                                modifier = Modifier.testTag("result_play_voice_button")
                            ) {
                                val isPlayingThis = narratorState.isPlaying && narratorState.activePoemId == poem.id
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlayingThis) "توقف شعرخوانی" else "پخش شعرخوانی",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    if (!narratorState.persianVoiceAvailable && narratorState.statusNote != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        TextButton(
                            onClick = onInstallPersianVoice,
                            modifier = Modifier.testTag("result_install_persian_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نصب بسته صوتی فارسی")
                        }
                    }
                }
            }

            // Action bar: Share Card, Bookmark Fortune, Note
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            onOpenShareCard(
                                resolvedInterp?.mainMessage ?: poem.curatedMessage
                            )
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("create_share_card_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("ساخت کارت فال", style = MaterialTheme.typography.labelLarge)
                    }
                    IconButton(
                        onClick = onToggleFavoriteFortune,
                        modifier = Modifier.testTag("save_fortune_star_button")
                    ) {
                        Icon(
                            imageVector = if (savedFortune?.favorite == true) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                            contentDescription = "ذخیره در برگزیده‌ها",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = { showNoteDialog = true },
                        modifier = Modifier.testTag("add_fortune_note_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditNote,
                            contentDescription = "افزودن یادداشت شخصی",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }

            // Interpretation Loading / Streaming / Error Banner
            when (interpretationState) {
                is InterpretationUiState.Loading, is InterpretationUiState.Streaming -> {
                    item {
                        OrnamentalCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.5.dp,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = "در حال نگارش تعبیر ادبی متناسب با نیت شما...",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "این تفسیر بر پایه معنای واقعی ابیات توسط هوش مصنوعی تهیه می‌شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                is InterpretationUiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "تفسیر زنده در این لحظه در دسترس نیست؛ تعبیر ادبی تأییدشده برنامه نمایش داده می‌شود.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = interpretationState.message,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(onClick = onRetryAiInterpretation) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تلاش مجدد برای تفسیر هوشمند")
                                }
                            }
                        }
                    }
                }
                else -> {}
            }

            // 6 structured sections
            if (resolvedInterp != null) {
                item {
                    InterpretationSectionCard(
                        title = "۱. تعبیر کلی فال",
                        body = resolvedInterp.generalInterpretation,
                        icon = Icons.Filled.AutoAwesome,
                        badge = if (resolvedInterp.generatedByAi) "تفسیر هوشمند" else "تفسیر ادبی"
                    )
                }
                item {
                    InterpretationSectionCard(
                        title = "۲. پیام حافظ",
                        body = resolvedInterp.mainMessage,
                        icon = Icons.Filled.Lightbulb
                    )
                }
                item {
                    InterpretationSectionCard(
                        title = "۳. تعبیر متناسب با نیت (${intention.labelFa})",
                        body = resolvedInterp.intentionInterpretation,
                        icon = Icons.Filled.Psychology
                    )
                }
                item {
                    InterpretationSectionCard(
                        title = "۴. نشانه‌های مثبت",
                        body = resolvedInterp.positiveSigns,
                        icon = Icons.Filled.Spa
                    )
                }
                item {
                    InterpretationSectionCard(
                        title = "۵. هشدارها و نکات قابل توجه",
                        body = resolvedInterp.warnings,
                        icon = Icons.Filled.WarningAmber
                    )
                }
                item {
                    InterpretationSectionCard(
                        title = "۶. توصیه پایانی",
                        body = resolvedInterp.recommendation,
                        icon = Icons.Filled.Verified
                    )
                }
            }

            // Personal Note preview if present
            if (!savedFortune?.note.isNullOrBlank()) {
                item {
                    OrnamentalCard {
                        Text(
                            text = "یادداشت شخصی شما",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = savedFortune!!.note,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Literary disclaimer & Draw another button
            item {
                Text(
                    text = "یادآوری ادبی: فال حافظ آیینی شاعرانه و الهام‌بخش است و تعبیر ارائه شده پیش‌بینی قطعی یا علمی آینده به شمار نمی‌رود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onInstantNewRandom,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = MidnightNavy
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("instant_new_random_button")
                    ) {
                        Text("فال تصادفی تازه", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDrawAnother,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("draw_another_fortune_button")
                    ) {
                        Text("نیت تازه")
                    }
                }
                Spacer(modifier = Modifier.height(28.dp))
            }
        }
    }

    if (showNoteDialog) {
        AlertDialog(
            onDismissRequest = { showNoteDialog = false },
            title = { Text("یادداشت شخصی برای این فال") },
            text = {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("احساس یا یادداشت شما") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("fortune_note_input")
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSaveNote(noteText)
                        showNoteDialog = false
                    },
                    modifier = Modifier.testTag("save_note_confirm_button")
                ) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { showNoteDialog = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun InterpretationSectionCard(
    title: String,
    body: String,
    icon: ImageVector,
    badge: String? = null
) {
    OrnamentalCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (badge != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(50.dp)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
