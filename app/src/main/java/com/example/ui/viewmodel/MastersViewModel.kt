package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiHistoryEntry
import com.example.data.AiMode
import com.example.data.AuthSession
import com.example.data.CampusRecord
import com.example.data.FirestoreRepository
import com.example.data.GeminiAiRepository
import com.example.data.GroundingSource
import com.example.data.LocalSessionStore
import com.example.data.RecordCategory
import com.example.data.RecordStatus
import com.example.data.UserRole
import com.example.data.ValidationUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AiConsoleState(
    val mode: AiMode = AiMode.SEARCH,
    val prompt: String = "",
    val isLoading: Boolean = false,
    val responseText: String = "",
    val sources: List<GroundingSource> = emptyList(),
    val modelUsed: String = "",
    val errorMessage: String? = null,
    val savedBanner: String? = null
)

data class MainUiState(
    val session: AuthSession? = null,
    val authBusy: Boolean = false,
    val authError: String? = null,
    val authNotice: String? = null,
    val cloudRecords: List<CampusRecord> = emptyList(),
    val localRecords: List<CampusRecord> = emptyList(),
    val aiHistory: List<AiHistoryEntry> = emptyList(),
    val firestoreStatusMessage: String? = null,
    val actionMessage: String? = null,
    val aiState: AiConsoleState = AiConsoleState()
) {
    val activeRecords: List<CampusRecord>
        get() {
            val role = session?.role ?: return emptyList()
            val combined = if (session.isGoogleSynced) cloudRecords else localRecords
            return combined.filter { it.resolvedRole() == role || role == UserRole.ADMIN || role == UserRole.SUBADMIN }
        }
}

class MastersViewModel @JvmOverloads constructor(
    application: Application
) : AndroidViewModel(application) {

    private val localStore = LocalSessionStore(application.applicationContext)
    private val firestoreRepo = FirestoreRepository(application.applicationContext)
    private val aiRepo = GeminiAiRepository()
    private val auth: FirebaseAuth = Firebase.auth

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    private var recordsJob: Job? = null
    private var aiHistoryJob: Job? = null
    private var aiStreamJob: Job? = null

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        val currentSession = _uiState.value.session
        if (user != null) {
            if (currentSession != null) {
                _uiState.update {
                    it.copy(
                        session = currentSession.copy(
                            firebaseUid = user.uid,
                            isGoogleSynced = true
                        ),
                        firestoreStatusMessage = null
                    )
                }
            }
            attachCloudListeners(user.uid)
        } else {
            detachCloudListeners()
            if (currentSession != null && currentSession.isGoogleSynced) {
                _uiState.update {
                    it.copy(
                        session = currentSession.copy(
                            firebaseUid = null,
                            isGoogleSynced = false
                        ),
                        cloudRecords = emptyList(),
                        aiHistory = emptyList()
                    )
                }
            }
        }
    }

    init {
        viewModelScope.launch {
            localStore.localRecordsFlow.collect { local ->
                _uiState.update { it.copy(localRecords = local) }
            }
        }
        viewModelScope.launch {
            // Restore existing Google session or saved session if available
            val saved = localStore.getSavedSession()
            val fbUser = auth.currentUser
            if (fbUser != null && saved != null) {
                _uiState.update {
                    it.copy(
                        session = saved.copy(
                            firebaseUid = fbUser.uid,
                            isGoogleSynced = true
                        )
                    )
                }
                attachCloudListeners(fbUser.uid)
            } else if (fbUser != null) {
                _uiState.update {
                    it.copy(
                        session = AuthSession(
                            fullName = ValidationUtils.sanitizeFullNameInput(fbUser.displayName ?: "Educator").ifBlank { "Educator" },
                            username = ValidationUtils.sanitizeUsernameInput(fbUser.email?.substringBefore("@") ?: "campususer").ifBlank { "campususer" },
                            role = UserRole.TEACHER,
                            detail = "Google Synced",
                            firebaseUid = fbUser.uid,
                            isGoogleSynced = true
                        )
                    )
                }
                attachCloudListeners(fbUser.uid)
            }
        }
        auth.addAuthStateListener(authListener)
    }

    fun clearAuthFeedback() {
        _uiState.update { it.copy(authError = null, authNotice = null) }
    }

    fun clearActionMessage() {
        _uiState.update { it.copy(actionMessage = null) }
    }

    fun loginWithStaffCredentials(username: String, password: String) {
        val role = ValidationUtils.verifyFixedStaffCredentials(username, password)
        if (role == null) {
            _uiState.update {
                it.copy(
                    authError = "Invalid Admin or Sub-Admin credentials.",
                    authNotice = null
                )
            }
            return
        }
        val cleanUser = username.trim().lowercase()
        val displayName = if (role == UserRole.ADMIN) "Campus Admin" else "Sub Admin"
        val fbUser = auth.currentUser
        val session = AuthSession(
            fullName = displayName,
            username = cleanUser,
            role = role,
            detail = if (role == UserRole.ADMIN) "Master Control" else "Operations Desk",
            firebaseUid = fbUser?.uid,
            isGoogleSynced = fbUser != null
        )
        viewModelScope.launch {
            localStore.saveSession(session)
            _uiState.update {
                it.copy(
                    session = session,
                    authError = null,
                    authNotice = null,
                    aiState = AiConsoleState()
                )
            }
        }
    }

    fun signUpMember(
        role: UserRole,
        fullName: String,
        username: String,
        password: String,
        detail: String
    ) {
        if (!role.selfSignupAllowed) {
            _uiState.update { it.copy(authError = "Self sign-up is only for Teacher, Student, and Parent.") }
            return
        }
        val nameErr = ValidationUtils.validateFullName(fullName)
        if (nameErr != null) {
            _uiState.update { it.copy(authError = nameErr) }
            return
        }
        val userErr = ValidationUtils.validateUsername(username)
        if (userErr != null) {
            _uiState.update { it.copy(authError = userErr) }
            return
        }
        val passErr = ValidationUtils.validatePassword(password)
        if (passErr != null) {
            _uiState.update { it.copy(authError = passErr) }
            return
        }

        _uiState.update { it.copy(authBusy = true, authError = null, authNotice = null) }
        viewModelScope.launch {
            val result = localStore.registerAccount(fullName, username, password, role, detail)
            result.fold(
                onSuccess = { account ->
                    val fbUser = auth.currentUser
                    val session = AuthSession(
                        fullName = account.fullName,
                        username = account.username,
                        role = account.role,
                        detail = account.detail,
                        firebaseUid = fbUser?.uid,
                        isGoogleSynced = fbUser != null
                    )
                    localStore.saveSession(session)
                    if (fbUser != null) {
                        firestoreRepo.upsertUserProfile(
                            fullName = account.fullName,
                            username = account.username,
                            role = account.role,
                            detail = account.detail,
                            email = fbUser.email
                        )
                    }
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            session = session,
                            authError = null,
                            authNotice = "Welcome to ${account.role.displayName}!",
                            aiState = AiConsoleState()
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            authError = err.message ?: "Unable to create account."
                        )
                    }
                }
            )
        }
    }

    fun loginMember(role: UserRole, username: String, password: String) {
        val userErr = ValidationUtils.validateUsername(username)
        if (userErr != null) {
            _uiState.update { it.copy(authError = userErr) }
            return
        }
        val passErr = ValidationUtils.validatePassword(password)
        if (passErr != null) {
            _uiState.update { it.copy(authError = passErr) }
            return
        }

        _uiState.update { it.copy(authBusy = true, authError = null, authNotice = null) }
        viewModelScope.launch {
            val staffRole = ValidationUtils.verifyFixedStaffCredentials(username, password)
            if (staffRole != null) {
                _uiState.update { it.copy(authBusy = false) }
                loginWithStaffCredentials(username, password)
                return@launch
            }
            val result = localStore.authenticateAccount(username, password)
            result.fold(
                onSuccess = { account ->
                    val fbUser = auth.currentUser
                    val session = AuthSession(
                        fullName = account.fullName,
                        username = account.username,
                        role = account.role,
                        detail = account.detail,
                        firebaseUid = fbUser?.uid,
                        isGoogleSynced = fbUser != null
                    )
                    localStore.saveSession(session)
                    if (fbUser != null) {
                        firestoreRepo.upsertUserProfile(
                            fullName = account.fullName,
                            username = account.username,
                            role = account.role,
                            detail = account.detail,
                            email = fbUser.email
                        )
                    }
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            session = session,
                            authError = null,
                            aiState = AiConsoleState()
                        )
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            authBusy = false,
                            authError = err.message ?: "Invalid username or password."
                        )
                    }
                }
            )
        }
    }

    fun onGoogleSignInComplete(preferredRole: UserRole) {
        val fbUser = auth.currentUser ?: return
        val existing = _uiState.value.session
        val safeRole = existing?.role ?: if (preferredRole.selfSignupAllowed) preferredRole else UserRole.TEACHER
        val safeName = existing?.fullName
            ?: ValidationUtils.sanitizeFullNameInput(fbUser.displayName ?: "Campus Member").ifBlank { "Campus Member" }
        val safeUser = existing?.username
            ?: ValidationUtils.sanitizeUsernameInput(fbUser.email?.substringBefore("@") ?: "member${fbUser.uid.take(4)}").ifBlank { "member" }
        val safeDetail = existing?.detail ?: "Google Cloud Synced"

        val updatedSession = AuthSession(
            fullName = safeName,
            username = safeUser,
            role = safeRole,
            detail = safeDetail,
            firebaseUid = fbUser.uid,
            isGoogleSynced = true
        )

        viewModelScope.launch {
            localStore.saveSession(updatedSession)
            val syncResult = firestoreRepo.upsertUserProfile(
                fullName = safeName,
                username = safeUser,
                role = safeRole,
                detail = safeDetail,
                email = fbUser.email
            )
            _uiState.update {
                it.copy(
                    session = updatedSession,
                    authError = null,
                    authNotice = if (syncResult.isSuccess) "Google account synced with Cloud Firestore." else "Signed in with Google.",
                    actionMessage = if (syncResult.isSuccess) "Cloud sync active" else null
                )
            }
            attachCloudListeners(fbUser.uid)
        }
    }

    fun switchRolePreview(role: UserRole) {
        val current = _uiState.value.session ?: return
        // Only Admin can inspect other panels directly
        if (current.role != UserRole.ADMIN && role != current.role) return
        _uiState.update { it.copy(session = current.copy(role = role)) }
    }

    fun signOutSession() {
        aiStreamJob?.cancel()
        detachCloudListeners()
        viewModelScope.launch {
            localStore.clearSession()
            _uiState.update {
                MainUiState(localRecords = it.localRecords)
            }
        }
    }

    fun addCampusRecord(
        category: RecordCategory,
        title: String,
        subtitle: String,
        status: RecordStatus = RecordStatus.ACTIVE,
        score: Int? = null
    ) {
        val session = _uiState.value.session ?: return
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) {
            _uiState.update { it.copy(actionMessage = "Please enter a title first.") }
            return
        }

        viewModelScope.launch {
            if (session.isGoogleSynced && auth.currentUser != null) {
                val res = firestoreRepo.addRecord(
                    role = session.role,
                    category = category,
                    title = cleanTitle,
                    subtitle = subtitle,
                    status = status,
                    score = score
                )
                res.fold(
                    onSuccess = {
                        _uiState.update { it.copy(actionMessage = "Saved to Cloud Firestore.") }
                    },
                    onFailure = { err ->
                        _uiState.update { it.copy(actionMessage = err.message ?: "Cloud save failed.") }
                    }
                )
            } else {
                localStore.addLocalRecord(
                    CampusRecord(
                        userId = session.username,
                        role = session.role.name,
                        category = category.name,
                        title = cleanTitle,
                        subtitle = subtitle.trim().take(200),
                        status = status.name,
                        score = score?.toLong()
                    )
                )
                _uiState.update { it.copy(actionMessage = "Saved locally. Connect Google to cloud-sync.") }
            }
        }
    }

    fun cycleRecordStatus(record: CampusRecord) {
        val session = _uiState.value.session ?: return
        val next = when (record.resolvedStatus()) {
            RecordStatus.ACTIVE -> RecordStatus.COMPLETED
            RecordStatus.PENDING -> RecordStatus.ACTIVE
            RecordStatus.URGENT -> RecordStatus.COMPLETED
            RecordStatus.COMPLETED -> RecordStatus.ACTIVE
        }
        viewModelScope.launch {
            if (session.isGoogleSynced && auth.currentUser != null && !record.id.startsWith("loc_")) {
                firestoreRepo.updateRecordStatus(record.id, next).onFailure { err ->
                    _uiState.update { it.copy(actionMessage = err.message ?: "Status update failed.") }
                }
            } else {
                localStore.toggleLocalRecordStatus(record.id, next)
            }
        }
    }

    fun deleteRecord(record: CampusRecord) {
        val session = _uiState.value.session ?: return
        viewModelScope.launch {
            if (session.isGoogleSynced && auth.currentUser != null && !record.id.startsWith("loc_")) {
                firestoreRepo.deleteRecord(record.id).onFailure { err ->
                    _uiState.update { it.copy(actionMessage = err.message ?: "Delete failed.") }
                }
            } else {
                localStore.deleteLocalRecord(record.id)
            }
        }
    }

    // --- GEMINI AI STUDIO (Search Grounding + Deep Think) ---
    fun setAiMode(mode: AiMode) {
        _uiState.update {
            it.copy(
                aiState = it.aiState.copy(
                    mode = mode,
                    errorMessage = null,
                    savedBanner = null
                )
            )
        }
    }

    fun updateAiPrompt(prompt: String) {
        _uiState.update {
            it.copy(aiState = it.aiState.copy(prompt = prompt.take(500)))
        }
    }

    fun submitAiQuery(overridePrompt: String? = null) {
        val session = _uiState.value.session ?: return
        val query = (overridePrompt ?: _uiState.value.aiState.prompt).trim()
        if (query.isEmpty()) {
            _uiState.update {
                it.copy(aiState = it.aiState.copy(errorMessage = "Enter a question or prompt first."))
            }
            return
        }
        val mode = _uiState.value.aiState.mode
        aiStreamJob?.cancel()
        _uiState.update {
            it.copy(
                aiState = it.aiState.copy(
                    prompt = query,
                    isLoading = true,
                    responseText = "",
                    sources = emptyList(),
                    modelUsed = if (mode == AiMode.SEARCH) "gemini-helium • Search" else "gemini-4-carbon • High Think",
                    errorMessage = null,
                    savedBanner = null
                )
            )
        }

        aiStreamJob = viewModelScope.launch {
            val result = when (mode) {
                AiMode.SEARCH -> aiRepo.streamSearchGrounded(session.role, query) { update ->
                    _uiState.update { state ->
                        state.copy(
                            aiState = state.aiState.copy(
                                isLoading = false,
                                responseText = update.text,
                                sources = update.sources,
                                modelUsed = update.modelUsed
                            )
                        )
                    }
                }
                AiMode.THINK -> aiRepo.streamDeepThinking(session.role, query) { update ->
                    _uiState.update { state ->
                        state.copy(
                            aiState = state.aiState.copy(
                                isLoading = false,
                                responseText = update.text,
                                sources = update.sources,
                                modelUsed = update.modelUsed
                            )
                        )
                    }
                }
            }

            result.fold(
                onSuccess = { finalUpdate ->
                    _uiState.update { state ->
                        state.copy(
                            aiState = state.aiState.copy(
                                isLoading = false,
                                responseText = finalUpdate.text,
                                sources = finalUpdate.sources,
                                modelUsed = finalUpdate.modelUsed,
                                errorMessage = null
                            )
                        )
                    }
                    if (session.isGoogleSynced && auth.currentUser != null) {
                        val saved = firestoreRepo.saveAiHistory(
                            mode = mode,
                            prompt = query,
                            response = finalUpdate.text,
                            role = session.role
                        )
                        if (saved.isSuccess) {
                            _uiState.update { state ->
                                state.copy(
                                    aiState = state.aiState.copy(savedBanner = "Saved to your Cloud AI History")
                                )
                            }
                        }
                    }
                },
                onFailure = { error ->
                    Log.e("MastersVM", "AI request failed", error)
                    _uiState.update { state ->
                        state.copy(
                            aiState = state.aiState.copy(
                                isLoading = false,
                                errorMessage = error.localizedMessage ?: "AI request failed. Please try again."
                            )
                        )
                    }
                }
            )
        }
    }

    private fun attachCloudListeners(uid: String) {
        detachCloudListeners()
        recordsJob = viewModelScope.launch {
            firestoreRepo.observeRecords(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    _uiState.update {
                        it.copy(firestoreStatusMessage = (fsError ?: error).message ?: "Unable to sync records.")
                    }
                }
                .collect { items ->
                    _uiState.update { it.copy(cloudRecords = items, firestoreStatusMessage = null) }
                }
        }
        aiHistoryJob = viewModelScope.launch {
            firestoreRepo.observeAiHistory(uid)
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                }
                .collect { history ->
                    _uiState.update { it.copy(aiHistory = history) }
                }
        }
    }

    private fun detachCloudListeners() {
        recordsJob?.cancel()
        aiHistoryJob?.cancel()
        recordsJob = null
        aiHistoryJob = null
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        detachCloudListeners()
        aiStreamJob?.cancel()
    }
}
