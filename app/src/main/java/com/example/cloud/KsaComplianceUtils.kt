package com.example.cloud

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class KsaLicenseType(val label: String, val arabicLabel: String) {
  PRIVATE("Private", "خصوصي"),
  PUBLIC_TRANSPORT("Public / Delivery", "نقل عام"),
  LIGHT_TRUCK("Light Transport", "نقل خفيف"),
  MOTORCYCLE("Motorcycle", "دراجة نارية");

  companion object {
    fun fromRaw(raw: String?): KsaLicenseType =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PUBLIC_TRANSPORT
  }
}

enum class KsaVerificationStatus(val label: String) {
  PENDING_REVIEW("Pending Admin Review"),
  APPROVED("Verified Compliant"),
  ACTION_REQUIRED("Action Required");

  companion object {
    fun fromRaw(raw: String?): KsaVerificationStatus =
      entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_REVIEW
  }
}

enum class KsaExpiryHealth {
  VALID,
  EXPIRING_SOON,
  EXPIRED,
  MISSING,
}

data class KsaDateCheckResult(
  val health: KsaExpiryHealth,
  val daysRemaining: Int,
  val statusText: String,
)

object KsaComplianceUtils {
  private val IQAMA_OR_NATIONAL_ID_REGEX = Regex("^[12][0-9]{9}$")
  private val LICENSE_NUMBER_REGEX = Regex("^[0-9]{8,12}$")
  private val ISO_DATE_REGEX = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

  fun isValidSaudiIdOrIqama(input: String): Boolean =
    IQAMA_OR_NATIONAL_ID_REGEX.matches(input.trim())

  fun idKindLabel(input: String): String =
    when {
      input.startsWith("1") -> "Saudi National ID (1xxxxxxxxx)"
      input.startsWith("2") -> "Resident Iqama (2xxxxxxxxx)"
      else -> "Must be 10 digits starting with 1 or 2"
    }

  fun isValidSaudiLicenseNumber(input: String): Boolean =
    LICENSE_NUMBER_REGEX.matches(input.trim())

  fun evaluateExpiryIso(isoDate: String): KsaDateCheckResult {
    val clean = isoDate.trim()
    if (!ISO_DATE_REGEX.matches(clean)) {
      return KsaDateCheckResult(
        health = KsaExpiryHealth.MISSING,
        daysRemaining = -1,
        statusText = "Date required (YYYY-MM-DD)",
      )
    }

    return try {
      val sdf =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
          isLenient = false
          timeZone = TimeZone.getTimeZone("Asia/Riyadh")
        }
      val expiryDate =
        sdf.parse(clean)
          ?: return KsaDateCheckResult(KsaExpiryHealth.MISSING, -1, "Invalid date")

      val expiryCal =
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
          time = expiryDate
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }
      val todayCal =
        Calendar.getInstance(TimeZone.getTimeZone("Asia/Riyadh")).apply {
          set(Calendar.HOUR_OF_DAY, 0)
          set(Calendar.MINUTE, 0)
          set(Calendar.SECOND, 0)
          set(Calendar.MILLISECOND, 0)
        }

      val diffDays = ((expiryCal.timeInMillis - todayCal.timeInMillis) / 86_400_000L).toInt()
      when {
        diffDays <= 0 ->
          KsaDateCheckResult(
            health = KsaExpiryHealth.EXPIRED,
            daysRemaining = diffDays,
            statusText = "EXPIRED — Blocked under KSA law",
          )
        diffDays <= 30 ->
          KsaDateCheckResult(
            health = KsaExpiryHealth.EXPIRING_SOON,
            daysRemaining = diffDays,
            statusText = "Expiring in $diffDays days — Renew soon",
          )
        else ->
          KsaDateCheckResult(
            health = KsaExpiryHealth.VALID,
            daysRemaining = diffDays,
            statusText = "Valid ($diffDays days remaining)",
          )
      }
    } catch (_: Exception) {
      KsaDateCheckResult(KsaExpiryHealth.MISSING, -1, "Invalid date format (YYYY-MM-DD)")
    }
  }

  fun millisToIsoDate(utcMillis: Long): String {
    val sdf =
      SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
      }
    return sdf.format(java.util.Date(utcMillis))
  }

  suspend fun encodePhotoUriToBase64(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
          BitmapFactory.decodeStream(stream, null, bounds)
        }
        val maxDim = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        var sampleSize = 1
        while (maxDim / sampleSize > 900) {
          sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded =
          resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
          } ?: return@withContext null

        val maxSide = max(decoded.width, decoded.height).coerceAtLeast(1)
        val scaled =
          if (maxSide > 760) {
            val scale = 760f / maxSide.toFloat()
            val w = (decoded.width * scale).toInt().coerceAtLeast(1)
            val h = (decoded.height * scale).toInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, w, h, true).also {
              if (it != decoded) decoded.recycle()
            }
          } else {
            decoded
          }

        val baos = ByteArrayOutputStream()
        var quality = 72
        var encoded: String
        do {
          baos.reset()
          scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
          encoded = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
          quality -= 12
        } while (encoded.length > 260_000 && quality >= 30)

        scaled.recycle()
        if (encoded.length in 32..290_000) encoded else null
      }.getOrNull()
    }

  fun decodeBase64ToImageBitmap(base64: String): ImageBitmap? {
    if (base64.length < 32) return null
    return runCatching {
      val bytes = Base64.decode(base64, Base64.DEFAULT)
      BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
    }.getOrNull()
  }
}
