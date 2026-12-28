package com.nova.aikeyboard.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nova.aikeyboard.MainViewModel
import com.nova.aikeyboard.designsystem.theme.LocalNovaPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val palette = LocalNovaPalette.current
    val history by viewModel.history.collectAsStateWithLifecycle()

    AppScreen(
        title = "AI history",
        subtitle = "Stored only on this device. Newest first.",
        onBack = onBack
    ) {
        AppCard {
            CardTitle("Saved AI requests")
            BodyText(
                "Each successful AI or Translate result is saved here, up to 100 entries. Clear it any time."
            )
            AppButton(
                text = "Clear all history",
                modifier = Modifier.fillMaxWidth(),
                primary = false,
                enabled = history.isNotEmpty()
            ) { viewModel.clearHistory() }
        }

        if (history.isEmpty()) {
            AppCard {
                BodyText(
                    "No AI history yet. Use an AI or Translate tool in the keyboard and the result appears here."
                )
            }
        } else {
            for (entry in history) {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.tool,
                                color = palette.keyText,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${entry.provider} · ${formatTime(entry.createdAt)}",
                                color = palette.muted,
                                fontSize = 11.sp
                            )
                        }
                        AppButton(
                            text = "Delete",
                            primary = false
                        ) { viewModel.deleteHistoryEntry(entry.id) }
                    }
                    Text(
                        text = "Input",
                        color = palette.accentLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = entry.source,
                        color = palette.muted,
                        fontSize = 13.sp,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Result",
                        color = palette.accentLight,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = entry.result,
                        color = palette.keyText,
                        fontSize = 13.sp,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String =
    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))
