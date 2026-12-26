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

    private const val ITUNES_URL = "https://itunes.apple.com/"
    private const val JAMENDO_URL = "https://api.jamendo.com/"
    private const val YOUTUBE_URL = "https://www.googleapis.com/"
    private const val LRCLIB_URL = "https://lrclib.net/"

    /** Бір клиент бәріне ортақ: API сұраныстары да, музыка жүктеу де бір қосылыс қорын қолданады. */
    fun createClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // Релизде сұраныстар Logcat-қа шықпауы керек
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        return OkHttpClient.Builder()
            // Желі баяу болса, 15 секундтан кейін IOException (SocketTimeoutException)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    fun createItunesApi(client: OkHttpClient): ItunesApi =
        retrofit(ITUNES_URL, client).create(ItunesApi::class.java)

    fun createJamendoApi(client: OkHttpClient): JamendoApi =
        retrofit(JAMENDO_URL, client).create(JamendoApi::class.java)

    fun createYoutubeApi(client: OkHttpClient): YoutubeApi =
        retrofit(YOUTUBE_URL, client).create(YoutubeApi::class.java)

    fun createLrclibApi(client: OkHttpClient): LrclibApi =
        retrofit(LRCLIB_URL, client).create(LrclibApi::class.java)

    fun createSupabaseApi(client: OkHttpClient, projectUrl: String, publicKey: String): SupabaseApi {
        val withKey = client.newBuilder()
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("apikey", publicKey).build())
            }
            .build()
        return retrofit(projectUrl.trimEnd('/') + "/", withKey).create(SupabaseApi::class.java)
    }

    private fun retrofit(baseUrl: String, client: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
}
