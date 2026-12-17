package de.tap.easy_xkcd.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.FrameLayout
import android.widget.ProgressBar
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder

fun Context.vibrate(milliseconds: Long) {
    val vibrator = ContextCompat.getSystemService(this, Vibrator::class.java) ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(VibrationEffect.createOneShot(milliseconds, VibrationEffect.DEFAULT_AMPLITUDE))
    } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(milliseconds)
    }
}

/**
 * Finishes the activity and starts [restartIntent] (if any), both without animation.
 */
fun Activity.restartWithoutAnimation(restartIntent: Intent?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        overrideActivityTransition(Activity.OVERRIDE_TRANSITION_CLOSE, 0, 0)
    }
    finish()
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        @Suppress("DEPRECATION")
        overridePendingTransition(0, 0)
    }
    restartIntent?.let { startActivity(Intent(it).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)) }
}

/**
 * Focuses [view] and shows the soft keyboard once the view is ready to receive it.
 */
fun Window.showKeyboard(view: View) {
    view.requestFocus()
    view.post { WindowCompat.getInsetsController(this, view).show(WindowInsetsCompat.Type.ime()) }
}

fun Window.hideKeyboard() {
    WindowCompat.getInsetsController(this, decorView).hide(WindowInsetsCompat.Type.ime())
}

/**
 * Replacement for the deprecated [android.app.ProgressDialog]: a non-cancelable dialog
 * with a title and a spinner or horizontal progress bar.
 */
class ProgressDialog(context: Context, horizontal: Boolean = true) {
    private val progressBar = if (horizontal) {
        ProgressBar(context, null, android.R.attr.progressBarStyleHorizontal)
    } else {
        ProgressBar(context)
    }

    private val dialog: AlertDialog = MaterialAlertDialogBuilder(context)
        .setView(FrameLayout(context).apply {
            val padding = (24 * context.resources.displayMetrics.density).toInt()
            setPadding(padding, padding / 2, padding, padding / 2)
            addView(
                progressBar,
                FrameLayout.LayoutParams(
                    if (horizontal) FrameLayout.LayoutParams.MATCH_PARENT else FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
        })
        .setCancelable(false)
        .create()

    var isIndeterminate: Boolean
        get() = progressBar.isIndeterminate
        set(value) { progressBar.isIndeterminate = value }

    var max: Int
        get() = progressBar.max
        set(value) { progressBar.max = value }

    var progress: Int
        get() = progressBar.progress
        set(value) { progressBar.progress = value }

    fun setTitle(@StringRes title: Int) = dialog.setTitle(title)

    fun show() = dialog.show()

    fun dismiss() = dialog.dismiss()
}
