package app.anpda.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import app.anpda.BuildConfig
import app.anpda.R
import app.anpda.data.LocalStore

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    mode: String,
    amoled: Boolean,
    dynamic: Boolean,
    style: String,
    store: LocalStore,
    onStyle: (String) -> Unit,
    onMode: (String) -> Unit,
    onAmoled: (Boolean) -> Unit,
    onDynamic: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    var saveOffline by remember { mutableStateOf(store.saveOffline) }
    var offlineMode by remember { mutableStateOf(store.offlineMode) }
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.profile_settings)) },
        )
        Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
            Header(R.string.settings_theme)
            val options = listOf("system" to R.string.theme_system, "light" to R.string.theme_light, "dark" to R.string.theme_dark)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
                options.forEachIndexed { i, (key, label) ->
                    SegmentedButton(selected = mode == key, onClick = { onMode(key) }, shape = SegmentedButtonDefaults.itemShape(i, options.size)) {
                        Text(stringResource(label))
                    }
                }
            }
            Header(R.string.settings_style)
            val styles = listOf(Style.MATERIAL to R.string.style_material, Style.GLASS to R.string.style_glass, Style.METRO to R.string.style_metro)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 8.dp)) {
                styles.forEachIndexed { i, (key, label) ->
                    SegmentedButton(selected = style == key, onClick = { onStyle(key) }, shape = SegmentedButtonDefaults.itemShape(i, styles.size)) {
                        Text(stringResource(label), maxLines = 1)
                    }
                }
            }
            Card {
                SwitchRow(R.string.settings_amoled, R.string.settings_amoled_desc, amoled, onAmoled)
                SwitchRow(R.string.settings_dynamic, null, dynamic, onDynamic)
            }
            Header(R.string.profile_offline)
            Card {
                SwitchRow(R.string.settings_save_offline, R.string.settings_save_offline_desc, saveOffline) { saveOffline = it; store.saveOffline = it }
                SwitchRow(R.string.settings_offline_mode, R.string.settings_offline_mode_desc, offlineMode) { offlineMode = it; store.offlineMode = it }
            }
            Header(R.string.settings_privacy)
            Text(stringResource(R.string.settings_privacy_text), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
            Text("AnPDA ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(start = 8.dp, top = 16.dp))
        }
    }
}

@Composable
private fun Header(res: Int) {
    Text(stringResource(res), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(start = 8.dp, top = 16.dp, bottom = 4.dp))
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Surface(shape = app.anpda.ui.Look.shape(24), color = MaterialTheme.colorScheme.surfaceContainer) { Column { content() } }
}

/** Material 3 Expressive switch: the thumb carries a check mark when on. */
@Composable
private fun SwitchRow(title: Int, desc: Int?, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(stringResource(title)) },
        supportingContent = desc?.let { { Text(stringResource(it)) } },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = onChange,
                thumbContent = if (checked) ({ Icon(Icons.Filled.Check, null, Modifier.size(SwitchDefaults.IconSize + 4.dp)) }) else null,
                colors = SwitchDefaults.colors(),
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
    )
}
