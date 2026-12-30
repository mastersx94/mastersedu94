package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.core.signOutGoogle
import com.example.data.AiMode
import com.example.data.AuthSession
import com.example.data.CampusRecord
import com.example.data.RecordCategory
import com.example.data.RecordStatus
import com.example.data.UserRole
import com.example.ui.components.Clay3DButton
import com.example.ui.components.Clay3DCard
import com.example.ui.components.Clay3DIconBadge
import com.example.ui.components.Clay3DStatTile
import com.example.ui.components.Clay3DTextField
import com.example.ui.components.Pastel3DBackground
import com.example.ui.components.RoleArtBanner
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.HairlineSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SuccessDeep
import com.example.ui.theme.SuccessSoft
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningSoft
import com.example.ui.viewmodel.MainUiState

private enum class PanelTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Dashboard),
    RECORDS("Workspace", Icons.Filled.FolderOpen),
    AI_STUDIO("AI Studio", Icons.Filled.AutoAwesome),
    PROFILE("Profile", Icons.Filled.Person)
}

@Composable
fun RolePanelScreen(
    session: AuthSession,
    uiState: MainUiState,
    onAddRecord: (RecordCategory, String, String, RecordStatus, Int?) -> Unit,
    onToggleRecordStatus: (CampusRecord) -> Unit,
    onDeleteRecord: (CampusRecord) -> Unit,
    onAiModeChange: (AiMode) -> Unit,
    onAiPromptChange: (String) -> Unit,
    onAiSubmit: (String?) -> Unit,
    onGoogleSignInSuccess: (UserRole) -> Unit,
    onSwitchRoleAdmin: (UserRole) -> Unit,
    onSignOut: () -> Unit,
    onDismissActionMessage: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeTab by rememberSaveable { mutableStateOf(PanelTab.HOME) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var selectedFilter by rememberSaveable { mutableStateOf<String>("ALL") }
    var googleBusy by remember { mutableStateOf(false) }
    var syncError by remember { mutableStateOf<String?>(null) }

    val role = session.role
    val isMasterAdmin = remember(session.username) { session.username.equals("admin", ignoreCase = true) }

    BackHandler(enabled = activeTab != PanelTab.HOME) {
        activeTab = PanelTab.HOME
    }

    val roleIcon = when (role) {
        UserRole.ADMIN -> Icons.Filled.AdminPanelSettings
        UserRole.SUBADMIN -> Icons.Filled.SupervisorAccount
        UserRole.TEACHER -> Icons.Filled.MenuBook
        UserRole.STUDENT -> Icons.Filled.School
        UserRole.PARENT -> Icons.Filled.FamilyRestroom
    }

    val roleBannerRes = when (role) {
        UserRole.ADMIN, UserRole.SUBADMIN -> R.drawable.img_admin_hub
        UserRole.TEACHER -> R.drawable.img_teacher_studio
        UserRole.STUDENT, UserRole.PARENT -> R.drawable.img_student_learning
    }

    val allowedCategories = remember(role) {
        when (role) {
            UserRole.ADMIN -> listOf(RecordCategory.POLICY, RecordCategory.NOTICE, RecordCategory.SCHEDULE, RecordCategory.MESSAGE)
            UserRole.SUBADMIN -> listOf(RecordCategory.SCHEDULE, RecordCategory.NOTICE, RecordCategory.ATTENDANCE, RecordCategory.MESSAGE)
            UserRole.TEACHER -> listOf(RecordCategory.ASSIGNMENT, RecordCategory.ATTENDANCE, RecordCategory.GRADE, RecordCategory.NOTICE)
            UserRole.STUDENT -> listOf(RecordCategory.ASSIGNMENT, RecordCategory.STUDENT_NOTE, RecordCategory.GRADE, RecordCategory.SCHEDULE)
            UserRole.PARENT -> listOf(RecordCategory.MESSAGE, RecordCategory.ATTENDANCE, RecordCategory.GRADE, RecordCategory.NOTICE)
        }
    }

    val filteredRecords = remember(uiState.activeRecords, selectedFilter) {
        if (selectedFilter == "ALL") uiState.activeRecords
        else uiState.activeRecords.filter { it.category == selectedFilter }
    }

    val connectGoogleAction: () -> Unit = {
        syncError = null
        googleBusy = true
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                googleBusy = false
                onGoogleSignInSuccess(role)
            },
            onAuthError = { msg ->
                googleBusy = false
                syncError = msg
            },
            scope = scope,
            onAuthCancelled = { googleBusy = false }
        )
    }

    val signOutAction: () -> Unit = {
        signOutGoogle(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = onSignOut
        )
    }

    Pastel3DBackground(
        accentColor = role.primaryColor,
        secondaryColor = role.accentColor,
        tertiaryColor = Color(0xFF06B6D4)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .fillMaxHeight()
                            .safeDrawingPadding()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        Clay3DIconBadge(
                            icon = roleIcon,
                            primaryColor = role.primaryColor,
                            accentColor = role.accentColor,
                            deepColor = role.deepColor,
                            size = 44.dp,
                            iconSize = 22.dp
                        )
                        Spacer(Modifier.height(20.dp))
                        PanelTab.entries.forEach { tab ->
                            NavigationRailItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) }
                            )
                        }
                    }
                }

                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    floatingActionButton = {
                        if (activeTab == PanelTab.HOME || activeTab == PanelTab.RECORDS) {
                            FloatingActionButton(
                                onClick = { showAddDialog = true },
                                containerColor = role.primaryColor,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(18.dp),
                                elevation = FloatingActionButtonDefaults.elevation(8.dp),
                                modifier = Modifier
                                    .windowInsetsPadding(if (useRail) WindowInsets.navigationBars else WindowInsets(0))
                                    .testTag("add_record_fab")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Add new item")
                            }
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            ClayBottomNavBar(
                                activeTab = activeTab,
                                accentColor = role.primaryColor,
                                softColor = role.softColor,
                                onSelectTab = { activeTab = it }
                            )
                        }
                    }
                ) { innerPadding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .safeDrawingPadding()
                            .padding(horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            // Top Bar
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Clay3DIconBadge(
                                        icon = roleIcon,
                                        primaryColor = role.primaryColor,
                                        accentColor = role.accentColor,
                                        deepColor = role.deepColor,
                                        size = 46.dp,
                                        iconSize = 23.dp
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = role.displayName,
                                            style = MaterialTheme.typography.titleLarge,
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Hi, ${session.fullName} (@${session.username})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    onClick = { if (!session.isGoogleSynced) connectGoogleAction() else activeTab = PanelTab.PROFILE },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (session.isGoogleSynced) SuccessSoft else WarningSoft,
                                    border = BorderStroke(
                                        1.dp,
                                        if (session.isGoogleSynced) SuccessDeep.copy(alpha = 0.2f) else WarningAmber.copy(alpha = 0.35f)
                                    ),
                                    modifier = Modifier.testTag("cloud_sync_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (session.isGoogleSynced) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                            contentDescription = "Cloud sync status",
                                            tint = if (session.isGoogleSynced) SuccessDeep else WarningAmber,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = if (session.isGoogleSynced) "Synced" else "Local",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (session.isGoogleSynced) SuccessDeep else Color(0xFF92400E)
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = signOutAction,
                                    modifier = Modifier.testTag("logout_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Logout,
                                        contentDescription = "Sign out",
                                        tint = InkSecondary
                                    )
                                }
                            }

                            // Admin-only 5-panel switcher
                            if (isMasterAdmin) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(bottom = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    UserRole.entries.forEach { target ->
                                        val selected = role == target
                                        Surface(
                                            onClick = { onSwitchRoleAdmin(target) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (selected) target.primaryColor else Color.White,
                                            border = BorderStroke(1.dp, if (selected) target.deepColor else HairlineSoft),
                                            modifier = Modifier.testTag("admin_switch_${target.name.lowercase()}")
                                        ) {
                                            Text(
                                                text = target.shortLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) Color.White else InkSecondary,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Action / Status Banner
                            AnimatedVisibility(visible = uiState.actionMessage != null || syncError != null) {
                                Surface(
                                    color = if (syncError != null) Color(0xFFFFF1F2) else SuccessSoft,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = syncError ?: uiState.actionMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (syncError != null) ErrorCoral else SuccessDeep,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = {
                                            syncError = null
                                            onDismissActionMessage()
                                        }) {
                                            Text("OK", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }

                            // Tab Content
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "panel_tab_content",
                                modifier = Modifier.weight(1f)
                            ) { tab ->
                                when (tab) {
                                    PanelTab.HOME -> {
                                        HomeDashboardList(
                                            role = role,
                                            bannerRes = roleBannerRes,
                                            records = uiState.activeRecords,
                                            isSynced = session.isGoogleSynced,
                                            googleBusy = googleBusy,
                                            onConnectGoogle = connectGoogleAction,
                                            onOpenAiSearch = {
                                                onAiModeChange(AiMode.SEARCH)
                                                activeTab = PanelTab.AI_STUDIO
                                            },
                                            onOpenAiThink = {
                                                onAiModeChange(AiMode.THINK)
                                                activeTab = PanelTab.AI_STUDIO
                                            },
                                            onOpenAdd = { showAddDialog = true },
                                            onToggleStatus = onToggleRecordStatus,
                                            onDelete = onDeleteRecord
                                        )
                                    }
                                    PanelTab.RECORDS -> {
                                        WorkspaceRecordsList(
                                            role = role,
                                            allowedCategories = allowedCategories,
                                            selectedFilter = selectedFilter,
                                            onSelectFilter = { selectedFilter = it },
                                            records = filteredRecords,
                                            onToggleStatus = onToggleRecordStatus,
                                            onDelete = onDeleteRecord,
                                            onOpenAdd = { showAddDialog = true }
                                        )
                                    }
                                    PanelTab.AI_STUDIO -> {
                                        LazyColumn(
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(bottom = 96.dp)
                                        ) {
                                            item {
                                                AiStudioSection(
                                                    role = role,
                                                    aiState = uiState.aiState,
                                                    aiHistory = uiState.aiHistory,
                                                    onModeChange = onAiModeChange,
                                                    onPromptChange = onAiPromptChange,
                                                    onSubmit = onAiSubmit
                                                )
                                            }
                                        }
                                    }
                                    PanelTab.PROFILE -> {
                                        ProfileTabContent(
                                            session = session,
                                            roleIcon = roleIcon,
                                            recordCount = uiState.activeRecords.size,
                                            aiHistoryCount = uiState.aiHistory.size,
                                            googleBusy = googleBusy,
                                            onConnectGoogle = connectGoogleAction,
                                            onSignOut = signOutAction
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

    if (showAddDialog) {
        AddRecordDialog(
            role = role,
            categories = allowedCategories,
            onDismiss = { showAddDialog = false },
            onSave = { cat, title, subtitle, status, score ->
                onAddRecord(cat, title, subtitle, status, score)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun HomeDashboardList(
    role: UserRole,
    bannerRes: Int,
    records: List<CampusRecord>,
    isSynced: Boolean,
    googleBusy: Boolean,
    onConnectGoogle: () -> Unit,
    onOpenAiSearch: () -> Unit,
    onOpenAiThink: () -> Unit,
    onOpenAdd: () -> Unit,
    onToggleStatus: (CampusRecord) -> Unit,
    onDelete: (CampusRecord) -> Unit
) {
    val activeCount = records.count { it.resolvedStatus() == RecordStatus.ACTIVE || it.resolvedStatus() == RecordStatus.PENDING }
    val completedCount = records.count { it.resolvedStatus() == RecordStatus.COMPLETED }
    val scoredRecords = records.mapNotNull { it.score }
    val avgScoreLabel = if (scoredRecords.isNotEmpty()) "${scoredRecords.average().toInt()}%" else "—"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            RoleArtBanner(
                drawableRes = bannerRes,
                contentDescription = "${role.displayName} illustration",
                aspectRatio = 16f / 8.5f,
                cornerRadius = 26.dp
            )
        }

        if (!isSynced) {
            item {
                Clay3DCard(
                    cornerRadius = 20.dp,
                    depth = 4.dp,
                    faceColor = Color.White,
                    shadowColor = role.primaryColor.copy(alpha = 0.2f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sync with Google Cloud",
                                style = MaterialTheme.typography.titleSmall,
                                color = InkPrimary
                            )
                            Text(
                                text = "Back up records & AI history across devices.",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Clay3DButton(
                            text = "Connect",
                            icon = Icons.Filled.Security,
                            primaryColor = role.primaryColor,
                            accentColor = role.accentColor,
                            deepColor = role.deepColor,
                            isLoading = googleBusy,
                            height = 44.dp,
                            depth = 3.dp,
                            onClick = onConnectGoogle,
                            modifier = Modifier.width(126.dp),
                            testTag = "panel_connect_google_btn"
                        )
                    }
                }
            }
        }

        // 3D Stat Grid
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Clay3DStatTile(
                    label = when (role) {
                        UserRole.ADMIN -> "Active Policies"
                        UserRole.SUBADMIN -> "Open Tasks"
                        UserRole.TEACHER -> "Active Items"
                        UserRole.STUDENT -> "Pending Tasks"
                        UserRole.PARENT -> "Active Updates"
                    },
                    value = activeCount.toString(),
                    icon = Icons.Filled.NotificationsActive,
                    primaryColor = role.primaryColor,
                    softColor = role.softColor,
                    shadowColor = role.primaryColor.copy(alpha = 0.2f),
                    modifier = Modifier.weight(1f)
                )
                Clay3DStatTile(
                    label = "Completed",
                    value = completedCount.toString(),
                    icon = Icons.Filled.CheckCircle,
                    primaryColor = SuccessDeep,
                    softColor = SuccessSoft,
                    shadowColor = SuccessDeep.copy(alpha = 0.16f),
                    modifier = Modifier.weight(1f)
                )
                Clay3DStatTile(
                    label = "Avg Score",
                    value = avgScoreLabel,
                    icon = Icons.Filled.Grade,
                    primaryColor = Color(0xFFD97706),
                    softColor = WarningSoft,
                    shadowColor = WarningAmber.copy(alpha = 0.25f),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick 3D Action Shortcuts
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Clay3DButton(
                    text = "Web Search AI",
                    icon = Icons.Filled.AutoAwesome,
                    primaryColor = Color(0xFF0284C7),
                    accentColor = Color(0xFF38BDF8),
                    deepColor = Color(0xFF0369A1),
                    height = 48.dp,
                    depth = 4.dp,
                    onClick = onOpenAiSearch,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_ai_search_btn"
                )
                Clay3DButton(
                    text = "Deep Think AI",
                    icon = Icons.Filled.School,
                    primaryColor = Color(0xFF7C3AED),
                    accentColor = Color(0xFFA78BFA),
                    deepColor = Color(0xFF5B21B6),
                    height = 48.dp,
                    depth = 4.dp,
                    onClick = onOpenAiThink,
                    modifier = Modifier.weight(1f),
                    testTag = "quick_ai_think_btn"
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent ${role.shortLabel} Activity",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary
                )
                TextButton(onClick = onOpenAdd) {
                    Text("+ Add New", color = role.primaryColor, style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        if (records.isEmpty()) {
            item {
                EmptyWorkspaceCard(
                    role = role,
                    onAddClick = onOpenAdd
                )
            }
        } else {
            items(records.take(6), key = { it.id }) { item ->
                RecordItemCard(
                    record = item,
                    accentColor = role.primaryColor,
                    onToggleStatus = { onToggleStatus(item) },
                    onDelete = { onDelete(item) }
                )
            }
        }
    }
}

@Composable
private fun WorkspaceRecordsList(
    role: UserRole,
    allowedCategories: List<RecordCategory>,
    selectedFilter: String,
    onSelectFilter: (String) -> Unit,
    records: List<CampusRecord>,
    onToggleStatus: (CampusRecord) -> Unit,
    onDelete: (CampusRecord) -> Unit,
    onOpenAdd: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip3D(
                    label = "All",
                    selected = selectedFilter == "ALL",
                    accentColor = role.primaryColor,
                    onClick = { onSelectFilter("ALL") }
                )
                allowedCategories.forEach { cat ->
                    FilterChip3D(
                        label = cat.label,
                        selected = selectedFilter == cat.name,
                        accentColor = role.primaryColor,
                        onClick = { onSelectFilter(cat.name) }
                    )
                }
            }
        }

        if (records.isEmpty()) {
            item {
                EmptyWorkspaceCard(role = role, onAddClick = onOpenAdd)
            }
        } else {
            items(records, key = { it.id }) { item ->
                RecordItemCard(
                    record = item,
                    accentColor = role.primaryColor,
                    onToggleStatus = { onToggleStatus(item) },
                    onDelete = { onDelete(item) }
                )
            }
        }
    }
}

@Composable
private fun ProfileTabContent(
    session: AuthSession,
    roleIcon: ImageVector,
    recordCount: Int,
    aiHistoryCount: Int,
    googleBusy: Boolean,
    onConnectGoogle: () -> Unit,
    onSignOut: () -> Unit
) {
    val role = session.role
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        item {
            Clay3DCard(
                cornerRadius = 26.dp,
                depth = 6.dp,
                faceColor = Color.White,
                shadowColor = role.primaryColor.copy(alpha = 0.22f),
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Clay3DIconBadge(
                        icon = roleIcon,
                        primaryColor = role.primaryColor,
                        accentColor = role.accentColor,
                        deepColor = role.deepColor,
                        size = 72.dp,
                        iconSize = 36.dp,
                        cornerRadius = 24.dp
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = session.fullName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = InkPrimary
                    )
                    Text(
                        text = "@${session.username} • ${role.displayName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = role.primaryColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (session.detail.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = role.softColor
                        ) {
                            Text(
                                text = session.detail,
                                style = MaterialTheme.typography.labelMedium,
                                color = role.deepColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Clay3DStatTile(
                            label = "Records",
                            value = recordCount.toString(),
                            icon = Icons.AutoMirrored.Filled.Assignment,
                            primaryColor = role.primaryColor,
                            softColor = role.softColor,
                            shadowColor = role.primaryColor.copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f)
                        )
                        Clay3DStatTile(
                            label = "AI Saved",
                            value = aiHistoryCount.toString(),
                            icon = Icons.Filled.AutoAwesome,
                            primaryColor = Color(0xFF7C3AED),
                            softColor = Color(0xFFF5F3FF),
                            shadowColor = Color(0xFF7C3AED).copy(alpha = 0.16f),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            if (!session.isGoogleSynced) {
                Clay3DButton(
                    text = "Sign in with Google for Cloud Sync",
                    icon = Icons.Filled.Security,
                    primaryColor = role.primaryColor,
                    accentColor = role.accentColor,
                    deepColor = role.deepColor,
                    isLoading = googleBusy,
                    onClick = onConnectGoogle,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Clay3DCard(
                    cornerRadius = 18.dp,
                    depth = 4.dp,
                    faceColor = SuccessSoft,
                    shadowColor = SuccessDeep.copy(alpha = 0.18f),
                    contentPadding = PaddingValues(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudDone, contentDescription = null, tint = SuccessDeep)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Connected to Google & Cloud Firestore",
                            style = MaterialTheme.typography.titleSmall,
                            color = SuccessDeep
                        )
                    }
                }
            }
        }

        item {
            Clay3DButton(
                text = "Sign Out of ${role.shortLabel} Panel",
                icon = Icons.AutoMirrored.Filled.Logout,
                primaryColor = ErrorCoral,
                accentColor = Color(0xFFFB7185),
                deepColor = Color(0xFF9F1239),
                onClick = onSignOut,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_signout_button"
            )
        }
    }
}

@Composable
private fun RecordItemCard(
    record: CampusRecord,
    accentColor: Color,
    onToggleStatus: () -> Unit,
    onDelete: () -> Unit
) {
    val status = record.resolvedStatus()
    val statusColor = when (status) {
        RecordStatus.COMPLETED -> SuccessDeep
        RecordStatus.URGENT -> ErrorCoral
        RecordStatus.PENDING -> Color(0xFFD97706)
        RecordStatus.ACTIVE -> accentColor
    }
    val categoryIcon = when (record.resolvedCategory()) {
        RecordCategory.NOTICE -> Icons.Filled.NotificationsActive
        RecordCategory.ASSIGNMENT -> Icons.AutoMirrored.Filled.Assignment
        RecordCategory.ATTENDANCE -> Icons.Filled.CalendarMonth
        RecordCategory.GRADE -> Icons.Filled.Grade
        RecordCategory.SCHEDULE -> Icons.Filled.Schedule
        RecordCategory.MESSAGE -> Icons.Filled.FamilyRestroom
        RecordCategory.STUDENT_NOTE -> Icons.Filled.MenuBook
        RecordCategory.POLICY -> Icons.Filled.AdminPanelSettings
    }

    Clay3DCard(
        cornerRadius = 20.dp,
        depth = 4.dp,
        faceColor = Color.White,
        shadowColor = HairlineSoft,
        onClick = onToggleStatus,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(statusColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (record.subtitle.isNotBlank()) {
                    Text(
                        text = record.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = record.resolvedCategory().label,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    if (record.score != null) {
                        Text(
                            text = "• ${record.score}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete item",
                    tint = InkMuted
                )
            }
        }
    }
}

@Composable
private fun EmptyWorkspaceCard(
    role: UserRole,
    onAddClick: () -> Unit
) {
    Clay3DCard(
        cornerRadius = 22.dp,
        depth = 4.dp,
        faceColor = Color.White,
        shadowColor = HairlineSoft,
        contentPadding = PaddingValues(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(role.softColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.FolderOpen,
                    contentDescription = null,
                    tint = role.primaryColor,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Your ${role.shortLabel} workspace is ready",
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Tap the + button to add your first item, notice, or task.",
                style = MaterialTheme.typography.bodySmall,
                color = InkMuted
            )
            Spacer(Modifier.height(14.dp))
            Clay3DButton(
                text = "Add First Item",
                icon = Icons.Filled.Add,
                primaryColor = role.primaryColor,
                accentColor = role.accentColor,
                deepColor = role.deepColor,
                height = 48.dp,
                onClick = onAddClick,
                modifier = Modifier.widthIn(min = 180.dp)
            )
        }
    }
}

@Composable
private fun FilterChip3D(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accentColor else Color.White,
        border = BorderStroke(1.dp, if (selected) accentColor else HairlineSoft),
        shadowElevation = if (selected) 3.dp else 1.dp,
        modifier = Modifier.height(48.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else InkSecondary
            )
        }
    }
}

@Composable
private fun ClayBottomNavBar(
    activeTab: PanelTab,
    accentColor: Color,
    softColor: Color,
    onSelectTab: (PanelTab) -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PanelTab.entries.forEach { tab ->
                val selected = activeTab == tab
                Surface(
                    onClick = { onSelectTab(tab) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) softColor else Color.Transparent,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("nav_tab_${tab.name.lowercase()}")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) accentColor else InkMuted,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) accentColor else InkMuted,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRecordDialog(
    role: UserRole,
    categories: List<RecordCategory>,
    onDismiss: () -> Unit,
    onSave: (RecordCategory, String, String, RecordStatus, Int?) -> Unit
) {
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var selectedStatus by remember { mutableStateOf(RecordStatus.ACTIVE) }
    var title by rememberSaveable { mutableStateOf("") }
    var subtitle by rememberSaveable { mutableStateOf("") }
    var scoreText by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(
                text = "Add to ${role.shortLabel} Workspace",
                style = MaterialTheme.typography.titleLarge,
                color = InkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val picked = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(12.dp),
                            color = if (picked) role.primaryColor else role.softColor
                        ) {
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (picked) Color.White else role.deepColor,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }

                Clay3DTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = "Title",
                    placeholder = "e.g. Unit 4 Quiz Notice",
                    leadingIcon = Icons.AutoMirrored.Filled.Assignment,
                    accentColor = role.primaryColor,
                    maxLength = 80,
                    testTag = "record_title_input"
                )

                Clay3DTextField(
                    value = subtitle,
                    onValueChange = { subtitle = it.take(200) },
                    label = "Details (optional)",
                    placeholder = "Add short notes or due date",
                    leadingIcon = Icons.Filled.MenuBook,
                    accentColor = role.primaryColor,
                    singleLine = false,
                    maxLength = 200,
                    testTag = "record_subtitle_input"
                )

                if (selectedCategory == RecordCategory.GRADE || selectedCategory == RecordCategory.ATTENDANCE) {
                    Clay3DTextField(
                        value = scoreText,
                        onValueChange = { raw -> scoreText = raw.filter { it.isDigit() }.take(3) },
                        label = "Score / % (0–100, optional)",
                        placeholder = "95",
                        leadingIcon = Icons.Filled.Grade,
                        accentColor = role.primaryColor,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        )
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(RecordStatus.ACTIVE, RecordStatus.PENDING, RecordStatus.URGENT).forEach { st ->
                        val picked = selectedStatus == st
                        Surface(
                            onClick = { selectedStatus = st },
                            shape = RoundedCornerShape(10.dp),
                            color = if (picked) role.primaryColor.copy(alpha = 0.16f) else Color(0xFFF1F5F9)
                        ) {
                            Text(
                                text = st.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (picked) role.primaryColor else InkSecondary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkMuted)
            }
        },
        confirmButton = {
            Clay3DButton(
                text = "Save",
                primaryColor = role.primaryColor,
                accentColor = role.accentColor,
                deepColor = role.deepColor,
                height = 48.dp,
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    val parsedScore = scoreText.toIntOrNull()?.coerceIn(0, 100)
                    onSave(selectedCategory, title, subtitle, selectedStatus, parsedScore)
                },
                modifier = Modifier.width(120.dp),
                testTag = "record_save_button"
            )
        }
    )
}
