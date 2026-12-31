package com.example.ui.components

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.DriveItemEntity
import com.example.data.local.FolderAccessMode
import com.example.data.local.FolderEntity
import com.example.ui.AddFolderDialogState
import com.example.ui.TextPromptDialogState
import com.example.util.DriveFormatters

@Composable
fun AddOrRenameFolderDialog(
    state: AddFolderDialogState,
    onUrlChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onDriveLabelChange: (String) -> Unit,
    onAccessModeChange: (String) -> Unit,
    onOauthTokenChange: (String) -> Unit,
    onAppsScriptUrlChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSubmit: () -> Unit
) {
    if (!state.isVisible) return
    val isEdit = state.editingFolder != null
    var showToken by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        title = {
            Text(
                text = if (isEdit) "Edit Folder & Drive Access" else stringResource(R.string.dialog_add_folder_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!isEdit) {
                    OutlinedTextField(
                        value = state.urlInput,
                        onValueChange = onUrlChange,
                        label = { Text("Folder or Apps Script URL") },
                        placeholder = { Text("drive.google.com/... or script.google.com/.../exec") },
                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                        isError = state.urlError != null,
                        supportingText = {
                            Text(
                                text = state.urlError ?: "Paste a Google Apps Script Web App (/exec) URL for full access with no API key, or a Drive folder link.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("folder_url_input")
                    )
                }

                OutlinedTextField(
                    value = state.nameInput,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.label_folder_name)) },
                    placeholder = { Text(stringResource(R.string.hint_folder_name)) },
                    leadingIcon = { Icon(Icons.Outlined.Folder, contentDescription = null) },
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { err ->
                        { Text(err, style = MaterialTheme.typography.bodySmall) }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_name_input")
                )

                OutlinedTextField(
                    value = state.driveLabelInput,
                    onValueChange = onDriveLabelChange,
                    label = { Text("Source Drive Label") },
                    placeholder = { Text("e.g., Personal, Work Shared, Client Drive") },
                    leadingIcon = { Icon(Icons.Outlined.Storage, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("folder_drive_label_input")
                )

                Text(
                    text = "Access Method",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.accessMode == FolderAccessMode.APPS_SCRIPT,
                        onClick = { onAccessModeChange(FolderAccessMode.APPS_SCRIPT) },
                        label = { Text("Apps Script") }
                    )
                    FilterChip(
                        selected = state.accessMode == FolderAccessMode.EDITOR_LINK,
                        onClick = { onAccessModeChange(FolderAccessMode.EDITOR_LINK) },
                        label = { Text("OAuth Edit") }
                    )
                    FilterChip(
                        selected = state.accessMode == FolderAccessMode.SHARED_DRIVE,
                        onClick = { onAccessModeChange(FolderAccessMode.SHARED_DRIVE) },
                        label = { Text("Shared Drive") }
                    )
                    FilterChip(
                        selected = state.accessMode == FolderAccessMode.READ_ONLY,
                        onClick = { onAccessModeChange(FolderAccessMode.READ_ONLY) },
                        label = { Text("Read Only") }
                    )
                }

                if (state.accessMode == FolderAccessMode.APPS_SCRIPT) {
                    OutlinedTextField(
                        value = state.appsScriptUrlInput,
                        onValueChange = onAppsScriptUrlChange,
                        label = { Text("Apps Script Web App URL") },
                        placeholder = { Text("https://script.google.com/macros/s/.../exec") },
                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                        supportingText = {
                            Text(
                                text = "Runs as your Google account—no API key or expiring OAuth token needed.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("folder_apps_script_input")
                    )
                } else if (state.accessMode != FolderAccessMode.READ_ONLY) {
                    OutlinedTextField(
                        value = state.oauthTokenInput,
                        onValueChange = onOauthTokenChange,
                        label = { Text("Drive OAuth Token (optional)") },
                        placeholder = { Text("ya29.… for this specific Drive") },
                        leadingIcon = { Icon(Icons.Outlined.Key, contentDescription = null) },
                        visualTransformation = if (showToken) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { showToken = !showToken }) {
                                Icon(
                                    imageVector = if (showToken) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = "Toggle token visibility"
                                )
                            }
                        },
                        supportingText = {
                            Text(
                                text = "Use a per-folder token when linking different Google accounts/drives. Leave empty to use the default token from Settings.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("folder_oauth_token_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onSubmit,
                enabled = !state.isSubmitting,
                modifier = Modifier.testTag("confirm_folder_button")
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(if (isEdit) R.string.action_save else R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmitting) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun TextPromptDialog(
    title: String,
    label: String,
    confirmText: String,
    state: TextPromptDialogState,
    onValueChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    if (!state.isVisible) return
    AlertDialog(
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            OutlinedTextField(
                value = state.value,
                onValueChange = onValueChange,
                label = { Text(label) },
                isError = state.error != null,
                supportingText = state.error?.let { { Text(it) } },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("text_prompt_input")
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !state.isSubmitting,
                modifier = Modifier.testTag("text_prompt_confirm")
            ) {
                if (state.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !state.isSubmitting) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun ConfirmRemoveFolderDialog(
    folder: FolderEntity?,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    if (folder == null) return
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.confirm_remove_title)) },
        text = {
            Text(
                text = "Remove \"${folder.customName}\" shortcut from DriveFolio? Nothing is deleted from Google Drive.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_remove_folder_button")
            ) {
                Text(stringResource(R.string.action_delete))
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
fun ConfirmDeleteItemDialog(
    item: DriveItemEntity?,
    onCancel: () -> Unit,
    onMoveToTrash: () -> Unit,
    onDeletePermanently: () -> Unit
) {
    if (item == null) return
    val isSample = item.isSample
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(if (isSample) "Delete sample item?" else "Delete from Google Drive?") },
        text = {
            Text(
                text = if (isSample) {
                    "\"${item.name}\" will be removed from this preview folder."
                } else {
                    "Choose whether to move \"${item.name}\" to Google Drive Trash (recoverable) or delete it permanently."
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onMoveToTrash,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                ),
                modifier = Modifier.testTag("confirm_trash_item_button")
            ) {
                Text(if (isSample) "Delete" else "Move to Trash")
            }
        },
        dismissButton = {
            Row {
                if (!isSample) {
                    TextButton(onClick = onDeletePermanently) {
                        Text("Delete Forever", color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onCancel) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}

@Composable
fun WriteAuthRequiredDialog(
    webUrl: String?,
    onDismiss: () -> Unit,
    onOpenInDrive: (String) -> Unit,
    onOpenSettings: () -> Unit
) {
    if (webUrl == null) return
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        title = { Text("OAuth Token Needed for API Writes") },
        text = {
            Text(
                text = "Google Drive API v3 blocks upload, rename, create, and delete requests that only use an API Key—even on 'Anyone with the link can edit' folders.\n\nAdd an OAuth 2.0 Bearer access token in Settings (or inside this folder's options) for direct in-app editing across different drives, or open the link directly in Google Drive.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(onClick = {
                onDismiss()
                onOpenSettings()
            }) {
                Text("Add Token")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    onDismiss()
                    onOpenInDrive(webUrl)
                }) {
                    Text("Edit in Drive")
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileMetadataSheet(
    item: DriveItemEntity?,
    sourceFolderName: String,
    sourceDriveLabel: String,
    onDismiss: () -> Unit,
    onOpenExternally: (DriveItemEntity) -> Unit,
    onDownload: (DriveItemEntity) -> Unit,
    onRename: (DriveItemEntity) -> Unit,
    onDelete: (DriveItemEntity) -> Unit,
    onCopyLink: (DriveItemEntity) -> Unit
) {
    if (item == null) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (DriveFormatters.isMedia(item.mimeType)) {
                    DriveThumbnail(
                        item = item,
                        showVideoBadge = false,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    MimeIconBadge(
                        mimeType = item.mimeType,
                        fileName = item.name,
                        size = 56.dp
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${DriveFormatters.shortMimeLabel(item.mimeType, item.name)} • $sourceDriveLabel",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    MetadataRow(label = "Source Folder", value = "$sourceFolderName ($sourceDriveLabel)")
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    MetadataRow(label = stringResource(R.string.meta_size), value = DriveFormatters.formatBytes(item.sizeBytes))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    MetadataRow(label = stringResource(R.string.meta_modified), value = DriveFormatters.formatIsoDate(item.modifiedTime))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    MetadataRow(label = stringResource(R.string.meta_type), value = item.mimeType, mono = true)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    MetadataRow(label = stringResource(R.string.meta_drive_id), value = item.itemId, mono = true)
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onOpenExternally(item) },
                    modifier = Modifier.weight(1f).testTag("sheet_open_browser_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_open))
                }
                Button(
                    onClick = { onDownload(item) },
                    modifier = Modifier.weight(1f).testTag("sheet_download_button")
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_download))
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onRename(item) },
                    modifier = Modifier.weight(1f).testTag("sheet_rename_button")
                ) {
                    Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Rename")
                }
                OutlinedButton(
                    onClick = { onDelete(item) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f).testTag("sheet_delete_button")
                ) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Delete")
                }
            }

            if (!item.webViewLink.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = { onCopyLink(item) },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.action_copy_link))
                }
            }
        }
    }
}

@Composable
private fun MetadataRow(
    label: String,
    value: String,
    mono: Boolean = false
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
