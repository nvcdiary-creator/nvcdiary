package com.example.shared

data class SharedUserProfile(
  val userId: String,
  val roleCode: String,
  val divisionIndex: Long,
  val branchIndex: Long,
  val displayName: String,
)

data class SharedWorkEntry(
  val userId: String,
  val day: String,
  val taskName: String,
  val count: Long,
  val totalMinutes: Long,
)

data class SharedComplaintLog(
  val id: String,
  val userId: String,
  val logType: String,
  val amount: Long,
  val dayMs: Long,
)

data class SharedEmployeeBundle(
  val profile: SharedUserProfile,
  val workEntries: List<SharedWorkEntry>,
  val statusLogs: List<SharedComplaintLog>,
)

object SharedAnalytics {
  fun filterSubordinates(
    caller: SharedUserProfile,
    allBundles: List<SharedEmployeeBundle>,
  ): List<SharedEmployeeBundle> {
    val unique = allBundles.distinctBy { it.profile.userId }
    return when (caller.roleCode) {
      "c" -> unique.filter { it.profile.userId != caller.userId && it.profile.roleCode in listOf("d", "b", "o") }
      "d" -> unique.filter {
        it.profile.userId != caller.userId &&
          it.profile.divisionIndex == caller.divisionIndex &&
          it.profile.roleCode in listOf("b", "o")
      }
      "b" -> unique.filter {
        it.profile.userId != caller.userId &&
          it.profile.divisionIndex == caller.divisionIndex &&
          it.profile.branchIndex == caller.branchIndex &&
          it.profile.roleCode == "o"
      }
      else -> emptyList()
    }
  }
}
