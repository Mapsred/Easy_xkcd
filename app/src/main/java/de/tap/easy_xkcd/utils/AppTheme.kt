package de.tap.easy_xkcd.utils

import android.app.Activity
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.ColorMatrixColorFilter
import android.os.Build
import androidx.annotation.ColorInt
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import androidx.core.content.edit
import androidx.palette.graphics.Palette
import androidx.preference.PreferenceManager
import com.google.android.material.color.DynamicColors
import com.google.android.material.color.MaterialColors
import com.tap.xkcd_reader.R

/** Whether the app is light, dark or follows the system setting */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

class AppTheme(
    private val context: Context
) {
    private val prefs = PreferenceManager.getDefaultSharedPreferences(context)
    private val sharedPrefs = context.getSharedPreferences("MainActivity", Activity.MODE_PRIVATE)

    companion object {
        private const val THEME = "pref_theme"
        private const val COLOR_PRIMARY = "pref_color_primary"
        private const val COLOR_PRIMARY_DARK = "pref_color_primary_dark"
        private const val COLOR_ACCENT = "pref_color_accent"
        private const val COLOR_ACCENT_NIGHT = "pref_color_accent_night"
        private const val NIGHT_THEME = "pref_night"
        private const val NIGHT_SYSTEM = "pref_night_system"
        private const val AMOLED_NIGHT = "pref_amoled"
        const val THEME_MODE = "pref_theme_mode"
        const val DYNAMIC_COLORS = "pref_dynamic_colors"
        private const val AUTO_NIGHT_START_MIN = "pref_auto_night_start_min"

        private const val AUTO_NIGHT_START_HOUR = "pref_auto_night_start_hour"
        private const val AUTO_NIGHT_END_MIN = "pref_auto_night_end_min"
        private const val AUTO_NIGHT_END_HOUR = "pref_auto_night_end_hour"
        private const val INVERT_COLORS = "pref_invert"
        private const val INVERT_COLOR_IMG = "pref_invert_color"

    }

    fun colorFilter(): ColorMatrixColorFilter = if (amoledThemeEnabled())
        ColorMatrixColorFilter(
            floatArrayOf(
                -1.0f, 0f, 0f, 0f, 255f, //red
                0f, -1.0f, 0f, 0f, 255f, //green
                0f, 0f, -1.0f, 0f, 255f, //blue
                0f, 0f, 0f, 1.0f, 0f //alpha
            )
        ) else
        ColorMatrixColorFilter(
            floatArrayOf(
                -0.82f, 0f, 0f, 0f, 255f,  //red
                0f, -0.82f, 0f, 0f, 255f,  //green
                0f, 0f, -0.82f, 0f, 255f,  //blue
                0f, 0f, 0f, 1.0f, 0f //alpha
            )
        )

    private val invertColorImg by ReadOnlyPref(prefs, INVERT_COLOR_IMG, true)
    fun bitmapContainsColor(bitmap: Bitmap, comicNumber: Int): Boolean {
        //TODO Add more special cases here
        //these are special case, which contains color and should not be recolored
        // see https://github.com/tom-anders/Easy_xkcd/issues/116 for an example
        val specialCases = arrayOf(1551, 1913, 2018, 2622)
        if (specialCases.contains(comicNumber))
            return true

        return if (!invertColorImg) {
            try {
                Palette.from(bitmap).generate().vibrantSwatch != null
            } catch (e: Exception) {
                false
            }
        } else false
    }

    fun amoledThemeEnabled() = nightThemeEnabled && prefs.getBoolean(AMOLED_NIGHT, false)

    var themeMode: ThemeMode
        get() = prefs.getString(THEME_MODE, null)
            ?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
            ?: legacyThemeMode()
        set(value) = prefs.edit { putString(THEME_MODE, value.name) }

    /** Theme mode from the former "Night theme" and "Use system setting" switches */
    private fun legacyThemeMode() = when {
        Build.VERSION.SDK_INT >= 29 && prefs.getBoolean(NIGHT_SYSTEM, true) -> ThemeMode.SYSTEM
        prefs.getBoolean(NIGHT_THEME, false) -> ThemeMode.DARK
        else -> ThemeMode.LIGHT
    }

    var nightThemeEnabled: Boolean
        get() = when (themeMode) {
            ThemeMode.SYSTEM -> (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                    Configuration.UI_MODE_NIGHT_YES
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        set(value) {
            themeMode = if (value) ThemeMode.DARK else ThemeMode.LIGHT
        }

    /** Dynamic colors (Material You) need Android 12 */
    val dynamicColorsAvailable: Boolean
        get() = DynamicColors.isDynamicColorAvailable()

    val dynamicColors: Boolean
        get() = dynamicColorsAvailable && prefs.getBoolean(DYNAMIC_COLORS, true)

    /** Applies the theme to [activity], before its views are created */
    fun applyTo(activity: Activity) {
        activity.setTheme(theme)
        if (dynamicColors) {
            activity.theme.applyStyle(
                if (nightThemeEnabled) R.style.ThemeOverlay_EasyXkcd_DynamicColors_Dark
                else R.style.ThemeOverlay_EasyXkcd_DynamicColors_Light,
                true
            )
        }
        if (amoledThemeEnabled()) {
            activity.theme.applyStyle(R.style.ThemeOverlay_EasyXkcd_Amoled, true)
        }
    }

    @ColorInt
    private fun themeColor(themedContext: Context, @AttrRes attr: Int) =
        MaterialColors.getColor(themedContext, attr, Color.BLACK)

    /** Color of the toolbars: the surface with dynamic colors, the primary color otherwise */
    @ColorInt
    fun toolbarColor(themedContext: Context): Int =
        if (dynamicColors) themeColor(themedContext, com.google.android.material.R.attr.colorSurface)
        else getPrimaryColor(false)

    /** Color of the bottom app bar */
    @ColorInt
    fun bottomBarColor(themedContext: Context): Int = when {
        amoledThemeEnabled() -> Color.BLACK
        dynamicColors -> themeColor(themedContext, com.google.android.material.R.attr.colorSurfaceContainer)
        nightThemeEnabled -> getColor(R.color.background_material_dark)
        else -> getPrimaryColor(false)
    }

    /** Accent color, e.g. for progress indicators and highlighted items */
    @ColorInt
    fun accentColor(themedContext: Context): Int = when {
        dynamicColors -> themeColor(themedContext, androidx.appcompat.R.attr.colorPrimary)
        nightThemeEnabled -> accentColorNight
        else -> accentColor
    }

    /** Background of cards, or null to keep the default one */
    @ColorInt
    fun cardColor(themedContext: Context): Int? = when {
        amoledThemeEnabled() -> Color.BLACK
        dynamicColors -> themeColor(themedContext, com.google.android.material.R.attr.colorSurfaceContainerLow)
        nightThemeEnabled -> getColor(R.color.background_material_dark)
        else -> null
    }

    /** Whether the system bar icons must be dark, i.e. the bars are drawn with a light color */
    val lightSystemBars: Boolean
        get() = dynamicColors && !nightThemeEnabled

    @ColorInt
    private fun getColor(@ColorRes color: Int): Int {
        return ContextCompat.getColor(context, color)
    }

    var accentColor by Pref(sharedPrefs, COLOR_ACCENT, getColor(R.color.AccentLime))
    var accentColorNight by Pref(sharedPrefs, COLOR_ACCENT_NIGHT, accentColor)

    private var _primaryColorDark by Pref(sharedPrefs, COLOR_PRIMARY_DARK, getColor(R.color.PrimaryDarkBlueGrey))
    val primaryColorDark: Int
        get() = if (nightThemeEnabled) Color.BLACK else _primaryColorDark

    private var _primaryColor by Pref(sharedPrefs, COLOR_PRIMARY, getColor(R.color.PrimaryBlueGrey))

    fun getPrimaryColor(ignoreNightTheme: Boolean): Int {
        return if (ignoreNightTheme || !nightThemeEnabled) _primaryColor else Color.BLACK
    }

    private val primaryColorToDarkColor by lazy {
        mapOf(
            getColor(R.color.PrimaryPurple) to getColor(R.color.PrimaryDarkPurple),
            getColor(R.color.PrimaryDeepPurple) to getColor(R.color.PrimaryDarkDeepPurple),
            getColor(R.color.PrimaryIndigo) to getColor(R.color.PrimaryDarkIndigo),
            getColor(R.color.PrimaryBlue) to getColor(R.color.PrimaryDarkBlue),
            getColor(R.color.PrimaryLightBlue) to getColor(R.color.PrimaryDarkLightBlue),
            getColor(R.color.PrimaryCyan) to getColor(R.color.PrimaryDarkCyan),
            getColor(R.color.PrimaryTeal) to getColor(R.color.PrimaryDarkTeal),
            getColor(R.color.PrimaryGreen) to getColor(R.color.PrimaryDarkGreen),
            getColor(R.color.PrimaryLightGreen) to getColor(R.color.PrimaryDarkLightGreen),
            getColor(R.color.PrimaryLime) to getColor(R.color.PrimaryDarkLime),
            getColor(R.color.PrimaryYellow) to getColor(R.color.PrimaryDarkYellow),
            getColor(R.color.PrimaryAmber) to getColor(R.color.PrimaryDarkAmber),
            getColor(R.color.PrimaryOrange) to getColor(R.color.PrimaryDarkOrange),
            getColor(R.color.PrimaryDeepOrange) to getColor(R.color.PrimaryDarkDeepOrange),
            getColor(R.color.PrimaryRed) to getColor(R.color.PrimaryDarkRed),
            getColor(R.color.PrimaryBrown) to getColor(R.color.PrimaryDarkBrown),
            getColor(R.color.PrimaryGrey) to getColor(R.color.PrimaryDarkGrey),
            getColor(R.color.PrimaryBlueGrey) to getColor(R.color.PrimaryDarkBlueGrey),
            getColor(R.color.PrimaryBlack) to getColor(R.color.PrimaryDarkBlack),
        )
    }
    val primaryColors by lazy { primaryColorToDarkColor.keys }

    val accentColors by lazy {
        listOf(
            getColor(R.color.AccentPurple),
            getColor(R.color.AccentIndigo),
            getColor(R.color.AccentBlue),
            getColor(R.color.AccentLightBlue),
            getColor(R.color.AccentCyan),
            getColor(R.color.AccentTeal),
            getColor(R.color.AccentGreen),
            //getColor(R.color.AccentLightGreen), this color didn't work for some reason
            getColor(R.color.AccentLime),
            getColor(R.color.AccentYellow),
            getColor(R.color.AccentAmber),
            getColor(R.color.AccentOrange),
            getColor(R.color.AccentDeepOrange),
            getColor(R.color.AccentRed),
        )
    }

    fun setPrimaryColor(color: Int) {
        _primaryColor = color
        _primaryColorDark = primaryColorToDarkColor.getOrDefault(color, getColor(R.color.PrimaryDarkBlueGrey))
    }

    @get:StyleRes
    var theme: Int
        set(value) {
            accentColor = value
        }
        get() {
            val chooseTheme =
                { nightTheme: Int, regularTheme: Int -> if (nightThemeEnabled) nightTheme else regularTheme }
            if (dynamicColors) {
                // The dynamic colors overlay replaces the accent colors
                return chooseTheme(R.style.DefaultNightTheme, R.style.DefaultTheme)
            }
            return when (if (nightThemeEnabled) accentColorNight else accentColor) {
                // @formatter:off
                getColor(R.color.AccentPurple)     -> chooseTheme(R.style.PurpleNightTheme,     R.style.PurpleTheme)
                getColor(R.color.AccentIndigo)     -> chooseTheme(R.style.IndigoNightTheme,     R.style.IndigoTheme)
                getColor(R.color.AccentBlue)       -> chooseTheme(R.style.BlueNightTheme,       R.style.BlueTheme)
                getColor(R.color.AccentLightBlue)  -> chooseTheme(R.style.LightBlueNightTheme,  R.style.LightBlueTheme)
                getColor(R.color.AccentCyan)       -> chooseTheme(R.style.CyanNightTheme,       R.style.CyanTheme)
                getColor(R.color.AccentTeal)       -> chooseTheme(R.style.TealNightTheme,       R.style.TealTheme)
                getColor(R.color.AccentGreen)      -> chooseTheme(R.style.GreenNightTheme,      R.style.GreenTheme)
                getColor(R.color.AccentLightGreen) -> chooseTheme(R.style.LightBlueNightTheme,  R.style.LightBlueTheme)
                getColor(R.color.AccentLime)       -> chooseTheme(R.style.LimeNightTheme,       R.style.LimeTheme)
                getColor(R.color.AccentYellow)     -> chooseTheme(R.style.YellowNightTheme,     R.style.YellowTheme)
                getColor(R.color.AccentAmber)      -> chooseTheme(R.style.AmberNightTheme,      R.style.AmberTheme)
                getColor(R.color.AccentOrange)     -> chooseTheme(R.style.OrangeNightTheme,     R.style.OrangeTheme)
                getColor(R.color.AccentDeepOrange) -> chooseTheme(R.style.DeepOrangeNightTheme, R.style.DeepOrangeTheme)
                getColor(R.color.AccentRed)        -> chooseTheme(R.style.RedNightTheme,        R.style.RedTheme)
                else                               -> chooseTheme(R.style.LimeNightTheme,       R.style.LimeTheme)
                // @formatter:on
            }
        }

    private var invertColorsPref by Pref(prefs, INVERT_COLORS, true)
    var invertColors: Boolean
        set(value) {
            invertColorsPref = value
        }
        get() = invertColorsPref && nightThemeEnabled
}