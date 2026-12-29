package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.TaskModalType
import com.example.data.AppThemeMode
import com.example.data.DiaryTab
import com.example.data.NvcRepository
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.NvcViewModel
import com.example.ui.components.NepaliEmptyState
import com.example.ui.components.NvcTopHeader
import com.example.ui.screens.ComplaintsScreen
import com.example.ui.screens.CountEntryDialog
import com.example.ui.screens.DailyWorkScreen
import com.example.ui.screens.DashboardDetailDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.MultiRowVoiceDialog
import com.example.ui.screens.ProfileSettingsDialog
import com.example.ui.screens.RoleSetupScreen
import com.example.ui.theme.NvcDiaryTheme
import com.example.ui.theme.NvcTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val context = LocalContext.current
      val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
      val themeMode by themePrefs.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.LIGHT)
      val scope = rememberCoroutineScope()
      val isDark = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
      }

      NvcDiaryTheme(darkTheme = isDark) {
        NvcRootApp(
          themeMode = themeMode,
          onThemeModeChange = { mode -> scope.launch { themePrefs.setThemeMode(mode) } },
        )
      }
    }
  }
}

@Composable
private fun NvcRootApp(
  themeMode: AppThemeMode,
  onThemeModeChange: (AppThemeMode) -> Unit,
) {
  val auth = remember { Firebase.auth }
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser

  if (user == null) {
    GoogleAuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      AuthenticatedAppShell(
        currentUserId = user.uid,
        userEmail = user.email.orEmpty(),
        themeMode = themeMode,
        onThemeModeChange = onThemeModeChange,
      )
    }
  }
}

@Composable
private fun AuthenticatedAppShell(
  currentUserId: String,
  userEmail: String,
  themeMode: AppThemeMode,
  onThemeModeChange: (AppThemeMode) -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  val snackbarHostState = remember { SnackbarHostState() }

  val viewModel: NvcViewModel = viewModel(
    key = currentUserId,
    factory = viewModelFactory {
      initializer {
        val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
        val databaseId = app.getString(R.string.firestore_database_id)
        val db = FirebaseFirestore.getInstance(databaseId)
        NvcViewModel(NvcRepository(db), currentUserId)
      }
    }
  )

  val profileState by viewModel.profileState.collectAsStateWithLifecycle()
  val workEntriesState by viewModel.workEntriesState.collectAsStateWithLifecycle()
  val statusLogsState by viewModel.statusLogsState.collectAsStateWithLifecycle()

  val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
  val isInquiryOpen by viewModel.isInquiryOpen.collectAsStateWithLifecycle()
  val dashboardPeriod by viewModel.dashboardPeriod.collectAsStateWithLifecycle()
  val complaintPeriod by viewModel.complaintPeriod.collectAsStateWithLifecycle()
  val activeTaskModal by viewModel.activeTaskModal.collectAsStateWithLifecycle()
  val detailModalType by viewModel.detailModalType.collectAsStateWithLifecycle()
  val showProfileDialog by viewModel.showProfileDialog.collectAsStateWithLifecycle()
  val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
  val complaintMessage by viewModel.complaintMessage.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  LaunchedEffect(snackbarMessage) {
    val msg = snackbarMessage ?: return@LaunchedEffect
    snackbarHostState.showSnackbar(msg)
    viewModel.clearSnackbar()
  }

  val handleSignOut: () -> Unit = {
    viewModel.setShowProfileDialog(false)
    signOut(credentialManager = credentialManager, scope = scope)
  }

  when (val pState = profileState) {
    is UiState.Loading -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding(),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "डेटा लोड हुँदैछ…",
            style = MaterialTheme.typography.bodyMedium,
            color = NvcTheme.colors.textSecondary,
          )
        }
      }
    }

    is UiState.Error -> {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(MaterialTheme.colorScheme.background)
          .safeDrawingPadding()
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        NepaliEmptyState(
          icon = Icons.Rounded.ErrorOutline,
          title = "प्रोफाइल लोड गर्न सकिएन।",
          subtitle = pState.message,
        )
      }
    }

    is UiState.Success -> {
      val profile: UserProfile? = pState.data
      if (profile == null || !profile.profileReady) {
        RoleSetupScreen(
          userEmail = userEmail,
          initialRoleCode = profile?.roleCode ?: "o",
          initialDivisionIndex = profile?.divisionIndex?.toInt() ?: 0,
          initialBranchIndex = profile?.branchIndex?.toInt() ?: 0,
          initialOfficerName = profile?.officerName.orEmpty(),
          isSaving = isSaving,
          onSubmit = { role, divIdx, branchIdx, officerName ->
            viewModel.saveProfile(
              roleCode = role,
              divisionIndex = divIdx,
              branchIndex = branchIdx,
              officerName = officerName,
              existingProfile = profile,
            )
          },
          onSignOut = handleSignOut,
        )
        return
      }

      LaunchedEffect(profile.roleCode) {
        viewModel.applyDefaultTabForRole(profile.roleCode)
      }

      val workEntries = (workEntriesState as? UiState.Success)?.data.orEmpty()
      val statusLogs = (statusLogsState as? UiState.Success)?.data.orEmpty()
      val isCenterChief = profile.roleCode == "c"
      val visibleTabs = remember(isCenterChief) {
        if (isCenterChief) listOf(DiaryTab.DASHBOARD, DiaryTab.COMPLAINTS)
        else listOf(DiaryTab.DASHBOARD, DiaryTab.DAILY, DiaryTab.COMPLAINTS)
      }
      val safeTab = if (currentTab in visibleTabs) currentTab else visibleTabs.first()
      val todayBs = remember { NepaliUtils.toBS(NepaliUtils.todayMs()) }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          bottomBar = {
            if (!useRail) {
              NavigationBar(
                containerColor = NvcTheme.colors.navBarSurface,
                tonalElevation = 0.dp,
                windowInsets = WindowInsets.navigationBars,
              ) {
                visibleTabs.forEach { tab ->
                  val selected = tab == safeTab
                  val icon = when (tab) {
                    DiaryTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                    DiaryTab.DAILY -> if (selected) Icons.Rounded.EditCalendar else Icons.Outlined.EditCalendar
                    DiaryTab.COMPLAINTS -> if (selected) Icons.Rounded.FactCheck else Icons.Outlined.FactCheck
                  }
                  NavigationBarItem(
                    selected = selected,
                    onClick = { viewModel.selectTab(tab) },
                    icon = { Icon(icon, contentDescription = tab.label) },
                    label = {
                      Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                          fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                      )
                    },
                    colors = NavigationBarItemDefaults.colors(
                      selectedIconColor = MaterialTheme.colorScheme.primary,
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                      unselectedIconColor = NvcTheme.colors.textMuted,
                      unselectedTextColor = NvcTheme.colors.textMuted,
                    ),
                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding)
              .windowInsetsPadding(WindowInsets.statusBars),
          ) {
            if (useRail) {
              NavigationRail(
                containerColor = NvcTheme.colors.navBarSurface,
                modifier = Modifier.fillMaxHeight(),
              ) {
                Spacer(modifier = Modifier.height(16.dp))
                visibleTabs.forEach { tab ->
                  val selected = tab == safeTab
                  val icon = when (tab) {
                    DiaryTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
                    DiaryTab.DAILY -> if (selected) Icons.Rounded.EditCalendar else Icons.Outlined.EditCalendar
                    DiaryTab.COMPLAINTS -> if (selected) Icons.Rounded.FactCheck else Icons.Outlined.FactCheck
                  }
                  NavigationRailItem(
                    selected = selected,
                    onClick = { viewModel.selectTab(tab) },
                    icon = { Icon(icon, contentDescription = tab.label) },
                    label = { Text(tab.label) },
                    colors = NavigationRailItemDefaults.colors(
                      selectedIconColor = MaterialTheme.colorScheme.primary,
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    ),
                  )
                }
              }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
              NvcTopHeader(
                displayName = profile.displayName,
                roleLabel = NvcOrg.roleLabel(profile.roleCode),
                bsDateToday = todayBs,
                onProfileClick = { viewModel.setShowProfileDialog(true) },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 2.dp),
              )

              AnimatedContent(
                targetState = safeTab,
                label = "main_tab_content",
                modifier = Modifier.weight(1f).fillMaxWidth(),
              ) { tab ->
                when (tab) {
                  DiaryTab.DASHBOARD -> DashboardScreen(
                    roleCode = profile.roleCode,
                    workEntries = workEntries,
                    statusLogs = statusLogs,
                    selectedPeriod = dashboardPeriod,
                    onPeriodChange = viewModel::setDashboardPeriod,
                    onOpenDetail = viewModel::openDetailModal,
                    onNavigateToDaily = { viewModel.selectTab(DiaryTab.DAILY) },
                  )

                  DiaryTab.DAILY -> DailyWorkScreen(
                    isInquiryOpen = isInquiryOpen,
                    workEntries = workEntries,
                    onOpenInquiry = viewModel::openInquirySubscreen,
                    onSelectTask = viewModel::openTaskModal,
                    onDeleteEntry = viewModel::deleteWorkEntry,
                  )

                  DiaryTab.COMPLAINTS -> ComplaintsScreen(
                    readOnly = isCenterChief,
                    statusLogs = statusLogs,
                    selectedPeriod = complaintPeriod,
                    statusMessage = complaintMessage,
                    isSaving = isSaving,
                    onPeriodChange = viewModel::setComplaintPeriod,
                    onAddLog = { type, amount, clearFn ->
                      viewModel.addComplaintLog(type, amount, statusLogs, clearFn)
                    },
                    onUndoLast = { viewModel.undoLastComplaintLog(statusLogs) },
                  )
                }
              }
            }
          }
        }
      }

      // Active Task Modals (Count-based or Multi-row Voice Input)
      val todayIso = remember { NepaliUtils.todayIso() }
      activeTaskModal?.let { task ->
        val existingEntry = remember(workEntries, todayIso, task.key) {
          workEntries.firstOrNull { it.day == todayIso && it.taskKey == task.key }
        }
        when (task.modalType) {
          TaskModalType.COUNT_AND_TIME -> CountEntryDialog(
            task = task,
            existingEntry = existingEntry,
            isSaving = isSaving,
            onDismiss = viewModel::closeTaskModal,
            onSave = { count, hours, minutes ->
              viewModel.saveWorkEntry(
                task = task,
                count = count,
                hours = hours,
                minutes = minutes,
                details = emptyList(),
                roleScope = profile.roleCode,
                existingEntry = existingEntry,
                targetDay = todayIso,
              )
            },
          )

          TaskModalType.MULTI_ROW_VOICE -> MultiRowVoiceDialog(
            task = task,
            existingEntry = existingEntry,
            isSaving = isSaving,
            onDismiss = viewModel::closeTaskModal,
            onSave = { details, hours, minutes ->
              viewModel.saveWorkEntry(
                task = task,
                count = details.size.toLong(),
                hours = hours,
                minutes = minutes,
                details = details,
                roleScope = profile.roleCode,
                existingEntry = existingEntry,
                targetDay = todayIso,
              )
            },
          )

          TaskModalType.OPEN_INQUIRY_SUBSCREEN -> Unit
        }
      }

      // Dashboard KPI Detail Dialog
      detailModalType?.let { type ->
        DashboardDetailDialog(
          detailType = type,
          period = dashboardPeriod,
          workEntries = workEntries,
          onDismiss = viewModel::closeDetailModal,
        )
      }

      // Profile & Settings Dialog
      if (showProfileDialog) {
        ProfileSettingsDialog(
          userEmail = userEmail,
          profile = profile,
          currentThemeMode = themeMode,
          isSaving = isSaving,
          onSelectTheme = onThemeModeChange,
          onSaveProfile = { role, divIdx, branchIdx, officerName ->
            viewModel.saveProfile(
              roleCode = role,
              divisionIndex = divIdx,
              branchIndex = branchIdx,
              officerName = officerName,
              existingProfile = profile,
            )
          },
          onSignOut = handleSignOut,
          onDismiss = { viewModel.setShowProfileDialog(false) },
        )
      }
    }
  }
}
