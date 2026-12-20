package com.example.auth

import android.util.Patterns
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraGold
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
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

fun isValidEmailFormat(email: String): Boolean =
    email.trim().isNotEmpty() && Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches()

fun passwordStrengthScore(password: String): Int {
    var score = 0
    if (password.length >= 8) score++
    if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
    if (password.any { it.isDigit() }) score++
    if (password.any { !it.isLetterOrDigit() }) score++
    return score
}

@Composable
fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = VeloraSurfaceElevated,
    unfocusedContainerColor = VeloraSurfaceElevated,
    focusedBorderColor = VeloraPurple,
    unfocusedBorderColor = VeloraBorder,
    errorBorderColor = VeloraLoss,
    focusedTextColor = VeloraTextPrimary,
    unfocusedTextColor = VeloraTextPrimary,
    cursorColor = VeloraOrchid
)

@Composable
fun PasswordStrengthBar(password: String) {
    val score = passwordStrengthScore(password)
    val label = when (score) {
        0, 1 -> "Weak"
        2 -> "Fair"
        3 -> "Strong"
        else -> "Very Strong"
    }
    val color = when (score) {
        0, 1 -> VeloraLoss
        2 -> VeloraGold
        3 -> VeloraOrchid
        else -> VeloraWin
    }
    AnimatedVisibility(visible = password.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(4) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (idx < score) color else VeloraBorder)
                    )
                }
            }
            Text(
                text = "Password strength: $label",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                color = color
            )
        }
    }
}

@Composable
fun LoginFormSection(
    email: String,
    password: String,
    rememberMe: Boolean,
    isLoading: Boolean,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onRememberMeChange: (Boolean) -> Unit,
    onForgotPasswordClick: () -> Unit,
    onSubmitEmailLogin: () -> Unit
) {
    var showPassword by remember { mutableStateOf(false) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = email,
            onValueChange = {
                if (it.length <= 120) {
                    onEmailChange(it)
                    emailError = null
                }
            },
            label = { Text("Email Address", color = VeloraTextSecondary) },
            placeholder = { Text("player@domain.com", color = VeloraTextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = VeloraLavender) },
            isError = emailError != null,
            supportingText = emailError?.let { msg -> { Text(msg, color = VeloraLoss) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("login_email_input")
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                if (it.length <= 128) {
                    onPasswordChange(it)
                    passwordError = null
                }
            },
            label = { Text("Password", color = VeloraTextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraLavender) },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = VeloraTextSecondary
                    )
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            isError = passwordError != null,
            supportingText = passwordError?.let { msg -> { Text(msg, color = VeloraLoss) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("login_password_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onRememberMeChange(!rememberMe) }
                    .padding(end = 6.dp)
            ) {
                Checkbox(
                    checked = rememberMe,
                    onCheckedChange = onRememberMeChange,
                    colors = CheckboxDefaults.colors(
                        checkedColor = VeloraPurple,
                        uncheckedColor = VeloraTextMuted,
                        checkmarkColor = VeloraVoid
                    ),
                    modifier = Modifier.testTag("remember_me_checkbox")
                )
                Text("Remember email", style = MaterialTheme.typography.bodySmall, color = VeloraTextSecondary)
            }

            TextButton(
                onClick = onForgotPasswordClick,
                modifier = Modifier.testTag("forgot_password_button")
            ) {
                Text(
                    "Forgot password?",
                    style = MaterialTheme.typography.labelMedium,
                    color = VeloraOrchid
                )
            }
        }

        Button(
            onClick = {
                val eErr = if (!isValidEmailFormat(email)) "Enter a valid email address." else null
                val pErr = if (password.length < 6) "Password must be at least 6 characters." else null
                emailError = eErr
                passwordError = pErr
                if (eErr == null && pErr == null) {
                    onSubmitEmailLogin()
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VeloraViolet,
                contentColor = VeloraTextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("email_login_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = VeloraTextPrimary, strokeWidth = 2.dp)
            } else {
                Text("Sign In with Email", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun SignupFormSection(
    isLoading: Boolean,
    onSubmitEmailSignup: (username: String, email: String) -> Unit
) {
    var username by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var acceptedTerms by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }

    var usernameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmError by remember { mutableStateOf<String?>(null) }
    var termsError by remember { mutableStateOf<String?>(null) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = username,
            onValueChange = {
                if (it.length <= 40) {
                    username = it
                    usernameError = null
                }
            },
            label = { Text("Username", color = VeloraTextSecondary) },
            placeholder = { Text("CrownPlayer", color = VeloraTextMuted) },
            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = VeloraLavender) },
            isError = usernameError != null,
            supportingText = usernameError?.let { msg -> { Text(msg, color = VeloraLoss) } },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("signup_username_input")
        )

        OutlinedTextField(
            value = email,
            onValueChange = {
                if (it.length <= 120) {
                    email = it
                    emailError = null
                }
            },
            label = { Text("Email Address", color = VeloraTextSecondary) },
            placeholder = { Text("you@domain.com", color = VeloraTextMuted) },
            leadingIcon = { Icon(Icons.Rounded.AlternateEmail, contentDescription = null, tint = VeloraLavender) },
            isError = emailError != null,
            supportingText = emailError?.let { msg -> { Text(msg, color = VeloraLoss) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("signup_email_input")
        )

        OutlinedTextField(
            value = password,
            onValueChange = {
                if (it.length <= 128) {
                    password = it
                    passwordError = null
                }
            },
            label = { Text("Password", color = VeloraTextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraLavender) },
            trailingIcon = {
                IconButton(onClick = { showPassword = !showPassword }) {
                    Icon(
                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showPassword) "Hide password" else "Show password",
                        tint = VeloraTextSecondary
                    )
                }
            },
            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
            isError = passwordError != null,
            supportingText = passwordError?.let { msg -> { Text(msg, color = VeloraLoss) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("signup_password_input")
        )

        PasswordStrengthBar(password)

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
                if (it.length <= 128) {
                    confirmPassword = it
                    confirmError = null
                }
            },
            label = { Text("Confirm Password", color = VeloraTextSecondary) },
            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = VeloraLavender) },
            trailingIcon = {
                IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                    Icon(
                        imageVector = if (showConfirmPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (showConfirmPassword) "Hide confirm password" else "Show confirm password",
                        tint = VeloraTextSecondary
                    )
                }
            },
            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
            isError = confirmError != null,
            supportingText = confirmError?.let { msg -> { Text(msg, color = VeloraLoss) } },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            shape = RoundedCornerShape(14.dp),
            colors = authFieldColors(),
            modifier = Modifier.fillMaxWidth().testTag("signup_confirm_password_input")
        )

        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Checkbox(
                    checked = acceptedTerms,
                    onCheckedChange = {
                        acceptedTerms = it
                        termsError = null
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = VeloraPurple,
                        uncheckedColor = VeloraTextMuted,
                        checkmarkColor = VeloraVoid
                    ),
                    modifier = Modifier.testTag("signup_terms_checkbox")
                )
                Text(
                    text = "I accept the ",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloraTextSecondary
                )
                Text(
                    text = "Terms & Free-Play Policy",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                    color = VeloraOrchid,
                    modifier = Modifier.clickable { showTermsDialog = true }
                )
            }
            if (termsError != null) {
                Text(
                    text = termsError ?: "",
                    style = MaterialTheme.typography.labelSmall,
                    color = VeloraLoss,
                    modifier = Modifier.padding(start = 14.dp)
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        Button(
            onClick = {
                val uErr = if (username.trim().length < 2) "Username must be at least 2 characters." else null
                val eErr = if (!isValidEmailFormat(email)) "Enter a valid email address." else null
                val pErr = if (password.length < 8) "Password must be at least 8 characters." else null
                val cErr = if (confirmPassword != password) "Passwords do not match." else null
                val tErr = if (!acceptedTerms) "Please accept the Terms & Free-Play Policy." else null
                usernameError = uErr
                emailError = eErr
                passwordError = pErr
                confirmError = cErr
                termsError = tErr
                if (uErr == null && eErr == null && pErr == null && cErr == null && tErr == null) {
                    onSubmitEmailSignup(username.trim(), email.trim())
                }
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = VeloraViolet,
                contentColor = VeloraTextPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("email_signup_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = VeloraTextPrimary, strokeWidth = 2.dp)
            } else {
                Text("Create Account", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            containerColor = VeloraSurface,
            title = { Text("Terms & Free-Play Policy", color = VeloraTextPrimary) },
            text = {
                Text(
                    "VELORA is a strictly free-to-play entertainment arcade. Virtual tokens have zero real-money value and cannot be bought, wagered, or redeemed. Accounts are protected by Firebase Authentication and strict per-user Firestore Security Rules. We never store plain-text passwords.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = VeloraTextSecondary
                )
            },
            confirmButton = {
                TextButton(onClick = { showTermsDialog = false }) {
                    Text("Got It", color = VeloraLavender)
                }
            }
        )
    }
}

@Composable
fun ForgotPasswordDialog(
    initialEmail: String,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var email by remember { mutableStateOf(initialEmail) }
    var isSending by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isSuccess by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = VeloraSurface,
        icon = {
            Icon(
                imageVector = if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.LockReset,
                contentDescription = null,
                tint = if (isSuccess) VeloraWin else VeloraOrchid
            )
        },
        title = { Text("Reset Password", color = VeloraTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter your account email and Firebase Auth will send a password reset link if Email/Password sign-in is enabled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = VeloraTextSecondary
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        if (it.length <= 120) {
                            email = it
                            statusMessage = null
                        }
                    },
                    label = { Text("Email Address", color = VeloraTextSecondary) },
                    leadingIcon = { Icon(Icons.Rounded.Email, null, tint = VeloraLavender) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = RoundedCornerShape(14.dp),
                    colors = authFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("forgot_password_email_input")
                )
                if (statusMessage != null) {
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
                            text = statusMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = VeloraTextPrimary,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSending,
                onClick = {
                    val clean = email.trim()
                    if (!isValidEmailFormat(clean)) {
                        isSuccess = false
                        statusMessage = "Please enter a valid email address."
                        return@TextButton
                    }
                    isSending = true
                    statusMessage = null
                    scope.launch {
                        try {
                            Firebase.auth.sendPasswordResetEmail(clean).await()
                            isSuccess = true
                            statusMessage = "Reset email sent! Check your inbox and spam folder."
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            isSuccess = false
                            statusMessage = e.localizedMessage
                                ?: "Unable to send reset email. Ensure Email/Password Auth is enabled in Firebase Console."
                        } finally {
                            isSending = false
                        }
                    }
                },
                modifier = Modifier.testTag("send_reset_email_button")
            ) {
                if (isSending) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = VeloraOrchid, strokeWidth = 2.dp)
                } else {
                    Text("Send Reset Link", color = VeloraOrchid, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isSuccess) "Close" else "Cancel", color = VeloraTextSecondary)
            }
        }
    )
}
