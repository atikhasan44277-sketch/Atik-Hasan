package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MarketplaceCategory
import com.example.model.ServiceOffering
import com.example.model.TtsCatalog
import com.example.ui.TtsUiState
import com.example.ui.components.OfferingDetailSheet
import com.example.ui.components.categoryIcon
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
  uiState: TtsUiState,
  onSelectCategory: (MarketplaceCategory) -> Unit,
  onOpenOffering: (ServiceOffering?) -> Unit,
  onAddToBag: (ServiceOffering) -> Unit,
  onOpenEstimator: () -> Unit,
  onOpenPortal: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val selectedCategory = uiState.selectedCategory
  val categoryItems =
    remember(selectedCategory) {
      TtsCatalog.offerings.filter { it.category == selectedCategory }
    }

  Column(modifier = modifier.fillMaxSize()) {
    Surface(color = NavyPrimary, shadowElevation = 2.dp) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = "All Categories",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
          )
          Text(
            text = "${uiState.selectedCity.displayName} • ${uiState.selectedCity.deliveryEta}",
            style = MaterialTheme.typography.labelMedium,
            color = NavySoft,
          )
        }
        Surface(
          color = Color.White,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.clickable(onClick = onOpenPortal),
        ) {
          Text(
            text = "ttsksa.com",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = NavyPrimary,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
          )
        }
      }
    }

    Row(modifier = Modifier.fillMaxSize()) {
      // Left Split-Pane Category Rail
      LazyColumn(
        modifier =
          Modifier.width(104.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        contentPadding = PaddingValues(vertical = 4.dp),
      ) {
        items(MarketplaceCategory.entries, key = { it.name }) { category ->
          val active = category == selectedCategory
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("category_rail_${category.name.lowercase()}")
                .background(
                  if (active) MaterialTheme.colorScheme.surfaceContainerLowest
                  else Color.Transparent
                )
                .clickable { onSelectCategory(category) }
                .padding(vertical = 12.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier.width(4.dp)
                  .height(34.dp)
                  .clip(RoundedCornerShape(4.dp))
                  .background(if (active) NavyPrimary else Color.Transparent)
            )
            Column(
              modifier = Modifier.weight(1f).padding(start = 4.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(category.accentHex)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = categoryIcon(category),
                  contentDescription = category.title,
                  tint = NavyPrimary,
                  modifier = Modifier.size(20.dp),
                )
              }
              Text(
                text = category.title,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      // Right Pane: Active Category Header & Items
      LazyColumn(
        modifier =
          Modifier.weight(1f)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          Surface(
            color = Color(selectedCategory.accentHex),
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Text(
                text = "${selectedCategory.title} • ${selectedCategory.arabicTitle}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NavyPrimary,
              )
              Text(
                text = selectedCategory.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = NavyPrimary.copy(alpha = 0.82f),
              )
              if (
                selectedCategory == MarketplaceCategory.FLOORING ||
                  selectedCategory == MarketplaceCategory.ESTIMATES
              ) {
                Button(
                  onClick = onOpenEstimator,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = NavyPrimary,
                      contentColor = Color.White,
                    ),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                  modifier = Modifier.padding(top = 4.dp).testTag("category_open_estimator"),
                ) {
                  Icon(
                    Icons.Filled.Calculate,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(6.dp))
                  Text("Open Flooring Calculator", style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }

        items(categoryItems, key = { it.id }) { offering ->
          Surface(
            modifier =
              Modifier.fillMaxWidth()
                .testTag("category_item_${offering.id}")
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
                .clickable { onOpenOffering(offering) },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
          ) {
            Column(
              modifier = Modifier.padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Surface(color = NavyPrimary, shape = RoundedCornerShape(6.dp)) {
                  Text(
                    text = offering.badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                  )
                }
                Text(
                  text = offering.rateLabel,
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.secondary,
                )
              }

              Text(
                text = offering.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = offering.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { onOpenOffering(offering) },
                  modifier = Modifier.weight(1f),
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                ) {
                  Text("Details", style = MaterialTheme.typography.labelMedium)
                }
                Button(
                  onClick = { onAddToBag(offering) },
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = NavyPrimary,
                      contentColor = Color.White,
                    ),
                  contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                  modifier = Modifier.weight(1f).testTag("cat_add_bag_${offering.id}"),
                ) {
                  Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Add", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }

        item {
          OutlinedButton(
            onClick = onOpenPortal,
            modifier = Modifier.fillMaxWidth().testTag("category_browse_portal_button"),
          ) {
            Icon(Icons.Filled.Language, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Browse Full Catalog on ttsksa.com")
          }
        }
      }
    }
  }

  uiState.activeOffering?.let { active ->
    ModalBottomSheet(
      onDismissRequest = { onOpenOffering(null) },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
      OfferingDetailSheet(
        offering = active,
        selectedCity = uiState.selectedCity,
        onAddToBag = { onAddToBag(active) },
        onBookOnline = onOpenPortal,
        onOpenEstimator = {
          onOpenOffering(null)
          onOpenEstimator()
        },
        onDismiss = { onOpenOffering(null) },
      )
    }
  }
}
