package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.data.model.HafezPoem
import com.example.data.preferences.UserPreferences
import com.example.media.HafezVoiceNarrator
import com.example.media.NarratorState
import com.example.ui.components.OrnamentalCard
import com.example.ui.components.PersianScreenHeader
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PersianTurquoise
import java.util.Locale
import kotlin.math.abs

@Composable
fun PoetryReaderScreen(
    poem: HafezPoem,
    narratorState: NarratorState,
    preferences: UserPreferences,
    onPlayFromVerse: (Int) -> Unit,
    onPause: () -> Unit,
    onStop: () -> Unit,
    onToggleRepeat: () -> Unit,
    onVoiceSpeedChange: (Float) -> Unit,
    onVoiceVolumeChange: (Float) -> Unit,
    onToggleMusic: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onOpenShareCard: () -> Unit,
    onInstallPersianVoice: () -> Unit,
    onRecheckVoice: () -> Unit,
    onBack: () -> Unit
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

    val listState = rememberLazyListState()
    val isActivePoem = narratorState.activePoemId == poem.id
    val miniPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_rose_nightingale) else null

    LaunchedEffect(narratorState.currentVerseIndex, isActivePoem) {
        if (isActivePoem && narratorState.currentVerseIndex >= 0) {
            listState.animateScrollToItem(index = (narratorState.currentVerseIndex + 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersianScreenHeader(
            title = "شعرخوانی • غزل ${poem.ghazalNumber}",
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = onOpenShareCard,
                    modifier = Modifier.testTag("reader_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = "اشتراک‌گذاری کارت", tint = MaterialTheme.colorScheme.primary)
                }
            }
        )

        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 600.dp)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_rose_nightingale,
                        contentDescription = "نگارگری گل و بلبل",
                        placeholder = miniPainter,
                        error = miniPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (narratorState.statusNote != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = narratorState.statusNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!narratorState.persianVoiceAvailable) {
                                OutlinedButton(
                                    onClick = onInstallPersianVoice,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("install_persian_voice_button")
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
                }
            }

            itemsIndexed(poem.verses) { idx, couplet ->
                val highlighted = isActivePoem && narratorState.currentVerseIndex == idx
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            if (highlighted) AntiqueGold.copy(alpha = 0.22f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                        )
                        .clickable { onPlayFromVerse(idx) }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                        .testTag("reader_verse_$idx")
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = couplet.firstHemistich,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = couplet.secondHemistich,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                            color = if (highlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Independent Audio Controls Card
            item {
                Spacer(modifier = Modifier.height(6.dp))
                OrnamentalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "تنظیمات آوای حافظ و موسیقی سنتی",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("سرعت خوانش", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "${String.format(Locale.US, "%.2f", preferences.voiceSpeed)}x",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val presets = listOf(
                                "آرام" to 0.68f,
                                "معمولی" to HafezVoiceNarrator.DEFAULT_RATE,
                                "روان" to 1.0f
                            )
                            presets.forEach { (label, rate) ->
                                val selected = abs(preferences.voiceSpeed - rate) < 0.04f
                                FilterChip(
                                    selected = selected,
                                    onClick = { onVoiceSpeedChange(rate) },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = AntiqueGold,
                                        selectedLabelColor = MidnightNavy
                                    ),
                                    modifier = Modifier.testTag("speed_preset_$label")
                                )
                            }
                        }
                        Slider(
                            value = preferences.voiceSpeed.coerceIn(HafezVoiceNarrator.MIN_RATE, HafezVoiceNarrator.MAX_RATE),
                            onValueChange = onVoiceSpeedChange,
                            valueRange = HafezVoiceNarrator.MIN_RATE..HafezVoiceNarrator.MAX_RATE
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("صدای گوینده", style = MaterialTheme.typography.bodySmall)
                            Text("${(preferences.voiceVolume * 100).toInt()}٪", style = MaterialTheme.typography.labelSmall)
                        }
                        Slider(
                            value = preferences.voiceVolume,
                            onValueChange = onVoiceVolumeChange,
                            valueRange = 0f..1f
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("صدای سنتور و نی", style = MaterialTheme.typography.bodySmall)
                            Text("${(preferences.musicVolume * 100).toInt()}٪", style = MaterialTheme.typography.labelSmall)
                        }
                        Slider(
                            value = preferences.musicVolume,
                            onValueChange = onMusicVolumeChange,
                            valueRange = 0f..1f
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // Fixed bottom playback deck
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onToggleMusic,
                    modifier = Modifier.testTag("reader_music_toggle")
                ) {
                    Icon(
                        imageVector = if (preferences.musicEnabled) Icons.Filled.MusicNote else Icons.Filled.MusicOff,
                        contentDescription = "موسیقی سنتی",
                        tint = if (preferences.musicEnabled) PersianTurquoise else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = onToggleRepeat,
                    modifier = Modifier.testTag("reader_repeat_toggle")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Repeat,
                        contentDescription = "تکرار بیت جاری",
                        tint = if (narratorState.repeatCurrentVerse) PersianTurquoise else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = {
                        if (narratorState.isPlaying && isActivePoem) onPause()
                        else onPlayFromVerse(if (isActivePoem && narratorState.currentVerseIndex >= 0) narratorState.currentVerseIndex else 0)
                    },
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(50))
                        .background(AntiqueGold)
                        .testTag("reader_play_pause_button")
                ) {
                    Icon(
                        imageVector = if (narratorState.isPlaying && isActivePoem) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = "پخش یا توقف",
                        tint = Color(0xFF071426),
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("reader_stop_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = "توقف کامل",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
    }
}
