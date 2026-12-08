package com.example.ui.screens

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AssignmentInd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.cloud.DeliveryOrder
import com.example.cloud.DriverCompliance
import com.example.cloud.KsaLicenseType
import com.example.cloud.KsaVerificationStatus
import com.example.cloud.OrderStatus
import com.example.cloud.UserProfile
import com.example.cloud.UserRole
import com.example.model.ServiceCity
import com.example.ui.TtsUiState
import com.example.ui.components.DeliverySlaPill
import com.example.ui.components.KsaComplianceBadge
import com.example.ui.components.KsaDriverDossierForm
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.QuickContactActionsRow
import com.example.ui.components.elapsedMinutesLabel
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.ExpressContainer
import com.example.ui.theme.ExpressGreen
import com.example.ui.theme.ExpressOnContainer
import com.example.ui.theme.NavyBright
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import java.util.Locale

private enum class AdminSection(val title: String) {
  DISPATCH("Orders & Dispatch"),
  TEAM("Delivery Team"),
  SLA("SLA & COD"),
}

private enum class AdminOrderFilter(val label: String) {
  ALL("All"),
  PENDING("Pending"),
  ACTIVE("Active"),
  DELIVERED("Delivered"),
  CANCELLED("Cancelled"),
}

@Composable
fun AdminPanelScreen(
  uiState: TtsUiState,
  onAssignDriver: (orderId: String, driver: UserProfile?, currentStatus: OrderStatus) -> Unit,
  onAdminUpdateOrder: (orderId: String, status: OrderStatus, codAmountSar: Double, codCollected: Boolean, driverNote: String) -> Unit,
  onAdminUpdateUserRole: (targetUid: String, role: UserRole, active: Boolean, vehicleInfo: String) -> Unit,
  onAdminSaveCompliance: (
    targetDriverUid: String,
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
    verificationStatus: KsaVerificationStatus,
    adminNote: String,
  ) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedSection by remember { mutableIntStateOf(0) }
  var orderSearch by remember { mutableStateOf("") }
  var orderFilter by remember { mutableStateOf(AdminOrderFilter.ALL) }
  var userSearch by remember { mutableStateOf("") }

  var assignDialogOrder by remember { mutableStateOf<DeliveryOrder?>(null) }
  var editDialogOrder by remember { mutableStateOf<DeliveryOrder?>(null) }
  var editUserDialogTarget by remember { mutableStateOf<UserProfile?>(null) }
  var ksaDialogTarget by remember { mutableStateOf<UserProfile?>(null) }

  val complianceByDriverUid =
    remember(uiState.adminCompliances) {
      uiState.adminCompliances.associateBy { it.driverId }
    }

  val activeDrivers =
    remember(uiState.adminUsers) {
      uiState.adminUsers.filter {
        it.active && (it.roleEnum() == UserRole.DRIVER || it.roleEnum() == UserRole.ADMIN)
      }
    }

  val pendingCount = remember(uiState.adminOrders) { uiState.adminOrders.count { it.statusEnum() == OrderStatus.PENDING } }
  val activeCount = remember(uiState.adminOrders) {
    uiState.adminOrders.count {
      it.statusEnum() in setOf(OrderStatus.ASSIGNED, OrderStatus.PICKED_UP, OrderStatus.OUT_FOR_DELIVERY)
    }
  }
  val deliveredCount = remember(uiState.adminOrders) { uiState.adminOrders.count { it.statusEnum() == OrderStatus.DELIVERED } }
  val codCollectedSar = remember(uiState.adminOrders) { uiState.adminOrders.filter { it.codCollected }.sumOf { it.codAmountSar } }
  val codPendingSar = remember(uiState.adminOrders) {
    uiState.adminOrders.filter { !it.codCollected && it.statusEnum() != OrderStatus.CANCELLED }.sumOf { it.codAmountSar }
  }

  val filteredOrders =
    remember(uiState.adminOrders, orderFilter, orderSearch) {
      val q = orderSearch.trim()
      uiState.adminOrders.filter { order ->
        val matchesFilter =
          when (orderFilter) {
            AdminOrderFilter.ALL -> true
            AdminOrderFilter.PENDING -> order.statusEnum() == OrderStatus.PENDING
            AdminOrderFilter.ACTIVE ->
              order.statusEnum() in setOf(OrderStatus.ASSIGNED, OrderStatus.PICKED_UP, OrderStatus.OUT_FOR_DELIVERY)
            AdminOrderFilter.DELIVERED -> order.statusEnum() == OrderStatus.DELIVERED
            AdminOrderFilter.CANCELLED -> order.statusEnum() == OrderStatus.CANCELLED
          }
        val matchesSearch =
          q.isEmpty() ||
            order.orderCode.contains(q, ignoreCase = true) ||
            order.customerName.contains(q, ignoreCase = true) ||
            order.customerPhone.contains(q, ignoreCase = true) ||
            order.cityEnum().displayName.contains(q, ignoreCase = true) ||
            order.assignedDriverName.contains(q, ignoreCase = true)
        matchesFilter && matchesSearch
      }
    }

  val filteredUsers =
    remember(uiState.adminUsers, userSearch) {
      val q = userSearch.trim()
      uiState.adminUsers.filter { u ->
        q.isEmpty() ||
          u.displayName.contains(q, ignoreCase = true) ||
          u.email.contains(q, ignoreCase = true) ||
          u.phone.contains(q, ignoreCase = true)
      }
    }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(color = NavyPrimary, shadowElevation = 2.dp) {
      Column(modifier = Modifier.fillMaxWidth()) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = Color.White)
              Column {
                Text(
                  text = "TTS Admin Dispatch Console",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text = "${uiState.adminOrders.size} total orders • ${activeDrivers.size} active drivers",
                  style = MaterialTheme.typography.labelMedium,
                  color = NavySoft,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            AdminKpiChip("Pending", "$pendingCount", Modifier.weight(1f))
            AdminKpiChip("In Transit", "$activeCount", Modifier.weight(1f))
            AdminKpiChip("Delivered", "$deliveredCount", Modifier.weight(1f))
            AdminKpiChip("COD", "SAR ${String.format(Locale.US, "%.0f", codCollectedSar)}", Modifier.weight(1f))
          }
        }

        TabRow(
          selectedTabIndex = selectedSection,
          containerColor = NavyPrimary,
          contentColor = Color.White,
          indicator = { positions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(positions[selectedSection]),
              color = Color.White,
            )
          },
        ) {
          AdminSection.entries.forEachIndexed { idx, sec ->
            Tab(
              selected = selectedSection == idx,
              onClick = { selectedSection = idx },
              modifier = Modifier.testTag("admin_tab_${sec.name.lowercase()}"),
              text = { Text(sec.title, maxLines = 1) },
            )
          }
        }
      }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      when (AdminSection.entries[selectedSection]) {
        AdminSection.DISPATCH -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              OutlinedTextField(
                value = orderSearch,
                onValueChange = { orderSearch = it },
                placeholder = { Text("Search order code, customer, city or driver...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                trailingIcon =
                  if (orderSearch.isNotEmpty()) {
                    {
                      IconButton(onClick = { orderSearch = "" }) {
                        Icon(Icons.Filled.Close, contentDescription = "Clear")
                      }
                    }
                  } else null,
                singleLine = true,
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("admin_order_search"),
              )
            }

            item {
              Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                AdminOrderFilter.entries.forEach { f ->
                  FilterChip(
                    selected = orderFilter == f,
                    onClick = { orderFilter = f },
                    label = { Text(f.label) },
                    colors =
                      FilterChipDefaults.filterChipColors(
                        selectedContainerColor = NavyPrimary,
                        selectedLabelColor = Color.White,
                      ),
                  )
                }
              }
            }

            if (filteredOrders.isEmpty()) {
              item {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = MaterialTheme.shapes.medium,
                  color = MaterialTheme.colorScheme.surfaceContainerLowest,
                ) {
                  Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Text("No matching orders", style = MaterialTheme.typography.titleMedium)
                    Text(
                      text = "New customer orders from TTS shop & www.ttsksa.com appear here in real time.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            } else {
              items(filteredOrders, key = { it.id }) { order ->
                AdminOrderCard(
                  order = order,
                  onAssignDriverClick = { assignDialogOrder = order },
                  onEditOrderClick = { editDialogOrder = order },
                  context = context,
                )
              }
            }
          }
        }

        AdminSection.TEAM -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Surface(
                color = NavySoft,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(
                  modifier = Modifier.padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = "How to Add a Delivery Man",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NavyPrimary,
                  )
                  Text(
                    text = "Ask your driver to sign in with their Google account in the TTS app. Their account appears below immediately so you can tap Edit Role -> Delivery Man.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NavyPrimary.copy(alpha = 0.85f),
                  )
                }
              }
            }

            item {
              OutlinedTextField(
                value = userSearch,
                onValueChange = { userSearch = it },
                placeholder = { Text("Search team or customer by name or email...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                colors =
                  OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                  ),
                modifier = Modifier.fillMaxWidth().testTag("admin_user_search"),
              )
            }

            items(filteredUsers, key = { it.uid }) { user ->
              val activeLoad =
                uiState.adminOrders.count {
                  it.assignedDriverId == user.uid && !it.statusEnum().isTerminal
                }
              AdminUserCard(
                user = user,
                compliance = complianceByDriverUid[user.uid],
                activeOrdersCount = activeLoad,
                onManageRole = { editUserDialogTarget = user },
                onReviewKsa = { ksaDialogTarget = user },
              )
            }
          }
        }

        AdminSection.SLA -> {
          LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 820.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                  ),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = "4–5 Hour Same-Day Express Coverage",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  ServiceCity.entries.forEach { city ->
                    val count = uiState.adminOrders.count { it.cityEnum() == city }
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column {
                        Text(
                          text = "${city.displayName} (${city.arabicName})",
                          style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                          text = city.deliveryEta,
                          style = MaterialTheme.typography.bodySmall,
                          color = if (city.isSameDay) ExpressGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      Surface(
                        color = if (city.isSameDay) ExpressContainer else NavySoft,
                        shape = RoundedCornerShape(8.dp),
                      ) {
                        Text(
                          text = "$count orders",
                          style = MaterialTheme.typography.labelMedium,
                          fontWeight = FontWeight.Bold,
                          color = if (city.isSameDay) ExpressOnContainer else NavyPrimary,
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                      }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                  }
                }
              }
            }

            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors =
                  CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                  ),
              ) {
                Column(
                  modifier = Modifier.padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = "COD Financial Reconciliation",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text("Total COD Collected by Drivers")
                    Text(
                      text = "SAR ${String.format(Locale.US, "%.0f", codCollectedSar)}",
                      fontWeight = FontWeight.Bold,
                      color = ExpressGreen,
                    )
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text("Outstanding COD (Active/Pending)")
                    Text(
                      text = "SAR ${String.format(Locale.US, "%.0f", codPendingSar)}",
                      fontWeight = FontWeight.Bold,
                      color = NavyPrimary,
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

  assignDialogOrder?.let { order ->
    AssignDriverDialog(
      order = order,
      drivers = activeDrivers,
      orders = uiState.adminOrders,
      complianceByDriverUid = complianceByDriverUid,
      onDismiss = { assignDialogOrder = null },
      onSelectDriver = { driver ->
        onAssignDriver(order.id, driver, order.statusEnum())
        assignDialogOrder = null
      },
    )
  }

  editDialogOrder?.let { order ->
    AdminEditOrderDialog(
      order = order,
      onDismiss = { editDialogOrder = null },
      onConfirm = { status, codSar, collected, note ->
        onAdminUpdateOrder(order.id, status, codSar, collected, note)
        editDialogOrder = null
      },
    )
  }

  editUserDialogTarget?.let { user ->
    AdminEditUserDialog(
      user = user,
      onDismiss = { editUserDialogTarget = null },
      onConfirm = { role, active, vehicle ->
        onAdminUpdateUserRole(user.uid, role, active, vehicle)
        editUserDialogTarget = null
      },
    )
  }

  ksaDialogTarget?.let { user ->
    AlertDialog(
      onDismissRequest = { ksaDialogTarget = null },
      title = { Text("KSA Law Compliance • ${user.displayName}") },
      text = {
        Column(
          modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
        ) {
          KsaDriverDossierForm(
            existing = complianceByDriverUid[user.uid],
            isAdminMode = true,
            onSaveAsAdmin = { iqama, iqamaExp, license, licenseType, licenseExp, photo, status, note ->
              onAdminSaveCompliance(
                user.uid,
                iqama,
                iqamaExp,
                license,
                licenseType,
                licenseExp,
                photo,
                status,
                note,
              )
              ksaDialogTarget = null
            },
          )
        }
      },
      confirmButton = {},
      dismissButton = {
        TextButton(onClick = { ksaDialogTarget = null }) { Text("Close") }
      },
    )
  }
}

@Composable
private fun AdminKpiChip(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color(0x24FFFFFF),
    shape = RoundedCornerShape(10.dp),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = NavySoft)
      Text(
        text = value,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun AdminOrderCard(
  order: DeliveryOrder,
  onAssignDriverClick: () -> Unit,
  onEditOrderClick: () -> Unit,
  context: android.content.Context,
) {
  val status = order.statusEnum()
  val city = order.cityEnum()

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .testTag("admin_order_${order.id}")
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
            text = "${formatTimestampShort(order.createdAt)} (${elapsedMinutesLabel(order.createdAt)})",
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
            text = "${city.displayName} • ${order.itemCount} items",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = NavyPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      Text(
        text = "Address: ${order.address}\nPhone: ${order.customerPhone}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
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
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              Icons.Filled.LocalShipping,
              contentDescription = null,
              tint = if (order.assignedDriverId.isNotBlank()) NavyBright else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text =
                if (order.assignedDriverId.isNotBlank()) "Driver: ${order.assignedDriverName}"
                else "Unassigned • Needs Delivery Man",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
          }
          Text(
            text = "SAR ${String.format(Locale.US, "%.0f", order.codAmountSar)}",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (order.codCollected) ExpressGreen else NavyPrimary,
          )
        }
      }

      QuickContactActionsRow(
        phone = order.customerPhone,
        address = order.address,
        city = city,
        context = context,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Button(
          onClick = onAssignDriverClick,
          colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
          modifier = Modifier.weight(1f).height(46.dp).testTag("admin_assign_${order.id}"),
        ) {
          Icon(Icons.Filled.AssignmentInd, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (order.assignedDriverId.isBlank()) "Assign Driver" else "Reassign")
        }
        OutlinedButton(
          onClick = onEditOrderClick,
          modifier = Modifier.weight(1f).height(46.dp).testTag("admin_edit_${order.id}"),
        ) {
          Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(6.dp))
          Text("Status / COD")
        }
      }
    }
  }
}

@Composable
private fun AdminUserCard(
  user: UserProfile,
  compliance: DriverCompliance?,
  activeOrdersCount: Int,
  onManageRole: () -> Unit,
  onReviewKsa: () -> Unit,
) {
  val role = user.roleEnum()
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          imageVector =
            when (role) {
              UserRole.ADMIN -> Icons.Filled.AdminPanelSettings
              UserRole.DRIVER -> Icons.Filled.LocalShipping
              UserRole.CUSTOMER -> Icons.Filled.Person
            },
          contentDescription = null,
          tint = if (role == UserRole.DRIVER) ExpressGreen else NavyPrimary,
          modifier = Modifier.size(28.dp),
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(user.displayName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
          Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
              color =
                when (role) {
                  UserRole.ADMIN -> NavyPrimary
                  UserRole.DRIVER -> ExpressContainer
                  UserRole.CUSTOMER -> NavySoft
                },
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "${role.label} • ${if (user.active) "Active" else "Paused"}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color =
                  when (role) {
                    UserRole.ADMIN -> Color.White
                    UserRole.DRIVER -> ExpressOnContainer
                    UserRole.CUSTOMER -> NavyPrimary
                  },
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
            if (activeOrdersCount > 0) {
              Text(
                text = "$activeOrdersCount active drops",
                style = MaterialTheme.typography.labelSmall,
                color = NavyBright,
              )
            }
          }
          if (user.vehicleInfo.isNotBlank()) {
            Text(user.vehicleInfo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }

      if (role == UserRole.DRIVER || role == UserRole.ADMIN || compliance != null) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          KsaComplianceBadge(compliance = compliance)
          if (compliance != null) {
            Text(
              text = "Iqama exp: ${compliance.iqamaExpiryIso} • Lic exp: ${compliance.licenseExpiryIso}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onManageRole,
          modifier = Modifier.weight(1f),
        ) {
          Text("Edit Role")
        }
        if (role == UserRole.DRIVER || role == UserRole.ADMIN || compliance != null) {
          Button(
            onClick = onReviewKsa,
            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
            modifier = Modifier.weight(1f).testTag("admin_ksa_${user.uid}"),
          ) {
            Text("KSA License / Iqama", maxLines = 1)
          }
        }
      }
    }
  }
}

@Composable
private fun AssignDriverDialog(
  order: DeliveryOrder,
  drivers: List<UserProfile>,
  orders: List<DeliveryOrder>,
  complianceByDriverUid: Map<String, DriverCompliance>,
  onDismiss: () -> Unit,
  onSelectDriver: (UserProfile?) -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Assign Driver • ${order.orderCode}") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 340.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        if (drivers.isEmpty()) {
          Text("No active Delivery Man accounts found. Promote a user in the Delivery Team tab first.")
        } else {
          drivers.forEach { driver ->
            val load = orders.count { it.assignedDriverId == driver.uid && !it.statusEnum().isTerminal }
            val comp = complianceByDriverUid[driver.uid]
            Surface(
              modifier =
                Modifier.fillMaxWidth()
                  .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.small)
                  .clickable { onSelectDriver(driver) },
              shape = MaterialTheme.shapes.small,
              color =
                if (driver.uid == order.assignedDriverId) NavySoft
                else MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${driver.displayName} (${driver.roleEnum().label})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                  )
                  KsaComplianceBadge(compliance = comp)
                }
                Text(
                  text = "${driver.vehicleInfo.ifBlank { "TTS Fleet" }} • $load active drops",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      if (order.assignedDriverId.isNotBlank()) {
        TextButton(onClick = { onSelectDriver(null) }) { Text("Unassign Driver") }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close") }
    },
  )
}

@Composable
private fun AdminEditOrderDialog(
  order: DeliveryOrder,
  onDismiss: () -> Unit,
  onConfirm: (status: OrderStatus, codAmountSar: Double, codCollected: Boolean, note: String) -> Unit,
) {
  var status by remember(order.id) { mutableStateOf(order.statusEnum()) }
  var codInput by remember(order.id) {
    mutableStateOf(String.format(Locale.US, "%.0f", order.codAmountSar))
  }
  var codCollected by remember(order.id) { mutableStateOf(order.codCollected) }
  var note by remember(order.id) { mutableStateOf(order.driverNote) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Manage ${order.orderCode}") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text("Order Status", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          OrderStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = NavyPrimary,
                  selectedLabelColor = Color.White,
                ),
            )
          }
        }
        OutlinedTextField(
          value = codInput,
          onValueChange = { raw ->
            var dotSeen = false
            codInput =
              buildString {
                for (ch in raw) {
                  if (ch.isDigit()) append(ch)
                  else if (ch == '.' && !dotSeen) {
                    append(ch)
                    dotSeen = true
                  }
                }
              }.take(8)
          },
          label = { Text("Order / COD Amount (SAR)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          modifier = Modifier.fillMaxWidth(),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Checkbox(checked = codCollected, onCheckedChange = { codCollected = it })
          Text("COD Collected", style = MaterialTheme.typography.bodyMedium)
        }
        OutlinedTextField(
          value = note,
          onValueChange = { note = it.take(300) },
          label = { Text("Dispatch / Delivery Note") },
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(status, codInput.toDoubleOrNull() ?: 0.0, codCollected, note) },
        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
      ) {
        Text("Save")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun AdminEditUserDialog(
  user: UserProfile,
  onDismiss: () -> Unit,
  onConfirm: (role: UserRole, active: Boolean, vehicleInfo: String) -> Unit,
) {
  var role by remember(user.uid) { mutableStateOf(user.roleEnum()) }
  var active by remember(user.uid) { mutableStateOf(user.active) }
  var vehicle by remember(user.uid) { mutableStateOf(user.vehicleInfo) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Manage ${user.displayName}") },
    text = {
      Column(
        modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(user.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Assigned Role", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          UserRole.entries.forEach { r ->
            FilterChip(
              selected = role == r,
              onClick = { role = r },
              label = { Text(r.label) },
              colors =
                FilterChipDefaults.filterChipColors(
                  selectedContainerColor = NavyPrimary,
                  selectedLabelColor = Color.White,
                ),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Account Active", style = MaterialTheme.typography.bodyMedium)
          Switch(checked = active, onCheckedChange = { active = it })
        }
        OutlinedTextField(
          value = vehicle,
          onValueChange = { vehicle = it.take(100) },
          label = { Text("Vehicle & Delivery Zone") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(role, active, vehicle) },
        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
      ) {
        Text("Apply Role")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}
