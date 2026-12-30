package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

private val Context.mastersDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "masters_education_prefs"
)

data class LocalAccount(
    val fullName: String,
    val username: String,
    val passwordHash: String,
    val role: UserRole,
    val detail: String
)

class LocalSessionStore(private val context: Context) {
    private val accountsKey = stringPreferencesKey("registered_accounts_json")
    private val recordsKey = stringPreferencesKey("local_records_json")
    private val lastRoleKey = stringPreferencesKey("last_session_role")
    private val lastNameKey = stringPreferencesKey("last_session_name")
    private val lastUserKey = stringPreferencesKey("last_session_username")
    private val lastDetailKey = stringPreferencesKey("last_session_detail")

    val accountsFlow: Flow<List<LocalAccount>> = context.mastersDataStore.data.map { prefs ->
        parseAccounts(prefs[accountsKey].orEmpty())
    }

    val localRecordsFlow: Flow<List<CampusRecord>> = context.mastersDataStore.data.map { prefs ->
        parseRecords(prefs[recordsKey].orEmpty())
    }

    suspend fun getSavedSession(): AuthSession? {
        val prefs = context.mastersDataStore.data.first()
        val username = prefs[lastUserKey] ?: return null
        val fullName = prefs[lastNameKey] ?: return null
        val roleRaw = prefs[lastRoleKey] ?: return null
        val detail = prefs[lastDetailKey].orEmpty()
        return AuthSession(
            fullName = fullName,
            username = username,
            role = UserRole.safeParse(roleRaw),
            detail = detail,
            firebaseUid = null,
            isGoogleSynced = false
        )
    }

    suspend fun saveSession(session: AuthSession) {
        context.mastersDataStore.edit { prefs ->
            prefs[lastRoleKey] = session.role.name
            prefs[lastNameKey] = session.fullName
            prefs[lastUserKey] = session.username
            prefs[lastDetailKey] = session.detail
        }
    }

    suspend fun clearSession() {
        context.mastersDataStore.edit { prefs ->
            prefs.remove(lastRoleKey)
            prefs.remove(lastNameKey)
            prefs.remove(lastUserKey)
            prefs.remove(lastDetailKey)
        }
    }

    suspend fun registerAccount(
        fullName: String,
        username: String,
        password: String,
        role: UserRole,
        detail: String
    ): Result<LocalAccount> {
        val cleanName = fullName.trim()
        val cleanUser = username.trim()
        if (ValidationUtils.isFixedStaffUsername(cleanUser)) {
            return Result.failure(IllegalArgumentException("That username is reserved for campus staff."))
        }
        val existing = accountsFlow.first()
        if (existing.any { it.username.equals(cleanUser, ignoreCase = true) }) {
            return Result.failure(IllegalArgumentException("Username '$cleanUser' is already registered."))
        }
        val newAccount = LocalAccount(
            fullName = cleanName,
            username = cleanUser,
            passwordHash = ValidationUtils.hashPassword(cleanUser, password),
            role = role,
            detail = detail.trim().take(60)
        )
        val updated = existing + newAccount
        context.mastersDataStore.edit { prefs ->
            prefs[accountsKey] = encodeAccounts(updated)
        }
        return Result.success(newAccount)
    }

    suspend fun authenticateAccount(username: String, password: String): Result<LocalAccount> {
        val cleanUser = username.trim()
        val existing = accountsFlow.first()
        val match = existing.firstOrNull { it.username.equals(cleanUser, ignoreCase = true) }
            ?: return Result.failure(IllegalArgumentException("Account not found. Please sign up first."))
        val hashed = ValidationUtils.hashPassword(match.username, password)
        return if (ValidationUtils.constantTimeEquals(hashed, match.passwordHash)) {
            Result.success(match)
        } else {
            Result.failure(IllegalArgumentException("Incorrect password. Please try again."))
        }
    }

    suspend fun addLocalRecord(record: CampusRecord): CampusRecord {
        val assigned = record.copy(id = record.id.ifBlank { "loc_${UUID.randomUUID().toString().take(8)}" })
        context.mastersDataStore.edit { prefs ->
            val current = parseRecords(prefs[recordsKey].orEmpty())
            prefs[recordsKey] = encodeRecords(listOf(assigned) + current)
        }
        return assigned
    }

    suspend fun toggleLocalRecordStatus(recordId: String, nextStatus: RecordStatus) {
        context.mastersDataStore.edit { prefs ->
            val current = parseRecords(prefs[recordsKey].orEmpty())
            val updated = current.map { item ->
                if (item.id == recordId) item.copy(status = nextStatus.name) else item
            }
            prefs[recordsKey] = encodeRecords(updated)
        }
    }

    suspend fun deleteLocalRecord(recordId: String) {
        context.mastersDataStore.edit { prefs ->
            val current = parseRecords(prefs[recordsKey].orEmpty())
            prefs[recordsKey] = encodeRecords(current.filterNot { it.id == recordId })
        }
    }

    private fun parseAccounts(raw: String): List<LocalAccount> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                LocalAccount(
                    fullName = obj.optString("fullName"),
                    username = obj.optString("username"),
                    passwordHash = obj.optString("passwordHash"),
                    role = UserRole.safeParse(obj.optString("role")),
                    detail = obj.optString("detail")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeAccounts(accounts: List<LocalAccount>): String {
        val arr = JSONArray()
        accounts.forEach { acc ->
            arr.put(
                JSONObject().apply {
                    put("fullName", acc.fullName)
                    put("username", acc.username)
                    put("passwordHash", acc.passwordHash)
                    put("role", acc.role.name)
                    put("detail", acc.detail)
                }
            )
        }
        return arr.toString()
    }

    private fun parseRecords(raw: String): List<CampusRecord> {
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val obj = arr.optJSONObject(i) ?: return@mapNotNull null
                CampusRecord(
                    id = obj.optString("id"),
                    userId = obj.optString("userId"),
                    role = obj.optString("role", UserRole.STUDENT.name),
                    category = obj.optString("category", RecordCategory.NOTICE.name),
                    title = obj.optString("title"),
                    subtitle = obj.optString("subtitle"),
                    status = obj.optString("status", RecordStatus.ACTIVE.name),
                    score = if (obj.has("score") && !obj.isNull("score")) obj.optLong("score") else null
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeRecords(records: List<CampusRecord>): String {
        val arr = JSONArray()
        records.forEach { rec ->
            arr.put(
                JSONObject().apply {
                    put("id", rec.id)
                    put("userId", rec.userId)
                    put("role", rec.role)
                    put("category", rec.category)
                    put("title", rec.title)
                    put("subtitle", rec.subtitle)
                    put("status", rec.status)
                    if (rec.score != null) put("score", rec.score)
                }
            )
        }
        return arr.toString()
    }
}
