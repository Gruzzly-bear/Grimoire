package com.grimoire.app.reader

import com.grimoire.app.data.getFloatCompatible
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun ReaderSpeechOptions() {
    val context = LocalContext.current
    val locale = LocalLocale.current.platformLocale
    val preferences = remember { context.getSharedPreferences("reader-settings", android.content.Context.MODE_PRIVATE) }
    var engine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    var voices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var engines by remember { mutableStateOf<List<TextToSpeech.EngineInfo>>(emptyList()) }
    var selectedEnginePackage by remember { mutableStateOf(preferences.getString("speech_engine", null)) }
    var selectedVoice by remember { mutableStateOf(preferences.getString("speech_voice", null)) }
    var rate by remember { mutableStateOf(preferences.getFloatCompatible("speech_rate", 1f).coerceIn(0.5f, 2f)) }
    var pitch by remember { mutableStateOf(preferences.getFloatCompatible("speech_pitch", 1f).coerceIn(0.5f, 2f)) }
    var editingVoice by remember { mutableStateOf<Voice?>(null) }
    var nameDraft by remember { mutableStateOf("") }
    var noteDraft by remember { mutableStateOf("") }
    var voiceMenuExpanded by remember { mutableStateOf(false) }
    var engineMenuExpanded by remember { mutableStateOf(false) }

    DisposableEffect(context, selectedEnginePackage) {
        ready = false
        voices = emptyList()
        val requestedEnginePackage = selectedEnginePackage
        val instance = TextToSpeech(context, { status ->
            ready = status == TextToSpeech.SUCCESS
            if (status == TextToSpeech.SUCCESS) {
                if (selectedEnginePackage != requestedEnginePackage) return@TextToSpeech
                val activeEngine = engine ?: return@TextToSpeech
                engines = activeEngine.engines.sortedBy { it.label.lowercase(locale) }
                val available = engine?.voices.orEmpty()
                    .filterNot { it.isNetworkConnectionRequired() || TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED in it.features }
                    .filter { it.locale.language.equals(locale.language, ignoreCase = true) }
                    .sortedWith(compareByDescending<Voice> { it.locale == locale }.thenByDescending { it.quality }.thenBy { it.latency }.thenBy { it.name })
                voices = available
                val selected = selectedVoice?.let { id -> available.firstOrNull { it.name == id } }
                engine?.apply {
                    setSpeechRate(rate)
                    setPitch(pitch)
                    if (selected != null) setVoice(selected) else setLanguage(locale)
                }
                if (selectedVoice != null && selected == null) {
                    selectedVoice = null
                    preferences.edit().remove("speech_voice").apply()
                }
            }
        }, requestedEnginePackage)
        engine = instance
        onDispose {
            instance.stop()
            instance.shutdown()
            engine = null
        }
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Read aloud", style = MaterialTheme.typography.titleMedium)
            Text("Choose the Android speech engine and one of its installed offline voices.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!ready) Text("Loading installed voices…", style = MaterialTheme.typography.labelMedium)
            if (ready && voices.isEmpty()) Text("No installed offline ${locale.displayName} voices are available from this engine.", style = MaterialTheme.typography.bodySmall)
            val selectedEngineName = selectedEnginePackage?.let { packageName -> engines.firstOrNull { it.name == packageName }?.label } ?: "Android default"
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { engineMenuExpanded = true }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
                    Text("Engine · $selectedEngineName", modifier = Modifier.weight(1f), maxLines = 1)
                    Text("▾")
                }
                DropdownMenu(
                    expanded = engineMenuExpanded,
                    onDismissRequest = { engineMenuExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.88f).heightIn(max = 280.dp)
                ) {
                    DropdownMenuItem(
                        text = { Text("Android default") },
                        onClick = {
                            if (selectedEnginePackage != null) {
                                ready = false
                                voices = emptyList()
                                selectedEnginePackage = null
                                selectedVoice = null
                                preferences.edit().remove("speech_engine").remove("speech_voice").apply()
                            }
                            engineMenuExpanded = false
                        }
                    )
                    engines.forEach { info ->
                        DropdownMenuItem(
                            text = { Column {
                                Text(info.label, style = MaterialTheme.typography.titleSmall)
                                Text(info.name, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            } },
                            onClick = {
                                if (selectedEnginePackage != info.name) {
                                    ready = false
                                    voices = emptyList()
                                    selectedEnginePackage = info.name
                                    selectedVoice = null
                                    preferences.edit().putString("speech_engine", info.name).remove("speech_voice").apply()
                                }
                                engineMenuExpanded = false
                            }
                        )
                    }
                }
            }
            val voiceGroups = voices.groupBy { voiceModelId(it) }.values.toList()
            val selectedVoiceObject = voices.firstOrNull { it.name == selectedVoice }
            val defaultVoiceName = if (selectedEnginePackage == null) "Android default voice" else "Engine default voice"
            val defaultVoiceDescription = if (selectedEnginePackage == null) "Uses the voice selected by Android" else "Uses the selected engine’s default voice"
            val selectedName = selectedVoiceObject?.let { voiceDisplayName(it, preferences) } ?: defaultVoiceName
            val selectedDescription = selectedVoiceObject?.let { voiceDescription(it, locale, preferences) } ?: defaultVoiceDescription
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { voiceMenuExpanded = true }, enabled = ready, modifier = Modifier.fillMaxWidth()) {
                    Text("Voice · $selectedName", modifier = Modifier.weight(1f), maxLines = 1)
                    Text("▾")
                }
                DropdownMenu(
                    expanded = voiceMenuExpanded,
                    onDismissRequest = { voiceMenuExpanded = false },
                    modifier = Modifier.fillMaxWidth(0.88f).heightIn(max = 320.dp)
                ) {
                    DropdownMenuItem(
                        text = { Column {
                            Text(defaultVoiceName, style = MaterialTheme.typography.titleSmall)
                            Text(defaultVoiceDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } },
                        onClick = {
                            selectedVoice = null
                            engine?.setLanguage(locale)
                            preferences.edit().remove("speech_voice").apply()
                            voiceMenuExpanded = false
                        }
                    )
                    voiceGroups.forEach { group ->
                        val modelVoice = group.firstOrNull { it.name == selectedVoice } ?: group.first()
                        DropdownMenuItem(
                            text = { Column {
                                Text(voiceDisplayName(modelVoice, preferences), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Installed voice model · ${voiceDescription(modelVoice, locale, preferences)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2
                                )
                            } },
                            onClick = {
                                val defaultSpeakerVoice = defaultVoiceForModel(group)
                                selectedVoice = defaultSpeakerVoice.name
                                engine?.setVoice(defaultSpeakerVoice)
                                preferences.edit().putString("speech_voice", defaultSpeakerVoice.name).apply()
                                voiceMenuExpanded = false
                            }
                        )
                    }
                }
            }
            Text(selectedVoiceObject?.let { selectedDescription } ?: defaultVoiceDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    selectedVoiceObject?.let { voice -> engine?.setVoice(voice) } ?: engine?.setLanguage(locale)
                    engine?.speak("This is a short preview of your selected reading voice.", TextToSpeech.QUEUE_FLUSH, null, "grimoire-voice-preview")
                }, enabled = ready) { Text("Test voice") }
                TextButton(
                    onClick = {
                        val voice = selectedVoiceObject ?: return@TextButton
                        nameDraft = voiceDisplayName(voice, preferences)
                        noteDraft = voiceDescription(voice, locale, preferences)
                        editingVoice = voice
                    },
                    enabled = selectedVoiceObject != null
                ) { Text("Edit label") }
            }
            Text("Speed · ${"%.1f".format(rate)}×", style = MaterialTheme.typography.labelMedium)
            Slider(value = rate, onValueChange = { value -> rate = value; engine?.setSpeechRate(value); preferences.edit().putFloat("speech_rate", value).apply() }, valueRange = 0.5f..2f)
            Text("Pitch · ${"%.1f".format(pitch)}×", style = MaterialTheme.typography.labelMedium)
            Slider(value = pitch, onValueChange = { value -> pitch = value; engine?.setPitch(value); preferences.edit().putFloat("speech_pitch", value).apply() }, valueRange = 0.5f..2f)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { runCatching { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } }) { Text("Manage TTS engines") }
                TextButton(onClick = {
                    runCatching {
                        val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
                        (selectedEnginePackage ?: engine?.defaultEngine)?.let(installIntent::setPackage)
                        context.startActivity(installIntent)
                    }
                }) { Text("Get voice data") }
            }
        }
    }

    editingVoice?.let { voice ->
        AlertDialog(
            onDismissRequest = { editingVoice = null },
            title = { Text("Name this voice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Try the voice, then describe what you hear. These labels are saved only on this device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(nameDraft, { nameDraft = it.take(40) }, label = { Text("Voice name") }, singleLine = true)
                    OutlinedTextField(noteDraft, { noteDraft = it.take(100) }, label = { Text("Sound and accent") }, placeholder = { Text("Bright · mid-range · British accent") }, singleLine = true)
                    TextButton(onClick = {
                        selectedVoice = voice.name
                        engine?.setVoice(voice)
                        preferences.edit().putString("speech_voice", voice.name).apply()
                        engine?.speak("This is a short preview of your selected reading voice.", TextToSpeech.QUEUE_FLUSH, null, "grimoire-voice-preview")
                    }) { Text("Test this voice") }
                }
            },
            confirmButton = {
                TextButton(enabled = nameDraft.isNotBlank(), onClick = {
                    val key = "voice_profile_${voice.name}"
                    preferences.edit().putString("${key}_name", nameDraft.trim()).putString("${key}_note", noteDraft.trim()).apply()
                    editingVoice = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingVoice = null }) { Text("Cancel") } }
        )
    }
}

private fun voiceDisplayName(
    voice: Voice,
    preferences: android.content.SharedPreferences
): String {
    val key = "voice_profile_${voice.name}"
    val modelName = voiceModelId(voice).replace('-', ' ').replace('_', ' ').replace(Regex("\\s+"), " ").trim()
    return preferences.getString("${key}_name", null) ?: modelName.replaceFirstChar { it.uppercase() }
}

private fun voiceModelId(voice: Voice): String = voice.name.substringBefore('#')

private fun defaultVoiceForModel(group: List<Voice>): Voice =
    group.minByOrNull { voice -> voice.name.split('#', limit = 3).getOrNull(1)?.toIntOrNull() ?: Int.MIN_VALUE }
        ?: group.first()

private fun voiceDescription(
    voice: Voice,
    locale: java.util.Locale,
    preferences: android.content.SharedPreferences
): String {
    val key = "voice_profile_${voice.name}"
    val region = voice.locale.getDisplayCountry(locale).takeIf(String::isNotBlank)?.let { "$it accent" } ?: voice.locale.displayName
    val quality = if (voice.quality >= Voice.QUALITY_HIGH) "high quality" else "standard quality"
    return preferences.getString("${key}_note", null) ?: "$region · $quality · offline"
}
