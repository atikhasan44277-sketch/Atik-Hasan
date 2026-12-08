package com.example

import com.example.cloud.DriverCompliance
import com.example.cloud.KsaComplianceUtils
import com.example.cloud.KsaExpiryHealth
import com.example.cloud.KsaVerificationStatus
import com.example.model.FlooringMaterial
import com.example.ui.EstimatorDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun estimatorDraft_calculatesAreaBoxesAndRange() {
    val draft =
      EstimatorDraft(
        roomName = "Majlis",
        material = FlooringMaterial.LVP,
        lengthInput = "6.0",
        widthInput = "4.0",
        wastePercent = 10,
        includePrepAndTrim = true,
      )

    assertEquals(24.0, draft.netAreaSqm, 0.001)
    assertEquals(26.4, draft.totalAreaSqm, 0.001)
    assertEquals(11, draft.estimatedBoxes)
    assertTrue(draft.minTotalSar > 0)
    assertTrue(draft.maxTotalSar > draft.minTotalSar)
    assertTrue(draft.isValid)
  }

  @Test
  fun ksaComplianceUtils_validatesSaudiIdsAndLicenses() {
    // 10 digits starting with 1 (Saudi National ID) or 2 (Resident Iqama)
    assertTrue(KsaComplianceUtils.isValidSaudiIdOrIqama("2123456789"))
    assertTrue(KsaComplianceUtils.isValidSaudiIdOrIqama("1098765432"))
    assertFalse(KsaComplianceUtils.isValidSaudiIdOrIqama("3123456789"))
    assertFalse(KsaComplianceUtils.isValidSaudiIdOrIqama("212345678"))
    assertFalse(KsaComplianceUtils.isValidSaudiIdOrIqama("212345678A"))

    // 8 to 12 digits Saudi Traffic Department license number
    assertTrue(KsaComplianceUtils.isValidSaudiLicenseNumber("1045678901"))
    assertTrue(KsaComplianceUtils.isValidSaudiLicenseNumber("12345678"))
    assertFalse(KsaComplianceUtils.isValidSaudiLicenseNumber("1234567"))
    assertFalse(KsaComplianceUtils.isValidSaudiLicenseNumber("1234567890123"))
    assertFalse(KsaComplianceUtils.isValidSaudiLicenseNumber("AB12345678"))
  }

  @Test
  fun ksaComplianceUtils_evaluatesExpiryDatesAndDispatchClearance() {
    assertEquals(KsaExpiryHealth.MISSING, KsaComplianceUtils.evaluateExpiryIso("").health)
    assertEquals(KsaExpiryHealth.MISSING, KsaComplianceUtils.evaluateExpiryIso("2026-13-45").health)
    assertEquals(KsaExpiryHealth.EXPIRED, KsaComplianceUtils.evaluateExpiryIso("2020-01-01").health)
    assertEquals(KsaExpiryHealth.VALID, KsaComplianceUtils.evaluateExpiryIso("2035-12-31").health)

    val validDoc =
      DriverCompliance(
        driverId = "driver_1",
        iqamaNumber = "2123456789",
        iqamaExpiryIso = "2035-12-31",
        licenseNumber = "1098765432",
        licenseExpiryIso = "2035-12-31",
        iqamaPhotoBase64 = "A".repeat(64),
        verificationStatus = KsaVerificationStatus.APPROVED.name,
      )
    assertTrue(validDoc.isLegallyClearedForDispatch())

    val expiredLicenseDoc = validDoc.copy(licenseExpiryIso = "2020-05-01")
    assertTrue(expiredLicenseDoc.hasExpiredDocument())
    assertFalse(expiredLicenseDoc.isLegallyClearedForDispatch())

    val pendingDoc = validDoc.copy(verificationStatus = KsaVerificationStatus.PENDING_REVIEW.name)
    assertFalse(pendingDoc.isLegallyClearedForDispatch())
  }
}
