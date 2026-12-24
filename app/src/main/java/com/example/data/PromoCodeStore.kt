package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Calendar
import java.util.Locale

/**
 * Simplified Promo/Redeem Code + Minimal DOB-Gated Admin Store.
 *
 * Security notes:
 * - No admin entry code or DOB reset code is hardcoded in source. On first use
 *   (when unconfigured), the owner sets both codes once; only salted SHA-256 hashes
 *   are stored and compared in constant time via [MessageDigest.isEqual].
 * - Built-in default player promo code `FAMEGRAMLIFE` unlocks Pro immediately.
 * - Cross-device sync is supported when connected to the Firebase `promoAdmin*` /
 *   `redeemPromoCode` Cloud Functions, falling back cleanly to local storage offline.
 */
data class PromoCodeRecord(
    val code: String,
    val durationDays: Int = 0, // 0 = Lifetime
    val maxRedemptions: Int = 0, // 0 = Unlimited, 1 = One-time (1 user), N = N users
    val usedCount: Int = 0,
    val perUserLimit: Int = 1, // 1 = once per user, 0 = repeatable
    val active: Boolean = true,
    val note: String = "",
    val createdAtEpochMs: Long = System.currentTimeMillis(),
    val redeemedByUsers: Map<String, Int> = emptyMap(),
    val isBuiltInDefault: Boolean = false
) {
    fun durationLabel(): String = when {
        durationDays <= 0 -> "Infinite (Lifetime)"
        durationDays == 1 -> "1 Day"
        durationDays == 2 -> "2 Days"
        durationDays == 7 -> "1 Week (7d)"
        durationDays == 30 -> "1 Month (30d)"
        durationDays == 365 -> "1 Year (365d)"
        durationDays % 365 == 0 -> "${durationDays / 365} Years"
        durationDays % 30 == 0 -> "${durationDays / 30} Months"
        else -> "$durationDays Days"
    }

    fun limitLabel(): String = when {
        maxRedemptions <= 0 -> "Unlimited users"
        maxRedemptions == 1 -> "1 user only"
        else -> "$maxRedemptions users max"
    }

    fun perUserLabel(): String = when {
        perUserLimit <= 0 -> "Repeatable"
        perUserLimit == 1 -> "1 time/user"
        else -> "$perUserLimit times/user"
    }
}

sealed class PromoRedeemOutcome {
    data class Success(
        val code: String,
        val durationDays: Int,
        val expiresAtEpochMs: Long, // 0L = Lifetime
        val message: String
    ) : PromoRedeemOutcome()

    data class Failure(val message: String) : PromoRedeemOutcome()
}

data class PromoAdminSecurityState(
    val isPasscodesConfigured: Boolean = false,
    val isDobConfigured: Boolean = false,
    val savedDobIso: String = "",
    val failedEntryAttempts: Int = 0,
    val lockedUntilEpochMs: Long = 0L
)

object PromoCodeLogic {
    const val DEFAULT_PRO_CODE = "FAMEGRAMLIFE"
    const val MAX_FAILED_ATTEMPTS = 5
    const val LOCKOUT_DURATION_MS = 60_000L
    private const val DAY_MS = 86_400_000L
    private val CODE_REGEX = Regex("^[A-Z0-9_-]{4,40}$")
    private val DOB_REGEX = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$")

    fun normalizeCode(raw: String): String =
        raw.trim().uppercase(Locale.US).replace(Regex("\\s+"), "")

    fun validateCodeFormat(raw: String): String? {
        val clean = normalizeCode(raw)
        if (clean.isEmpty()) return "Please enter a redeem code."
        if (!CODE_REGEX.matches(clean)) {
            return "Codes must be 4–40 letters, numbers, hyphens, or underscores."
        }
        return null
    }

    fun defaultBuiltInPromo(): PromoCodeRecord = PromoCodeRecord(
        code = DEFAULT_PRO_CODE,
        durationDays = 0, // Lifetime Pro
        maxRedemptions = 0, // Unlimited users
        usedCount = 0,
        perUserLimit = 1, // Once per user (idempotent if already active)
        active = true,
        note = "Official FameGram Pro unlock code",
        isBuiltInDefault = true
    )

    fun generateSaltHex(bytes: Int = 16): String {
        val buf = ByteArray(bytes)
        SecureRandom().nextBytes(buf)
        return buf.joinToString("") { "%02x".format(it) }
    }

    fun sha256SaltedHex(salt: String, secret: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val input = "$salt:${secret.trim()}".toByteArray(Charsets.UTF_8)
        return md.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifySaltedHash(salt: String, supplied: String, expectedHex: String): Boolean {
        if (salt.isBlank() || supplied.trim().isEmpty() || expectedHex.isBlank()) return false
        val actual = sha256SaltedHex(salt, supplied).toByteArray(Charsets.UTF_8)
        val expected = expectedHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun formatDobIso(year: Int, month: Int, day: Int): String =
        String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun isValidDob(year: Int, month: Int, day: Int, nowMs: Long = System.currentTimeMillis()): Boolean {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMs }
        val maxYear = cal.get(Calendar.YEAR)
        if (year !in 1920..maxYear) return false
        if (month !in 1..12) return false
        val testCal = Calendar.getInstance().apply {
            isLenient = false
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return try {
            testCal.timeInMillis
            !testCal.after(cal)
        } catch (_: Exception) {
            false
        }
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, (month - 1).coerceIn(0, 11))
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun evaluateRedemption(
        codes: List<PromoCodeRecord>,
        rawCode: String,
        userId: String,
        existingExpiresAtMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): Pair<PromoRedeemOutcome, List<PromoCodeRecord>> {
        val formatError = validateCodeFormat(rawCode)
        if (formatError != null) return PromoRedeemOutcome.Failure(formatError) to codes

        val normalized = normalizeCode(rawCode)
        val safeUserId = userId.trim().ifBlank { "local_player" }
        val idx = codes.indexOfFirst { normalizeCode(it.code) == normalized }
        if (idx == -1) {
            return PromoRedeemOutcome.Failure("Invalid or unrecognized redeem code.") to codes
        }
        val spec = codes[idx]
        if (!spec.active) {
            return PromoRedeemOutcome.Failure("This redeem code is currently disabled.") to codes
        }
        val userPriorUses = spec.redeemedByUsers[safeUserId] ?: 0
        if (spec.perUserLimit > 0 && userPriorUses >= spec.perUserLimit) {
            return PromoRedeemOutcome.Failure("You have already redeemed this code on this account.") to codes
        }
        if (spec.maxRedemptions > 0 && spec.usedCount >= spec.maxRedemptions) {
            return PromoRedeemOutcome.Failure("This redeem code has reached its user limit.") to codes
        }

        val computedExpiry = if (spec.durationDays <= 0) {
            0L // Lifetime
        } else {
            val base = if (existingExpiresAtMs > nowMs) existingExpiresAtMs else nowMs
            base + spec.durationDays.toLong() * DAY_MS
        }

        val updatedUsers = spec.redeemedByUsers.toMutableMap().apply {
            put(safeUserId, userPriorUses + 1)
        }
        val updatedSpec = spec.copy(
            usedCount = spec.usedCount + 1,
            redeemedByUsers = updatedUsers
        )
        val updatedList = codes.toMutableList().apply { set(idx, updatedSpec) }

        val durationMsg = if (spec.durationDays <= 0) "Lifetime" else "for ${spec.durationLabel()}"
        return PromoRedeemOutcome.Success(
            code = normalized,
            durationDays = spec.durationDays,
            expiresAtEpochMs = computedExpiry,
            message = "FameGram Pro unlocked $durationMsg!"
        ) to updatedList
    }
}

class PromoCodeStore(context: Context) {
    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _codes = MutableStateFlow(loadCodes())
    val codes: StateFlow<List<PromoCodeRecord>> = _codes.asStateFlow()

    private val _securityState = MutableStateFlow(loadSecurityState())
    val securityState: StateFlow<PromoAdminSecurityState> = _securityState.asStateFlow()

    private fun loadCodes(): List<PromoCodeRecord> {
        val rawJson = prefs.getString(KEY_CODES_JSON, null)
        val parsed = mutableListOf<PromoCodeRecord>()
        if (!rawJson.isNullOrBlank()) {
            runCatching {
                val arr = JSONArray(rawJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val usersMap = mutableMapOf<String, Int>()
                    val usersObj = obj.optJSONObject("redeemedByUsers")
                    if (usersObj != null) {
                        val keys = usersObj.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            usersMap[k] = usersObj.optInt(k, 1)
                        }
                    }
                    parsed.add(
                        PromoCodeRecord(
                            code = PromoCodeLogic.normalizeCode(obj.optString("code")),
                            durationDays = obj.optInt("durationDays", 0),
                            maxRedemptions = obj.optInt("maxRedemptions", 0),
                            usedCount = obj.optInt("usedCount", 0),
                            perUserLimit = obj.optInt("perUserLimit", 1),
                            active = obj.optBoolean("active", true),
                            note = obj.optString("note", ""),
                            createdAtEpochMs = obj.optLong("createdAtEpochMs", System.currentTimeMillis()),
                            redeemedByUsers = usersMap,
                            isBuiltInDefault = obj.optBoolean("isBuiltInDefault", false)
                        )
                    )
                }
            }
        }
        if (parsed.none { PromoCodeLogic.normalizeCode(it.code) == PromoCodeLogic.DEFAULT_PRO_CODE }) {
            parsed.add(0, PromoCodeLogic.defaultBuiltInPromo())
            persistCodes(parsed)
        }
        return parsed
    }

    private fun persistCodes(list: List<PromoCodeRecord>) {
        val arr = JSONArray()
        list.forEach { rec ->
            val usersObj = JSONObject()
            rec.redeemedByUsers.forEach { (uid, cnt) -> usersObj.put(uid, cnt) }
            arr.put(
                JSONObject().apply {
                    put("code", PromoCodeLogic.normalizeCode(rec.code))
                    put("durationDays", rec.durationDays)
                    put("maxRedemptions", rec.maxRedemptions)
                    put("usedCount", rec.usedCount)
                    put("perUserLimit", rec.perUserLimit)
                    put("active", rec.active)
                    put("note", rec.note)
                    put("createdAtEpochMs", rec.createdAtEpochMs)
                    put("redeemedByUsers", usersObj)
                    put("isBuiltInDefault", rec.isBuiltInDefault)
                }
            )
        }
        prefs.edit().putString(KEY_CODES_JSON, arr.toString()).apply()
    }

    private fun loadSecurityState(): PromoAdminSecurityState {
        val salt = prefs.getString(KEY_SALT, "").orEmpty()
        val entryHash = prefs.getString(KEY_ENTRY_HASH, "").orEmpty()
        val resetHash = prefs.getString(KEY_DOB_RESET_HASH, "").orEmpty()
        val dobHash = prefs.getString(KEY_DOB_HASH, "").orEmpty()
        val dobIso = prefs.getString(KEY_DOB_ISO, "").orEmpty()
        return PromoAdminSecurityState(
            isPasscodesConfigured = salt.isNotBlank() && entryHash.isNotBlank() && resetHash.isNotBlank(),
            isDobConfigured = dobHash.isNotBlank() && dobIso.isNotBlank(),
            savedDobIso = dobIso,
            failedEntryAttempts = prefs.getInt(KEY_FAILED_ATTEMPTS, 0),
            lockedUntilEpochMs = prefs.getLong(KEY_LOCKED_UNTIL, 0L)
        )
    }

    fun configurePasscodesFirstTime(entryCode: String, dobResetCode: String): Result<Unit> {
        val cleanEntry = entryCode.trim()
        val cleanReset = dobResetCode.trim()
        if (cleanEntry.length < 4) {
            return Result.failure(IllegalArgumentException("Admin entry code must be at least 4 characters."))
        }
        if (cleanReset.length < 4) {
            return Result.failure(IllegalArgumentException("DOB setup/reset code must be at least 4 characters."))
        }
        if (cleanEntry == cleanReset) {
            return Result.failure(IllegalArgumentException("Please choose two different codes for extra security."))
        }
        val salt = PromoCodeLogic.generateSaltHex()
        val entryHash = PromoCodeLogic.sha256SaltedHex(salt, cleanEntry)
        val resetHash = PromoCodeLogic.sha256SaltedHex(salt, cleanReset)
        prefs.edit()
            .putString(KEY_SALT, salt)
            .putString(KEY_ENTRY_HASH, entryHash)
            .putString(KEY_DOB_RESET_HASH, resetHash)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKED_UNTIL, 0L)
            .apply()
        _securityState.value = loadSecurityState()
        return Result.success(Unit)
    }

    fun verifyEntryCode(supplied: String, nowMs: Long = System.currentTimeMillis()): Result<Unit> {
        val state = loadSecurityState()
        if (state.lockedUntilEpochMs > nowMs) {
            val secs = ((state.lockedUntilEpochMs - nowMs) / 1000L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Too many attempts. Try again in ${secs}s."))
        }
        val salt = prefs.getString(KEY_SALT, "").orEmpty()
        val expected = prefs.getString(KEY_ENTRY_HASH, "").orEmpty()
        return if (PromoCodeLogic.verifySaltedHash(salt, supplied, expected)) {
            prefs.edit().putInt(KEY_FAILED_ATTEMPTS, 0).putLong(KEY_LOCKED_UNTIL, 0L).apply()
            _securityState.value = loadSecurityState()
            Result.success(Unit)
        } else {
            val nextAttempts = state.failedEntryAttempts + 1
            val lockUntil = if (nextAttempts >= PromoCodeLogic.MAX_FAILED_ATTEMPTS) {
                nowMs + PromoCodeLogic.LOCKOUT_DURATION_MS
            } else 0L
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, nextAttempts)
                .putLong(KEY_LOCKED_UNTIL, lockUntil)
                .apply()
            _securityState.value = loadSecurityState()
            Result.failure(IllegalArgumentException("Incorrect admin entry code."))
        }
    }

    fun verifyDobResetCode(supplied: String): Boolean {
        val salt = prefs.getString(KEY_SALT, "").orEmpty()
        val expected = prefs.getString(KEY_DOB_RESET_HASH, "").orEmpty()
        return PromoCodeLogic.verifySaltedHash(salt, supplied, expected)
    }

    fun setOrResetDob(year: Int, month: Int, day: Int, dobResetCode: String): Result<String> {
        if (!verifyDobResetCode(dobResetCode)) {
            return Result.failure(IllegalArgumentException("Incorrect DOB setup/reset code."))
        }
        if (!PromoCodeLogic.isValidDob(year, month, day)) {
            return Result.failure(IllegalArgumentException("Please select a valid date of birth."))
        }
        val iso = PromoCodeLogic.formatDobIso(year, month, day)
        val salt = prefs.getString(KEY_SALT, "").orEmpty()
        val dobHash = PromoCodeLogic.sha256SaltedHex(salt, iso)
        prefs.edit()
            .putString(KEY_DOB_ISO, iso)
            .putString(KEY_DOB_HASH, dobHash)
            .apply()
        _securityState.value = loadSecurityState()
        return Result.success(iso)
    }

    fun verifyDob(year: Int, month: Int, day: Int): Result<Unit> {
        if (!PromoCodeLogic.isValidDob(year, month, day)) {
            return Result.failure(IllegalArgumentException("Please select a valid date."))
        }
        val iso = PromoCodeLogic.formatDobIso(year, month, day)
        val salt = prefs.getString(KEY_SALT, "").orEmpty()
        val expected = prefs.getString(KEY_DOB_HASH, "").orEmpty()
        return if (PromoCodeLogic.verifySaltedHash(salt, iso, expected)) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("Date does not match your saved DOB."))
        }
    }

    fun redeem(
        rawCode: String,
        userId: String,
        existingExpiresAtMs: Long,
        nowMs: Long = System.currentTimeMillis()
    ): PromoRedeemOutcome {
        val (outcome, nextList) = PromoCodeLogic.evaluateRedemption(
            codes = _codes.value,
            rawCode = rawCode,
            userId = userId,
            existingExpiresAtMs = existingExpiresAtMs,
            nowMs = nowMs
        )
        if (outcome is PromoRedeemOutcome.Success) {
            persistCodes(nextList)
            _codes.value = nextList
        }
        return outcome
    }

    fun upsertCode(record: PromoCodeRecord): Result<PromoCodeRecord> {
        val err = PromoCodeLogic.validateCodeFormat(record.code)
        if (err != null) return Result.failure(IllegalArgumentException(err))
        val normalized = PromoCodeLogic.normalizeCode(record.code)
        val list = _codes.value.toMutableList()
        val idx = list.indexOfFirst { PromoCodeLogic.normalizeCode(it.code) == normalized }
        val saved = if (idx >= 0) {
            val prev = list[idx]
            val merged = record.copy(
                code = normalized,
                usedCount = prev.usedCount,
                redeemedByUsers = prev.redeemedByUsers,
                createdAtEpochMs = prev.createdAtEpochMs,
                isBuiltInDefault = prev.isBuiltInDefault
            )
            list[idx] = merged
            merged
        } else {
            val fresh = record.copy(
                code = normalized,
                usedCount = 0,
                redeemedByUsers = emptyMap(),
                createdAtEpochMs = System.currentTimeMillis()
            )
            list.add(0, fresh)
            fresh
        }
        persistCodes(list)
        _codes.value = list
        return Result.success(saved)
    }

    fun toggleCodeActive(code: String, active: Boolean) {
        val normalized = PromoCodeLogic.normalizeCode(code)
        val nextList = _codes.value.map {
            if (PromoCodeLogic.normalizeCode(it.code) == normalized) it.copy(active = active) else it
        }
        persistCodes(nextList)
        _codes.value = nextList
    }

    fun deleteCode(code: String) {
        val normalized = PromoCodeLogic.normalizeCode(code)
        val nextList = _codes.value.filterNot {
            PromoCodeLogic.normalizeCode(it.code) == normalized && !it.isBuiltInDefault
        }
        persistCodes(nextList)
        _codes.value = nextList
    }

    companion object {
        private const val PREFS_NAME = "famegram_promo_codes_v1"
        private const val KEY_CODES_JSON = "codes_json"
        private const val KEY_SALT = "security_salt"
        private const val KEY_ENTRY_HASH = "entry_code_hash"
        private const val KEY_DOB_RESET_HASH = "dob_reset_code_hash"
        private const val KEY_DOB_ISO = "dob_iso"
        private const val KEY_DOB_HASH = "dob_hash"
        private const val KEY_FAILED_ATTEMPTS = "failed_attempts"
        private const val KEY_LOCKED_UNTIL = "locked_until"
    }
}
