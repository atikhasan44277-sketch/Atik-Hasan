package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Cake
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChildFriendly
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MarketplaceCategory
import com.example.model.PillarKind
import com.example.model.ServiceCity
import com.example.model.ServiceOffering
import com.example.model.TtsCatalog
import com.example.ui.theme.ExpressContainer
import com.example.ui.theme.ExpressOnContainer
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft

fun categoryIcon(category: MarketplaceCategory): ImageVector =
  when (category) {
    MarketplaceCategory.BIRTHDAY_GIFTS -> Icons.Filled.Cake
    MarketplaceCategory.BABY_GIFTS -> Icons.Filled.ChildFriendly
    MarketplaceCategory.OCCASION_GIFTS -> Icons.Filled.CardGiftcard
    MarketplaceCategory.FLOORING -> Icons.Filled.Layers
    MarketplaceCategory.ESTIMATES -> Icons.Filled.Straighten
    MarketplaceCategory.HOME_CLEANING -> Icons.Filled.CleaningServices
    MarketplaceCategory.AC_REPAIR -> Icons.Filled.AcUnit
    MarketplaceCategory.CAR_WASH -> Icons.Filled.DirectionsCar
    MarketplaceCategory.WATER_GAS -> Icons.Filled.LocalDrink
    MarketplaceCategory.GROCERIES -> Icons.Filled.ShoppingBasket
  }

@Composable
fun NoonCatalogCard(
  offering: ServiceOffering,
  onClick: () -> Unit,
  onAddToBag: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier =
      modifier
        .testTag("noon_card_${offering.id}")
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
        .clickable(onClick = onClick),
    shape = MaterialTheme.shapes.medium,
    colors =
      CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(92.dp)
            .clip(MaterialTheme.shapes.small)
            .background(Color(offering.category.accentHex)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = categoryIcon(offering.category),
          contentDescription = null,
          tint = NavyPrimary,
          modifier = Modifier.size(36.dp),
        )
        Surface(
          color = NavyPrimary,
          shape = RoundedCornerShape(6.dp),
          modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
        ) {
          Text(
            text = offering.badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
          )
        }
      }

      Text(
        text = offering.category.title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
      )

      Text(
        text = offering.title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.height(40.dp),
      )

      Text(
        text = offering.rateLabel,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.secondary,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = ExpressContainer,
          shape = RoundedCornerShape(6.dp),
        ) {
          Text(
            text = "express",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = ExpressOnContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
          )
        }

        Button(
          onClick = onAddToBag,
          contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
          shape = RoundedCornerShape(8.dp),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = NavyPrimary,
              contentColor = Color.White,
            ),
          modifier = Modifier.minimumInteractiveComponentSize().testTag("add_bag_${offering.id}"),
        ) {
          Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(3.dp))
          Text("Add", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
fun OfferingDetailSheet(
  offering: ServiceOffering,
  selectedCity: ServiceCity,
  onAddToBag: () -> Unit,
  onBookOnline: () -> Unit,
  onOpenEstimator: () -> Unit,
  onDismiss: () -> Unit,
) {
  val context = LocalContext.current

  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(color = NavyPrimary, shape = RoundedCornerShape(8.dp)) {
          Text(
            text = offering.badgeLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Surface(
          color = NavySoft,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = "${selectedCity.displayName} • ${offering.category.title}",
            style = MaterialTheme.typography.labelSmall,
            color = NavyPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }
      IconButton(
        onClick = {
          val shareIntent =
            Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(
                Intent.EXTRA_TEXT,
                "TTS KSA (${selectedCity.displayName}) — ${offering.title}: ${offering.summary}\n${TtsCatalog.WEBSITE_URL}",
              )
            }
          context.startActivity(Intent.createChooser(shareIntent, "Share Service"))
        },
        modifier = Modifier.minimumInteractiveComponentSize().testTag("sheet_share_service"),
      ) {
        Icon(imageVector = Icons.Filled.Share, contentDescription = "Share service")
      }
    }

    Text(
      text = offering.title,
      style = MaterialTheme.typography.headlineSmall,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
      text = offering.summary,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

    Text(
      text = "Included Scope",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.SemiBold,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      offering.scopePoints.forEach { point ->
        Row(
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(18.dp).padding(top = 2.dp),
          )
          Text(
            text = point,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    Surface(
      color = MaterialTheme.colorScheme.surfaceContainerLow,
      shape = MaterialTheme.shapes.medium,
      modifier =
        Modifier.fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Text(
          text = "${selectedCity.displayName} ETA: ${selectedCity.deliveryEta}",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.secondary,
        )
        Text(
          text = "Delivery Policy: ${offering.schedulingInfo}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Payment: ${offering.paymentInfo}",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedButton(
        onClick = {
          onAddToBag()
          onDismiss()
        },
        modifier = Modifier.weight(1f).testTag("sheet_add_to_bag_button"),
      ) {
        Icon(
          Icons.Filled.AddShoppingCart,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Add to Bag", fontWeight = FontWeight.Bold)
      }

      Button(
        onClick = onBookOnline,
        colors =
          ButtonDefaults.buttonColors(containerColor = NavyPrimary, contentColor = Color.White),
        modifier = Modifier.weight(1f).testTag("sheet_book_online_button"),
      ) {
        Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.action_book_online), maxLines = 1)
      }
    }

    if (offering.pillar == PillarKind.FLOORING) {
      OutlinedButton(
        onClick = onOpenEstimator,
        modifier =
          Modifier.fillMaxWidth().padding(bottom = 14.dp).testTag("sheet_open_estimator_button"),
      ) {
        Text("Open Room m² Estimator")
      }
    } else {
      Spacer(Modifier.height(10.dp))
    }
  }
}
