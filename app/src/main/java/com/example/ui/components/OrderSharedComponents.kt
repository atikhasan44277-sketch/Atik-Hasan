package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.cloud.OrderStatus
import com.example.cloud.UserProfile
import com.example.cloud.UserRole
import com.example.model.ServiceCity
import com.example.ui.theme.ErrorLight
import com.example.ui.theme.ExpressContainer
import com.example.ui.theme.ExpressGreen
import com.example.ui.theme.ExpressOnContainer
import com.example.ui.theme.NavyBright
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

fun dialPhone(context: Context, phone: String) {
  val sanitized = phone.trim().filter { it.isDigit() || it == '+' }
  if (sanitized.isEmpty()) return
  val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
  runCatching { context.startActivity(intent) }
}

fun openMapsForAddress(context: Context, address: String, city: ServiceCity) {
  val query = Uri.encode("${address.trim()}, ${city.displayName}, Saudi Arabia")
  val geoIntent = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))
  runCatching { context.startActivity(geoIntent) }
}

fun formatTimestampShort(ts: Timestamp?): String {
  if (ts == null) return "Just now"
  val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
  return sdf.format(ts.toDate())
}

fun elapsedMinutesLabel(ts: Timestamp?): String {
  if (ts == null) return "New order"
  val diffMin = ((System.currentTimeMillis() - ts.toDate().time) / 60000L).coerceAtLeast(0L)
  return when {
    diffMin < 1 -> "Just placed"
    diffMin < 60 -> "${diffMin}m ago"
    else -> "${diffMin / 60}h ${diffMin % 60}m ago"
  }
}

@Composable
fun OrderStatusPill(status: OrderStatus) {
  val (bg, fg) =
    when (status) {
      OrderStatus.PENDING -> NavySoft to NavyPrimary
      OrderStatus.ASSIGNED -> Color(0xFFDCE7FF) to NavyBright
      OrderStatus.PICKED_UP -> Color(0xFFD5EDFA) to NavyPrimary
      OrderStatus.OUT_FOR_DELIVERY -> ExpressContainer to ExpressOnContainer
      OrderStatus.DELIVERED -> ExpressGreen to Color.White
      OrderStatus.CANCELLED -> Color(0xFFFFDAD6) to ErrorLight
    }

  Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
    Text(
      text = status.label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun DeliverySlaPill(city: ServiceCity) {
  val bg = if (city.isSameDay) ExpressContainer else NavySoft
  val fg = if (city.isSameDay) ExpressOnContainer else NavyPrimary
  Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
    Row(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Schedule,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(12.dp),
      )
      Text(
        text = if (city.isSameDay) "4–5 Hr Same-Day" else "Scheduled Later",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = fg,
      )
    }
  }
}

@Composable
fun OrderProgressStepper(status: OrderStatus) {
  val steps =
    listOf(
      "Placed" to 0,
      "Assigned" to 1,
      "Picked Up" to 2,
      "On Way" to 3,
      "Delivered" to 4,
    )
  if (status == OrderStatus.CANCELLED) {
    Surface(
      color = MaterialTheme.colorScheme.errorContainer,
      shape = RoundedCornerShape(8.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Text(
        text = "Order Cancelled",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onErrorContainer,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      )
    }
    return
  }

  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    steps.forEach { (label, idx) ->
      val reached = status.stepIndex >= idx
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier =
            Modifier.size(18.dp)
              .clip(CircleShape)
              .background(if (reached) ExpressGreen else MaterialTheme.colorScheme.outlineVariant),
          contentAlignment = Alignment.Center,
        ) {
          if (reached) {
            Icon(
              imageVector = Icons.Filled.CheckCircle,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        Spacer(Modifier.height(3.dp))
        Text(
          text = label,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
          color =
            if (reached) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
fun QuickContactActionsRow(
  phone: String,
  address: String,
  city: ServiceCity,
  context: Context,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    OutlinedButton(
      onClick = { dialPhone(context, phone) },
      enabled = phone.isNotBlank(),
      modifier = Modifier.weight(1f),
    ) {
      Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Call", maxLines = 1)
    }
    OutlinedButton(
      onClick = { openMapsForAddress(context, address, city) },
      enabled = address.isNotBlank(),
      modifier = Modifier.weight(1f),
    ) {
      Icon(Icons.Filled.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
      Spacer(Modifier.width(6.dp))
      Text("Maps", maxLines = 1)
    }
  }
}

@Composable
fun AccountProfileSheet(
  displayName: String,
  email: String,
  role: UserRole,
  profile: UserProfile?,
  fallbackCity: ServiceCity,
  onSaveProfile: (name: String, phone: String, city: ServiceCity, address: String, vehicle: String) -> Unit,
  onSignOut: () -> Unit,
  onDismiss: () -> Unit,
) {
  var nameInput by remember(profile?.displayName, displayName) {
    mutableStateOf(profile?.displayName?.ifBlank { displayName } ?: displayName)
  }
  var phoneInput by remember(profile?.phone) { mutableStateOf(profile?.phone.orEmpty()) }
  var citySelection by remember(profile?.defaultCity, fallbackCity) {
    mutableStateOf(profile?.cityEnum() ?: fallbackCity)
  }
  var addressInput by remember(profile?.defaultAddress) {
    mutableStateOf(profile?.defaultAddress.orEmpty())
  }
  var vehicleInput by remember(profile?.vehicleInfo) {
    mutableStateOf(profile?.vehicleInfo.orEmpty())
  }

  Column(
    modifier =
      Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier.size(44.dp).clip(CircleShape).background(NavySoft),
          contentAlignment = Alignment.Center,
        ) {
          Icon(Icons.Filled.Person, contentDescription = null, tint = NavyPrimary)
        }
        Column {
          Text(
            text = nameInput.ifBlank { displayName },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = email,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Surface(color = NavyPrimary, shape = RoundedCornerShape(8.dp)) {
        Text(
          text = role.label.uppercase(),
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          color = Color.White,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
      }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    OutlinedTextField(
      value = nameInput,
      onValueChange = { nameInput = it.take(80) },
      label = { Text("Full Name") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
    )
    OutlinedTextField(
      value = phoneInput,
      onValueChange = { phoneInput = it.take(25) },
      label = { Text("KSA Contact Phone (+966...)") },
      singleLine = true,
      modifier = Modifier.fillMaxWidth().testTag("profile_phone_input"),
    )

    Text("Default Delivery City", style = MaterialTheme.typography.labelLarge)
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      ServiceCity.entries.forEach { city ->
        FilterChip(
          selected = city == citySelection,
          onClick = { citySelection = city },
          label = { Text(city.displayName) },
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = NavyPrimary,
              selectedLabelColor = Color.White,
            ),
        )
      }
    }

    OutlinedTextField(
      value = addressInput,
      onValueChange = { addressInput = it.take(250) },
      label = { Text("Default District, Street & Villa/Apt") },
      modifier = Modifier.fillMaxWidth().testTag("profile_address_input"),
    )

    if (role == UserRole.DRIVER || role == UserRole.ADMIN) {
      OutlinedTextField(
        value = vehicleInput,
        onValueChange = { vehicleInput = it.take(100) },
        label = { Text("Vehicle & Zone (e.g. White Van • Dammam)") },
        leadingIcon = { Icon(Icons.Filled.LocalShipping, contentDescription = null) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("profile_vehicle_input"),
      )
    }

    Button(
      onClick = {
        onSaveProfile(nameInput, phoneInput, citySelection, addressInput, vehicleInput)
      },
      colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_button"),
    ) {
      Text("Save Profile & Delivery Info", fontWeight = FontWeight.Bold)
    }

    OutlinedButton(
      onClick = {
        onDismiss()
        onSignOut()
      },
      modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_sign_out_button"),
    ) {
      Icon(
        Icons.AutoMirrored.Filled.Logout,
        contentDescription = null,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text("Sign Out", fontWeight = FontWeight.SemiBold)
    }
    Spacer(Modifier.height(14.dp))
  }
}
