package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.core.NvcOrg
import com.example.ui.components.DarkerCard
import com.example.ui.components.SyncBadge
import com.example.ui.theme.NvcTheme

@Composable
fun GoogleAuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = {},
      scope = scope,
    )
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    // Atmospheric building backdrop at subtle opacity
    Image(
      painter = painterResource(id = R.drawable.nvc_homepage),
      contentDescription = "राष्ट्रिय सतर्कता केन्द्र भवन",
      contentScale = ContentScale.Crop,
      alpha = if (NvcTheme.colors.isDark) 0.16f else 0.22f,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = listOf(
              MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
              MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
              MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      DarkerCard(
        modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
        containerColor = NvcTheme.colors.cardSurface.copy(alpha = 0.95f),
        shape = RoundedCornerShape(28.dp),
        elevation = 4.dp,
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 32.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
          ) {
            Image(
              painter = painterResource(id = R.drawable.nvc_logo),
              contentDescription = "NVC Diary लोगो",
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .size(92.dp)
                .padding(8.dp),
            )
          }

          Spacer(modifier = Modifier.height(18.dp))
          Text(
            text = "राष्ट्रिय सतर्कता केन्द्र",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = "NVC Diary",
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "दैनिक कार्य डायरी, उजुरी स्थिति ट्र्याकिङ र कार्यभार विश्लेषण",
            style = MaterialTheme.typography.bodyMedium,
            color = NvcTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(16.dp))
          SyncBadge()

          Spacer(modifier = Modifier.height(28.dp))
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = NvcTheme.colors.inputSurface,
            border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CloudDone,
                contentDescription = null,
                tint = NvcTheme.colors.accentTeal,
                modifier = Modifier.size(22.dp),
              )
              Text(
                text = "तपाईंको सबै प्रविष्टि Firebase मा सुरक्षित र सिंक राख्न Google खाताबाट प्रवेश गर्नुहोस्।",
                style = MaterialTheme.typography.bodySmall,
                color = NvcTheme.colors.textSecondary,
              )
            }
          }

          Spacer(modifier = Modifier.height(22.dp))
          Button(
            onClick = {
              isLoading = true
              errorMessage = null
              onGoogleSignInClicked(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {
                  isLoading = false
                  onAuthSuccess()
                },
                onAuthError = { msg ->
                  isLoading = false
                  errorMessage = msg
                },
                onAuthCancelled = {
                  isLoading = false
                },
              )
            },
            enabled = !isLoading,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("google_sign_in_button"),
          ) {
            if (isLoading) {
              CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.5.dp,
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("प्रवेश हुँदैछ…", style = MaterialTheme.typography.labelLarge)
            } else {
              Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text("Google बाट प्रवेश गर्नुहोस्", style = MaterialTheme.typography.labelLarge)
            }
          }

          AnimatedVisibility(visible = errorMessage != null) {
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .padding(top = 14.dp),
              shape = RoundedCornerShape(12.dp),
              color = NvcTheme.colors.tintRose,
              border = BorderStroke(1.dp, NvcTheme.colors.accentRose.copy(alpha = 0.4f)),
            ) {
              Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.ErrorOutline,
                  contentDescription = null,
                  tint = NvcTheme.colors.accentRose,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = errorMessage.orEmpty(),
                  style = MaterialTheme.typography.bodySmall,
                  color = NvcTheme.colors.accentRose,
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoleSetupScreen(
  userEmail: String,
  initialRoleCode: String = "o",
  initialDivisionIndex: Int = 0,
  initialBranchIndex: Int = 0,
  initialOfficerName: String = "",
  isSaving: Boolean,
  onSubmit: (roleCode: String, divisionIndex: Int, branchIndex: Int, officerName: String) -> Unit,
  onSignOut: () -> Unit,
) {
  var selectedRoleCode by remember { mutableStateOf(initialRoleCode) }
  var selectedDivIdx by remember { mutableIntStateOf(initialDivisionIndex.coerceIn(0, NvcOrg.DIVISIONS.lastIndex)) }
  var selectedBranchIdx by remember {
    mutableIntStateOf(initialBranchIndex.coerceIn(0, NvcOrg.DIVISIONS[selectedDivIdx].branches.lastIndex))
  }
  var officerName by remember { mutableStateOf(initialOfficerName) }
  var nameError by remember { mutableStateOf<String?>(null) }

  var roleMenuOpen by remember { mutableStateOf(false) }
  var divMenuOpen by remember { mutableStateOf(false) }
  var branchMenuOpen by remember { mutableStateOf(false) }

  val currentDivision = NvcOrg.DIVISIONS.getOrElse(selectedDivIdx) { NvcOrg.DIVISIONS.first() }
  val currentBranch = currentDivision.branches.getOrElse(selectedBranchIdx) { currentDivision.branches.first() }
  val showDivision = selectedRoleCode in listOf("o", "b", "d")
  val showBranch = selectedRoleCode in listOf("o", "b")
  val showOfficerName = selectedRoleCode == "o"

  val fieldColors = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = NvcTheme.colors.inputSurface,
    unfocusedContainerColor = NvcTheme.colors.inputSurface,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = NvcTheme.colors.cardBorder,
  )

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Image(
      painter = painterResource(id = R.drawable.nvc_homepage),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      alpha = if (NvcTheme.colors.isDark) 0.12f else 0.16f,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            listOf(
              MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
              MaterialTheme.colorScheme.background.copy(alpha = 0.94f),
            )
          )
        )
    )

    Column(
      modifier = Modifier
        .fillMaxSize()
        .safeDrawingPadding()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      DarkerCard(
        modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
        containerColor = NvcTheme.colors.cardSurface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(26.dp),
        elevation = 3.dp,
        contentPadding = PaddingValues(24.dp),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth(),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            border = BorderStroke(1.dp, NvcTheme.colors.cardBorder),
          ) {
            Image(
              painter = painterResource(id = R.drawable.nvc_logo),
              contentDescription = "NVC Diary लोगो",
              contentScale = ContentScale.Fit,
              modifier = Modifier
                .size(68.dp)
                .padding(6.dp),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = "राष्ट्रिय सतर्कता केन्द्र",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
          )
          Text(
            text = "NVC Diary • पद र विवरण सेटअप",
            style = MaterialTheme.typography.bodyMedium,
            color = NvcTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
          )
          if (userEmail.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
              text = userEmail,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          Spacer(modifier = Modifier.height(22.dp))

          // Role Dropdown (पद)
          Text(
            text = "पद",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
          )
          ExposedDropdownMenuBox(
            expanded = roleMenuOpen,
            onExpandedChange = { roleMenuOpen = it },
          ) {
            OutlinedTextField(
              value = NvcOrg.roleLabel(selectedRoleCode),
              onValueChange = {},
              readOnly = true,
              trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = roleMenuOpen) },
              leadingIcon = {
                Icon(Icons.Rounded.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              },
              shape = RoundedCornerShape(14.dp),
              colors = fieldColors,
              modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("role_dropdown"),
            )
            ExposedDropdownMenu(
              expanded = roleMenuOpen,
              onDismissRequest = { roleMenuOpen = false },
            ) {
              NvcOrg.ROLES.forEach { role ->
                DropdownMenuItem(
                  text = { Text(role.label, style = MaterialTheme.typography.bodyLarge) },
                  onClick = {
                    selectedRoleCode = role.code
                    nameError = null
                    roleMenuOpen = false
                  },
                )
              }
            }
          }

          // Division Dropdown (महाशाखा)
          AnimatedVisibility(visible = showDivision) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
              Text(
                text = "महाशाखा",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 6.dp),
              )
              ExposedDropdownMenuBox(
                expanded = divMenuOpen,
                onExpandedChange = { divMenuOpen = it },
              ) {
                OutlinedTextField(
                  value = currentDivision.name,
                  onValueChange = {},
                  readOnly = true,
                  trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = divMenuOpen) },
                  shape = RoundedCornerShape(14.dp),
                  colors = fieldColors,
                  modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("division_dropdown"),
                )
                ExposedDropdownMenu(
                  expanded = divMenuOpen,
                  onDismissRequest = { divMenuOpen = false },
                ) {
                  NvcOrg.DIVISIONS.forEachIndexed { idx, div ->
                    DropdownMenuItem(
                      text = { Text(div.name, style = MaterialTheme.typography.bodyMedium) },
                      onClick = {
                        selectedDivIdx = idx
                        selectedBranchIdx = 0
                        divMenuOpen = false
                      },
                    )
                  }
                }
              }
            }
          }

          // Branch Dropdown (शाखा)
          AnimatedVisibility(visible = showBranch) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
              Text(
                text = "शाखा",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 6.dp),
              )
              ExposedDropdownMenuBox(
                expanded = branchMenuOpen,
                onExpandedChange = { branchMenuOpen = it },
              ) {
                OutlinedTextField(
                  value = currentBranch,
                  onValueChange = {},
                  readOnly = true,
                  trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = branchMenuOpen) },
                  shape = RoundedCornerShape(14.dp),
                  colors = fieldColors,
                  modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("branch_dropdown"),
                )
                ExposedDropdownMenu(
                  expanded = branchMenuOpen,
                  onDismissRequest = { branchMenuOpen = false },
                ) {
                  currentDivision.branches.forEachIndexed { idx, branch ->
                    DropdownMenuItem(
                      text = { Text(branch, style = MaterialTheme.typography.bodyMedium) },
                      onClick = {
                        selectedBranchIdx = idx
                        branchMenuOpen = false
                      },
                    )
                  }
                }
              }
            }
          }

          // Officer Name Input (अधिकृतको नाम) — Explicitly requested by user!
          AnimatedVisibility(visible = showOfficerName) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
              Text(
                text = "अधिकृतको नाम",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 6.dp),
              )
              OutlinedTextField(
                value = officerName,
                onValueChange = {
                  officerName = it
                  if (nameError != null) nameError = null
                },
                placeholder = { Text("आफ्नो पूरा नाम लेख्नुहोस्") },
                leadingIcon = {
                  Icon(Icons.Rounded.PersonOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                },
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("officer_name_input"),
              )
            }
          }

          Spacer(modifier = Modifier.height(22.dp))
          Button(
            onClick = {
              if (showOfficerName && officerName.trim().isEmpty()) {
                nameError = "कृपया अधिकृतको नाम लेख्नुहोस्।"
                return@Button
              }
              onSubmit(selectedRoleCode, selectedDivIdx, selectedBranchIdx, officerName.trim())
            },
            enabled = !isSaving,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("enter_app_button"),
          ) {
            if (isSaving) {
              CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
              )
              Spacer(modifier = Modifier.width(8.dp))
            } else {
              Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
              Spacer(modifier = Modifier.width(8.dp))
            }
            Text("प्रवेश गर्नुहोस्", style = MaterialTheme.typography.labelLarge)
          }

          Spacer(modifier = Modifier.height(8.dp))
          TextButton(
            onClick = onSignOut,
            modifier = Modifier.testTag("role_setup_sign_out_button"),
          ) {
            Text(
              text = "अर्को Google खाताबाट लगइन गर्नुहोस्",
              style = MaterialTheme.typography.bodySmall,
              color = NvcTheme.colors.textSecondary,
            )
          }
        }
      }
    }
  }
}
