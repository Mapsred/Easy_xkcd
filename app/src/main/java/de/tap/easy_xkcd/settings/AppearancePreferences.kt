package de.tap.easy_xkcd.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.preference.Preference
import androidx.preference.SwitchPreference
import com.tap.xkcd_reader.R
import dagger.hilt.android.AndroidEntryPoint
import de.tap.easy_xkcd.utils.ThemeMode

@AndroidEntryPoint
class AppearanceActivity : BaseSettingsActivity(AppearanceFragment())

@AndroidEntryPoint
class AppearanceFragment: BasePreferenceFragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        // A theme change applies to the whole app, restart this screen to show it
        findPreference<Preference>("pref_theme_mode")?.setOnPreferenceChangeListener { _, _ ->
            restartParentActivityWithoutAnimation()
            true
        }

        findPreference<SwitchPreference>("pref_dynamic_colors")?.apply {
            isVisible = appTheme.dynamicColorsAvailable
            setOnPreferenceChangeListener { _, _ ->
                restartParentActivityWithoutAnimation()
                true
            }
        }

        findPreference<SwitchPreference>("pref_amoled")?.apply {
            // Only used by the dark theme
            isVisible = appTheme.themeMode != ThemeMode.LIGHT
            setOnPreferenceChangeListener { _, _ ->
                restartParentActivityWithoutAnimation()
                true
            }
        }

        // Dynamic colors replace the custom colors
        findPreference<Preference>("pref_color_primary")?.isVisible = !appTheme.dynamicColors
        findPreference<Preference>("pref_color_accent")?.isVisible = !appTheme.dynamicColors
        findPreference<Preference>("pref_navbar")?.isVisible = !appTheme.dynamicColors

        findPreference<Preference>("pref_color_primary")?.setOnPreferenceClickListener {
            showColorPickerDialog(R.string.theme_primary_color_dialog,
                appTheme.primaryColors.toIntArray(), appTheme.getPrimaryColor(true)) {
                appTheme.setPrimaryColor(it)
            }
            true
        }

        findPreference<Preference>("pref_color_accent")?.setOnPreferenceClickListener {
            showColorPickerDialog(R.string.theme_accent_color_dialog,
                appTheme.accentColors.toIntArray(), appTheme.accentColor) {
                appTheme.theme = it
            }
            true
        }

        findPreference<Preference>("pref_navbar")?.setOnPreferenceClickListener {
            restartParentActivityWithoutAnimation()
            true
        }

        findPreference<Preference>("pref_subtitle")?.setOnPreferenceClickListener {
            activity?.setResult(BaseSettingsActivity.RESULT_RESTART_MAIN)
            true
        }

        findPreference<Preference>("pref_hide_donate")?.setOnPreferenceClickListener {
            activity?.setResult(BaseSettingsActivity.RESULT_RESTART_MAIN)
            true
        }

        return super.onCreateView(inflater, container, savedInstanceState)
    }
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.pref_appearance, rootKey)
    }
}
