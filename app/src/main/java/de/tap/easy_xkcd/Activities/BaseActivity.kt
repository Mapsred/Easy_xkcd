package de.tap.easy_xkcd.Activities

import android.app.ActivityManager.TaskDescription
import android.app.ProgressDialog
import android.content.pm.ActivityInfo
import android.graphics.BitmapFactory
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.tap.xkcd_reader.R
import de.tap.easy_xkcd.database.ProgressStatus
import de.tap.easy_xkcd.utils.*
import kotlinx.coroutines.flow.Flow

abstract class BaseActivity : AppCompatActivity() {
    // TODO Inject these
    protected lateinit var sharedPrefs: SharedPrefManager
    protected lateinit var settings: AppSettings
    protected lateinit var appTheme: AppTheme
    @JvmField @Deprecated("Remove when MainActivity.java is fully removed")
    var defaultVisibility = 0
    override fun onCreate(savedInstanceState: Bundle?) {
        sharedPrefs = SharedPrefManager(this)
        appTheme = AppTheme(this)
        settings = AppSettings(this)
        defaultVisibility = window.decorView.systemUiVisibility
        setTheme(appTheme.theme)
        if (appTheme.amoledThemeEnabled()) {
            window.decorView.setBackgroundColor(Color.BLACK)
        } else if (appTheme.nightThemeEnabled) {
            window.decorView.setBackgroundColor(
                ContextCompat.getColor(
                    this,
                    R.color.background_material_dark
                )
            )
        }
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // Edge-to-edge is enforced when targeting Android 15+, so make it explicit
            WindowCompat.setDecorFitsSystemWindows(window, false)
        }
    }

    /**
     * Sets up the colors of toolbar, status bar and nav drawer
     */
    protected fun setupToolbar(toolbar: Toolbar) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            val ic = BitmapFactory.decodeResource(resources, R.mipmap.ic_easy_xkcd_recents)
            val color = appTheme.getPrimaryColor(false)
            val description = TaskDescription("Easy xkcd", ic, color)
            setTaskDescription(description)
            if (settings.colorNavbar) window.navigationBarColor =
                appTheme.primaryColorDark
        }
        window.statusBarColor = appTheme.primaryColorDark
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        applySystemBarInsets(toolbar)
        toolbar.setBackgroundColor(appTheme.getPrimaryColor(false))
        if (appTheme.amoledThemeEnabled()) {
            toolbar.popupTheme = R.style.ThemeOverlay_AmoledBackground
        }
    }

    /**
     * Keeps content clear of the system bars when the window is drawn edge-to-edge (Android 15+).
     * The toolbar extends under the status bar so that area keeps the toolbar color.
     * On older versions the decor view already consumed these insets, so they are all zero.
     */
    private fun applySystemBarInsets(toolbar: Toolbar) {
        val content = findViewById<View>(android.R.id.content) ?: return
        val baseToolbarHeight = toolbar.layoutParams?.height ?: 0
        val baseToolbarPaddingTop = toolbar.paddingTop
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            WindowCompat.getInsetsController(window, window.decorView)
                .isAppearanceLightStatusBars = false
        }
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.updatePadding(
                left = bars.left,
                right = bars.right,
                bottom = maxOf(bars.bottom, ime.bottom)
            )
            toolbar.updatePadding(top = baseToolbarPaddingTop + bars.top)
            if (baseToolbarHeight > 0) {
                toolbar.updateLayoutParams { height = baseToolbarHeight + bars.top }
            }
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(content)
    }

    //Useful for when starting a Async Task that would be leaked by screen rotation
    fun lockRotation() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
    }

    fun unlockRotation() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
    }

    @Deprecated("Use collectAsProgressDialog extension function")
    protected inline fun collectProgress(progressId: Int, progressFlow: Flow<ProgressStatus>,
                                         crossinline actionWhenFinished: suspend () -> Unit) {
        val progress = ProgressDialog(this)
        progress.setTitle(resources?.getString(progressId))
        progress.setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
        progress.isIndeterminate = false
        progress.setCancelable(false)

        progressFlow.observe(this) {
            when (it) {
                is ProgressStatus.Finished -> {
                    progress.dismiss()

                    actionWhenFinished()
                }
                is ProgressStatus.SetProgress -> {
                    progress.max = it.max
                    progress.progress = it.value
                    progress.show()
                }
                is ProgressStatus.ResetProgress -> {
                    progress.progress = 0
                }
            }
        }
    }
}