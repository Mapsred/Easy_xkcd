package de.tap.easy_xkcd.acra

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.acra.ReportField
import org.acra.config.CoreConfiguration
import org.acra.data.CrashReportData
import org.acra.sender.ReportSender
import org.acra.sender.ReportSenderFactory

/**
 * Opens the user's email app with the crash report, using the first line of the stack trace as subject.
 */
class CrashReportSender(private val config: CoreConfiguration) : ReportSender {

    override fun send(context: Context, errorContent: CrashReportData) {
        val (subject, body) = buildSubjectBody(context, errorContent)
        val emailIntent = Intent(Intent.ACTION_SENDTO)
            .setData(Uri.fromParts("mailto", MAIL_TO, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .putExtra(Intent.EXTRA_SUBJECT, subject)
            .putExtra(Intent.EXTRA_TEXT, body)
        context.startActivity(emailIntent)
    }

    private fun buildSubjectBody(context: Context, errorContent: CrashReportData): Pair<String, String> {
        val fields = config.reportContent
        if (fields.isEmpty()) {
            return "No ACRA Report Fields found." to ""
        }

        var subject = context.packageName + " Crash Report"
        val builder = StringBuilder()
        for (field in fields) {
            val value = errorContent.getString(field)
            builder.append(field.toString()).append('=').append(value).append('\n')
            if (field == ReportField.STACK_TRACE && value != null) {
                subject = (context.packageName + ": " + value.substringBefore('\n')).take(72)
            }
        }
        return subject to builder.toString()
    }

    companion object {
        const val MAIL_TO = "easyxkcd@gmail.com"
    }
}

/** Registered through META-INF/services/org.acra.sender.ReportSenderFactory */
class CrashReportSenderFactory : ReportSenderFactory {
    override fun create(context: Context, config: CoreConfiguration): ReportSender =
        CrashReportSender(config)
}
