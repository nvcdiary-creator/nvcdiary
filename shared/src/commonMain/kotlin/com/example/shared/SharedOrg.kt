package com.example.shared

data class SharedDivision(
  val name: String,
  val branches: List<String>,
)

data class SharedRoleOption(
  val code: String,
  val label: String,
)

object SharedOrg {
  const val SUPER_ADMIN_EMAIL = "nvcdiary@gmail.com"

  fun isSuperAdmin(email: String?): Boolean =
    email?.trim()?.equals(SUPER_ADMIN_EMAIL, ignoreCase = true) == true

  val ROLES = listOf(
    SharedRoleOption("o", "अधिकृत"),
    SharedRoleOption("b", "शाखा प्रमुख"),
    SharedRoleOption("d", "महाशाखा प्रमुख"),
    SharedRoleOption("c", "केन्द्र प्रमुख"),
  )

  val DIVISIONS = listOf(
    SharedDivision(
      name = "प्रशासन तथा सूचना सङ्कलन महाशाखा",
      branches = listOf(
        "प्रशासन, योजना तथा अनुगमन शाखा",
        "सूचना सङ्कलन तथा उजुरी व्यवस्थापन शाखा",
        "आर्थिक प्रशासन शाखा",
        "उजुरी छानविन तथा अन्वेषण शाखा",
        "कानूनी राय तथा परामर्श शाखा",
        "सम्पत्ति विवरण तथा आय अनुगमन शाखा",
        "निर्णय कार्यान्वयन तथा अभिलेख व्यवस्थापन शाखा",
      ),
    ),
    SharedDivision(
      name = "प्राविधिक परीक्षण तथा अनुगमन महाशाखा",
      branches = listOf(
        "प्राविधिक परीक्षण शाखा",
        "प्राविधिक छानविन तथा अनुगमन शाखा",
        "प्रयोगशाला परीक्षण शाखा",
        "प्राविधिक परीक्षण तालिम तथा क्षमता विकास शाखा",
        "सूचना प्रविधि शाखा",
      ),
    ),
    SharedDivision(
      name = "प्रहरी महाशाखा",
      branches = listOf("प्रहरी शाखा"),
    ),
  )

  fun roleLabel(roleCode: String): String =
    ROLES.firstOrNull { it.code == roleCode }?.label ?: "अधिकृत"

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
        if (cleanName.isNotEmpty()) "$cleanName, $safeBranch" else "अधिकृत, $safeBranch"
      }
    }
  }
}
