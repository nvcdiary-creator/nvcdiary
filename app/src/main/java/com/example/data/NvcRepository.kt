package com.example.data

import android.content.Context
import com.example.R
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NvcRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(expectedUid: String? = null): String {
    val uid = auth.currentUser?.uid
      ?: throw IllegalStateException("Firestore प्रयोग गर्न पहिले Google बाट लगइन गर्नुहोस्।")
    if (expectedUid != null && uid != expectedUid) {
      throw IllegalStateException("प्रयोगकर्ता सत्र परिवर्तन भयो। कृपया पुनः प्रयास गर्नुहोस्।")
    }
    return uid
  }

  // --- User Profile ---
  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val path = "users/$userId"
    emitAll(
      db.collection("users").document(userId)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  suspend fun saveUserProfile(
    userId: String,
    roleCode: String,
    divisionIndex: Int,
    branchIndex: Int,
    officerName: String,
    existingProfile: UserProfile?,
  ): Result<UserProfile> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      val cleanOfficerName = if (roleCode == "o") officerName.trim().take(80) else ""
      if (roleCode == "o" && cleanOfficerName.isEmpty()) {
        return Result.failure(IllegalArgumentException("कृपया अधिकृतको नाम लेख्नुहोस्।"))
      }
      val safeDivIdx = divisionIndex.coerceIn(0, 2)
      val maxBranch = NvcOrg.DIVISIONS[safeDivIdx].branches.lastIndex
      val safeBranchIdx = branchIndex.coerceIn(0, maxBranch)
      val displayName = NvcOrg.formatDisplayName(roleCode, safeDivIdx, safeBranchIdx, cleanOfficerName).take(200)

      val docRef = db.collection("users").document(uid)
      if (existingProfile?.createdAt != null) {
        val updateMap = mapOf(
          "roleCode" to roleCode,
          "divisionIndex" to safeDivIdx.toLong(),
          "branchIndex" to safeBranchIdx.toLong(),
          "officerName" to cleanOfficerName,
          "displayName" to displayName,
          "profileReady" to true,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.update(updateMap).await()
      } else {
        val createMap = mapOf(
          "userId" to uid,
          "roleCode" to roleCode,
          "divisionIndex" to safeDivIdx.toLong(),
          "branchIndex" to safeBranchIdx.toLong(),
          "officerName" to cleanOfficerName,
          "displayName" to displayName,
          "profileReady" to true,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        docRef.set(createMap).await()
      }

      Result.success(
        UserProfile(
          id = uid,
          userId = uid,
          roleCode = roleCode,
          divisionIndex = safeDivIdx.toLong(),
          branchIndex = safeBranchIdx.toLong(),
          officerName = cleanOfficerName,
          displayName = displayName,
          profileReady = true,
          createdAt = existingProfile?.createdAt,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  // --- Work Entries ---
  fun observeWorkEntries(userId: String): Flow<List<WorkEntry>> = flow {
    val path = "users/$userId/workEntries"
    emitAll(
      db.collection("users").document(userId).collection("workEntries")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(WorkEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(compareByDescending<WorkEntry> { it.day }.thenByDescending { it.updatedAt?.seconds ?: 0L })
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun saveWorkEntry(
    userId: String,
    day: String,
    taskKey: String,
    taskName: String,
    count: Long,
    hours: Long,
    minutes: Long,
    details: List<String>,
    roleScope: String,
    existingEntry: WorkEntry?,
  ): Result<Unit> {
    val entryId = "${day}__${taskKey}"
    val path = "users/$userId/workEntries/$entryId"
    return try {
      val uid = requireUserId(userId)
      val safeCount = count.coerceIn(0L, 100_000L)
      val safeHours = hours.coerceIn(0L, 240L)
      val safeMinutes = minutes.coerceIn(0L, 59L)
      val safeTotalMinutes = (safeHours * 60L + safeMinutes).coerceIn(0L, 14_459L)
      val cleanDetails = details.map { it.trim().take(300) }.filter { it.isNotEmpty() }.take(50)
      val cleanName = taskName.trim().take(120)
      val safeRole = if (roleScope in listOf("o", "b", "d", "c")) roleScope else "o"

      val docRef = db.collection("users").document(uid).collection("workEntries").document(entryId)
      if (existingEntry != null) {
        docRef.update(
          mapOf(
            "taskName" to cleanName,
            "count" to safeCount,
            "hours" to safeHours,
            "minutes" to safeMinutes,
            "totalMinutes" to safeTotalMinutes,
            "details" to cleanDetails,
            "roleScope" to safeRole,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      } else {
        docRef.set(
          mapOf(
            "userId" to uid,
            "day" to day,
            "taskKey" to taskKey,
            "taskName" to cleanName,
            "count" to safeCount,
            "hours" to safeHours,
            "minutes" to safeMinutes,
            "totalMinutes" to safeTotalMinutes,
            "details" to cleanDetails,
            "roleScope" to safeRole,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        ).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteWorkEntry(userId: String, entryId: String): Result<Unit> {
    val path = "users/$userId/workEntries/$entryId"
    return try {
      val uid = requireUserId(userId)
      require(entryId.isNotBlank()) { "Entry ID blank" }
      db.collection("users").document(uid).collection("workEntries").document(entryId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  // --- Complaint Status Logs ---
  fun observeStatusLogs(userId: String): Flow<List<ComplaintStatusLog>> = flow {
    val path = "users/$userId/statusLogs"
    emitAll(
      db.collection("users").document(userId).collection("statusLogs")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(ComplaintStatusLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedWith(
              compareBy<ComplaintStatusLog> { it.dayMs }
                .thenBy { it.createdAt?.seconds ?: 0L }
                .thenBy { it.createdAt?.nanoseconds ?: 0 }
                .thenBy { it.id }
            )
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  suspend fun addStatusLog(
    userId: String,
    logType: String,
    amount: Long,
  ): Result<Unit> {
    val path = "users/$userId/statusLogs"
    return try {
      val uid = requireUserId(userId)
      val safeType = if (logType == "resolved") "resolved" else "added"
      val safeAmount = amount.coerceIn(1L, 100_000L)
      val dayIso = NepaliUtils.todayIso()
      val dayMs = NepaliUtils.isoToUtcMs(dayIso)
      val bsDate = NepaliUtils.toBS(dayMs)

      val docRef = db.collection("users").document(uid).collection("statusLogs").document()
      docRef.set(
        mapOf(
          "userId" to uid,
          "logType" to safeType,
          "amount" to safeAmount,
          "dayMs" to dayMs,
          "day" to dayIso,
          "bsDate" to bsDate.take(60),
          "createdAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteStatusLog(userId: String, logId: String): Result<Unit> {
    val path = "users/$userId/statusLogs/$logId"
    return try {
      val uid = requireUserId(userId)
      require(logId.isNotBlank()) { "Log ID blank" }
      db.collection("users").document(uid).collection("statusLogs").document(logId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
