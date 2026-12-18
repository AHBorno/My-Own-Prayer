package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class CityLocation(
  val name: String,
  val country: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneId: String
) {
  val displayName: String get() = "$name, $country"

  companion object {
    val PRESET_CITIES: List<CityLocation>
      get() = PresetCities.ALL_CITIES

    val DEFAULT_CITY: CityLocation
      get() = PresetCities.ALL_CITIES[0] // Makkah
  }
}
