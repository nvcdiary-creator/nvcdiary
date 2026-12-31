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
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.EditCalendar
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EditCalendar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.ComplaintsScreen
import com.example.ui.screens.CountEntryDialog
import com.example.ui.screens.DailyWorkScreen
import com.example.ui.screens.DashboardDetailDialog
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.MultiRowVoiceDialog
import com.example.ui.screens.ProfileSettingsDialog
import com.example.ui.screens.RoleSetupScreen
import com.example.ui.screens.SuperAdminModal
import com.example.ui.screens.TeamScreen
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
        photoUrl = user.photoUrl?.toString(),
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
  photoUrl: String?,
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
  val selectedDiaryDateIso by viewModel.selectedDiaryDateIso.collectAsStateWithLifecycle()
  val isInquiryOpen by viewModel.isInquiryOpen.collectAsStateWithLifecycle()
  val dashboardPeriod by viewModel.dashboardPeriod.collectAsStateWithLifecycle()
  val complaintPeriod by viewModel.complaintPeriod.collectAsStateWithLifecycle()
  val activeTaskModal by viewModel.activeTaskModal.collectAsStateWithLifecycle()
  val detailModalType by viewModel.detailModalType.collectAsStateWithLifecycle()
  val showProfileDialog by viewModel.showProfileDialog.collectAsStateWithLifecycle()
  val showAdminSheet by viewModel.showAdminSheet.collectAsStateWithLifecycle()
  val teamBundlesState by viewModel.teamBundlesState.collectAsStateWithLifecycle()
  val isRefreshingTeam by viewModel.isRefreshingTeam.collectAsStateWithLifecycle()
  val divisionFilter by viewModel.selectedDivisionFilter.collectAsStateWithLifecycle()
  val branchFilter by viewModel.selectedBranchFilter.collectAsStateWithLifecycle()
  val employeeFilter by viewModel.selectedEmployeeId.collectAsStateWithLifecycle()
  val adminUsers by viewModel.adminUsersState.collectAsStateWithLifecycle()
  val roleAuditLogs by viewModel.roleAuditLogsState.collectAsStateWithLifecycle()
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

      LaunchedEffect(profile.userId, profile.roleCode, profile.divisionIndex, profile.branchIndex) {
        viewModel.applyDefaultTabForRole(profile.roleCode)
        if (profile.roleCode != "o" || NvcOrg.isSuperAdmin(userEmail)) {
          viewModel.refreshTeamBundles(profile, showSpinner = false)
        }
      }

      val workEntries = (workEntriesState as? UiState.Success)?.data.orEmpty()
      val statusLogs = (statusLogsState as? UiState.Success)?.data.orEmpty()
      val teamBundles = (teamBundlesState as? UiState.Success)?.data.orEmpty()
      val isCenterChief = profile.roleCode == "c"
      val isSuperAdmin = remember(userEmail) { NvcOrg.isSuperAdmin(userEmail) }
      val visibleTabs = remember(profile.roleCode) {
        when (profile.roleCode) {
          "c" -> listOf(DiaryTab.DASHBOARD, DiaryTab.TEAM, DiaryTab.COMPLAINTS, DiaryTab.ANALYTICS)
          "d", "b" -> listOf(DiaryTab.DASHBOARD, DiaryTab.DAILY, DiaryTab.TEAM, DiaryTab.COMPLAINTS, DiaryTab.ANALYTICS)
          else -> listOf(DiaryTab.DASHBOARD, DiaryTab.DAILY, DiaryTab.COMPLAINTS, DiaryTab.ANALYTICS, DiaryTab.PROFILE)
        }
      }
      val safeTab = if (currentTab in visibleTabs) currentTab else visibleTabs.first()
      val todayBs = remember { NepaliUtils.toBS(NepaliUtils.todayMs()) }

      fun tabLabel(tab: DiaryTab): String = when {
        tab == DiaryTab.TEAM && profile.roleCode == "c" -> "कर्मचारी"
        tab == DiaryTab.TEAM && profile.roleCode == "d" -> "शाखा"
        tab == DiaryTab.TEAM -> "कर्मचारी"
        tab == DiaryTab.DAILY && profile.roleCode == "o" -> "मेरो डायरी"
        tab == DiaryTab.COMPLAINTS && profile.roleCode == "o" -> "मेरो उजुरी"
        else -> tab.label
      }

      fun tabIcon(tab: DiaryTab, selected: Boolean) = when (tab) {
        DiaryTab.DASHBOARD -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
        DiaryTab.DAILY -> if (selected) Icons.Rounded.EditCalendar else Icons.Outlined.EditCalendar
        DiaryTab.COMPLAINTS -> if (selected) Icons.Rounded.FactCheck else Icons.Outlined.FactCheck
        DiaryTab.ANALYTICS -> if (selected) Icons.Rounded.Analytics else Icons.Outlined.Analytics
        DiaryTab.TEAM -> if (selected) Icons.Rounded.Groups else Icons.Outlined.Groups
        DiaryTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
      }

      BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
          containerColor = MaterialTheme.colorScheme.background,
          snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
          contentWindowInsets = WindowInsets(0, 0, 0, 0),
          floatingActionButton = {
            if (!isCenterChief && safeTab == DiaryTab.DASHBOARD) {
              ExtendedFloatingActionButton(
                onClick = { viewModel.selectTab(DiaryTab.DAILY) },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("कार्य लेख्नुहोस्", style = MaterialTheme.typography.labelLarge) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("fab_quick_diary"),
              )
            }
          },
          bottomBar = {
            if (!useRail) {
              NavigationBar(
                containerColor = NvcTheme.colors.navBarSurface,
                tonalElevation = 2.dp,
                windowInsets = WindowInsets.navigationBars,
              ) {
                visibleTabs.forEach { tab ->
                  val selected = tab == safeTab
                  val label = tabLabel(tab)
                  val icon = tabIcon(tab, selected)
                  NavigationBarItem(
                    selected = selected,
                    onClick = {
                      if (tab == DiaryTab.PROFILE) {
                        viewModel.setShowProfileDialog(true)
                      } else {
                        viewModel.selectTab(tab)
                      }
                    },
                    icon = { Icon(icon, contentDescription = label) },
                    label = {
                      Text(
                        text = label,
                        maxLines = 1,
                        style = MaterialTheme.typography.labelSmall.copy(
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
                  val label = tabLabel(tab)
                  val icon = tabIcon(tab, selected)
                  NavigationRailItem(
                    selected = selected,
                    onClick = {
                      if (tab == DiaryTab.PROFILE) {
                        viewModel.setShowProfileDialog(true)
                      } else {
                        viewModel.selectTab(tab)
                      }
                    },
                    icon = { Icon(icon, contentDescription = label) },
                    label = { Text(label) },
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
                photoUrl = photoUrl,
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
                    callerProfile = profile,
                    teamBundles = teamBundles,
                    onNavigateToTeam = { viewModel.selectTab(DiaryTab.TEAM) },
                    onNavigateToAnalytics = { viewModel.selectTab(DiaryTab.ANALYTICS) },
                  )

                  DiaryTab.DAILY -> DailyWorkScreen(
                    isInquiryOpen = isInquiryOpen,
                    workEntries = workEntries,
                    selectedDateIso = selectedDiaryDateIso,
                    onSelectDateIso = viewModel::setDiaryDateIso,
                    onOpenInquiry = viewModel::openInquirySubscreen,
                    onSelectTask = viewModel::openTaskModal,
                    onDeleteEntry = viewModel::deleteWorkEntry,
                  )

                  DiaryTab.COMPLAINTS -> {
                    val scopedSubordinates = remember(profile, teamBundles) {
                      com.example.core.WorkloadAnalytics.filterBundlesByScope(
                        caller = profile,
                        bundles = teamBundles,
                        divisionFilter = null,
                        branchFilter = null,
                        employeeId = null,
                      )
                    }
                    val scopedLogs = remember(profile, statusLogs, scopedSubordinates) {
                      com.example.core.WorkloadAnalytics.scopedComplaintLogs(
                        caller = profile,
                        ownLogs = statusLogs,
                        allBundles = scopedSubordinates,
                      )
                    }
                    ComplaintsScreen(
                      readOnly = isCenterChief,
                      statusLogs = scopedLogs,
                      selectedPeriod = complaintPeriod,
                      statusMessage = complaintMessage,
                      isSaving = isSaving,
                      onPeriodChange = viewModel::setComplaintPeriod,
                      onAddLog = { type, amount, clearFn ->
                        viewModel.addComplaintLog(type, amount, statusLogs, clearFn)
                      },
                      onUndoLast = { viewModel.undoLastComplaintLog(statusLogs) },
                      ownStatusLogsCount = statusLogs.size,
                      subordinateBundles = if (profile.roleCode == "o") emptyList() else scopedSubordinates,
                    )
                  }

                  DiaryTab.ANALYTICS -> AnalyticsScreen(
                    callerProfile = profile,
                    ownWorkEntries = workEntries,
                    ownStatusLogs = statusLogs,
                    teamBundles = teamBundles,
                    selectedPeriod = dashboardPeriod,
                    divisionFilter = divisionFilter,
                    branchFilter = branchFilter,
                    employeeFilter = employeeFilter,
                    isRefreshingTeam = isRefreshingTeam,
                    onPeriodChange = viewModel::setDashboardPeriod,
                    onDivisionFilter = viewModel::setDivisionFilter,
                    onBranchFilter = viewModel::setBranchFilter,
                    onEmployeeFilter = viewModel::setEmployeeFilter,
                    onRefreshTeam = { viewModel.refreshTeamBundles(profile) },
                  )

                  DiaryTab.TEAM -> TeamScreen(
                    callerProfile = profile,
                    teamBundles = teamBundles,
                    selectedPeriod = dashboardPeriod,
                    divisionFilter = divisionFilter,
                    branchFilter = branchFilter,
                    employeeFilter = employeeFilter,
                    isRefreshing = isRefreshingTeam,
                    onPeriodChange = viewModel::setDashboardPeriod,
                    onDivisionFilter = viewModel::setDivisionFilter,
                    onBranchFilter = viewModel::setBranchFilter,
                    onEmployeeFilter = viewModel::setEmployeeFilter,
                    onRefresh = { viewModel.refreshTeamBundles(profile) },
                  )

                  DiaryTab.PROFILE -> Unit
                }
              }
            }
          }
        }
      }

      // Active Task Modals (Count-based or Multi-row Voice Input)
      activeTaskModal?.let { task ->
        val existingEntry = remember(workEntries, selectedDiaryDateIso, task.key) {
          workEntries.firstOrNull { it.day == selectedDiaryDateIso && it.taskKey == task.key }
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
                targetDay = selectedDiaryDateIso,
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
                targetDay = selectedDiaryDateIso,
              )
            },
          )

          TaskModalType.OPEN_INQUIRY_SUBSCREEN -> Unit
        }
      }

      // Dashboard KPI Detail Dialog
      detailModalType?.let { type ->
        val scopedDetailEntries = if (profile.roleCode != "o" && teamBundles.isNotEmpty()) {
          teamBundles.flatMap { it.workEntries }
        } else {
          workEntries
        }
        DashboardDetailDialog(
          detailType = type,
          period = dashboardPeriod,
          workEntries = scopedDetailEntries,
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
          onOpenSuperAdmin = if (isSuperAdmin) {
            { viewModel.setShowAdminSheet(true) }
          } else null,
          onSignOut = handleSignOut,
          onDismiss = { viewModel.setShowProfileDialog(false) },
          photoUrl = photoUrl,
        )
      }

      // Super Admin User & Role Management Modal
      if (showAdminSheet && isSuperAdmin) {
        SuperAdminModal(
          users = adminUsers,
          auditLogs = roleAuditLogs,
          isSaving = isSaving,
          onUpdateUserRole = { target, newRole, newDiv, newBranch, active ->
            viewModel.updateUserRoleByAdmin(
              targetProfile = target,
              newRoleCode = newRole,
              newDivisionIndex = newDiv,
              newBranchIndex = newBranch,
              accountActive = active,
              callerProfile = profile,
            )
          },
          onDismiss = { viewModel.setShowAdminSheet(false) },
        )
      }
    }
  }
}
