package com.zer0.smartvoice.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zer0.smartvoice.model.AppThemeMode
import com.zer0.smartvoice.model.VoiceLanguage
import com.zer0.smartvoice.ui.theme.LocalZer0Palette
import com.zer0.smartvoice.viewmodel.Zer0UiState
import com.zer0.smartvoice.voice.VoiceCommandParser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: Zer0UiState,
    onBack: () -> Unit,
    onSaveWakeWord: (String) -> Unit,
    onResetWakeWord: () -> Unit,
    onWakeWordToggled: (Boolean) -> Unit,
    onBackgroundListeningToggled: (Boolean) -> Unit,
    onTtsFeedbackToggled: (Boolean) -> Unit,
    onPreferOfflineToggled: (Boolean) -> Unit,
    onInstallVoicePack: (String) -> Unit,
    onInstallTtsData: () -> Unit,
    onAutoReconnectToggled: (Boolean) -> Unit,
    onUseLlamaNluToggled: (Boolean) -> Unit,
    onChristmasAutoScheduleToggled: (Boolean) -> Unit,
    onLanguageSelected: (VoiceLanguage) -> Unit,
    onThemeSelected: (AppThemeMode) -> Unit
) {
    BackHandler(onBack = onBack)

    val palette = LocalZer0Palette.current
    var draftWakeWord by remember(state.customWakeWord) { mutableStateOf(state.customWakeWord) }
    var savedFeedback by remember { mutableStateOf(false) }

    val quickSuggestions = listOf(
        VoiceCommandParser.DEFAULT_WAKE_WORD,
        "Hai Rumah",
        "Ok Zer0",
        "Jarvis",
        "Buka Sistem"
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = palette.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Kembali",
                        tint = palette.textPrimary
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tetapan / Settings",
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Wake word, mod latar belakang, pek suara & tema",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(horizontal = 0.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Wake Word Customization Card
            item {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Frasa Wake Word Tersuai",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Tukar frasa pengaktifan daripada '${VoiceCommandParser.DEFAULT_WAKE_WORD}' kepada apa sahaja frasa pilihan anda.",
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )

                        OutlinedTextField(
                            value = draftWakeWord,
                            onValueChange = {
                                draftWakeWord = it
                                savedFeedback = false
                            },
                            singleLine = true,
                            label = { Text("Wake Word") },
                            placeholder = { Text(VoiceCommandParser.DEFAULT_WAKE_WORD) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = palette.border,
                                focusedTextColor = palette.textPrimary,
                                unfocusedTextColor = palette.textPrimary,
                                focusedLabelColor = palette.accent,
                                unfocusedLabelColor = palette.textSecondary,
                                cursorColor = palette.accent
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Contoh arahan: \"${draftWakeWord.trim().ifEmpty { VoiceCommandParser.DEFAULT_WAKE_WORD }} hidupkan lampu satu\"",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )

                        // Quick presets (FlowRow so it never overflows on narrow screens)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickSuggestions.forEach { suggestion ->
                                Surface(
                                    onClick = {
                                        draftWakeWord = suggestion
                                        savedFeedback = false
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = palette.surfaceElevated,
                                    border = BorderStroke(1.dp, palette.border)
                                ) {
                                    Text(
                                        text = suggestion,
                                        fontSize = 12.sp,
                                        color = palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    onSaveWakeWord(draftWakeWord)
                                    savedFeedback = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1.4f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = if (savedFeedback) "Disimpan" else "Simpan Wake Word",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    draftWakeWord = VoiceCommandParser.DEFAULT_WAKE_WORD
                                    onResetWakeWord()
                                    savedFeedback = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.border),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                            ) {
                                Icon(Icons.Rounded.RestartAlt, contentDescription = null, tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.size(4.dp))
                                Text("Asal", color = palette.textPrimary, fontSize = 13.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Voice & Feedback Preferences
            item {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Enjin Suara & Maklum Balas",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Aktifkan Wake Word",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Menunggu '${state.customWakeWord}' sebelum arahan",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.wakeWordEnabled,
                                onCheckedChange = onWakeWordToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Pemanggilan di Latar Belakang",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = if (state.backgroundListeningEnabled) {
                                        "ON · Kekal mendengar wake word walaupun aplikasi ditutup"
                                    } else {
                                        "OFF · Mikrofon dijeda apabila aplikasi di latar belakang"
                                    },
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.backgroundListeningEnabled,
                                onCheckedChange = onBackgroundListeningToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Maklum Balas Suara (TextToSpeech)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Suara pengesahan dalam Bahasa Melayu & English",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.ttsFeedbackEnabled,
                                onCheckedChange = onTtsFeedbackToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Reconnect Bluetooth ESP32",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Cuba sambung semula automatik jika sambungan terputus",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.autoReconnectEnabled,
                                onCheckedChange = onAutoReconnectToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Pemahaman Percakapan (llama.cpp)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Model ringan SmolLM2-135M GGUF dalam APK",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.useLlamaNlu,
                                onCheckedChange = onUseLlamaNluToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Utamakan Mod Offline Sahaja",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Matikan sementara jika pek offline ms-MY/en-US belum dimuat turun",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.preferOfflineSpeech,
                                onCheckedChange = onPreferOfflineToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }

                        HorizontalDivider(color = palette.border)

                        Text(
                            text = "Bahasa Pengecaman Suara Offline",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = palette.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VoiceLanguage.entries.forEach { lang ->
                                val selected = state.voiceLanguage == lang
                                Surface(
                                    onClick = { onLanguageSelected(lang) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.accent else palette.surfaceElevated,
                                    border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lang.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (selected) palette.onAccent else palette.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Install MS & ENG Offline Voice Packs Card
            item {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Pasang Pek Suara MS & ENG",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "Muat turun pek Bahasa Melayu (ms-MY) dan English (en-US) untuk pengecaman suara offline serta maklum balas TextToSpeech.",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onInstallVoicePack("ms-MY") },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isTtsMalayReady) "Pek MS (Sedia)" else "Pasang Pek MS",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                onClick = { onInstallVoicePack("en-US") },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                ),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isTtsEnglishReady) "Pek ENG (Sedia)" else "Pasang Pek ENG",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onInstallTtsData,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Pasang Data Suara TextToSpeech (MS / ENG)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Theme Picker
            item {
                Surface(
                    shape = RoundedCornerShape(0.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Tema Antara Muka & Krismas",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                AppThemeMode.DARK_CRIMSON to "Hitam-Merah-Putih",
                                AppThemeMode.LIGHT_EMERALD to "Putih-Hijau",
                                AppThemeMode.CHRISTMAS to "Tema Krismas (25/12)"
                            ).forEach { (mode, label) ->
                                val active = state.themeMode == mode
                                Surface(
                                    onClick = { onThemeSelected(mode) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) palette.accent else palette.surfaceElevated,
                                    border = BorderStroke(1.dp, if (active) palette.accent else palette.border)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (active) palette.onAccent else palette.textPrimary,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = palette.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Auto-Tema Krismas (25/12 · 00:00)",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textPrimary
                                )
                                Text(
                                    text = "Aktifkan Tema Krismas, lagu buzzer & LED beat pada 25 Disember jam 00:00",
                                    fontSize = 12.sp,
                                    color = palette.textSecondary
                                )
                            }
                            Switch(
                                checked = state.christmasAutoScheduleEnabled,
                                onCheckedChange = onChristmasAutoScheduleToggled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = palette.onAccent,
                                    checkedTrackColor = palette.accent
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}
