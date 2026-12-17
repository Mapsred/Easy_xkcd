package de.tap.easy_xkcd.settings

import android.content.Context
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import androidx.preference.Preference
import androidx.preference.PreferenceViewHolder
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.tap.xkcd_reader.R
import de.tap.easy_xkcd.utils.AppTheme
import de.tap.easy_xkcd.utils.ThemeMode

/**
 * Segmented button choosing the [ThemeMode]. The selected button shows a check mark,
 * like Material 3 segmented buttons. The change listener is called with the new mode.
 */
class ThemeModePreference @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : Preference(context, attrs) {

    private val buttons = mapOf(
        ThemeMode.SYSTEM to R.id.theme_mode_system,
        ThemeMode.LIGHT to R.id.theme_mode_light,
        ThemeMode.DARK to R.id.theme_mode_dark,
    )

    init {
        layoutResource = R.layout.preference_theme_mode
        isPersistent = false
        isSelectable = false
    }

    override fun onBindViewHolder(holder: PreferenceViewHolder) {
        super.onBindViewHolder(holder)
        val appTheme = AppTheme(context)
        // The group is the root view, whose id is replaced by Preference.onBindViewHolder
        val group = holder.itemView as MaterialButtonToggleGroup

        group.clearOnButtonCheckedListeners()
        group.check(buttons.getValue(appTheme.themeMode))
        updateCheckIcons(group)

        group.addOnButtonCheckedListener { _, checkedId, isChecked ->
            if (!isChecked) return@addOnButtonCheckedListener
            updateCheckIcons(group)
            val mode = buttons.entries.first { it.value == checkedId }.key
            if (mode != appTheme.themeMode && callChangeListener(mode)) {
                appTheme.themeMode = mode
            }
        }
    }

    private fun updateCheckIcons(group: MaterialButtonToggleGroup) {
        buttons.values.forEach { id ->
            group.findViewById<MaterialButton>(id).icon =
                if (id == group.checkedButtonId) ContextCompat.getDrawable(context, R.drawable.ic_check_24dp) else null
        }
    }
}
