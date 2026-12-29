package com.likhith.auradocs.ui.components

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

/**
 * **0 KB bloat built-in Voice Search** button powered by Android's `RecognizerIntent`.
 * Automatically hints **`te-IN`** when OwnDocs is in Telugu mode, or **`en-IN`** otherwise,
 * and feeds spoken words straight into [SmartSearchEngine].
 */
@Composable
fun VoiceSearchIconButton(
    languageTag: String,
    onResult: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                onResult(spoken)
            }
        }
    }

    IconButton(
        modifier = modifier,
        onClick = {
            val localeTag = if (languageTag.startsWith("te")) "te-IN" else "en-IN"
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(
                    RecognizerIntent.EXTRA_PROMPT,
                    if (localeTag == "te-IN") "మాట్లాడండి…" else "Speak to search…",
                )
            }
            runCatching {
                launcher.launch(intent)
            }.onFailure {
                Toast.makeText(
                    context,
                    if (localeTag == "te-IN") "ఈ ఫోన్‌లో వాయిస్ సెర్చ్ అందుబాటులో లేదు" else "Voice search is unavailable on this phone.",
                    Toast.LENGTH_SHORT,
                ).show()
            }
        },
    ) {
        Icon(
            Icons.Rounded.Mic,
            contentDescription = "Voice search",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
