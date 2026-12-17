package de.tap.easy_xkcd.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.preference.Preference
import com.tap.xkcd_reader.R
import dagger.hilt.android.AndroidEntryPoint

class NightActivity: BaseSettingsActivity(NightFragment())

@AndroidEntryPoint
class NightFragment: BasePreferenceFragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        findPreference<Preference>("pref_invert_color")?.setOnPreferenceClickListener {
            activity?.setResult(BaseSettingsActivity.RESULT_RESTART_MAIN)
            true
        }

        // Dynamic colors replace the custom accent color
        findPreference<Preference>("pref_color_accent")?.isVisible = !appTheme.dynamicColors
        findPreference<Preference>("pref_color_accent")?.setOnPreferenceClickListener {
            showColorPickerDialog(R.string.theme_accent_color_dialog,
                appTheme.accentColors.toIntArray(), appTheme.accentColorNight) {
                appTheme.accentColorNight = it
            }
            true
        }

        return super.onCreateView(inflater, container, savedInstanceState)
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.pref_night, rootKey)
    }
}
