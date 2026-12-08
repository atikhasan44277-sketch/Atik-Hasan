package com.example.data

import com.example.model.DeliveryWindow
import com.example.model.ServiceCity
import com.example.model.ServiceOffering
import kotlinx.coroutines.flow.Flow

class TtsRepository(
  private val estimateDao: FlooringEstimateDao,
  private val requestBagDao: RequestBagDao,
  private val preferencesRepository: UserPreferencesRepository,
) {
  val savedEstimates: Flow<List<FlooringEstimateEntity>> = estimateDao.observeAll()
  val bagItems: Flow<List<RequestBagItemEntity>> = requestBagDao.observeBag()
  val selectedCity: Flow<ServiceCity> = preferencesRepository.selectedCity
  val preferredWindow: Flow<DeliveryWindow> = preferencesRepository.preferredWindow

  suspend fun saveEstimate(entity: FlooringEstimateEntity): Long = estimateDao.insert(entity)

  suspend fun deleteEstimate(id: Long) = estimateDao.deleteById(id)

  suspend fun addOrIncrementBag(offering: ServiceOffering) {
    val existing = requestBagDao.getById(offering.id)
    if (existing != null) {
      requestBagDao.upsert(existing.copy(quantity = existing.quantity + 1))
    } else {
      requestBagDao.upsert(
        RequestBagItemEntity(
          offeringId = offering.id,
          title = offering.title,
          categoryTitle = offering.category.title,
          rateLabel = offering.rateLabel,
          quantity = 1,
        )
      )
    }
  }

  suspend fun incrementBagItem(offeringId: String) {
    val existing = requestBagDao.getById(offeringId) ?: return
    requestBagDao.upsert(existing.copy(quantity = existing.quantity + 1))
  }

  suspend fun decrementBagItem(offeringId: String) {
    val existing = requestBagDao.getById(offeringId) ?: return
    if (existing.quantity <= 1) {
      requestBagDao.deleteById(offeringId)
    } else {
      requestBagDao.upsert(existing.copy(quantity = existing.quantity - 1))
    }
  }

  suspend fun removeBagItem(offeringId: String) = requestBagDao.deleteById(offeringId)

  suspend fun clearBag() = requestBagDao.clearAll()

  suspend fun setSelectedCity(city: ServiceCity) = preferencesRepository.setCity(city)

  suspend fun setPreferredWindow(window: DeliveryWindow) =
    preferencesRepository.setPreferredWindow(window)
}
