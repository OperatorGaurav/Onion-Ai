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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.platform.LocalContext
import com.onionai.app.core.database.ReportRecord
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Cream = Color(0xFFFAF8F1)
private val Forest = Color(0xFF075B32)
private val Ink = Color(0xFF1A2028)

@Composable
fun ReportsScreen(viewModel: ReportsViewModel, onHome: () -> Unit, onGuide: () -> Unit, onSettings: () -> Unit, onHistory: () -> Unit) {
    val reports by viewModel.items.collectAsState()
    var search by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var selectionMode by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<ReportRecord?>(null) }
    var deleting by remember { mutableStateOf<List<String>?>(null) }
    var editError by remember { mutableStateOf<String?>(null) }
    var exportDialog by remember { mutableStateOf(false) }
    var exportFormat by remember { mutableStateOf(ReportExportFormat.PDF) }
    var exportPage by remember { mutableIntStateOf(1) }
    var previewPage by remember { mutableIntStateOf(1) }
    val previewListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val current = reports.firstOrNull { it.id == active }
    val context = LocalContext.current
    val createDocument = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val report = current
        val uri = result.data?.data
        if (result.resultCode == Activity.RESULT_OK && report != null && uri != null) {
            runCatching { context.contentResolver.openOutputStream(uri)?.use { ReportExporter.write(report, exportFormat, exportPage, it) } ?: error("Could not open selected file") }
                .onSuccess { Toast.makeText(context, "${exportFormat.name} report saved", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(context, "Export failed: ${it.message}", Toast.LENGTH_LONG).show() }
        }
    }
    val filtered = reports.filter { it.reportNumber.contains(search, true) || it.lotId.contains(search, true) }
    Surface(color = Cream, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (current == null) {
                if (!selectionMode) {
                    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 20.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(48.dp).background(Forest, RoundedCornerShape(15.dp)), Alignment.Center) { Text("♧", color = Color.White, fontSize = 27.sp) }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) { Text("OnionAI", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Forest); Text("Reports & Grading", fontSize = 13.sp, color = Ink) }
                        Text("⋮", Modifier.clickable { selectionMode = true }.padding(12.dp), fontSize = 25.sp, color = Forest)
                    }
                    Text("Reports", Modifier.padding(start = 22.dp, top = 4.dp), fontSize = 29.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("View, edit, export and manage inspection reports.", Modifier.padding(start = 22.dp, top = 3.dp, bottom = 12.dp), color = Ink)
                    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth().padding(horizontal = 18.dp), placeholder = { Text("Search reports") }, singleLine = true, shape = RoundedCornerShape(24.dp))
                } else {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("←", Modifier.clickable { selected = emptySet(); selectionMode = false }.padding(8.dp), fontSize = 28.sp)
                        Text("${selected.size} Selected", Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text("×", Modifier.clickable { selected = emptySet(); selectionMode = false }.padding(8.dp), fontSize = 27.sp)
                    }
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { deleting = selected.toList() }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB3261E))) { Text("Delete selected (${selected.size})") }
                        OutlinedButton(onClick = { deleting = reports.map { it.id } }, Modifier.weight(1f)) { Text("Delete all") }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("All (${reports.size})", "Not assessed (${reports.size})").forEachIndexed { i, label -> Surface(shape = CircleShape, color = if (i == 0) Forest else Color.White, shadowElevation = 2.dp) { Text(label, Modifier.clickable {}.padding(horizontal = 16.dp, vertical = 9.dp), color = if (i == 0) Color.White else Ink, fontSize = 13.sp) } }
                }
                if (filtered.isEmpty()) {
                    Column(Modifier.fillMaxWidth().weight(1f).padding(30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        Text(if (search.isBlank()) "No reports yet" else "No matching reports", fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = Ink)
                        Text(if (search.isBlank()) "A report is created automatically when an inspection is completed." else "Try another report number or lot.", Modifier.padding(top = 8.dp), color = Color.DarkGray)
                    }
                } else LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    items(filtered, key = { it.id }) { report ->
                        ReportCard(report, selected.contains(report.id), selectionMode, onClick = { if (selectionMode) selected = if (report.id in selected) selected - report.id else selected + report.id else active = report.id }, onLongClick = { selectionMode = true; selected = selected + report.id }, onEdit = { editing = report }, onDelete = { deleting = listOf(report.id) })
                    }
                }
                Row(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(topStart = 25.dp, topEnd = 25.dp)).padding(vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("⌂" to "Home", "▤" to "Reports", "▱" to "Guide", "⚙" to "Settings").forEach { (icon, title) -> Column(Modifier.clickable { when (title) { "Home" -> onHome(); "Guide" -> onGuide(); "Settings" -> onSettings() } }.padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(icon, fontSize = 22.sp, color = if (title == "Reports") Forest else Ink); Text(title, fontSize = 11.sp, color = Ink) } }
                }
            } else {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("←", Modifier.clickable { active = null }.padding(8.dp), fontSize = 28.sp)
                    Text("Report Preview", Modifier.weight(1f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    Text("Edit", Modifier.clickable { editing = current }.padding(12.dp), color = Forest, fontWeight = FontWeight.Bold)
                }
                LazyColumn(state = previewListState, modifier = Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { ReportDocument(current) }
                    item { ReportPageTwo(current, onHistory) }
                }
                LaunchedEffect(previewListState) {
                    snapshotFlow { previewListState.firstVisibleItemIndex }.distinctUntilChanged().collect { previewPage = it.coerceIn(0, 1) + 1 }
                }
                Row(Modifier.fillMaxWidth().padding(14.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { previewPage = 1; scope.launch { previewListState.animateScrollToItem(0) } }) { Text("‹") }; Text("Page $previewPage / 2"); OutlinedButton(onClick = { previewPage = 2; scope.launch { previewListState.animateScrollToItem(1) } }) { Text("›") }
                    Button(onClick = { exportDialog = true }, colors = ButtonDefaults.buttonColors(containerColor = Forest)) { Text("Export") }
                }
            }
        }
    }
    editing?.let { report -> EditReportDialog(report, editError, onDismiss = { editing = null; editError = null }, onSave = { updated -> viewModel.save(updated) { error -> editError = error; if (error == null) editing = null } }) }
    deleting?.let { ids -> AlertDialog(onDismissRequest = { deleting = null }, title = { Text("Delete reports?") }, text = { Text("This will delete ${ids.size} report${if (ids.size == 1) "" else "s"}. Original inspections and captured images will be preserved.") }, confirmButton = { TextButton(onClick = { viewModel.delete(ids); selected = emptySet(); selectionMode = false; active = null; deleting = null }) { Text("Delete", color = Color(0xFFB3261E)) } }, dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }) }
    if (exportDialog && current != null) AlertDialog(
        onDismissRequest = { exportDialog = false }, title = { Text("Export report") },
        text = { Column {
            ReportExportFormat.values().forEach { format -> Row(Modifier.fillMaxWidth().clickable { exportFormat = format }, verticalAlignment = Alignment.CenterVertically) { RadioButton(exportFormat == format, { exportFormat = format }); Text(when (format) { ReportExportFormat.PDF -> "PDF · A4"; ReportExportFormat.DOCX -> "DOCX · editable Word"; ReportExportFormat.JPG -> "JPG · page image" }) } }
            if (exportFormat == ReportExportFormat.JPG) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { (1..2).forEach { page -> FilterChip(selected = exportPage == page, onClick = { exportPage = page }, label = { Text("Page $page") }) } }
        } },
        confirmButton = { TextButton(onClick = {
            val mime = when (exportFormat) { ReportExportFormat.PDF -> "application/pdf"; ReportExportFormat.DOCX -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"; ReportExportFormat.JPG -> "image/jpeg" }
            val suffix = when (exportFormat) { ReportExportFormat.PDF -> "pdf"; ReportExportFormat.DOCX -> "docx"; ReportExportFormat.JPG -> "jpg" }
            val pageSuffix = if (exportFormat == ReportExportFormat.JPG) "-page-$exportPage" else ""
            val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(mime).putExtra(Intent.EXTRA_TITLE, "${current.reportNumber}$pageSuffix.$suffix")
            exportDialog = false; createDocument.launch(intent)
        }) { Text("Save") } }, dismissButton = { TextButton(onClick = { exportDialog = false }) { Text("Cancel") } }
    )
}

@Composable private fun ReportCard(report: ReportRecord, checked: Boolean, selectionMode: Boolean, onClick: () -> Unit, onLongClick: () -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    var menuExpanded by remember { mutableStateOf(false) }
    Surface(shape = RoundedCornerShape(22.dp), color = if (checked) Color(0xFFF0F8E8) else Color.White, shadowElevation = 3.dp, modifier = Modifier.fillMaxWidth().combinedClickable(onClick = onClick, onLongClick = onLongClick)) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (selectionMode) Checkbox(checked, { onClick() }) else Box(Modifier.size(68.dp).background(Color(0xFFFFF2ED), RoundedCornerShape(16.dp)), Alignment.Center) { Text("🧅", fontSize = 33.sp) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(report.reportNumber, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("▦  ${date(report.inspectionAtMillis)}", fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 5.dp))
                if (report.lotId.isNotBlank()) Text("□  Lot: ${report.lotId}", fontSize = 13.sp, color = Ink)
            }
            Column(horizontalAlignment = Alignment.End) { Surface(shape = CircleShape, color = Color(0xFFE8F2DF)) { Text("Not assessed", Modifier.padding(horizontal = 9.dp, vertical = 6.dp), fontSize = 11.sp, color = Forest, fontWeight = FontWeight.SemiBold) }; Box { Text("⋮", Modifier.clickable { menuExpanded = true }.padding(6.dp), fontSize = 22.sp); DropdownMenu(menuExpanded, { menuExpanded = false }) { DropdownMenuItem(text = { Text("Edit report details") }, onClick = { menuExpanded = false; onEdit() }); DropdownMenuItem(text = { Text("Delete report") }, onClick = { menuExpanded = false; onDelete() }) } } }
        }
    }
}

@Composable private fun ReportDocument(report: ReportRecord) {
    Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(8.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(38.dp).background(Forest, RoundedCornerShape(12.dp)), Alignment.Center) { Text("♧", color = Color.White, fontSize = 22.sp) }; Column(Modifier.padding(start = 9.dp)) { Text("OnionAI", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Forest); Text("Onion quality assessment", fontSize = 10.sp) }; Spacer(Modifier.weight(1f)); Text("🧅", fontSize = 34.sp) }
        Text("ONION QUALITY INSPECTION & GRADING ASSESSMENT REPORT", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Ink, lineHeight = 20.sp)
        Text("Report No. ${report.reportNumber}     Inspection: ${date(report.inspectionAtMillis)}     Generated: ${date(report.generatedAtMillis)}", fontSize = 10.sp)
        ReportSection("1. Inspection & Lot Details", listOf("Inspection ID" to report.inspectionId, "Lot / Batch" to report.lotId.ifBlank { "Not provided" }, "Operator" to report.operator.ifBlank { "Not recorded" }, "Policy version" to report.policyVersion))
        ReportSection("2. Sample Information", listOf("Sample size" to "Not recorded", "Photographs" to "Linked captures are available in inspection history"))
        ReportSection("3. Grading Summary", listOf("Assigned grade" to "Not assessed", "Assessment outcome" to "No grading result is stored for this inspection"))
        ReportSection("4. Quality Assessment", listOf("Visual quality parameters" to "Not assessed", "Physical measurements" to "Not recorded", "Laboratory / pesticide testing" to "Not assessed"))
        ReportSection("5. Defect Observations", listOf("Observed defects" to "Not recorded in saved inspection data"))
        ReportSection("6. Grading Decision", listOf("Decision" to "No grading decision recorded", "Basis" to "The saved inspection contains capture metadata only."))
        Text("This is an OnionAI assessment record, not an official AGMARK certificate. Applicable reference: Fruits and Vegetables Grading and Marking Rules, 2004, Schedule XIX (Onions). No equivalence to Extra Class, Class I or Class II is asserted.", fontSize = 9.sp, color = Color.DarkGray)
        HorizontalDivider()
        Text("OnionAI Assessment Report   •   Page 1 of 2", Modifier.align(Alignment.CenterHorizontally), fontSize = 9.sp, color = Color.DarkGray)
    }
}

@Composable private fun ReportPageTwo(report: ReportRecord, onHistory: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(Color.White, RoundedCornerShape(8.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text("7. Supporting Inspection Photographs", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.fillMaxWidth().background(Forest, RoundedCornerShape(4.dp)).padding(8.dp))
        Text("Images are retained with the source inspection. Open Inspection History to review the original captures.", fontSize = 12.sp, color = Forest, modifier = Modifier.clickable(onClick = onHistory))
        Text("8. Assessment Limitations & Remarks", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.fillMaxWidth().background(Forest, RoundedCornerShape(4.dp)).padding(8.dp))
        Text("Only saved inspection information is represented. No laboratory analysis, pesticide compliance assessment, internal condition test, calibrated measurement, or unsaved visual finding is claimed.", fontSize = 12.sp)
        Text("Remarks", fontWeight = FontWeight.SemiBold); Text(report.remarks.ifBlank { "No additional remarks." }, fontSize = 12.sp)
        Spacer(Modifier.height(130.dp)); HorizontalDivider(); Text("OnionAI Assessment Report   •   Page 2 of 2", Modifier.align(Alignment.CenterHorizontally), fontSize = 9.sp, color = Color.DarkGray)
    }
}

@Composable private fun ReportSection(title: String, rows: List<Pair<String, String>>) {
    Column(Modifier.fillMaxWidth()) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.fillMaxWidth().background(Forest, RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).padding(7.dp))
        rows.forEach { (key, value) -> Row(Modifier.fillMaxWidth().padding(vertical = 5.dp)) { Text(key, Modifier.weight(.9f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold); Text(value, Modifier.weight(1.5f), fontSize = 10.sp) ; HorizontalDivider() } }
    }
}

@Composable private fun EditReportDialog(report: ReportRecord, error: String?, onDismiss: () -> Unit, onSave: (ReportRecord) -> Unit) {
    var number by remember(report.id) { mutableStateOf(report.reportNumber) }; var lot by remember(report.id) { mutableStateOf(report.lotId) }; var operator by remember(report.id) { mutableStateOf(report.operator) }; var remarks by remember(report.id) { mutableStateOf(report.remarks) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Edit report details") }, text = { Column(Modifier.heightIn(max = 480.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Descriptive fields only. Inspection evidence and assessment results are unchanged.", fontSize = 12.sp)
        OutlinedTextField(number, { number = it }, label = { Text("Report number") }, singleLine = true)
        OutlinedTextField(lot, { lot = it }, label = { Text("Lot / batch") }, singleLine = true)
        OutlinedTextField(operator, { operator = it }, label = { Text("Operator") }, singleLine = true)
        OutlinedTextField(remarks, { remarks = it }, label = { Text("Remarks") }, minLines = 2)
        if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
    } }, confirmButton = { TextButton(onClick = { onSave(report.copy(reportNumber = number, lotId = lot, operator = operator, remarks = remarks)) }) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private fun date(millis: Long) = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()).format(Date(millis))

@Preview(showBackground = true)
@Composable private fun ReportDocumentPreview() { ReportDocument(ReportRecord("preview-id", "preview-inspection", "OAI-00001", 1_793_376_000_000, lotId = "Sample lot")) }
