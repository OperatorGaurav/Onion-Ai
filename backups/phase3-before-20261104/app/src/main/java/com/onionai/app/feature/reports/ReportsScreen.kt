package com.onionai.app.feature.reports

import android.app.Activity
import android.content.Intent
import android.widget.Toast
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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
    var exportFormat by remember(defaultExportFormat) { mutableStateOf(when (defaultExportFormat) { "DOCX" -> ReportExportFormat.DOCX; "JPG" -> ReportExportFormat.JPG; else -> ReportExportFormat.PDF }) }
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
    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val report = current
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && report != null && uri != null) {
            val exportContext = if (reportLanguage == "app") context else {
                val config = android.content.res.Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(reportLanguage)) }
                context.createConfigurationContext(config)
            }
            runCatching { context.contentResolver.openOutputStream(uri)?.use { ReportExporter.write(exportContext, report, exportFormat, exportPage, it, dateFormat) } ?: throw java.io.IOException() }
                .onSuccess { Toast.makeText(context, context.getString(R.string.reports_saved, exportFormat.name), Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, context.getString(R.string.reports_export_failed), Toast.LENGTH_LONG).show() }
        }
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
                LazyColumn(state = previewListState, modifier = Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { ReportDocument(current, dateFormat) }
                    item { ReportPageTwo(current, onHistory) }
                }
                LaunchedEffect(previewListState) {
                    snapshotFlow { previewListState.firstVisibleItemIndex }.distinctUntilChanged().collect { previewPage = it.coerceIn(0, 1) + 1 }
                }
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { previewPage = 1; scope.launch { if (animationsEnabled) previewListState.animateScrollToItem(0) else previewListState.scrollToItem(0) } }, modifier = Modifier.semantics { contentDescription = previousPageDescription }) { Text("‹") }; Text(stringResource(R.string.reports_page, integerFormat.format(previewPage))); OutlinedButton(onClick = { previewPage = 2; scope.launch { if (animationsEnabled) previewListState.animateScrollToItem(1) else previewListState.scrollToItem(1) } }, modifier = Modifier.semantics { contentDescription = nextPageDescription }) { Text("›") }
                    Button(onClick = { exportFormat = when (defaultExportFormat) { "DOCX" -> ReportExportFormat.DOCX; "JPG" -> ReportExportFormat.JPG; else -> ReportExportFormat.PDF }; exportDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = reportsForest())) { Text(stringResource(R.string.reports_export)) }
                }
            }
        }
    }
    editing?.let { report -> EditReportDialog(report, editError, onDismiss = { editing = null; editError = null }, onSave = { updated -> viewModel.save(updated) { error -> editError = error; if (error == null) editing = null } }) }
    deleting?.let { ids -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text(stringResource(R.string.reports_delete_question)) }, text = { Text(stringResource(R.string.reports_delete_warning, integerFormat.format(ids.size))) }, confirmButton = { TextButton(onClick = { viewModel.delete(ids); selected = emptySet(); selectionMode = false; active = null; deleting = null }) { Text(stringResource(R.string.action_delete), color = Color(0xFFB3261E)) } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text(stringResource(R.string.action_cancel)) } }) }
    if (exportDialog && current != null) AlertDialog(
        onDismissRequest = { exportDialog = false }, title = { Text(stringResource(R.string.reports_export_title)) },
        text = { Column {
            ReportExportFormat.values().forEach { format -> Row(Modifier.fillMaxWidth().clickable { exportFormat = format }, verticalAlignment = Alignment.CenterVertically) { RadioButton(exportFormat == format, { exportFormat = format }); Text(stringResource(when (format) { ReportExportFormat.PDF -> R.string.reports_format_pdf; ReportExportFormat.DOCX -> R.string.reports_format_docx; ReportExportFormat.JPG -> R.string.reports_format_jpg })) } }
            if (exportFormat == ReportExportFormat.JPG) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { (1..2).forEach { page -> FilterChip(selected = exportPage == page, onClick = { exportPage = page }, label = { Text(stringResource(R.string.reports_page_select, page)) }) } }
        } },
        confirmButton = { TextButton(onClick = {
            val mime = when (exportFormat) { ReportExportFormat.PDF -> "application/pdf"; ReportExportFormat.DOCX -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"; ReportExportFormat.JPG -> "image/jpeg" }
            val suffix = when (exportFormat) { ReportExportFormat.PDF -> "pdf"; ReportExportFormat.DOCX -> "docx"; ReportExportFormat.JPG -> "jpg" }
            val pageSuffix = if (exportFormat == ReportExportFormat.JPG) "-page-$exportPage" else ""
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, "${current.reportNumber}$pageSuffix.$suffix")
            exportDialog = false; createDocument.launch(intent)
        }) { Text(stringResource(R.string.action_save)) } }, dismissButton = { TextButton(onClick = { exportDialog = false }) { Text(stringResource(R.string.action_cancel)) } }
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

@Composable private fun ReportDocument(report: ReportRecord, dateFormat: String = "dd/MM/yyyy") {
    val locale = LocalConfiguration.current.locales[0]
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(38.dp).background(reportsForest(), RoundedCornerShape(12.dp)), Alignment.Center) { Text("♧", color = Color.White, fontSize = 22.sp) }; Column(Modifier.padding(start = 9.dp)) { Text("OnionAI", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = reportsForest()); Text(stringResource(R.string.report_document_subtitle), fontSize = 10.sp) }; Spacer(Modifier.weight(1f)); Text("🧅", fontSize = 34.sp) }
        Text(stringResource(R.string.report_document_title), fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = reportsInk(), lineHeight = 20.sp)
        Text(stringResource(R.string.report_number_date, report.reportNumber, date(report.inspectionAtMillis, locale, dateFormat), date(report.generatedAtMillis, locale, dateFormat)), fontSize = 10.sp)
        ReportSection(stringResource(R.string.report_section_inspection), listOf(stringResource(R.string.report_inspection_id) to report.inspectionId, stringResource(R.string.report_lot_batch) to report.lotId.ifBlank { stringResource(R.string.report_not_in_source) }, stringResource(R.string.report_operator) to report.operator.ifBlank { stringResource(R.string.report_not_in_source) }, stringResource(R.string.report_policy_version) to report.policyVersion))
        ReportSection(stringResource(R.string.report_section_sample), listOf(stringResource(R.string.report_sample_size) to stringResource(R.string.report_not_in_source), stringResource(R.string.report_photographs) to stringResource(R.string.report_linked_captures)))
        ReportSection(stringResource(R.string.report_section_grading), listOf(stringResource(R.string.report_assigned_grade) to stringResource(R.string.reports_not_assessed), stringResource(R.string.report_decision) to stringResource(R.string.report_no_result)))
        ReportSection(stringResource(R.string.report_section_quality), listOf(stringResource(R.string.report_visual_parameters) to stringResource(R.string.reports_not_assessed), stringResource(R.string.report_physical_measurements) to stringResource(R.string.report_not_in_source), stringResource(R.string.report_lab_pesticide) to stringResource(R.string.reports_not_assessed)))
        ReportSection(stringResource(R.string.report_section_defects), listOf(stringResource(R.string.report_observed_defects) to stringResource(R.string.report_not_in_source)))
        ReportSection(stringResource(R.string.report_section_decision), listOf(stringResource(R.string.report_decision) to stringResource(R.string.report_no_decision), stringResource(R.string.report_decision_basis) to stringResource(R.string.report_capture_metadata_only)))
        Text(stringResource(R.string.report_disclaimer), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        HorizontalDivider()
        Text(stringResource(R.string.report_page_footer, 1, 2), Modifier.align(Alignment.CenterHorizontally), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun ReportPageTwo(report: ReportRecord, onHistory: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(8.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(R.string.report_section_photographs), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.fillMaxWidth().background(reportsForest(), RoundedCornerShape(4.dp)).padding(8.dp))
        Text(
            stringResource(R.string.report_photos_history),
            fontSize = 12.sp,
            color = reportsForest(),
            modifier = Modifier.clickable(onClick = onHistory).testTag("report_history_link")
        )
        Text(stringResource(R.string.report_section_limits), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.fillMaxWidth().background(reportsForest(), RoundedCornerShape(4.dp)).padding(8.dp))
        Text(stringResource(R.string.report_limits_text), fontSize = 12.sp)
        Text(stringResource(R.string.report_remarks), fontWeight = FontWeight.SemiBold); Text(report.remarks.ifBlank { stringResource(R.string.report_no_remarks) }, fontSize = 12.sp)
        Spacer(Modifier.height(130.dp)); HorizontalDivider(); Text(stringResource(R.string.report_page_footer, 2, 2), Modifier.align(Alignment.CenterHorizontally), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun ReportSection(title: String, rows: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.fillMaxWidth().background(reportsForest(), RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).padding(7.dp))
        rows.forEach { (key, value) -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { Text(key, Modifier.weight(.9f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold); Text(value, Modifier.weight(1.5f), fontSize = 10.sp) ; HorizontalDivider() } }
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

@Preview(showBackground = true)
@Composable private fun ReportDocumentPreview() { ReportDocument(ReportRecord("preview-id", "preview-inspection", "OAI-00001", 1_793_376_000_000, lotId = "Sample lot")) }
