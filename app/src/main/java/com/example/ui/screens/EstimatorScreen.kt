package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.FlooringEstimateEntity
import com.example.model.FlooringMaterial
import com.example.model.TtsCatalog
import com.example.ui.TtsUiState
import java.util.Locale

@Composable
fun EstimatorScreen(
  uiState: TtsUiState,
  onRoomNameChange: (String) -> Unit,
  onSelectMaterial: (FlooringMaterial) -> Unit,
  onLengthChange: (String) -> Unit,
  onWidthChange: (String) -> Unit,
  onApplyPreset: (String, String, String) -> Unit,
  onWastePercentChange: (Int) -> Unit,
  onTogglePrep: (Boolean) -> Unit,
  onSaveEstimate: () -> Unit,
  onDeleteEstimate: (Long) -> Unit,
  onRequestSurvey: () -> Unit,
  onBookOnline: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val draft = uiState.estimatorDraft

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text = stringResource(R.string.section_estimator_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Plan room measurements in ${uiState.selectedCity.displayName} before booking your free in-home TTS KSA inspection.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        Text(
          text = "1. Select Flooring Material",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Spacer(Modifier.height(8.dp))
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FlooringMaterial.entries.forEach { material ->
            val selected = draft.material == material
            MaterialSwatchCard(
              material = material,
              selected = selected,
              onClick = { onSelectMaterial(material) },
            )
          }
        }
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.medium,
          colors =
            CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
            ),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = "2. Room Dimensions",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AssistChip(
                onClick = { onApplyPreset("Bedroom", "4.0", "4.0") },
                label = { Text("Bedroom 4×4m") },
                modifier = Modifier.testTag("preset_bedroom"),
              )
              AssistChip(
                onClick = { onApplyPreset("Living Room", "6.0", "4.5") },
                label = { Text("Living 6×4.5m") },
                modifier = Modifier.testTag("preset_living"),
              )
              AssistChip(
                onClick = { onApplyPreset("Majlis", "8.0", "5.0") },
                label = { Text("Majlis 8×5m") },
                modifier = Modifier.testTag("preset_majlis"),
              )
            }

            OutlinedTextField(
              value = draft.roomName,
              onValueChange = onRoomNameChange,
              label = { Text("Room Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("room_name_input"),
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              OutlinedTextField(
                value = draft.lengthInput,
                onValueChange = onLengthChange,
                label = { Text("Length (m)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_length_input"),
              )
              OutlinedTextField(
                value = draft.widthInput,
                onValueChange = onWidthChange,
                label = { Text("Width (m)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f).testTag("room_width_input"),
              )
            }

            Text(
              text = "Cutting & Waste Allowance",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              listOf(5, 10, 15).forEach { pct ->
                FilterChip(
                  selected = draft.wastePercent == pct,
                  onClick = { onWastePercentChange(pct) },
                  label = { Text("+$pct%") },
                  modifier = Modifier.testTag("waste_chip_$pct"),
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Subfloor Prep & Clean Transitions",
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.Medium,
                )
                Text(
                  text = "Includes leveling check, trim & cleanup (+20 SAR/m²)",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = draft.includePrepAndTrim,
                onCheckedChange = onTogglePrep,
                modifier = Modifier.testTag("prep_trim_switch"),
              )
            }
          }
        }
      }

      item {
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors = listOf(com.example.ui.theme.NavyPrimary, com.example.ui.theme.NavyRoyal)
                  )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${draft.roomName.ifBlank { "Room" }} • ${draft.material.title}",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
              )
              Text(
                text = uiState.selectedCity.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = com.example.ui.theme.NavySoft,
              )
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              EstimateMetric("Net Area", String.format(Locale.US, "%.1f m²", draft.netAreaSqm))
              EstimateMetric("With Waste", String.format(Locale.US, "%.1f m²", draft.totalAreaSqm))
              EstimateMetric("Est. Boxes", "${draft.estimatedBoxes}")
            }

            Surface(
              color = Color(0x24FFFFFF),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  text = "Indicative Supply & Install Range",
                  style = MaterialTheme.typography.labelMedium,
                  color = com.example.ui.theme.NavySoft,
                )
                Text(
                  text = "SAR ${draft.minTotalSar} – ${draft.maxTotalSar}",
                  style = MaterialTheme.typography.headlineSmall,
                  color = Color.White,
                )
                Text(
                  text = "Final price confirmed after free in-home laser measurement.",
                  style = MaterialTheme.typography.bodySmall,
                  color = com.example.ui.theme.NavySoft,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onSaveEstimate,
                modifier = Modifier.weight(1f).testTag("save_estimate_button"),
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = com.example.ui.theme.NavyPrimary,
                  ),
              ) {
                Icon(
                  Icons.Filled.BookmarkAdd,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.action_save_estimate))
              }

              OutlinedButton(
                onClick = {
                  val quoteText =
                    "TTS KSA Flooring Estimate (${uiState.selectedCity.displayName})\n" +
                      "Room: ${draft.roomName}\n" +
                      "Material: ${draft.material.title}\n" +
                      "Dimensions: ${draft.lengthInput}m × ${draft.widthInput}m (+${draft.wastePercent}% waste = ${String.format(Locale.US, "%.1f", draft.totalAreaSqm)} m²)\n" +
                      "Boxes: ~${draft.estimatedBoxes}\n" +
                      "Estimated Range: SAR ${draft.minTotalSar} – ${draft.maxTotalSar}\n" +
                      "Book free in-home measurement at ${TtsCatalog.WEBSITE_URL}"
                  val intent =
                    Intent(Intent.ACTION_SEND).apply {
                      type = "text/plain"
                      putExtra(Intent.EXTRA_TEXT, quoteText)
                    }
                  context.startActivity(Intent.createChooser(intent, "Share Flooring Estimate"))
                },
                modifier = Modifier.testTag("share_current_quote_button"),
                colors =
                  ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0x1FFFFFFF),
                    contentColor = Color.White,
                  ),
              ) {
                Icon(Icons.Filled.Share, contentDescription = "Share quote")
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = onRequestSurvey,
                modifier = Modifier.weight(1f).testTag("estimator_request_survey_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
              ) {
                Icon(Icons.Filled.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Book Free Visit", maxLines = 1)
              }
              OutlinedButton(
                onClick = onBookOnline,
                modifier = Modifier.weight(1f).testTag("estimator_book_online_button"),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
              ) {
                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.action_book_online), maxLines = 1)
              }
            }
          }
        }
      }

      item {
        Text(
          text = stringResource(R.string.section_saved_quotes),
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      if (uiState.savedEstimates.isEmpty()) {
        item {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
          ) {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Outlined.Straighten,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(34.dp),
              )
              Text(
                text = stringResource(R.string.empty_quotes_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.empty_quotes_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else {
        items(uiState.savedEstimates, key = { it.id }) { item ->
          SavedEstimateCard(
            estimate = item,
            onShare = {
              val shareText =
                "TTS KSA Saved Estimate (${item.cityName}): ${item.roomName} — ${item.materialName}, " +
                  "${String.format(Locale.US, "%.1f", item.totalAreaSqm)} m² (~${item.estimatedBoxes} boxes), " +
                  "SAR ${item.minTotalSar}–${item.maxTotalSar}. Book at ${TtsCatalog.WEBSITE_URL}"
              val intent =
                Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, shareText)
                }
              context.startActivity(Intent.createChooser(intent, "Share Estimate"))
            },
            onDelete = { onDeleteEstimate(item.id) },
          )
        }
      }
    }
  }
}

@Composable
private fun MaterialSwatchCard(
  material: FlooringMaterial,
  selected: Boolean,
  onClick: () -> Unit,
) {
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
  val container =
    if (selected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
    } else {
      MaterialTheme.colorScheme.surfaceContainerLowest
    }

  Surface(
    modifier =
      Modifier.width(196.dp)
        .testTag("material_card_${material.name.lowercase()}")
        .border(if (selected) 2.dp else 1.dp, borderColor, MaterialTheme.shapes.medium)
        .clickable(onClick = onClick),
    shape = MaterialTheme.shapes.medium,
    color = container,
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = material.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        if (selected) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Selected",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Text(
        text = "SAR ${material.priceMinSarPerSqm}–${material.priceMaxSarPerSqm} / m²",
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = material.subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
      )
    }
  }
}

@Composable
private fun EstimateMetric(label: String, value: String) {
  Column {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = Color(0xFFCDEEE8),
    )
    Text(
      text = value,
      style = MaterialTheme.typography.titleLarge,
      color = Color.White,
    )
  }
}

@Composable
private fun SavedEstimateCard(
  estimate: FlooringEstimateEntity,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth().testTag("saved_estimate_${estimate.id}"),
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = "${estimate.roomName} • ${estimate.materialName}",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "${estimate.cityName} • ${String.format(Locale.US, "%.1f", estimate.totalAreaSqm)} m² (${estimate.estimatedBoxes} boxes)",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Est. SAR ${estimate.minTotalSar} – ${estimate.maxTotalSar}",
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      IconButton(
        onClick = onShare,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("share_saved_${estimate.id}"),
      ) {
        Icon(Icons.Filled.Share, contentDescription = "Share saved estimate")
      }
      IconButton(
        onClick = onDelete,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("delete_saved_${estimate.id}"),
      ) {
        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete saved estimate")
      }
    }
  }
}
