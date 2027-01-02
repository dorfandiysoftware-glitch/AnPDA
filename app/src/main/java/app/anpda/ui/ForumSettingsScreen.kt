package app.anpda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R
import app.anpda.data.FormField

/** The site's forum settings, edited natively and sent back to 4pda.to with the same form fields. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForumSettingsScreen(onBack: () -> Unit, vm: ForumSettingsViewModel = viewModel()) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.profile_forum_settings)) },
        )
        when (val s = vm.state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> {
                val f = s.value
                fun on(name: String) = vm.values[name] == "1"
                // The site shows the manual time zone only when auto-detect is off, and the notice type only when auto-favorites is on.
                val visible = f.fields.filter { fld ->
                    when (fld.name) {
                        "time-offset", "dst-in-use" -> !on("tz-autoset")
                        "trackchoice" -> on("auto-track")
                        else -> true
                    }
                }
                Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(shape = app.anpda.ui.Look.shape(24), color = MaterialTheme.colorScheme.surfaceContainer) {
                        Column {
                            visible.forEach { fld ->
                                if (fld.check) ListItem(
                                    headlineContent = { Text(fld.label) },
                                    supportingContent = if (fld.desc.isNotEmpty()) ({ Text(fld.desc) }) else null,
                                    trailingContent = {
                                        val checked = on(fld.name)
                                        Switch(checked, { vm.values[fld.name] = if (it) "1" else "0" }, thumbContent = if (checked) ({ Icon(Icons.Filled.Check, null, Modifier.size(SwitchDefaults.IconSize + 4.dp)) }) else null)
                                    },
                                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                                ) else Dropdown(fld, vm.values[fld.name].orEmpty()) { vm.values[fld.name] = it }
                            }
                        }
                    }
                    Button(onClick = vm::save, enabled = !vm.saving, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
                    vm.result?.let { ok -> Text(stringResource(if (ok) R.string.saved_ok else R.string.settings_save_failed), color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Dropdown(f: FormField, value: String, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(open, { open = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        OutlinedTextField(
            f.options.firstOrNull { it.value == value }?.label.orEmpty(), {}, readOnly = true, label = { Text(f.label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
        )
        ExposedDropdownMenu(open, { open = false }) {
            f.options.forEach { o -> DropdownMenuItem(text = { Text(o.label) }, onClick = { onPick(o.value); open = false }) }
        }
    }
}
