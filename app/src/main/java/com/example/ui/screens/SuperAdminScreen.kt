package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.NepaliUtils
import com.example.core.NvcOrg
import com.example.data.RoleAuditLog
import com.example.data.UserProfile
import com.example.ui.components.DarkerCard
import com.example.ui.components.NepaliEmptyState
import com.example.ui.components.PeriodPillBar
import com.example.ui.components.StatusBadge
import com.example.ui.theme.NvcTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AdminSubTab(val label: String) {
  USERS("प्रयोगकर्ताहरू"),
  AUDIT("भूमिका लग"),
}

@Composable
fun SuperAdminModal(
  users: List<UserProfile>,
  auditLogs: List<RoleAuditLog>,
  isSaving: Boolean,
  onUpdateUserRole: (
    target: UserProfile,
    newRole: String,
    newDivIdx: Int,
    newBranchIdx: Int,
    accountActive: Boolean,
  ) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf(AdminSubTab.USERS) }
  var searchQuery by remember { mutableStateOf("") }
  var editingUser by remember { mutableStateOf<UserProfile?>(null) }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        Surface(
          color = NvcTheme.colors.cardSurface,
          border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.AdminPanelSettings,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "प्रयोगकर्ता र भूमिका व्यवस्थापन",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
              )
              Text(
                text = "Super Admin • ${NepaliUtils.np(users.size.toLong())} दर्ता प्रयोगकर्ता",
                style = MaterialTheme.typography.bodySmall,
                color = NvcTheme.colors.textSecondary,
              )
            }
            IconButton(onClick = onDismiss) {
              Icon(Icons.Rounded.Close, contentDescription = "बन्द गर्नुहोस्")
            }
          }
        }
      },
    ) { innerPadding ->
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(horizontal = 16.dp, vertical = 12.dp),
      ) {
        PeriodPillBar(
          items = AdminSubTab.entries,
          selected = selectedTab,
          label = { it.label },
          onSelect = { selectedTab = it },
          testTagPrefix = "admin_tab",
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == AdminSubTab.USERS) {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("नाम, इमेल वा भूमिका खोज्नुहोस्…") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = if (searchQuery.isNotEmpty()) {
              {
                IconButton(onClick = { searchQuery = "" }) {
                  Icon(Icons.Rounded.Close, contentDescription = null)
                }
              }
            } else null,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = NvcTheme.colors.cardSurface,
              unfocusedContainerColor = NvcTheme.colors.cardSurface,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              unfocusedBorderColor = NvcTheme.colors.cardBorder,
            ),
            modifier = Modifier.fillMaxWidth(),
          )

          Spacer(modifier = Modifier.height(12.dp))

          val filteredUsers = remember(users, searchQuery) {
            val q = searchQuery.trim()
            if (q.isEmpty()) users
            else users.filter {
              it.displayName.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                NvcOrg.roleLabel(it.roleCode).contains(q, ignoreCase = true)
            }
          }

          Column(
            modifier = Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (filteredUsers.isEmpty()) {
              NepaliEmptyState(
                icon = Icons.Rounded.ManageAccounts,
                title = "कुनै प्रयोगकर्ता फेला परेन",
                subtitle = "खोज शब्द परिवर्तन गरी पुनः प्रयास गर्नुहोस्।",
              )
            } else {
              filteredUsers.forEach { user ->
                val divName = NvcOrg.DIVISIONS.getOrNull(user.divisionIndex.toInt())?.name.orEmpty()
                val branchName = NvcOrg.DIVISIONS.getOrNull(user.divisionIndex.toInt())
                  ?.branches?.getOrNull(user.branchIndex.toInt()).orEmpty()

                DarkerCard(
                  modifier = Modifier.fillMaxWidth(),
                  contentPadding = PaddingValues(14.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = user.displayName.ifBlank { user.email.ifBlank { user.userId } },
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                      if (user.email.isNotBlank()) {
                        Text(
                          text = user.email,
                          style = MaterialTheme.typography.bodySmall,
                          color = NvcTheme.colors.textSecondary,
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                      Spacer(modifier = Modifier.height(4.dp))
                      if (user.roleCode != "c") {
                        Text(
                          text = if (user.roleCode == "d") divName else "$divName • $branchName",
                          style = MaterialTheme.typography.labelSmall,
                          color = NvcTheme.colors.textMuted,
                          maxLines = 2,
                          overflow = TextOverflow.Ellipsis,
                        )
                      }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                      StatusBadge(
                        text = NvcOrg.roleLabel(user.roleCode),
                        color = MaterialTheme.colorScheme.primary,
                        backgroundColor = NvcTheme.colors.tintIndigo,
                      )
                      StatusBadge(
                        text = if (user.accountActive) "सक्रिय" else "निष्क्रिय",
                        color = if (user.accountActive) NvcTheme.colors.accentEmerald else NvcTheme.colors.accentRose,
                        backgroundColor = if (user.accountActive) NvcTheme.colors.tintEmerald else NvcTheme.colors.tintRose,
                      )
                    }
                  }
                  Spacer(modifier = Modifier.height(10.dp))
                  OutlinedButton(
                    onClick = { editingUser = user },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(40.dp),
                  ) {
                    Text("भूमिका / विवरण परिवर्तन गर्नुहोस्")
                  }
                }
              }
            }
          }
        } else {
          Column(
            modifier = Modifier
              .weight(1f)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (auditLogs.isEmpty()) {
              NepaliEmptyState(
                icon = Icons.Rounded.History,
                title = "भूमिका परिवर्तन लग खाली छ",
                subtitle = "प्रयोगकर्ताको भूमिका परिवर्तन भएपछि यहाँ अभिलेख देखिनेछ।",
              )
            } else {
              val fmt = remember { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()) }
              auditLogs.forEach { log ->
                val ts = log.createdAt?.seconds?.let { fmt.format(Date(it * 1000L)) } ?: "भर्खरै"
                DarkerCard(
                  modifier = Modifier.fillMaxWidth(),
                  contentPadding = PaddingValues(14.dp),
                ) {
                  Text(
                    text = log.targetDisplayName.ifBlank { log.targetEmail },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  if (log.targetEmail.isNotBlank()) {
                    Text(
                      text = log.targetEmail,
                      style = MaterialTheme.typography.bodySmall,
                      color = NvcTheme.colors.textSecondary,
                    )
                  }
                  Spacer(modifier = Modifier.height(6.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "${NvcOrg.roleLabel(log.previousRole)} → ${NvcOrg.roleLabel(log.newRole)}",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                      text = ts,
                      style = MaterialTheme.typography.labelSmall,
                      color = NvcTheme.colors.textMuted,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  editingUser?.let { target ->
    EditUserRoleDialog(
      target = target,
      isSaving = isSaving,
      onConfirm = { newRole, newDiv, newBranch, active ->
        onUpdateUserRole(target, newRole, newDiv, newBranch, active)
        editingUser = null
      },
      onDismiss = { editingUser = null },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditUserRoleDialog(
  target: UserProfile,
  isSaving: Boolean,
  onConfirm: (newRole: String, newDivIdx: Int, newBranchIdx: Int, active: Boolean) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedRole by remember(target) { mutableStateOf(target.roleCode) }
  var selectedDiv by remember(target) { mutableIntStateOf(target.divisionIndex.toInt().coerceIn(0, NvcOrg.DIVISIONS.lastIndex)) }
  var selectedBranch by remember(target) {
    mutableIntStateOf(target.branchIndex.toInt().coerceIn(0, NvcOrg.DIVISIONS[selectedDiv].branches.lastIndex))
  }
  var accountActive by remember(target) { mutableStateOf(target.accountActive) }
  var showConfirmStep by remember { mutableStateOf(false) }

  var roleOpen by remember { mutableStateOf(false) }
  var divOpen by remember { mutableStateOf(false) }
  var branchOpen by remember { mutableStateOf(false) }

  if (showConfirmStep) {
    AlertDialog(
      onDismissRequest = { showConfirmStep = false },
      title = { Text("भूमिका परिवर्तन पुष्टि गर्नुहोस्", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)) },
      text = {
        Text(
          "${target.displayName} (${target.email}) को भूमिका '${NvcOrg.roleLabel(target.roleCode)}' बाट '${NvcOrg.roleLabel(selectedRole)}' मा परिवर्तन गर्न निश्चित हुनुहुन्छ?",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = { onConfirm(selectedRole, selectedDiv, selectedBranch, accountActive) },
          enabled = !isSaving,
        ) {
          Text("निश्चित गर्नुहोस्")
        }
      },
      dismissButton = {
        TextButton(onClick = { showConfirmStep = false }) {
          Text("रद्द गर्नुहोस्")
        }
      },
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Column {
        Text("भूमिका व्यवस्थापन", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
        Text(target.email.ifBlank { target.displayName }, style = MaterialTheme.typography.bodySmall, color = NvcTheme.colors.textSecondary)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExposedDropdownMenuBox(expanded = roleOpen, onExpandedChange = { roleOpen = it }) {
          OutlinedTextField(
            value = NvcOrg.roleLabel(selectedRole),
            onValueChange = {},
            readOnly = true,
            label = { Text("नयाँ पद") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleOpen) },
            modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
          )
          ExposedDropdownMenu(expanded = roleOpen, onDismissRequest = { roleOpen = false }) {
            NvcOrg.ROLES.forEach { role ->
              DropdownMenuItem(
                text = { Text(role.label) },
                onClick = {
                  selectedRole = role.code
                  roleOpen = false
                },
              )
            }
          }
        }

        if (selectedRole in listOf("o", "b", "d")) {
          ExposedDropdownMenuBox(expanded = divOpen, onExpandedChange = { divOpen = it }) {
            OutlinedTextField(
              value = NvcOrg.DIVISIONS[selectedDiv].name,
              onValueChange = {},
              readOnly = true,
              label = { Text("महाशाखा") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = divOpen) },
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = divOpen, onDismissRequest = { divOpen = false }) {
              NvcOrg.DIVISIONS.forEachIndexed { idx, div ->
                DropdownMenuItem(
                  text = { Text(div.name) },
                  onClick = {
                    selectedDiv = idx
                    selectedBranch = 0
                    divOpen = false
                  },
                )
              }
            }
          }
        }

        if (selectedRole in listOf("o", "b")) {
          ExposedDropdownMenuBox(expanded = branchOpen, onExpandedChange = { branchOpen = it }) {
            OutlinedTextField(
              value = NvcOrg.DIVISIONS[selectedDiv].branches[selectedBranch],
              onValueChange = {},
              readOnly = true,
              label = { Text("शाखा") },
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchOpen) },
              modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = branchOpen, onDismissRequest = { branchOpen = false }) {
              NvcOrg.DIVISIONS[selectedDiv].branches.forEachIndexed { idx, b ->
                DropdownMenuItem(
                  text = { Text(b) },
                  onClick = {
                    selectedBranch = idx
                    branchOpen = false
                  },
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("खाता सक्रिय (Active)", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = accountActive, onCheckedChange = { accountActive = it })
        }
      }
    },
    confirmButton = {
      Button(onClick = { showConfirmStep = true }, enabled = !isSaving) {
        Text("सेभ गर्नुहोस्")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("रद्द गर्नुहोस्")
      }
    },
  )
}
