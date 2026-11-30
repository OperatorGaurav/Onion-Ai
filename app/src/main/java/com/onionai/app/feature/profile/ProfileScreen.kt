package com.onionai.app.feature.profile

import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onionai.app.feature.home.HomeBottomNavigation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun ProfileScreen(
    onHome: () -> Unit,
    onReports: () -> Unit,
    onGuide: () -> Unit,
    onSettings: () -> Unit
) {
    val context = LocalContext.current
    val preferences = remember(context) { ProfilePreferences(context) }
    val profile by preferences.values.collectAsState(initial = ProfileValues())
    val scope = rememberCoroutineScope()
    var editing by remember { mutableStateOf(false) }
    var photoRevision by remember { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    val destination = File(context.filesDir, "profile_photo")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        destination.outputStream().use(input::copyTo)
                    } ?: error("Unable to open selected image")
                    destination.name
                }.getOrNull()
            }
            if (saved != null) {
                preferences.savePhoto(saved)
                photoRevision++
            }
        }
    }
    val photo = remember(profile.photoFile, photoRevision) {
        profile.photoFile.takeIf(String::isNotBlank)?.let { BitmapFactory.decodeFile(File(context.filesDir, it).absolutePath) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            HomeBottomNavigation("", onHome, onReports, onGuide, onSettings)
        }
    ) { insets ->
        Column(
            Modifier.fillMaxSize().padding(insets).verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).padding(top = 18.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp)
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Profile", modifier = Modifier.align(Alignment.Start), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(22.dp))
                Box(contentAlignment = Alignment.BottomEnd) {
                    Surface(
                        modifier = Modifier.size(118.dp), shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = androidx.compose.foundation.BorderStroke(3.dp, MaterialTheme.colorScheme.surface)
                    ) {
                        if (photo != null) Image(photo!!.asImageBitmap(), contentDescription = "Profile photo", modifier = Modifier.fillMaxSize().clip(CircleShape), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                        else Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(66.dp), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    FilledIconButton(
                        onClick = { picker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.size(38.dp).testTag("profile_pick_photo"),
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) { Icon(Icons.Filled.Edit, contentDescription = "Change profile photo", modifier = Modifier.size(19.dp)) }
                }
                Spacer(Modifier.height(15.dp))
                Text(profile.fullName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Spacer(Modifier.height(4.dp))
                Text(profile.role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(14.dp))
                OutlinedButton(onClick = { editing = true }, shape = RoundedCornerShape(24.dp), modifier = Modifier.testTag("profile_edit")) {
                    Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("Edit profile")
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(Modifier.padding(horizontal = 19.dp, vertical = 17.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Personal information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(Modifier.height(8.dp))
                    ProfileInfoRow("Full name", profile.fullName)
                    ProfileInfoRow("Role / Occupation", profile.role)
                    ProfileInfoRow("Organization", profile.organization.ifBlank { "Not added" })
                    ProfileInfoRow("Location", profile.location.ifBlank { "Not added" }, last = true)
                }
            }
        }
    }

    if (editing) ProfileEditDialog(profile, onDismiss = { editing = false }) { updated ->
        scope.launch { preferences.save(updated) }
        editing = false
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String, last: Boolean = false) {
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = if (last) 0.dp else 12.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(3.dp))
        Text(value, style = MaterialTheme.typography.bodyLarge, color = if (value == "Not added") MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        if (!last) { Spacer(Modifier.height(12.dp)); HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .6f)) }
    }
}

@Composable
private fun ProfileEditDialog(profile: ProfileValues, onDismiss: () -> Unit, onSave: (ProfileValues) -> Unit) {
    var name by remember(profile) { mutableStateOf(profile.fullName) }
    var role by remember(profile) { mutableStateOf(profile.role) }
    var organization by remember(profile) { mutableStateOf(profile.organization) }
    var location by remember(profile) { mutableStateOf(profile.location) }
    var showNameError by remember { mutableStateOf(false) }
    var showRoleError by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit profile", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth().heightIn(max = 500.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                OutlinedTextField(name, { name = it; showNameError = false }, label = { Text("Full name") }, singleLine = true, isError = showNameError, supportingText = { if (showNameError) Text("Full name is required") }, modifier = Modifier.fillMaxWidth().testTag("profile_name"))
                OutlinedTextField(role, { role = it; showRoleError = false }, label = { Text("Role / Occupation") }, singleLine = true, isError = showRoleError, supportingText = { if (showRoleError) Text("Role is required") }, modifier = Modifier.fillMaxWidth().testTag("profile_role"))
                OutlinedTextField(organization, { organization = it }, label = { Text("Organization (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("profile_organization"))
                OutlinedTextField(location, { location = it }, label = { Text("Location (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("profile_location"))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                showNameError = name.isBlank()
                showRoleError = role.isBlank()
                if (!showNameError && !showRoleError) onSave(ProfileValues(name.trim(), role.trim(), organization.trim(), location.trim(), profile.photoFile))
            }, modifier = Modifier.testTag("profile_save")) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        shape = RoundedCornerShape(26.dp)
    )
}
