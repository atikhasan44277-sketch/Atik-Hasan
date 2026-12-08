package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.AuthScreen
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.cloud.TtsCloudRepository
import com.example.data.TtsDatabase
import com.example.data.TtsRepository
import com.example.data.UserPreferencesRepository
import com.example.ui.AppTab
import com.example.ui.TtsViewModel
import com.example.ui.WorkspaceMode
import com.example.ui.components.AccountProfileSheet
import com.example.ui.components.SameDayHighlightMarquee
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.BagScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.DeliveryDriverScreen
import com.example.ui.screens.EstimatorScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.PortalScreen
import com.example.ui.theme.ExpressGreen
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavySoft
import com.example.ui.theme.TtsKsaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      TtsKsaTheme {
        AppRoot()
      }
    }
  }
}

@Composable
fun AppRoot(auth: FirebaseAuth = Firebase.auth) {
  val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = {})
  } else {
    key(user.uid) {
      AuthenticatedTtsShell(firebaseUser = user)
    }
  }
}

private data class NavDestination(
  val tab: AppTab,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val testTag: String,
)

private val Destinations =
  listOf(
    NavDestination(
      tab = AppTab.HOME,
      labelRes = R.string.nav_home,
      selectedIcon = Icons.Filled.Home,
      unselectedIcon = Icons.Outlined.Home,
      testTag = "nav_tab_home",
    ),
    NavDestination(
      tab = AppTab.CATEGORIES,
      labelRes = R.string.nav_categories,
      selectedIcon = Icons.Filled.GridView,
      unselectedIcon = Icons.Outlined.GridView,
      testTag = "nav_tab_categories",
    ),
    NavDestination(
      tab = AppTab.ESTIMATOR,
      labelRes = R.string.nav_estimator,
      selectedIcon = Icons.Filled.Calculate,
      unselectedIcon = Icons.Outlined.Calculate,
      testTag = "nav_tab_estimator",
    ),
    NavDestination(
      tab = AppTab.BAG,
      labelRes = R.string.nav_bag,
      selectedIcon = Icons.Filled.ShoppingBag,
      unselectedIcon = Icons.Outlined.ShoppingBag,
      testTag = "nav_tab_bag",
    ),
    NavDestination(
      tab = AppTab.PORTAL,
      labelRes = R.string.nav_portal,
      selectedIcon = Icons.Filled.Language,
      unselectedIcon = Icons.Outlined.Language,
      testTag = "nav_tab_portal",
    ),
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthenticatedTtsShell(firebaseUser: FirebaseUser) {
  val viewModel: TtsViewModel =
    viewModel(
      key = firebaseUser.uid,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val firestore = FirebaseFirestore.getInstance(databaseId)
            val localDb = TtsDatabase.getInstance(app)
            val localRepo =
              TtsRepository(
                estimateDao = localDb.flooringEstimateDao(),
                requestBagDao = localDb.requestBagDao(),
                preferencesRepository = UserPreferencesRepository(app),
              )
            val cloudRepo = TtsCloudRepository(firestore)
            TtsViewModel(
              repository = localRepo,
              cloudRepository = cloudRepo,
              firebaseUser = firebaseUser,
            )
          }
        },
    )

  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(uiState.snackbarMessage) {
    val msg = uiState.snackbarMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.consumeSnackbar()
    }
  }

  LaunchedEffect(uiState.cloudError) {
    val err = uiState.cloudError
    if (err != null) {
      snackbarHostState.showSnackbar(err)
    }
  }

  BackHandler(
    enabled = uiState.workspaceMode != WorkspaceMode.CUSTOMER || uiState.currentTab != AppTab.HOME
  ) {
    if (uiState.workspaceMode != WorkspaceMode.CUSTOMER) {
      viewModel.selectWorkspace(WorkspaceMode.CUSTOMER)
    } else {
      viewModel.selectTab(AppTab.HOME)
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 600.dp

    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = MaterialTheme.colorScheme.background,
      contentWindowInsets = WindowInsets.safeDrawing,
      snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
      bottomBar = {
        if (!useRail && uiState.workspaceMode == WorkspaceMode.CUSTOMER) {
          NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
            Destinations.forEach { dest ->
              val selected = uiState.currentTab == dest.tab
              val badge =
                if (dest.tab == AppTab.BAG) {
                  uiState.totalBagCount + uiState.activeCustomerOrdersCount
                } else {
                  0
                }
              NavigationBarItem(
                selected = selected,
                onClick = { viewModel.selectTab(dest.tab) },
                modifier = Modifier.testTag(dest.testTag),
                colors =
                  NavigationBarItemDefaults.colors(
                    indicatorColor = NavySoft,
                    selectedIconColor = NavyPrimary,
                    selectedTextColor = MaterialTheme.colorScheme.onSurface,
                  ),
                icon = {
                  NavIconWithBadge(
                    icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                    label = stringResource(dest.labelRes),
                    badgeCount = badge,
                  )
                },
                label = { Text(stringResource(dest.labelRes), maxLines = 1) },
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        SameDayHighlightMarquee(
          onClick = { viewModel.selectTab(AppTab.HOME) },
        )

        if (uiState.canAccessDriver || uiState.canAccessAdmin) {
          WorkspaceSwitcherBar(
            activeMode = uiState.workspaceMode,
            canAccessDriver = uiState.canAccessDriver,
            canAccessAdmin = uiState.canAccessAdmin,
            driverQueueCount = uiState.activeDriverQueueCount,
            pendingDispatchCount = uiState.pendingDispatchCount,
            onSelectMode = viewModel::selectWorkspace,
            onOpenProfile = { viewModel.setProfileSheetOpen(true) },
          )
        }

        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
          if (useRail && uiState.workspaceMode == WorkspaceMode.CUSTOMER) {
            NavigationRail(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
              Destinations.forEach { dest ->
                val selected = uiState.currentTab == dest.tab
                val badge =
                  if (dest.tab == AppTab.BAG) {
                    uiState.totalBagCount + uiState.activeCustomerOrdersCount
                  } else {
                    0
                  }
                NavigationRailItem(
                  selected = selected,
                  onClick = { viewModel.selectTab(dest.tab) },
                  modifier = Modifier.testTag(dest.testTag),
                  icon = {
                    NavIconWithBadge(
                      icon = if (selected) dest.selectedIcon else dest.unselectedIcon,
                      label = stringResource(dest.labelRes),
                      badgeCount = badge,
                    )
                  },
                  label = { Text(stringResource(dest.labelRes), maxLines = 1) },
                )
              }
            }
          }

          Box(modifier = Modifier.weight(1f).fillMaxSize()) {
            when (uiState.workspaceMode) {
              WorkspaceMode.DRIVER ->
                DeliveryDriverScreen(
                  uiState = uiState,
                  onAdvanceOrder = viewModel::driverUpdateOrder,
                  onSaveCompliance = viewModel::saveDriverKsaCompliance,
                )
              WorkspaceMode.ADMIN ->
                AdminPanelScreen(
                  uiState = uiState,
                  onAssignDriver = viewModel::adminAssignDriver,
                  onAdminUpdateOrder = viewModel::adminUpdateOrder,
                  onAdminUpdateUserRole = viewModel::adminUpdateUserRole,
                  onAdminSaveCompliance = viewModel::adminSaveDriverCompliance,
                )
              WorkspaceMode.CUSTOMER ->
                when (uiState.currentTab) {
                  AppTab.HOME ->
                    ExploreScreen(
                      uiState = uiState,
                      onSelectCity = viewModel::selectCity,
                      onSearchQueryChange = viewModel::updateSearchQuery,
                      onOpenCategory = viewModel::openCategoryInBrowser,
                      onOpenOffering = viewModel::openOfferingDetail,
                      onAddToBag = viewModel::addToBag,
                      onOpenPortal = { viewModel.openPortal() },
                      onOpenEstimator = { viewModel.selectTab(AppTab.ESTIMATOR) },
                      onOpenOrdersTracking = viewModel::openOrdersTracking,
                      onOpenProfile = { viewModel.setProfileSheetOpen(true) },
                    )
                  AppTab.CATEGORIES ->
                    CategoriesScreen(
                      uiState = uiState,
                      onSelectCategory = viewModel::selectCategory,
                      onOpenOffering = viewModel::openOfferingDetail,
                      onAddToBag = viewModel::addToBag,
                      onOpenEstimator = { viewModel.selectTab(AppTab.ESTIMATOR) },
                      onOpenPortal = { viewModel.openPortal() },
                    )
                  AppTab.ESTIMATOR ->
                    EstimatorScreen(
                      uiState = uiState,
                      onRoomNameChange = viewModel::updateRoomName,
                      onSelectMaterial = viewModel::selectMaterial,
                      onLengthChange = viewModel::updateLength,
                      onWidthChange = viewModel::updateWidth,
                      onApplyPreset = viewModel::applyRoomPreset,
                      onWastePercentChange = viewModel::updateWastePercent,
                      onTogglePrep = viewModel::togglePrepAndTrim,
                      onSaveEstimate = viewModel::saveCurrentEstimate,
                      onDeleteEstimate = viewModel::deleteEstimate,
                      onRequestSurvey = viewModel::requestFlooringSurveyFromEstimator,
                      onBookOnline = { viewModel.openPortal() },
                    )
                  AppTab.BAG ->
                    BagScreen(
                      uiState = uiState,
                      onSelectSection = viewModel::selectBagSection,
                      onSelectCity = viewModel::selectCity,
                      onSelectWindow = viewModel::selectWindow,
                      onIncrementItem = viewModel::incrementBagItem,
                      onDecrementItem = viewModel::decrementBagItem,
                      onRemoveItem = viewModel::removeBagItem,
                      onClearBag = viewModel::clearBag,
                      onPlaceOrder = viewModel::placeCustomerOrder,
                      onCancelOrder = viewModel::cancelPendingOrder,
                      onBrowseCategories = { viewModel.selectTab(AppTab.CATEGORIES) },
                      onOpenPortal = { viewModel.openPortal() },
                    )
                  AppTab.PORTAL ->
                    PortalScreen(
                      targetUrl = uiState.portalUrl,
                      reloadNonce = uiState.portalReloadNonce,
                      onReturnToExplore = { viewModel.selectTab(AppTab.HOME) },
                    )
                }
            }
          }
        }
      }
    }
  }

  if (uiState.isProfileSheetOpen) {
    ModalBottomSheet(
      onDismissRequest = { viewModel.setProfileSheetOpen(false) },
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
      AccountProfileSheet(
        displayName = uiState.currentUserDisplayName,
        email = uiState.currentUserEmail,
        role = uiState.effectiveRole,
        profile = uiState.userProfile,
        fallbackCity = uiState.selectedCity,
        onSaveProfile = viewModel::updateMyProfile,
        onSignOut = {
          signOut(credentialManager = credentialManager, scope = scope)
        },
        onDismiss = { viewModel.setProfileSheetOpen(false) },
      )
    }
  }
}

@Composable
private fun WorkspaceSwitcherBar(
  activeMode: WorkspaceMode,
  canAccessDriver: Boolean,
  canAccessAdmin: Boolean,
  driverQueueCount: Int,
  pendingDispatchCount: Int,
  onSelectMode: (WorkspaceMode) -> Unit,
  onOpenProfile: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLowest,
    tonalElevation = 1.dp,
    shadowElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        FilterChip(
          selected = activeMode == WorkspaceMode.CUSTOMER,
          onClick = { onSelectMode(WorkspaceMode.CUSTOMER) },
          leadingIcon = {
            Icon(Icons.Filled.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
          },
          label = { Text(stringResource(R.string.workspace_customer)) },
          modifier = Modifier.testTag("workspace_customer_chip"),
          colors =
            FilterChipDefaults.filterChipColors(
              selectedContainerColor = NavyPrimary,
              selectedLabelColor = Color.White,
              selectedLeadingIconColor = Color.White,
            ),
        )

        if (canAccessDriver) {
          FilterChip(
            selected = activeMode == WorkspaceMode.DRIVER,
            onClick = { onSelectMode(WorkspaceMode.DRIVER) },
            leadingIcon = {
              Icon(
                Icons.Filled.LocalShipping,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = {
              Text(
                if (driverQueueCount > 0) "${stringResource(R.string.workspace_driver)} ($driverQueueCount)"
                else stringResource(R.string.workspace_driver)
              )
            },
            modifier = Modifier.testTag("workspace_driver_chip"),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = ExpressGreen,
                selectedLabelColor = Color.White,
                selectedLeadingIconColor = Color.White,
              ),
          )
        }

        if (canAccessAdmin) {
          FilterChip(
            selected = activeMode == WorkspaceMode.ADMIN,
            onClick = { onSelectMode(WorkspaceMode.ADMIN) },
            leadingIcon = {
              Icon(
                Icons.Filled.AdminPanelSettings,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
            },
            label = {
              Text(
                if (pendingDispatchCount > 0) "${stringResource(R.string.workspace_admin)} ($pendingDispatchCount)"
                else stringResource(R.string.workspace_admin)
              )
            },
            modifier = Modifier.testTag("workspace_admin_chip"),
            colors =
              FilterChipDefaults.filterChipColors(
                selectedContainerColor = NavyPrimary,
                selectedLabelColor = Color.White,
                selectedLeadingIconColor = Color.White,
              ),
          )
        }
      }

      Spacer(Modifier.size(4.dp))
      IconButton(
        onClick = onOpenProfile,
        modifier = Modifier.testTag("workspace_profile_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.AccountCircle,
          contentDescription = "Account Profile",
          tint = NavyPrimary,
        )
      }
    }
  }
}

@Composable
private fun NavIconWithBadge(
  icon: ImageVector,
  label: String,
  badgeCount: Int,
) {
  if (badgeCount > 0) {
    BadgedBox(
      badge = {
        Badge(
          containerColor = NavyPrimary,
          contentColor = Color.White,
        ) {
          Text(if (badgeCount > 99) "99+" else "$badgeCount")
        }
      }
    ) {
      Icon(imageVector = icon, contentDescription = label)
    }
  } else {
    Icon(imageVector = icon, contentDescription = label)
  }
}
