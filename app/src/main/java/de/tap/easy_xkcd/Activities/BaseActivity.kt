package de.tap.easy_xkcd.Activities

import android.app.ActivityManager.TaskDescription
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
    override fun onCreate(savedInstanceState: Bundle?) {
        sharedPrefs = SharedPrefManager(this)
        appTheme = AppTheme(this)
        settings = AppSettings(this)
        appTheme.applyTo(this)
        if (appTheme.dynamicColors) {
            // The window background follows the dynamic colors of the theme
        } else if (appTheme.amoledThemeEnabled()) {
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
        val color = appTheme.toolbarColor(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            setTaskDescription(
                TaskDescription.Builder()
                    .setLabel("Easy xkcd")
                    .setIcon(R.mipmap.ic_easy_xkcd_recents)
                    .setPrimaryColor(color)
                    .build()
            )
        } else {
            val ic = BitmapFactory.decodeResource(resources, R.mipmap.ic_easy_xkcd_recents)
            @Suppress("DEPRECATION")
            setTaskDescription(TaskDescription("Easy xkcd", ic, color))
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // Since Android 15 the app is drawn edge-to-edge and system bar colors are ignored
            if (appTheme.dynamicColors) {
                @Suppress("DEPRECATION")
                window.statusBarColor = color
                @Suppress("DEPRECATION")
                window.navigationBarColor = navigationBarColor()
            } else {
                @Suppress("DEPRECATION")
                if (settings.colorNavbar) window.navigationBarColor = appTheme.primaryColorDark
                @Suppress("DEPRECATION")
                window.statusBarColor = appTheme.primaryColorDark
            }
        }
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = appTheme.lightSystemBars
            isAppearanceLightNavigationBars = appTheme.lightSystemBars
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && appTheme.dynamicColors) {
            // Show the color drawn under the navigation buttons instead of a translucent scrim
            window.isNavigationBarContrastEnforced = false
        }
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        applySystemBarInsets(toolbar)
        toolbar.setBackgroundColor(color)
        if (appTheme.amoledThemeEnabled() && !appTheme.dynamicColors) {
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
        ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.updatePadding(
                left = bars.left,
                right = bars.right,
                bottom = if (applyBottomInset(bars.bottom, ime.bottom)) 0 else maxOf(bars.bottom, ime.bottom)
            )
            toolbar.updatePadding(top = baseToolbarPaddingTop + bars.top)
            if (baseToolbarHeight > 0) {
                toolbar.updateLayoutParams { height = baseToolbarHeight + bars.top }
            }
            WindowInsetsCompat.CONSUMED
        }
        ViewCompat.requestApplyInsets(content)
    }

    /**
     * Lets an activity draw its own views under the navigation bar, e.g. a bottom bar.
     * Returns true if it handled the bottom insets, false to keep the content above them.
     */
    protected open fun applyBottomInset(navigationBar: Int, ime: Int) = false

    /** Color drawn under the navigation bar before Android 15 when using dynamic colors */
    protected open fun navigationBarColor(): Int =
        com.google.android.material.color.MaterialColors.getColor(this, android.R.attr.colorBackground, Color.BLACK)

    //Useful for when starting a Async Task that would be leaked by screen rotation
    fun lockRotation() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LOCKED
    }

    fun unlockRotation() {
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_FULL_USER
    }

    protected inline fun collectProgress(progressId: Int, progressFlow: Flow<ProgressStatus>,
                                         crossinline actionWhenFinished: suspend () -> Unit) {
        val progress = ProgressDialog(this, horizontal = true)
        progress.setTitle(progressId)
        progress.isIndeterminate = false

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