package com.example.pantrypulse

import android.app.Application
import android.content.Context
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import com.example.pantrypulse.ui.theme.VisualTheme

enum class ThemeMode(val label: String) {
    SYSTEM("System"), LIGHT("Light"), DARK("Dark")
}

class AppearanceViewModel(app: Application) : AndroidViewModel(app) {
    private val preferences = app.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    var mode by mutableStateOf(
        runCatching { ThemeMode.valueOf(preferences.getString("theme", "SYSTEM")!!) }
            .getOrDefault(ThemeMode.SYSTEM)
    )
        private set
    var visualTheme by mutableStateOf(
        runCatching { VisualTheme.valueOf(preferences.getString("visual_theme", "PULSE")!!) }
            .getOrDefault(VisualTheme.PULSE)
    )
        private set

    fun select(mode: ThemeMode) {
        this.mode = mode
        preferences.edit().putString("theme", mode.name).apply()
    }
    fun selectVisualTheme(theme: VisualTheme) {
        visualTheme = theme
        preferences.edit().putString("visual_theme", theme.name).apply()
    }
}

val LocalAppearance = staticCompositionLocalOf<AppearanceViewModel> {
    error("Appearance settings are not provided")
}

@Composable
fun AppearanceSettings() {
    val appearance = LocalAppearance.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        LanguageSettings()
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        Text(L("Appearance"), style = MaterialTheme.typography.titleMedium)
        Text(L("Light, dark, or your device’s setting."), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ThemeMode.entries.forEach { mode ->
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp))
                        .background(if (appearance.mode == mode) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surface)
                        .selectable(selected = appearance.mode == mode, role = Role.RadioButton,
                            onClick = { appearance.select(mode) }).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    RadioButton(selected = appearance.mode == mode, onClick = null)
                    Text(L(mode.label), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        Text(L("Visual theme"), style = MaterialTheme.typography.titleMedium)
        Text(L("Five looks, each with its own living motion."), color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall)
        Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VisualTheme.entries.forEach { theme ->
                val selected = appearance.visualTheme == theme
                val scale by animateFloatAsState(if (selected) 1f else .985f, spring(stiffness = Spring.StiffnessLow),
                    label = "theme selection")
                Row(
                    Modifier.fillMaxWidth().scale(scale).clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(20.dp))
                        .selectable(selected = selected, role = Role.RadioButton,
                            onClick = { appearance.selectVisualTheme(theme) }).padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ThemePreview(theme, selected, Modifier.size(68.dp))
                    Column(Modifier.weight(1f)) {
                        Text(L(theme.title), fontWeight = FontWeight.SemiBold)
                        Text(L(theme.description), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    }
                    RadioButton(selected = selected, onClick = null, modifier = Modifier.size(24.dp))
                }
            }
        }
    }
}

@Composable
fun AppearanceDialog(dismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(L("Make it yours")) },
        text = {
            Box(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                AppearanceSettings()
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text(L("Done")) } }
    )
}
