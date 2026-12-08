package com.example.cloud

import android.content.Context
import com.example.R
import com.example.model.DeliveryWindow
import com.example.model.ServiceCity
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class TtsCloudRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  companion object {
    const val BOOTSTRAPPED_ADMIN_EMAIL = "atikhasan.44277@gmail.com"
  }

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun unwrapStreamError(
    error: Throwable,
    op: OperationType,
    path: String,
    expectedUid: String? = null,
  ) {
    val firestoreError =
      generateSequence(error) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val ex = firestoreError ?: (error as? Exception)
    if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
      handleFirestoreError(ex, op, path)
    }
  }

  suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
    val path = "users/${user.uid}"
    return try {
      val docRef = db.collection("users").document(user.uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val isBootstrapAdmin =
          user.isEmailVerified &&
            user.email?.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) == true
        val safeEmail = (user.email ?: "user@ttsksa.com").trim().take(120).ifBlank { "user@ttsksa.com" }
        val safeName =
          (user.displayName ?: safeEmail.substringBefore("@"))
            .trim()
            .take(80)
            .ifBlank { "TTS Member" }
        val payload =
          mapOf(
            "uid" to user.uid,
            "email" to safeEmail,
            "displayName" to safeName,
            "phone" to (user.phoneNumber ?: "").take(25),
            "defaultCity" to ServiceCity.DAMMAM.name,
            "defaultAddress" to "",
            "role" to if (isBootstrapAdmin) UserRole.ADMIN.name else UserRole.CUSTOMER.name,
            "active" to true,
            "vehicleInfo" to if (isBootstrapAdmin) "Operations HQ • Eastern Province" else "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  fun observeMyProfile(uid: String): Flow<UserProfile?> = flow {
    require(uid.isNotBlank()) { "Authenticated UID is required" }
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          unwrapStreamError(error, OperationType.GET, path, uid)
          throw error
        }
    )
  }

  fun observeCustomerOrders(uid: String): Flow<List<DeliveryOrder>> = flow {
    require(uid.isNotBlank()) { "Authenticated UID is required" }
    val path = "orders"
    emitAll(
      db.collection("orders")
        .whereEqualTo("customerId", uid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(DeliveryOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          unwrapStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeDriverOrders(driverUid: String): Flow<List<DeliveryOrder>> = flow {
    require(driverUid.isNotBlank()) { "Authenticated driver UID is required" }
    val path = "orders"
    emitAll(
      db.collection("orders")
        .whereEqualTo("assignedDriverId", driverUid)
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(DeliveryOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          unwrapStreamError(error, OperationType.LIST, path, driverUid)
          throw error
        }
    )
  }

  fun observeAllOrdersAdmin(): Flow<List<DeliveryOrder>> = flow {
    val uid = requireUserId()
    val path = "orders"
    emitAll(
      db.collection("orders")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(DeliveryOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
        }
        .catch { error ->
          unwrapStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeAllUsersAdmin(): Flow<List<UserProfile>> = flow {
    val uid = requireUserId()
    val path = "users"
    emitAll(
      db.collection("users")
        .snapshots()
        .map { snapshot ->
          snapshot
            .toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .sortedBy { it.displayName.lowercase() }
        }
        .catch { error ->
          unwrapStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  fun observeMyCompliance(driverUid: String): Flow<DriverCompliance?> = flow {
    require(driverUid.isNotBlank()) { "Authenticated driver UID is required" }
    val path = "driver_compliance/$driverUid"
    emitAll(
      db.collection("driver_compliance")
        .document(driverUid)
        .snapshots()
        .map { snapshot ->
          if (!snapshot.exists()) null
          else snapshot.toObject(DriverCompliance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          unwrapStreamError(error, OperationType.GET, path, driverUid)
          throw error
        }
    )
  }

  fun observeAllDriverComplianceAdmin(): Flow<List<DriverCompliance>> = flow {
    val uid = requireUserId()
    val path = "driver_compliance"
    emitAll(
      db.collection("driver_compliance")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(DriverCompliance::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          unwrapStreamError(error, OperationType.LIST, path, uid)
          throw error
        }
    )
  }

  suspend fun updateMyProfile(
    displayName: String,
    phone: String,
    defaultCity: ServiceCity,
    defaultAddress: String,
    vehicleInfo: String,
  ): Result<Unit> {
    var path = "users/unauthenticated"
    return try {
      val uid = requireUserId()
      path = "users/$uid"
      val cleanName = displayName.trim().take(80)
      require(cleanName.isNotEmpty()) { "Display name is required." }
      val cleanPhone = phone.trim().take(25)
      val cleanAddress = defaultAddress.trim().take(250)
      val cleanVehicle = vehicleInfo.trim().take(100)

      db.collection("users")
        .document(uid)
        .update(
          mapOf(
            "displayName" to cleanName,
            "phone" to cleanPhone,
            "defaultCity" to defaultCity.name,
            "defaultAddress" to cleanAddress,
            "vehicleInfo" to cleanVehicle,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun placeOrder(
    customerName: String,
    customerEmail: String,
    customerPhone: String,
    city: ServiceCity,
    deliveryWindow: DeliveryWindow,
    address: String,
    notes: String,
    paymentMethod: PaymentMethod,
    items: List<OrderLineItem>,
    codAmountSar: Double,
  ): Result<String> {
    var path = "orders"
    return try {
      val uid = requireUserId()
      val cleanName = customerName.trim().take(80)
      val cleanPhone = customerPhone.trim().take(25)
      val cleanAddress = address.trim().take(300)
      val cleanNotes = notes.trim().take(300)
      val cleanEmail = customerEmail.trim().take(120)
      require(cleanName.isNotEmpty()) { "Please enter customer name." }
      require(cleanPhone.length >= 6) { "Please enter a valid contact phone number (min 6 digits)." }
      require(cleanAddress.length >= 5) { "Please enter full street/district delivery address." }
      require(items.isNotEmpty()) { "Your order bag is empty." }

      val boundedItems = items.take(30)
      val itemCount = boundedItems.sumOf { it.quantity.coerceAtLeast(1) }.coerceIn(1, 200)
      val safeAmount = codAmountSar.coerceIn(0.0, 100000.0)
      val docRef = db.collection("orders").document()
      path = docRef.path
      val orderCode = "TTS-${Random.nextInt(100000, 999999)}"

      val itemMaps =
        boundedItems.map { item ->
          mapOf(
            "offeringId" to item.offeringId,
            "title" to item.title,
            "categoryTitle" to item.categoryTitle,
            "rateLabel" to item.rateLabel,
            "quantity" to item.quantity.coerceAtLeast(1),
          )
        }

      val payload =
        mapOf(
          "orderCode" to orderCode,
          "customerId" to uid,
          "customerName" to cleanName,
          "customerEmail" to cleanEmail,
          "customerPhone" to cleanPhone,
          "city" to city.name,
          "sameDay" to city.isSameDay,
          "slaLabel" to city.deliveryEta,
          "deliveryWindow" to deliveryWindow.name,
          "address" to cleanAddress,
          "notes" to cleanNotes,
          "paymentMethod" to paymentMethod.name,
          "items" to itemMaps,
          "itemCount" to itemCount,
          "codAmountSar" to safeAmount,
          "codCollected" to false,
          "status" to OrderStatus.PENDING.name,
          "assignedDriverId" to "",
          "assignedDriverName" to "",
          "assignedDriverPhone" to "",
          "driverNote" to "",
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      docRef.set(payload).await()
      Result.success(orderCode)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun cancelPendingOrder(orderId: String, reason: String = "Cancelled by customer"): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      require(orderId.isNotBlank()) { "Order ID is required." }
      db.collection("orders")
        .document(orderId)
        .update(
          mapOf(
            "status" to OrderStatus.CANCELLED.name,
            "notes" to reason.trim().take(300),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun driverUpdateOrder(
    orderId: String,
    newStatus: OrderStatus,
    codCollected: Boolean,
    driverNote: String,
  ): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      require(orderId.isNotBlank()) { "Order ID is required." }
      val updates = mutableMapOf<String, Any>(
        "status" to newStatus.name,
        "codCollected" to codCollected,
        "driverNote" to driverNote.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (newStatus == OrderStatus.DELIVERED) {
        updates["deliveredAt"] = FieldValue.serverTimestamp()
      }
      db.collection("orders").document(orderId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminAssignDriver(
    orderId: String,
    driver: UserProfile?,
    currentStatus: OrderStatus,
  ): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      require(orderId.isNotBlank()) { "Order ID is required." }
      val nextStatus =
        when {
          driver == null && currentStatus == OrderStatus.ASSIGNED -> OrderStatus.PENDING
          driver != null && currentStatus == OrderStatus.PENDING -> OrderStatus.ASSIGNED
          else -> currentStatus
        }
      db.collection("orders")
        .document(orderId)
        .update(
          mapOf(
            "assignedDriverId" to (driver?.uid ?: ""),
            "assignedDriverName" to (driver?.displayName?.take(80) ?: ""),
            "assignedDriverPhone" to (driver?.phone?.take(25) ?: ""),
            "status" to nextStatus.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateOrder(
    orderId: String,
    status: OrderStatus,
    codAmountSar: Double,
    codCollected: Boolean,
    driverNote: String,
  ): Result<Unit> {
    val path = "orders/$orderId"
    return try {
      requireUserId()
      require(orderId.isNotBlank()) { "Order ID is required." }
      val updates = mutableMapOf<String, Any>(
        "status" to status.name,
        "codAmountSar" to codAmountSar.coerceIn(0.0, 100000.0),
        "codCollected" to codCollected,
        "driverNote" to driverNote.trim().take(300),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      if (status == OrderStatus.DELIVERED) {
        updates["deliveredAt"] = FieldValue.serverTimestamp()
      }
      db.collection("orders").document(orderId).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun adminUpdateUserRole(
    targetUid: String,
    role: UserRole,
    active: Boolean,
    vehicleInfo: String,
  ): Result<Unit> {
    val path = "users/$targetUid"
    return try {
      requireUserId()
      require(targetUid.isNotBlank()) { "User ID is required." }
      db.collection("users")
        .document(targetUid)
        .update(
          mapOf(
            "role" to role.name,
            "active" to active,
            "vehicleInfo" to vehicleInfo.trim().take(100),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun upsertDriverComplianceByDriver(
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
  ): Result<Unit> {
    var path = "driver_compliance/unauthenticated"
    return try {
      val uid = requireUserId()
      path = "driver_compliance/$uid"
      val cleanIqama = iqamaNumber.trim()
      val cleanIqamaExp = iqamaExpiryIso.trim()
      val cleanLicense = licenseNumber.trim()
      val cleanLicenseExp = licenseExpiryIso.trim()
      require(KsaComplianceUtils.isValidSaudiIdOrIqama(cleanIqama)) {
        "Saudi Iqama/National ID must be 10 digits starting with 1 or 2."
      }
      require(KsaComplianceUtils.isValidSaudiLicenseNumber(cleanLicense)) {
        "Saudi Driving License number must be 8 to 12 digits."
      }
      require(KsaComplianceUtils.evaluateExpiryIso(cleanIqamaExp).health != KsaExpiryHealth.MISSING) {
        "Enter valid Iqama expiry date in YYYY-MM-DD format."
      }
      require(KsaComplianceUtils.evaluateExpiryIso(cleanLicenseExp).health != KsaExpiryHealth.MISSING) {
        "Enter valid Driving License expiry date in YYYY-MM-DD format."
      }
      require(iqamaPhotoBase64.length in 32..300000) {
        "Please attach a clear Iqama photo before saving."
      }

      val docRef = db.collection("driver_compliance").document(uid)
      val exists = docRef.get().await().exists()
      if (!exists) {
        docRef
          .set(
            mapOf(
              "driverId" to uid,
              "iqamaNumber" to cleanIqama,
              "iqamaExpiryIso" to cleanIqamaExp,
              "licenseNumber" to cleanLicense,
              "licenseType" to licenseType.name,
              "licenseExpiryIso" to cleanLicenseExp,
              "iqamaPhotoBase64" to iqamaPhotoBase64,
              "verificationStatus" to KsaVerificationStatus.PENDING_REVIEW.name,
              "adminNote" to "",
              "verifiedByUid" to "",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "iqamaNumber" to cleanIqama,
              "iqamaExpiryIso" to cleanIqamaExp,
              "licenseNumber" to cleanLicense,
              "licenseType" to licenseType.name,
              "licenseExpiryIso" to cleanLicenseExp,
              "iqamaPhotoBase64" to iqamaPhotoBase64,
              "verificationStatus" to KsaVerificationStatus.PENDING_REVIEW.name,
              "verifiedByUid" to "",
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun adminReviewDriverCompliance(
    targetDriverUid: String,
    iqamaNumber: String,
    iqamaExpiryIso: String,
    licenseNumber: String,
    licenseType: KsaLicenseType,
    licenseExpiryIso: String,
    iqamaPhotoBase64: String,
    verificationStatus: KsaVerificationStatus,
    adminNote: String,
  ): Result<Unit> {
    val path = "driver_compliance/$targetDriverUid"
    return try {
      val adminUid = requireUserId()
      require(targetDriverUid.isNotBlank()) { "Driver UID is required." }
      val cleanIqama = iqamaNumber.trim()
      val cleanIqamaExp = iqamaExpiryIso.trim()
      val cleanLicense = licenseNumber.trim()
      val cleanLicenseExp = licenseExpiryIso.trim()
      require(KsaComplianceUtils.isValidSaudiIdOrIqama(cleanIqama)) {
        "Saudi Iqama/National ID must be 10 digits starting with 1 or 2."
      }
      require(KsaComplianceUtils.isValidSaudiLicenseNumber(cleanLicense)) {
        "Saudi Driving License number must be 8 to 12 digits."
      }
      require(KsaComplianceUtils.evaluateExpiryIso(cleanIqamaExp).health != KsaExpiryHealth.MISSING) {
        "Enter valid Iqama expiry date in YYYY-MM-DD format."
      }
      require(KsaComplianceUtils.evaluateExpiryIso(cleanLicenseExp).health != KsaExpiryHealth.MISSING) {
        "Enter valid Driving License expiry date in YYYY-MM-DD format."
      }
      require(iqamaPhotoBase64.length in 32..300000) {
        "Iqama photo is required (tap Select Iqama Photo)."
      }

      val docRef = db.collection("driver_compliance").document(targetDriverUid)
      val exists = docRef.get().await().exists()
      val cleanNote = adminNote.trim().take(250)
      val verifier = if (verificationStatus == KsaVerificationStatus.APPROVED) adminUid else ""

      if (!exists) {
        docRef
          .set(
            mapOf(
              "driverId" to targetDriverUid,
              "iqamaNumber" to cleanIqama,
              "iqamaExpiryIso" to cleanIqamaExp,
              "licenseNumber" to cleanLicense,
              "licenseType" to licenseType.name,
              "licenseExpiryIso" to cleanLicenseExp,
              "iqamaPhotoBase64" to iqamaPhotoBase64,
              "verificationStatus" to verificationStatus.name,
              "adminNote" to cleanNote,
              "verifiedByUid" to verifier,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .update(
            mapOf(
              "iqamaNumber" to cleanIqama,
              "iqamaExpiryIso" to cleanIqamaExp,
              "licenseNumber" to cleanLicense,
              "licenseType" to licenseType.name,
              "licenseExpiryIso" to cleanLicenseExp,
              "iqamaPhotoBase64" to iqamaPhotoBase64,
              "verificationStatus" to verificationStatus.name,
              "adminNote" to cleanNote,
              "verifiedByUid" to verifier,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }
}
