package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.MarketplaceCategory
import com.example.model.PillarKind
import com.example.model.ServiceCity
import com.example.model.ServiceOffering
import com.example.model.TtsCatalog
import com.example.ui.TtsUiState
import com.example.ui.components.NoonCatalogCard
import com.example.ui.components.OfferingDetailSheet
import com.example.ui.components.categoryIcon
import com.example.ui.theme.NavyBright
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreScreen(
  uiState: TtsUiState,
  onSelectCity: (ServiceCity) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenCategory: (MarketplaceCategory) -> Unit,
  onOpenOffering: (ServiceOffering?) -> Unit,
  onAddToBag: (ServiceOffering) -> Unit,
  onOpenPortal: () -> Unit,
  onOpenEstimator: () -> Unit,
  onOpenOrdersTracking: () -> Unit,
  onOpenProfile: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val query = uiState.searchQuery.trim()
  val searchResults =
    remember(query) {
      if (query.isEmpty()) {
        emptyList()
      } else {
        TtsCatalog.offerings.filter {
          it.title.contains(query, ignoreCase = true) ||
            it.summary.contains(query, ignoreCase = true) ||
            it.category.title.contains(query, ignoreCase = true) ||
            it.category.arabicTitle.contains(query, ignoreCase = true)
        }
      }
    }

  val birthdayItems =
    remember { TtsCatalog.offerings.filter { it.category == MarketplaceCategory.BIRTHDAY_GIFTS } }
  val babyItems =
    remember { TtsCatalog.offerings.filter { it.category == MarketplaceCategory.BABY_GIFTS } }
  val occasionItems =
    remember { TtsCatalog.offerings.filter { it.category == MarketplaceCategory.OCCASION_GIFTS } }
  val flooringItems = remember { TtsCatalog.offerings.filter { it.pillar == PillarKind.FLOORING } }
  val careItems = remember { TtsCatalog.offerings.filter { it.pillar == PillarKind.MAINTENANCE } }
  val deliveryItems =
    remember {
      TtsCatalog.offerings.filter {
        it.pillar == PillarKind.DELIVERY && it.category != MarketplaceCategory.OCCASION_GIFTS
      }
    }

  Column(modifier = modifier.fillMaxSize()) {
    NoonMarketplaceHeader(
      selectedCity = uiState.selectedCity,
      searchQuery = uiState.searchQuery,
      onSelectCity = onSelectCity,
      onSearchQueryChange = onSearchQueryChange,
      onOpenPortal = onOpenPortal,
      onOpenProfile = onOpenProfile,
    )

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
      LazyColumn(
        modifier = Modifier.fillMaxSize().widthIn(max = 800.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
      ) {
        if (query.isNotEmpty()) {
          item {
            Text(
              text = "${searchResults.size} results for \"$query\"",
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.padding(horizontal = 16.dp),
            )
          }
          if (searchResults.isEmpty()) {
            item {
              Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
              ) {
                Column(
                  modifier = Modifier.padding(24.dp),
                  horizontalAlignment = Alignment.CenterHorizontally,
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Text("No matching items found", style = MaterialTheme.typography.titleMedium)
                  Text(
                    "Try searching birthday, baby, hamper, teddy, flooring, AC, or water.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }
          } else {
            items(searchResults.chunked(2), key = { it.first().id }) { pair ->
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                pair.forEach { item ->
                  NoonCatalogCard(
                    offering = item,
                    onClick = { onOpenOffering(item) },
                    onAddToBag = { onAddToBag(item) },
                    modifier = Modifier.weight(1f),
                  )
                }
                if (pair.size == 1) {
                  Spacer(Modifier.weight(1f))
                }
              }
            }
          }
        } else {
          item(key = "promo_carousel") {
            NoonPromoBannerCarousel(
              selectedCity = uiState.selectedCity,
              onOpenEstimator = onOpenEstimator,
              onOpenPortal = onOpenPortal,
              onOpenCategory = onOpenCategory,
            )
          }

          item(key = "category_grid") {
            NoonCategoryGridSection(
              onOpenCategory = onOpenCategory,
            )
          }

          item(key = "delivery_promise_strip") {
            DeliveryPromiseStrip(selectedCity = uiState.selectedCity)
          }

          if (uiState.activeCustomerOrdersCount > 0) {
            item(key = "active_orders_banner") {
              Surface(
                modifier =
                  Modifier.fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("home_track_orders_banner")
                    .clickable(onClick = onOpenOrdersTracking),
                shape = MaterialTheme.shapes.small,
                color = NavyPrimary,
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Filled.LocalShipping,
                      contentDescription = null,
                      tint = Color.White,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = "${uiState.activeCustomerOrdersCount} active order(s) in progress",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                      color = Color.White,
                    )
                  }
                  Text(
                    text = "Track Live",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = NavySoft,
                  )
                }
              }
            }
          }

          item(key = "standards_bar") {
            NoonStandardsBar()
          }

          item(key = "shelf_birthday") {
            NoonShelfSection(
              title = "Birthday Gifts & Celebration Boxes",
              actionLabel = "View all",
              onActionClick = { onOpenCategory(MarketplaceCategory.BIRTHDAY_GIFTS) },
              items = birthdayItems,
              onOpenOffering = onOpenOffering,
              onAddToBag = onAddToBag,
            )
          }

          item(key = "shelf_baby") {
            NoonShelfSection(
              title = "Baby & Newborn Gift Hampers",
              actionLabel = "View all",
              onActionClick = { onOpenCategory(MarketplaceCategory.BABY_GIFTS) },
              items = babyItems,
              onOpenOffering = onOpenOffering,
              onAddToBag = onAddToBag,
            )
          }

          item(key = "shelf_occasions") {
            NoonShelfSection(
              title = "Occasions, Weddings & Kids Fashion",
              actionLabel = "View all",
              onActionClick = { onOpenCategory(MarketplaceCategory.OCCASION_GIFTS) },
              items = occasionItems,
              onOpenOffering = onOpenOffering,
              onAddToBag = onAddToBag,
            )
          }

          item(key = "shelf_flooring") {
            NoonShelfSection(
              title = "Home Flooring & Free Measure",
              actionLabel = "Estimate m²",
              onActionClick = onOpenEstimator,
              items = flooringItems,
              onOpenOffering = onOpenOffering,
              onAddToBag = onAddToBag,
            )
          }

          item(key = "shelf_care") {
            NoonShelfSection(
              title = "Home Care, AC & Car Wash",
              actionLabel = "View all",
              onActionClick = { onOpenCategory(MarketplaceCategory.HOME_CLEANING) },
              items = careItems,
              onOpenOffering = onOpenOffering,
              onAddToBag = onAddToBag,
            )
          }

          item(key = "shelf_delivery") {
            NoonShelfSection(
              title = "Express Water, Gas & Daily Shopping",
              actionLabel = "Shop web",
              onActionClick = onOpenPortal,
              items = deliveryItems,
              onOpenOffering = onOpenOffering,
              onAddToBag = onAddToBag,
            )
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

@Composable
private fun NoonMarketplaceHeader(
  selectedCity: ServiceCity,
  searchQuery: String,
  onSelectCity: (ServiceCity) -> Unit,
  onSearchQueryChange: (String) -> Unit,
  onOpenPortal: () -> Unit,
  onOpenProfile: () -> Unit,
) {
  var cityMenuExpanded by remember { mutableStateOf(false) }

  Surface(
    color = NavyPrimary,
    shadowElevation = 3.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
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
          Surface(color = Color.White, shape = RoundedCornerShape(8.dp)) {
            Text(
              text = "tts",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = NavyPrimary,
              modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            )
          }
          Text(
            text = "ttsksa.com",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            modifier = Modifier.clickable(onClick = onOpenPortal),
          )
        }

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Box {
            Surface(
              color = Color(0x2EFFFFFF),
              shape = RoundedCornerShape(20.dp),
              modifier = Modifier.testTag("deliver_to_city_selector").clickable { cityMenuExpanded = true },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.LocationOn,
                  contentDescription = "Delivery city",
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = "${stringResource(R.string.deliver_to_label)} ${selectedCity.displayName}",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Icon(
                  imageVector = Icons.Filled.KeyboardArrowDown,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(16.dp),
                )
              }
            }

            DropdownMenu(
              expanded = cityMenuExpanded,
              onDismissRequest = { cityMenuExpanded = false },
            ) {
              ServiceCity.entries.forEach { city ->
                DropdownMenuItem(
                  text = {
                    Column {
                      Text(
                        text = "${city.displayName} • ${city.arabicName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                      )
                      Text(
                        text = city.deliveryEta,
                        style = MaterialTheme.typography.labelSmall,
                        color =
                          if (city.isSameDay) MaterialTheme.colorScheme.secondary
                          else MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  },
                  onClick = {
                    onSelectCity(city)
                    cityMenuExpanded = false
                  },
                  modifier = Modifier.testTag("city_menu_${city.name.lowercase()}"),
                )
              }
            }
          }

          IconButton(
            onClick = onOpenProfile,
            modifier = Modifier.testTag("home_profile_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.AccountCircle,
              contentDescription = "Account and Role Profile",
              tint = Color.White,
              modifier = Modifier.size(26.dp),
            )
          }
        }
      }

      OutlinedTextField(
        value = searchQuery,
        onValueChange = onSearchQueryChange,
        placeholder = {
          Text(
            text = stringResource(R.string.search_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF5A6478),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        leadingIcon = {
          Icon(
            imageVector = Icons.Filled.Search,
            contentDescription = "Search",
            tint = NavyPrimary,
          )
        },
        trailingIcon =
          if (searchQuery.isNotEmpty()) {
            {
              IconButton(onClick = { onSearchQueryChange("") }) {
                Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = NavyPrimary)
              }
            }
          } else {
            null
          },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            focusedBorderColor = NavyBright,
            unfocusedBorderColor = Color.Transparent,
            focusedTextColor = NavyPrimary,
            unfocusedTextColor = NavyPrimary,
          ),
        modifier = Modifier.fillMaxWidth().testTag("home_search_input"),
      )
    }
  }
}

private data class PromoBannerSlide(
  val badge: String,
  val title: String,
  val subtitle: String,
  val imageRes: Int,
  val ctaLabel: String,
  val actionTag: String,
)

@Composable
private fun NoonPromoBannerCarousel(
  selectedCity: ServiceCity,
  onOpenEstimator: () -> Unit,
  onOpenPortal: () -> Unit,
  onOpenCategory: (MarketplaceCategory) -> Unit,
) {
  val slides =
    remember(selectedCity) {
      listOf(
        PromoBannerSlide(
          badge = "BIRTHDAY & BABY GIFTS",
          title = "Wrapped Gift Boxes & Baby Hampers",
          subtitle = "Teddy & chocolate combos, newborn blankets, cards & delivery in ${selectedCity.displayName}.",
          imageRes = R.drawable.img_home_care,
          ctaLabel = "Browse Gifts",
          actionTag = "promo_banner_gifts",
        ),
        PromoBannerSlide(
          badge = "FREE IN-HOME MEASURE",
          title = "Upgrade Your Home Flooring",
          subtitle = "Hardwood, LVP, Laminate & Porcelain Tile in ${selectedCity.displayName}.",
          imageRes = R.drawable.img_hero_banner,
          ctaLabel = "Estimate m²",
          actionTag = "promo_banner_flooring",
        ),
        PromoBannerSlide(
          badge = "NOON-FAST DISPATCH",
          title = "Flooring Samples, Care & Delivery",
          subtitle = "Cleaning, AC repair, water & gas delivered in scheduled time windows.",
          imageRes = R.drawable.img_flooring_craft,
          ctaLabel = "Shop ttsksa.com",
          actionTag = "promo_banner_portal",
        ),
      )
    }

  val pagerState = rememberPagerState(pageCount = { slides.size })

  Column(
    verticalArrangement = Arrangement.spacedBy(8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    HorizontalPager(
      state = pagerState,
      contentPadding = PaddingValues(horizontal = 16.dp),
      pageSpacing = 12.dp,
    ) { page ->
      val slide = slides[page]
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(176.dp)
            .clip(MaterialTheme.shapes.large)
            .testTag(slide.actionTag)
            .clickable {
              when (page) {
                0 -> onOpenCategory(MarketplaceCategory.BIRTHDAY_GIFTS)
                1 -> onOpenEstimator()
                else -> onOpenPortal()
              }
            }
      ) {
        Image(
          painter = painterResource(id = slide.imageRes),
          contentDescription = slide.title,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier.fillMaxSize()
              .background(
                Brush.horizontalGradient(
                  colors = listOf(Color(0xE60D2149), Color(0xA616356F), Color(0x260D2149))
                )
              )
        )
        Column(
          modifier = Modifier.fillMaxSize().padding(16.dp),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          Surface(color = NavySoft, shape = RoundedCornerShape(6.dp)) {
            Text(
              text = slide.badge,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = NavyPrimary,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = slide.title,
              style = MaterialTheme.typography.titleLarge,
              color = Color.White,
            )
            Text(
              text = slide.subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = Color(0xFFE1E5EE),
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              text = slide.ctaLabel,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowForward,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      repeat(slides.size) { index ->
        val active = pagerState.currentPage == index
        Box(
          modifier =
            Modifier.height(6.dp)
              .width(if (active) 18.dp else 6.dp)
              .clip(CircleShape)
              .background(
                if (active) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline
              )
        )
      }
    }
  }
}

@Composable
private fun NoonCategoryGridSection(
  onOpenCategory: (MarketplaceCategory) -> Unit,
) {
  val categoryColumns = remember { MarketplaceCategory.entries.chunked(2) }

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.section_categories),
        style = MaterialTheme.typography.titleLarge,
        color = MaterialTheme.colorScheme.onBackground,
      )
      TextButton(
        onClick = { onOpenCategory(MarketplaceCategory.BIRTHDAY_GIFTS) },
        modifier = Modifier.testTag("see_all_categories_button"),
      ) {
        Text("All ${MarketplaceCategory.entries.size}", fontWeight = FontWeight.Bold)
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(categoryColumns) { pair ->
        Column(
          modifier = Modifier.width(78.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          pair.forEach { category ->
            Column(
              modifier =
                Modifier.fillMaxWidth()
                  .testTag("home_category_${category.name.lowercase()}")
                  .clip(MaterialTheme.shapes.small)
                  .clickable { onOpenCategory(category) }
                  .padding(vertical = 2.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Box(
                modifier =
                  Modifier.size(58.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(category.accentHex))
                    .border(
                      1.dp,
                      MaterialTheme.colorScheme.outlineVariant,
                      RoundedCornerShape(16.dp),
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = categoryIcon(category),
                  contentDescription = category.title,
                  tint = NavyPrimary,
                  modifier = Modifier.size(26.dp),
                )
              }
              Text(
                text = category.title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun DeliveryPromiseStrip(selectedCity: ServiceCity) {
  val bg =
    if (selectedCity.isSameDay) com.example.ui.theme.ExpressContainer
    else com.example.ui.theme.NavySoft
  val fg =
    if (selectedCity.isSameDay) com.example.ui.theme.ExpressOnContainer
    else NavyPrimary

  Surface(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("delivery_promise_strip"),
    shape = MaterialTheme.shapes.small,
    color = bg,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Schedule,
        contentDescription = null,
        tint = fg,
        modifier = Modifier.size(18.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text =
            if (selectedCity.isSameDay) {
              "${selectedCity.displayName}: Same-Day Delivery in 4–5 Hours"
            } else {
              "${selectedCity.displayName}: Scheduled Later Delivery"
            },
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          color = fg,
        )
        Text(
          text =
            if (selectedCity.isSameDay) {
              "Every order arrives at your home within 4–5 hours of placing the order."
            } else {
              "Dammam, Dhahran, Khobar & Saihat get same-day 4–5 hr delivery; other areas are delivered later."
            },
          style = MaterialTheme.typography.bodySmall,
          color = fg.copy(alpha = 0.88f),
        )
      }
    }
  }
}

@Composable
private fun NoonStandardsBar() {
  Surface(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      StandardMiniBadge(Icons.Filled.Schedule, "4–5 Hr Delivery")
      StandardMiniBadge(Icons.Filled.Verified, "4 Cities Same-Day")
      StandardMiniBadge(Icons.Filled.Payments, "Cash on Delivery")
    }
  }
}

@Composable
private fun StandardMiniBadge(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(5.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.secondary,
      modifier = Modifier.size(16.dp),
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}

@Composable
private fun NoonShelfSection(
  title: String,
  actionLabel: String,
  onActionClick: () -> Unit,
  items: List<ServiceOffering>,
  onOpenOffering: (ServiceOffering) -> Unit,
  onAddToBag: (ServiceOffering) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.weight(1f),
      )
      Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.clickable(onClick = onActionClick),
      ) {
        Text(
          text = actionLabel,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
      }
    }

    LazyRow(
      contentPadding = PaddingValues(horizontal = 16.dp),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(items, key = { it.id }) { offering ->
        NoonCatalogCard(
          offering = offering,
          onClick = { onOpenOffering(offering) },
          onAddToBag = { onAddToBag(offering) },
          modifier = Modifier.width(176.dp),
        )
      }
    }
  }
}
