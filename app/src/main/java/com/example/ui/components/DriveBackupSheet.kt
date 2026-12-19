package com.example.ui.components

import android.app.Activity
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.DriveAuthResolution
import com.example.auth.authorizeGoogleDrive
import com.example.data.DriveBackupFileInfo
import com.example.data.GoogleDriveBackupService
import com.example.viewmodel.DriveBackupUiState
import com.google.android.gms.auth.api.identity.Identity
import kotlinx.coroutines.launch

private enum class PendingDriveAction {
    CHECK,
    EXPORT,
    IMPORT
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DriveBackupSheet(
    userEmail: String?,
    recipeCount: Int,
    isOnline: Boolean,
    backupState: DriveBackupUiState,
    backupInfo: DriveBackupFileInfo?,
    onDismiss: () -> Unit,
    onRefreshDriveInfo: (accessToken: String) -> Unit,
    onExportToDrive: (accessToken: String) -> Unit,
    onImportFromDrive: (accessToken: String, skipDuplicates: Boolean) -> Unit,
    onDriveAuthError: (String) -> Unit,
    onExportToUri: (Uri) -> Unit,
    onImportFromUri: (Uri, Boolean) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var skipDuplicates by remember { mutableStateOf(true) }
    var pendingAction by remember { mutableStateOf<PendingDriveAction?>(null) }
    var authorizing by remember { mutableStateOf(false) }

    val isLoading = authorizing || backupState is DriveBackupUiState.Loading

    fun executeDriveAction(action: PendingDriveAction, accessToken: String) {
        when (action) {
            PendingDriveAction.CHECK -> onRefreshDriveInfo(accessToken)
            PendingDriveAction.EXPORT -> onExportToDrive(accessToken)
            PendingDriveAction.IMPORT -> onImportFromDrive(accessToken, skipDuplicates)
        }
    }

    val consentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { activityResult ->
        val action = pendingAction
        pendingAction = null
        authorizing = false
        if (activityResult.resultCode == Activity.RESULT_OK && activityResult.data != null) {
            try {
                val authResult = Identity.getAuthorizationClient(context)
                    .getAuthorizationResultFromIntent(activityResult.data!!)
                val token = authResult.accessToken
                if (!token.isNullOrBlank() && action != null) {
                    executeDriveAction(action, token)
                } else {
                    onDriveAuthError("Google Drive authorization returned no access token.")
                }
            } catch (e: Exception) {
                onDriveAuthError(e.localizedMessage ?: "Failed to complete Google Drive authorization.")
            }
        } else {
            onDriveAuthError("Google Drive access permission was cancelled.")
        }
    }

    fun startDriveFlow(action: PendingDriveAction) {
        if (isLoading) return
        scope.launch {
            authorizing = true
            when (val resolution = authorizeGoogleDrive(context, GoogleDriveBackupService.DRIVE_FILE_SCOPE)) {
                is DriveAuthResolution.Authorized -> {
                    authorizing = false
                    executeDriveAction(action, resolution.accessToken)
                }
                is DriveAuthResolution.NeedsConsent -> {
                    pendingAction = action
                    consentLauncher.launch(
                        IntentSenderRequest.Builder(resolution.intentSender).build()
                    )
                }
                is DriveAuthResolution.Error -> {
                    authorizing = false
                    onDriveAuthError(resolution.message)
                }
            }
        }
    }

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportToUri(uri)
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFromUri(uri, skipDuplicates)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Backup & Restore",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Save your recipe box to Google Drive before uninstalling or switching devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Account & Drive Backup Status Card
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = userEmail ?: "Signed-in Google Account",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$recipeCount recipe card(s) in current library",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        IconButton(
                            onClick = { startDriveFlow(PendingDriveAction.CHECK) },
                            enabled = isOnline && !isLoading,
                            modifier = Modifier.testTag("drive_refresh_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Check Google Drive backup"
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    if (backupInfo != null) {
                        val sizeText = Formatter.formatShortFileSize(context, backupInfo.sizeBytes)
                        val modifiedLabel = formatIsoTimestamp(backupInfo.modifiedTime)
                        Text(
                            text = "Drive backup: ${backupInfo.name} ($sizeText)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        if (modifiedLabel.isNotBlank()) {
                            Text(
                                text = "Last updated: $modifiedLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Text(
                            text = "Backup file: ${GoogleDriveBackupService.BACKUP_FILE_NAME} (tap refresh to check Drive)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!isOnline) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "You are offline. Google Drive backup requires an internet connection, or you can export/import a local JSON file below.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Duplicate Handling Toggle
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Skip duplicate recipes on import",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Skips cards that already match by title and source URL.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = skipDuplicates,
                        onCheckedChange = { skipDuplicates = it },
                        enabled = !isLoading,
                        modifier = Modifier.testTag("skip_duplicates_switch")
                    )
                }
            }

            // Status Banner (Loading / Success / Error)
            if (authorizing) {
                StatusBannerCard(
                    isLoading = true,
                    isError = false,
                    message = "Authorizing Google Drive access..."
                )
            } else {
                when (backupState) {
                    is DriveBackupUiState.Idle -> Unit
                    is DriveBackupUiState.Loading -> {
                        StatusBannerCard(
                            isLoading = true,
                            isError = false,
                            message = backupState.message
                        )
                    }
                    is DriveBackupUiState.Success -> {
                        StatusBannerCard(
                            isLoading = false,
                            isError = false,
                            message = backupState.message
                        )
                    }
                    is DriveBackupUiState.Error -> {
                        StatusBannerCard(
                            isLoading = false,
                            isError = true,
                            message = backupState.message
                        )
                    }
                }
            }

            // Google Drive Actions
            Text(
                text = "Google Drive",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = { startDriveFlow(PendingDriveAction.EXPORT) },
                enabled = isOnline && !isLoading && recipeCount > 0,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("drive_export_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (recipeCount == 0) "No Recipes to Export"
                    else "Export $recipeCount Recipe(s) to Google Drive"
                )
            }

            OutlinedButton(
                onClick = { startDriveFlow(PendingDriveAction.IMPORT) },
                enabled = isOnline && !isLoading,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("drive_import_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Import from Google Drive")
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                modifier = Modifier.padding(vertical = 2.dp)
            )

            // Local Device JSON File Actions
            Text(
                text = "Device JSON File",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { createDocumentLauncher.launch(GoogleDriveBackupService.BACKUP_FILE_NAME) },
                    enabled = !isLoading && recipeCount > 0,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("file_export_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SaveAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export JSON")
                }

                OutlinedButton(
                    onClick = {
                        openDocumentLauncher.launch(
                            arrayOf("application/json", "text/plain", "*/*")
                        )
                    },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("file_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Import JSON")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatusBannerCard(
    isLoading: Boolean,
    isError: Boolean,
    message: String
) {
    val containerColor = when {
        isError -> MaterialTheme.colorScheme.errorContainer
        isLoading -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val contentColor = when {
        isError -> MaterialTheme.colorScheme.onErrorContainer
        isLoading -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        color = containerColor,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isError) "drive_backup_error" else "drive_backup_status")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = contentColor,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor
            )
        }
    }
}

private fun formatIsoTimestamp(iso: String): String {
    if (iso.isBlank()) return ""
    return iso.substringBefore(".").replace("T", " ") + if (iso.endsWith("Z")) " UTC" else ""
}
