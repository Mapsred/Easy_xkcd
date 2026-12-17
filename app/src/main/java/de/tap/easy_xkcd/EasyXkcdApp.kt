package de.tap.easy_xkcd

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.DelegatingWorkerFactory
import com.tap.xkcd_reader.BuildConfig
import dagger.hilt.android.HiltAndroidApp
import de.tap.easy_xkcd.acra.CrashReportActivity
import org.acra.ReportField
import org.acra.config.dialog
import org.acra.data.StringFormat
import org.acra.ktx.initAcra
import timber.log.Timber
import timber.log.Timber.DebugTree
import javax.inject.Inject

@HiltAndroidApp
class EasyXkcdApp : Application(), Configuration.Provider {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)

        if (!BuildConfig.DEBUG) {
            // Crash reports are sent by de.tap.easy_xkcd.acra.CrashReportSender, see META-INF/services
            initAcra {
                buildConfigClass = BuildConfig::class.java
                reportFormat = StringFormat.KEY_VALUE_LIST
                reportContent = listOf(
                    ReportField.USER_COMMENT, ReportField.PACKAGE_NAME, ReportField.APP_VERSION_NAME,
                    ReportField.ANDROID_VERSION, ReportField.BRAND, ReportField.PHONE_MODEL,
                    ReportField.STACK_TRACE, ReportField.SHARED_PREFERENCES, ReportField.LOGCAT
                )
                dialog {
                    reportDialogClass = CrashReportActivity::class.java
                }
            }
        }
    }

    @Inject
    lateinit var workerFactory: HiltWorkerFactory
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()

        Timber.plant(if (BuildConfig.DEBUG) {
            DebugTree()
        } else {
            NoDebugTree()
        })
    }

    private inner class NoDebugTree : DebugTree() {
        override fun log(priority: Int, tag: String?, message: String, throwable: Throwable?) {
            //No Debug messages in the final app
            if (priority != Log.DEBUG) {
                super.log(priority, tag, message, throwable)
            }
        }
    }
}