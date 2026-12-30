package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.RetroBadge
import com.example.ui.components.formatFileSize
import com.example.ui.theme.LocalRetroPalette

@Composable
fun SettingsScreen(
    apiBaseUrl: String,
    apiTestMessage: String?,
    isTestingApi: Boolean,
    offlineCount: Int,
    offlineTotalBytes: Long,
    onSaveApiUrl: (String) -> Unit,
    onResetApiUrl: () -> Unit,
    onTestApiConnection: (String) -> Unit,
    onClearOffline: () -> Unit,
    onClearRecents: () -> Unit,
    onImportMp3: () -> Unit,
    bottomPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val palette = LocalRetroPalette.current
    var urlDraft by remember { mutableStateOf(apiBaseUrl) }

    LaunchedEffect(apiBaseUrl) {
        urlDraft = apiBaseUrl
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen_list"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.nav_settings),
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.onSurface
                )
                Text(
                    text = "API endpoint, offline storage & retro theme",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.mutedInk
                )
            }
        }

        // Dynamic Two-Color Palette Inspector
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Palette, null, tint = palette.accent, modifier = Modifier.size(22.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Retro Two-Color Palette",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.onSurface
                            )
                            Text(
                                text = if (palette.isExtracted) {
                                    "Extracted live from active album cover"
                                } else {
                                    "Using default warm vinyl dark-retro theme"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.mutedInk
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                                .border(1.dp, palette.onSurface.copy(alpha = 0.35f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.secondaryAccent)
                                .border(1.dp, palette.onSurface.copy(alpha = 0.35f), CircleShape)
                        )
                    }
                }
            }
        }

        // Configurable Music API Base URL
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.SettingsEthernet, null, tint = palette.accent, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_api_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = palette.onSurface
                            )
                        }
                        RetroBadge(label = "NO KEY")
                    }

                    Text(
                        text = "Swap in your own deployed jiosaavn-api instance anytime. Default is https://saavnx.vercel.app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )

                    OutlinedTextField(
                        value = urlDraft,
                        onValueChange = { urlDraft = it },
                        placeholder = { Text(stringResource(R.string.settings_api_hint), color = palette.mutedInk) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.outline,
                            focusedTextColor = palette.onSurface,
                            unfocusedTextColor = palette.onSurface,
                            cursorColor = palette.accent
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_api_url_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onSaveApiUrl(urlDraft) },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_save_url_btn")
                        ) {
                            Text(stringResource(R.string.settings_save), style = MaterialTheme.typography.labelLarge)
                        }

                        OutlinedButton(
                            onClick = { onTestApiConnection(urlDraft) },
                            enabled = !isTestingApi,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.secondaryAccent),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_test_url_btn")
                        ) {
                            if (isTestingApi) {
                                CircularProgressIndicator(
                                    color = palette.secondaryAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Text("Test API", style = MaterialTheme.typography.labelLarge, color = palette.secondaryAccent)
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onResetApiUrl,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_reset_url_btn")
                    ) {
                        Icon(Icons.Rounded.RestartAlt, null, tint = palette.mutedInk, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.settings_reset), color = palette.onSurface)
                    }

                    if (!apiTestMessage.isNullOrBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = palette.accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = apiTestMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.accent
                            )
                        }
                    }
                }
            }
        }

        // Local Audio & Storage Management
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.cardSurface,
                border = BorderStroke(1.dp, palette.outline.copy(alpha = 0.8f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Offline Storage & Local Files",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.onSurface
                        )
                        RetroBadge(label = formatFileSize(offlineTotalBytes), useSecondary = true)
                    }
                    Text(
                        text = "$offlineCount downloaded or imported audio files stored locally on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.mutedInk
                    )

                    OutlinedButton(
                        onClick = onImportMp3,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_import_mp3_btn")
                    ) {
                        Icon(Icons.Rounded.UploadFile, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Import Local MP3 / M4A", color = palette.accent)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onClearRecents,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.outline),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.History, null, tint = palette.mutedInk, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Recents", color = palette.onSurface)
                        }
                        OutlinedButton(
                            onClick = onClearOffline,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, palette.secondaryAccent.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.DeleteSweep, null, tint = palette.secondaryAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear Offline", color = palette.secondaryAccent)
                        }
                    }
                }
            }
        }
    }
}
