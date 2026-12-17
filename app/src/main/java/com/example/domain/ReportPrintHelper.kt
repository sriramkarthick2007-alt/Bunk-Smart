package com.example.domain

import android.content.Context
import android.print.PrintAttributes
import android.print.PrintManager
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.ui.AttendanceUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ReportPrintHelper {

    fun buildHtmlReport(uiState: AttendanceUiState): String {
        val timestamp = SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()).format(Date())
        val semesterName = uiState.activeSemester?.name ?: "Current Semester"
        val overall = uiState.overallSnapshot
        val overallPct = if (overall.total > 0) String.format(Locale.US, "%.1f%%", overall.percentage) else "--%"
        val odModeText = if (uiState.countOdMlAsPresent) {
            "Counted as Present"
        } else {
            "Excluded from Total Classes"
        }

        val overallAdvice = when (val adv = overall.advice) {
            is BunkAdvice.SafeToBunk -> if (adv.count == 0) {
                "On track — attend the next class to stay above ${uiState.targetPercentage}%."
            } else {
                "You can safely bunk ${adv.count} ${if (adv.count == 1) "class" else "classes"}."
            }
            is BunkAdvice.NeedToAttend -> "Attend next ${adv.count} ${if (adv.count == 1) "class" else "classes"} continuously to reach ${adv.targetPercent}%."
            is BunkAdvice.ImpossibleTarget -> "100% target cannot be reached."
            BunkAdvice.NoClassesYet -> "No classes conducted yet."
        }

        val cutoffHtml = uiState.semesterCutoffResult?.let { cutoff ->
            val note = when {
                cutoff.remainingClasses == 0 -> "Semester end date reached (0 remaining classes)."
                !cutoff.isReachable -> "Alert: Even attending all ${cutoff.remainingClasses} remaining classes reaches only ${String.format(Locale.US, "%.1f%%", cutoff.maxAchievablePercent)}."
                cutoff.isAlreadyLockedSafe -> "Target locked: Even missing all ${cutoff.remainingClasses} remaining classes finishes at ${String.format(Locale.US, "%.1f%%", cutoff.minPossiblePercent)}."
                else -> "Attend at least ${cutoff.minClassesNeeded} of ${cutoff.remainingClasses} remaining classes before exams (${cutoff.maxAllowedAbsences} absences left)."
            }
            """
            <div class="callout">
              <strong>Semester Cutoff Summary (${uiState.computedWorkingDays} working days left):</strong><br/>
              $note
            </div>
            """.trimIndent()
        } ?: ""

        val rowsHtml = uiState.subjects.joinToString("\n") { item ->
            val snap = item.snapshot
            val pct = if (snap.total > 0) String.format(Locale.US, "%.1f%%", snap.percentage) else "--%"
            val (badgeClass, badgeLabel) = when (snap.status) {
                AttendanceStatus.SAFE -> "safe" to "Safe"
                AttendanceStatus.WARNING -> "warn" to "Condonation"
                AttendanceStatus.CRITICAL -> "crit" to "Critical"
                AttendanceStatus.NO_DATA -> "neutral" to "No Data"
            }
            val adviceStr = when (val adv = snap.advice) {
                is BunkAdvice.SafeToBunk -> if (adv.count == 0) "On track (0 bunks)" else "Safe to bunk ${adv.count}"
                is BunkAdvice.NeedToAttend -> "Attend next ${adv.count}"
                is BunkAdvice.ImpossibleTarget -> "Unreachable"
                BunkAdvice.NoClassesYet -> "No classes"
            }
            val codeTag = if (item.entity.code.isNotBlank()) " <span class=\"code\">${escapeHtml(item.entity.code)}</span>" else ""
            val weightTag = if (item.entity.periodWeight > 1) " <span class=\"code\">${item.entity.periodWeight}h</span>" else ""
            """
            <tr>
              <td><strong>${escapeHtml(item.entity.name)}</strong>$codeTag$weightTag</td>
              <td class="mono">${item.entity.attendedClasses} / ${item.entity.totalClasses}</td>
              <td class="mono">${item.entity.odMlClasses}</td>
              <td class="mono"><strong>$pct</strong></td>
              <td><span class="badge $badgeClass">$badgeLabel</span></td>
              <td>$adviceStr</td>
            </tr>
            """.trimIndent()
        }

        return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta charset="utf-8" />
          <title>BunkSmart Attendance Report</title>
          <style>
            @page { size: A4; margin: 18mm; }
            * { box-sizing: border-box; }
            body {
              font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
              color: #0f172a;
              margin: 0;
              padding: 20px;
              line-height: 1.45;
              background: #ffffff;
            }
            .header {
              display: flex;
              justify-content: space-between;
              align-items: flex-end;
              border-bottom: 2px solid #2563eb;
              padding-bottom: 12px;
              margin-bottom: 18px;
            }
            h1 { margin: 0; font-size: 22px; color: #0f172a; }
            .subtitle { font-size: 12px; color: #475569; margin-top: 4px; }
            .summary-grid {
              display: grid;
              grid-template-columns: repeat(4, 1fr);
              gap: 10px;
              margin-bottom: 16px;
            }
            .stat-box {
              border: 1px solid #e2e8f0;
              border-radius: 8px;
              padding: 10px 12px;
              background: #f8fafc;
            }
            .stat-label { font-size: 11px; color: #64748b; text-transform: uppercase; letter-spacing: 0.04em; }
            .stat-value { font-size: 18px; font-weight: 700; margin-top: 2px; font-family: monospace; }
            .callout {
              border-left: 4px solid #2563eb;
              background: #eff6ff;
              padding: 10px 14px;
              border-radius: 4px;
              font-size: 13px;
              margin-bottom: 14px;
            }
            table {
              width: 100%;
              border-collapse: collapse;
              margin-top: 8px;
              font-size: 13px;
            }
            th, td {
              border: 1px solid #e2e8f0;
              padding: 9px 10px;
              text-align: left;
            }
            th {
              background: #f1f5f9;
              font-weight: 600;
              color: #334155;
            }
            .mono { font-family: monospace; }
            .code { font-size: 11px; color: #475569; background: #f1f5f9; padding: 1px 5px; border-radius: 4px; }
            .badge {
              display: inline-block;
              padding: 2px 8px;
              border-radius: 999px;
              font-size: 11px;
              font-weight: 600;
            }
            .safe { background: #d1fae5; color: #065f46; }
            .warn { background: #fef3c7; color: #92400e; }
            .crit { background: #fee2e2; color: #991b1b; }
            .neutral { background: #f1f5f9; color: #475569; }
            .footer {
              margin-top: 22px;
              font-size: 11px;
              color: #64748b;
              border-top: 1px solid #e2e8f0;
              padding-top: 8px;
            }
            @media print {
              body { padding: 0; }
              .stat-box, th { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
              .badge, .callout { -webkit-print-color-adjust: exact; print-color-adjust: exact; }
            }
          </style>
        </head>
        <body>
          <div class="header">
            <div>
              <h1>BunkSmart — ${escapeHtml(semesterName)} Report</h1>
              <div class="subtitle">Generated $timestamp • Target: ${uiState.targetPercentage}% • Condonation: ${uiState.condonationPercentage}% • OD/ML: $odModeText</div>
            </div>
          </div>

          <div class="summary-grid">
            <div class="stat-box">
              <div class="stat-label">Overall %</div>
              <div class="stat-value">$overallPct</div>
            </div>
            <div class="stat-box">
              <div class="stat-label">Effective Attended</div>
              <div class="stat-value">${overall.attended} / ${overall.total}</div>
            </div>
            <div class="stat-box">
              <div class="stat-label">Total OD/ML</div>
              <div class="stat-value">${uiState.totalOdMlClasses}</div>
            </div>
            <div class="stat-box">
              <div class="stat-label">Subjects</div>
              <div class="stat-value">${uiState.subjects.size}</div>
            </div>
          </div>

          <div class="callout">
            <strong>Overall Insight:</strong> $overallAdvice
          </div>

          $cutoffHtml

          <table>
            <thead>
              <tr>
                <th>Subject</th>
                <th>Base Att / Total</th>
                <th>OD/ML</th>
                <th>Effective %</th>
                <th>Zone</th>
                <th>Recommendation</th>
              </tr>
            </thead>
            <tbody>
              $rowsHtml
            </tbody>
          </table>

          <div class="footer">
            Exported from BunkSmart • Smart Attendance &amp; Bunk Calculator
          </div>
        </body>
        </html>
        """.trimIndent()
    }

    fun printAttendanceReport(context: Context, uiState: AttendanceUiState) {
        val html = buildHtmlReport(uiState)
        val webView = WebView(context)
        webView.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
                val jobName = "BunkSmart_Attendance_Report"
                val adapter = webView.createPrintDocumentAdapter(jobName)
                printManager.print(jobName, adapter, PrintAttributes.Builder().build())
            }
        }
        webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
    }

    private fun escapeHtml(text: String): String = text
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
}
