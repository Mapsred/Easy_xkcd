package de.tap.easy_xkcd.settings

import android.app.Dialog
import android.os.Bundle
import androidx.core.os.bundleOf
import androidx.preference.ListPreference
import androidx.preference.ListPreferenceDialogFragmentCompat
import androidx.preference.MultiSelectListPreference
import androidx.preference.MultiSelectListPreferenceDialogFragmentCompat
import androidx.preference.Preference
import androidx.preference.PreferenceDialogFragmentCompat
import androidx.preference.PreferenceFragmentCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder

/*
 * AndroidX Preference builds its dialogs with the AppCompat AlertDialog.Builder, which keeps the
 * square, untinted look even with a Material 3 theme: the Material 3 shape and surface are only
 * applied by MaterialAlertDialogBuilder. These dialogs reuse the library's list logic but build
 * the dialog with MaterialAlertDialogBuilder.
 */

private const val DIALOG_TAG = "androidx.preference.PreferenceFragment.DIALOG"

// Same value as PreferenceDialogFragmentCompat.ARG_KEY, which is protected
private const val ARG_KEY = "key"

private fun PreferenceDialogFragmentCompat.createMaterialDialog(
    prepare: (MaterialAlertDialogBuilder) -> Unit
): Dialog = MaterialAlertDialogBuilder(requireContext())
    .setTitle(preference.dialogTitle)
    .setIcon(preference.dialogIcon)
    .setPositiveButton(preference.positiveButtonText, this)
    .setNegativeButton(preference.negativeButtonText, this)
    .also(prepare)
    .create()

class MaterialListPreferenceDialog : ListPreferenceDialogFragmentCompat() {
    override fun onCreateDialog(savedInstanceState: Bundle?) =
        createMaterialDialog { onPrepareDialogBuilder(it) }
}

class MaterialMultiSelectListPreferenceDialog : MultiSelectListPreferenceDialogFragmentCompat() {
    override fun onCreateDialog(savedInstanceState: Bundle?) =
        createMaterialDialog { onPrepareDialogBuilder(it) }
}

/**
 * Shows a Material dialog for list preferences of [caller].
 * Returns false for other preferences, so that the library shows its default dialog.
 */
fun showMaterialPreferenceDialog(caller: PreferenceFragmentCompat, preference: Preference): Boolean {
    val dialog = when (preference) {
        is ListPreference -> MaterialListPreferenceDialog()
        is MultiSelectListPreference -> MaterialMultiSelectListPreferenceDialog()
        else -> return false
    }
    // The dialog may already be shown, e.g. after a double tap
    if (caller.parentFragmentManager.findFragmentByTag(DIALOG_TAG) != null) return true

    dialog.arguments = bundleOf(ARG_KEY to preference.key)
    // PreferenceDialogFragmentCompat finds its preference through the target fragment
    @Suppress("DEPRECATION")
    dialog.setTargetFragment(caller, 0)
    dialog.show(caller.parentFragmentManager, DIALOG_TAG)
    return true
}
