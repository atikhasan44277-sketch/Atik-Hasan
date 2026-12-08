package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.cloud.DeliveryOrder
import com.example.cloud.KsaLicenseType
import com.example.cloud.OrderStatus
import com.example.cloud.PaymentMethod
import com.example.ui.TtsUiState
import com.example.ui.components.DeliverySlaPill
import com.example.ui.components.KsaComplianceBadge
import com.example.ui.components.KsaDriverDossierForm
import com.example.ui.components.OrderProgressStepper
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.QuickContactActionsRow
import com.example.ui.components.elapsedMinutesLabel
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.ErrorLight
import com.example.ui.theme.ExpressContainer
import com.example.ui.theme.ExpressGreen
import com.example.ui.theme.ExpressOnContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import java.util.Locale

@Composable
fun DeliveryDriverScreen(
  uiState: TtsUiState,
  onAdvanceOrder: (orderId: String, nextStatus: OrderStatus, codCollected: Boolean, note: String) -> Unit,
  onSaveCompliance: (
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedTab by remember { mutableIntStateOf(0) }
  var editingOrder by remember { mutableStateOf<DeliveryOrder?>(null) }

  val activeOrders =
    remember(uiState.driverOrders) {
      uiState.driverOrders.filter { !it.statusEnum().isTerminal }
    }
  val completedOrders =
    remember(uiState.driverOrders) {
      uiState.driverOrders.filter { it.statusEnum().isTerminal }
    }
  val codCollectedSar =
    remember(uiState.driverOrders) {
      uiState.driverOrders.filter { it.codCollected }.sumOf { it.codAmountSar }
    }

  val displayed = if (selectedTab == 0) activeOrders else completedOrders

  Column(modifier = modifier.fillMaxSize()) {
    Surface(color = NavyPrimary, shadowElevation = 2.dp) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column {
              Text(
                text = "TTS Delivery Man",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
              )
              Text(
                text =
                  uiState.userProfile?.vehicleInfo?.takeIf { it.isNotBlank() }
                    ?: "Eastern Province Express Dispatch",
                style = MaterialTheme.typography.labelMedium,
                color = NavySoft,
              )
            }
            KsaComplianceBadge(compliance = uiState.myCompliance)
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            DriverStatChip(
              label = "Queue",
              value = "${activeOrders.size}",
              modifier = Modifier.weight(1f),
            )
            DriverStatChip(
              label = "Delivered",
              value = "${completedOrders.count { it.statusEnum() == OrderStatus.DELIVERED }}",
              modifier = Modifier.weight(1f),
            )
            DriverStatChip(
              label = "COD Held",
              value = "SAR ${String.format(Locale.US, "%.0f", codCollectedSar)}",
              modifier = Modifier.weight(1f),
            )
          }
        }

        TabRow(
          selectedTabIndex = selectedTab,
          containerColor = NavyPrimary,
          contentColor = Color.White,
          indicator = { positions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(positions[selectedTab]),
              color = Color.White,
            )
          },
        ) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            modifier = Modifier.testTag("driver_tab_active"),
            text = { Text("Active (${activeOrders.size})", maxLines = 1) },
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            modifier = Modifier.testTag("driver_tab_history"),
            text = { Text("Done (${completedOrders.size})", maxLines = 1) },
          )
          Tab(
            selected = selectedTab == 2,
            onClick = { selectedTab = 2 },
            modifier = Modifier.testTag("driver_tab_compliance"),
            text = { Text("KSA Docs", maxLines = 1) },
          )
        }
      }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      if (selectedTab == 2) {
        Column(
          modifier =
            Modifier.fillMaxSize()
              .widthIn(max = 780.dp)
              .verticalScroll(rememberScrollState())
              .padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          KsaDriverDossierForm(
            existing = uiState.myCompliance,
            isAdminMode = false,
            onSaveAsDriver = onSaveCompliance,
          )
        }
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 780.dp),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          val comp = uiState.myCompliance
          if (comp == null || !comp.isLegallyClearedForDispatch()) {
            item(key = "ksa_driver_notice") {
              val urgent = comp == null || comp.hasExpiredDocument()
              Surface(
                color = if (urgent) Color(0xFFFFDAD6) else NavySoft,
                shape = MaterialTheme.shapes.small,
                modifier =
                  Modifier.fillMaxWidth()
                    .clickable { selectedTab = 2 }
                    .testTag("driver_ksa_alert_banner"),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.Badge,
                    contentDescription = null,
                    tint = if (urgent) ErrorLight else NavyPrimary,
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text =
                        when {
                          comp == null -> "Action Required: Upload Saudi License & Iqama"
                          comp.hasExpiredDocument() -> "KSA Document Expired — Renew Immediately"
                          else -> "KSA Verification: ${comp.verificationEnum().label}"
                        },
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = if (urgent) ErrorLight else NavyPrimary,
                    )
                    Text(
                      text = "Saudi Law requires valid License No., Iqama photo & active expiry dates. Tap to open KSA Docs.",
                      style = MaterialTheme.typography.bodySmall,
                      color = if (urgent) ErrorLight else NavyPrimary.copy(alpha = 0.85f),
                    )
                  }
                }
              }
            }
          }

          if (displayed.isEmpty()) {
            item {
              Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 18.dp),
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border =
                  androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                  ),
              ) {
                Column(
                  modifier = Modifier.padding(28.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    imageVector = Icons.Outlined.Inbox,
                    contentDescription = null,
                    tint = NavyPrimary,
                    modifier = Modifier.size(48.dp),
                  )
                  Text(
                    text =
                      if (selectedTab == 0) "No active deliveries assigned"
                      else "No completed deliveries yet",
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                  )
                  Text(
                    text =
                      "When the Admin assigns an order in Dammam, Dhahran, Khobar, Saihat or Other Areas to you, it appears here immediately.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                }
              }
            }
          } else {
            items(displayed, key = { it.id }) { order ->
              DriverOrderCard(
                order = order,
                onOpenDispatchAction = { editingOrder = order },
                onQuickAdvance = { nextStatus ->
                  onAdvanceOrder(
                    order.id,
                    nextStatus,
                    order.codCollected || (nextStatus == OrderStatus.DELIVERED && order.paymentEnum() == PaymentMethod.COD),
                    order.driverNote,
                  )
                },
                context = context,
              )
            }
          }
        }
      }
    }
  }

  editingOrder?.let { order ->
    DriverUpdateDialog(
      order = order,
      onDismiss = { editingOrder = null },
      onConfirm = { nextStatus, codCollected, note ->
        onAdvanceOrder(order.id, nextStatus, codCollected, note)
        editingOrder = null
      },
    )
  }
}

@Composable
private fun DriverStatChip(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0x24FFFFFF),
    shape = RoundedCornerShape(10.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = NavySoft)
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
    }
  }
}

@Composable
private fun DriverOrderCard(
  order: DeliveryOrder,
  onOpenDispatchAction: () -> Unit,
  onQuickAdvance: (OrderStatus) -> Unit,
  context: android.content.Context,
) {
  val status = order.statusEnum()
  val city = order.cityEnum()
  val nextStep: Pair<OrderStatus, String>? =
    when (status) {
      OrderStatus.ASSIGNED -> OrderStatus.PICKED_UP to "Mark Picked Up"
      OrderStatus.PICKED_UP -> OrderStatus.OUT_FOR_DELIVERY to "Start Out for Delivery"
      OrderStatus.OUT_FOR_DELIVERY -> OrderStatus.DELIVERED to "Complete Delivery"
      else -> null
    }

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .testTag("driver_order_${order.id}")
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "${order.orderCode} • ${order.customerName}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "${formatTimestampShort(order.createdAt)} • ${elapsedMinutesLabel(order.createdAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        OrderStatusPill(status = status)
      }

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        DeliverySlaPill(city = city)
        Surface(color = NavySoft, shape = RoundedCornerShape(8.dp)) {
          Text(
            text = "${city.displayName} • ${order.windowEnum().label}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = NavyPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      OrderProgressStepper(status = status)

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(12.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "Drop Address: ${order.address}",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = "Phone: ${order.customerPhone}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (order.notes.isNotBlank()) {
            Text(
              text = "Customer Note: ${order.notes}",
              style = MaterialTheme.typography.bodySmall,
              color = NavyPrimary,
            )
          }
        }
      }

      order.items.forEach { item ->
        Text(
          text = "• ${item.title} ×${item.quantity}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }

      Surface(
        color = if (order.codCollected) ExpressContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              Icons.Filled.Payments,
              contentDescription = null,
              tint = if (order.codCollected) ExpressOnContainer else NavyPrimary,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = "${order.paymentEnum().label}: SAR ${String.format(Locale.US, "%.0f", order.codAmountSar)}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (order.codCollected) ExpressOnContainer else MaterialTheme.colorScheme.onSurface,
            )
          }
          if (order.codCollected) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(
                Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = ExpressOnContainer,
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(4.dp))
              Text(
                text = "Collected",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = ExpressOnContainer,
              )
            }
          }
        }
      }

      QuickContactActionsRow(
        phone = order.customerPhone,
        address = order.address,
        city = city,
        context = context,
      )

      if (!status.isTerminal) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedButton(
            onClick = onOpenDispatchAction,
            modifier = Modifier.weight(1f).height(48.dp),
          ) {
            Text("Add Note / COD")
          }
          if (nextStep != null) {
            Button(
              onClick = { onQuickAdvance(nextStep.first) },
              colors =
                ButtonDefaults.buttonColors(
                  containerColor =
                    if (nextStep.first == OrderStatus.DELIVERED) ExpressGreen else NavyPrimary,
                  contentColor = Color.White,
                ),
              modifier =
                Modifier.weight(1.3f).height(48.dp).testTag("driver_advance_${order.id}"),
            ) {
              Icon(Icons.Filled.LocalShipping, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(6.dp))
              Text(nextStep.second, fontWeight = FontWeight.Bold, maxLines = 1)
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DriverUpdateDialog(
  order: DeliveryOrder,
  onDismiss: () -> Unit,
  onConfirm: (nextStatus: OrderStatus, codCollected: Boolean, note: String) -> Unit,
) {
  val current = order.statusEnum()
  val allowedStatuses =
    remember(current) {
      when (current) {
        OrderStatus.ASSIGNED -> listOf(OrderStatus.ASSIGNED, OrderStatus.PICKED_UP, OrderStatus.OUT_FOR_DELIVERY)
        OrderStatus.PICKED_UP -> listOf(OrderStatus.PICKED_UP, OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED)
        OrderStatus.OUT_FOR_DELIVERY -> listOf(OrderStatus.OUT_FOR_DELIVERY, OrderStatus.DELIVERED)
        else -> listOf(current)
      }
    }

  var chosenStatus by remember(order.id) { mutableStateOf(current) }
  var codCollected by remember(order.id) { mutableStateOf(order.codCollected) }
  var note by remember(order.id) { mutableStateOf(order.driverNote) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Update ${order.orderCode}") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Delivery Step", style = MaterialTheme.typography.labelLarge)
        allowedStatuses.forEach { st ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Checkbox(
              checked = chosenStatus == st,
              onCheckedChange = { chosenStatus = st },
            )
            Text(st.label, style = MaterialTheme.typography.bodyMedium)
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Checkbox(
            checked = codCollected,
            onCheckedChange = { codCollected = it },
          )
          Text(
            text = "COD Cash Collected (SAR ${String.format(Locale.US, "%.0f", order.codAmountSar)})",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
          )
        }

        OutlinedTextField(
          value = note,
          onValueChange = { note = it.take(300) },
          label = { Text("Delivery Proof / Note") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(chosenStatus, codCollected, note) },
        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
      ) {
        Text("Save Update")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}
