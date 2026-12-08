package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.DeliveryWindow
import com.example.model.ServiceCity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tts_preferences")

class UserPreferencesRepository(private val context: Context) {
  private object Keys {
    val SELECTED_CITY = stringPreferencesKey("selected_city")
    val PREFERRED_WINDOW = stringPreferencesKey("preferred_window")
  }

  val selectedCity: Flow<ServiceCity> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.SELECTED_CITY]
      ServiceCity.entries.firstOrNull { it.name == raw } ?: ServiceCity.DHAHRAN
    }

  val preferredWindow: Flow<DeliveryWindow> =
    context.dataStore.data.map { prefs ->
      val raw = prefs[Keys.PREFERRED_WINDOW]
      DeliveryWindow.entries.firstOrNull { it.name == raw } ?: DeliveryWindow.EXPRESS_4_5H
    }

  suspend fun setCity(city: ServiceCity) {
    context.dataStore.edit { prefs -> prefs[Keys.SELECTED_CITY] = city.name }
  }

  suspend fun setPreferredWindow(window: DeliveryWindow) {
    context.dataStore.edit { prefs -> prefs[Keys.PREFERRED_WINDOW] = window.name }
  }
}
