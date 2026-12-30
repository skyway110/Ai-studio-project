package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.firebase.signOutGoogleAccount
import com.example.data.preferences.UserPreferences
import com.example.ui.components.OrnamentalCard
import com.example.ui.components.PersianScreenHeader
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.MidnightNavy
import com.example.ui.theme.PersianFontChoice
import com.google.firebase.auth.FirebaseUser

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    currentUser: FirebaseUser?,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetFontChoice: (PersianFontChoice) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onSetAnimationIntensity: (Float) -> Unit,
    onSetMusicEnabled: (Boolean) -> Unit,
    onSetMusicVolume: (Float) -> Unit,
    onSetSfxEnabled: (Boolean) -> Unit,
    onSetSfxVolume: (Float) -> Unit,
    onSetVoiceSpeed: (Float) -> Unit,
    onSetVoiceVolume: (Float) -> Unit,
    onClearHistory: () -> Unit,
    onAuthChanged: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var confirmClear by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersianScreenHeader(title = "تنظیمات و دسترس‌پذیری", onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OrnamentalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ظاهر و تایپوگرافی", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("حالت تاریک (شبانه)")
                            Switch(
                                checked = preferences.darkTheme,
                                onCheckedChange = onSetDarkTheme,
                                modifier = Modifier.testTag("settings_dark_theme_switch")
                            )
                        }
                        Text("قلم اشعار حافظ", style = MaterialTheme.typography.bodySmall)
                        PersianFontChoice.entries.forEach { choice ->
                            FilterChip(
                                selected = preferences.fontChoice == choice,
                                onClick = { onSetFontChoice(choice) },
                                label = { Text(choice.labelFa) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AntiqueGold,
                                    selectedLabelColor = MidnightNavy
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_font_${choice.key}")
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("اندازه متن", style = MaterialTheme.typography.bodySmall)
                            Text("${(preferences.textScale * 100).toInt()}٪", style = MaterialTheme.typography.labelSmall)
                        }
                        Slider(
                            value = preferences.textScale,
                            onValueChange = onSetTextScale,
                            valueRange = 0.85f..1.3f
                        )
                    }
                }
            }

            item {
                OrnamentalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("صدا و موسیقی سنتی", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("موسیقی سنتی (سنتور، سه‌تار و نی)")
                            Switch(checked = preferences.musicEnabled, onCheckedChange = onSetMusicEnabled)
                        }
                        Slider(value = preferences.musicVolume, onValueChange = onSetMusicVolume, valueRange = 0f..1f)

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("افکت صوتی ورق زدن و نغمه")
                            Switch(checked = preferences.sfxEnabled, onCheckedChange = onSetSfxEnabled)
                        }
                        Slider(value = preferences.sfxVolume, onValueChange = onSetSfxVolume, valueRange = 0f..1f)

                        Text("سرعت شعرخوانی", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = preferences.voiceSpeed.coerceIn(0.55f, 1.25f),
                            onValueChange = onSetVoiceSpeed,
                            valueRange = 0.55f..1.25f
                        )
                        Text("صدای گوینده", style = MaterialTheme.typography.bodySmall)
                        Slider(value = preferences.voiceVolume, onValueChange = onSetVoiceVolume, valueRange = 0f..1f)
                    }
                }
            }

            item {
                OrnamentalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("پویایی و دسترس‌پذیری", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("حالت کاهش حرکت")
                            Switch(checked = preferences.reducedMotion, onCheckedChange = onSetReducedMotion)
                        }
                        Text("شدت انیمیشن‌های سه‌بعدی", style = MaterialTheme.typography.bodySmall)
                        Slider(
                            value = preferences.animationIntensity,
                            onValueChange = onSetAnimationIntensity,
                            valueRange = 0.3f..1.2f
                        )
                    }
                }
            }

            item {
                OrnamentalCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("حریم خصوصی و حساب کاربری", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        OutlinedButton(
                            onClick = { confirmClear = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("clear_history_button")
                        ) {
                            Text("پاک کردن تاریخچه محلی فال‌ها", color = MaterialTheme.colorScheme.error)
                        }
                        if (currentUser != null) {
                            OutlinedButton(
                                onClick = {
                                    signOutGoogleAccount(credentialManager, scope) {
                                        onAuthChanged()
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("sign_out_google_button")
                            ) {
                                Text("خروج از حساب گوگل (${currentUser.email.orEmpty()})")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("پاک کردن تاریخچه؟") },
            text = { Text("همه فال‌های ذخیره‌شده محلی روی این دستگاه حذف خواهند شد.") },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    confirmClear = false
                }) { Text("بله، پاک شود", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) { Text("انصراف") }
            }
        )
    }
}
