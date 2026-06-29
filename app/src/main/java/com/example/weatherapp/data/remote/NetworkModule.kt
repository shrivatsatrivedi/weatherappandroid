package com.example.weatherapp.data.remote

import com.example.weatherapp.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Tiny hand-rolled "DI" object that builds the Retrofit-backed [WeatherApi].
 *
 * A real production app would use Hilt/Koin, but for a small project a single
 * lazily-created instance keeps things readable while still letting the
 * repository depend on the [WeatherApi] interface rather than Retrofit.
 */
object NetworkModule {

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        // Logs full request/response bodies in debug builds only.
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val okHttpClient = OkHttpClient.Builder()
        .addInterceptor(loggingInterceptor)
        .build()

    val weatherApi: WeatherApi by lazy {
        Retrofit.Builder()
            .baseUrl(WeatherApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApi::class.java)
    }
}
