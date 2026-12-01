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
import com.example.data.model.AppRole
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.PasswordHasher

/**
 * PRD v3.0 Compliant Authentication Screen:
 * - Sign In (All 4 roles: Contractor, Supervisor, Worker, Client) via 11-digit mobile & password.
 * - Registration (CT-01, CT-02, CT-A2): Strictly for Contractors + 1 Organization Setup.
 *   Supervisors, Workers (CT-09, CT-W2), and Clients (CT-06) do not self-register; they are
 *   provisioned by the Contractor with their initial password set to the last 6 digits of mobile
 *   and must change it on first login.
 */
@Composable
fun AuthScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    snackbarHostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val useEnglish = uiState.isEnglishLanguage
    var isRegisterMode by rememberSaveable { mutableStateOf(!uiState.hasRegisteredAccounts) }
    var initializedMode by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(uiState.isAuthChecking, uiState.hasRegisteredAccounts) {
        if (!uiState.isAuthChecking && !initializedMode) {
            isRegisterMode = !uiState.hasRegisteredAccounts
            initializedMode = true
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
                // Layered Architectural Hero + Floating Auth Card (zero dead space / zero clipping)
                Box(modifier = Modifier.fillMaxWidth()) {
                    AuthHeroBackdrop(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(216.dp)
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
                            modifier = Modifier.widthIn(max = 560.dp)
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
                                shape = RoundedCornerShape(24.dp),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp,
                                shadowElevation = 6.dp,
                                border = BorderStroke(
                                    1.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.errorContainer,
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
                                            (fadeIn(tween(200)) togetherWith fadeOut(tween(150)))
                                                .using(SizeTransform(clip = false))
                                        },
                                        label = "auth_mode_transition"
                                    ) { register ->
                                        if (!register) {
                                            LoginFormSection(
                                                useEnglish = useEnglish,
                                                isLoading = uiState.isAuthLoading,
                                                onClearError = { viewModel.clearAuthError() },
                                                onLogin = { identifier, password, isContractorEmailLogin ->
                                                    viewModel.login(identifier, password, isContractorEmailLogin)
                                                }
                                            )
                                        } else {
                                            ContractorRegistrationFormSection(
                                                useEnglish = useEnglish,
                                                isLoading = uiState.isAuthLoading,
                                                onClearError = { viewModel.clearAuthError() },
                                                onRegisterContractor = { name, mobile, password, orgName, orgAddress, orgPhone, email ->
                                                    viewModel.registerContractor(
                                                        fullName = name,
                                                        mobile = mobile,
                                                        password = password,
                                                        organizationName = orgName,
                                                        organizationAddress = orgAddress,
                                                        organizationPhone = orgPhone,
                                                        email = email
                                                    )
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LoginFormSection(
    useEnglish: Boolean,
    isLoading: Boolean,
    onClearError: () -> Unit,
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
    val isMobileValid = remember(normalizedMobile) { PasswordHasher.isValidBangladeshiMobile(normalizedMobile) }
    val isPasswordValid = password.length >= 6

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

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Role-specific credential selector: Contractor (Email) vs Other Users (Mobile)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = isContractorEmailLogin,
                onClick = {
                    if (!isContractorEmailLogin) {
                        isContractorEmailLogin = true
                        attemptedSubmit = false
                        onClearError()
                    }
                },
                label = {
                    Text(
                        text = if (useEnglish) "Contractor (Email)" else "ঠিকাদার (ইমেইল)",
                        fontSize = 12.sp,
                        fontWeight = if (isContractorEmailLogin) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Email,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("auth_login_type_contractor_email")
            )
            FilterChip(
                selected = !isContractorEmailLogin,
                onClick = {
                    if (isContractorEmailLogin) {
                        isContractorEmailLogin = false
                        attemptedSubmit = false
                        onClearError()
                    }
                },
                label = {
                    Text(
                        text = if (useEnglish) "Staff / Client" else "অন্যান্য (মোবাইল)",
                        fontSize = 12.sp,
                        fontWeight = if (!isContractorEmailLogin) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("auth_login_type_other_mobile")
            )
        }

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
                placeholder = { Text("01XXXXXXXXX") },
                leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                isError = showMobileError,
                supportingText = if (showMobileError) {
                    {
                        Text(
                            if (useEnglish) "Enter a valid 11-digit BD number (013–019)"
                            else "সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন (013–019)"
                        )
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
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
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_login_password_input")
        )

        Spacer(modifier = Modifier.height(2.dp))

        // Primary Sign In CTA directly below inputs for clean visual priority
        Button(
            onClick = { submitLogin() },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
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

        // Concise contextual login guide (no duplicate registration button)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(15.dp)
                )
                Text(
                    text = if (isContractorEmailLogin) {
                        if (useEnglish)
                            "Contractors sign in with Email & Password. New contractors can use the Sign Up tab above."
                        else
                            "ঠিকাদার ইমেইল ও পাসওয়ার্ড দিয়ে লগইন করুন। নতুন ঠিকাদার উপরের রেজিস্ট্রেশন ট্যাব ব্যবহার করুন।"
                    } else {
                        if (useEnglish)
                            "Supervisors, Workers & Clients sign in with Mobile Number & Password (initial password: last 6 digits of mobile)."
                        else
                            "সুপারভাইজার, শ্রমিক ও ক্লায়েন্টরা নিবন্ধিত মোবাইল নম্বর ও পাসওয়ার্ড (প্রাথমিক পাসওয়ার্ড: মোবাইলের শেষ ৬ সংখ্যা) দিয়ে লগইন করুন।"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

/**
 * PRD CT-01, CT-02, CT-A2: Contractor-only Registration & Single Organization Setup Form.
 */
@Composable
private fun ContractorRegistrationFormSection(
    useEnglish: Boolean,
    isLoading: Boolean,
    onClearError: () -> Unit,
    onRegisterContractor: (
        fullName: String,
        mobile: String,
        password: String,
        organizationName: String,
        organizationAddress: String,
        organizationPhone: String,
        email: String
    ) -> Unit
) {
    val focusManager = LocalFocusManager.current
    var fullName by rememberSaveable { mutableStateOf("") }
    var mobile by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var organizationName by rememberSaveable { mutableStateOf("") }
    var organizationAddress by rememberSaveable { mutableStateOf("") }
    var organizationPhone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmVisible by rememberSaveable { mutableStateOf(false) }
    var attemptedSubmit by rememberSaveable { mutableStateOf(false) }

    val normalizedMobile = remember(mobile) { PasswordHasher.normalizeBangladeshiMobile(mobile) }
    val normalizedEmail = remember(email) { PasswordHasher.normalizeEmail(email) }
    val isNameValid = fullName.trim().length >= 2
    val isMobileValid = remember(normalizedMobile) { PasswordHasher.isValidBangladeshiMobile(normalizedMobile) }
    val isEmailValid = remember(normalizedEmail) { PasswordHasher.isValidRequiredEmail(normalizedEmail) }
    val isOrgNameValid = organizationName.trim().length >= 2
    val isOrgAddressValid = organizationAddress.trim().length >= 3
    val isPasswordValid = password.length >= 6
    val strengthScore = remember(password) { PasswordHasher.passwordStrengthScore(password) }
    val passwordsMatch = password == confirmPassword

    fun submitRegistration() {
        focusManager.clearFocus()
        attemptedSubmit = true
        if (isNameValid && isMobileValid && isEmailValid && isOrgNameValid && isOrgAddressValid && isPasswordValid && passwordsMatch) {
            onRegisterContractor(
                fullName,
                normalizedMobile,
                password,
                organizationName,
                organizationAddress,
                organizationPhone,
                email
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // PRD CT-01 / CT-A2 Notice Banner
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AppRole.CONTRACTOR.adaptiveContainer().copy(alpha = 0.75f),
            border = BorderStroke(1.dp, AppRole.CONTRACTOR.adaptiveAccent().copy(alpha = 0.3f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contractor_only_reg_banner")
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BusinessCenter,
                    contentDescription = null,
                    tint = AppRole.CONTRACTOR.adaptiveAccent(),
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useEnglish)
                            "Contractor Registration & Organization Setup"
                        else
                            "শুধুমাত্র ঠিকাদার রেজিস্ট্রেশন ও প্রতিষ্ঠান সেটআপ",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (useEnglish)
                            "1 organization per contractor. Add Supervisors, Workers & Clients from your dashboard."
                        else
                            "১ জন ঠিকাদারের অধীনে ১টি প্রতিষ্ঠান থাকবে। সুপারভাইজার, শ্রমিক ও ক্লায়েন্ট ড্যাশবোর্ড থেকে যুক্ত করুন।",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // Section 1: Contractor Info
        AuthSectionStepHeader(
            stepBadge = if (useEnglish) "1" else "১",
            title = if (useEnglish) "Contractor Details" else "ঠিকাদারের ব্যক্তিগত তথ্য"
        )

        OutlinedTextField(
            value = fullName,
            onValueChange = { fullName = it; onClearError() },
            label = { Text(if (useEnglish) "Contractor Full Name *" else "ঠিকাদারের পূর্ণ নাম *") },
            placeholder = { Text(if (useEnglish) "e.g., Md. Shafiqul Islam" else "যেমন: মোঃ শফিকুল ইসলাম") },
            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
            isError = attemptedSubmit && !isNameValid,
            supportingText = if (attemptedSubmit && !isNameValid) {
                { Text(if (useEnglish) "Enter contractor's full name" else "ঠিকাদারের পূর্ণ নাম লিখুন") }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_name_input")
        )

        OutlinedTextField(
            value = mobile,
            onValueChange = { if (it.length <= 15) { mobile = it; onClearError() } },
            label = { Text(if (useEnglish) "Mobile Number (11 digits) *" else "মোবাইল নম্বর (১১ সংখ্যা) *") },
            placeholder = { Text("017XXXXXXXX") },
            leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
            isError = (attemptedSubmit || mobile.isNotEmpty()) && !isMobileValid,
            supportingText = if ((attemptedSubmit || mobile.isNotEmpty()) && !isMobileValid) {
                {
                    Text(
                        if (useEnglish) "Valid 11-digit BD mobile required (013–019)"
                        else "সঠিক ১১ সংখ্যার মোবাইল নম্বর দিন (013–019)"
                    )
                }
            } else null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_mobile_input")
        )

        OutlinedTextField(
            value = email,
            onValueChange = { email = it; onClearError() },
            label = { Text(if (useEnglish) "Email Address (for Sign In) *" else "ইমেইল ঠিকানা (লগইনের জন্য) *") },
            placeholder = { Text("contractor@example.com") },
            leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
            isError = (attemptedSubmit || email.isNotEmpty()) && !isEmailValid,
            supportingText = if ((attemptedSubmit || email.isNotEmpty()) && !isEmailValid) {
                {
                    Text(
                        if (useEnglish) "Valid email address is required for sign in"
                        else "লগইনের জন্য সঠিক ইমেইল ঠিকানা আবশ্যক"
                    )
                }
            } else null,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_email_input")
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 2.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        // Section 2: Organization Profile Setup (PRD CT-01, CT-A2)
        AuthSectionStepHeader(
            stepBadge = if (useEnglish) "2" else "২",
            title = if (useEnglish) "Organization Setup" else "প্রতিষ্ঠানের তথ্য সেটআপ"
        )

        OutlinedTextField(
            value = organizationName,
            onValueChange = { organizationName = it; onClearError() },
            label = { Text(if (useEnglish) "Organization / Firm Name *" else "প্রতিষ্ঠানের নাম *") },
            placeholder = { Text(if (useEnglish) "e.g., M/S Khan Builders" else "যেমন: মেসার্স খান বিল্ডার্স") },
            leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
            isError = attemptedSubmit && !isOrgNameValid,
            supportingText = if (attemptedSubmit && !isOrgNameValid) {
                { Text(if (useEnglish) "Organization name is required" else "প্রতিষ্ঠানের নাম আবশ্যক") }
            } else null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_org_input")
        )

        OutlinedTextField(
            value = organizationAddress,
            onValueChange = { organizationAddress = it; onClearError() },
            label = { Text(if (useEnglish) "Office Address *" else "প্রতিষ্ঠানের ঠিকানা *") },
            placeholder = { Text(if (useEnglish) "Road, House, Area, District" else "রোড, বাড়ি, এলাকা, জেলা") },
            leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null) },
            isError = attemptedSubmit && !isOrgAddressValid,
            supportingText = if (attemptedSubmit && !isOrgAddressValid) {
                { Text(if (useEnglish) "Enter organization address" else "প্রতিষ্ঠানের ঠিকানা লিখুন") }
            } else null,
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_org_address_input")
        )

        OutlinedTextField(
            value = organizationPhone,
            onValueChange = { organizationPhone = it; onClearError() },
            label = { Text(if (useEnglish) "Office Phone (Optional)" else "অফিস ফোন (ঐচ্ছিক)") },
            placeholder = { Text("০২-৯৮৭৬৫৪৩") },
            leadingIcon = { Icon(Icons.Default.Call, contentDescription = null) },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_org_phone_input")
        )

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 2.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        // Section 3: Password Setup
        AuthSectionStepHeader(
            stepBadge = if (useEnglish) "3" else "৩",
            title = if (useEnglish) "Account Security" else "অ্যাকাউন্ট নিরাপত্তা"
        )

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; onClearError() },
            label = { Text(if (useEnglish) "Password (6+ chars) *" else "পাসওয়ার্ড (৬+ অক্ষর) *") },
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
            isError = attemptedSubmit && !isPasswordValid,
            supportingText = if (attemptedSubmit && !isPasswordValid) {
                { Text(if (useEnglish) "Minimum 6 characters required" else "কমপক্ষে ৬ অক্ষরের পাসওয়ার্ড দিন") }
            } else null,
            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_password_input")
        )

        if (password.isNotEmpty()) {
            PasswordStrengthBar(score = strengthScore, useEnglish = useEnglish)
        }

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it; onClearError() },
            label = { Text(if (useEnglish) "Confirm Password *" else "পাসওয়ার্ড নিশ্চিত করুন *") },
            leadingIcon = { Icon(Icons.Default.LockReset, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = { confirmVisible = !confirmVisible }) {
                    Icon(
                        imageVector = if (confirmVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (confirmVisible) {
                            if (useEnglish) "Hide password" else "পাসওয়ার্ড লুকান"
                        } else {
                            if (useEnglish) "Show password" else "পাসওয়ার্ড দেখুন"
                        }
                    )
                }
            },
            isError = (attemptedSubmit || confirmPassword.isNotEmpty()) && !passwordsMatch,
            supportingText = if ((attemptedSubmit || confirmPassword.isNotEmpty()) && !passwordsMatch) {
                { Text(if (useEnglish) "Passwords do not match" else "পাসওয়ার্ড দুটি মিলছে না") }
            } else null,
            visualTransformation = if (confirmVisible) VisualTransformation.None else PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = { submitRegistration() }
            ),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("auth_reg_confirm_password_input")
        )

        Spacer(modifier = Modifier.height(2.dp))

        Button(
            onClick = { submitRegistration() },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .testTag("auth_reg_submit_button")
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            } else {
                Icon(Icons.Default.HowToReg, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = if (useEnglish) "Create Contractor Account" else "ঠিকাদার অ্যাকাউন্ট তৈরি করুন",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
