package com.example.cloud

import androidx.annotation.Keep
import com.example.model.DeliveryWindow
import com.example.model.ServiceCity
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class UserRole(val label: String) {
  CUSTOMER("Customer"),
  DRIVER("Delivery Man"),
  ADMIN("Admin");

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
  }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
  PENDING("Pending Dispatch", 0),
  ASSIGNED("Driver Assigned", 1),
  PICKED_UP("Picked Up", 2),
  OUT_FOR_DELIVERY("Out for Delivery", 3),
  DELIVERED("Delivered", 4),
  CANCELLED("Cancelled", -1);

  val isTerminal: Boolean
    get() = this == DELIVERED || this == CANCELLED

  companion object {
    fun fromRaw(raw: String?): OrderStatus =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
  }
}

enum class PaymentMethod(val label: String) {
  COD("Cash on Delivery"),
  ONLINE("Online / Card");

  companion object {
    fun fromRaw(raw: String?): PaymentMethod =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COD
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val docId: String = "",
  val uid: String = "",
  val email: String = "",
  val displayName: String = "",
  val phone: String = "",
  val defaultCity: String = ServiceCity.DAMMAM.name,
  val defaultAddress: String = "",
  val role: String = UserRole.CUSTOMER.name,
  val active: Boolean = true,
  val vehicleInfo: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun roleEnum(): UserRole = UserRole.fromRaw(role)

  fun cityEnum(): ServiceCity = ServiceCity.fromRaw(defaultCity)
}

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
  val offeringId: String = "",
  val title: String = "",
  val categoryTitle: String = "",
  val rateLabel: String = "",
  val quantity: Int = 1,
)

@Keep
@IgnoreExtraProperties
data class DeliveryOrder(
  @DocumentId val id: String = "",
  val orderCode: String = "",
  val customerId: String = "",
  val customerName: String = "",
  val customerEmail: String = "",
  val customerPhone: String = "",
  val city: String = ServiceCity.DAMMAM.name,
  val sameDay: Boolean = true,
  val slaLabel: String = "Same-Day • 4–5 Hours",
  val deliveryWindow: String = DeliveryWindow.EXPRESS_4_5H.name,
  val address: String = "",
  val notes: String = "",
  val paymentMethod: String = PaymentMethod.COD.name,
  val items: List<OrderLineItem> = emptyList(),
  val itemCount: Int = 1,
  val codAmountSar: Double = 0.0,
  val codCollected: Boolean = false,
  val status: String = OrderStatus.PENDING.name,
  val assignedDriverId: String = "",
  val assignedDriverName: String = "",
  val assignedDriverPhone: String = "",
  val driverNote: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
  @ServerTimestamp val deliveredAt: Timestamp? = null,
) {
  fun statusEnum(): OrderStatus = OrderStatus.fromRaw(status)

  fun cityEnum(): ServiceCity = ServiceCity.fromRaw(city)

  fun windowEnum(): DeliveryWindow = DeliveryWindow.fromRaw(deliveryWindow)

  fun paymentEnum(): PaymentMethod = PaymentMethod.fromRaw(paymentMethod)
}

@Keep
@IgnoreExtraProperties
data class DriverCompliance(
  @DocumentId val id: String = "",
  val driverId: String = "",
  val iqamaNumber: String = "",
  val iqamaExpiryIso: String = "",
  val licenseNumber: String = "",
  val licenseType: String = KsaLicenseType.PUBLIC_TRANSPORT.name,
  val licenseExpiryIso: String = "",
  val iqamaPhotoBase64: String = "",
  val verificationStatus: String = KsaVerificationStatus.PENDING_REVIEW.name,
  val adminNote: String = "",
  val verifiedByUid: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  fun licenseTypeEnum(): KsaLicenseType = KsaLicenseType.fromRaw(licenseType)

  fun verificationEnum(): KsaVerificationStatus = KsaVerificationStatus.fromRaw(verificationStatus)

  fun iqamaCheck(): KsaDateCheckResult = KsaComplianceUtils.evaluateExpiryIso(iqamaExpiryIso)

  fun licenseCheck(): KsaDateCheckResult = KsaComplianceUtils.evaluateExpiryIso(licenseExpiryIso)

  fun hasExpiredDocument(): Boolean =
    iqamaCheck().health == KsaExpiryHealth.EXPIRED || licenseCheck().health == KsaExpiryHealth.EXPIRED

  fun hasExpiringSoonDocument(): Boolean =
    iqamaCheck().health == KsaExpiryHealth.EXPIRING_SOON || licenseCheck().health == KsaExpiryHealth.EXPIRING_SOON

  fun isLegallyClearedForDispatch(): Boolean =
    verificationEnum() == KsaVerificationStatus.APPROVED &&
      !hasExpiredDocument() &&
      iqamaCheck().health != KsaExpiryHealth.MISSING &&
      licenseCheck().health != KsaExpiryHealth.MISSING &&
      iqamaPhotoBase64.length >= 32
}

