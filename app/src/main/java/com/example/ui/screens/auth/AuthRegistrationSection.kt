package com.example.ui.screens.auth

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppRole
import com.example.ui.theme.StatusSuccess
import com.example.util.BanglaFormatter
import com.example.util.PasswordHasher
import com.example.util.VoucherPhotoStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * PRD CT-01, CT-02, CT-A2: Professional Contractor-only Registration & Single Organization Setup Form.
 * Includes zero-permission Android Photo Picker uploads for Contractor Photo and Organization Logo,
 * 3-step live completion tracker, and adaptive Light/Dark validation UI.
 */
@Composable
internal fun ContractorRegistrationFormSection(
    useEnglish: Boolean,
    useEnglishNums: Boolean,
    isLoading: Boolean,
    onClearError: () -> Unit,
    onSwitchToLogin: () -> Unit,
    onShowMessage: (String) -> Unit,
    onRegisterContractor: (
        fullName: String,
        mobile: String,
        password: String,
        organizationName: String,
        organizationAddress: String,
        organizationPhone: String,
        email: String,
        organizationLogoUrl: String?,
        contractorPhotoUrl: String?
    ) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val coroutineScope = rememberCoroutineScope()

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

    var contractorPhotoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var orgLogoPath by rememberSaveable { mutableStateOf<String?>(null) }
    var isSavingContractorPhoto by remember { mutableStateOf(false) }
    var isSavingOrgLogo by remember { mutableStateOf(false) }

    val contractorPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingContractorPhoto = true
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistContractorPhoto(context, uri)
                }
                if (saved.isNotBlank()) {
                    contractorPhotoPath = saved
                } else {
                    onShowMessage(if (useEnglish) "Could not save contractor photo" else "ঠিকাদারের ছবি সংরক্ষণ করা যায়নি")
                }
                isSavingContractorPhoto = false
            }
        }
    }

    val orgLogoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isSavingOrgLogo = true
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    VoucherPhotoStorage.persistOrganizationLogo(context, uri)
                }
                if (saved.isNotBlank()) {
                    orgLogoPath = saved
                } else {
                    onShowMessage(if (useEnglish) "Could not save organization logo" else "প্রতিষ্ঠানের লোগো সংরক্ষণ করা যায়নি")
                }
                isSavingOrgLogo = false
            }
        }
    }

    val normalizedMobile = remember(mobile) { PasswordHasher.normalizeBangladeshiMobile(mobile) }
    val mobileDigits = remember(normalizedMobile) { normalizedMobile.count { it.isDigit() }.coerceAtMost(11) }
    val normalizedEmail = remember(email) { PasswordHasher.normalizeEmail(email) }

    val isNameValid = fullName.trim().length >= 2
    val isMobileValid = remember(normalizedMobile) { PasswordHasher.isValidBangladeshiMobile(normalizedMobile) }
    val isEmailValid = remember(normalizedEmail) { PasswordHasher.isValidRequiredEmail(normalizedEmail) }
    val isOrgNameValid = organizationName.trim().length >= 2
    val isOrgAddressValid = organizationAddress.trim().length >= 3
    val isPasswordValid = password.length >= 6
    val strengthScore = remember(password) { PasswordHasher.passwordStrengthScore(password) }
    val passwordsMatch = password.isNotEmpty() && password == confirmPassword

    val isStep1Ready = isNameValid && isMobileValid && isEmailValid
    val isStep2Ready = isOrgNameValid && isOrgAddressValid
    val isStep3Ready = isPasswordValid && passwordsMatch

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val validTint = if (isDark) Color(0xFF4ADE80) else StatusSuccess
    val fieldColors = OutlinedTextFieldDefaults.colors(
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        focusedBorderColor = MaterialTheme.colorScheme.primary
    )

    fun submitRegistration() {
        focusManager.clearFocus()
        attemptedSubmit = true
        if (isStep1Ready && isStep2Ready && isStep3Ready && !isSavingContractorPhoto && !isSavingOrgLogo) {
            onRegisterContractor(
                fullName,
                normalizedMobile,
                password,
                organizationName,
                organizationAddress,
                organizationPhone,
                email,
                orgLogoPath,
                contractorPhotoPath
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // PRD CT-01 / CT-A2 Compact Role & Org Notice
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AppRole.CONTRACTOR.adaptiveContainer().copy(alpha = 0.65f),
            border = BorderStroke(1.dp, AppRole.CONTRACTOR.adaptiveAccent().copy(alpha = 0.28f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("contractor_only_reg_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.BusinessCenter,
                    contentDescription = null,
                    tint = AppRole.CONTRACTOR.adaptiveAccent(),
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (useEnglish)
                            "Contractor & Organization Setup"
                        else
                            "ঠিকাদার রেজিস্ট্রেশন ও প্রতিষ্ঠান সেটআপ",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (useEnglish)
                            "Create 1 firm profile. Add Supervisors, Workers & Clients inside."
                        else
                            "১টি প্রতিষ্ঠান যুক্ত হবে। সুপারভাইজার, শ্রমিক ও ক্লায়েন্ট ড্যাশবোর্ড থেকে যুক্ত করবেন।",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 15.sp
                    )
                }
            }
        }

        // 3-Step Live Completion Tracker
        RegistrationStepProgressStrip(
            step1Done = isStep1Ready,
            step2Done = isStep2Ready,
            step3Done = isStep3Ready,
            useEnglish = useEnglish,
            useEnglishNums = useEnglishNums
        )

        // Visual Identity & Branding Upload Showcase (Contractor Photo + Organization Logo)
        DualBrandingPhotoUploadSection(
            contractorPhotoPath = contractorPhotoPath,
            orgLogoPath = orgLogoPath,
            isSavingContractorPhoto = isSavingContractorPhoto,
            isSavingOrgLogo = isSavingOrgLogo,
            useEnglish = useEnglish,
            onPickContractorPhoto = {
                contractorPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onClearContractorPhoto = { contractorPhotoPath = null },
            onPickOrgLogo = {
                orgLogoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onClearOrgLogo = { orgLogoPath = null }
        )

        // STEP 1: Contractor Personal Info
        RegistrationStepCard(
            stepBadge = if (useEnglish) "1" else "১",
            title = if (useEnglish) "Contractor Details" else "ঠিকাদারের ব্যক্তিগত তথ্য",
            isComplete = isStep1Ready,
            validTint = validTint
        ) {
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; onClearError() },
                label = { Text(if (useEnglish) "Contractor Full Name *" else "ঠিকাদারের পূর্ণ নাম *") },
                placeholder = { Text(if (useEnglish) "e.g., Md. Shafiqul Islam" else "যেমন: মোঃ শফিকুল ইসলাম") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                trailingIcon = if (isNameValid) {
                    { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = validTint) }
                } else null,
                isError = attemptedSubmit && !isNameValid,
                supportingText = if (attemptedSubmit && !isNameValid) {
                    { Text(if (useEnglish) "Enter contractor's full name" else "ঠিকাদারের পূর্ণ নাম লিখুন") }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_reg_name_input")
            )

            OutlinedTextField(
                value = mobile,
                onValueChange = { if (it.length <= 15) { mobile = it; onClearError() } },
                label = { Text(if (useEnglish) "Mobile Number (11 digits) *" else "মোবাইল নম্বর (১১ সংখ্যা) *") },
                placeholder = { Text(if (useEnglishNums) "017XXXXXXXX" else "০১৭XXXXXXXX") },
                leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null) },
                trailingIcon = {
                    if (isMobileValid) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = validTint)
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
                isError = (attemptedSubmit || mobile.isNotEmpty()) && !isMobileValid,
                supportingText = if ((attemptedSubmit || mobile.isNotEmpty()) && !isMobileValid) {
                    {
                        Text(
                            if (useEnglish) "Valid 11-digit BD mobile required (013–019)"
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
                    .testTag("auth_reg_mobile_input")
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it; onClearError() },
                label = { Text(if (useEnglish) "Email Address (for Sign In) *" else "ইমেইল ঠিকানা (লগইনের জন্য) *") },
                placeholder = { Text("contractor@example.com") },
                leadingIcon = { Icon(Icons.Default.Email, contentDescription = null) },
                trailingIcon = if (isEmailValid) {
                    { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = validTint) }
                } else null,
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
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_reg_email_input")
            )
        }

        // STEP 2: Organization Setup
        RegistrationStepCard(
            stepBadge = if (useEnglish) "2" else "২",
            title = if (useEnglish) "Organization Setup" else "প্রতিষ্ঠানের তথ্য সেটআপ",
            isComplete = isStep2Ready,
            validTint = validTint
        ) {
            OutlinedTextField(
                value = organizationName,
                onValueChange = { organizationName = it; onClearError() },
                label = { Text(if (useEnglish) "Organization / Firm Name *" else "প্রতিষ্ঠানের নাম *") },
                placeholder = { Text(if (useEnglish) "e.g., M/S Khan Builders" else "যেমন: মেসার্স খান বিল্ডার্স") },
                leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                trailingIcon = if (isOrgNameValid) {
                    { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = validTint) }
                } else null,
                isError = attemptedSubmit && !isOrgNameValid,
                supportingText = if (attemptedSubmit && !isOrgNameValid) {
                    { Text(if (useEnglish) "Organization name is required" else "প্রতিষ্ঠানের নাম আবশ্যক") }
                } else null,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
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
                trailingIcon = if (isOrgAddressValid) {
                    { Icon(Icons.Default.CheckCircle, contentDescription = null, tint = validTint) }
                } else null,
                isError = attemptedSubmit && !isOrgAddressValid,
                supportingText = if (attemptedSubmit && !isOrgAddressValid) {
                    { Text(if (useEnglish) "Enter organization address" else "প্রতিষ্ঠানের ঠিকানা লিখুন") }
                } else null,
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_reg_org_address_input")
            )

            OutlinedTextField(
                value = organizationPhone,
                onValueChange = { organizationPhone = it; onClearError() },
                label = { Text(if (useEnglish) "Office Phone (Optional)" else "অফিস ফোন (ঐচ্ছিক)") },
                placeholder = { Text(if (useEnglishNums) "02-9876543" else "০২-৯৮৭৬৫৪৩") },
                leadingIcon = { Icon(Icons.Default.Call, contentDescription = null) },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next
                ),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_reg_org_phone_input")
            )
        }

        // STEP 3: Password Setup
        RegistrationStepCard(
            stepBadge = if (useEnglish) "3" else "৩",
            title = if (useEnglish) "Account Security" else "অ্যাকাউন্ট নিরাপত্তা",
            isComplete = isStep3Ready,
            validTint = validTint
        ) {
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
                colors = fieldColors,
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (passwordsMatch) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = validTint,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_reg_confirm_password_input")
            )
        }

        // Primary Create Account CTA
        Button(
            onClick = { submitRegistration() },
            enabled = !isLoading && !isSavingContractorPhoto && !isSavingOrgLogo,
            shape = RoundedCornerShape(15.dp),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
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

        TextButton(
            onClick = onSwitchToLogin,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .heightIn(min = 48.dp)
        ) {
            Text(
                text = if (useEnglish) {
                    "Already have an account? Sign In"
                } else {
                    "ইতোমধ্যে অ্যাকাউন্ট আছে? লগইন করুন"
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun RegistrationStepProgressStrip(
    step1Done: Boolean,
    step2Done: Boolean,
    step3Done: Boolean,
    useEnglish: Boolean,
    useEnglishNums: Boolean
) {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val doneFg = if (isDark) Color(0xFF4ADE80) else StatusSuccess
    val doneBg = if (isDark) Color(0xFF16A34A).copy(alpha = 0.18f) else StatusSuccess.copy(alpha = 0.12f)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(
            Triple(if (useEnglish) "1. Owner" else "${BanglaFormatter.toBanglaDigits(1, useEnglishNums)}. ঠিকাদার", step1Done, Icons.Default.Person),
            Triple(if (useEnglish) "2. Firm" else "${BanglaFormatter.toBanglaDigits(2, useEnglishNums)}. প্রতিষ্ঠান", step2Done, Icons.Default.Business),
            Triple(if (useEnglish) "3. Security" else "${BanglaFormatter.toBanglaDigits(3, useEnglishNums)}. নিরাপত্তা", step3Done, Icons.Default.Lock)
        ).forEach { (label, done, icon) ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (done) doneBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(
                    1.dp,
                    if (done) doneFg.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (done) Icons.Default.CheckCircle else icon,
                        contentDescription = null,
                        tint = if (done) doneFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                        color = if (done) doneFg else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DualBrandingPhotoUploadSection(
    contractorPhotoPath: String?,
    orgLogoPath: String?,
    isSavingContractorPhoto: Boolean,
    isSavingOrgLogo: Boolean,
    useEnglish: Boolean,
    onPickContractorPhoto: () -> Unit,
    onClearContractorPhoto: () -> Unit,
    onPickOrgLogo: () -> Unit,
    onClearOrgLogo: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (useEnglish) "Profile & Firm Branding" else "ছবি ও প্রতিষ্ঠানের লোগো",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (useEnglish) "Optional • Tap to upload" else "ঐচ্ছিক • ট্যাপ করে যুক্ত করুন",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BrandingPhotoUploadCard(
                title = if (useEnglish) "Contractor Photo" else "ঠিকাদারের ছবি",
                actionLabel = if (contractorPhotoPath != null) {
                    if (useEnglish) "Change" else "পরিবর্তন"
                } else {
                    if (useEnglish) "Upload Photo" else "ছবি আপলোড"
                },
                photoPath = contractorPhotoPath,
                isSaving = isSavingContractorPhoto,
                isCircular = true,
                placeholderIcon = Icons.Default.Person,
                badgeIcon = Icons.Default.PhotoCamera,
                useEnglish = useEnglish,
                onClick = onPickContractorPhoto,
                onClear = if (contractorPhotoPath != null) onClearContractorPhoto else null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_reg_contractor_photo_card")
            )

            BrandingPhotoUploadCard(
                title = if (useEnglish) "Firm Logo" else "প্রতিষ্ঠানের লোগো",
                actionLabel = if (orgLogoPath != null) {
                    if (useEnglish) "Change" else "পরিবর্তন"
                } else {
                    if (useEnglish) "Upload Logo" else "লোগো আপলোড"
                },
                photoPath = orgLogoPath,
                isSaving = isSavingOrgLogo,
                isCircular = false,
                placeholderIcon = Icons.Default.Business,
                badgeIcon = Icons.Default.AddPhotoAlternate,
                useEnglish = useEnglish,
                onClick = onPickOrgLogo,
                onClear = if (orgLogoPath != null) onClearOrgLogo else null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("auth_reg_org_logo_card")
            )
        }
    }
}

@Composable
private fun BrandingPhotoUploadCard(
    title: String,
    actionLabel: String,
    photoPath: String?,
    isSaving: Boolean,
    isCircular: Boolean,
    placeholderIcon: ImageVector,
    badgeIcon: ImageVector,
    useEnglish: Boolean,
    onClick: () -> Unit,
    onClear: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(photoPath) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photoPath) {
        bitmap = if (photoPath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                VoucherPhotoStorage.loadProfileBitmap(context, photoPath)
            }
        }
    }

    val hasPhoto = bitmap != null
    val previewShape = if (isCircular) CircleShape else RoundedCornerShape(16.dp)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (hasPhoto) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        },
        border = BorderStroke(
            1.dp,
            if (hasPhoto) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (onClear != null) {
                IconButton(
                    onClick = onClear,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = if (useEnglish) "Remove" else "মুছুন",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier.size(66.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(previewShape)
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                            .border(
                                1.5.dp,
                                if (hasPhoto) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant,
                                previewShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            isSaving -> CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(22.dp)
                            )
                            bitmap != null -> Image(
                                bitmap = bitmap!!.asImageBitmap(),
                                contentDescription = title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            else -> Icon(
                                imageVector = placeholderIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = badgeIcon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = actionLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun RegistrationStepCard(
    stepBadge: String,
    title: String,
    isComplete: Boolean,
    validTint: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
        border = BorderStroke(
            1.dp,
            if (isComplete) validTint.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AuthSectionStepHeader(
                    stepBadge = stepBadge,
                    title = title
                )
                if (isComplete) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = validTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            content()
        }
    }
}
