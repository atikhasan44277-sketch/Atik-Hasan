package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.cloud.DeliveryOrder
import com.example.cloud.DriverCompliance
import com.example.cloud.KsaLicenseType
import com.example.cloud.KsaVerificationStatus
import com.example.cloud.OrderLineItem
import com.example.cloud.OrderStatus
import com.example.cloud.PaymentMethod
import com.example.cloud.TtsCloudRepository
import com.example.cloud.UserProfile
import com.example.cloud.UserRole
import com.example.data.FlooringEstimateEntity
import com.example.data.RequestBagItemEntity
import com.example.data.TtsRepository
import com.example.model.DeliveryWindow
import com.example.model.FlooringMaterial
import com.example.model.MarketplaceCategory
import com.example.model.PillarKind
import com.example.model.ServiceCity
import com.example.model.ServiceOffering
import com.example.model.TtsCatalog
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab {
  HOME,
  CATEGORIES,
  ESTIMATOR,
  BAG,
  PORTAL,
}

enum class WorkspaceMode {
  CUSTOMER,
  DRIVER,
  ADMIN,
}

enum class BagSection {
  CART,
  ORDERS,
}

data class EstimatorDraft(
  val roomName: String = "Living Room",
  val material: FlooringMaterial = FlooringMaterial.LVP,
  val lengthInput: String = "6.0",
  val widthInput: String = "4.5",
  val wastePercent: Int = 10,
  val includePrepAndTrim: Boolean = true,
) {
  val lengthMeters: Double
    get() = (lengthInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 200.0)

  val widthMeters: Double
    get() = (widthInput.toDoubleOrNull() ?: 0.0).coerceIn(0.0, 200.0)

  val netAreaSqm: Double
    get() = lengthMeters * widthMeters

  val totalAreaSqm: Double
    get() = netAreaSqm * (1.0 + wastePercent / 100.0)

  val estimatedBoxes: Int
    get() =
      if (totalAreaSqm <= 0.0) 0
      else ceil((totalAreaSqm / material.boxCoverageSqm) - 1e-9).toInt().coerceAtLeast(1)

  val prepAllowancePerSqm: Int
    get() = if (includePrepAndTrim) 20 else 0

  val minTotalSar: Int
    get() = (totalAreaSqm * (material.priceMinSarPerSqm + prepAllowancePerSqm)).roundToInt()

  val maxTotalSar: Int
    get() = (totalAreaSqm * (material.priceMaxSarPerSqm + prepAllowancePerSqm)).roundToInt()

  val isValid: Boolean
    get() = lengthMeters > 0.2 && widthMeters > 0.2 && roomName.isNotBlank()
}

data class TtsUiState(
  val currentUserId: String = "",
  val currentUserEmail: String = "",
  val currentUserDisplayName: String = "",
  val workspaceMode: WorkspaceMode = WorkspaceMode.CUSTOMER,
  val currentTab: AppTab = AppTab.HOME,
  val bagSection: BagSection = BagSection.CART,
  val selectedCity: ServiceCity = ServiceCity.DAMMAM,
  val preferredWindow: DeliveryWindow = DeliveryWindow.EXPRESS_4_5H,
  val searchQuery: String = "",
  val selectedCategory: MarketplaceCategory = MarketplaceCategory.BIRTHDAY_GIFTS,
  val selectedPillarFilter: PillarKind? = null,
  val activeOffering: ServiceOffering? = null,
  val estimatorDraft: EstimatorDraft = EstimatorDraft(),
  val savedEstimates: List<FlooringEstimateEntity> = emptyList(),
  val bagItems: List<RequestBagItemEntity> = emptyList(),
  val userProfile: UserProfile? = null,
  val customerOrders: List<DeliveryOrder> = emptyList(),
  val driverOrders: List<DeliveryOrder> = emptyList(),
  val adminOrders: List<DeliveryOrder> = emptyList(),
  val adminUsers: List<UserProfile> = emptyList(),
  val myCompliance: DriverCompliance? = null,
  val adminCompliances: List<DriverCompliance> = emptyList(),
  val isSubmittingOrder: Boolean = false,
  val isProfileSheetOpen: Boolean = false,
  val cloudError: String? = null,
  val portalUrl: String = TtsCatalog.WEBSITE_URL,
  val portalReloadNonce: Int = 0,
  val snackbarMessage: String? = null,
) {
  val totalBagCount: Int
    get() = bagItems.sumOf { it.quantity }

  val activeCustomerOrdersCount: Int
    get() = customerOrders.count { !it.statusEnum().isTerminal }

  val activeDriverQueueCount: Int
    get() = driverOrders.count { !it.statusEnum().isTerminal }

  val pendingDispatchCount: Int
    get() = adminOrders.count { it.statusEnum() == OrderStatus.PENDING }

  val isBootstrapAdmin: Boolean
    get() = currentUserEmail.equals(TtsCloudRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

  val effectiveRole: UserRole
    get() =
      when {
        isBootstrapAdmin -> UserRole.ADMIN
        userProfile != null && userProfile.active -> userProfile.roleEnum()
        else -> UserRole.CUSTOMER
      }

  val canAccessDriver: Boolean
    get() = effectiveRole == UserRole.DRIVER || effectiveRole == UserRole.ADMIN

  val canAccessAdmin: Boolean
    get() = effectiveRole == UserRole.ADMIN
}

@OptIn(ExperimentalCoroutinesApi::class)
class TtsViewModel(
  private val repository: TtsRepository,
  private val cloudRepository: TtsCloudRepository,
  private val firebaseUser: FirebaseUser,
) : ViewModel() {

  private val currentUserId: String = firebaseUser.uid
  private val currentUserEmail: String = firebaseUser.email.orEmpty()
  private val currentUserDisplayName: String =
    firebaseUser.displayName?.takeIf { it.isNotBlank() }
      ?: currentUserEmail.substringBefore("@").ifBlank { "TTS Member" }

  private val isBootstrapAdmin: Boolean =
    firebaseUser.isEmailVerified &&
      currentUserEmail.equals(TtsCloudRepository.BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true)

  private data class LocalControlState(
    val workspaceMode: WorkspaceMode = WorkspaceMode.CUSTOMER,
    val currentTab: AppTab = AppTab.HOME,
    val bagSection: BagSection = BagSection.CART,
    val searchQuery: String = "",
    val selectedCategory: MarketplaceCategory = MarketplaceCategory.BIRTHDAY_GIFTS,
    val selectedPillarFilter: PillarKind? = null,
    val activeOffering: ServiceOffering? = null,
    val estimatorDraft: EstimatorDraft = EstimatorDraft(),
    val isSubmittingOrder: Boolean = false,
    val isProfileSheetOpen: Boolean = false,
    val cloudError: String? = null,
    val portalUrl: String = TtsCatalog.WEBSITE_URL,
    val portalReloadNonce: Int = 0,
    val snackbarMessage: String? = null,
  )

  private val localState = MutableStateFlow(LocalControlState())

  private sealed interface StreamBox<out T> {
    data class Data<T>(val value: T) : StreamBox<T>
    data class Error(val message: String) : StreamBox<Nothing>
  }

  private fun <T> Flow<T>.toSafeStream(label: String, fallback: T): Flow<StreamBox<T>> =
    this.map<T, StreamBox<T>> { StreamBox.Data(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Stream error ($label)", rootError)
        emit(StreamBox.Error(rootError.localizedMessage ?: "Failed to sync $label"))
      }

  private val profileFlow: StateFlow<StreamBox<UserProfile?>> =
    cloudRepository
      .observeMyProfile(currentUserId)
      .toSafeStream("profile", null)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamBox.Data(null),
      )

  private val customerOrdersFlow: StateFlow<StreamBox<List<DeliveryOrder>>> =
    cloudRepository
      .observeCustomerOrders(currentUserId)
      .toSafeStream("my orders", emptyList())
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamBox.Data(emptyList()),
      )

  private val driverOrdersFlow: StateFlow<StreamBox<List<DeliveryOrder>>> =
    profileFlow
      .map { box ->
        val profile = (box as? StreamBox.Data)?.value
        isBootstrapAdmin || (profile != null && profile.active && profile.roleEnum() in setOf(UserRole.DRIVER, UserRole.ADMIN))
      }
      .distinctUntilChanged()
      .flatMapLatest { allowed ->
        if (!allowed) flowOf(StreamBox.Data(emptyList()))
        else cloudRepository.observeDriverOrders(currentUserId).toSafeStream("driver queue", emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamBox.Data(emptyList()),
      )

  private val adminOrdersFlow: StateFlow<StreamBox<List<DeliveryOrder>>> =
    profileFlow
      .map { box ->
        val profile = (box as? StreamBox.Data)?.value
        isBootstrapAdmin || (profile != null && profile.active && profile.roleEnum() == UserRole.ADMIN)
      }
      .distinctUntilChanged()
      .flatMapLatest { allowed ->
        if (!allowed) flowOf(StreamBox.Data(emptyList()))
        else cloudRepository.observeAllOrdersAdmin().toSafeStream("all orders", emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamBox.Data(emptyList()),
      )

  private val adminUsersFlow: StateFlow<StreamBox<List<UserProfile>>> =
    profileFlow
      .map { box ->
        val profile = (box as? StreamBox.Data)?.value
        isBootstrapAdmin || (profile != null && profile.active && profile.roleEnum() == UserRole.ADMIN)
      }
      .distinctUntilChanged()
      .flatMapLatest { allowed ->
        if (!allowed) flowOf(StreamBox.Data(emptyList()))
        else cloudRepository.observeAllUsersAdmin().toSafeStream("team accounts", emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamBox.Data(emptyList()),
      )

  private val myComplianceFlow: StateFlow<StreamBox<DriverCompliance?>> =
    profileFlow
      .map { box ->
        val profile = (box as? StreamBox.Data)?.value
        isBootstrapAdmin || (profile != null && profile.active && profile.roleEnum() in setOf(UserRole.DRIVER, UserRole.ADMIN))
      }
      .distinctUntilChanged()
      .flatMapLatest { allowed ->
        if (!allowed) flowOf(StreamBox.Data(null))
        else cloudRepository.observeMyCompliance(currentUserId).toSafeStream("driver compliance", null)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamBox.Data(null),
      )

  private val adminCompliancesFlow: StateFlow<StreamBox<List<DriverCompliance>>> =
    profileFlow
      .map { box ->
        val profile = (box as? StreamBox.Data)?.value
        isBootstrapAdmin || (profile != null && profile.active && profile.roleEnum() == UserRole.ADMIN)
      }
      .distinctUntilChanged()
      .flatMapLatest { allowed ->
        if (!allowed) flowOf(StreamBox.Data(emptyList()))
        else cloudRepository.observeAllDriverComplianceAdmin().toSafeStream("ksa records", emptyList())
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = StreamBox.Data(emptyList()),
      )

  private val localStorageFlow =
    combine(
      repository.selectedCity,
      repository.preferredWindow,
      repository.savedEstimates,
      repository.bagItems,
    ) { city, window, estimates, bag ->
      LocalBundle(city, window, estimates, bag)
    }

  private data class LocalBundle(
    val city: ServiceCity,
    val window: DeliveryWindow,
    val estimates: List<FlooringEstimateEntity>,
    val bag: List<RequestBagItemEntity>,
  )

  private val complianceBundleFlow =
    combine(myComplianceFlow, adminCompliancesFlow) { myCompBox, adminCompBox ->
      ComplianceBundle(
        myCompliance = (myCompBox as? StreamBox.Data)?.value,
        adminCompliances = (adminCompBox as? StreamBox.Data)?.value ?: emptyList(),
        error = listOfNotNull(
          (myCompBox as? StreamBox.Error)?.message,
          (adminCompBox as? StreamBox.Error)?.message,
        ).firstOrNull(),
      )
    }

  private data class ComplianceBundle(
    val myCompliance: DriverCompliance?,
    val adminCompliances: List<DriverCompliance>,
    val error: String?,
  )

  private val cloudBundleFlow =
    combine(
      profileFlow,
      customerOrdersFlow,
      driverOrdersFlow,
      adminOrdersFlow,
      adminUsersFlow,
      complianceBundleFlow,
    ) { arr ->
      @Suppress("UNCHECKED_CAST")
      val profileBox = arr[0] as StreamBox<UserProfile?>
      @Suppress("UNCHECKED_CAST")
      val customerBox = arr[1] as StreamBox<List<DeliveryOrder>>
      @Suppress("UNCHECKED_CAST")
      val driverBox = arr[2] as StreamBox<List<DeliveryOrder>>
      @Suppress("UNCHECKED_CAST")
      val adminOrdersBox = arr[3] as StreamBox<List<DeliveryOrder>>
      @Suppress("UNCHECKED_CAST")
      val adminUsersBox = arr[4] as StreamBox<List<UserProfile>>
      val compBundle = arr[5] as ComplianceBundle
      val errors =
        listOfNotNull(
          (profileBox as? StreamBox.Error)?.message,
          (customerBox as? StreamBox.Error)?.message,
          (driverBox as? StreamBox.Error)?.message,
          (adminOrdersBox as? StreamBox.Error)?.message,
          (adminUsersBox as? StreamBox.Error)?.message,
          compBundle.error,
        )
      CloudBundle(
        profile = (profileBox as? StreamBox.Data)?.value,
        customerOrders = (customerBox as? StreamBox.Data)?.value ?: emptyList(),
        driverOrders = (driverBox as? StreamBox.Data)?.value ?: emptyList(),
        adminOrders = (adminOrdersBox as? StreamBox.Data)?.value ?: emptyList(),
        adminUsers = (adminUsersBox as? StreamBox.Data)?.value ?: emptyList(),
        myCompliance = compBundle.myCompliance,
        adminCompliances = compBundle.adminCompliances,
        streamError = errors.firstOrNull(),
      )
    }

  private data class CloudBundle(
    val profile: UserProfile?,
    val customerOrders: List<DeliveryOrder>,
    val driverOrders: List<DeliveryOrder>,
    val adminOrders: List<DeliveryOrder>,
    val adminUsers: List<UserProfile>,
    val myCompliance: DriverCompliance?,
    val adminCompliances: List<DriverCompliance>,
    val streamError: String?,
  )

  val uiState: StateFlow<TtsUiState> =
    combine(localState, localStorageFlow, cloudBundleFlow) { local, disk, cloud ->
      val role =
        when {
          isBootstrapAdmin -> UserRole.ADMIN
          cloud.profile != null && cloud.profile.active -> cloud.profile.roleEnum()
          else -> UserRole.CUSTOMER
        }
      val safeMode =
        when (local.workspaceMode) {
          WorkspaceMode.ADMIN -> if (role == UserRole.ADMIN) WorkspaceMode.ADMIN else WorkspaceMode.CUSTOMER
          WorkspaceMode.DRIVER ->
            if (role == UserRole.DRIVER || role == UserRole.ADMIN) WorkspaceMode.DRIVER
            else WorkspaceMode.CUSTOMER
          WorkspaceMode.CUSTOMER -> WorkspaceMode.CUSTOMER
        }

      TtsUiState(
        currentUserId = currentUserId,
        currentUserEmail = currentUserEmail,
        currentUserDisplayName = cloud.profile?.displayName?.ifBlank { currentUserDisplayName } ?: currentUserDisplayName,
        workspaceMode = safeMode,
        currentTab = local.currentTab,
        bagSection = local.bagSection,
        selectedCity = disk.city,
        preferredWindow = disk.window,
        searchQuery = local.searchQuery,
        selectedCategory = local.selectedCategory,
        selectedPillarFilter = local.selectedPillarFilter,
        activeOffering = local.activeOffering,
        estimatorDraft = local.estimatorDraft,
        savedEstimates = disk.estimates,
        bagItems = disk.bag,
        userProfile = cloud.profile,
        customerOrders = cloud.customerOrders,
        driverOrders = cloud.driverOrders,
        adminOrders = cloud.adminOrders,
        adminUsers = cloud.adminUsers,
        myCompliance = cloud.myCompliance,
        adminCompliances = cloud.adminCompliances,
        isSubmittingOrder = local.isSubmittingOrder,
        isProfileSheetOpen = local.isProfileSheetOpen,
        cloudError = local.cloudError ?: cloud.streamError,
        portalUrl = local.portalUrl,
        portalReloadNonce = local.portalReloadNonce,
        snackbarMessage = local.snackbarMessage,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
      initialValue =
        TtsUiState(
          currentUserId = currentUserId,
          currentUserEmail = currentUserEmail,
          currentUserDisplayName = currentUserDisplayName,
        ),
    )

  init {
    viewModelScope.launch {
      val result = cloudRepository.ensureUserProfile(firebaseUser)
      if (result.isFailure) {
        val msg = result.exceptionOrNull()?.localizedMessage ?: "Failed to initialize account profile."
        localState.update { it.copy(cloudError = msg) }
      }
    }
  }

  fun selectWorkspace(mode: WorkspaceMode) {
    localState.update { it.copy(workspaceMode = mode) }
  }

  fun selectTab(tab: AppTab) {
    localState.update { it.copy(workspaceMode = WorkspaceMode.CUSTOMER, currentTab = tab) }
  }

  fun selectBagSection(section: BagSection) {
    localState.update { it.copy(bagSection = section) }
  }

  fun openOrdersTracking() {
    localState.update {
      it.copy(
        workspaceMode = WorkspaceMode.CUSTOMER,
        currentTab = AppTab.BAG,
        bagSection = BagSection.ORDERS,
      )
    }
  }

  fun setProfileSheetOpen(open: Boolean) {
    localState.update { it.copy(isProfileSheetOpen = open) }
  }

  fun openCategoryInBrowser(category: MarketplaceCategory) {
    localState.update {
      it.copy(
        workspaceMode = WorkspaceMode.CUSTOMER,
        currentTab = AppTab.CATEGORIES,
        selectedCategory = category,
      )
    }
  }

  fun selectCategory(category: MarketplaceCategory) {
    localState.update { it.copy(selectedCategory = category) }
  }

  fun updateSearchQuery(query: String) {
    localState.update { it.copy(searchQuery = query) }
  }

  fun openPortal(url: String = TtsCatalog.WEBSITE_URL) {
    localState.update {
      it.copy(
        workspaceMode = WorkspaceMode.CUSTOMER,
        currentTab = AppTab.PORTAL,
        portalUrl = url,
        portalReloadNonce = it.portalReloadNonce + 1,
        activeOffering = null,
      )
    }
  }

  fun selectCity(city: ServiceCity) {
    viewModelScope.launch { repository.setSelectedCity(city) }
  }

  fun selectWindow(window: DeliveryWindow) {
    viewModelScope.launch { repository.setPreferredWindow(window) }
  }

  fun filterPillar(pillar: PillarKind?) {
    localState.update { it.copy(selectedPillarFilter = pillar) }
  }

  fun openOfferingDetail(offering: ServiceOffering?) {
    localState.update { it.copy(activeOffering = offering) }
  }

  fun addToBag(offering: ServiceOffering) {
    viewModelScope.launch {
      repository.addOrIncrementBag(offering)
      localState.update {
        it.copy(snackbarMessage = "Added \"${offering.title}\" to your Order Bag.")
      }
    }
  }

  fun requestFlooringSurveyFromEstimator() {
    val draft = uiState.value.estimatorDraft
    val surveyOffering = TtsCatalog.offerings.firstOrNull { it.id == "flooring_estimate" } ?: return
    viewModelScope.launch {
      repository.addOrIncrementBag(surveyOffering)
      localState.update {
        it.copy(
          currentTab = AppTab.BAG,
          bagSection = BagSection.CART,
          snackbarMessage =
            "Added Free Survey for ${draft.roomName.ifBlank { "Room" }} (${String.format(java.util.Locale.US, "%.1f", draft.totalAreaSqm)} m²).",
        )
      }
    }
  }

  fun incrementBagItem(offeringId: String) {
    viewModelScope.launch { repository.incrementBagItem(offeringId) }
  }

  fun decrementBagItem(offeringId: String) {
    viewModelScope.launch { repository.decrementBagItem(offeringId) }
  }

  fun removeBagItem(offeringId: String) {
    viewModelScope.launch { repository.removeBagItem(offeringId) }
  }

  fun clearBag() {
    viewModelScope.launch {
      repository.clearBag()
      localState.update { it.copy(snackbarMessage = "Order Bag cleared.") }
    }
  }

  fun placeCustomerOrder(
    customerName: String,
    customerPhone: String,
    address: String,
    notes: String,
    paymentMethod: PaymentMethod,
    codAmountSar: Double,
  ) {
    val state = uiState.value
    if (state.bagItems.isEmpty()) {
      localState.update { it.copy(snackbarMessage = "Add at least one item before placing an order.") }
      return
    }
    if (customerName.trim().isEmpty()) {
      localState.update { it.copy(snackbarMessage = "Please enter customer name.") }
      return
    }
    if (customerPhone.trim().length < 6) {
      localState.update { it.copy(snackbarMessage = "Enter a valid KSA phone number (min 6 digits).") }
      return
    }
    if (address.trim().length < 5) {
      localState.update { it.copy(snackbarMessage = "Enter full district, street & villa/building address.") }
      return
    }

    val orderItems =
      state.bagItems.map { item ->
        OrderLineItem(
          offeringId = item.offeringId,
          title = item.title,
          categoryTitle = item.categoryTitle,
          rateLabel = item.rateLabel,
          quantity = item.quantity,
        )
      }

    viewModelScope.launch {
      localState.update { it.copy(isSubmittingOrder = true, cloudError = null) }
      val result =
        cloudRepository.placeOrder(
          customerName = customerName,
          customerEmail = state.currentUserEmail,
          customerPhone = customerPhone,
          city = state.selectedCity,
          deliveryWindow = state.preferredWindow,
          address = address,
          notes = notes,
          paymentMethod = paymentMethod,
          items = orderItems,
          codAmountSar = codAmountSar,
        )
      if (result.isSuccess) {
        val code = result.getOrNull().orEmpty()
        repository.clearBag()
        // Persist latest phone/address onto profile for next fast checkout
        cloudRepository.updateMyProfile(
          displayName = customerName,
          phone = customerPhone,
          defaultCity = state.selectedCity,
          defaultAddress = address,
          vehicleInfo = state.userProfile?.vehicleInfo.orEmpty(),
        )
        localState.update {
          it.copy(
            isSubmittingOrder = false,
            bagSection = BagSection.ORDERS,
            snackbarMessage =
              if (state.selectedCity.isSameDay) {
                "Order $code placed! Same-day delivery within 4–5 hours."
              } else {
                "Order $code placed for scheduled later delivery."
              },
          )
        }
      } else {
        localState.update {
          it.copy(
            isSubmittingOrder = false,
            snackbarMessage = result.exceptionOrNull()?.localizedMessage ?: "Failed to place order.",
          )
        }
      }
    }
  }

  fun cancelPendingOrder(orderId: String) {
    viewModelScope.launch {
      val result = cloudRepository.cancelPendingOrder(orderId)
      localState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) "Order cancelled."
            else result.exceptionOrNull()?.localizedMessage ?: "Unable to cancel order."
        )
      }
    }
  }

  fun updateMyProfile(
    displayName: String,
    phone: String,
    defaultCity: ServiceCity,
    defaultAddress: String,
    vehicleInfo: String,
  ) {
    viewModelScope.launch {
      val result =
        cloudRepository.updateMyProfile(
          displayName = displayName,
          phone = phone,
          defaultCity = defaultCity,
          defaultAddress = defaultAddress,
          vehicleInfo = vehicleInfo,
        )
      if (result.isSuccess) {
        repository.setSelectedCity(defaultCity)
      }
      localState.update {
        it.copy(
          isProfileSheetOpen = if (result.isSuccess) false else it.isProfileSheetOpen,
          snackbarMessage =
            if (result.isSuccess) "Profile saved."
            else result.exceptionOrNull()?.localizedMessage ?: "Could not save profile.",
        )
      }
    }
  }

  fun driverUpdateOrder(
    orderId: String,
    nextStatus: OrderStatus,
    codCollected: Boolean,
    driverNote: String,
  ) {
    viewModelScope.launch {
      val result = cloudRepository.driverUpdateOrder(orderId, nextStatus, codCollected, driverNote)
      localState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) "Delivery updated: ${nextStatus.label}"
            else result.exceptionOrNull()?.localizedMessage ?: "Failed to update delivery."
        )
      }
    }
  }

  fun adminAssignDriver(
    orderId: String,
    driver: UserProfile?,
    currentStatus: OrderStatus,
  ) {
    viewModelScope.launch {
      val result = cloudRepository.adminAssignDriver(orderId, driver, currentStatus)
      localState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) {
              if (driver == null) "Driver unassigned." else "Assigned to ${driver.displayName}."
            } else {
              result.exceptionOrNull()?.localizedMessage ?: "Failed to assign driver."
            }
        )
      }
    }
  }

  fun adminUpdateOrder(
    orderId: String,
    status: OrderStatus,
    codAmountSar: Double,
    codCollected: Boolean,
    driverNote: String,
  ) {
    viewModelScope.launch {
      val result = cloudRepository.adminUpdateOrder(orderId, status, codAmountSar, codCollected, driverNote)
      localState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) "Order updated to ${status.label}."
            else result.exceptionOrNull()?.localizedMessage ?: "Failed to update order."
        )
      }
    }
  }

  fun adminUpdateUserRole(
    targetUid: String,
    role: UserRole,
    active: Boolean,
    vehicleInfo: String,
  ) {
    viewModelScope.launch {
      val result = cloudRepository.adminUpdateUserRole(targetUid, role, active, vehicleInfo)
      localState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) "Account updated to ${role.label}."
            else result.exceptionOrNull()?.localizedMessage ?: "Failed to update user role."
        )
      }
    }
  }

  fun saveDriverKsaCompliance(
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
  ) {
    viewModelScope.launch {
      val result =
        cloudRepository.upsertDriverComplianceByDriver(
          iqamaNumber = iqamaNumber,
          iqamaExpiryIso = iqamaExpiryIso,
          licenseNumber = licenseNumber,
          licenseType = licenseType,
          licenseExpiryIso = licenseExpiryIso,
          iqamaPhotoBase64 = iqamaPhotoBase64,
        )
      localState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) "KSA License & Iqama submitted for Admin verification."
            else result.exceptionOrNull()?.localizedMessage ?: "Failed to save KSA documents."
        )
      }
    }
  }

  fun adminSaveDriverCompliance(
    targetDriverUid: String,
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
    verificationStatus: KsaVerificationStatus,
    adminNote: String,
  ) {
    viewModelScope.launch {
      val result =
        cloudRepository.adminReviewDriverCompliance(
          targetDriverUid = targetDriverUid,
          iqamaNumber = iqamaNumber,
          iqamaExpiryIso = iqamaExpiryIso,
          licenseNumber = licenseNumber,
          licenseType = licenseType,
          licenseExpiryIso = licenseExpiryIso,
          iqamaPhotoBase64 = iqamaPhotoBase64,
          verificationStatus = verificationStatus,
          adminNote = adminNote,
        )
      localState.update {
        it.copy(
          snackbarMessage =
            if (result.isSuccess) "Driver KSA compliance updated (${verificationStatus.label})."
            else result.exceptionOrNull()?.localizedMessage ?: "Failed to save KSA review."
        )
      }
    }
  }

  fun updateRoomName(value: String) {
    localState.update { it.copy(estimatorDraft = it.estimatorDraft.copy(roomName = value.take(40))) }
  }

  fun selectMaterial(material: FlooringMaterial) {
    localState.update {
      it.copy(
        estimatorDraft =
          it.estimatorDraft.copy(material = material, wastePercent = material.defaultWastePercent)
      )
    }
  }

  private fun sanitizeDecimalInput(raw: String): String {
    val filtered = buildString {
      var dotSeen = false
      for (ch in raw) {
        if (ch.isDigit()) append(ch)
        else if (ch == '.' && !dotSeen) {
          append(ch)
          dotSeen = true
        }
      }
    }
    return filtered.take(6)
  }

  fun updateLength(value: String) {
    val clean = sanitizeDecimalInput(value)
    localState.update { it.copy(estimatorDraft = it.estimatorDraft.copy(lengthInput = clean)) }
  }

  fun updateWidth(value: String) {
    val clean = sanitizeDecimalInput(value)
    localState.update { it.copy(estimatorDraft = it.estimatorDraft.copy(widthInput = clean)) }
  }

  fun applyRoomPreset(roomName: String, length: String, width: String) {
    localState.update {
      it.copy(
        estimatorDraft =
          it.estimatorDraft.copy(roomName = roomName, lengthInput = length, widthInput = width)
      )
    }
  }

  fun updateWastePercent(percent: Int) {
    localState.update { it.copy(estimatorDraft = it.estimatorDraft.copy(wastePercent = percent)) }
  }

  fun togglePrepAndTrim(enabled: Boolean) {
    localState.update {
      it.copy(estimatorDraft = it.estimatorDraft.copy(includePrepAndTrim = enabled))
    }
  }

  fun saveCurrentEstimate() {
    val state = uiState.value
    val draft = state.estimatorDraft
    if (!draft.isValid) {
      localState.update {
        it.copy(snackbarMessage = "Enter a room name and valid dimensions above 0.2 m.")
      }
      return
    }
    viewModelScope.launch {
      repository.saveEstimate(
        FlooringEstimateEntity(
          roomName = draft.roomName.trim(),
          cityName = state.selectedCity.displayName,
          materialName = draft.material.title,
          lengthMeters = draft.lengthMeters,
          widthMeters = draft.widthMeters,
          wastePercent = draft.wastePercent,
          includePrepAndTrim = draft.includePrepAndTrim,
          netAreaSqm = draft.netAreaSqm,
          totalAreaSqm = draft.totalAreaSqm,
          estimatedBoxes = draft.estimatedBoxes,
          minTotalSar = draft.minTotalSar,
          maxTotalSar = draft.maxTotalSar,
        )
      )
      localState.update {
        it.copy(snackbarMessage = "Saved ${draft.roomName.trim()} estimate to your device.")
      }
    }
  }

  fun deleteEstimate(id: Long) {
    viewModelScope.launch {
      repository.deleteEstimate(id)
      localState.update { it.copy(snackbarMessage = "Estimate removed.") }
    }
  }

  fun consumeSnackbar() {
    localState.update { it.copy(snackbarMessage = null) }
  }

  private companion object {
    const val TAG = "TtsVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
