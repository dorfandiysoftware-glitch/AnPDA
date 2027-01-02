package app.anpda.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import app.anpda.R
import app.anpda.data.FormField

/** Edits the signed-in user's own profile (status line, gender, city, birthday, contacts, about) through the site's own form. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(onBack: () -> Unit, vm: EditProfileViewModel = viewModel()) {
    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null) } },
            title = { Text(stringResource(R.string.profile_edit)) },
        )
        when (val s = vm.state) {
            Load.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { LoadingIndicator() }
            is Load.Error -> ErrorBox(s.message, vm::load)
            is Load.Data -> Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                s.value.fields.filter { it.submit != "hidden" }.forEach { fld ->
                    val label = fieldLabel(fld)
                    if (fld.options.isNotEmpty()) Dropdown(fld.copy(label = label), vm.values[fld.name].orEmpty()) { vm.values[fld.name] = it }
                    else {
                        val max = fld.desc.toIntOrNull()
                        OutlinedTextField(
                            vm.values[fld.name].orEmpty(),
                            { v -> vm.values[fld.name] = if (max != null) v.take(max) else v },
                            label = { Text(label) },
                            supportingText = if (max != null) ({ Text("${vm.values[fld.name].orEmpty().length}/$max") }) else null,
                            singleLine = fld.submit != "multi",
                            minLines = if (fld.submit == "multi") 3 else 1,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                Button(onClick = vm::save, enabled = !vm.saving, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.save)) }
                vm.result?.let { ok -> Text(stringResource(if (ok) R.string.saved_ok else R.string.settings_save_failed), color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error) }
            }
        }
    }
}

@Composable
private fun fieldLabel(f: FormField): String = when (f.name) {
    "signature" -> stringResource(R.string.edit_signature)
    "gender" -> stringResource(R.string.edit_gender)
    "city" -> stringResource(R.string.edit_city)
    "bdate" -> stringResource(R.string.edit_bdate)
    "about" -> stringResource(R.string.edit_about)
    "contact-www" -> stringResource(R.string.edit_website)
    "contact-icq" -> "ICQ"
    "contact-tw" -> "Twitter"
    "contact-xmpp" -> "Jabber"
    "contact-tg" -> "Telegram"
    "contact-mail" -> "Mail.ru"
    "contact-ms" -> "Windows Live"
    else -> f.label.ifEmpty { f.name }
}
