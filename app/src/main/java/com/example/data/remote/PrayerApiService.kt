package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class AladhanApiResponse(
  val code: Int,
  val status: String,
  val data: AladhanData?
)

@JsonClass(generateAdapter = true)
data class AladhanData(
  val timings: AladhanTimings?,
  val date: AladhanDate?
)

@JsonClass(generateAdapter = true)
data class AladhanTimings(
  @Json(name = "Fajr") val fajr: String?,
  @Json(name = "Sunrise") val sunrise: String?,
  @Json(name = "Dhuhr") val dhuhr: String?,
  @Json(name = "Asr") val asr: String?,
  @Json(name = "Maghrib") val maghrib: String?,
  @Json(name = "Isha") val isha: String?
)

@JsonClass(generateAdapter = true)
data class AladhanDate(
  val readable: String?,
  val timestamp: String?,
  val hijri: AladhanHijri? = null
)

@JsonClass(generateAdapter = true)
data class AladhanHijri(
  val date: String? = null,
  val day: String? = null,
  val month: AladhanHijriMonth? = null,
  val year: String? = null
)

@JsonClass(generateAdapter = true)
data class AladhanHijriMonth(
  val number: Int? = null,
  val en: String? = null,
  val ar: String? = null
)

interface PrayerApiService {
  @GET("v1/timingsByCity")
  suspend fun getTimingsByCity(
    @Query("city") city: String,
    @Query("country") country: String,
    @Query("method") method: Int = 1, // 1 = University of Islamic Sciences, Karachi
    @Query("school") school: Int = 1, // 1 = Hanafi (Default)
    @Query("calendarMethod") calendarMethod: String = "HJCoSA"
  ): AladhanApiResponse

  @GET("v1/timings/{timestamp}")
  suspend fun getTimingsByCoordinates(
    @Path("timestamp") timestamp: Long,
    @Query("latitude") latitude: Double,
    @Query("longitude") longitude: Double,
    @Query("method") method: Int = 1,
    @Query("school") school: Int = 1, // 1 = Hanafi (Default)
    @Query("calendarMethod") calendarMethod: String = "HJCoSA"
  ): AladhanApiResponse

  companion object {
    private const val BASE_URL = "https://api.aladhan.com/"

    val sharedOkHttpClient: OkHttpClient by lazy {
      OkHttpClient.Builder()
        .addInterceptor(com.example.util.DataSaverManager.DataSaverInterceptor(com.example.PrayerApplication.instance))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()
    }

    private val sharedMoshi: Moshi by lazy {
      Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    }

    private val sharedRetrofit: Retrofit by lazy {
      Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(sharedOkHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(sharedMoshi))
        .build()
    }

    val instance: PrayerApiService by lazy {
      sharedRetrofit.create(PrayerApiService::class.java)
    }

    /**
     * Returns an AlAdhan `calendarMethod` ONLY when it represents genuine local moon-sighting
     * or official national Hijri authority for [country]. Returns `null` for all other regions
     * so Saudi `HJCoSA` announcements are never mistakenly copied as another country's local date.
     */
    fun getLocalCalendarMethodIfAuthoritative(country: String): String? {
      val c = country.trim().lowercase(java.util.Locale.US)
      return when {
        c.contains("saudi") || c.contains("arabia") ||
          c.contains("emirates") || c.contains("dubai") || c.contains("uae") ||
          c.contains("qatar") || c.contains("kuwait") || c.contains("bahrain") ||
          c.contains("yemen") || c.contains("palestine") || c.contains("jordan") -> "HJCoSA"
        c.contains("turkey") || c.contains("türkiye") || c.contains("turkiye") ||
          c.contains("azerbaijan") -> "DIYANET"
        else -> null
      }
    }

    fun getAladhanMethodForCountry(country: String): Int {
      val c = country.trim().lowercase(java.util.Locale.US)
      return when {
        c.contains("bangladesh") || c.contains("pakistan") || c.contains("india") ||
          c.contains("afghanistan") || c.contains("sri lanka") || c.contains("nepal") -> 1 // Karachi
        c.contains("saudi") -> 4 // Umm Al-Qura
        c.contains("egypt") || c.contains("morocco") || c.contains("algeria") ||
          c.contains("tunisia") || c.contains("libya") || c.contains("sudan") ||
          c.contains("somalia") || c.contains("yemen") || c.contains("syria") ||
          c.contains("lebanon") || c.contains("jordan") || c.contains("palestine") ||
          c.contains("iraq") -> 5 // Egyptian General Authority
        c.contains("kuwait") -> 9 // Kuwait
        c.contains("qatar") -> 10 // Qatar
        c.contains("emirates") || c.contains("dubai") || c.contains("uae") ||
          c.contains("oman") -> 8 // Gulf
        c.contains("turkey") || c.contains("türkiye") || c.contains("turkiye") -> 13 // Diyanet
        c.contains("singapore") || c.contains("malaysia") || c.contains("indonesia") ||
          c.contains("brunei") || c.contains("thailand") || c.contains("philippines") -> 11 // Singapore / Majlis Ugama Islam
        c.contains("united states") || c.contains("usa") || c.contains("canada") -> 2 // ISNA
        else -> 3 // Muslim World League
      }
    }

    fun create(): PrayerApiService = instance
  }
}
