package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.cloud.DeliveryOrder
import com.example.cloud.OrderStatus
import com.example.cloud.PaymentMethod
import com.example.data.RequestBagItemEntity
import com.example.model.DeliveryWindow
import com.example.model.ServiceCity
import com.example.model.TtsCatalog
import com.example.ui.BagSection
import com.example.ui.TtsUiState
import com.example.ui.components.DeliverySlaPill
import com.example.ui.components.OrderProgressStepper
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.dialPhone
import com.example.ui.components.elapsedMinutesLabel
import com.example.ui.components.formatTimestampShort
import com.example.ui.theme.ExpressContainer
import com.example.ui.theme.ExpressGreen
import com.example.ui.theme.ExpressOnContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import java.util.Locale

@Composable
fun BagScreen(
  uiState: TtsUiState,
  onSelectSection: (BagSection) -> Unit,
  onSelectCity: (ServiceCity) -> Unit,
  onSelectWindow: (DeliveryWindow) -> Unit,
  onIncrementItem: (String) -> Unit,
  onDecrementItem: (String) -> Unit,
  onRemoveItem: (String) -> Unit,
  onClearBag: () -> Unit,
  onPlaceOrder: (name: String, phone: String, address: String, notes: String, paymentMethod: PaymentMethod, codAmountSar: Double) -> Unit,
  onCancelOrder: (String) -> Unit,
  onBrowseCategories: () -> Unit,
  onOpenPortal: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  val suggestedTotalSar =
    remember(uiState.bagItems) {
      uiState.bagItems.sumOf { TtsCatalog.estimatedPriceFor(it.offeringId) * it.quantity }
    }

  var customerName by remember(uiState.currentUserDisplayName) {
    mutableStateOf(uiState.currentUserDisplayName)
  }
  var customerPhone by remember(uiState.userProfile?.phone) {
    mutableStateOf(uiState.userProfile?.phone.orEmpty())
  }
  var addressInput by remember(uiState.userProfile?.defaultAddress) {
    mutableStateOf(uiState.userProfile?.defaultAddress.orEmpty())
  }
  var notesInput by remember { mutableStateOf("") }
  var paymentMethod by remember { mutableStateOf(PaymentMethod.COD) }
  var codInput by remember(suggestedTotalSar) {
    mutableStateOf(if (suggestedTotalSar > 0) String.format(Locale.US, "%.0f", suggestedTotalSar) else "")
  }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(color = NavyPrimary, shadowElevation = 2.dp) {
      Column {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = stringResource(R.string.bag_title),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = "${uiState.totalBagCount} in bag • ${uiState.customerOrders.size} orders • ${uiState.selectedCity.displayName}",
              style = MaterialTheme.typography.labelMedium,
              color = NavySoft,
            )
          }
          if (uiState.bagSection == BagSection.CART && uiState.bagItems.isNotEmpty()) {
            TextButton(
              onClick = onClearBag,
              modifier = Modifier.testTag("clear_bag_button"),
            ) {
              Text("Clear", color = Color.White, fontWeight = FontWeight.Bold)
            }
          }
        }

        val tabIndex = if (uiState.bagSection == BagSection.CART) 0 else 1
        TabRow(
          selectedTabIndex = tabIndex,
          containerColor = NavyPrimary,
          contentColor = Color.White,
          indicator = { tabPositions ->
            TabRowDefaults.SecondaryIndicator(
              modifier = Modifier.tabIndicatorOffset(tabPositions[tabIndex]),
              color = Color.White,
            )
          },
        ) {
          Tab(
            selected = tabIndex == 0,
            onClick = { onSelectSection(BagSection.CART) },
            modifier = Modifier.testTag("bag_tab_cart"),
            text = {
              Text(
                text = "Bag & Checkout (${uiState.totalBagCount})",
                fontWeight = if (tabIndex == 0) FontWeight.Bold else FontWeight.Medium,
              )
            },
          )
          Tab(
            selected = tabIndex == 1,
            onClick = { onSelectSection(BagSection.ORDERS) },
            modifier = Modifier.testTag("bag_tab_orders"),
            text = {
              Text(
                text = "My Orders (${uiState.customerOrders.size})",
                fontWeight = if (tabIndex == 1) FontWeight.Bold else FontWeight.Medium,
              )
            },
          )
        }
      }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      if (uiState.bagSection == BagSection.CART) {
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (uiState.bagItems.isEmpty()) {
            item {
              Surface(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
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
                    imageVector = Icons.Outlined.ShoppingBag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp),
                  )
                  Text(
                    text = stringResource(R.string.bag_empty_title),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center,
                  )
                  Text(
                    text = stringResource(R.string.bag_empty_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                  Spacer(Modifier.height(4.dp))
                  Button(
                    onClick = onBrowseCategories,
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White,
                      ),
                    modifier = Modifier.testTag("empty_bag_browse_button"),
                  ) {
                    Text("Browse Categories", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          } else {
            items(uiState.bagItems, key = { it.offeringId }) { item ->
              BagItemCard(
                item = item,
                onIncrement = { onIncrementItem(item.offeringId) },
                onDecrement = { onDecrementItem(item.offeringId) },
                onRemove = { onRemoveItem(item.offeringId) },
              )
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
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    Icons.Filled.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                  Text("Delivery Area & Speed", style = MaterialTheme.typography.titleSmall)
                }
                Row(
                  modifier = Modifier.horizontalScroll(rememberScrollState()),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  ServiceCity.entries.forEach { city ->
                    val selected = city == uiState.selectedCity
                    FilterChip(
                      selected = selected,
                      onClick = { onSelectCity(city) },
                      label = {
                        Text(
                          "${city.displayName} (${if (city.isSameDay) "4–5h" else "Later"})"
                        )
                      },
                      modifier = Modifier.testTag("bag_city_${city.name.lowercase()}"),
                      colors =
                        FilterChipDefaults.filterChipColors(
                          selectedContainerColor = NavyPrimary,
                          selectedLabelColor = Color.White,
                        ),
                    )
                  }
                }

                Surface(
                  color =
                    if (uiState.selectedCity.isSameDay) ExpressContainer else NavySoft,
                  shape = MaterialTheme.shapes.small,
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Text(
                    text =
                      if (uiState.selectedCity.isSameDay) {
                        "Same-Day Delivery (${uiState.selectedCity.displayName}): Arrives at your home within 4–5 hours of placing the order."
                      } else {
                        "${uiState.selectedCity.displayName}: Scheduled for delivery later. Same-day 4–5 hr delivery applies to Dammam, Dhahran, Khobar & Saihat."
                      },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color =
                      if (uiState.selectedCity.isSameDay) ExpressOnContainer else NavyPrimary,
                    modifier = Modifier.padding(10.dp),
                  )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    Icons.Filled.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
                  )
                  Text("Preferred Time Window", style = MaterialTheme.typography.titleSmall)
                }

                DeliveryWindow.entries.forEach { window ->
                  val selected = window == uiState.preferredWindow
                  Surface(
                    modifier =
                      Modifier.fillMaxWidth()
                        .testTag("bag_window_${window.name.lowercase()}")
                        .border(
                          1.dp,
                          if (selected) NavyPrimary else MaterialTheme.colorScheme.outlineVariant,
                          MaterialTheme.shapes.small,
                        )
                        .clickable { onSelectWindow(window) },
                    shape = MaterialTheme.shapes.small,
                    color =
                      if (selected) NavySoft
                      else MaterialTheme.colorScheme.surfaceContainerLow,
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column {
                        Text(
                          text = window.label,
                          style = MaterialTheme.typography.titleSmall,
                          color = if (selected) NavyPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                          text = window.hours,
                          style = MaterialTheme.typography.bodySmall,
                          color =
                            if (selected) NavyPrimary.copy(alpha = 0.8f)
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                      if (selected) {
                        Icon(
                          Icons.Filled.CheckCircle,
                          contentDescription = "Selected window",
                          tint = NavyPrimary,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          if (uiState.bagItems.isNotEmpty()) {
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
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text(
                    text = "Doorstep Delivery Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                  )
                  OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it.take(80) },
                    label = { Text("Recipient Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("checkout_name_input"),
                  )
                  OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.take(25) },
                    label = { Text("Mobile Number (+966...)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input"),
                  )
                  OutlinedTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it.take(300) },
                    label = { Text("District, Street & Villa/Building No.") },
                    modifier = Modifier.fillMaxWidth().testTag("checkout_address_input"),
                  )
                  OutlinedTextField(
                    value = notesInput,
                    onValueChange = { notesInput = it.take(300) },
                    label = { Text("Gift Card Message / Delivery Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("checkout_notes_input"),
                  )

                  Text("Payment Method", style = MaterialTheme.typography.titleSmall)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PaymentMethod.entries.forEach { method ->
                      FilterChip(
                        selected = paymentMethod == method,
                        onClick = { paymentMethod = method },
                        label = { Text(method.label) },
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
                    label = { Text("Estimated / Agreed Total (SAR, 0 if Free Quote)") },
                    leadingIcon = { Icon(Icons.Filled.Payments, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("checkout_cod_input"),
                  )

                  Button(
                    onClick = {
                      val amount = codInput.toDoubleOrNull() ?: 0.0
                      onPlaceOrder(
                        customerName,
                        customerPhone,
                        addressInput,
                        notesInput,
                        paymentMethod,
                        amount,
                      )
                    },
                    enabled = !uiState.isSubmittingOrder,
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = ExpressGreen,
                        contentColor = Color.White,
                      ),
                    modifier =
                      Modifier.fillMaxWidth().height(52.dp).testTag("place_order_button"),
                  ) {
                    if (uiState.isSubmittingOrder) {
                      CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                      )
                      Spacer(Modifier.width(8.dp))
                      Text("Placing Order...", fontWeight = FontWeight.Bold)
                    } else {
                      Icon(
                        Icons.Filled.LocalShipping,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(Modifier.width(8.dp))
                      Text(
                        text =
                          if (uiState.selectedCity.isSameDay) "Place Order • 4–5 Hr Delivery"
                          else "Place Scheduled Order",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }
                }
              }
            }
          }

          item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedButton(
                onClick = onOpenPortal,
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bag_checkout_portal_button"),
              ) {
                Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Also Browse ttsksa.com Storefront", fontWeight = FontWeight.SemiBold)
              }

              if (uiState.bagItems.isNotEmpty()) {
                OutlinedButton(
                  onClick = {
                    val lines =
                      uiState.bagItems.joinToString("\n") {
                        "- ${it.title} ×${it.quantity} (${it.rateLabel})"
                      }
                    val body =
                      "TTS KSA Order Request\n" +
                        "City: ${uiState.selectedCity.displayName}\n" +
                        "Window: ${uiState.preferredWindow.label} (${uiState.preferredWindow.hours})\n" +
                        "Items:\n$lines\n\nBook at ${TtsCatalog.WEBSITE_URL}"
                    val intent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, body)
                      }
                    context.startActivity(Intent.createChooser(intent, "Share Service Bag"))
                  },
                  modifier = Modifier.fillMaxWidth().testTag("bag_share_summary_button"),
                ) {
                  Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(8.dp))
                  Text("Share Request Summary")
                }
              }
            }
          }
        }
      } else {
        // My Orders Tracking List
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (uiState.customerOrders.isEmpty()) {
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
                    imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                    contentDescription = null,
                    tint = NavyPrimary,
                    modifier = Modifier.size(48.dp),
                  )
                  Text("No orders placed yet", style = MaterialTheme.typography.titleLarge)
                  Text(
                    text = "Add Birthday Gifts, Baby Hampers, Flooring or Home Care to your bag and place an order for live 4–5 hour delivery tracking.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                  )
                  Button(
                    onClick = { onSelectSection(BagSection.CART) },
                    colors =
                      ButtonDefaults.buttonColors(
                        containerColor = NavyPrimary,
                        contentColor = Color.White,
                      ),
                  ) {
                    Text("Go to Order Bag", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          } else {
            items(uiState.customerOrders, key = { it.id }) { order ->
              CustomerOrderCard(
                order = order,
                onCallDriver = { phone -> dialPhone(context, phone) },
                onCancelOrder = { onCancelOrder(order.id) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CustomerOrderCard(
  order: DeliveryOrder,
  onCallDriver: (String) -> Unit,
  onCancelOrder: () -> Unit,
) {
  val status = order.statusEnum()
  val city = order.cityEnum()

  Card(
    modifier =
      Modifier.fillMaxWidth()
        .testTag("customer_order_${order.id}")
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
            text = order.orderCode,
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
            text = "${city.displayName} • ${order.paymentEnum().label}",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = NavyPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      OrderProgressStepper(status = status)

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      order.items.forEach { item ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "• ${item.title} ×${item.quantity}",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = item.rateLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Text(
        text = "Address: ${order.address}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      if (order.codAmountSar > 0) {
        Text(
          text =
            "Amount: SAR ${String.format(Locale.US, "%.0f", order.codAmountSar)}" +
              if (order.codCollected) " (Collected)" else " (${order.paymentEnum().label})",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = if (order.codCollected) ExpressGreen else NavyPrimary,
        )
      }

      if (order.assignedDriverId.isNotBlank()) {
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = MaterialTheme.shapes.small,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "Delivery Man: ${order.assignedDriverName.ifBlank { "Assigned Driver" }}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              if (order.driverNote.isNotBlank()) {
                Text(
                  text = "Update: ${order.driverNote}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            if (order.assignedDriverPhone.isNotBlank()) {
              OutlinedButton(onClick = { onCallDriver(order.assignedDriverPhone) }) {
                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Call Driver")
              }
            }
          }
        }
      }

      if (status == OrderStatus.PENDING) {
        OutlinedButton(
          onClick = onCancelOrder,
          modifier = Modifier.fillMaxWidth().testTag("cancel_order_${order.id}"),
        ) {
          Text("Cancel Pending Order", color = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

@Composable
private fun BagItemCard(
  item: RequestBagItemEntity,
  onIncrement: () -> Unit,
  onDecrement: () -> Unit,
  onRemove: () -> Unit,
) {
  Card(
    modifier =
      Modifier.fillMaxWidth()
        .testTag("bag_item_${item.offeringId}")
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
          text = item.categoryTitle.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = item.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = item.rateLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.secondary,
          fontWeight = FontWeight.Bold,
        )
      }

      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onDecrement,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("bag_dec_${item.offeringId}"),
        ) {
          Icon(Icons.Filled.Remove, contentDescription = "Decrease quantity")
        }
        Text(
          text = "${item.quantity}",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
        IconButton(
          onClick = onIncrement,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("bag_inc_${item.offeringId}"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = "Increase quantity")
        }
        IconButton(
          onClick = onRemove,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("bag_del_${item.offeringId}"),
        ) {
          Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove item")
        }
      }
    }
  }
}
