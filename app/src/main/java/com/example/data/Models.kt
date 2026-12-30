package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val roleCode: String = "o",
  val divisionIndex: Long = 0L,
  val branchIndex: Long = 0L,
  val officerName: String = "",
  val displayName: String = "",
  val email: String = "",
  val accountActive: Boolean = true,
  val profileReady: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class RoleAuditLog(
  @DocumentId val id: String = "",
  val adminUserId: String = "",
  val adminEmail: String = "",
  val targetUserId: String = "",
  val targetEmail: String = "",
  val targetDisplayName: String = "",
  val previousRole: String = "o",
  val newRole: String = "o",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WorkEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val day: String = "",
  val taskKey: String = "",
  val taskName: String = "",
  val count: Long = 0L,
  val hours: Long = 0L,
  val minutes: Long = 0L,
  val totalMinutes: Long = 0L,
  val details: List<String> = emptyList(),
  val roleScope: String = "o",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ComplaintStatusLog(
  @DocumentId val id: String = "",
  val userId: String = "",
  val logType: String = "added", // "added" or "resolved"
  val amount: Long = 0L,
  val dayMs: Long = 0L,
  val day: String = "",
  val bsDate: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class DiaryTab(val label: String) {
  DASHBOARD("ड्यासबोर्ड"),
  DAILY("दैनिक कार्य"),
  COMPLAINTS("उजुरी स्थिति"),
  ANALYTICS("विश्लेषण"),
  TEAM("कर्मचारी/निकाय"),
  PROFILE("प्रोफाइल"),
}

enum class DashboardPeriod(val days: Int, val label: String) {
  TODAY(0, "आज"),
  WEEK(7, "साप्ताहिक"),
  MONTH(30, "मासिक"),
  YEAR(365, "वार्षिक"),
}

enum class ComplaintPeriod(val days: Int, val label: String, val word: String) {
  TODAY(0, "दैनिक", "आज"),
  WEEK(7, "साप्ताहिक", "यो हप्ता"),
  MONTH(30, "मासिक", "यो महिना"),
  YEAR(365, "वार्षिक", "यो वर्ष"),
}

enum class DetailModalType {
  COUNT,
  TIME,
}

enum class AppThemeMode(val label: String) {
  SYSTEM("सिस्टम अनुसार"),
  LIGHT("उज्यालो (Light)"),
  DARK("अँध्यारो (Dark)"),
}

data class EmployeeWorkloadBundle(
  val profile: UserProfile,
  val workEntries: List<WorkEntry>,
  val statusLogs: List<ComplaintStatusLog>,
)
