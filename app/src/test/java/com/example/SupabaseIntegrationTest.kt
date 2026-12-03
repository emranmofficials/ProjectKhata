package com.example

import com.example.data.model.*
import com.example.data.remote.supabase.*
import com.example.util.PasswordHasher
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.*
import org.junit.Test

class SupabaseIntegrationTest {

    @Test
    fun testSupabaseConfigValidationAndMasking() {
        val emptyConfig = SupabaseConfig(url = "", anonKey = "", isFromRuntimeOverride = false)
        assertFalse(emptyConfig.isConfigured())
        assertEquals("", emptyConfig.maskedAnonKey())

        val placeholderConfig = SupabaseConfig(
            url = "https://YOUR_SUPABASE_URL",
            anonKey = "YOUR_SUPABASE_ANON_KEY",
            isFromRuntimeOverride = false
        )
        assertFalse(placeholderConfig.isConfigured())

        val invalidScheme = SupabaseConfig(
            url = "ftp://example.supabase.co",
            anonKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9",
            isFromRuntimeOverride = true
        )
        assertFalse(invalidScheme.isConfigured())

        val validConfig = SupabaseConfig(
            url = "https://xyzcompany.supabase.co/",
            anonKey = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9",
            isFromRuntimeOverride = true
        )
        assertTrue(validConfig.isConfigured())
        assertEquals("https://xyzcompany.supabase.co", validConfig.normalizedUrl)
        assertEquals("eyJhbG••••VCJ9", validConfig.maskedAnonKey())
    }

    @Test
    fun testOrganizationAndProjectRoundTripMapping() {
        val org = OrganizationEntity(
            id = "org_1",
            uniqueCode = "ORG-1001",
            contractorUniqueCode = "CTR-1001",
            name = "রহমান কনস্ট্রাকশন",
            address = "মিরপুর-১০, ঢাকা",
            phone = "01712345678",
            contractorMobile = "01712345678",
            contractorEmail = "contractor@example.com",
            contractorName = "মোঃ আব্দুর রহমান",
            defaultGeofenceMeters = 200,
            showWorkerCountToClient = true,
            isSetupComplete = true
        )
        val remoteOrg = org.toRemoteDto(remoteOrgId = "org_user123", ownerUserId = "user123")
        assertEquals("org_user123", remoteOrg.id)
        assertEquals("user123", remoteOrg.ownerUserId)
        val restoredOrg = remoteOrg.toEntity(localOrgId = "org_1")
        assertEquals(org, restoredOrg)

        val project = ProjectEntity(
            id = "proj_001",
            name = "স্বপ্ননীড় অ্যাপার্টমেন্ট",
            type = ProjectType.SQFT,
            status = ProjectStatus.ACTIVE,
            siteAddress = "উত্তরা সেক্টর-১১",
            latitude = 23.8759,
            longitude = 90.3795,
            geofenceRadiusMeters = 180,
            clientId = "client_01",
            totalEstimatedAreaOrValue = 4500.0,
            unitRateOrMilestoneCount = 240.0,
            materialScope = MaterialScope.WITH_MATERIALS,
            laborBillingMode = LaborBillingMode.PER_HEAD,
            laborPerHeadRate = 950.0
        )
        val remoteProject = project.toRemoteDto("org_user123")
        assertEquals("SQFT", remoteProject.type)
        assertEquals("WITH_MATERIALS", remoteProject.materialScope)
        assertEquals(project, remoteProject.toEntity())
    }

    @Test
    fun testWorkerAttendanceAndAuthAccountRoundTripMapping() {
        val worker = WorkerEntity(
            id = "w_101",
            name = "করিম মিয়া",
            mobile = "01811223344",
            designationId = "desig_2",
            isSupervisor = false,
            isActive = true,
            hasLoggedIn = true,
            bloodGroup = "O+",
            customDailyWage = 1050.0,
            customHourlyOvertimeRate = 150.0,
            assignedProjectIds = "proj_001,proj_002",
            uniqueCode = "WRK-101"
        )
        assertEquals(worker, worker.toRemoteDto("org_1").toEntity())

        val attendance = AttendanceEntity(
            id = "att_101",
            dailyEntryId = "de_1",
            projectId = "proj_001",
            workerId = "w_101",
            attendanceDate = "2026-12-02",
            status = AttendanceStatus.HALF_DAY,
            overtimeHours = 2.5,
            isWithinGeofence = false,
            approvalStatus = ApprovalStatus.PENDING,
            earnedWage = 725.0
        )
        assertEquals(attendance, attendance.toRemoteDto("org_1").toEntity())

        val auth = AuthAccountEntity(
            id = "auth_1",
            mobile = "01712345678",
            fullName = "ঠিকাদার সাহেব",
            organizationName = "রহমান কনস্ট্রাকশন",
            email = "owner@example.com",
            role = AppRole.CONTRACTOR,
            linkedEntityId = "org_1",
            passwordSalt = "abcd",
            passwordHash = "ef01",
            mustChangePassword = false,
            isActive = true
        )
        assertEquals(auth, auth.toRemoteDto("org_1").toEntity())
    }

    @Test
    fun testUnknownRemoteEnumsFallbackSafely() {
        val remoteProject = RemoteProjectDto(
            organizationId = "org_1",
            id = "p_unknown",
            name = "টেস্ট প্রজেক্ট",
            type = "FUTURE_TYPE",
            status = "UNKNOWN_STATUS",
            siteAddress = "ঢাকা",
            latitude = 23.8,
            longitude = 90.4,
            clientId = "c_1",
            materialScope = "FUTURE_SCOPE",
            laborBillingMode = "FUTURE_MODE",
            createdAt = 1700000000L
        )
        val entity = remoteProject.toEntity()
        assertEquals(ProjectType.CONTRACT, entity.type)
        assertEquals(ProjectStatus.ACTIVE, entity.status)
        assertEquals(MaterialScope.WITHOUT_MATERIALS, entity.materialScope)
        assertEquals(LaborBillingMode.NOT_APPLICABLE, entity.laborBillingMode)
    }

    @Test
    fun testPasswordHasherDeriveKeyHexConsistency() {
        val hashed = PasswordHasher.hashPassword("secret123")
        val derived = PasswordHasher.deriveKeyHex("secret123", hashed.saltHex)
        assertEquals(hashed.hashHex, derived)
        assertNotEquals(hashed.hashHex, PasswordHasher.deriveKeyHex("wrong123", hashed.saltHex))
    }

    @Test
    fun testSupabaseClientConnectionAndAuthFlows() = runTest {
        val fakeStore = InMemorySupabaseConfigStore(
            url = "https://demo.supabase.co",
            anonKey = "demo-anon-key-123456"
        )
        val mockHttp = mockOkHttp { path, _ ->
            when {
                path == "/auth/v1/settings" -> 200 to "{}"
                path.startsWith("/rest/v1/organizations") -> 200 to "[]"
                path == "/auth/v1/token?grant_type=password" -> 200 to """
                    {
                      "access_token": "jwt_access_123",
                      "refresh_token": "jwt_refresh_456",
                      "user": { "id": "uid_abc", "email": "boss@example.com" }
                    }
                """.trimIndent()
                else -> 404 to """{"code":"PGRST205","message":"not found"}"""
            }
        }

        val client = SupabaseClient(configStore = fakeStore, httpClient = mockHttp)
        val conn = client.testConnection()
        assertTrue(conn is SupabaseConnectionResult.Connected)
        assertTrue((conn as SupabaseConnectionResult.Connected).schemaReady)

        val auth = client.signInContractor("boss@example.com", "secret123")
        assertTrue(auth is SupabaseAuthOutcome.Authenticated)
        assertEquals("jwt_access_123", fakeStore.getAccessToken())
        assertEquals("org_uid_abc", fakeStore.getRemoteOrganizationId())
    }

    @Test
    fun testSupabaseClientConnectionSchemaMissingAndMemberRpc() = runTest {
        val hashed = PasswordHasher.hashPassword("654321")
        val fakeStore = InMemorySupabaseConfigStore(
            url = "https://demo.supabase.co",
            anonKey = "demo-anon-key-123456"
        )
        val mockHttp = mockOkHttp { path, _ ->
            when {
                path == "/auth/v1/settings" -> 200 to "{}"
                path.startsWith("/rest/v1/organizations") ->
                    404 to """{"code":"PGRST205","message":"Could not find the table 'public.organizations'"}"""
                path == "/rest/v1/rpc/lookup_member_salt" ->
                    200 to """[{"password_salt":"${hashed.saltHex}","role":"SUPERVISOR","is_active":true}]"""
                path == "/rest/v1/rpc/authenticate_member_and_pull" ->
                    200 to """
                        {
                          "ok": true,
                          "account": {
                            "organization_id": "org_uid_1",
                            "id": "auth_sup_1",
                            "mobile": "01712654321",
                            "full_name": "সুপারভাইজার করিম",
                            "organization_name": "করিম কনস্ট্রাকশন",
                            "email": "",
                            "role": "SUPERVISOR",
                            "linked_entity_id": "sup_1",
                            "password_salt": "${hashed.saltHex}",
                            "password_hash": "${hashed.hashHex}",
                            "must_change_password": true,
                            "is_active": true,
                            "created_at": 1700000000
                          },
                          "projects": []
                        }
                    """.trimIndent()
                else -> 500 to "{}"
            }
        }

        val client = SupabaseClient(configStore = fakeStore, httpClient = mockHttp)
        val conn = client.testConnection()
        assertTrue(conn is SupabaseConnectionResult.Connected)
        assertFalse((conn as SupabaseConnectionResult.Connected).schemaReady)

        val memberRes = client.authenticateMemberByMobile("01712654321", "654321")
        assertTrue(memberRes is SupabaseMemberLoginOutcome.Success)
        val payload = (memberRes as SupabaseMemberLoginOutcome.Success).payload
        assertEquals("সুপারভাইজার করিম", payload.account?.fullName)
    }

    @Test
    fun testPublishableKeyOmitsBearerHeaderUntilUserSessionExists() = runTest {
        val fakeStore = InMemorySupabaseConfigStore(
            url = "https://demo.supabase.co",
            anonKey = "sb_publishable_example_key_12345"
        )
        var capturedAuthHeader: String? = "UNSET"
        var capturedApiKeyHeader: String? = null
        val mockHttp = OkHttpClient.Builder().addInterceptor { chain ->
            val req = chain.request()
            capturedAuthHeader = req.header("Authorization")
            capturedApiKeyHeader = req.header("apikey")
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body("[]".toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

        val client = SupabaseClient(configStore = fakeStore, httpClient = mockHttp)
        val conn = client.testConnection()
        assertTrue(conn is SupabaseConnectionResult.Connected)
        assertEquals("sb_publishable_example_key_12345", capturedApiKeyHeader)
        assertNull(capturedAuthHeader)
    }

    private fun mockOkHttp(handler: (String, String) -> Pair<Int, String>): OkHttpClient {
        val interceptor = Interceptor { chain ->
            val req = chain.request()
            val pathWithQuery = buildString {
                append(req.url.encodedPath)
                req.url.encodedQuery?.let { append("?").append(it) }
            }
            val (code, body) = handler(pathWithQuery, req.method)
            Response.Builder()
                .request(req)
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message("Mock")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }
        return OkHttpClient.Builder().addInterceptor(interceptor).build()
    }

    private class InMemorySupabaseConfigStore(
        private var url: String,
        private var anonKey: String
    ) : SupabaseConfigProvider {
        private var accessToken: String? = null
        private var refreshToken: String? = null
        private var userId: String? = null
        private var email: String? = null
        private var remoteOrgId: String? = null
        private var lastSyncedAt: Long? = null
        private var pending: Boolean = false
        private var lastError: String? = null

        override fun getConfig() = SupabaseConfig(url, anonKey, isFromRuntimeOverride = true)
        override fun saveRuntimeConfig(url: String, anonKey: String) {
            this.url = url
            this.anonKey = anonKey
        }
        override fun clearRuntimeConfig() {
            this.url = ""
            this.anonKey = ""
        }
        override fun saveAuthSession(accessToken: String, refreshToken: String, userId: String, email: String) {
            this.accessToken = accessToken
            this.refreshToken = refreshToken
            this.userId = userId
            this.email = email
        }
        override fun getAccessToken() = accessToken
        override fun getRefreshToken() = refreshToken
        override fun getSupabaseUserId() = userId
        override fun getSupabaseUserEmail() = email
        override fun getRemoteOrganizationId() = remoteOrgId ?: userId?.let { "org_$it" }
        override fun saveRemoteOrganizationId(orgId: String) { remoteOrgId = orgId }
        override fun clearAuthSession() {
            accessToken = null
            refreshToken = null
            userId = null
            email = null
            remoteOrgId = null
        }
        override fun getLastSyncedAt() = lastSyncedAt
        override fun markSyncSuccess(timestamp: Long) {
            lastSyncedAt = timestamp
            pending = false
            lastError = null
        }
        override fun markPendingChanges() { pending = true }
        override fun hasPendingChanges() = pending
        override fun saveLastSyncError(error: String?) { lastError = error }
        override fun getLastSyncError() = lastError
    }
}
