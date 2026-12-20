package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.auth.PasswordStrengthBar
import com.example.auth.authFieldColors
import com.example.data.UserProfile
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraOrchid
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraSurfaceElevated
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraViolet
import com.example.ui.theme.VeloraVoid
import com.example.ui.theme.VeloraWin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

private fun saveResizedAvatarToAppStorage(context: Context, uri: Uri, userId: String): String? {
    return try {
        val safeUid = userId.replace(Regex("[^a-zA-Z0-9_]"), "_").take(32)
        val avatarsDir = File(context.filesDir, "avatars").apply { mkdirs() }
        // Clean older local avatar files for this user
        avatarsDir.listFiles()?.filter { it.name.startsWith("avatar_${safeUid}_") }?.forEach { it.delete() }

        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return null

        val maxDim = 256
        val ratio = minOf(maxDim.toFloat() / decoded.width, maxDim.toFloat() / decoded.height, 1f)
        val targetW = (decoded.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * ratio).toInt().coerceAtLeast(1)
        val scaled = if (ratio < 1f) Bitmap.createScaledBitmap(decoded, targetW, targetH, true) else decoded

        val destFile = File(avatarsDir, "avatar_${safeUid}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(destFile).use { out ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, out)
        }
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        destFile.absolutePath
    } catch (_: Exception) {
        null
    }
}

@Composable
fun EditProfileDialog(
    profile: UserProfile,
    onSaveName: (String) -> Unit,
    onOpenAvatarEditor: () -> Unit,
    onDismiss: () -> Unit
) {
    var draftName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var nameError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloraSurface,
        title = { Text("Edit Profile", color = VeloraTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = {
                        if (it.length <= 40) {
                            draftName = it
                            nameError = null
                        }
                    },
                    label = { Text("Username / Display Name", color = VeloraTextSecondary) },
                    isError = nameError != null,
                    supportingText = nameError?.let { msg -> { Text(msg, color = VeloraLoss) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("edit_display_name_input")
                )
                if (profile.email.isNotBlank()) {
                    Text(
                        text = "Email: ${profile.email}",
                        style = MaterialTheme.typography.bodySmall,
                        color = VeloraTextMuted
                    )
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenAvatarEditor()
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().testTag("edit_profile_open_avatar_button")
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = VeloraOrchid, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Update Profile Picture", color = VeloraLavender)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cleaned = draftName.trim()
                    if (cleaned.length < 2) {
                        nameError = "Username must be at least 2 characters."
                    } else {
                        onSaveName(cleaned)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_profile_name_button")
            ) {
                Icon(Icons.Rounded.Check, null, tint = VeloraWin, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save", color = VeloraWin, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = VeloraTextSecondary)
            }
        }
    )
}

@Composable
fun UpdateAvatarDialog(
    profile: UserProfile,
    localAvatarPath: String,
    onSaveLocalAvatar: (String) -> Unit,
    onSaveRemotePhotoUrl: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var urlInput by remember(profile.photoUrl) { mutableStateOf(profile.photoUrl) }
    var urlError by remember { mutableStateOf<String?>(null) }
    var isSavingLocal by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingLocal = true
            scope.launch {
                val savedPath = withContext(Dispatchers.IO) {
                    saveResizedAvatarToAppStorage(context, uri, profile.userId)
                }
                isSavingLocal = false
                if (savedPath != null) {
                    onSaveLocalAvatar(savedPath)
                    onDismiss()
                } else {
                    urlError = "Could not load selected image."
                }
            }
        }
    }

    val previewModel: Any? = remember(localAvatarPath, profile.photoUrl) {
        when {
            localAvatarPath.isNotBlank() && File(localAvatarPath).exists() -> File(localAvatarPath)
            profile.photoUrl.isNotBlank() -> profile.photoUrl
            else -> null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloraSurface,
        title = { Text("Update Profile Picture", color = VeloraTextPrimary) },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (previewModel != null) {
                    AsyncImage(
                        model = previewModel,
                        contentDescription = "Avatar preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(VeloraSurfaceElevated)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(VeloraViolet),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = profile.displayName.firstOrNull()?.uppercase() ?: "V",
                            style = MaterialTheme.typography.headlineMedium,
                            color = VeloraTextPrimary
                        )
                    }
                }

                Button(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    enabled = !isSavingLocal,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VeloraViolet, contentColor = VeloraTextPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_avatar_photo_button")
                ) {
                    if (isSavingLocal) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = VeloraTextPrimary, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Rounded.PhotoCamera, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Choose Photo (This Device)")
                    }
                }

                Text(
                    text = "Device photo is saved privately on-device using the zero-permission Android Photo Picker.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloraTextMuted
                )

                HorizontalDivider(color = VeloraBorder.copy(alpha = 0.6f))

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = {
                        if (it.length <= 500) {
                            urlInput = it
                            urlError = null
                        }
                    },
                    label = { Text("Or HTTPS Image URL (Synced)", color = VeloraTextSecondary) },
                    placeholder = { Text("https://example.com/avatar.png", color = VeloraTextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Link, null, tint = VeloraLavender) },
                    isError = urlError != null,
                    supportingText = urlError?.let { msg -> { Text(msg, color = VeloraLoss) } },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("avatar_url_input")
                )

                if (localAvatarPath.isNotBlank() || profile.photoUrl.isNotBlank()) {
                    TextButton(
                        onClick = {
                            onSaveLocalAvatar("")
                            onSaveRemotePhotoUrl("")
                            onDismiss()
                        },
                        modifier = Modifier.testTag("reset_avatar_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, null, tint = VeloraLoss, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reset to Default Avatar", color = VeloraLoss)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val clean = urlInput.trim()
                    if (clean.isNotEmpty() && !clean.startsWith("https://", ignoreCase = true)) {
                        urlError = "Image URL must start with https://"
                    } else {
                        if (clean.isNotEmpty()) {
                            onSaveLocalAvatar("")
                            onSaveRemotePhotoUrl(clean)
                        }
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("save_avatar_url_button")
            ) {
                Text("Save URL", color = VeloraWin, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = VeloraTextSecondary)
            }
        }
    )
}

@Composable
fun ChangePasswordDialog(
    email: String,
    hasPasswordProvider: Boolean,
    onChangePassword: (current: String, next: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onSendResetEmail: (email: String, onDone: (Result<Unit>) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }
    var showCurrent by remember { mutableStateOf(false) }
    var showNew by remember { mutableStateOf(false) }
    var isWorking by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloraSurface,
        icon = { Icon(Icons.Rounded.Security, null, tint = VeloraOrchid) },
        title = { Text("Change Password", color = VeloraTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (!hasPasswordProvider) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = VeloraSurfaceElevated,
                        border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "This account is signed in with Google. Your password is protected directly in your Google Account settings — VELORA never stores passwords.",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloraTextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    if (email.isNotBlank()) {
                        OutlinedButton(
                            enabled = !isWorking,
                            onClick = {
                                isWorking = true
                                message = null
                                onSendResetEmail(email) { res ->
                                    isWorking = false
                                    res.onSuccess {
                                        isSuccess = true
                                        message = "Password reset link sent to $email."
                                    }.onFailure { err ->
                                        isSuccess = false
                                        message = err.localizedMessage ?: "Reset email unavailable until Email/Password Auth is enabled."
                                    }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, VeloraOrchid.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth().testTag("change_pwd_send_reset_button")
                        ) {
                            if (isWorking) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = VeloraOrchid, strokeWidth = 2.dp)
                            } else {
                                Text("Send Password Reset Email", color = VeloraOrchid)
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = currentPwd,
                        onValueChange = { if (it.length <= 128) currentPwd = it },
                        label = { Text("Current Password", color = VeloraTextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = VeloraLavender) },
                        trailingIcon = {
                            IconButton(onClick = { showCurrent = !showCurrent }) {
                                Icon(
                                    if (showCurrent) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showCurrent) "Hide password" else "Show password",
                                    tint = VeloraTextSecondary
                                )
                            }
                        },
                        visualTransformation = if (showCurrent) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("current_password_input")
                    )

                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { if (it.length <= 128) newPwd = it },
                        label = { Text("New Password", color = VeloraTextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = VeloraLavender) },
                        trailingIcon = {
                            IconButton(onClick = { showNew = !showNew }) {
                                Icon(
                                    if (showNew) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (showNew) "Hide password" else "Show password",
                                    tint = VeloraTextSecondary
                                )
                            }
                        },
                        visualTransformation = if (showNew) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("new_password_input")
                    )

                    PasswordStrengthBar(newPwd)

                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { if (it.length <= 128) confirmPwd = it },
                        label = { Text("Confirm New Password", color = VeloraTextSecondary) },
                        leadingIcon = { Icon(Icons.Rounded.Lock, null, tint = VeloraLavender) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("confirm_new_password_input")
                    )
                }

                if (message != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSuccess) VeloraWin.copy(alpha = 0.14f) else VeloraLoss.copy(alpha = 0.14f),
                        border = BorderStroke(
                            1.dp,
                            if (isSuccess) VeloraWin.copy(alpha = 0.5f) else VeloraLoss.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = message ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloraTextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            if (hasPasswordProvider) {
                TextButton(
                    enabled = !isWorking,
                    onClick = {
                        when {
                            currentPwd.isBlank() -> {
                                isSuccess = false
                                message = "Enter your current password."
                            }
                            newPwd.length < 8 -> {
                                isSuccess = false
                                message = "New password must be at least 8 characters."
                            }
                            newPwd != confirmPwd -> {
                                isSuccess = false
                                message = "New passwords do not match."
                            }
                            else -> {
                                isWorking = true
                                message = null
                                onChangePassword(currentPwd, newPwd) { res ->
                                    isWorking = false
                                    res.onSuccess {
                                        isSuccess = true
                                        message = "Password updated successfully!"
                                        currentPwd = ""
                                        newPwd = ""
                                        confirmPwd = ""
                                    }.onFailure { err ->
                                        isSuccess = false
                                        message = err.localizedMessage ?: "Failed to update password."
                                    }
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("submit_change_password_button")
                ) {
                    if (isWorking) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), color = VeloraWin, strokeWidth = 2.dp)
                    } else {
                        Text("Update Password", color = VeloraWin, fontWeight = FontWeight.Bold)
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (hasPasswordProvider && !isSuccess) "Cancel" else "Close", color = VeloraTextSecondary)
            }
        }
    )
}
