package com.example.ui.components

import android.content.ActivityNotFoundException
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToDrive
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.SaveAlt
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.RecipeBackupSerializer
import com.example.util.BackupShareHelper
import com.example.viewmodel.BackupUiState
import java.io.File

@Composable
fun BackupRestoreContent(
    recipeCount: Int,
    backupState: BackupUiState,
    onPrepareShareFile: (onReady: (File) -> Unit) -> Unit,
    onBackupError: (String) -> Unit,
    onExportToUri: (Uri) -> Unit,
    onImportFromUri: (Uri, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var skipDuplicates by remember { mutableStateOf(true) }
    val isDriveInstalled = remember(context) { BackupShareHelper.isGoogleDriveInstalled(context) }
    val isLoading = backupState is BackupUiState.Loading

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(RecipeBackupSerializer.BACKUP_MIME_TYPE)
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

    fun launchSaveToGoogleDrive() {
        onPrepareShareFile { file ->
            try {
                val driveIntent = BackupShareHelper.buildSaveToDriveIntent(context, file)
                    ?: BackupShareHelper.buildShareChooserIntent(context, file)
                context.startActivity(driveIntent)
            } catch (_: ActivityNotFoundException) {
                try {
                    context.startActivity(BackupShareHelper.buildShareChooserIntent(context, file))
                } catch (e: Exception) {
                    onBackupError(e.localizedMessage ?: "Could not open Google Drive or Share menu.")
                }
            } catch (e: Exception) {
                onBackupError(e.localizedMessage ?: "Could not open Google Drive.")
            }
        }
    }

    fun launchShareBackup() {
        onPrepareShareFile { file ->
            try {
                context.startActivity(BackupShareHelper.buildShareChooserIntent(context, file))
            } catch (e: Exception) {
                onBackupError(e.localizedMessage ?: "Could not open share menu.")
            }
        }
    }

    fun launchCreateBackupDocument() {
        try {
            createDocumentLauncher.launch(RecipeBackupSerializer.BACKUP_FILE_NAME)
        } catch (_: ActivityNotFoundException) {
            onBackupError("No file picker was found on this device. Try Share Backup instead.")
        } catch (e: Exception) {
            onBackupError(e.localizedMessage ?: "Could not open the file picker.")
        }
    }

    fun launchOpenBackupDocument() {
        try {
            openDocumentLauncher.launch(
                arrayOf(RecipeBackupSerializer.BACKUP_MIME_TYPE, "text/plain", "*/*")
            )
        } catch (_: ActivityNotFoundException) {
            onBackupError("No file picker was found on this device.")
        } catch (e: Exception) {
            onBackupError(e.localizedMessage ?: "Could not open the file picker.")
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Save your recipes to Google Drive, your device, or share a backup file — or restore from a saved copy. No sign-in required.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Local Library Summary Card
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDriveInstalled) {
                            Icons.Rounded.AddToDrive
                        } else {
                            Icons.Rounded.PhoneAndroid
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "$recipeCount recipe card(s) on this device",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isDriveInstalled) {
                                "Google Drive app detected — ready to save backups directly."
                            } else {
                                "Install Google Drive to save directly, or use Save to File / Share."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Text(
                    text = "Backup file: ${RecipeBackupSerializer.BACKUP_FILE_NAME}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Status Banner (Loading / Success / Error)
        when (backupState) {
            is BackupUiState.Idle -> Unit
            is BackupUiState.Loading -> {
                StatusBannerCard(
                    isLoading = true,
                    isError = false,
                    message = backupState.message
                )
            }
            is BackupUiState.Success -> {
                StatusBannerCard(
                    isLoading = false,
                    isError = false,
                    message = backupState.message
                )
            }
            is BackupUiState.Error -> {
                StatusBannerCard(
                    isLoading = false,
                    isError = true,
                    message = backupState.message
                )
            }
        }

        // Backup Section
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Backup Recipes",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (isDriveInstalled) {
                    Button(
                        onClick = { launchSaveToGoogleDrive() },
                        enabled = !isLoading && recipeCount > 0,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("save_to_drive_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddToDrive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (recipeCount == 0) "No Recipes to Export"
                            else "Save to Google Drive"
                        )
                    }

                    OutlinedButton(
                        onClick = { launchCreateBackupDocument() },
                        enabled = !isLoading && recipeCount > 0,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("file_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save to Drive / File")
                    }
                } else {
                    Button(
                        onClick = { launchCreateBackupDocument() },
                        enabled = !isLoading && recipeCount > 0,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("file_export_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SaveAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (recipeCount == 0) "No Recipes to Export"
                            else "Save to Drive / File"
                        )
                    }
                }

                OutlinedButton(
                    onClick = { launchShareBackup() },
                    enabled = !isLoading && recipeCount > 0,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("share_backup_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Backup")
                }
            }
        }

        // Restore Section
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = MaterialTheme.shapes.large,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Restore Recipes",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    ) {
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

                Button(
                    onClick = { launchOpenBackupDocument() },
                    enabled = !isLoading,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("file_import_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FileOpen,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Restore from Drive / File")
                }
            }
        }

        Text(
            text = "Tip: In the file picker, open the top-left menu (☰) to choose Google Drive folders when saving or restoring.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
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
            .testTag(if (isError) "backup_error" else "backup_status")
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
