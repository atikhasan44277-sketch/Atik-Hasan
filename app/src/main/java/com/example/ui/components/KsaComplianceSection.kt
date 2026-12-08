package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cloud.DriverCompliance
import com.example.cloud.KsaComplianceUtils
import com.example.cloud.KsaExpiryHealth
import com.example.cloud.KsaLicenseType
import com.example.cloud.KsaVerificationStatus
import com.example.ui.theme.ErrorLight
import com.example.ui.theme.ExpressContainer
import com.example.ui.theme.ExpressGreen
import com.example.ui.theme.ExpressOnContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import kotlinx.coroutines.launch

@Composable
fun KsaComplianceBadge(
  compliance: DriverCompliance?,
  modifier: Modifier = Modifier,
) {
  val (label, bg, fg) =
    when {
      compliance == null ->
        Triple("KSA Docs Missing", Color(0xFFFFDAD6), ErrorLight)
      compliance.hasExpiredDocument() ->
        Triple("KSA Doc EXPIRED", Color(0xFFFFDAD6), ErrorLight)
      compliance.verificationEnum() == KsaVerificationStatus.ACTION_REQUIRED ->
        Triple("KSA Action Required", Color(0xFFFFDAD6), ErrorLight)
      compliance.verificationEnum() == KsaVerificationStatus.PENDING_REVIEW ->
        Triple("KSA Pending Review", NavySoft, NavyPrimary)
      compliance.hasExpiringSoonDocument() ->
        Triple("KSA Renew Soon", NavySoft, NavyPrimary)
      else ->
        Triple("KSA Verified Valid", ExpressContainer, ExpressOnContainer)
    }

  Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = modifier) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

private enum class ActiveDatePickerTarget {
  NONE,
  IQAMA_EXPIRY,
  LICENSE_EXPIRY,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KsaDriverDossierForm(
  existing: DriverCompliance?,
  isAdminMode: Boolean,
  onSaveAsDriver: (
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
  ) -> Unit = { _, _, _, _, _, _ -> },
  onSaveAsAdmin: (
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
    verificationStatus: KsaVerificationStatus,
    adminNote: String,
  ) -> Unit = { _, _, _, _, _, _, _, _ -> },
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var iqamaNumber by remember(existing?.driverId, existing?.iqamaNumber) {
    mutableStateOf(existing?.iqamaNumber.orEmpty())
  }
  var iqamaExpiryIso by remember(existing?.driverId, existing?.iqamaExpiryIso) {
    mutableStateOf(existing?.iqamaExpiryIso.orEmpty())
  }
  var licenseNumber by remember(existing?.driverId, existing?.licenseNumber) {
    mutableStateOf(existing?.licenseNumber.orEmpty())
  }
  var licenseType by remember(existing?.driverId, existing?.licenseType) {
    mutableStateOf(existing?.licenseTypeEnum() ?: KsaLicenseType.PUBLIC_TRANSPORT)
  }
  var licenseExpiryIso by remember(existing?.driverId, existing?.licenseExpiryIso) {
    mutableStateOf(existing?.licenseExpiryIso.orEmpty())
  }
  var iqamaPhotoBase64 by remember(existing?.driverId, existing?.iqamaPhotoBase64) {
    mutableStateOf(existing?.iqamaPhotoBase64.orEmpty())
  }
  var verificationStatus by remember(existing?.driverId, existing?.verificationStatus) {
    mutableStateOf(existing?.verificationEnum() ?: KsaVerificationStatus.APPROVED)
  }
  var adminNote by remember(existing?.driverId, existing?.adminNote) {
    mutableStateOf(existing?.adminNote.orEmpty())
  }

  var isEncodingPhoto by remember { mutableStateOf(false) }
  var validationError by remember { mutableStateOf<String?>(null) }
  var activeDateTarget by remember { mutableStateOf(ActiveDatePickerTarget.NONE) }

  val decodedPreview =
    remember(iqamaPhotoBase64) { KsaComplianceUtils.decodeBase64ToImageBitmap(iqamaPhotoBase64) }

  val iqamaHealth = remember(iqamaExpiryIso) { KsaComplianceUtils.evaluateExpiryIso(iqamaExpiryIso) }
  val licenseHealth = remember(licenseExpiryIso) { KsaComplianceUtils.evaluateExpiryIso(licenseExpiryIso) }

  // Compliant Android Photo Picker (zero storage permission required)
  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri ->
        if (uri != null) {
          isEncodingPhoto = true
          validationError = null
          scope.launch {
            val encoded = KsaComplianceUtils.encodePhotoUriToBase64(context, uri)
            isEncodingPhoto = false
            if (encoded != null) {
              iqamaPhotoBase64 = encoded
            } else {
              validationError = "Could not process selected photo. Please choose a clear JPEG/PNG image."
            }
          }
        }
      },
    )

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Surface(
      color = NavySoft,
      shape = MaterialTheme.shapes.small,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Icon(
          imageVector = Icons.Filled.Gavel,
          contentDescription = null,
          tint = NavyPrimary,
          modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
          Text(
            text = "Saudi Arabian Law • KSA Transport & Residency Compliance",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = NavyPrimary,
          )
          Text(
            text = "نظام الإقامة والمرور السعودي: Drivers must carry a valid 10-digit Iqama (2xxxxxxxxx) or Saudi National ID (1xxxxxxxxx), valid KSA Driving License, and current expiry dates.",
            style = MaterialTheme.typography.bodySmall,
            color = NavyPrimary.copy(alpha = 0.88f),
          )
        }
      }
    }

    if (existing != null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Verification Status", style = MaterialTheme.typography.labelLarge)
        KsaComplianceBadge(compliance = existing)
      }
      if (existing.adminNote.isNotBlank() && !isAdminMode) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = "Admin Note: ${existing.adminNote}",
            style = MaterialTheme.typography.bodySmall,
            color = NavyPrimary,
            modifier = Modifier.padding(10.dp),
          )
        }
      }
    }

    OutlinedTextField(
      value = iqamaNumber,
      onValueChange = { raw -> iqamaNumber = raw.filter { it.isDigit() }.take(10) },
      label = { Text("Iqama / Saudi ID Number (10 digits)") },
      placeholder = { Text("2xxxxxxxxx or 1xxxxxxxxx") },
      leadingIcon = { Icon(Icons.Filled.Badge, contentDescription = null) },
      supportingText = { Text(KsaComplianceUtils.idKindLabel(iqamaNumber)) },
      isError = iqamaNumber.isNotEmpty() && !KsaComplianceUtils.isValidSaudiIdOrIqama(iqamaNumber),
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.fillMaxWidth().testTag("ksa_iqama_input"),
    )

    OutlinedTextField(
      value = iqamaExpiryIso,
      onValueChange = { raw ->
        iqamaExpiryIso = raw.filter { it.isDigit() || it == '-' }.take(10)
      },
      label = { Text("Iqama Expiry Date (YYYY-MM-DD)") },
      placeholder = { Text("e.g. 2027-08-15") },
      trailingIcon = {
        IconButton(
          onClick = { activeDateTarget = ActiveDatePickerTarget.IQAMA_EXPIRY },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("pick_iqama_expiry_date"),
        ) {
          Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick Iqama Expiry Date")
        }
      },
      supportingText = {
        ExpiryStatusInline(check = iqamaHealth)
      },
      isError = iqamaHealth.health == KsaExpiryHealth.EXPIRED,
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.fillMaxWidth().testTag("ksa_iqama_expiry_input"),
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    OutlinedTextField(
      value = licenseNumber,
      onValueChange = { raw -> licenseNumber = raw.filter { it.isDigit() }.take(12) },
      label = { Text("Saudi Driving License Number (رقم الرخصة)") },
      placeholder = { Text("10-digit KSA license number") },
      leadingIcon = { Icon(Icons.Filled.DirectionsCar, contentDescription = null) },
      isError = licenseNumber.isNotEmpty() && !KsaComplianceUtils.isValidSaudiLicenseNumber(licenseNumber),
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.fillMaxWidth().testTag("ksa_license_input"),
    )

    Text("Saudi License Classification (نوع الرخصة)", style = MaterialTheme.typography.labelLarge)
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      KsaLicenseType.entries.forEach { type ->
        FilterChip(
          selected = licenseType == type,
          onClick = { licenseType = type },
          label = { Text("${type.label} (${type.arabicLabel})") },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = NavyPrimary,
              selectedLabelColor = Color.White,
            ),
        )
      }
    }

    OutlinedTextField(
      value = licenseExpiryIso,
      onValueChange = { raw ->
        licenseExpiryIso = raw.filter { it.isDigit() || it == '-' }.take(10)
      },
      label = { Text("Driving License Expiry Date (YYYY-MM-DD)") },
      placeholder = { Text("e.g. 2028-05-01") },
      trailingIcon = {
        IconButton(
          onClick = { activeDateTarget = ActiveDatePickerTarget.LICENSE_EXPIRY },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("pick_license_expiry_date"),
        ) {
          Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick License Expiry Date")
        }
      },
      supportingText = {
        ExpiryStatusInline(check = licenseHealth)
      },
      isError = licenseHealth.health == KsaExpiryHealth.EXPIRED,
      singleLine = true,
      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
      modifier = Modifier.fillMaxWidth().testTag("ksa_license_expiry_input"),
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Text("Iqama Photo (صورة الإقامة)", style = MaterialTheme.typography.labelLarge)

    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(170.dp)
          .clip(MaterialTheme.shapes.medium)
          .background(MaterialTheme.colorScheme.surfaceContainerLow)
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
      contentAlignment = Alignment.Center,
    ) {
      if (isEncodingPhoto) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CircularProgressIndicator(color = NavyPrimary, modifier = Modifier.size(28.dp))
          Text("Optimizing Iqama Photo...", style = MaterialTheme.typography.bodySmall)
        }
      } else if (decodedPreview != null) {
        Image(
          bitmap = decodedPreview,
          contentDescription = "Driver Iqama Photo Preview",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize().padding(6.dp),
        )
      } else {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.padding(16.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.PhotoCamera,
            contentDescription = null,
            tint = NavyPrimary,
            modifier = Modifier.size(34.dp),
          )
          Text(
            text = "No Iqama photo uploaded yet",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Tap below to select a clear photo of the driver's valid Saudi Iqama",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    OutlinedButton(
      onClick = {
        photoPickerLauncher.launch(
          PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
      },
      enabled = !isEncodingPhoto,
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("pick_iqama_photo_button"),
    ) {
      Icon(Icons.Filled.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(8.dp))
      Text(
        text = if (iqamaPhotoBase64.length >= 32) "Replace Iqama Photo" else "Select Iqama Photo",
        fontWeight = FontWeight.Bold,
      )
    }

    if (isAdminMode) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
      Text("Admin Compliance Decision", style = MaterialTheme.typography.labelLarge)
      Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        KsaVerificationStatus.entries.forEach { st ->
          FilterChip(
            selected = verificationStatus == st,
            onClick = { verificationStatus = st },
            label = { Text(st.label) },
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor =
                  if (st == KsaVerificationStatus.APPROVED) ExpressGreen else NavyPrimary,
                selectedLabelColor = Color.White,
              ),
          )
        }
      }

      OutlinedTextField(
        value = adminNote,
        onValueChange = { adminNote = it.take(250) },
        label = { Text("Admin Verification / Renewal Note") },
        modifier = Modifier.fillMaxWidth().testTag("ksa_admin_note_input"),
      )
    }

    if (validationError != null) {
      Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = validationError!!,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.padding(10.dp),
        )
      }
    }

    Button(
      onClick = {
        when {
          !KsaComplianceUtils.isValidSaudiIdOrIqama(iqamaNumber) ->
            validationError = "Saudi Iqama / National ID must be 10 digits starting with 1 or 2."
          iqamaHealth.health == KsaExpiryHealth.MISSING ->
            validationError = "Enter a valid Iqama expiry date in YYYY-MM-DD format."
          !KsaComplianceUtils.isValidSaudiLicenseNumber(licenseNumber) ->
            validationError = "Saudi Driving License number must be 8 to 12 digits."
          licenseHealth.health == KsaExpiryHealth.MISSING ->
            validationError = "Enter a valid Driving License expiry date in YYYY-MM-DD format."
          iqamaPhotoBase64.length < 32 ->
            validationError = "Please select and upload the Iqama photo."
          else -> {
            validationError = null
            if (isAdminMode) {
              onSaveAsAdmin(
                iqamaNumber.trim(),
                iqamaExpiryIso.trim(),
                licenseNumber.trim(),
                licenseType,
                licenseExpiryIso.trim(),
                iqamaPhotoBase64,
                verificationStatus,
                adminNote.trim(),
              )
            } else {
              onSaveAsDriver(
                iqamaNumber.trim(),
                iqamaExpiryIso.trim(),
                licenseNumber.trim(),
                licenseType,
                licenseExpiryIso.trim(),
                iqamaPhotoBase64,
              )
            }
          }
        }
      },
      enabled = !isEncodingPhoto,
      colors = ButtonDefaults.buttonColors(containerColor = ExpressGreen, contentColor = Color.White),
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_ksa_compliance_button"),
    ) {
      Text(
        text = if (isAdminMode) "Save KSA Compliance Decision" else "Submit KSA Documents",
        fontWeight = FontWeight.Bold,
      )
    }
  }

  if (activeDateTarget != ActiveDatePickerTarget.NONE) {
    val datePickerState = rememberDatePickerState()
    DatePickerDialog(
      onDismissRequest = { activeDateTarget = ActiveDatePickerTarget.NONE },
      confirmButton = {
        TextButton(
          onClick = {
            datePickerState.selectedDateMillis?.let { millis ->
              val formatted = KsaComplianceUtils.millisToIsoDate(millis)
              when (activeDateTarget) {
                ActiveDatePickerTarget.IQAMA_EXPIRY -> iqamaExpiryIso = formatted
                ActiveDatePickerTarget.LICENSE_EXPIRY -> licenseExpiryIso = formatted
                ActiveDatePickerTarget.NONE -> Unit
              }
            }
            activeDateTarget = ActiveDatePickerTarget.NONE
          }
        ) {
          Text("Apply")
        }
      },
      dismissButton = {
        TextButton(onClick = { activeDateTarget = ActiveDatePickerTarget.NONE }) {
          Text("Cancel")
        }
      },
    ) {
      DatePicker(state = datePickerState)
    }
  }
}

@Composable
private fun ExpiryStatusInline(check: com.example.cloud.KsaDateCheckResult) {
  val color =
    when (check.health) {
      KsaExpiryHealth.VALID -> ExpressGreen
      KsaExpiryHealth.EXPIRING_SOON -> NavyPrimary
      KsaExpiryHealth.EXPIRED -> ErrorLight
      KsaExpiryHealth.MISSING -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val icon =
    when (check.health) {
      KsaExpiryHealth.VALID -> Icons.Filled.CheckCircle
      KsaExpiryHealth.EXPIRING_SOON -> Icons.Filled.Warning
      KsaExpiryHealth.EXPIRED -> Icons.Filled.ErrorOutline
      KsaExpiryHealth.MISSING -> null
    }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    if (icon != null) {
      Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
    }
    Text(text = check.statusText, color = color, style = MaterialTheme.typography.labelSmall)
  }
}
