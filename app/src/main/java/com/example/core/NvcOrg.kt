package com.example.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Engineering
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mail
import androidx.compose.material.icons.rounded.ManageSearch
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.ui.graphics.vector.ImageVector

data class NvcDivision(
  val name: String,
  val branches: List<String>,
)

data class NvcRoleOption(
  val code: String,
  val label: String,
)

enum class TaskModalType {
  MULTI_ROW_VOICE,
  COUNT_AND_TIME,
  OPEN_INQUIRY_SUBSCREEN,
}

enum class TaskAccent {
  BLUE, EMERALD, VIOLET, MAGENTA, AMBER, TEAL, INDIGO, SLATE
}

data class TaskDefinition(
  val key: String,
  val name: String,
  val modalType: TaskModalType,
  val accent: TaskAccent,
  val icon: ImageVector,
  val rowLabel: String = "",
  val countLabel: String = "सम्पादित कार्य संख्या",
  val subtitle: String = "",
)

object NvcOrg {
  const val SUPER_ADMIN_EMAIL = "nvcdiary@gmail.com"

  fun isSuperAdmin(email: String?): Boolean =
    email?.trim()?.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) == true

  val ROLES = listOf(
    NvcRoleOption("o", "अधिकृत"),
    NvcRoleOption("b", "शाखा प्रमुख"),
    NvcRoleOption("d", "महाशाखा प्रमुख"),
    NvcRoleOption("c", "केन्द्र प्रमुख"),
  )

  // Exact organization hierarchy preserved verbatim from auth.js
  val DIVISIONS = listOf(
    NvcDivision(
      name = "प्रशासन तथा सूचना सङ्कलन महाशाखा",
      branches = listOf(
        "प्रशासन, योजना तथा अनुगमन शाखा",
        "सूचना सङ्कलन तथा उजुरी व्यवस्थापन शाखा",
        "आर्थिक प्रशासन शाखा",
        "उजुरी छानविन तथा अन्वेषण शाखा",
        "कानूनी राय तथा परामर्श शाखा",
        "सम्पत्ति विवरण तथा आय अनुगमन शाखा",
        "निर्णय कार्यान्वयन तथा अभिलेख व्यवस्थापन शाखा",
      )
    ),
    NvcDivision(
      name = "प्राविधिक परीक्षण तथा अनुगमन महाशाखा",
      branches = listOf(
        "प्राविधिक परीक्षण शाखा",
        "प्राविधिक छानविन तथा अनुगमन शाखा",
        "प्रयोगशाला परीक्षण शाखा",
        "प्राविधिक परीक्षण तालिम तथा क्षमता विकास शाखा",
        "सूचना प्रविधि शाखा",
      )
    ),
    NvcDivision(
      name = "प्रहरी महाशाखा",
      branches = listOf("प्रहरी शाखा")
    )
  )

  fun formatDisplayName(
    roleCode: String,
    divisionIndex: Int,
    branchIndex: Int,
    officerName: String,
  ): String {
    val safeDiv = DIVISIONS.getOrElse(divisionIndex) { DIVISIONS.first() }
    val safeBranch = safeDiv.branches.getOrElse(branchIndex) { safeDiv.branches.first() }
    return when (roleCode) {
      "c" -> "केन्द्र प्रमुख"
      "d" -> "महाशाखा प्रमुख, ${safeDiv.name}"
      "b" -> "शाखा प्रमुख, $safeBranch"
      else -> {
        val cleanName = officerName.trim()
        if (cleanName.isNotEmpty()) "$cleanName, $safeBranch"
        else "अधिकृत, $safeBranch"
      }
    }
  }

  fun roleLabel(roleCode: String): String = ROLES.firstOrNull { it.code == roleCode }?.label ?: "अधिकृत"

  // 8 Main Daily Work Categories
  val DAILY_TASKS = listOf(
    TaskDefinition(
      key = "monitor",
      name = "कार्यालय अनुगमन",
      modalType = TaskModalType.MULTI_ROW_VOICE,
      accent = TaskAccent.BLUE,
      icon = Icons.Rounded.Apartment,
      rowLabel = "कार्यालयको नाम",
      subtitle = "अनुगमन गरेको कार्यालय",
    ),
    TaskDefinition(
      key = "inquiry_group",
      name = "उजुरी छानबिन",
      modalType = TaskModalType.OPEN_INQUIRY_SUBSCREEN,
      accent = TaskAccent.EMERALD,
      icon = Icons.Rounded.ManageSearch,
      subtitle = "८ उप-कार्यहरू",
    ),
    TaskDefinition(
      key = "report",
      name = "प्रतिवेदन लेखन",
      modalType = TaskModalType.MULTI_ROW_VOICE,
      accent = TaskAccent.VIOLET,
      icon = Icons.Rounded.Description,
      rowLabel = "प्रतिवेदनको विषय",
      subtitle = "प्रतिवेदनको विषय",
    ),
    TaskDefinition(
      key = "meeting",
      name = "बैठक तयारी",
      modalType = TaskModalType.MULTI_ROW_VOICE,
      accent = TaskAccent.MAGENTA,
      icon = Icons.Rounded.Groups,
      rowLabel = "बैठकको विषय",
      subtitle = "बैठकको विषय",
    ),
    TaskDefinition(
      key = "letter",
      name = "पत्राचार",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.AMBER,
      icon = Icons.Rounded.Mail,
      countLabel = "पत्राचार संख्या",
      subtitle = "दैनिक पत्राचार संख्या",
    ),
    TaskDefinition(
      key = "tech",
      name = "प्राविधिक परीक्षण",
      modalType = TaskModalType.MULTI_ROW_VOICE,
      accent = TaskAccent.TEAL,
      icon = Icons.Rounded.Engineering,
      rowLabel = "कामको विवरण",
      subtitle = "कामको विवरण",
    ),
    TaskDefinition(
      key = "asset",
      name = "सम्पत्ति विवरण सम्बन्धी",
      modalType = TaskModalType.MULTI_ROW_VOICE,
      accent = TaskAccent.AMBER,
      icon = Icons.Rounded.AccountBalanceWallet,
      rowLabel = "कामको विवरण",
      subtitle = "कामको विवरण",
    ),
    TaskDefinition(
      key = "other",
      name = "अन्य कार्य",
      modalType = TaskModalType.MULTI_ROW_VOICE,
      accent = TaskAccent.MAGENTA,
      icon = Icons.Rounded.Apps,
      rowLabel = "कामको विवरण",
      subtitle = "कामको विवरण",
    ),
  )

  // 8 Inquiry Sub-tasks
  val INQUIRY_TASKS = listOf(
    TaskDefinition(
      key = "inq_register",
      name = "उजुरी दर्ता र इन्ट्री",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.BLUE,
      icon = Icons.Rounded.EditNote,
    ),
    TaskDefinition(
      key = "inq_minutes",
      name = "बैठकको माइन्युट तयारी",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.VIOLET,
      icon = Icons.Rounded.Assignment,
    ),
    TaskDefinition(
      key = "inq_committee",
      name = "उजुरी समिति बैठक",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.EMERALD,
      icon = Icons.Rounded.Groups,
    ),
    TaskDefinition(
      key = "inq_letter",
      name = "पत्राचार र जवाफ माग",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.AMBER,
      icon = Icons.Rounded.Mail,
    ),
    TaskDefinition(
      key = "inq_memo",
      name = "टीप्पणी पेश",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.MAGENTA,
      icon = Icons.Rounded.RateReview,
    ),
    TaskDefinition(
      key = "inq_exec_letter",
      name = "निर्णय कार्यान्वयन पत्र",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.TEAL,
      icon = Icons.Rounded.TaskAlt,
    ),
    TaskDefinition(
      key = "inq_exec_info",
      name = "कार्यान्वयन जानकारी माग",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.BLUE,
      icon = Icons.Rounded.Info,
    ),
    TaskDefinition(
      key = "inq_other",
      name = "अन्य",
      modalType = TaskModalType.COUNT_AND_TIME,
      accent = TaskAccent.SLATE,
      icon = Icons.Rounded.MoreHoriz,
    ),
  )

  val ALL_RECORDABLE_TASKS: Map<String, TaskDefinition> =
    (DAILY_TASKS.filter { it.modalType != TaskModalType.OPEN_INQUIRY_SUBSCREEN } + INQUIRY_TASKS)
      .associateBy { it.key }
}
