package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.core.onGoogleSignInClicked
import com.example.data.UserRole
import com.example.data.ValidationUtils
import com.example.ui.components.Clay3DButton
import com.example.ui.components.Clay3DCard
import com.example.ui.components.Clay3DIconBadge
import com.example.ui.components.Clay3DTextField
import com.example.ui.components.Pastel3DBackground
import com.example.ui.components.RoleArtBanner
import com.example.ui.theme.AdminDeep
import com.example.ui.theme.AdminPrimary
import com.example.ui.theme.ErrorCoral
import com.example.ui.theme.ErrorSoft
import com.example.ui.theme.HairlineSoft
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SuccessDeep
import com.example.ui.theme.SuccessSoft

@Composable
fun AuthScreen(
    isBusy: Boolean,
    errorMessage: String?,
    noticeMessage: String?,
    onClearMessages: () -> Unit,
    onMemberLogin: (UserRole, String, String) -> Unit,
    onMemberSignUp: (UserRole, String, String, String, String) -> Unit,
    onStaffLogin: (String, String) -> Unit,
    onGoogleSignInSuccess: (UserRole) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var selectedRole by rememberSaveable { mutableStateOf(UserRole.TEACHER) }
    var isSignUpMode by rememberSaveable { mutableStateOf(true) }

    var fullName by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var extraDetail by rememberSaveable { mutableStateOf("") }

    var fullNameError by remember { mutableStateOf<String?>(null) }
    var usernameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    var googleLoading by remember { mutableStateOf(false) }
    var localGoogleError by remember { mutableStateOf<String?>(null) }
    var showStaffDialog by rememberSaveable { mutableStateOf(false) }

    val roleAccent = selectedRole.primaryColor
    val roleDeep = selectedRole.deepColor
    val roleGradTop = selectedRole.accentColor

    Pastel3DBackground(
        accentColor = roleAccent,
        secondaryColor = Color(0xFF06B6D4),
        tertiaryColor = Color(0xFFF59E0B)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Brand Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Clay3DIconBadge(
                            icon = Icons.Filled.School,
                            primaryColor = AdminPrimary,
                            accentColor = Color(0xFF7C3AED),
                            deepColor = AdminDeep,
                            size = 46.dp,
                            iconSize = 24.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Masters Education",
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = "Smart 3D Campus Hub",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                    }

                    // Compact Staff Direct Login Trigger (Admin / Sub-Admin only)
                    Surface(
                        onClick = {
                            onClearMessages()
                            showStaffDialog = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.2.dp, HairlineSoft),
                        shadowElevation = 3.dp,
                        modifier = Modifier.testTag("open_staff_login_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = "Admin and Sub-Admin Login",
                                tint = AdminPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "Staff",
                                style = MaterialTheme.typography.labelMedium,
                                color = AdminPrimary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // 3D Clay Educational Hero Art
                RoleArtBanner(
                    drawableRes = R.drawable.img_edu_hero,
                    contentDescription = "Masters Education 3D illustration",
                    aspectRatio = 16f / 8.5f,
                    cornerRadius = 26.dp
                )

                Spacer(Modifier.height(16.dp))

                // Public Role Selector: ONLY Teacher, Student, Parent on first screen
                Text(
                    text = "Choose Your Portal",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 8.dp)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    UserRole.publicRoles.forEach { role ->
                        val isSelected = selectedRole == role
                        val icon = when (role) {
                            UserRole.TEACHER -> Icons.Filled.MenuBook
                            UserRole.STUDENT -> Icons.Filled.School
                            UserRole.PARENT -> Icons.Filled.FamilyRestroom
                            else -> Icons.Filled.Person
                        }
                        RoleSelectorChip3D(
                            label = role.shortLabel,
                            icon = icon,
                            selected = isSelected,
                            primaryColor = role.primaryColor,
                            accentColor = role.accentColor,
                            deepColor = role.deepColor,
                            softColor = role.softColor,
                            onClick = {
                                selectedRole = role
                                onClearMessages()
                                localGoogleError = null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("role_chip_${role.name.lowercase()}")
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Main 3D Auth Card
                Clay3DCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 28.dp,
                    depth = 6.dp,
                    faceColor = Color.White,
                    shadowColor = roleAccent.copy(alpha = 0.22f),
                    borderColor = Color.White,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Sign In / Sign Up 3D Toggle Pill
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(selectedRole.softColor)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AuthModeTab(
                                label = "Sign Up",
                                selected = isSignUpMode,
                                accentColor = roleAccent,
                                onClick = {
                                    isSignUpMode = true
                                    fullNameError = null
                                    usernameError = null
                                    passwordError = null
                                    onClearMessages()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_mode_signup")
                            )
                            AuthModeTab(
                                label = "Login",
                                selected = !isSignUpMode,
                                accentColor = roleAccent,
                                onClick = {
                                    isSignUpMode = false
                                    fullNameError = null
                                    usernameError = null
                                    passwordError = null
                                    onClearMessages()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_mode_login")
                            )
                        }

                        Spacer(Modifier.height(16.dp))

                        AnimatedContent(
                            targetState = Pair(selectedRole, isSignUpMode),
                            transitionSpec = {
                                (fadeIn() + slideInVertically { it / 8 }) togetherWith
                                    (fadeOut() + slideOutVertically { -it / 8 })
                            },
                            label = "auth_form_transition"
                        ) { (role, signUp) ->
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = if (signUp) {
                                        "Create ${role.shortLabel} Account"
                                    } else {
                                        "${role.shortLabel} Login"
                                    },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = InkPrimary
                                )
                                Text(
                                    text = role.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )

                                Spacer(Modifier.height(16.dp))

                                if (signUp) {
                                    Clay3DTextField(
                                        value = fullName,
                                        onValueChange = { raw ->
                                            if (raw.length <= ValidationUtils.FULL_NAME_MAX_LEN) {
                                                val sanitized = ValidationUtils.sanitizeFullNameInput(raw)
                                                fullNameError = if (sanitized != raw) {
                                                    "No symbols allowed — letters, numbers & spaces only."
                                                } else {
                                                    null
                                                }
                                                fullName = sanitized
                                            } else {
                                                fullNameError = "Maximum 16 characters allowed."
                                            }
                                            onClearMessages()
                                        },
                                        label = "Full Name",
                                        placeholder = "e.g. Aarav Sharma",
                                        helperText = "Up to 16 chars • Alphanumeric only (no symbols)",
                                        errorText = fullNameError,
                                        maxLength = ValidationUtils.FULL_NAME_MAX_LEN,
                                        leadingIcon = Icons.Filled.Badge,
                                        accentColor = roleAccent,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        testTag = "signup_fullname_input"
                                    )
                                    Spacer(Modifier.height(10.dp))
                                }

                                Clay3DTextField(
                                    value = username,
                                    onValueChange = { raw ->
                                        if (raw.length <= ValidationUtils.USERNAME_MAX_LEN) {
                                            val sanitized = ValidationUtils.sanitizeUsernameInput(raw)
                                            usernameError = if (sanitized != raw) {
                                                "Alphanumeric only — no spaces or symbols."
                                            } else {
                                                null
                                            }
                                            username = sanitized
                                        } else {
                                            usernameError = "Maximum 16 characters allowed."
                                        }
                                        onClearMessages()
                                    },
                                    label = "Username",
                                    placeholder = "e.g. master01",
                                    helperText = "Up to 16 chars • Alphanumeric only (no symbols)",
                                    errorText = usernameError,
                                    maxLength = ValidationUtils.USERNAME_MAX_LEN,
                                    leadingIcon = Icons.Filled.Person,
                                    accentColor = roleAccent,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Ascii,
                                        imeAction = ImeAction.Next
                                    ),
                                    testTag = "auth_username_input"
                                )

                                Spacer(Modifier.height(10.dp))

                                Clay3DTextField(
                                    value = password,
                                    onValueChange = { raw ->
                                        if (raw.length <= ValidationUtils.PASSWORD_MAX_LEN) {
                                            password = raw
                                            passwordError = null
                                        } else {
                                            passwordError = "Maximum 12 characters allowed."
                                        }
                                        onClearMessages()
                                    },
                                    label = "Password",
                                    placeholder = "Max 12 chars (symbols ok)",
                                    helperText = "Up to 12 chars • Letters, numbers & symbols allowed",
                                    errorText = passwordError,
                                    maxLength = ValidationUtils.PASSWORD_MAX_LEN,
                                    isPassword = true,
                                    leadingIcon = Icons.Filled.Lock,
                                    accentColor = roleAccent,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password,
                                        imeAction = if (signUp) ImeAction.Next else ImeAction.Done
                                    ),
                                    testTag = "auth_password_input"
                                )

                                if (signUp) {
                                    Spacer(Modifier.height(10.dp))
                                    val detailLabel = when (role) {
                                        UserRole.TEACHER -> "Primary Subject (optional)"
                                        UserRole.STUDENT -> "Grade / Class (optional)"
                                        UserRole.PARENT -> "Student Name / Roll (optional)"
                                        else -> "Detail"
                                    }
                                    Clay3DTextField(
                                        value = extraDetail,
                                        onValueChange = { extraDetail = it.take(40) },
                                        label = detailLabel,
                                        placeholder = when (role) {
                                            UserRole.TEACHER -> "e.g. Science & Math"
                                            UserRole.STUDENT -> "e.g. Grade 10-B"
                                            UserRole.PARENT -> "e.g. Aarav (Roll 14)"
                                            else -> ""
                                        },
                                        leadingIcon = Icons.Filled.MenuBook,
                                        accentColor = roleAccent,
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                        testTag = "signup_detail_input"
                                    )
                                }

                                Spacer(Modifier.height(14.dp))

                                val combinedError = errorMessage ?: localGoogleError
                                AnimatedVisibility(visible = combinedError != null) {
                                    Surface(
                                        color = ErrorSoft,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, ErrorCoral.copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp)
                                    ) {
                                        Text(
                                            text = combinedError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ErrorCoral,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = noticeMessage != null) {
                                    Surface(
                                        color = SuccessSoft,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp)
                                    ) {
                                        Text(
                                            text = noticeMessage.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SuccessDeep,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }

                                Clay3DButton(
                                    text = if (signUp) "Create ${role.shortLabel} Account" else "Login as ${role.shortLabel}",
                                    icon = if (signUp) Icons.Filled.PersonAdd else Icons.Filled.Login,
                                    primaryColor = roleAccent,
                                    accentColor = roleGradTop,
                                    deepColor = roleDeep,
                                    isLoading = isBusy,
                                    onClick = {
                                        localGoogleError = null
                                        if (signUp) {
                                            fullNameError = ValidationUtils.validateFullName(fullName)
                                            usernameError = ValidationUtils.validateUsername(username)
                                            passwordError = ValidationUtils.validatePassword(password)
                                            if (fullNameError == null && usernameError == null && passwordError == null) {
                                                onMemberSignUp(role, fullName, username, password, extraDetail)
                                            }
                                        } else {
                                            usernameError = ValidationUtils.validateUsername(username)
                                            passwordError = ValidationUtils.validatePassword(password)
                                            if (usernameError == null && passwordError == null) {
                                                onMemberLogin(role, username, password)
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    testTag = "auth_submit_button"
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        // Divider
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(HairlineSoft)
                            )
                            Text(
                                text = "  OR CLOUD SYNC  ",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(1.dp)
                                    .background(HairlineSoft)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Mandatory Visible Interactive Google Sign-In Button
                        Clay3DButton(
                            text = "Sign in with Google",
                            icon = Icons.Filled.Security,
                            primaryColor = Color(0xFFF8FAFF),
                            accentColor = Color.White,
                            deepColor = Color(0xFFCBD5E1),
                            contentColor = InkPrimary,
                            isLoading = googleLoading,
                            onClick = {
                                localGoogleError = null
                                onClearMessages()
                                googleLoading = true
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    onAuthSuccess = {
                                        googleLoading = false
                                        onGoogleSignInSuccess(selectedRole)
                                    },
                                    onAuthError = { msg ->
                                        googleLoading = false
                                        localGoogleError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = {
                                        googleLoading = false
                                    }
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            testTag = "google_signin_button"
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Subtle staff portal footer prompt
                TextButton(
                    onClick = {
                        onClearMessages()
                        showStaffDialog = true
                    },
                    modifier = Modifier.testTag("staff_footer_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Key,
                        contentDescription = null,
                        tint = AdminPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Admin / Sub-Admin? Direct Login Here",
                        style = MaterialTheme.typography.labelMedium,
                        color = AdminPrimary
                    )
                }

                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showStaffDialog) {
        StaffDirectLoginDialog(
            errorMessage = errorMessage,
            onDismiss = {
                showStaffDialog = false
                onClearMessages()
            },
            onLogin = { staffUser, staffPass ->
                onStaffLogin(staffUser, staffPass)
            }
        )
    }
}

@Composable
private fun RoleSelectorChip3D(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    primaryColor: Color,
    accentColor: Color,
    deepColor: Color,
    softColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(78.dp)
            .clip(shape)
            .background(if (selected) deepColor else Color(0xFFDCE4F5))
            .padding(bottom = if (selected) 5.dp else 3.dp)
            .clip(shape)
            .background(
                if (selected) {
                    Brush.verticalGradient(listOf(accentColor, primaryColor))
                } else {
                    Brush.verticalGradient(listOf(Color.White, softColor))
                }
            )
            .border(1.5.dp, if (selected) Color.White.copy(alpha = 0.4f) else Color.White, shape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (selected) Color.White.copy(alpha = 0.24f) else primaryColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (selected) Color.White else primaryColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) Color.White else InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) Color.White else Color.Transparent,
        shadowElevation = if (selected) 3.dp else 0.dp,
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) accentColor else InkMuted,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun StaffDirectLoginDialog(
    errorMessage: String?,
    onDismiss: () -> Unit,
    onLogin: (String, String) -> Unit
) {
    var staffUsername by rememberSaveable { mutableStateOf("") }
    var staffPassword by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Clay3DIconBadge(
                        icon = Icons.Filled.AdminPanelSettings,
                        primaryColor = AdminPrimary,
                        accentColor = Color(0xFF7C3AED),
                        deepColor = AdminDeep,
                        size = 40.dp,
                        iconSize = 20.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Staff Direct Login",
                            style = MaterialTheme.typography.titleLarge,
                            color = InkPrimary
                        )
                        Text(
                            text = "Admin & Sub-Admin only",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close dialog", tint = InkMuted)
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Sign in directly with your assigned administrator or sub-administrator credentials.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
                Spacer(Modifier.height(14.dp))
                Clay3DTextField(
                    value = staffUsername,
                    onValueChange = { staffUsername = it.take(16) },
                    label = "Staff Username",
                    placeholder = "admin or subadmin",
                    leadingIcon = Icons.Filled.Person,
                    accentColor = AdminPrimary,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    testTag = "staff_username_input"
                )
                Spacer(Modifier.height(10.dp))
                Clay3DTextField(
                    value = staffPassword,
                    onValueChange = { staffPassword = it.take(12) },
                    label = "Password",
                    placeholder = "Enter staff password",
                    isPassword = true,
                    leadingIcon = Icons.Filled.Lock,
                    accentColor = AdminPrimary,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    testTag = "staff_password_input"
                )
                if (errorMessage != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        color = ErrorSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = ErrorCoral,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Clay3DButton(
                text = "Enter Panel",
                icon = Icons.Filled.Login,
                primaryColor = AdminPrimary,
                accentColor = Color(0xFF7C3AED),
                deepColor = AdminDeep,
                height = 48.dp,
                onClick = { onLogin(staffUsername, staffPassword) },
                modifier = Modifier.fillMaxWidth(),
                testTag = "staff_login_submit_button"
            )
        }
    )
}
