package de.tap.easy_xkcd.reddit

import com.tap.xkcd_reader.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import timber.log.Timber
import javax.inject.Singleton

data class RedditSearchResult(
    val data: Data
) {
    data class Data (
        val children: List<Result>
    ) {
        data class Result (
            val data: Data
        ) {
            data class Data (
                val permalink: String
            )
        }
    }

    // Permalinks start with a slash, e.g. "/r/xkcd/comments/..."
    val url: String? get() = data.children.firstOrNull()?.data?.permalink?.let {
        "https://www.reddit.com$it"
    }
}

interface RedditSearchApi {
    @GET("search.json?restrict_sr=on")
    suspend fun search(@Query("q") query: String): RedditSearchResult?
}

/**
 * Returns the URL of the first r/xkcd thread matching [query], or null if there is none
 * or the search failed (Reddit may refuse the request, or the device may be offline).
 */
suspend fun RedditSearchApi.findThread(query: String): String? = try {
    search(query)?.url
} catch (e: Exception) {
    Timber.e(e, "When searching reddit for $query")
    null
}

@Module
@InstallIn(SingletonComponent::class)
class RedditSearchApiModule {
    @Singleton
    @Provides
    fun provideRedditSearchApi(okHttpClient: OkHttpClient): RedditSearchApi = Retrofit.Builder()
        .baseUrl("https://www.reddit.com/r/xkcd/")
        .addConverterFactory(GsonConverterFactory.create())
        .client(okHttpClient.newBuilder()
            // Reddit rejects requests with a generic User-Agent such as OkHttp's default (HTTP 403)
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", USER_AGENT).build())
            }
            .build())
        .build()
        .create(RedditSearchApi::class.java)

    companion object {
        // Format recommended by Reddit: <platform>:<app ID>:<version string>
        const val USER_AGENT = "android:de.tap.easy_xkcd:v${BuildConfig.VERSION_NAME}"
    }
}
