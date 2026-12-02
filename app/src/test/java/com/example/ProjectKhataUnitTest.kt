package com.example

import com.example.data.model.ProjectType
import com.example.util.BanglaFormatter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectKhataUnitTest {

    @Test
    fun testBanglaNumeralFormatting() {
        assertEquals("০", BanglaFormatter.toBanglaDigits(0, false))
        assertEquals("১২৩৪৫", BanglaFormatter.toBanglaDigits(12345, false))
        assertEquals("12345", BanglaFormatter.toBanglaDigits(12345, true))
    }

    @Test
    fun testCurrencyFormatting() {
        val taka = BanglaFormatter.formatTaka(12500.0, false)
        assertTrue(taka.startsWith("৳"))
        assertTrue(taka.contains("১২,৫০০"))
    }

    @Test
    fun testGeofenceDistanceCalculation() {
        // Co-located coordinates should be ~0 meters
        val dist = BanglaFormatter.computeDistanceMeters(23.8103, 90.4125, 23.8103, 90.4125)
        assertEquals(0.0, dist, 1.0)

        // Point ~110m away
        val distFar = BanglaFormatter.computeDistanceMeters(23.8103, 90.4125, 23.8113, 90.4125)
        assertTrue(distFar > 50.0)
    }

    @Test
    fun testProjectTypeLabels() {
        assertEquals("স্কয়ার ফিট", ProjectType.SQFT.banglaLabel)
        assertEquals("চুক্তি", ProjectType.CONTRACT.banglaLabel)
        assertEquals("রোজ", ProjectType.ROJ.banglaLabel)
    }

    @Test
    fun testProjectStartDateField() {
        val project = com.example.data.model.ProjectEntity(
            id = "test_p1",
            name = "টানা ব্রিজ সাইট",
            type = ProjectType.CONTRACT,
            siteAddress = "মিরপুর-১২, ঢাকা",
            latitude = 23.82,
            longitude = 90.36,
            clientId = "c1",
            startDate = "2026-11-10"
        )
        assertEquals("2026-11-10", project.startDate)
    }

    @Test
    fun testLocalProjectEntity() {
        val localProj = com.example.data.local.Project(
            id = "proj_local_01",
            name = "বসুন্ধরা আবাসিক টাওয়ার",
            projectType = ProjectType.SQFT,
            locationAddress = "ব্লক-ডি, বসুন্ধরা, ঢাকা",
            latitude = 23.8151,
            longitude = 90.4255,
            geofenceRadius = 150,
            clientName = "ইঞ্জিঃ এনামুল হক",
            clientMobile = "01819283746",
            status = com.example.data.model.ProjectStatus.ACTIVE
        )
        assertEquals("বসুন্ধরা আবাসিক টাওয়ার", localProj.name)
        assertEquals(150, localProj.geofenceRadius)
        assertEquals("01819283746", localProj.clientMobile)
        assertEquals("ব্লক-ডি, বসুন্ধরা, ঢাকা", localProj.locationAddress)
    }

    @Test
    fun testProjectViewModelLogic() {
        val dummyList = mutableListOf<com.example.data.local.Project>()
        val fakeDao = object : com.example.data.local.ProjectDao {
            override fun getAllProjects(): kotlinx.coroutines.flow.Flow<List<com.example.data.local.Project>> {
                return kotlinx.coroutines.flow.flowOf(dummyList)
            }
            override fun getProjectById(id: String): kotlinx.coroutines.flow.Flow<com.example.data.local.Project?> {
                return kotlinx.coroutines.flow.flowOf(dummyList.find { it.id == id })
            }
            override suspend fun insertProject(project: com.example.data.local.Project) {
                dummyList.add(project)
            }
            override suspend fun updateProject(project: com.example.data.local.Project) {
                val index = dummyList.indexOfFirst { it.id == project.id }
                if (index != -1) dummyList[index] = project
            }
            override suspend fun deleteProject(project: com.example.data.local.Project) {
                dummyList.removeIf { it.id == project.id }
            }
            override fun getProjectsByStatus(status: com.example.data.model.ProjectStatus): kotlinx.coroutines.flow.Flow<List<com.example.data.local.Project>> {
                return kotlinx.coroutines.flow.flowOf(dummyList.filter { it.status == status })
            }
        }

        val viewModel = com.example.ui.viewmodel.ProjectViewModel(fakeDao)
        viewModel.addProject(
            name = "পদ্মা রিসোর্ট",
            locationAddress = "মাওয়াঘাট, মুন্সিগঞ্জ",
            clientName = "জিয়াউল হক",
            clientMobile = "01712345678"
        )
        // Verify state initialization
        assertEquals(null, viewModel.uiState.value.selectedFilterStatus)
    }

    @Test
    fun testWorkerEntityAndDao() {
        val worker = com.example.data.local.Worker(
            id = "w_001",
            name = "মোঃ কালাম মিয়া",
            contactInfo = "01730000001",
            dailyWageRate = 950.0,
            associatedProjectId = "proj_01",
            designation = "রাজমিস্ত্রি"
        )
        assertEquals("মোঃ কালাম মিয়া", worker.name)
        assertEquals("01730000001", worker.contactInfo)
        assertEquals(950.0, worker.dailyWageRate, 0.01)
        assertEquals("proj_01", worker.associatedProjectId)
        assertEquals("রাজমিস্ত্রি", worker.designation)
    }

    @Test
    fun testUiStateLoadingAndShimmerStates() {
        val state = com.example.ui.viewmodel.UiState(
            isLoading = true,
            isProjectsLoading = true,
            isEntriesLoading = true
        )
        assertTrue(state.isLoading)
        assertTrue(state.isProjectsLoading)
        assertTrue(state.isEntriesLoading)

        val updated = state.copy(isLoading = false, isProjectsLoading = false, isEntriesLoading = false)
        org.junit.Assert.assertFalse(updated.isLoading)
        org.junit.Assert.assertFalse(updated.isProjectsLoading)
        org.junit.Assert.assertFalse(updated.isEntriesLoading)
    }

    @Test
    fun testFiveTabNavigationStateAndStacks() {
        val navState = com.example.ui.components.TabNavigationState()
        assertEquals(com.example.ui.components.ContractorTab.HOME, navState.currentTab)
        org.junit.Assert.assertFalse(navState.canHandleBack)

        // Push a sub-route on Projects tab
        navState.pushSubRoute(com.example.ui.components.ContractorTab.PROJECTS, "project_details:p1")
        assertEquals(com.example.ui.components.ContractorTab.PROJECTS, navState.currentTab)
        assertEquals("project_details:p1", navState.getCurrentSubRoute(com.example.ui.components.ContractorTab.PROJECTS))
        assertTrue(navState.canHandleBack)

        // Switch to More tab and push "approvals"
        navState.pushSubRoute(com.example.ui.components.ContractorTab.MORE, "approvals")
        assertEquals(com.example.ui.components.ContractorTab.MORE, navState.currentTab)
        assertEquals("approvals", navState.getCurrentSubRoute(com.example.ui.components.ContractorTab.MORE))

        // Verify Projects tab still retains its own internal stack while user is on More tab
        assertEquals("project_details:p1", navState.getCurrentSubRoute(com.example.ui.components.ContractorTab.PROJECTS))

        // Verify each tab has its own independent LazyListState instance
        org.junit.Assert.assertNotSame(
            navState.getListState(com.example.ui.components.ContractorTab.PROJECTS),
            navState.getListState(com.example.ui.components.ContractorTab.MORE)
        )

        // First Back press pops More tab's internal stack ("approvals" -> "root"), staying on More tab
        assertTrue(navState.handleBack())
        assertEquals(com.example.ui.components.ContractorTab.MORE, navState.currentTab)
        assertEquals("root", navState.getCurrentSubRoute(com.example.ui.components.ContractorTab.MORE))

        // Second Back press unwinds tab history from More -> Projects (where "project_details:p1" is still on stack!)
        assertTrue(navState.handleBack())
        assertEquals(com.example.ui.components.ContractorTab.PROJECTS, navState.currentTab)
        assertEquals("project_details:p1", navState.getCurrentSubRoute(com.example.ui.components.ContractorTab.PROJECTS))

        // Third Back press pops Projects tab's internal stack ("project_details:p1" -> "root")
        assertTrue(navState.handleBack())
        assertEquals(com.example.ui.components.ContractorTab.PROJECTS, navState.currentTab)
        assertEquals("root", navState.getCurrentSubRoute(com.example.ui.components.ContractorTab.PROJECTS))

        // Fourth Back press returns to Home tab
        assertTrue(navState.handleBack())
        assertEquals(com.example.ui.components.ContractorTab.HOME, navState.currentTab)
        org.junit.Assert.assertFalse(navState.canHandleBack)
    }

    @Test
    fun testWorkerDetailsProfileWageAndHalfDayCalculation() {
        val details = com.example.data.model.MemberDetails(
            id = "w_1",
            name = "আব্দুল করিম",
            role = "worker",
            designationId = "d_1",
            designationName = "রাজমিস্ত্রি",
            mobile = "01810000001",
            isActive = true,
            hasLoggedIn = true,
            profilePhotoUrl = null,
            dailyWage = 900.0,
            overtimeRate = 120.0,
            totalEarnedWage = 12750.0,
            totalPaidWage = 9500.0,
            attendanceHistory = emptyList(),
            paymentHistory = emptyList()
        )

        // ১. প্রোফাইল, দৈনিক মজুরি, ওভারটাইম হার ও অর্ধদিবসের মজুরি (= দৈনিক মজুরির অর্ধেক)
        assertEquals("worker", details.role)
        assertEquals("আ", details.avatarInitial)
        assertEquals(900.0, details.dailyWage, 0.01)
        assertEquals(120.0, details.overtimeRate, 0.01)
        assertEquals(450.0, details.halfDayWage, 0.01)
        assertEquals(3250.0, details.remainingDueWage, 0.01)
        assertEquals("৯০০", BanglaFormatter.toBanglaDigits(details.dailyWage.toInt(), false))
        assertEquals("১২০", BanglaFormatter.toBanglaDigits(details.overtimeRate.toInt(), false))
        assertEquals("৪৫০", BanglaFormatter.toBanglaDigits(details.halfDayWage.toInt(), false))
    }

    @Test
    fun testWorkerDetailsAttendanceRowsHaveProjectAndStatusChipsWithoutPermanentProjectList() {
        // ৩. স্থায়ী প্রজেক্ট তালিকা নেই: MemberDetails ক্লাসে কোনো permanent/assigned projects প্রপার্টি নেই;
        // প্রজেক্ট শুধুমাত্র হাজিরার সারিতে (WorkerAttendanceRecord.projectName) থাকে।
        val memberFieldNames = com.example.data.model.MemberDetails::class.java.declaredFields.map { it.name }
        org.junit.Assert.assertFalse(memberFieldNames.contains("assignedProjects"))
        org.junit.Assert.assertFalse(memberFieldNames.contains("permanentProjects"))

        // ২. হাজিরার সারিতে প্রজেক্ট ও স্ট্যাটাস চিপ (উপস্থিত/অর্ধদিবস/অনুপস্থিত/ওভারটাইম, GPS ও অনুমোদন স্ট্যাটাস)
        val records = listOf(
            com.example.data.model.WorkerAttendanceRecord(
                id = "att_1",
                date = "2026-10-31",
                projectId = "p1",
                projectName = "বসুন্ধরা আবাসিক ভবন",
                status = com.example.data.model.AttendanceStatus.PRESENT,
                overtimeHours = 2.0,
                gpsStatus = com.example.data.model.GpsStatus.ACCURATE,
                approvalStatus = com.example.data.model.ApprovalStatus.APPROVED,
                earnedWage = 1140.0
            ),
            com.example.data.model.WorkerAttendanceRecord(
                id = "att_2",
                date = "2026-10-30",
                projectId = "p2",
                projectName = "উত্তরা কমার্শিয়াল কমপ্লেক্স",
                status = com.example.data.model.AttendanceStatus.HALF_DAY,
                overtimeHours = 0.0,
                gpsStatus = com.example.data.model.GpsStatus.OUTSIDE_SITE,
                approvalStatus = com.example.data.model.ApprovalStatus.PENDING,
                earnedWage = 450.0
            ),
            com.example.data.model.WorkerAttendanceRecord(
                id = "att_3",
                date = "2026-10-29",
                projectId = "p1",
                projectName = "বসুন্ধরা আবাসিক ভবন",
                status = com.example.data.model.AttendanceStatus.ABSENT,
                overtimeHours = 0.0,
                gpsStatus = com.example.data.model.GpsStatus.NOT_FOUND,
                approvalStatus = com.example.data.model.ApprovalStatus.REJECTED,
                earnedWage = 0.0
            )
        )

        assertEquals("৩১ অক্টোবর ২০২৬", BanglaFormatter.formatBanglaDate(records[0].date, false))
        assertEquals("বসুন্ধরা আবাসিক ভবন", records[0].projectName)
        assertEquals("উপস্থিত", records[0].status.banglaLabel)
        assertEquals("সঠিক", records[0].gpsStatus.banglaLabel)
        assertEquals("অনুমোদিত", records[0].approvalStatus.banglaLabel)

        assertEquals("উত্তরা কমার্শিয়াল কমপ্লেক্স", records[1].projectName)
        assertEquals("অর্ধদিবস", records[1].status.banglaLabel)
        assertEquals("সাইটের বাইরে", records[1].gpsStatus.banglaLabel)
        assertEquals("অপেক্ষমাণ", records[1].approvalStatus.banglaLabel)

        assertEquals("অনুপস্থিত", records[2].status.banglaLabel)
        assertEquals("পাওয়া যায়নি", records[2].gpsStatus.banglaLabel)
        assertEquals("প্রত্যাখ্যাত", records[2].approvalStatus.banglaLabel)

        val details = com.example.data.model.MemberDetails(
            id = "w_1",
            name = "আব্দুল করিম",
            role = "worker",
            designationId = "d_1",
            designationName = "রাজমিস্ত্রি",
            mobile = "01810000001",
            isActive = true,
            hasLoggedIn = true,
            profilePhotoUrl = null,
            dailyWage = 900.0,
            overtimeRate = 120.0,
            totalEarnedWage = 1590.0,
            totalPaidWage = 1000.0,
            attendanceHistory = records,
            paymentHistory = emptyList()
        )

        val allTimeStats = details.statsForPeriod(
            period = com.example.data.model.WorkerTimePeriod.ALL_TIME,
            referenceDate = "2026-10-31"
        )
        assertEquals(1, allTimeStats.presentDays)
        assertEquals(1, allTimeStats.halfDays)
        assertEquals(1, allTimeStats.absentDays)
        assertEquals(2.0, allTimeStats.overtimeHours, 0.01)
    }

    @Test
    fun testDeactivateDialogPasswordResetAndMobileEditLockAndEmptyAttendance() {
        // ৪. নিষ্ক্রিয় করতে নিশ্চিতকরণ বার্তা ও পাসওয়ার্ড রিসেট বার্তা
        assertEquals(
            "এই ব্যক্তি লগইন করতে পারবেন না এবং নতুন এন্ট্রিতে দেখাবেন না। পুরোনো হিসাব থাকবে।",
            com.example.util.ContractorStrings.DEACTIVATE_DIALOG_MESSAGE
        )
        assertEquals(
            "পাসওয়ার্ড মোবাইলের শেষ ৬ সংখ্যায় ফিরবে এবং পরের লগইনে পরিবর্তন বাধ্যতামূলক হবে।",
            com.example.util.ContractorStrings.PASSWORD_RESET_DIALOG_MESSAGE
        )
        assertEquals(
            "পাসওয়ার্ড রিসেট হয়েছে।",
            com.example.util.ContractorStrings.PASSWORD_RESET_SUCCESS
        )

        // ৫. লগইন হয়ে গেলে মোবাইল সম্পাদনা নিষ্ক্রিয় নিয়ম
        val loggedInWorker = com.example.data.model.WorkerEntity(
            id = "w_1",
            name = "আব্দুল করিম",
            mobile = "01810000001",
            designationId = "d_1",
            hasLoggedIn = true
        )
        val newWorkerBeforeLogin = com.example.data.model.WorkerEntity(
            id = "w_2",
            name = "রহিম শেখ",
            mobile = "01810000002",
            designationId = "d_1",
            hasLoggedIn = false
        )
        val canEditMobileForLoggedIn = !loggedInWorker.hasLoggedIn
        val canEditMobileBeforeFirstLogin = !newWorkerBeforeLogin.hasLoggedIn
        org.junit.Assert.assertFalse(canEditMobileForLoggedIn)
        assertTrue(canEditMobileBeforeFirstLogin)
        assertEquals("লগইন হয়েছে", com.example.util.ContractorStrings.LOGIN_DONE)

        // ৬. হাজিরা খালি থাকলে বার্তা
        assertEquals("এখনো কোনো হাজিরা নেই।", com.example.util.ContractorStrings.EMPTY_ATTENDANCE)
    }

    @Test
    fun testProfessionalWorkerRegistrationFieldsAndMemberDetailsMapping() {
        val desig = com.example.data.model.DesignationEntity(
            id = "desig_2",
            nameBengali = "রাজমিস্ত্রি (Mason)",
            nameEnglish = "Mason",
            dailyWage = 950.0,
            hourlyOvertimeRate = 140.0,
            halfDayRatio = 0.5
        )
        val worker = com.example.data.model.WorkerEntity(
            id = "w_pro_1",
            name = "মোঃ কালাম মিয়া",
            mobile = "01730000001",
            designationId = desig.id,
            isSupervisor = false,
            isActive = true,
            hasLoggedIn = false,
            fatherName = "মৃত আলহাজ্ব করিম উদ্দিন",
            nidNumber = "1989269481203",
            bloodGroup = "O+",
            emergencyContactName = "রহিমা বেগম (স্ত্রী)",
            emergencyContactPhone = "01730000099",
            presentAddress = "কুড়িল বিশ্বরোড, ভাটারা, ঢাকা",
            permanentAddress = "পীরগঞ্জ, রংপুর",
            skillLevel = "ওস্তাদ / সিনিয়র",
            experienceYears = 9,
            joiningDate = "2026-01-15",
            paymentMethodPreference = "বিকাশ (bKash)",
            paymentAccountNumber = "01730000001",
            specialNotes = "গাঁথুনি, প্লাস্টার ও টাইলস ফিনিশিংয়ে বিশেষ পারদর্শী"
        )

        val details = com.example.data.repository.ProjectKhataRepository.buildMemberDetails(
            worker = worker,
            designations = listOf(desig),
            projects = emptyList(),
            attendances = emptyList(),
            payments = emptyList(),
            allocations = emptyList()
        )

        assertEquals("মৃত আলহাজ্ব করিম উদ্দিন", details.fatherName)
        assertEquals("1989269481203", details.nidNumber)
        assertEquals("O+", details.bloodGroup)
        assertEquals("রহিমা বেগম (স্ত্রী)", details.emergencyContactName)
        assertEquals("01730000099", details.emergencyContactPhone)
        assertEquals("কুড়িল বিশ্বরোড, ভাটারা, ঢাকা", details.presentAddress)
        assertEquals("পীরগঞ্জ, রংপুর", details.permanentAddress)
        assertEquals("ওস্তাদ / সিনিয়র", details.skillLevel)
        assertEquals(9, details.experienceYears)
        assertEquals("বিকাশ (bKash)", details.paymentMethodPreference)
        assertEquals("01730000001", details.paymentAccountNumber)
        assertEquals(950.0, details.dailyWage, 0.01)
        assertEquals(475.0, details.halfDayWage, 0.01)
    }

    @Test
    fun testDashboardSummaryMetricsAndExpenditureTotal() {
        val summary = com.example.data.model.DashboardSummary(
            activeProjectsCount = 2,
            totalProjectsCount = 3,
            totalWorkersCount = 6,
            activeWorkersCount = 6,
            activeSupervisorsCount = 2,
            materialsExpenditure = 424000.0,
            wagePaymentsExpenditure = 8500.0,
            siteExpensesExpenditure = 1850.0
        )

        assertEquals(2, summary.activeProjectsCount)
        assertEquals(3, summary.totalProjectsCount)
        assertEquals(6, summary.totalWorkersCount)
        assertEquals(434350.0, summary.totalSiteExpenditure, 0.01)

        val uiState = com.example.ui.viewmodel.UiState(dashboardSummary = summary)
        assertEquals(434350.0, uiState.dashboardSummary.totalSiteExpenditure, 0.01)
    }

    @Test
    fun testPasswordHasherSaltedVerificationAndUniqueSalts() {
        val hash1 = com.example.util.PasswordHasher.hashPassword("Khata@2026")
        val hash2 = com.example.util.PasswordHasher.hashPassword("Khata@2026")

        // Each hash uses a fresh cryptographically random salt
        org.junit.Assert.assertNotEquals(hash1.saltHex, hash2.saltHex)
        org.junit.Assert.assertNotEquals(hash1.hashHex, hash2.hashHex)

        // Verification succeeds for correct password and fails for wrong password
        assertTrue(com.example.util.PasswordHasher.verifyPassword("Khata@2026", hash1.saltHex, hash1.hashHex))
        assertTrue(com.example.util.PasswordHasher.verifyPassword("Khata@2026", hash2.saltHex, hash2.hashHex))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.verifyPassword("WrongPass", hash1.saltHex, hash1.hashHex))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.verifyPassword("Khata@2026", "", hash1.hashHex))
    }

    @Test
    fun testBangladeshiMobileEmailAndPasswordStrengthValidation() {
        // Normalization handles Bengali digits and +880 prefix
        assertEquals("01712345678", com.example.util.PasswordHasher.normalizeBangladeshiMobile("০১৭১২৩৪৫৬৭৮"))
        assertEquals("01819283746", com.example.util.PasswordHasher.normalizeBangladeshiMobile("+8801819283746"))

        // Valid BD mobile numbers
        assertTrue(com.example.util.PasswordHasher.isValidBangladeshiMobile("01712345678"))
        assertTrue(com.example.util.PasswordHasher.isValidBangladeshiMobile("০১৯১২৩৪৫৬০১"))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.isValidBangladeshiMobile("01212345678"))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.isValidBangladeshiMobile("01712345"))

        // Optional email validation
        assertTrue(com.example.util.PasswordHasher.isValidOptionalEmail(""))
        assertTrue(com.example.util.PasswordHasher.isValidOptionalEmail("contractor@khanbuilders.com"))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.isValidOptionalEmail("not-an-email"))

        // Password strength scoring
        assertEquals(0, com.example.util.PasswordHasher.passwordStrengthScore("12345"))
        assertEquals(1, com.example.util.PasswordHasher.passwordStrengthScore("123456"))
        assertEquals(2, com.example.util.PasswordHasher.passwordStrengthScore("khata123"))
        assertEquals(3, com.example.util.PasswordHasher.passwordStrengthScore("Khata@2026"))
    }

    @Test
    fun testAuthUiStateAndMustChangePasswordFlag() {
        val defaultState = com.example.ui.viewmodel.UiState()
        org.junit.Assert.assertFalse(defaultState.isAuthenticated)
        assertEquals(null, defaultState.currentAccount)

        val hashed = com.example.util.PasswordHasher.hashPassword("000002")
        val account = com.example.data.model.AuthAccountEntity(
            id = "auth_w2",
            mobile = "01730000002",
            fullName = "আব্দুর রহিম",
            role = com.example.data.model.AppRole.WORKER,
            linkedEntityId = "w_2",
            passwordSalt = hashed.saltHex,
            passwordHash = hashed.hashHex,
            mustChangePassword = true,
            isActive = true
        )
        val loggedInState = defaultState.copy(
            isAuthenticated = true,
            isAuthChecking = false,
            currentAccount = account,
            activeRole = account.role
        )
        assertTrue(loggedInState.isAuthenticated)
        assertEquals(com.example.data.model.AppRole.WORKER, loggedInState.activeRole)
        assertTrue(loggedInState.currentAccount?.mustChangePassword == true)
    }

    @Test
    fun testPrdContractorOrganizationAndInitialPasswordPolicy() {
        // PRD CT-01 / CT-A2: Contractor registers with 1 organization profile
        val organization = com.example.data.model.OrganizationEntity(
            id = "org_1",
            name = "মেসার্স পদ্মা কন্সট্রাকশন",
            address = "উত্তরা সেক্টর-১১, ঢাকা",
            phone = "০২-৯৯৮৮৭৭৬",
            contractorName = "মোঃ রফিকুল ইসলাম",
            contractorMobile = "01755667788",
            isSetupComplete = true
        )
        assertTrue(organization.isSetupComplete)
        assertTrue(com.example.util.PasswordHasher.isValidBangladeshiMobile(organization.contractorMobile))

        // PRD CT-06 / CT-09 / CT-W2: Provisioned workers/clients receive initial password = last 6 digits (hashed)
        val clientMobile = "01819283746"
        val initialSecret = clientMobile.takeLast(6)
        val hashed = com.example.util.PasswordHasher.hashPassword(initialSecret)
        assertTrue(com.example.util.PasswordHasher.verifyPassword("283746", hashed.saltHex, hashed.hashHex))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.verifyPassword("000000", hashed.saltHex, hashed.hashHex))

        // Contractor Email Login validation & normalization
        assertEquals("contractor@khanbuilders.com", com.example.util.PasswordHasher.normalizeEmail("  Contractor@KhanBuilders.com "))
        assertTrue(com.example.util.PasswordHasher.isValidRequiredEmail("contractor@khanbuilders.com"))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.isValidRequiredEmail(""))
        org.junit.Assert.assertFalse(com.example.util.PasswordHasher.isValidRequiredEmail("invalid-email"))
    }

    @Test
    fun testCreateProjectFormParserAndPrdEntityFields() {
        // Bengali & English numeric parsing with commas and Taka symbol
        assertEquals(450.0, com.example.ui.screens.ProjectFormInputParser.parseLocalizedDouble("৪৫০")!!, 0.01)
        assertEquals(2500000.0, com.example.ui.screens.ProjectFormInputParser.parseLocalizedDouble("৳ ২৫,০০,০০০")!!, 0.01)
        assertEquals(4500.5, com.example.ui.screens.ProjectFormInputParser.parseLocalizedDouble("4,500.5")!!, 0.01)
        assertEquals(null, com.example.ui.screens.ProjectFormInputParser.parseLocalizedDouble("   "))
        assertEquals(12, com.example.ui.screens.ProjectFormInputParser.parseLocalizedInt("১২"))

        // Client phone normalization supporting 10-digit entry after +880 pill and Bengali digits
        assertEquals("01712345678", com.example.ui.screens.ProjectFormInputParser.normalizeClientPhoneInput("1712345678"))
        assertEquals("01712345678", com.example.ui.screens.ProjectFormInputParser.normalizeClientPhoneInput("১৭১২৩৪৫৬৭৮"))
        assertEquals("01819283746", com.example.ui.screens.ProjectFormInputParser.normalizeClientPhoneInput("+8801819283746"))
        assertEquals("01911223344", com.example.ui.screens.ProjectFormInputParser.normalizeClientPhoneInput("০১৯১১২২৩৩৪৪"))

        // PRD Create Project v7 Entity fields
        val project = com.example.data.model.ProjectEntity(
            id = "p_prd_1",
            name = "রূপালী টাওয়ার ও কমার্শিয়াল স্পেস",
            type = ProjectType.CONTRACT,
            siteAddress = "প্লট-১২, রোড-৫, উত্তরা, ঢাকা",
            latitude = 23.8759,
            longitude = 90.3795,
            geofenceRadiusMeters = 150,
            clientId = "c_prd_1",
            totalEstimatedAreaOrValue = 2500000.0,
            startDate = "2026-11-29",
            projectCategory = "বাণিজ্যিক টাওয়ার",
            expectedEndDate = "2027-11-29",
            estimatedBudget = 2800000.0,
            advancePaymentAmount = 500000.0,
            milestoneTerms = "ফাউন্ডেশনে ৩০%, ছাদ ঢালাইয়ে ৪০%, হ্যান্ডওভারে ৩০%",
            dailyWorkerCountEstimate = 15,
            overtimeHourlyRate = 120.0
        )
        assertEquals("বাণিজ্যিক টাওয়ার", project.projectCategory)
        assertEquals("2027-11-29", project.expectedEndDate)
        assertEquals(2800000.0, project.estimatedBudget, 0.01)
        assertEquals(500000.0, project.advancePaymentAmount, 0.01)
        assertEquals(15, project.dailyWorkerCountEstimate)
        assertEquals(120.0, project.overtimeHourlyRate, 0.01)

        val client = com.example.data.model.ClientEntity(
            id = "c_prd_1",
            name = "মোঃ আব্দুল লতিফ",
            mobile = "01712345678",
            email = "latif@example.com",
            address = "ধানমন্ডি-২৭, ঢাকা"
        )
        assertEquals("ধানমন্ডি-২৭, ঢাকা", client.address)
    }

    @Test
    fun testMaterialScopeAndClientLaborBillingRules() {
        // MaterialScope labels
        assertEquals("মালামাল সহ", com.example.data.model.MaterialScope.WITH_MATERIALS.banglaLabel)
        assertEquals("মালামাল ছাড়া", com.example.data.model.MaterialScope.WITHOUT_MATERIALS.banglaLabel)

        // LaborBillingMode labels
        assertEquals("মাথা পিছু", com.example.data.model.LaborBillingMode.PER_HEAD.banglaLabel)
        assertEquals("সেটেলমেন্ট", com.example.data.model.LaborBillingMode.SETTLEMENT.banglaLabel)

        // SQFT and CONTRACT strictly require PER_HEAD or SETTLEMENT; ROJ does not
        assertTrue(com.example.ui.screens.ProjectContractScopeRules.requiresLaborBillingMode(ProjectType.SQFT))
        assertTrue(com.example.ui.screens.ProjectContractScopeRules.requiresLaborBillingMode(ProjectType.CONTRACT))
        org.junit.Assert.assertFalse(com.example.ui.screens.ProjectContractScopeRules.requiresLaborBillingMode(ProjectType.ROJ))

        org.junit.Assert.assertFalse(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingSelectionValid(ProjectType.SQFT, null)
        )
        org.junit.Assert.assertFalse(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingSelectionValid(ProjectType.CONTRACT, null)
        )
        assertTrue(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingSelectionValid(
                ProjectType.SQFT,
                com.example.data.model.LaborBillingMode.PER_HEAD
            )
        )
        assertTrue(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingSelectionValid(
                ProjectType.CONTRACT,
                com.example.data.model.LaborBillingMode.SETTLEMENT
            )
        )
        assertTrue(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingSelectionValid(ProjectType.ROJ, null)
        )

        // Resolution enforces NOT_APPLICABLE for ROJ
        assertEquals(
            com.example.data.model.LaborBillingMode.NOT_APPLICABLE,
            com.example.ui.screens.ProjectContractScopeRules.resolveLaborBillingMode(
                ProjectType.ROJ,
                com.example.data.model.LaborBillingMode.PER_HEAD
            )
        )
        assertEquals(
            com.example.data.model.LaborBillingMode.PER_HEAD,
            com.example.ui.screens.ProjectContractScopeRules.resolveLaborBillingMode(
                ProjectType.SQFT,
                com.example.data.model.LaborBillingMode.PER_HEAD
            )
        )

        // Detailed numeric validation for Per-Head rate and Settlement stage count
        org.junit.Assert.assertFalse(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingDetailValid(
                ProjectType.SQFT,
                com.example.data.model.LaborBillingMode.PER_HEAD,
                perHeadRate = null,
                settlementStages = null
            )
        )
        assertTrue(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingDetailValid(
                ProjectType.SQFT,
                com.example.data.model.LaborBillingMode.PER_HEAD,
                perHeadRate = 850.0,
                settlementStages = null
            )
        )
        org.junit.Assert.assertFalse(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingDetailValid(
                ProjectType.CONTRACT,
                com.example.data.model.LaborBillingMode.SETTLEMENT,
                perHeadRate = null,
                settlementStages = 0
            )
        )
        assertTrue(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingDetailValid(
                ProjectType.CONTRACT,
                com.example.data.model.LaborBillingMode.SETTLEMENT,
                perHeadRate = null,
                settlementStages = 4
            )
        )
        assertTrue(
            com.example.ui.screens.ProjectContractScopeRules.isLaborBillingDetailValid(
                ProjectType.ROJ,
                selectedMode = null,
                perHeadRate = null,
                settlementStages = null
            )
        )

        // Entity fields for Per-Head rate, Settlement stages, and optional SQFT advance
        val sqftProject = com.example.data.model.ProjectEntity(
            id = "p_sqft_adv",
            name = "গুলশান রেসিডেন্স",
            type = ProjectType.SQFT,
            siteAddress = "গুলশান-২, ঢাকা",
            latitude = 23.79,
            longitude = 90.41,
            clientId = "c_1",
            totalEstimatedAreaOrValue = 4500.0,
            unitRateOrMilestoneCount = 500.0,
            materialScope = com.example.data.model.MaterialScope.WITH_MATERIALS,
            laborBillingMode = com.example.data.model.LaborBillingMode.SETTLEMENT,
            laborSettlementStages = 5,
            advancePaymentAmount = 300000.0
        )
        assertEquals(5, sqftProject.laborSettlementStages)
        assertEquals(300000.0, sqftProject.advancePaymentAmount, 0.01)

        // ROJ project stores per-head labor rate directly
        val rojProject = com.example.data.model.ProjectEntity(
            id = "p_roj_head",
            name = "মিরপুর বাউন্ডারি ওয়াল",
            type = ProjectType.ROJ,
            siteAddress = "মিরপুর-১০, ঢাকা",
            latitude = 23.80,
            longitude = 90.36,
            clientId = "c_1",
            unitRateOrMilestoneCount = 850.0,
            materialScope = com.example.data.model.MaterialScope.WITHOUT_MATERIALS,
            laborBillingMode = com.example.data.model.LaborBillingMode.NOT_APPLICABLE,
            laborPerHeadRate = 850.0
        )
        assertEquals(850.0, rojProject.laborPerHeadRate, 0.01)
    }

    @Test
    fun testClientPerHeadBillUsesProjectRateNotWorkerInternalWage() {
        val perHeadProject = com.example.data.model.ProjectEntity(
            id = "p_per_head_calc",
            name = "উত্তরা কমার্শিয়াল প্রজেক্ট",
            type = ProjectType.CONTRACT,
            siteAddress = "উত্তরা সেক্টর-১১, ঢাকা",
            latitude = 23.87,
            longitude = 90.39,
            clientId = "c_2",
            materialScope = com.example.data.model.MaterialScope.WITHOUT_MATERIALS,
            laborBillingMode = com.example.data.model.LaborBillingMode.PER_HEAD,
            laborPerHeadRate = 850.0 // Contractor's per-head client billing rate
        )

        val attendances = listOf(
            // Worker 1 (Mason): internal wage = 1230, client bill should be 850 (1.0 head)
            com.example.data.model.AttendanceEntity(
                id = "a1", dailyEntryId = "de1", projectId = perHeadProject.id, workerId = "w1",
                attendanceDate = "2026-11-29", status = com.example.data.model.AttendanceStatus.PRESENT,
                approvalStatus = com.example.data.model.ApprovalStatus.APPROVED, earnedWage = 1230.0
            ),
            // Worker 2 (Helper): internal wage = 650, client bill should be 850 (1.0 head)
            com.example.data.model.AttendanceEntity(
                id = "a2", dailyEntryId = "de1", projectId = perHeadProject.id, workerId = "w2",
                attendanceDate = "2026-11-29", status = com.example.data.model.AttendanceStatus.PRESENT,
                approvalStatus = com.example.data.model.ApprovalStatus.APPROVED, earnedWage = 650.0
            ),
            // Worker 3 (Half day): internal wage = 325, client bill should be 425 (0.5 head)
            com.example.data.model.AttendanceEntity(
                id = "a3", dailyEntryId = "de1", projectId = perHeadProject.id, workerId = "w3",
                attendanceDate = "2026-11-29", status = com.example.data.model.AttendanceStatus.HALF_DAY,
                approvalStatus = com.example.data.model.ApprovalStatus.APPROVED, earnedWage = 325.0
            ),
            // Worker 4 (Absent): 0.0 head
            com.example.data.model.AttendanceEntity(
                id = "a4", dailyEntryId = "de1", projectId = perHeadProject.id, workerId = "w4",
                attendanceDate = "2026-11-29", status = com.example.data.model.AttendanceStatus.ABSENT,
                approvalStatus = com.example.data.model.ApprovalStatus.APPROVED, earnedWage = 0.0
            ),
            // Worker 5 (Rejected): must NOT be billed to client
            com.example.data.model.AttendanceEntity(
                id = "a5", dailyEntryId = "de1", projectId = perHeadProject.id, workerId = "w5",
                attendanceDate = "2026-11-29", status = com.example.data.model.AttendanceStatus.PRESENT,
                approvalStatus = com.example.data.model.ApprovalStatus.REJECTED, earnedWage = 950.0
            )
        )

        val summary = com.example.util.ClientBillCalculator.calculateProjectClientBill(
            project = perHeadProject,
            attendances = attendances,
            materials = emptyList(),
            siteExpenses = emptyList(),
            clientPayments = emptyList()
        )

        assertTrue(summary.isPerHeadBilling)
        assertEquals(850.0, summary.perHeadRate, 0.01)
        assertEquals(2, summary.fullPresentHeadcount)
        assertEquals(1, summary.halfDayHeadcount)
        assertEquals(2.5, summary.effectiveHeadUnits, 0.01)
        // 2.5 heads * 850.0 = 2125.0 (NOT 1230 + 650 + 325 = 2205.0)
        assertEquals(2125.0, summary.clientLaborBill, 0.01)
        assertEquals(2125.0, summary.totalClientBillable, 0.01)

        val dailyRows = com.example.util.ClientBillCalculator.calculateDailyClientLaborBills(perHeadProject, attendances)
        assertEquals(1, dailyRows.size)
        assertEquals(2125.0, dailyRows.first().billAmount, 0.01)

        // Settlement project should NOT generate per-head labor bills from attendances
        val settlementProject = perHeadProject.copy(
            id = "p_settlement_calc",
            laborBillingMode = com.example.data.model.LaborBillingMode.SETTLEMENT,
            laborSettlementStages = 4,
            laborPerHeadRate = 0.0
        )
        val settlementSummary = com.example.util.ClientBillCalculator.calculateProjectClientBill(
            project = settlementProject,
            attendances = attendances.map { it.copy(projectId = settlementProject.id) },
            materials = emptyList(),
            siteExpenses = emptyList(),
            clientPayments = emptyList()
        )
        org.junit.Assert.assertFalse(settlementSummary.isPerHeadBilling)
        assertEquals(0.0, settlementSummary.clientLaborBill, 0.01)
        assertEquals(4, settlementSummary.settlementStages)
    }

    @Test
    fun testProfessionalCreateProjectFieldsAndDateRangeValidation() {
        // Date range validation: blank optional end date or >= start date is valid; earlier date is invalid
        assertTrue(com.example.ui.screens.ProjectFormInputParser.isEndDateValid("2026-11-30", ""))
        assertTrue(com.example.ui.screens.ProjectFormInputParser.isEndDateValid("2026-11-30", "2026-11-30"))
        assertTrue(com.example.ui.screens.ProjectFormInputParser.isEndDateValid("2026-11-30", "2027-06-15"))
        org.junit.Assert.assertFalse(
            com.example.ui.screens.ProjectFormInputParser.isEndDateValid("2026-11-30", "2026-11-29")
        )

        // Professional v10 ProjectEntity fields: buildingSpec, projectNotes, initial ProjectStatus.PLANNING
        val planningProject = com.example.data.model.ProjectEntity(
            id = "p_pro_v10",
            name = "ধানমন্ডি লেকভিউ রেসিডেন্স",
            type = ProjectType.SQFT,
            siteAddress = "রোড-৯/এ, ধানমন্ডি, ঢাকা",
            latitude = 23.7465,
            longitude = 90.3760,
            clientId = "c_1",
            status = com.example.data.model.ProjectStatus.PLANNING,
            buildingSpec = "জি+৮ তলা আরসিসি ভবন (বেইজমেন্ট সহ)",
            projectNotes = "রাজউক অনুমোদিত নকশা অনুযায়ী পাইলিং কাজ প্রথমে শুরু হবে।",
            materialScope = com.example.data.model.MaterialScope.WITH_MATERIALS,
            laborBillingMode = com.example.data.model.LaborBillingMode.PER_HEAD,
            laborPerHeadRate = 900.0
        )
        assertEquals(com.example.data.model.ProjectStatus.PLANNING, planningProject.status)
        assertEquals("জি+৮ তলা আরসিসি ভবন (বেইজমেন্ট সহ)", planningProject.buildingSpec)
        assertEquals("রাজউক অনুমোদিত নকশা অনুযায়ী পাইলিং কাজ প্রথমে শুরু হবে।", planningProject.projectNotes)
    }

    @Test
    fun testPrdCompletionEntitiesAndDynamicTodayDate() {
        // 1. Dynamic ISO date format (YYYY-MM-DD)
        val today = BanglaFormatter.todayIsoDate()
        assertTrue(
            "Expected YYYY-MM-DD format but got $today",
            Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(today)
        )

        // 2. CT-C9: Locked BillLedgerEntity snapshot totals
        val ledger = com.example.data.model.BillLedgerEntity(
            id = "bill_snap_1",
            projectId = "p_1",
            clientId = "c_1",
            periodTitle = "নভেম্বর ২০২৬",
            startDate = "2026-11-01",
            endDate = today,
            totalWages = 45000.0,
            totalMaterials = 120000.0,
            totalSiteExpenses = 15000.0,
            totalClientPaid = 80000.0,
            balanceDue = 100000.0,
            isLocked = true
        )
        assertTrue(ledger.isLocked)
        assertEquals(
            ledger.totalWages + ledger.totalMaterials + ledger.totalSiteExpenses - ledger.totalClientPaid,
            ledger.balanceDue,
            0.01
        )

        // 3. CT-18 & CT-19: Voucher photo URI support on MaterialEntity & SiteExpenseEntity
        val materialWithVoucher = com.example.data.model.MaterialEntity(
            id = "m_v1",
            projectId = "p_1",
            itemName = "রড ১৬ মিমি",
            quantity = 10.0,
            unit = "টন",
            unitPrice = 95000.0,
            totalAmount = 950000.0,
            deliveryDate = today,
            voucherPhotoUrl = "content://media/picker/0/photopicker/media/1001"
        )
        assertEquals("content://media/picker/0/photopicker/media/1001", materialWithVoucher.voucherPhotoUrl)

        val expenseWithVoucher = com.example.data.model.SiteExpenseEntity(
            id = "se_v1",
            projectId = "p_1",
            supervisorId = "w_sup",
            expenseCategory = "পরিবহন",
            amount = 2500.0,
            date = today,
            voucherPhotoUrl = "content://media/picker/0/photopicker/media/1002"
        )
        assertEquals("content://media/picker/0/photopicker/media/1002", expenseWithVoucher.voucherPhotoUrl)

        // 4. CT-M3: Editable OrganizationEntity profile fields
        val orgProfile = com.example.data.model.OrganizationEntity(
            name = "মেসার্স রিয়েল কনস্ট্রাকশন",
            address = "মিরপুর-১০, ঢাকা",
            phone = "01711223344",
            contractorName = "মোঃ রফিকুল ইসলাম",
            defaultGeofenceMeters = 150,
            showWorkerCountToClient = false
        )
        assertEquals(150, orgProfile.defaultGeofenceMeters)
        org.junit.Assert.assertFalse(orgProfile.showWorkerCountToClient)

        // 5. CT-07: Project settings update preserves immutable clientId
        val original = com.example.data.model.ProjectEntity(
            id = "p_ct07",
            name = "পুরানো নাম",
            type = ProjectType.ROJ,
            siteAddress = "পুরানো ঠিকানা",
            latitude = 23.8103,
            longitude = 90.4125,
            clientId = "c_immutable_99",
            laborBillingMode = com.example.data.model.LaborBillingMode.PER_HEAD,
            laborPerHeadRate = 850.0
        )
        val updated = original.copy(
            name = "নতুন প্রজেক্ট নাম",
            siteAddress = "নতুন ঠিকানা, উত্তরা",
            laborPerHeadRate = 950.0,
            status = com.example.data.model.ProjectStatus.COMPLETED
        )
        assertEquals("c_immutable_99", updated.clientId)
        assertEquals(950.0, updated.laborPerHeadRate, 0.01)
    }

    @Test
    fun testDynamicWeeklyAndMonthlyMemberStatsAcrossMonthBoundary() {
        val records = listOf(
            com.example.data.model.WorkerAttendanceRecord(
                id = "a1", date = "2026-12-03", projectId = "p1", projectName = "সাইট-১",
                status = com.example.data.model.AttendanceStatus.PRESENT, overtimeHours = 1.5
            ),
            com.example.data.model.WorkerAttendanceRecord(
                id = "a2", date = "2026-11-27", projectId = "p1", projectName = "সাইট-১",
                status = com.example.data.model.AttendanceStatus.HALF_DAY, overtimeHours = 0.0
            ),
            com.example.data.model.WorkerAttendanceRecord(
                id = "a3", date = "2026-11-26", projectId = "p1", projectName = "সাইট-১",
                status = com.example.data.model.AttendanceStatus.PRESENT, overtimeHours = 2.0
            ),
            com.example.data.model.WorkerAttendanceRecord(
                id = "a4", date = "2026-12-04", projectId = "p1", projectName = "সাইট-১",
                status = com.example.data.model.AttendanceStatus.ABSENT, overtimeHours = 0.0
            )
        )
        val details = com.example.data.model.MemberDetails(
            id = "w_dyn",
            name = "মোঃ সালাম",
            designationId = "d1",
            designationName = "রাজমিস্ত্রি",
            mobile = "01711000000",
            dailyWage = 900.0,
            overtimeRate = 120.0,
            totalEarnedWage = 2250.0,
            totalPaidWage = 0.0,
            attendanceHistory = records
        )

        val weekStats = details.statsForPeriod(
            period = com.example.data.model.WorkerTimePeriod.THIS_WEEK,
            referenceDate = "2026-12-03"
        )
        assertEquals(1, weekStats.presentDays)
        assertEquals(1, weekStats.halfDays)
        assertEquals(0, weekStats.absentDays)
        assertEquals(1.5, weekStats.overtimeHours, 0.01)

        val monthStats = details.statsForPeriod(
            period = com.example.data.model.WorkerTimePeriod.THIS_MONTH,
            referenceDate = "2026-12-03"
        )
        assertEquals(1, monthStats.presentDays)
        assertEquals(0, monthStats.halfDays)
        assertEquals(1, monthStats.absentDays)
    }

    @Test
    fun testFlexibleWorkerAndSupervisorWagesAndProfilePhoto() {
        val masonDesig = com.example.data.model.DesignationEntity(
            id = "desig_3",
            nameBengali = "রাজমিস্ত্রি",
            nameEnglish = "Mason",
            dailyWage = 900.0,
            hourlyOvertimeRate = 120.0,
            halfDayRatio = 0.5
        )
        val supervisorDesig = com.example.data.model.DesignationEntity(
            id = "desig_14",
            nameBengali = "সাইট সুপারভাইজার",
            nameEnglish = "Site Supervisor",
            dailyWage = 1200.0,
            hourlyOvertimeRate = 150.0,
            halfDayRatio = 0.5
        )

        // Worker with custom daily wage & custom OT rate + uploaded profile photo path
        val customWorker = com.example.data.model.WorkerEntity(
            id = "w_custom_1",
            name = "মোঃ রফিকুল",
            mobile = "01711112222",
            designationId = masonDesig.id,
            isSupervisor = false,
            profilePhotoUrl = "/data/user/0/com.example/files/worker_photos/w_custom_1.jpg",
            customDailyWage = 1050.0,
            customHourlyOvertimeRate = 160.0
        )
        assertEquals(1050.0, customWorker.effectiveDailyWage(masonDesig), 0.01)
        assertEquals(160.0, customWorker.effectiveOvertimeRate(masonDesig), 0.01)

        // Supervisor with custom daily wage (null OT falls back to designation OT)
        val customSupervisor = com.example.data.model.WorkerEntity(
            id = "sup_custom_1",
            name = "সাইফুল ইসলাম",
            mobile = "01811112222",
            designationId = supervisorDesig.id,
            isSupervisor = true,
            customDailyWage = 1450.0,
            customHourlyOvertimeRate = null
        )
        assertEquals(1450.0, customSupervisor.effectiveDailyWage(supervisorDesig), 0.01)
        assertEquals(150.0, customSupervisor.effectiveOvertimeRate(supervisorDesig), 0.01)

        // Fallback to designation default when custom wages are null
        val defaultWorker = com.example.data.model.WorkerEntity(
            id = "w_default_1",
            name = "সুজন মিয়া",
            mobile = "01911112222",
            designationId = masonDesig.id
        )
        assertEquals(900.0, defaultWorker.effectiveDailyWage(masonDesig), 0.01)
        assertEquals(120.0, defaultWorker.effectiveOvertimeRate(masonDesig), 0.01)

        // MemberDetails mapping reflects custom wages, halfDayWage, and profilePhotoUrl
        val memberDetails = com.example.data.repository.ProjectKhataRepository.buildMemberDetails(
            worker = customWorker,
            designations = listOf(masonDesig, supervisorDesig),
            projects = emptyList(),
            attendances = emptyList(),
            payments = emptyList(),
            allocations = emptyList()
        )
        assertEquals(1050.0, memberDetails.dailyWage, 0.01)
        assertEquals(525.0, memberDetails.halfDayWage, 0.01)
        assertEquals(160.0, memberDetails.overtimeRate, 0.01)
        assertEquals("/data/user/0/com.example/files/worker_photos/w_custom_1.jpg", memberDetails.profilePhotoUrl)
    }

    @Test
    fun testUniqueCodeGeneratorAndEntityResolution() {
        val orgCode = com.example.util.UniqueCodeGenerator.generateCode("ORG")
        assertTrue(orgCode.matches(Regex("^ORG-[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{6}$")))

        val prjCode = com.example.util.UniqueCodeGenerator.generateCode("prj")
        assertTrue(prjCode.matches(Regex("^PRJ-[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{6}$")))

        // Deterministic fallback for legacy entities with empty uniqueCode
        val org = com.example.data.model.OrganizationEntity(
            id = "org_1",
            name = "খান বিল্ডার্স",
            contractorEmail = "khan@example.com"
        )
        assertEquals(
            com.example.util.UniqueCodeGenerator.resolveCode("", "ORG", "org_1"),
            com.example.util.UniqueCodeGenerator.resolveCode("", "ORG", "org_1")
        )
        assertTrue(org.copy(uniqueCode = "ORG-AB23CD").uniqueCode == "ORG-AB23CD")

        val resolvedOrg = com.example.util.UniqueCodeGenerator.resolveCode(org.uniqueCode, "ORG", org.id)
        val resolvedCtr = com.example.util.UniqueCodeGenerator.resolveCode(org.contractorUniqueCode, "CTR", org.contractorEmail)
        assertTrue(resolvedOrg.startsWith("ORG-"))
        assertTrue(resolvedCtr.startsWith("CTR-"))

        val project = com.example.data.model.ProjectEntity(
            id = "p_99",
            name = "টেস্ট সাইট",
            type = ProjectType.SQFT,
            siteAddress = "ঢাকা",
            latitude = 23.8,
            longitude = 90.4,
            clientId = "c_1",
            uniqueCode = "PRJ-7K9M2P"
        )
        assertEquals(
            "PRJ-7K9M2P",
            com.example.util.UniqueCodeGenerator.resolveCode(project.uniqueCode, "PRJ", project.id)
        )

        val sup = com.example.data.model.WorkerEntity(
            id = "sup_1",
            name = "রহিম",
            mobile = "01711000011",
            designationId = "desig_14",
            isSupervisor = true
        )
        val wrk = com.example.data.model.WorkerEntity(
            id = "wrk_1",
            name = "করিম",
            mobile = "01711000022",
            designationId = "desig_3",
            isSupervisor = false
        )
        val supCode = com.example.util.UniqueCodeGenerator.resolveCode(sup.uniqueCode, if (sup.isSupervisor) "SUP" else "WRK", sup.id)
        val wrkCode = com.example.util.UniqueCodeGenerator.resolveCode(wrk.uniqueCode, if (wrk.isSupervisor) "SUP" else "WRK", wrk.id)
        assertTrue(supCode.startsWith("SUP-"))
        assertTrue(wrkCode.startsWith("WRK-"))

        val client = com.example.data.model.ClientEntity(
            id = "cli_1",
            name = "হাসান",
            mobile = "01811000033",
            profilePhotoUrl = "/data/user/0/com.example/files/worker_photos/c1.jpg"
        )
        val cliCode = com.example.util.UniqueCodeGenerator.resolveCode(client.uniqueCode, "CLT", client.id)
        assertTrue(cliCode.startsWith("CLT-"))
        assertEquals("/data/user/0/com.example/files/worker_photos/c1.jpg", client.profilePhotoUrl)
    }

    @Test
    fun testClientPortalHasFiveTabsIncludingProfile() {
        assertEquals(5, com.example.ui.components.ClientTab.entries.size)
        assertEquals(com.example.ui.components.ClientTab.PROFILE, com.example.ui.components.ClientTab.entries.last())
        assertEquals("5 Tabs", com.example.data.model.AppRole.CLIENT.tabCountEn)
        assertEquals("৫ ট্যাব", com.example.data.model.AppRole.CLIENT.tabCountBn)
    }

    @Test
    fun testSwapPrefixPreservingSuffixForPromotion() {
        assertEquals(
            "SUP-7K9M2P",
            com.example.util.UniqueCodeGenerator.swapPrefixPreservingSuffix(
                existingCode = "WRK-7K9M2P",
                newPrefix = "SUP",
                seedId = "w_1"
            )
        )
        assertEquals(
            "SUP-AB34CD",
            com.example.util.UniqueCodeGenerator.swapPrefixPreservingSuffix(
                existingCode = " wrk-ab34cd ",
                newPrefix = "sup",
                seedId = "w_2"
            )
        )
        val fallback = com.example.util.UniqueCodeGenerator.swapPrefixPreservingSuffix(
            existingCode = "",
            newPrefix = "SUP",
            seedId = "w_legacy"
        )
        assertTrue(fallback.startsWith("SUP-"))
        assertEquals(10, fallback.length)
    }

    @Test
    fun testBackdatedDaysCalculationAndEntryMetadata() {
        assertEquals(0, BanglaFormatter.computeBackdatedDays("2026-12-01", "2026-12-01"))
        assertEquals(0, BanglaFormatter.computeBackdatedDays("2026-12-05", "2026-12-01"))
        assertEquals(1, BanglaFormatter.computeBackdatedDays("2026-11-30", "2026-12-01"))
        assertEquals(5, BanglaFormatter.computeBackdatedDays("2026-11-26", "2026-12-01"))
        assertEquals(0, BanglaFormatter.computeBackdatedDays("invalid-date", "2026-12-01"))

        val entry = com.example.data.model.DailyEntryEntity(
            id = "de_back_1",
            projectId = "proj_1",
            supervisorId = "sup_1",
            entryDate = "2026-11-29",
            status = com.example.data.model.DailyEntryStatus.SUBMITTED,
            isBackdated = true,
            backdatedDays = BanglaFormatter.computeBackdatedDays("2026-11-29", "2026-12-01"),
            backdatedReason = "গত ২ দিন সাইটে নেটওয়ার্ক ছিল না"
        )
        assertTrue(entry.isBackdated)
        assertEquals(2, entry.backdatedDays)
        assertEquals("গত ২ দিন সাইটে নেটওয়ার্ক ছিল না", entry.backdatedReason)
    }
}
