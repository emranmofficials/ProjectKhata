package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ProjectType
import com.example.ui.components.GeofenceLocationPicker
import com.example.ui.theme.*
import com.example.ui.viewmodel.ContractorViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.BanglaFormatter
import java.util.Calendar

/**
 * Reusable full-screen Input Form to capture Project Details:
 * - Project Name
 * - Site Location (Address, GPS Coordinates, Geofence radius)
 * - Start Date (Interactive DatePicker)
 * - Project Type (Sqft, Fixed Contract, Daily Wage)
 * - Client Name & Bangladeshi Mobile
 * - Estimated Area/Value & Rates
 *
 * Saves directly into the local Room database via ContractorViewModel & ProjectKhataRepository.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectInputFormScreen(
    uiState: UiState,
    viewModel: ContractorViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useEnglish = uiState.isEnglishLanguage
    val useEnglishNums = uiState.isEnglishNumerals

    // Form Field States
    var name by remember { mutableStateOf("") }
    var projectType by remember { mutableStateOf(ProjectType.SQFT) }
    var address by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf(BanglaFormatter.todayIsoDate()) }
    var latitude by remember { mutableStateOf(23.8103) }
    var longitude by remember { mutableStateOf(90.4125) }
    var geofenceRadius by remember { mutableStateOf(150) }
    var clientName by remember { mutableStateOf("") }
    var clientMobile by remember { mutableStateOf("") }
    var totalAreaOrValue by remember { mutableStateOf("") }
    var rateOrMilestone by remember { mutableStateOf("") }

    // Validation
    val isFormValid = name.isNotBlank() &&
            address.isNotBlank() &&
            startDate.isNotBlank() &&
            clientName.isNotBlank() &&
            clientMobile.trim().length >= 11

    // DatePicker setup
    val calendar = Calendar.getInstance()
    val dateParts = startDate.split("-")
    val initialYear = dateParts.getOrNull(0)?.toIntOrNull() ?: calendar.get(Calendar.YEAR)
    val initialMonth = (dateParts.getOrNull(1)?.toIntOrNull()?.minus(1)) ?: calendar.get(Calendar.MONTH)
    val initialDay = dateParts.getOrNull(2)?.toIntOrNull() ?: calendar.get(Calendar.DAY_OF_MONTH)

    val datePickerDialog = remember {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val mStr = String.format("%02d", month + 1)
                val dStr = String.format("%02d", dayOfMonth)
                startDate = "$year-$mStr-$dStr"
            },
            initialYear,
            initialMonth,
            initialDay
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (useEnglish) "New Project Entry" else "নতুন প্রজেক্ট অন্তর্ভুক্তি",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_button_project_form")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = if (useEnglish) "Back" else "ফিরে যান"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = TextPrimary,
                    navigationIconContentColor = TextPrimary
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    Button(
                        onClick = {
                            if (isFormValid) {
                                viewModel.createProject(
                                    name = name.trim(),
                                    type = projectType,
                                    siteAddress = address.trim(),
                                    latitude = latitude,
                                    longitude = longitude,
                                    geofenceRadius = geofenceRadius,
                                    clientName = clientName.trim(),
                                    clientMobile = clientMobile.trim(),
                                    totalAreaOrValue = totalAreaOrValue.toDoubleOrNull() ?: 0.0,
                                    rateOrMilestones = rateOrMilestone.toDoubleOrNull() ?: 0.0,
                                    startDate = startDate,
                                    onSuccess = onNavigateBack
                                )
                            }
                        },
                        enabled = isFormValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyPrimary,
                            disabledContainerColor = Color(0xFFCBD5E1)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("submit_project_form_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (useEnglish) "Save Project in Room DB" else "প্রজেক্ট সংরক্ষণ করুন (Room DB)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Header Description
            Text(
                text = if (useEnglish)
                    "Enter the project's name, site location, start date, and client details below. Information is persistently stored in the on-device Room SQLite database."
                else
                    "প্রজেক্টের নাম, সাইট লোকেশন, শুরুর তারিখ এবং ক্লায়েন্টের বিবরণ লিখুন। তথ্যগুলো ডিভাইসের লোকাল Room ডাটাবেসে স্থায়ীভাবে সংরক্ষিত হবে।",
                fontSize = 13.sp,
                color = TextSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Section 1: General Info & Start Date
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderLight)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Apartment,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (useEnglish) "1. Project Details & Start Date" else "১. প্রজেক্টের নাম ও শুরুর তারিখ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Project Name
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (useEnglish) "Project Name *" else "প্রজেক্টের নাম *") },
                        placeholder = { Text(if (useEnglish) "e.g., Green Valley Residency" else "যেমন: পদ্মা ব্রিজ সংযোগ সড়ক") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_project_name")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Start Date (Interactive DatePicker Field)
                    OutlinedTextField(
                        value = BanglaFormatter.formatBanglaDate(startDate, useEnglishNums),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (useEnglish) "Start Date *" else "কাজের শুরুর তারিখ *") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = "তারিখ বাছুন",
                                tint = NavyPrimary
                            )
                        },
                        trailingIcon = {
                            IconButton(onClick = { datePickerDialog.show() }) {
                                Icon(Icons.Default.DateRange, contentDescription = "তারিখ পরিবর্তন", tint = NavyPrimary)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { datePickerDialog.show() }
                            .testTag("input_start_date")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Contract Type Segmented Chips
                    Text(
                        text = if (useEnglish) "Contract Type *" else "কন্ট্রাক্ট বা কাজের ধরন *",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ProjectType.values().forEach { type ->
                            FilterChip(
                                selected = projectType == type,
                                onClick = { projectType = type },
                                label = { Text(type.banglaLabel, fontSize = 13.sp) },
                                leadingIcon = if (projectType == type) {
                                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Section 2: Location & Geofence
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderLight)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (useEnglish) "2. Site Location & Geofence" else "২. সাইটের ঠিকানা ও অবস্থান",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Site Address Text Input
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text(if (useEnglish) "Site Physical Address *" else "সাইটের বিস্তারিত ঠিকানা *") },
                        placeholder = { Text(if (useEnglish) "Plot, Road, Area, City" else "প্লট, রোড নম্বর, এলাকা, জেলা") },
                        leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = TextMuted) },
                        minLines = 2,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_site_address")
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Interactive Geofence Map Picker
                    GeofenceLocationPicker(
                        latitude = latitude,
                        longitude = longitude,
                        radiusMeters = geofenceRadius,
                        onLocationChanged = { lat, lon ->
                            latitude = lat
                            longitude = lon
                        },
                        onRadiusChanged = { geofenceRadius = it },
                        useEnglish = useEnglish
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Section 3: Client Information
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(BorderLight)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = NavyPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (useEnglish) "3. Client Contact Details" else "৩. ক্লায়েন্টের বিবরণ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyPrimary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (useEnglish)
                            "Existing clients are automatically linked by mobile number without duplicating."
                        else
                            "মোবাইল নম্বর আগে ডাটাবেসে থাকলে বিদ্যমান ক্লায়েন্ট প্রোফাইলের সাথে সরাসরি যুক্ত হবে।",
                        fontSize = 11.sp,
                        color = TextMuted
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text(if (useEnglish) "Client Name *" else "ক্লায়েন্টের নাম *") },
                        placeholder = { Text("যেমন: ইঞ্জিনিয়ার তানভীর চৌধুরী") },
                        leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = TextMuted) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_client_name")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = clientMobile,
                        onValueChange = { clientMobile = it },
                        label = { Text(if (useEnglish) "Client Mobile (11 digits) *" else "ক্লায়েন্টের মোবাইল (১১ সংখ্যা) *") },
                        placeholder = { Text("017XXXXXXXX") },
                        leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = TextMuted) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_client_mobile")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Financial metrics based on project type
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = totalAreaOrValue,
                            onValueChange = { totalAreaOrValue = it },
                            label = {
                                Text(
                                    when (projectType) {
                                        ProjectType.SQFT -> if (useEnglish) "Total Area (sqft)" else "মোট এরিয়া (sqft)"
                                        ProjectType.CONTRACT -> if (useEnglish) "Total Contract (৳)" else "চুক্তি মূল্য (৳)"
                                        ProjectType.ROJ -> if (useEnglish) "Estimated Budget (৳)" else "বাজেট (৳)"
                                    }
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = rateOrMilestone,
                            onValueChange = { rateOrMilestone = it },
                            label = {
                                Text(
                                    when (projectType) {
                                        ProjectType.SQFT -> if (useEnglish) "Rate/sqft (৳)" else "প্রতি sqft দর (৳)"
                                        ProjectType.CONTRACT -> if (useEnglish) "Milestones Count" else "মাইলস্টোন সংখ্যা"
                                        ProjectType.ROJ -> if (useEnglish) "Est. Days" else "সম্ভাব্য দিন"
                                    }
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}
