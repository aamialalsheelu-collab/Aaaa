package com.example.auth

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.SettingsPreferences
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraLoss
import com.example.ui.theme.VeloraLossSoft
import com.example.ui.theme.VeloraObsidian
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
import com.example.ui.theme.VeloraWinSoft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private enum class AuthMode(val label: String) {
    LOGIN("Sign In"),
    SIGNUP("Create Account")
}

private data class AuthNotice(
    val message: String,
    val isError: Boolean = false,
    val isSuccess: Boolean = false
)

@Composable
fun AuthScreen(onAuthSuccess: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val settingsPrefs = remember(context) { SettingsPreferences(context) }

    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    var loginEmail by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var rememberMe by remember { mutableStateOf(true) }
    var isLoading by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<AuthNotice?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }

    val pulse = rememberInfiniteTransition(label = "crownPulse")
    val glowScale by pulse.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowScale"
    )
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.72f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    LaunchedEffect(Unit) {
        visible = true
        val saved = settingsPrefs.settings.first()
        rememberMe = saved.rememberEmailEnabled
        if (saved.rememberEmailEnabled && saved.rememberedEmail.isNotBlank()) {
            loginEmail = saved.rememberedEmail
        }
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VeloraVoid)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_velora),
            contentDescription = "VELORA neon lounge backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .alpha(0.62f)
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            VeloraVoid.copy(alpha = 0.25f),
                            VeloraObsidian.copy(alpha = 0.85f),
                            VeloraVoid,
                            VeloraVoid
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                // Glowing crown logo emblem
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .scale(glowScale)
                            .alpha(glowAlpha)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(VeloraPurple.copy(alpha = 0.65f), Color.Transparent)
                                )
                            )
                    )
                    Surface(
                        modifier = Modifier
                            .size(86.dp)
                            .border(
                                1.5.dp,
                                Brush.linearGradient(listOf(VeloraOrchid, VeloraViolet)),
                                RoundedCornerShape(26.dp)
                            ),
                        shape = RoundedCornerShape(26.dp),
                        color = VeloraObsidian
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_velora_crown),
                            contentDescription = "VELORA Royal Crown Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "VELORA",
                    style = MaterialTheme.typography.displayLarge.copy(
                        letterSpacing = 6.sp,
                        brush = Brush.linearGradient(listOf(VeloraTextPrimary, VeloraLavender, VeloraOrchid))
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = VeloraSurfaceElevated.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, VeloraPurple.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = VeloraWin,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "FREE-TO-PLAY ARCADE • NO REAL MONEY",
                            style = MaterialTheme.typography.labelSmall,
                            color = VeloraLavender
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                AnimatedVisibility(visible = visible, enter = fadeIn(tween(450))) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AuthHighlightChip(Icons.Rounded.Casino, "6 Games", Modifier.weight(1f))
                        AuthHighlightChip(Icons.Rounded.Bolt, "10K Tokens", Modifier.weight(1f))
                        AuthHighlightChip(Icons.Rounded.EmojiEvents, "Live Ranks", Modifier.weight(1f))
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Main auth card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = VeloraSurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, VeloraBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Login / Signup mode tabs
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = VeloraSurfaceElevated,
                            border = BorderStroke(1.dp, VeloraBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AuthMode.entries.forEach { mode ->
                                    val selected = authMode == mode
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                authMode = mode
                                                notice = null
                                            }
                                            .testTag("auth_tab_${mode.name.lowercase()}"),
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) VeloraViolet else Color.Transparent
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                                color = if (selected) VeloraTextPrimary else VeloraTextSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Primary working Google Sign-In button
                        Button(
                            onClick = {
                                notice = null
                                isLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        notice = AuthNotice(msg, isError = true)
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        isLoading = false
                                    }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.Transparent,
                                contentColor = VeloraTextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(
                                    Brush.horizontalGradient(listOf(VeloraViolet, VeloraPurple, VeloraOrchid)),
                                    RoundedCornerShape(16.dp)
                                )
                                .testTag("google_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = VeloraVoid,
                                    strokeWidth = 2.5.dp
                                )
                            } else {
                                Text(
                                    text = "G",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = VeloraVoid,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .padding(horizontal = 8.dp, vertical = 1.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = if (authMode == AuthMode.LOGIN) "Sign in with Google" else "Continue with Google",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp),
                                    color = VeloraVoid
                                )
                            }
                        }

                        // Divider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = VeloraBorder)
                            Text(
                                "OR EMAIL",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = VeloraTextMuted
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = VeloraBorder)
                        }

                        // Animated Login / Signup form
                        AnimatedContent(
                            targetState = authMode,
                            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                            label = "authFormTransition"
                        ) { mode ->
                            when (mode) {
                                AuthMode.LOGIN -> LoginFormSection(
                                    email = loginEmail,
                                    password = loginPassword,
                                    rememberMe = rememberMe,
                                    isLoading = isLoading,
                                    onEmailChange = { loginEmail = it },
                                    onPasswordChange = { loginPassword = it },
                                    onRememberMeChange = { checked ->
                                        rememberMe = checked
                                        scope.launch {
                                            settingsPrefs.setRememberedEmail(checked, loginEmail)
                                        }
                                    },
                                    onForgotPasswordClick = { showForgotDialog = true },
                                    onSubmitEmailLogin = {
                                        scope.launch {
                                            settingsPrefs.setRememberedEmail(rememberMe, loginEmail)
                                        }
                                        notice = AuthNotice(
                                            message = "Email/Password Sign-In must be enabled manually in Firebase Console (Authentication → Sign-in method → Email/Password). Use Sign in with Google above for instant access right now."
                                        )
                                    }
                                )

                                AuthMode.SIGNUP -> SignupFormSection(
                                    isLoading = isLoading,
                                    onSubmitEmailSignup = { username, email ->
                                        scope.launch {
                                            settingsPrefs.setRememberedEmail(rememberMe, email)
                                        }
                                        loginEmail = email
                                        notice = AuthNotice(
                                            message = "Validated account for $username ($email). To register with Email/Password, enable Email/Password Auth in Firebase Console — or tap Continue with Google above for immediate verified access.",
                                            isSuccess = true
                                        )
                                    }
                                )
                            }
                        }

                        // Inline notification banner
                        if (notice != null) {
                            val current = notice!!
                            val bg = when {
                                current.isError -> VeloraLossSoft
                                current.isSuccess -> VeloraWinSoft
                                else -> VeloraSurfaceElevated
                            }
                            val border = when {
                                current.isError -> VeloraLoss.copy(alpha = 0.55f)
                                current.isSuccess -> VeloraWin.copy(alpha = 0.55f)
                                else -> VeloraOrchid.copy(alpha = 0.5f)
                            }
                            val icon = when {
                                current.isError -> Icons.Rounded.ErrorOutline
                                current.isSuccess -> Icons.Rounded.CheckCircle
                                else -> Icons.Rounded.Info
                            }
                            val iconTint = when {
                                current.isError -> VeloraLoss
                                current.isSuccess -> VeloraWin
                                else -> VeloraOrchid
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = bg,
                                border = BorderStroke(1.dp, border),
                                modifier = Modifier.fillMaxWidth().testTag("auth_notice_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = current.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VeloraTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = { notice = null }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss message", tint = VeloraTextMuted, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = VeloraTextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Protected by Firebase Auth & Firestore Rules",
                                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                                color = VeloraTextMuted
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = "Entertainment arcade only. Virtual tokens have zero cash value and cannot be wagered, purchased, or redeemed.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = VeloraTextMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    if (showForgotDialog) {
        ForgotPasswordDialog(
            initialEmail = loginEmail,
            onDismiss = { showForgotDialog = false }
        )
    }
}

@Composable
private fun AuthHighlightChip(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = VeloraSurfaceElevated.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, VeloraBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = VeloraLavender, modifier = Modifier.size(18.dp))
            Spacer(Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = VeloraTextPrimary)
        }
    }
}
