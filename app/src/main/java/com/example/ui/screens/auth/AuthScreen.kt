package com.example.ui.screens.auth

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.ui.theme.StatusSuccess
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import com.example.util.PasswordHasher

/**
 * PRD v3.0 Compliant Authentication Screen:
 * - Sign In (All 4 roles: Contractor via Email, Supervisor/Worker/Client via 11-digit Mobile).
 * - Registration (CT-01, CT-02, CT-A2): Strictly for Contractors + 1 Organization Setup.
 */
@Composable
fun AuthScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals
    var isRegisterMode by rememberSaveable { mutableStateOf(false) }

    val density = LocalDensity.current
    var headerHeightPx by remember { mutableIntStateOf(0) }
    val heroBackdropHeight = remember(headerHeightPx, density) {
        if (headerHeightPx > 0) {
            with(density) { headerHeightPx.toDp() } + 52.dp
        } else {
            248.dp
        }
    }

    // Ensure crisp light/white status bar icons over the deep navy architectural hero backdrop
    val view = LocalView.current
    if (!view.isInEditMode) {
        DisposableEffect(uiState.isDarkMode) {
            val window = (view.context as? Activity)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, view) }
            controller?.isAppearanceLightStatusBars = false
            onDispose {
                controller?.isAppearanceLightStatusBars = !uiState.isDarkMode
            }
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .navigationBarsPadding()
                    .imePadding()
            )
        },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("auth_screen_root")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AuthHeroBackdrop(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(heroBackdropHeight)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AuthHeaderContent(
                            useEnglish = useEnglish,
                            isDarkMode = uiState.isDarkMode,
                            isRegisterMode = isRegisterMode,
                            onToggleLanguage = { viewModel.toggleLanguage() },
                            onToggleDarkMode = { viewModel.toggleDarkMode() },
                            modifier = Modifier
                                .widthIn(max = 560.dp)
                                .onSizeChanged { headerHeightPx = it.height }
                        )

                        Column(
                            modifier = Modifier
                                .widthIn(max = 540.dp)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Primary Elevated Auth Card
                            Surface(
                                shape = RoundedCornerShape(26.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 3.dp,
                                shadowElevation = 8.dp,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    AuthModeToggle(
                                        isRegisterMode = isRegisterMode,
                                        useEnglish = useEnglish,
                                        onSelectMode = { register ->
                                            if (isRegisterMode != register) {
                                                isRegisterMode = register
                                                viewModel.clearAuthError()
                                            }
                                        }
                                    )

                                    // Validation / Auth Error Banner
                                    AnimatedVisibility(visible = !uiState.authError.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("auth_error_banner")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = uiState.authError.orEmpty(),
                                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                                    fontSize = 13.sp,
                                                    lineHeight = 18.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                    AnimatedContent(
                                        targetState = isRegisterMode,
                                        transitionSpec = {
                                            (fadeIn(tween(220)) togetherWith fadeOut(tween(150)))
                                                .using(SizeTransform(clip = false))
                                        },
                                        label = "auth_mode_transition"
                                    ) { register ->
                                        if (!register) {
                                            LoginFormSection(
                                                useEnglish = useEnglish,
                                                useEnglishNums = useEnglishNums,
                                                isLoading = uiState.isAuthLoading,
                                                onClearError = { viewModel.clearAuthError() },
                                                onSwitchToRegister = {
                                                    isRegisterMode = true
                                                    viewModel.clearAuthError()
                                                },
                                                onLogin = { identifier, password, isContractorEmailLogin ->
                                                    viewModel.login(identifier, password, isContractorEmailLogin)
                                                }
                                            )
                                        } else {
                                            ContractorRegistrationFormSection(
                                                useEnglish = useEnglish,
                                                useEnglishNums = useEnglishNums,
                                                isLoading = uiState.isAuthLoading,
                                                onClearError = { viewModel.clearAuthError() },
                                                onSwitchToLogin = {
                                                    isRegisterMode = false
                                                    viewModel.clearAuthError()
                                                },
                                                onShowMessage = { msg -> viewModel.showSnackbar(msg) },
                                                onRegisterContractor = { name, mobile, password, orgName, orgAddress, orgPhone, email, orgLogoUrl, contractorPhotoUrl ->
                                                    viewModel.registerContractor(
                                                        fullName = name,
                                                        mobile = mobile,
                                                        password = password,
                                                        organizationName = orgName,
                                                        organizationAddress = orgAddress,
                                                        organizationPhone = orgPhone,
                                                        email = email,
                                                        organizationLogoUrl = orgLogoUrl,
                                                        contractorPhotoUrl = contractorPhotoUrl
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AuthSecurityFooter(useEnglish = useEnglish)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun authInputColors() = OutlinedTextFieldDefaults.colors(
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    focusedBorderColor = MaterialTheme.colorScheme.primary
)

@Composable
private fun LoginFormSection(
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    isLoading: Boolean,
    onClearError: () -> Unit,
    onSwitchToRegister: () -> Unit,
    onLogin: (identifier: String, password: String, isContractorEmailLogin: Boolean) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var isContractorEmailLogin by rememberSaveable { mutableStateOf(true) }
    var email by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var attemptedSubmit by rememberSaveable { mutableStateOf(false) }

    val normalizedEmail = remember(email) { PasswordHasher.normalizeEmail(email) }
    val isEmailValid = remember(normalizedEmail) { PasswordHasher.isValidRequiredEmail(normalizedEmail) }
    val normalizedMobile = remember(mobile) { PasswordHasher.normalizeBangladeshiMobile(mobile) }
    val mobileDigits = remember(normalizedMobile) { normalizedMobile.count { it.isDigit() }.coerceAtMost(11) }
    val isMobileValid = remember(normalizedMobile) { PasswordHasher.isValidBangladeshiMobile(normalizedMobile) }
    val isPasswordValid = password.length >= 6

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val validTint = if (isDark) Color(0xFF4ADE80) else StatusSuccess
    val fieldColors = authInputColors()

    fun submitLogin() {
        focusManager.clearFocus()
        attemptedSubmit = true
        if (isContractorEmailLogin) {
            if (isEmailValid && isPasswordValid) {
                onLogin(normalizedEmail, password, true)
            }
        } else {
            if (isMobileValid && isPasswordValid) {
                onLogin(normalizedMobile, password, false)
            }
        }
    }

    val showEmailError = (attemptedSubmit || email.isNotEmpty()) && !isEmailValid
    val showMobileError = (attemptedSubmit || mobile.isNotEmpty()) && !isMobileValid
    val showPasswordError = attemptedSubmit && !isPasswordValid

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LoginCredentialTypeSelector(
            isContractorEmailLogin = isContractorEmailLogin,
            useEnglish = useEnglish,
            onSelectContractorEmail = { contractorSelected ->
                if (isContractorEmailLogin != contractorSelected) {
                    isContractorEmailLogin = contractorSelected
                    attemptedSubmit = false
                    onClearError()
                }
            }
        )

        if (isContractorEmailLogin) {
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    onClearError()
                },
                label = { Text(if (useEnglish) "Contractor Email *" else "ঠিকাদারের ইমেইল *") },
                placeholder = { Text("name@company.com") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                trailingIcon = if (isEmailValid) {
                    {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = if (useEnglish) "Valid email" else "সঠিক ইমেইল",
                            tint = validTint
                        )
                    }
                } else null,
                isError = showEmailError,
                supportingText = if (showEmailError) {
                    {
                        Text(
                            if (useEnglish) "Enter a valid contractor email address"
                            else "সঠিক ইমেইল ঠিকানা দিন (যেমন: name@example.com)"
                        )
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_login_email_input")
            )
        } else {
            OutlinedTextField(
                value = mobile,
                onValueChange = {
                    if (it.length <= 15) {
                        mobile = it
                        onClearError()
                    }
                },
                label = { Text(if (useEnglish) "Mobile Number (11 digits) *" else "মোবাইল নম্বর (১১ সংখ্যা) *") },
                placeholder = { Text(if (useEnglishNums) "017XXXXXXXX" else "০১৭XXXXXXXX") },
                leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                trailingIcon = {
                    if (isMobileValid) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = if (useEnglish) "Valid mobile" else "সঠিক নম্বর",
                            tint = validTint
                        )
                    } else if (mobile.isNotEmpty()) {
                        Text(
                            text = "${BanglaFormatter.toBanglaDigits(mobileDigits, useEnglishNums)}/${BanglaFormatter.toBanglaDigits(11, useEnglishNums)}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                },
                isError = showMobileError,
                supportingText = if (showMobileError) {
                    {
                        Text(
                            if (useEnglish) "Enter a valid 11-digit BD number (013–019)"
                            else "সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন (০১৩–০১৯)"
                        )
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_login_mobile_input")
            )
        }

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                onClearError()
            },
            label = { Text(if (useEnglish) "Password *" else "পাসওয়ার্ড *") },
            placeholder = { Text(if (useEnglish) "Enter 6+ char password" else "কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড") },
            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (passwordVisible) {
                            if (useEnglish) "Hide password" else "পাসওয়ার্ড লুকান"
                        } else {
                            if (useEnglish) "Show password" else "পাসওয়ার্ড দেখুন"
                        }
                    )
                }
            },
            isError = showPasswordError,
            supportingText = if (showPasswordError) {
                {
                    Text(
                        if (useEnglish) "Password must be at least 6 characters"
                        else "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে"
                    )
                }
            } else null,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submitLogin() }
            ),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = fieldColors,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_login_password_input")
        )

        // Primary Sign In CTA
        Button(
            onClick = { submitLogin() },
            enabled = !isLoading,
            shape = RoundedCornerShape(15.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .testTag("auth_login_submit_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Icon(Icons.Default.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = if (useEnglish) "Sign In" else "লগইন করুন",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Contextual role login hint + quick mode link
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(16.dp)
                )
                Text(
                    text = if (isContractorEmailLogin) {
                        if (useEnglish)
                            "Contractors sign in with registered Email & Password."
                        else
                            "ঠিকাদাররা নিবন্ধিত ইমেইল ও পাসওয়ার্ড ব্যবহার করে লগইন করুন।"
                    } else {
                        if (useEnglish)
                            "Supervisors, Workers & Clients sign in with Mobile Number & Password (initial password: last 6 digits of mobile)."
                        else
                            "সুপারভাইজার, শ্রমিক ও ক্লায়েন্টরা নিবন্ধিত মোবাইল নম্বর ও পাসওয়ার্ড (প্রাথমিক পাসওয়ার্ড: মোবাইলের শেষ ৬ সংখ্যা) দিয়ে লগইন করুন।"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }
        }

        if (isContractorEmailLogin) {
            TextButton(
                onClick = onSwitchToRegister,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = if (useEnglish) {
                        "New Contractor? Create Organization Account"
                    } else {
                        "নতুন ঠিকাদার? নতুন অ্যাকাউন্ট তৈরি করুন"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
