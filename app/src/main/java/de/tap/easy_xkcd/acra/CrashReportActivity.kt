package de.tap.easy_xkcd.acra

import android.content.DialogInterface
import android.os.Bundle
import android.widget.EditText
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.tap.xkcd_reader.R
import de.tap.easy_xkcd.utils.AppTheme
import org.acra.dialog.CrashReportDialogHelper

class CrashReportActivity : AppCompatActivity(), DialogInterface.OnDismissListener,
    DialogInterface.OnClickListener {

    private lateinit var helper: CrashReportDialogHelper
    private var comment: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(AppTheme(this).theme)
        super.onCreate(savedInstanceState)

        helper = try {
            CrashReportDialogHelper(this, intent)
        } catch (e: IllegalArgumentException) {
            // Started without a crash report
            finish()
            return
        }

        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.crash_dialog_title)
            .setView(R.layout.crash_report_dialog)
            .setPositiveButton(R.string.crash_ok, this)
            .setNegativeButton(R.string.crash_cancel, this)
            .create()

        dialog.setCanceledOnTouchOutside(false)
        dialog.setOnDismissListener(this)
        dialog.show()

        comment = dialog.findViewById(android.R.id.input)
        savedInstanceState?.getString(STATE_COMMENT)?.let { comment?.setText(it) }
    }

    override fun onDismiss(dialog: DialogInterface) {
        finish()
    }

    override fun onClick(dialog: DialogInterface, which: Int) {
        if (which == DialogInterface.BUTTON_POSITIVE) {
            helper.sendCrash(comment?.text?.toString(), "")
        } else {
            helper.cancelReports()
        }
        finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_COMMENT, comment?.text?.toString())
        super.onSaveInstanceState(outState)
    }

    private companion object {
        const val STATE_COMMENT = "comment"
    }
}
