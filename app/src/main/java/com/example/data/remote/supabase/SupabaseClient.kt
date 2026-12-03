package com.example.data.remote.supabase

import com.example.util.PasswordHasher
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

interface SupabaseAuthGateway {
    fun isConfigured(): Boolean
    fun hasActiveSession(): Boolean
    suspend fun signUpContractor(
        email: String,
        password: String,
        fullName: String,
        organizationName: String
    ): SupabaseAuthOutcome

    suspend fun signInContractor(email: String, password: String): SupabaseAuthOutcome
    suspend fun authenticateMemberByMobile(mobile: String, password: String): SupabaseMemberLoginOutcome
    suspend fun updateMemberPassword(
        mobile: String,
        currentPasswordHash: String,
        newSalt: String,
        newHash: String
    ): Boolean
    suspend fun updatePassword(newPassword: String): SupabaseAuthOutcome
    suspend fun signOut()
}

/**
 * Lightweight, zero-conflict Supabase REST client powered by OkHttp + Moshi.
 * Handles Supabase Auth (GoTrue /auth/v1) and PostgREST (/rest/v1) with automatic
 * JWT refresh on 401 and connection/schema diagnostics.
 */
class SupabaseClient(
    private val configStore: SupabaseConfigProvider,
    private val httpClient: OkHttpClient = defaultOkHttpClient(),
    private val moshi: Moshi = Moshi.Builder().build()
) : SupabaseAuthGateway {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val errorAdapter = moshi.adapter(SupabaseErrorDto::class.java)
    private val signUpReqAdapter = moshi.adapter(SupabaseSignUpRequest::class.java)
    private val signUpResAdapter = moshi.adapter(SupabaseSignUpResponseDto::class.java)
    private val signInReqAdapter = moshi.adapter(SupabaseSignInRequest::class.java)
    private val refreshReqAdapter = moshi.adapter(SupabaseRefreshRequest::class.java)
    private val updateUserReqAdapter = moshi.adapter(SupabaseUpdateUserRequest::class.java)
    private val sessionResAdapter = moshi.adapter(SupabaseAuthSessionDto::class.java)
    private val saltReqAdapter = moshi.adapter(MemberSaltLookupRequest::class.java)
    private val saltListAdapter: JsonAdapter<List<MemberSaltLookupResponse>> = moshi.adapter(
        Types.newParameterizedType(List::class.java, MemberSaltLookupResponse::class.java)
    )
    private val memberAuthReqAdapter = moshi.adapter(MemberAuthPullRequest::class.java)
    private val memberAuthResAdapter = moshi.adapter(MemberAuthPullResponse::class.java)
    private val memberPwdReqAdapter = moshi.adapter(MemberPasswordUpdateRpcRequest::class.java)

    override fun isConfigured(): Boolean = configStore.getConfig().isConfigured()

    override fun hasActiveSession(): Boolean =
        isConfigured() && !configStore.getAccessToken().isNullOrBlank() && !configStore.getSupabaseUserId().isNullOrBlank()

    suspend fun testConnection(): SupabaseConnectionResult = withContext(Dispatchers.IO) {
        val config = configStore.getConfig()
        if (!config.isConfigured()) {
            return@withContext SupabaseConnectionResult.NotConfigured(
                messageBn = "Supabase URL ও Anon Key সেট করা নেই। .env ফাইলে অথবা নিচের Configure বাটনে দিন।",
                messageEn = "Supabase URL and Anon Key are not configured. Set them in .env or tap Configure."
            )
        }

        val authSettingsUrl = "${config.normalizedUrl}/auth/v1/settings"
        val authSettingsReq = Request.Builder()
            .url(authSettingsUrl)
            .get()
            .addAnonOrUserAuthHeaders(config.anonKey)
            .build()

        try {
            httpClient.newCall(authSettingsReq).execute().use { response ->
                if (response.code == 401 || response.code == 403) {
                    return@withContext SupabaseConnectionResult.Error(
                        messageBn = "Supabase Anon Key সঠিক নয় (HTTP ${response.code})।",
                        messageEn = "Invalid Supabase Anon Key (HTTP ${response.code})."
                    )
                }
                if (!response.isSuccessful) {
                    return@withContext SupabaseConnectionResult.Error(
                        messageBn = "Supabase সার্ভারে সংযোগ ব্যর্থ (HTTP ${response.code})।",
                        messageEn = "Failed to reach Supabase Auth endpoint (HTTP ${response.code})."
                    )
                }
            }

            // Check whether the Project Khata schema migration has been applied
            val schemaCheckReq = Request.Builder()
                .url("${config.normalizedUrl}/rest/v1/organizations?select=id&limit=1")
                .get()
                .addAnonOrUserAuthHeaders(config.anonKey, configStore.getAccessToken())
                .build()

            httpClient.newCall(schemaCheckReq).execute().use { schemaResp ->
                if (schemaResp.code == 401 || schemaResp.code == 403) {
                    return@withContext SupabaseConnectionResult.Error(
                        messageBn = "Supabase Anon Key বা সেশন সঠিক নয় (HTTP ${schemaResp.code})।",
                        messageEn = "Invalid Supabase Anon Key or session (HTTP ${schemaResp.code})."
                    )
                }
                val bodyStr = schemaResp.body?.string().orEmpty()
                val schemaMissing = schemaResp.code == 404 ||
                    bodyStr.contains("PGRST205") ||
                    bodyStr.contains("does not exist", ignoreCase = true)

                return@withContext if (schemaMissing) {
                    SupabaseConnectionResult.Connected(
                        schemaReady = false,
                        messageBn = "Supabase সংযোগ সফল, কিন্তু ডাটাবেস টেবিল এখনও তৈরি হয়নি। supabase/migrations SQL রান করুন।",
                        messageEn = "Connected to Supabase, but database schema is not applied yet. Run the SQL migration."
                    )
                } else {
                    SupabaseConnectionResult.Connected(
                        schemaReady = true,
                        messageBn = "Supabase সংযোগ ও ডাটাবেস স্কিমা প্রস্তুত আছে!",
                        messageEn = "Supabase connected and database schema is ready!"
                    )
                }
            }
        } catch (e: IOException) {
            SupabaseConnectionResult.Error(
                messageBn = "নেটওয়ার্ক ত্রুটি: Supabase-এ পৌঁছানো যাচ্ছে না (${e.localizedMessage ?: "Offline"})।",
                messageEn = "Network error: unable to reach Supabase (${e.localizedMessage ?: "Offline"})."
            )
        } catch (e: Exception) {
            SupabaseConnectionResult.Error(
                messageBn = "সংযোগ পরীক্ষা ব্যর্থ: ${e.localizedMessage ?: "Unknown error"}",
                messageEn = "Connection test failed: ${e.localizedMessage ?: "Unknown error"}"
            )
        }
    }

    override suspend fun signUpContractor(
        email: String,
        password: String,
        fullName: String,
        organizationName: String
    ): SupabaseAuthOutcome = withContext(Dispatchers.IO) {
        val config = configStore.getConfig()
        if (!config.isConfigured()) {
            return@withContext SupabaseAuthOutcome.Failure(
                isNetworkError = true,
                messageBn = "Supabase কনফিগার করা নেই।",
                messageEn = "Supabase is not configured."
            )
        }

        val payload = signUpReqAdapter.toJson(
            SupabaseSignUpRequest(
                email = email,
                password = password,
                data = mapOf(
                    "full_name" to fullName,
                    "organization_name" to organizationName,
                    "role" to "CONTRACTOR"
                )
            )
        )
        val request = Request.Builder()
            .url("${config.normalizedUrl}/auth/v1/signup")
            .post(payload.toRequestBody(jsonMediaType))
            .addHeader("apikey", config.anonKey)
            .addHeader("Content-Type", "application/json")
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val err = parseError(rawBody)
                    val msg = err.bestMessage()
                    val alreadyExists = msg.contains("already registered", ignoreCase = true) ||
                        err.errorCode == "user_already_exists"
                    return@withContext SupabaseAuthOutcome.Failure(
                        isNetworkError = false,
                        messageBn = if (alreadyExists) {
                            "এই ইমেইলটি ইতিমধ্যে Supabase-এ নিবন্ধিত। অনুগ্রহ করে লগইন করুন।"
                        } else {
                            "Supabase রেজিস্ট্রেশন ব্যর্থ: $msg"
                        },
                        messageEn = if (alreadyExists) {
                            "This email is already registered in Supabase. Please sign in."
                        } else {
                            "Supabase registration failed: $msg"
                        }
                    )
                }

                val parsed = signUpResAdapter.fromJson(rawBody)
                val token = parsed?.session?.accessToken ?: parsed?.accessToken
                val refresh = parsed?.session?.refreshToken ?: parsed?.refreshToken
                val userId = parsed?.session?.user?.id ?: parsed?.user?.id ?: parsed?.id.orEmpty()
                val userEmail = parsed?.session?.user?.email ?: parsed?.user?.email ?: parsed?.email ?: email

                if (!token.isNullOrBlank() && userId.isNotBlank()) {
                    configStore.saveAuthSession(
                        accessToken = token,
                        refreshToken = refresh.orEmpty(),
                        userId = userId,
                        email = userEmail
                    )
                    configStore.saveRemoteOrganizationId("org_$userId")
                    SupabaseAuthOutcome.Authenticated(
                        userId = userId,
                        email = userEmail,
                        accessToken = token,
                        refreshToken = refresh.orEmpty()
                    )
                } else {
                    SupabaseAuthOutcome.EmailConfirmationRequired(
                        userId = userId,
                        email = userEmail
                    )
                }
            }
        } catch (e: IOException) {
            SupabaseAuthOutcome.Failure(
                isNetworkError = true,
                messageBn = "ইন্টারনেট সংযোগ না থাকায় লোকাল মোডে সংরক্ষণ হয়েছে।",
                messageEn = "Offline: saved locally and queued for cloud sync."
            )
        }
    }

    override suspend fun signInContractor(email: String, password: String): SupabaseAuthOutcome =
        withContext(Dispatchers.IO) {
            val config = configStore.getConfig()
            if (!config.isConfigured()) {
                return@withContext SupabaseAuthOutcome.Failure(
                    isNetworkError = true,
                    messageBn = "Supabase কনফিগার করা নেই।",
                    messageEn = "Supabase is not configured."
                )
            }

            val payload = signInReqAdapter.toJson(SupabaseSignInRequest(email = email, password = password))
            val request = Request.Builder()
                .url("${config.normalizedUrl}/auth/v1/token?grant_type=password")
                .post(payload.toRequestBody(jsonMediaType))
                .addHeader("apikey", config.anonKey)
                .addHeader("Content-Type", "application/json")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    val rawBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val err = parseError(rawBody)
                        val msg = err.bestMessage()
                        val invalidCreds = response.code == 400 ||
                            msg.contains("Invalid login", ignoreCase = true)
                        return@withContext SupabaseAuthOutcome.Failure(
                            isNetworkError = false,
                            messageBn = if (invalidCreds) {
                                "ইমেইল বা পাসওয়ার্ড সঠিক নয়, অথবা ইমেইল ভেরিফিকেশন বাকি আছে।"
                            } else {
                                "Supabase লগইন ব্যর্থ: $msg"
                            },
                            messageEn = if (invalidCreds) {
                                "Invalid email/password, or email confirmation is still pending."
                            } else {
                                "Supabase login failed: $msg"
                            }
                        )
                    }

                    val session = sessionResAdapter.fromJson(rawBody)
                    val token = session?.accessToken.orEmpty()
                    val refresh = session?.refreshToken.orEmpty()
                    val userId = session?.user?.id.orEmpty()
                    val userEmail = session?.user?.email ?: email

                    if (token.isBlank() || userId.isBlank()) {
                        return@withContext SupabaseAuthOutcome.Failure(
                            isNetworkError = false,
                            messageBn = "Supabase সেশন টোকেন পাওয়া যায়নি।",
                            messageEn = "Supabase session token missing in response."
                        )
                    }

                    configStore.saveAuthSession(
                        accessToken = token,
                        refreshToken = refresh,
                        userId = userId,
                        email = userEmail
                    )
                    configStore.saveRemoteOrganizationId("org_$userId")
                    SupabaseAuthOutcome.Authenticated(
                        userId = userId,
                        email = userEmail,
                        accessToken = token,
                        refreshToken = refresh
                    )
                }
            } catch (_: IOException) {
                SupabaseAuthOutcome.Failure(
                    isNetworkError = true,
                    messageBn = "অফলাইনে থাকায় লোকাল অ্যাকাউন্ট দিয়ে যাচাই করা হচ্ছে।",
                    messageEn = "Offline: falling back to local account verification."
                )
            }
        }

    override suspend fun updatePassword(newPassword: String): SupabaseAuthOutcome =
        withContext(Dispatchers.IO) {
            val config = configStore.getConfig()
            val token = configStore.getAccessToken()
            if (!config.isConfigured() || token.isNullOrBlank()) {
                return@withContext SupabaseAuthOutcome.Failure(
                    isNetworkError = true,
                    messageBn = "সক্রিয় Supabase সেশন নেই।",
                    messageEn = "No active Supabase session."
                )
            }

            val payload = updateUserReqAdapter.toJson(SupabaseUpdateUserRequest(password = newPassword))
            val request = Request.Builder()
                .url("${config.normalizedUrl}/auth/v1/user")
                .put(payload.toRequestBody(jsonMediaType))
                .addHeader("apikey", config.anonKey)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .build()

            try {
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        val err = parseError(response.body?.string().orEmpty())
                        return@withContext SupabaseAuthOutcome.Failure(
                            isNetworkError = false,
                            messageBn = "পাসওয়ার্ড ক্লাউডে আপডেট ব্যর্থ: ${err.bestMessage()}",
                            messageEn = "Cloud password update failed: ${err.bestMessage()}"
                        )
                    }
                    SupabaseAuthOutcome.Authenticated(
                        userId = configStore.getSupabaseUserId().orEmpty(),
                        email = configStore.getSupabaseUserEmail().orEmpty(),
                        accessToken = token,
                        refreshToken = configStore.getRefreshToken().orEmpty()
                    )
                }
            } catch (_: IOException) {
                SupabaseAuthOutcome.Failure(
                    isNetworkError = true,
                    messageBn = "অফলাইন: পাসওয়ার্ড লোকালভাবে পরিবর্তন হয়েছে।",
                    messageEn = "Offline: password updated locally."
                )
            }
        }

    override suspend fun signOut() {
        withContext(Dispatchers.IO) {
            val config = configStore.getConfig()
            val token = configStore.getAccessToken()
            if (config.isConfigured() && !token.isNullOrBlank()) {
                val request = Request.Builder()
                    .url("${config.normalizedUrl}/auth/v1/logout")
                    .post("".toRequestBody(jsonMediaType))
                    .addHeader("apikey", config.anonKey)
                    .addHeader("Authorization", "Bearer $token")
                    .build()
                runCatching { httpClient.newCall(request).execute().close() }
            }
            configStore.clearAuthSession()
        }
    }

    override suspend fun authenticateMemberByMobile(
        mobile: String,
        password: String
    ): SupabaseMemberLoginOutcome = withContext(Dispatchers.IO) {
        val config = configStore.getConfig()
        if (!config.isConfigured()) {
            return@withContext SupabaseMemberLoginOutcome.Failure(
                isNetworkOrNotFoundFallback = true,
                messageBn = "Supabase কনফিগার করা নেই।",
                messageEn = "Supabase is not configured."
            )
        }

        try {
            val saltJson = saltReqAdapter.toJson(MemberSaltLookupRequest(mobile = mobile))
            val saltReq = Request.Builder()
                .url("${config.normalizedUrl}/rest/v1/rpc/lookup_member_salt")
                .post(saltJson.toRequestBody(jsonMediaType))
                .addAnonOrUserAuthHeaders(config.anonKey)
                .addHeader("Content-Type", "application/json")
                .build()

            val saltRow = httpClient.newCall(saltReq).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext SupabaseMemberLoginOutcome.Failure(
                        isNetworkOrNotFoundFallback = true,
                        messageBn = "লোকাল অ্যাকাউন্ট থেকে যাচাই করা হচ্ছে।",
                        messageEn = "Falling back to local verification."
                    )
                }
                val rows = saltListAdapter.fromJson(resp.body?.string().orEmpty()).orEmpty()
                rows.firstOrNull()
            } ?: return@withContext SupabaseMemberLoginOutcome.Failure(
                isNetworkOrNotFoundFallback = true,
                messageBn = "এই মোবাইল নম্বরে ক্লাউডে কোনো অ্যাকাউন্ট পাওয়া যায়নি।",
                messageEn = "No cloud account found for this mobile number."
            )

            if (!saltRow.isActive) {
                return@withContext SupabaseMemberLoginOutcome.Failure(
                    isNetworkOrNotFoundFallback = false,
                    messageBn = "আপনার অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে। অনুগ্রহ করে ঠিকাদারের সাথে যোগাযোগ করুন।",
                    messageEn = "Your account has been deactivated. Please contact the contractor."
                )
            }

            val derivedHash = withContext(Dispatchers.Default) {
                PasswordHasher.deriveKeyHex(password, saltRow.passwordSalt)
            } ?: return@withContext SupabaseMemberLoginOutcome.Failure(
                isNetworkOrNotFoundFallback = false,
                messageBn = "মোবাইল নম্বর বা পাসওয়ার্ড সঠিক নয়।",
                messageEn = "Incorrect mobile number or password."
            )

            val pullJson = memberAuthReqAdapter.toJson(
                MemberAuthPullRequest(mobile = mobile, passwordHash = derivedHash)
            )
            val pullReq = Request.Builder()
                .url("${config.normalizedUrl}/rest/v1/rpc/authenticate_member_and_pull")
                .post(pullJson.toRequestBody(jsonMediaType))
                .addAnonOrUserAuthHeaders(config.anonKey)
                .addHeader("Content-Type", "application/json")
                .build()

            httpClient.newCall(pullReq).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext SupabaseMemberLoginOutcome.Failure(
                        isNetworkOrNotFoundFallback = true,
                        messageBn = "লোকাল অ্যাকাউন্ট থেকে যাচাই করা হচ্ছে।",
                        messageEn = "Falling back to local verification."
                    )
                }
                val parsed = memberAuthResAdapter.fromJson(rawBody)
                    ?: return@withContext SupabaseMemberLoginOutcome.Failure(
                        isNetworkOrNotFoundFallback = true,
                        messageBn = "সার্ভার রেসপন্স পড়া যায়নি।",
                        messageEn = "Invalid server response."
                    )

                if (!parsed.ok || parsed.account == null) {
                    return@withContext when (parsed.reason) {
                        "INACTIVE" -> SupabaseMemberLoginOutcome.Failure(
                            isNetworkOrNotFoundFallback = false,
                            messageBn = "আপনার অ্যাকাউন্টটি নিষ্ক্রিয় করা হয়েছে। অনুগ্রহ করে ঠিকাদারের সাথে যোগাযোগ করুন।",
                            messageEn = "Your account is inactive and cannot sign in."
                        )
                        "INVALID_CREDENTIALS" -> SupabaseMemberLoginOutcome.Failure(
                            isNetworkOrNotFoundFallback = false,
                            messageBn = "মোবাইল নম্বর বা পাসওয়ার্ড সঠিক নয়। আবার চেষ্টা করুন।",
                            messageEn = "Incorrect mobile number or password. Please try again."
                        )
                        else -> SupabaseMemberLoginOutcome.Failure(
                            isNetworkOrNotFoundFallback = true,
                            messageBn = "এই মোবাইল নম্বরে ক্লাউডে কোনো অ্যাকাউন্ট পাওয়া যায়নি।",
                            messageEn = "No cloud account found for this mobile number."
                        )
                    }
                }

                SupabaseMemberLoginOutcome.Success(parsed)
            }
        } catch (_: IOException) {
            SupabaseMemberLoginOutcome.Failure(
                isNetworkOrNotFoundFallback = true,
                messageBn = "অফলাইন: লোকাল অ্যাকাউন্ট দিয়ে যাচাই করা হচ্ছে।",
                messageEn = "Offline: falling back to local verification."
            )
        }
    }

    override suspend fun updateMemberPassword(
        mobile: String,
        currentPasswordHash: String,
        newSalt: String,
        newHash: String
    ): Boolean = withContext(Dispatchers.IO) {
        val config = configStore.getConfig()
        if (!config.isConfigured()) return@withContext false

        val json = memberPwdReqAdapter.toJson(
            MemberPasswordUpdateRpcRequest(
                mobile = mobile,
                currentPasswordHash = currentPasswordHash,
                newSalt = newSalt,
                newHash = newHash
            )
        )
        val req = Request.Builder()
            .url("${config.normalizedUrl}/rest/v1/rpc/update_member_password_rpc")
            .post(json.toRequestBody(jsonMediaType))
            .addAnonOrUserAuthHeaders(config.anonKey)
            .addHeader("Content-Type", "application/json")
            .build()

        return@withContext runCatching {
            httpClient.newCall(req).execute().use { it.isSuccessful }
        }.getOrDefault(false)
    }

    suspend fun refreshSession(): Boolean = withContext(Dispatchers.IO) {
        val config = configStore.getConfig()
        val refreshToken = configStore.getRefreshToken() ?: return@withContext false
        if (!config.isConfigured()) return@withContext false

        val payload = refreshReqAdapter.toJson(SupabaseRefreshRequest(refreshToken = refreshToken))
        val request = Request.Builder()
            .url("${config.normalizedUrl}/auth/v1/token?grant_type=refresh_token")
            .post(payload.toRequestBody(jsonMediaType))
            .addHeader("apikey", config.anonKey)
            .addHeader("Content-Type", "application/json")
            .build()

        return@withContext try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use false
                val session = sessionResAdapter.fromJson(response.body?.string().orEmpty()) ?: return@use false
                val newAccess = session.accessToken ?: return@use false
                val newRefresh = session.refreshToken ?: refreshToken
                val uid = session.user?.id ?: configStore.getSupabaseUserId().orEmpty()
                val email = session.user?.email ?: configStore.getSupabaseUserEmail().orEmpty()
                configStore.saveAuthSession(newAccess, newRefresh, uid, email)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun <T> upsertRows(
        table: String,
        rows: List<T>,
        rowClass: Class<T>,
        onConflict: String = "organization_id,id"
    ): Result<Int> = withContext(Dispatchers.IO) {
        if (rows.isEmpty()) return@withContext Result.success(0)
        val config = configStore.getConfig()
        val accessToken = configStore.getAccessToken()
            ?: return@withContext Result.failure(IllegalStateException("Missing Supabase access token"))

        val listType = Types.newParameterizedType(List::class.java, rowClass)
        val adapter: JsonAdapter<List<T>> = moshi.adapter(listType)
        val jsonBody = adapter.toJson(rows)

        val url = "${config.normalizedUrl}/rest/v1/$table".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("on_conflict", onConflict)
            ?.build()
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid Supabase URL"))

        fun executeRequest(token: String): okhttp3.Response {
            val req = Request.Builder()
                .url(url)
                .post(jsonBody.toRequestBody(jsonMediaType))
                .addHeader("apikey", config.anonKey)
                .addHeader("Authorization", "Bearer $token")
                .addHeader("Content-Type", "application/json")
                .addHeader("Prefer", "resolution=merge-duplicates,return=minimal")
                .build()
            return httpClient.newCall(req).execute()
        }

        try {
            var response = executeRequest(accessToken)
            if (response.code == 401 && refreshSession()) {
                response.close()
                val refreshedToken = configStore.getAccessToken() ?: accessToken
                response = executeRequest(refreshedToken)
            }
            response.use { res ->
                if (!res.isSuccessful) {
                    val errBody = res.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IOException("Upsert $table failed (${res.code}): ${parseError(errBody).bestMessage()}")
                    )
                }
                Result.success(rows.size)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun <T> fetchRows(
        table: String,
        rowClass: Class<T>,
        filters: Map<String, String> = emptyMap()
    ): Result<List<T>> = withContext(Dispatchers.IO) {
        val config = configStore.getConfig()
        val accessToken = configStore.getAccessToken()
            ?: return@withContext Result.failure(IllegalStateException("Missing Supabase access token"))

        val urlBuilder = "${config.normalizedUrl}/rest/v1/$table".toHttpUrlOrNull()?.newBuilder()
            ?.addQueryParameter("select", "*")
            ?: return@withContext Result.failure(IllegalArgumentException("Invalid Supabase URL"))
        filters.forEach { (key, value) -> urlBuilder.addQueryParameter(key, value) }
        val url = urlBuilder.build()

        val listType = Types.newParameterizedType(List::class.java, rowClass)
        val adapter: JsonAdapter<List<T>> = moshi.adapter(listType)

        fun executeRequest(token: String): okhttp3.Response {
            val req = Request.Builder()
                .url(url)
                .get()
                .addHeader("apikey", config.anonKey)
                .addHeader("Authorization", "Bearer $token")
                .build()
            return httpClient.newCall(req).execute()
        }

        try {
            var response = executeRequest(accessToken)
            if (response.code == 401 && refreshSession()) {
                response.close()
                val refreshedToken = configStore.getAccessToken() ?: accessToken
                response = executeRequest(refreshedToken)
            }
            response.use { res ->
                val rawBody = res.body?.string().orEmpty()
                if (!res.isSuccessful) {
                    return@withContext Result.failure(
                        IOException("Fetch $table failed (${res.code}): ${parseError(rawBody).bestMessage()}")
                    )
                }
                val parsed = adapter.fromJson(rawBody) ?: emptyList()
                Result.success(parsed)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun Request.Builder.addAnonOrUserAuthHeaders(
        anonKey: String,
        userAccessToken: String? = null
    ): Request.Builder {
        addHeader("apikey", anonKey)
        val bearerToken = userAccessToken?.takeIf { it.isNotBlank() }
            ?: anonKey.takeUnless { it.startsWith("sb_publishable_") }
        if (!bearerToken.isNullOrBlank()) {
            addHeader("Authorization", "Bearer $bearerToken")
        }
        return this
    }

    private fun parseError(rawBody: String): SupabaseErrorDto {
        return try {
            if (rawBody.isBlank()) SupabaseErrorDto()
            else errorAdapter.fromJson(rawBody) ?: SupabaseErrorDto(message = rawBody.take(180))
        } catch (_: Exception) {
            SupabaseErrorDto(message = rawBody.take(180))
        }
    }

    companion object {
        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .build()
    }
}
