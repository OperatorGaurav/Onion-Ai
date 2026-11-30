package com.onionai.app.feature.reports

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.onionai.app.core.database.ReportRecord
import com.onionai.app.core.localization.UiError
import com.onionai.app.R
import com.onionai.app.ui.theme.LocalAppAnimationsEnabled
import java.util.Date
import java.util.Locale

@Composable private fun reportsCream() = MaterialTheme.colorScheme.background
@Composable private fun reportsForest() = MaterialTheme.colorScheme.primary
@Composable private fun reportsInk() = MaterialTheme.colorScheme.onSurface

private fun safeReportFileName(value: String) = value.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "OnionAI-report" }

@Composable
private fun ReportPreview(model: ReportDocumentModel, modifier: Modifier = Modifier) {
    Column(modifier.verticalScroll(rememberScrollState()).background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("OnionAI", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = reportsForest())
        Text(model.title, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = reportsInk())
        Text(model.subtitle, style = MaterialTheme.typography.bodySmall)
        model.blocks.forEach { block -> when (block) {
            is ReportDocumentBlock.Heading -> Text(block.text, Modifier.fillMaxWidth().background(reportsForest(), RoundedCornerShape(6.dp)).padding(9.dp), color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold)
            is ReportDocumentBlock.Paragraph -> Text(block.text, color = reportsInk())
            is ReportDocumentBlock.Field -> Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(block.label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold, color = reportsInk())
                Text(block.value, Modifier.weight(1.2f), color = reportsInk())
            }
            is ReportDocumentBlock.Assessment -> Column(Modifier.fillMaxWidth().background(Color(0xFFF0F6F0), RoundedCornerShape(10.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(block.result, fontWeight = FontWeight.Bold, color = reportsForest())
                Text(block.detail, style = MaterialTheme.typography.bodySmall, color = reportsInk())
            }
            is ReportDocumentBlock.Photo -> {
                val bitmap = remember(block.capture.filePath) { android.graphics.BitmapFactory.decodeFile(block.capture.filePath) }
                Text(block.caption, fontWeight = FontWeight.SemiBold)
                bitmap?.let { Image(it.asImageBitmap(), contentDescription = block.caption, modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp)) }
            }
        } }
        HorizontalDivider()
        Text(model.pageFooter, Modifier.align(Alignment.CenterHorizontally), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
fun ReportsScreen(viewModel: ReportsViewModel, onHome: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit, onHistory: () -> Unit, defaultExportFormat: String = "ask", dateFormat: String = "dd/MM/yyyy", reportLanguage: String = "app") {
    val reports by viewModel.items.collectAsState()
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var selectionMode by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<ReportRecord?>(null) }
    var deleting by remember { mutableStateOf<List<String>?>(null) }
    var editError by remember { mutableStateOf<UiError?>(null) }
    var exportDialog by remember { mutableStateOf(false) }
    var exportFormat by remember(defaultExportFormat) { mutableStateOf(defaultExportFormat(defaultExportFormat)) }
    var exportLanguageChoice by remember { mutableStateOf("default") }
    var includePhotos by remember { mutableStateOf(true) }
    var captures by remember { mutableStateOf(emptyList<com.onionai.app.core.database.CaptureRecord>()) }
    var exportPage by remember { mutableIntStateOf(1) }
    var previewPage by remember { mutableIntStateOf(1) }
    val previewListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val current = reports.firstOrNull { it.id == active }
    val context = LocalContext.current
    val animationsEnabled = LocalAppAnimationsEnabled.current
    val appLocale = LocalConfiguration.current.locales[0]
    val integerFormat = remember(appLocale) { java.text.NumberFormat.getIntegerInstance(appLocale) }
    val moreActionsDescription = stringResource(R.string.reports_more_actions)
    val selectionBackDescription = stringResource(R.string.reports_selection_back)
    val clearSelectionDescription = stringResource(R.string.reports_clear_selection)
    val previousPageDescription = stringResource(R.string.reports_previous_page)
    val nextPageDescription = stringResource(R.string.reports_next_page)
    val appLanguage = androidx.appcompat.app.AppCompatDelegate.getApplicationLocales().get(0)?.language ?: appLocale.language
    val effectiveLanguage = resolveReportLanguage(exportLanguageChoice, reportLanguage, appLanguage)
    val reportContext = remember(context, effectiveLanguage) {
        val config = android.content.res.Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(effectiveLanguage)) }
        context.createConfigurationContext(config)
    }
    LaunchedEffect(current?.inspectionId) {
        captures = current?.let { viewModel.inspection(it.inspectionId)?.captures.orEmpty().sortedBy { capture -> capture.capturedAtMillis } }.orEmpty()
    }
    val exportOptions = current?.let { ReportExportOptions(it.id, effectiveLanguage, exportFormat, includePhotos, "A4", dateFormat) }
    val documentModel = current?.let { report -> exportOptions?.let { buildReportDocument(reportContext, report, it, captures) } }
    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && current != null && uri != null && exportFormat != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { ReportExporter.write(reportContext, documentModel!!, exportFormat!!, it) } ?: error("Could not open destination")
        }.onSuccess { Toast.makeText(context, context.getString(R.string.export_saved), Toast.LENGTH_SHORT).show() }
            .onFailure { Toast.makeText(context, context.getString(R.string.reports_export_failed), Toast.LENGTH_LONG).show() }
    }
    val chooseJpgFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null && current != null && documentModel != null) runCatching {
            val folderUri = android.provider.DocumentsContract.buildDocumentUriUsingTree(
                treeUri,
                android.provider.DocumentsContract.getTreeDocumentId(treeUri)
            )
            ReportExporter.forEachJpgPage(reportContext, documentModel) { pageNumber, bitmap ->
                val uri = android.provider.DocumentsContract.createDocument(context.contentResolver, folderUri, "image/jpeg", context.getString(R.string.export_page_file, safeReportFileName(current.reportNumber), pageNumber)) ?: error("Could not create image")
                context.contentResolver.openOutputStream(uri)?.use { check(bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, it)) { "Could not encode image" } } ?: error("Could not write image")
            }
        }.onSuccess { Toast.makeText(context, context.getString(R.string.export_saved), Toast.LENGTH_SHORT).show() }
            .onFailure { android.util.Log.e("ReportsExport", "Could not save report JPG pages", it); Toast.makeText(context, context.getString(R.string.reports_export_failed), Toast.LENGTH_LONG).show() }
    }
    val filtered = reports.filter { it.reportNumber.contains(search, true) || it.lotId.contains(search, true) }
    Surface(color = reportsCream(), modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding()) {
            if (current == null) {
                if (!selectionMode) {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(reportsForest(), RoundedCornerShape(15.dp)), Alignment.Center) { Text("♧", color = MaterialTheme.colorScheme.onPrimary, fontSize = 27.sp) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) { Text("OnionAI", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = reportsForest()); Text(stringResource(R.string.reports_header), fontSize = 13.sp, color = reportsInk()) }
                        Text("⋮", Modifier.clickable { selectionMode = true }.padding(12.dp).semantics { contentDescription = moreActionsDescription }, fontSize = 25.sp, color = reportsForest())
                    }
                    Text(stringResource(R.string.reports_title), Modifier.padding(start = 22.dp, top = 4.dp), fontSize = 29.sp, fontWeight = FontWeight.Bold, color = reportsInk())
                    Text(stringResource(R.string.reports_description), Modifier.padding(start = 22.dp, top = 3.dp, bottom = 12.dp), color = reportsInk())
                    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth().padding(horizontal = 18.dp), placeholder = { Text(stringResource(R.string.reports_search)) }, singleLine = true, shape = RoundedCornerShape(24.dp))
                } else {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("←", Modifier.clickable { selected = emptySet(); selectionMode = false }.padding(8.dp).semantics { contentDescription = selectionBackDescription }, fontSize = 28.sp)
                        Text(stringResource(R.string.reports_selected, integerFormat.format(selected.size)), Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("×", Modifier.clickable { selected = emptySet(); selectionMode = false }.padding(8.dp).semantics { contentDescription = clearSelectionDescription }, fontSize = 27.sp)
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { deleting = selected.toList() }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))) { Text(stringResource(R.string.reports_delete_selected, integerFormat.format(selected.size))) }
                        OutlinedButton(onClick = { deleting = reports.map { it.id } }, Modifier.weight(1f)) { Text(stringResource(R.string.reports_delete_all)) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(stringResource(R.string.reports_filter_all, integerFormat.format(reports.size)), stringResource(R.string.reports_filter_not_assessed, integerFormat.format(reports.size))).forEachIndexed { i, label -> Surface(shape = CircleShape, color = if (i == 0) reportsForest() else MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) { Text(label, Modifier.clickable {}.padding(horizontal = 16.dp, vertical = 9.dp), color = if (i == 0) MaterialTheme.colorScheme.onPrimary else reportsInk(), fontSize = 13.sp) } }
                }
                if (filtered.isEmpty()) {
                    Column(Modifier.fillMaxWidth().weight(1f).padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(stringResource(if (search.isBlank()) R.string.reports_empty else R.string.reports_no_match), fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = reportsInk())
                        Text(stringResource(if (search.isBlank()) R.string.reports_empty_hint else R.string.reports_search_hint), Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    items(filtered, key = { it.id }) { report ->
                        ReportCard(report, selected.contains(report.id), selectionMode, dateFormat, onClick = { if (selectionMode) selected = if (report.id in selected) selected - report.id else selected + report.id else active = report.id }, onLongClick = { selectionMode = true; selected = selected + report.id }, onEdit = { editing = report }, onDelete = { deleting = listOf(report.id) })
                    }
                }
                Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp)).padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf(Triple("Home", R.string.nav_home, onHome), Triple("Reports", R.string.nav_reports, {}), Triple("Guide", R.string.nav_guide, onGuide), Triple("Settings", R.string.nav_settings, onSettings)).forEach { (key, labelRes, action) -> Column(Modifier.clickable(onClick = action).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(when (key) { "Home" -> "⌂"; "Reports" -> "▤"; "Guide" -> "▱"; else -> "⚙" }, fontSize = 22.sp, color = if (key == "Reports") reportsForest() else reportsInk()); Text(stringResource(labelRes), fontSize = 11.sp, color = reportsInk()) } }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("←", Modifier.clickable { active = null }.padding(8.dp), fontSize = 28.sp)
                    Text(stringResource(R.string.reports_preview), Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.reports_edit), Modifier.clickable { editing = current }.padding(12.dp), color = reportsForest(), fontWeight = FontWeight.Bold)
                }
                documentModel?.let { model ->
                    CompositionLocalProvider(LocalContext provides reportContext, LocalConfiguration provides reportContext.resources.configuration) {
                        ReportPreview(model, Modifier.weight(1f).padding(horizontal = 16.dp))
                    }
                }
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.End) {
                    Button(onClick = {
                        exportFormat = defaultExportFormat(defaultExportFormat)
                        exportLanguageChoice = "default"
                        includePhotos = true
                        exportDialog = true
                    }, colors = ButtonDefaults.buttonColors(containerColor = reportsForest())) { Text(stringResource(R.string.reports_export)) }
                }
            }
        }
    }
    editing?.let { report -> EditReportDialog(report, editError, onDismiss = { editing = null; editError = null }, onSave = { updated -> viewModel.save(updated) { error -> editError = error; if (error == null) editing = null } }) }
    deleting?.let { ids -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text(stringResource(R.string.reports_delete_question)) }, text = { Text(stringResource(R.string.reports_delete_warning, integerFormat.format(ids.size))) }, confirmButton = { TextButton(onClick = { viewModel.delete(ids); selected = emptySet(); selectionMode = false; active = null; deleting = null }) { Text(stringResource(R.string.action_delete), color = Color(0xFFB3261E)) } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } }) }
    if (exportDialog && current != null) AlertDialog(
        onDismissRequest = { exportDialog = false }, title = { Text(stringResource(R.string.export_options_title)) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(stringResource(R.string.export_language), fontWeight = FontWeight.SemiBold)
            listOf("default" to R.string.export_follow_default, "en" to R.string.language_english, "hi" to R.string.language_hindi).forEach { (choice, label) ->
                Row(Modifier.fillMaxWidth().clickable { exportLanguageChoice = choice }, verticalAlignment = Alignment.CenterVertically) { RadioButton(exportLanguageChoice == choice, { exportLanguageChoice = choice }); Text(stringResource(label)) }
            }
            Text(stringResource(R.string.export_format), fontWeight = FontWeight.SemiBold)
            ReportExportFormat.values().forEach { format -> Row(Modifier.fillMaxWidth().clickable { exportFormat = format }, verticalAlignment = Alignment.CenterVertically) { RadioButton(exportFormat == format, { exportFormat = format }); Text(stringResource(when (format) { ReportExportFormat.PDF -> R.string.reports_format_pdf; ReportExportFormat.DOCX -> R.string.reports_format_docx; ReportExportFormat.JPG -> R.string.reports_format_jpg })) } }
            if (exportFormat == null) Text(stringResource(R.string.export_choose_format), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(stringResource(R.string.export_include_photos)); Text(stringResource(R.string.export_photos_hint), style = MaterialTheme.typography.bodySmall) }
                Switch(includePhotos, { includePhotos = it })
            }
        } },
        confirmButton = { TextButton(enabled = exportFormat != null, onClick = {
            val format = exportFormat
            if (format == null) Toast.makeText(context, context.getString(R.string.export_choose_format), Toast.LENGTH_SHORT).show()
            else if (format == ReportExportFormat.JPG) { exportDialog = false; chooseJpgFolder.launch(null) }
            else {
                val mime = if (format == ReportExportFormat.PDF) "application/pdf" else "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                val suffix = if (format == ReportExportFormat.PDF) "pdf" else "docx"
                val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, "${safeReportFileName(current.reportNumber)}.$suffix")
                exportDialog = false; createDocument.launch(intent)
            }
        }) { Text(stringResource(R.string.action_save)) } },
        dismissButton = { Row { TextButton(enabled = exportFormat != null, onClick = {
            if (exportFormat == null) Toast.makeText(context, context.getString(R.string.export_choose_format), Toast.LENGTH_SHORT).show()
            else if (current != null && documentModel != null) runCatching {
                val dir = java.io.File(context.cacheDir, "shared-reports").apply { mkdirs() }
                val files = if (exportFormat == ReportExportFormat.JPG) {
                    val rendered = mutableListOf<java.io.File>()
                    ReportExporter.forEachJpgPage(reportContext, documentModel) { pageNumber, bitmap ->
                        rendered += java.io.File(dir, "${safeReportFileName(current.reportNumber)}-page-$pageNumber.jpg").also { file -> file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, it) } }
                    }
                    rendered
                } else listOf(java.io.File(dir, "${safeReportFileName(current.reportNumber)}.${if (exportFormat == ReportExportFormat.PDF) "pdf" else "docx"}").also { file -> file.outputStream().use { ReportExporter.write(reportContext, documentModel, exportFormat!!, it) } })
                val uris = files.map { FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", it) }
                val send = Intent(if (uris.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
                    type = if (exportFormat == ReportExportFormat.PDF) "application/pdf" else if (exportFormat == ReportExportFormat.DOCX) "application/vnd.openxmlformats-officedocument.wordprocessingml.document" else "image/jpeg"
                    if (uris.size == 1) putExtra(Intent.EXTRA_STREAM, uris.first()) else putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
                    clipData = android.content.ClipData.newUri(context.contentResolver, "OnionAI report", uris.first()).also { clip -> uris.drop(1).forEach { clip.addItem(android.content.ClipData.Item(it)) } }
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(send, context.getString(R.string.export_share)))
                exportDialog = false
            }.onFailure { Toast.makeText(context, context.getString(R.string.reports_export_failed), Toast.LENGTH_LONG).show() }
        }) { Text(stringResource(R.string.export_share)) }; TextButton(onClick = { exportDialog = false }) { Text(stringResource(R.string.action_cancel)) } } },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable private fun ReportCard(report: ReportRecord, checked: Boolean, selectionMode: Boolean, dateFormat: String, onClick: () -> Unit, onLongClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    val locale = LocalConfiguration.current.locales[0]
    val menuDescription = stringResource(R.string.reports_report_actions)
    Surface(shape = RoundedCornerShape(22.dp), color = if (checked) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) Checkbox(checked, { onClick() }) else Box(Modifier.size(68.dp).background(Color(0xFFFFF2ED), RoundedCornerShape(16.dp)), Alignment.Center) { Text("🧅", fontSize = 33.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(report.reportNumber, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = reportsInk())
                Text("▦  ${date(report.inspectionAtMillis, locale, dateFormat)}", fontSize = 13.sp, color = reportsInk(), modifier = Modifier.padding(top = 5.dp))
                if (report.lotId.isNotBlank()) Text(stringResource(R.string.reports_lot, report.lotId), fontSize = 13.sp, color = reportsInk())
            }
            Column(horizontalAlignment = Alignment.End) { Surface(shape = CircleShape, color = Color(0xFFE8F2DF)) { Text(stringResource(R.string.reports_not_assessed), Modifier.padding(horizontal = 9.dp, vertical = 6.dp), fontSize = 11.sp, color = reportsForest(), fontWeight = FontWeight.SemiBold) }; Box { Text("⋮", Modifier.clickable { menuExpanded = true }.padding(6.dp).semantics { contentDescription = menuDescription }, fontSize = 22.sp); DropdownMenu(menuExpanded, { menuExpanded = false }) { DropdownMenuItem(text = { Text(stringResource(R.string.reports_edit_details)) }, onClick = { menuExpanded = false; onEdit() }); DropdownMenuItem(text = { Text(stringResource(R.string.reports_delete_report)) }, onClick = { menuExpanded = false; onDelete() }) } } }
        }
    }
}

@Composable private fun EditReportDialog(report: ReportRecord, error: UiError?, onDismiss: () -> Unit, onSave: (ReportRecord) -> Unit) {
    var number by remember(report.id) { mutableStateOf(report.reportNumber) }; var lot by remember(report.id) { mutableStateOf(report.lotId) }; var operator by remember(report.id) { mutableStateOf(report.operator) }; var remarks by remember(report.id) { mutableStateOf(report.remarks) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.reports_edit_details)) }, text = { Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.reports_edit_description), fontSize = 12.sp)
        OutlinedTextField(number, { number = it }, label = { Text(stringResource(R.string.reports_report_number)) }, singleLine = true)
        OutlinedTextField(lot, { lot = it }, label = { Text(stringResource(R.string.reports_lot_field)) }, singleLine = true)
        OutlinedTextField(operator, { operator = it }, label = { Text(stringResource(R.string.reports_operator_field)) }, singleLine = true)
        OutlinedTextField(remarks, { remarks = it }, label = { Text(stringResource(R.string.report_remarks)) }, minLines = 2)
        if (error != null) Text(stringResource(error.messageRes), color = MaterialTheme.colorScheme.error)
    } }, confirmButton = { TextButton(onClick = { onSave(report.copy(reportNumber = number, lotId = lot, operator = operator, remarks = remarks)) }) { Text(stringResource(R.string.action_save)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } })
}

private fun date(millis: Long, locale: Locale, pattern: String) = java.text.SimpleDateFormat("$pattern HH:mm", locale).format(Date(millis))

