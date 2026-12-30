package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.core.TaskDefinition
import com.example.data.ComplaintPeriod
import com.example.data.ComplaintStatusLog
import com.example.data.DashboardPeriod
import com.example.data.DetailModalType
import com.example.data.DiaryTab
import com.example.data.EmployeeWorkloadBundle
import com.example.data.NvcRepository
import com.example.data.RoleAuditLog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkEntry
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class NvcViewModel(
  private val repository: NvcRepository,
  val currentUserId: String,
) : ViewModel() {

  val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
    .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing profile", rootError)
      emit(UiState.Error(rootError.message ?: "प्रोफाइल लोड गर्न सकिएन।"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      initialValue = UiState.Loading,
    )

  val workEntriesState: StateFlow<UiState<List<WorkEntry>>> = repository.observeWorkEntries(currentUserId)
    .map<List<WorkEntry>, UiState<List<WorkEntry>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing work entries", rootError)
      emit(UiState.Error(rootError.message ?: "कार्य विवरण लोड गर्न सकिएन।"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      initialValue = UiState.Loading,
    )

  val statusLogsState: StateFlow<UiState<List<ComplaintStatusLog>>> = repository.observeStatusLogs(currentUserId)
    .map<List<ComplaintStatusLog>, UiState<List<ComplaintStatusLog>>> { UiState.Success(it) }
    .catch { error ->
      val firestoreError = generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
      if (firestoreError == null && error is CancellationException) throw error
      val rootError = firestoreError ?: error
      Log.w(TAG, "Error observing status logs", rootError)
      emit(UiState.Error(rootError.message ?: "उजुरी स्थिति लोड गर्न सकिएन।"))
    }
    .stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
      initialValue = UiState.Loading,
    )

  private val _currentTab = MutableStateFlow(DiaryTab.DASHBOARD)
  val currentTab: StateFlow<DiaryTab> = _currentTab.asStateFlow()

  private val _selectedDiaryDateIso = MutableStateFlow(NepaliUtils.todayIso())
  val selectedDiaryDateIso: StateFlow<String> = _selectedDiaryDateIso.asStateFlow()

  private val _teamBundlesState = MutableStateFlow<UiState<List<EmployeeWorkloadBundle>>>(UiState.Success(emptyList()))
  val teamBundlesState: StateFlow<UiState<List<EmployeeWorkloadBundle>>> = _teamBundlesState.asStateFlow()

  private val _isRefreshingTeam = MutableStateFlow(false)
  val isRefreshingTeam: StateFlow<Boolean> = _isRefreshingTeam.asStateFlow()

  // Drill-down filters preserved across Dashboard & Analytics
  private val _selectedDivisionFilter = MutableStateFlow<Int?>(null)
  val selectedDivisionFilter: StateFlow<Int?> = _selectedDivisionFilter.asStateFlow()

  private val _selectedBranchFilter = MutableStateFlow<Int?>(null)
  val selectedBranchFilter: StateFlow<Int?> = _selectedBranchFilter.asStateFlow()

  private val _selectedEmployeeId = MutableStateFlow<String?>(null)
  val selectedEmployeeId: StateFlow<String?> = _selectedEmployeeId.asStateFlow()

  private val _showAdminSheet = MutableStateFlow(false)
  val showAdminSheet: StateFlow<Boolean> = _showAdminSheet.asStateFlow()

  val adminUsersState: StateFlow<List<UserProfile>> = repository.observeAllUsersForAdmin()
    .catch { emit(emptyList()) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

  val roleAuditLogsState: StateFlow<List<RoleAuditLog>> = repository.observeRoleAuditLogsForAdmin()
    .catch { emit(emptyList()) }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

  private val _isInquiryOpen = MutableStateFlow(false)
  val isInquiryOpen: StateFlow<Boolean> = _isInquiryOpen.asStateFlow()

  private val _dashboardPeriod = MutableStateFlow(DashboardPeriod.TODAY)
  val dashboardPeriod: StateFlow<DashboardPeriod> = _dashboardPeriod.asStateFlow()

  private val _complaintPeriod = MutableStateFlow(ComplaintPeriod.TODAY)
  val complaintPeriod: StateFlow<ComplaintPeriod> = _complaintPeriod.asStateFlow()

  private val _activeTaskModal = MutableStateFlow<TaskDefinition?>(null)
  val activeTaskModal: StateFlow<TaskDefinition?> = _activeTaskModal.asStateFlow()

  private val _detailModalType = MutableStateFlow<DetailModalType?>(null)
  val detailModalType: StateFlow<DetailModalType?> = _detailModalType.asStateFlow()

  private val _showProfileDialog = MutableStateFlow(false)
  val showProfileDialog: StateFlow<Boolean> = _showProfileDialog.asStateFlow()

  private val _isSaving = MutableStateFlow(false)
  val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

  private val _complaintMessage = MutableStateFlow("")
  val complaintMessage: StateFlow<String> = _complaintMessage.asStateFlow()

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _tabInitialized = MutableStateFlow(false)

  fun applyDefaultTabForRole(roleCode: String) {
    if (_tabInitialized.value) return
    _tabInitialized.value = true
    _currentTab.value = DiaryTab.DASHBOARD
  }

  fun setDiaryDateIso(iso: String) {
    _selectedDiaryDateIso.value = iso
  }

  fun setDivisionFilter(divIdx: Int?) {
    _selectedDivisionFilter.value = divIdx
    _selectedBranchFilter.value = null
    _selectedEmployeeId.value = null
  }

  fun setBranchFilter(branchIdx: Int?) {
    _selectedBranchFilter.value = branchIdx
    _selectedEmployeeId.value = null
  }

  fun setEmployeeFilter(userId: String?) {
    _selectedEmployeeId.value = userId
  }

  fun setShowAdminSheet(show: Boolean) {
    _showAdminSheet.value = show
  }

  fun refreshTeamBundles(callerProfile: UserProfile, showSpinner: Boolean = true) {
    if (callerProfile.roleCode == "o" && !NvcOrg.isSuperAdmin(callerProfile.email)) {
      _teamBundlesState.value = UiState.Success(emptyList())
      return
    }
    viewModelScope.launch {
      if (showSpinner) _isRefreshingTeam.value = true
      val res = repository.fetchScopedTeamBundles(callerProfile)
      _isRefreshingTeam.value = false
      res.fold(
        onSuccess = { _teamBundlesState.value = UiState.Success(it) },
        onFailure = { e -> _teamBundlesState.value = UiState.Error(e.message ?: "टोली डेटा लोड गर्न सकिएन।") },
      )
    }
  }

  fun updateUserRoleByAdmin(
    targetProfile: UserProfile,
    newRoleCode: String,
    newDivisionIndex: Int,
    newBranchIndex: Int,
    accountActive: Boolean,
    callerProfile: UserProfile,
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val res = repository.updateUserRoleByAdmin(
        targetProfile = targetProfile,
        newRoleCode = newRoleCode,
        newDivisionIndex = newDivisionIndex,
        newBranchIndex = newBranchIndex,
        accountActive = accountActive,
      )
      _isSaving.value = false
      res.fold(
        onSuccess = {
          _snackbarMessage.value = "${targetProfile.displayName} को भूमिका अद्यावधिक गरियो।"
          refreshTeamBundles(callerProfile, showSpinner = false)
        },
        onFailure = { e ->
          _snackbarMessage.value = e.message ?: "भूमिका परिवर्तन गर्न सकिएन।"
        }
      )
    }
  }

  fun selectTab(tab: DiaryTab) {
    _isInquiryOpen.value = false
    _currentTab.value = tab
  }

  fun openInquirySubscreen(open: Boolean) {
    _isInquiryOpen.value = open
  }

  fun setDashboardPeriod(period: DashboardPeriod) {
    _dashboardPeriod.value = period
  }

  fun setComplaintPeriod(period: ComplaintPeriod) {
    _complaintPeriod.value = period
    _complaintMessage.value = ""
  }

  fun openTaskModal(task: TaskDefinition) {
    _activeTaskModal.value = task
  }

  fun closeTaskModal() {
    _activeTaskModal.value = null
  }

  fun openDetailModal(type: DetailModalType) {
    _detailModalType.value = type
  }

  fun closeDetailModal() {
    _detailModalType.value = null
  }

  fun setShowProfileDialog(show: Boolean) {
    _showProfileDialog.value = show
  }

  fun clearSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(msg: String) {
    _snackbarMessage.value = msg
  }

  fun saveProfile(
    roleCode: String,
    divisionIndex: Int,
    branchIndex: Int,
    officerName: String,
    existingProfile: UserProfile?,
    onSuccess: () -> Unit = {},
  ) {
    if (roleCode == "o" && officerName.trim().isEmpty()) {
      _snackbarMessage.value = "कृपया अधिकृतको नाम लेख्नुहोस्।"
      return
    }
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveUserProfile(
        userId = currentUserId,
        roleCode = roleCode,
        divisionIndex = divisionIndex,
        branchIndex = branchIndex,
        officerName = officerName,
        existingProfile = existingProfile,
      )
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _showProfileDialog.value = false
          _snackbarMessage.value = "प्रोफाइल सुरक्षित गरियो।"
          onSuccess()
        },
        onFailure = { e ->
          _snackbarMessage.value = e.message ?: "प्रोफाइल सेभ गर्न सकिएन।"
        }
      )
    }
  }

  fun saveWorkEntry(
    task: TaskDefinition,
    count: Long,
    hours: Long,
    minutes: Long,
    details: List<String>,
    roleScope: String,
    existingEntry: WorkEntry?,
    targetDay: String = NepaliUtils.todayIso(),
  ) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.saveWorkEntry(
        userId = currentUserId,
        day = targetDay,
        taskKey = task.key,
        taskName = task.name,
        count = count,
        hours = hours,
        minutes = minutes,
        details = details,
        roleScope = roleScope,
        existingEntry = existingEntry,
      )
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _activeTaskModal.value = null
          _snackbarMessage.value = "${task.name} सफलतापूर्वक सेभ भयो।"
        },
        onFailure = { e ->
          _snackbarMessage.value = e.message ?: "कार्य विवरण सेभ गर्न सकिएन।"
        }
      )
    }
  }

  fun deleteWorkEntry(entry: WorkEntry) {
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteWorkEntry(currentUserId, entry.id)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "${entry.taskName} हटाइयो।"
        },
        onFailure = { e ->
          _snackbarMessage.value = e.message ?: "कार्य विवरण हटाउन सकिएन।"
        }
      )
    }
  }

  fun addComplaintLog(logType: String, amount: Long, allLogs: List<ComplaintStatusLog>, onSuccess: () -> Unit) {
    if (amount <= 0L) {
      _complaintMessage.value = "संख्या राख्नुहोस्।"
      return
    }
    val totalAdded = allLogs.filter { it.logType == "added" }.sumOf { it.amount }
    val totalResolved = allLogs.filter { it.logType == "resolved" }.sumOf { it.amount }
    val remaining = totalAdded - totalResolved

    if (logType == "resolved" && amount > remaining) {
      _complaintMessage.value = "फर्छ्यौट संख्या बाँकी उजुरीभन्दा बढी हुन सक्दैन।"
      return
    }

    _complaintMessage.value = ""
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.addStatusLog(currentUserId, logType, amount)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          onSuccess()
          _snackbarMessage.value = if (logType == "added") "थप उजुरी सुरक्षित गरियो।" else "फर्छ्यौट उजुरी सुरक्षित गरियो।"
        },
        onFailure = { e ->
          _complaintMessage.value = e.message ?: "उजुरी स्थिति सेभ गर्न सकिएन।"
        }
      )
    }
  }

  fun undoLastComplaintLog(allLogs: List<ComplaintStatusLog>) {
    val last = allLogs.lastOrNull() ?: return
    val totalAdded = allLogs.filter { it.logType == "added" }.sumOf { it.amount }
    val totalResolved = allLogs.filter { it.logType == "resolved" }.sumOf { it.amount }

    // Exact rule from complaints.js: removing an addition must not leave more resolved than added
    if (last.logType == "added" && (totalAdded - last.amount) < totalResolved) {
      _complaintMessage.value = "पहिले फर्छ्यौट इन्ट्री हटाउनुहोस्; कुल उजुरी फर्छ्यौटभन्दा कम हुन सक्दैन।"
      return
    }

    _complaintMessage.value = ""
    viewModelScope.launch {
      _isSaving.value = true
      val result = repository.deleteStatusLog(currentUserId, last.id)
      _isSaving.value = false
      result.fold(
        onSuccess = {
          _snackbarMessage.value = "पछिल्लो इन्ट्री हटाइयो।"
        },
        onFailure = { e ->
          _complaintMessage.value = e.message ?: "इन्ट्री हटाउन सकिएन।"
        }
      )
    }
  }

  private companion object {
    const val TAG = "NvcVM"
    const val STOP_TIMEOUT_MS = 5000L
  }
}
