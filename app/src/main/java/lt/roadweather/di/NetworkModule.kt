package lt.roadweather.di

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import lt.roadweather.BuildConfig
import lt.roadweather.data.remote.ApiLiterals
import lt.roadweather.data.remote.EismoInfoApi
import okhttp3.Cache
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        // Drops the ~20 unused konstrukcijos_temp_NNN sensor fields and, more
        // importantly, means a new field added by the publisher cannot break
        // the app in the field.
        ignoreUnknownKeys = true

        // Lets an explicit `"perspejimai": null` fall back to the property
        // default (an empty list) instead of throwing on a non-nullable type.
        coerceInputValues = true

        // Left strict on purpose: isLenient would paper over genuinely
        // malformed payloads, and quoted numbers are handled by typing every
        // DTO field as String and converting in StationMapper.
        isLenient = false
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        @ApplicationContext context: Context,
    ): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            // BODY would push 160 KB through logcat on every refresh, which is
            // slow enough to be visible while scrolling a debug build.
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.HEADERS
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }

        return OkHttpClient.Builder()
            .cache(Cache(File(context.cacheDir, HTTP_CACHE_DIR), HTTP_CACHE_BYTES))
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header("User-Agent", ApiLiterals.USER_AGENT)
                        .header("Accept", "application/json")
                        .build()
                )
            }
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient, json: Json): Retrofit =
        Retrofit.Builder()
            .baseUrl(ApiLiterals.BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

    @Provides
    @Singleton
    fun provideEismoInfoApi(retrofit: Retrofit): EismoInfoApi =
        retrofit.create(EismoInfoApi::class.java)

    private const val HTTP_CACHE_DIR = "http_cache"
    private const val HTTP_CACHE_BYTES = 2L * 1024 * 1024
}
