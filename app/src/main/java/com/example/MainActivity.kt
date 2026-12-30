package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.RolePanelScreen
import com.example.ui.theme.MastersEducationTheme
import com.example.ui.viewmodel.MastersViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // MUST run before setContent, ViewModels, or any Firebase operation.
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb()),
            navigationBarStyle = SystemBarStyle.light(Color.Transparent.toArgb(), Color.Transparent.toArgb())
        )

        setContent {
            MastersEducationTheme {
                MastersEducationApp()
            }
        }
    }
}

@Composable
fun MastersEducationApp(
    viewModel: MastersViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val session = uiState.session

    if (session == null) {
        AuthScreen(
            isBusy = uiState.authBusy,
            errorMessage = uiState.authError,
            noticeMessage = uiState.authNotice,
            onClearMessages = viewModel::clearAuthFeedback,
            onMemberLogin = viewModel::loginMember,
            onMemberSignUp = viewModel::signUpMember,
            onStaffLogin = viewModel::loginWithStaffCredentials,
            onGoogleSignInSuccess = viewModel::onGoogleSignInComplete
        )
    } else {
        val sessionKey = "${session.firebaseUid ?: session.username}_${session.role.name}"
        key(sessionKey) {
            RolePanelScreen(
                session = session,
                uiState = uiState,
                onAddRecord = viewModel::addCampusRecord,
                onToggleRecordStatus = viewModel::cycleRecordStatus,
                onDeleteRecord = viewModel::deleteRecord,
                onAiModeChange = viewModel::setAiMode,
                onAiPromptChange = viewModel::updateAiPrompt,
                onAiSubmit = viewModel::submitAiQuery,
                onGoogleSignInSuccess = viewModel::onGoogleSignInComplete,
                onSwitchRoleAdmin = viewModel::switchRolePreview,
                onSignOut = viewModel::signOutSession,
                onDismissActionMessage = viewModel::clearActionMessage
            )
        }
    }
}
