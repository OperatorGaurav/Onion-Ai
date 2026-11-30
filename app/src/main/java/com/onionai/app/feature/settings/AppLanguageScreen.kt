package com.onionai.app.feature.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.onionai.app.R

private data class LanguageOption(val tag: String, val labelResource: Int)

private val availableLanguages = listOf(
    LanguageOption("en", R.string.language_english),
    LanguageOption("hi", R.string.language_hindi)
)

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun AppLanguageScreen(onBack: () -> Unit) {
    val systemLocale = LocalConfiguration.current.locales[0]
    val appLocale = AppCompatDelegate.getApplicationLocales().get(0)
    val selectedTag = (appLocale ?: systemLocale).language.let { if (it == "hi") "hi" else "en" }
    val backDescription = stringResource(R.string.language_back)

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.language_title)) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Text("←", modifier = Modifier.semantics { contentDescription = backDescription })
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
        )
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("文A", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(R.string.language_description),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Spacer(Modifier.height(20.dp))
            availableLanguages.forEach { option ->
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    shape = MaterialTheme.shapes.large,
                    color = if (option.tag == selectedTag) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(role = Role.RadioButton) {
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(option.tag)
                                )
                            }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .semantics { role = Role.RadioButton },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("文A", modifier = Modifier.size(26.dp), color = MaterialTheme.colorScheme.primary)
                        Text(
                            stringResource(option.labelResource),
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.titleMedium
                        )
                        RadioButton(
                            selected = option.tag == selectedTag,
                            onClick = {
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.forLanguageTags(option.tag)
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
