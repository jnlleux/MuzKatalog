package kz.student.muzkatalog.data.remote

import kz.student.muzkatalog.BuildConfig
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * OkHttp + Retrofit баптауы бір жерде (13-дәріс).
 */
object NetworkModule {

    private const val BASE_URL = "https://itunes.apple.com/"

    fun createApi(): ItunesApi {
        val logging = HttpLoggingInterceptor().apply {
            // Релизде сұраныстар Logcat-қа шықпауы керек
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        val client = OkHttpClient.Builder()
            // Желі баяу болса, 15 секундтан кейін IOException (SocketTimeoutException)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ItunesApi::class.java)
    }
}
