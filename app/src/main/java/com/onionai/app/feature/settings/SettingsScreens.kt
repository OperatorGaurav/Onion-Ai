package com.onionai.app.feature.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.onionai.app.BuildConfig
import com.onionai.app.R
import com.onionai.app.ui.theme.OnionAITheme

data class SettingsCategory(val title: Int, val subtitle: Int, val glyph: String)
private val categories = listOf(
    SettingsCategory(R.string.settings_appearance, R.string.settings_appearance_summary, "◉"),
    SettingsCategory(R.string.settings_app_language, R.string.settings_language_summary, "◎"),
    SettingsCategory(R.string.settings_inspection, R.string.settings_inspection_summary, "▣"),
    SettingsCategory(R.string.settings_reports, R.string.settings_reports_summary, "▤"),
    SettingsCategory(R.string.settings_storage, R.string.settings_storage_summary, "▥"),
    SettingsCategory(R.string.settings_privacy, R.string.settings_privacy_summary, "⬡"),
    SettingsCategory(R.string.settings_about, R.string.settings_about_summary, "ⓘ")
)

@Composable
fun SettingsScreen(onCategory: (Int) -> Unit, onHome: () -> Unit = {}, onReports: () -> Unit = {}, onGuide: () -> Unit = {}) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
      Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.home_brand_mark), contentDescription = stringResource(R.string.accessibility_logo), modifier = Modifier.size(48.dp))
            Column(Modifier.padding(start = 12.dp)) {
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                Text(stringResource(R.string.home_brand_subtitle), style = MaterialTheme.typography.bodySmall)
            }
        }
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.settings_landing_description), Modifier.padding(top = 4.dp, bottom = 16.dp), style = MaterialTheme.typography.bodyLarge)
        categories.forEachIndexed { index, category ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable(role = Role.Button) { onCategory(index) },
                shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp, shadowElevation = 2.dp
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(color = Color(0xFFEAF3D8), shape = RoundedCornerShape(50), modifier = Modifier.size(52.dp)) {
                        Box(contentAlignment = Alignment.Center) { Text(category.glyph, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineSmall) }
                    }
                    Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                        Text(stringResource(category.title), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(stringResource(category.subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium)
                }
            }
        }
        Spacer(Modifier.height(18.dp))
      }
      Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 3.dp) {
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            listOf(Triple("⌂", R.string.nav_home, onHome), Triple("▤", R.string.nav_reports, onReports), Triple("▱", R.string.nav_guide, onGuide), Triple("⚙", R.string.nav_settings, {})).forEachIndexed { index, item ->
                Column(Modifier.clickable(role = Role.Button) { item.third() }.padding(horizontal = 12.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.first, color = if (index == 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(item.second), color = if (index == 3) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
      }
    }
}

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SettingsDetailScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val backLabel = stringResource(R.string.language_back)
    Column(Modifier.fillMaxSize()) {
        TopAppBar(title = { Text(title) }, navigationIcon = {
            TextButton(onClick = onBack) { Text("‹", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { contentDescription = backLabel }) }
        }, colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background))
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp), content = content)
    }
}

@Composable
fun AppearanceSettingsScreen(values: SettingsValues, onTheme: (String) -> Unit, onAnimations: (Boolean) -> Unit, onBack: () -> Unit) {
    SettingsDetailScreen(stringResource(R.string.settings_appearance), onBack) {
        Text(stringResource(R.string.settings_theme_heading), style = MaterialTheme.typography.titleMedium)
        listOf("system" to R.string.settings_theme_system, "light" to R.string.settings_theme_light, "dark" to R.string.settings_theme_dark).forEach { (key, label) ->
            Row(Modifier.fillMaxWidth().clickable { onTheme(key) }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(values.theme == key, { onTheme(key) }); Text(stringResource(label))
            }
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp))
        SettingSwitch(R.string.settings_animations, R.string.settings_animations_summary, values.animations, onAnimations)
    }
}

@Composable
fun InspectionPreferencesScreen(values: SettingsValues, onFlash: (Boolean) -> Unit, onBack: () -> Unit) {
    SettingsDetailScreen(stringResource(R.string.settings_inspection), onBack) {
        Text(stringResource(R.string.settings_inspection_intro), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(12.dp))
        SettingSwitch(R.string.settings_default_flash, R.string.settings_default_flash_summary, values.defaultFlashOn, onFlash)
    }
}

@Composable
fun ReportPreferencesScreen(values: SettingsValues, onExportFormat: (String) -> Unit, onLanguage: (String) -> Unit, onDateFormat: (String) -> Unit, onBack: () -> Unit) {
    SettingsDetailScreen(stringResource(R.string.settings_reports), onBack) {
        Text(stringResource(R.string.settings_reports_intro), style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(18.dp))
        SettingChoice(R.string.settings_export_format, listOf("ask" to R.string.settings_ask_every_time, "PDF" to R.string.reports_format_pdf, "DOCX" to R.string.reports_format_docx, "JPG" to R.string.reports_format_jpg), values.exportFormat, onExportFormat)
        SettingChoice(R.string.settings_report_language, listOf("app" to R.string.settings_follow_app_language, "en" to R.string.language_english, "hi" to R.string.language_hindi), values.reportLanguage, onLanguage)
        SettingInfo(R.string.settings_page_size, R.string.settings_a4)
        SettingChoice(R.string.settings_date_format, listOf("dd/MM/yyyy" to R.string.settings_date_dmy, "MM/dd/yyyy" to R.string.settings_date_mdy, "yyyy-MM-dd" to R.string.settings_date_iso), values.dateFormat, onDateFormat)
    }
}

@Composable
private fun SettingChoice(title: Int, options: List<Pair<String, Int>>, selected: String, onSelect: (String) -> Unit) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp))
    options.forEach { (key, label) ->
        Row(Modifier.fillMaxWidth().clickable { onSelect(key) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected == key, { onSelect(key) }); Text(stringResource(label))
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
}

@Composable
private fun SettingInfo(title: Int, value: Int) {
    Text(stringResource(title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 10.dp))
    Text(stringResource(value), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 10.dp))
    HorizontalDivider(Modifier.padding(vertical = 8.dp))
}

@Composable
private fun SettingSwitch(title: Int, summary: Int, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) { Text(stringResource(title), style = MaterialTheme.typography.titleMedium); Text(stringResource(summary), style = MaterialTheme.typography.bodyMedium) }
        Switch(checked, onCheckedChange = onChecked)
    }
}

@Composable
fun DataStorageSettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val database = context.getDatabasePath("onionai-inspections.db")
    val dbSize = remember { listOf(database, java.io.File("${database.path}-wal"), java.io.File("${database.path}-shm")).sumOf { it.length() } }
    val imageSize = remember { directoryBytes(context.filesDir) }
    val overall = remember { directoryBytes(context.filesDir) + directoryBytes(context.cacheDir) + dbSize }
    SettingsDetailScreen(stringResource(R.string.settings_storage), onBack) {
        StorageValue(R.string.settings_database_storage, formatBytes(dbSize))
        StorageValue(R.string.settings_image_storage, formatBytes(imageSize))
        StorageValue(R.string.settings_generated_reports, stringResource(R.string.settings_reports_external_storage))
        StorageValue(R.string.settings_total_storage, formatBytes(overall))
        Text(stringResource(R.string.settings_storage_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 12.dp))
    }
}

private fun directoryBytes(file: java.io.File?): Long = file?.walkTopDown()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
private fun formatBytes(size: Long): String = when { size < 1024 -> "$size B"; size < 1024 * 1024 -> "%.1f KB".format(size / 1024f); else -> "%.1f MB".format(size / (1024f * 1024f)) }

@Composable
private fun StorageValue(title: Int, value: String) {
    Surface(Modifier.fillMaxWidth().padding(vertical = 5.dp), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
            Text(value, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun PrivacyPermissionsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var granted by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                granted = ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) == android.content.pm.PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    SettingsDetailScreen(stringResource(R.string.settings_privacy), onBack) {
        Text(stringResource(R.string.settings_camera_permission), style = MaterialTheme.typography.titleMedium)
        Text(stringResource(if (granted) R.string.settings_permission_granted else R.string.settings_permission_not_granted), modifier = Modifier.padding(vertical = 8.dp))
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))) }) {
            Text(stringResource(R.string.settings_open_permission_settings))
        }
        Text(stringResource(R.string.settings_permissions_note), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 14.dp))
    }
}

@Composable
fun AboutOnionAIScreen(onBack: () -> Unit) {
    SettingsDetailScreen(stringResource(R.string.settings_about), onBack) {
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.settings_version, BuildConfig.VERSION_NAME), modifier = Modifier.padding(top = 8.dp))
        Text(stringResource(R.string.settings_grading_policy, stringResource(R.string.settings_policy_unknown)), modifier = Modifier.padding(top = 8.dp))
        Text(stringResource(R.string.settings_licenses), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 20.dp))
        Text(stringResource(R.string.settings_licenses_list), modifier = Modifier.padding(top = 6.dp))
        Text(stringResource(R.string.settings_license_type), style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
    }
}

@Preview(showBackground = true)
@Composable private fun SettingsPreview() { OnionAITheme(dynamicColor = false) { SettingsScreen(onCategory = {}) } }
@Preview(showBackground = true)
@Composable private fun AppearancePreview() { OnionAITheme(dynamicColor = false) { AppearanceSettingsScreen(SettingsValues(), {}, {}, {}) } }
@Preview(showBackground = true)
@Composable private fun InspectionPreview() { OnionAITheme(dynamicColor = false) { InspectionPreferencesScreen(SettingsValues(), {}, {}) } }
@Preview(showBackground = true)
@Composable private fun ReportsPreview() { OnionAITheme(dynamicColor = false) { ReportPreferencesScreen(SettingsValues(), {}, {}, {}, {}) } }
@Preview(showBackground = true)
@Composable private fun StoragePreview() { OnionAITheme(dynamicColor = false) { DataStorageSettingsScreen {} } }
@Preview(showBackground = true)
@Composable private fun PrivacyPreview() { OnionAITheme(dynamicColor = false) { PrivacyPermissionsScreen {} } }
@Preview(showBackground = true)
@Composable private fun AboutPreview() { OnionAITheme(dynamicColor = false) { AboutOnionAIScreen {} } }
