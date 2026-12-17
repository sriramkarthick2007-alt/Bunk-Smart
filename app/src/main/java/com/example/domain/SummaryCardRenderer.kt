package com.example.domain

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import com.example.ui.AttendanceUiState
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object SummaryCardRenderer {

    fun renderPngBytes(uiState: AttendanceUiState): ByteArray {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor("#0B1120"), Color.parseColor("#131E38"), Color.parseColor("#0F172A")),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle glow circle top-right
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 37, 99, 235)
        }
        canvas.drawCircle(width - 140f, 120f, 260f, glowPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 52f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 28f
        }
        val monoBoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 64f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }

        // Header
        canvas.drawText("BunkSmart", 64f, 108f, titlePaint)
        val semesterLabel = uiState.activeSemester?.name ?: "Semester"
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        canvas.drawText("$semesterLabel • $dateStr", 64f, 152f, subtitlePaint)

        // Hero Card
        val heroRect = RectF(64f, 190f, width - 64f, 520f)
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#162033")
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2A3B58")
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        canvas.drawRoundRect(heroRect, 32f, 32f, cardPaint)
        canvas.drawRoundRect(heroRect, 32f, 32f, borderPaint)

        val overall = uiState.overallSnapshot
        val statusColor = when (overall.status) {
            AttendanceStatus.SAFE -> Color.parseColor("#34D399")
            AttendanceStatus.WARNING -> Color.parseColor("#FBBF24")
            AttendanceStatus.CRITICAL -> Color.parseColor("#F87171")
            AttendanceStatus.NO_DATA -> Color.parseColor("#94A3B8")
        }

        // Progress ring in Hero Card
        val ringCenterX = 215f
        val ringCenterY = 355f
        val ringRadius = 104f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#26354D")
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
        }
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
        }
        val ringBounds = RectF(
            ringCenterX - ringRadius,
            ringCenterY - ringRadius,
            ringCenterX + ringRadius,
            ringCenterY + ringRadius,
        )
        canvas.drawArc(ringBounds, -90f, 360f, false, trackPaint)
        if (overall.total > 0) {
            val sweep = ((overall.percentage.toFloat().coerceIn(0f, 100f)) / 100f) * 360f
            canvas.drawArc(ringBounds, -90f, sweep, false, arcPaint)
        }

        val pctText = if (overall.total > 0) String.format(Locale.US, "%.1f%%", overall.percentage) else "--%"
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 40f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(pctText, ringCenterX, ringCenterY + 14f, pctPaint)

        // Hero stats on right
        val statTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Overall Attendance", 365f, 265f, statTitlePaint)
        canvas.drawText("${overall.attended} / ${overall.total} classes", 365f, 315f, subtitlePaint)
        canvas.drawText(
            "Target ${uiState.targetPercentage}% • Condonation ${uiState.condonationPercentage}%",
            365f,
            360f,
            subtitlePaint,
        )

        val advicePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = statusColor
            textSize = 27f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val adviceStr = when (val adv = overall.advice) {
            is BunkAdvice.SafeToBunk -> if (adv.count == 0) "On track — 0 bunks left" else "Safe to bunk ${adv.count} classes"
            is BunkAdvice.NeedToAttend -> "Attend next ${adv.count} to reach ${adv.targetPercent}%"
            is BunkAdvice.ImpossibleTarget -> "100% target unreachable"
            BunkAdvice.NoClassesYet -> "No classes conducted yet"
        }
        canvas.drawText(adviceStr, 365f, 425f, advicePaint)
        canvas.drawText("OD/ML Logged: ${uiState.totalOdMlClasses}", 365f, 472f, subtitlePaint)

        // 3 Zone Summary Tiles
        val safeCount = uiState.subjects.count { it.snapshot.status == AttendanceStatus.SAFE }
        val condCount = uiState.subjects.count { it.snapshot.status == AttendanceStatus.WARNING }
        val critCount = uiState.subjects.count { it.snapshot.status == AttendanceStatus.CRITICAL }

        val tileWidth = (width - 128f - 32f) / 3f
        val tileTop = 550f
        val tileBottom = 680f
        val zones = listOf(
            Triple("SAFE", safeCount, Color.parseColor("#34D399")),
            Triple("CONDONATION", condCount, Color.parseColor("#FBBF24")),
            Triple("CRITICAL", critCount, Color.parseColor("#F87171")),
        )
        zones.forEachIndexed { idx, (label, count, accent) ->
            val left = 64f + idx * (tileWidth + 16f)
            val rect = RectF(left, tileTop, left + tileWidth, tileBottom)
            canvas.drawRoundRect(rect, 22f, 22f, cardPaint)
            canvas.drawRoundRect(rect, 22f, 22f, borderPaint)

            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accent
                textSize = 22f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            canvas.drawText(label, left + 24f, tileTop + 44f, labelPaint)
            canvas.drawText(count.toString(), left + 24f, tileTop + 106f, monoBoldPaint)
        }

        // Subject Highlights List
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("Subject Breakdown", 64f, 745f, sectionPaint)

        var rowY = 780f
        val rowHeight = 76f
        uiState.subjects.take(6).forEach { item ->
            val snap = item.snapshot
            val barColor = when (snap.status) {
                AttendanceStatus.SAFE -> Color.parseColor("#34D399")
                AttendanceStatus.WARNING -> Color.parseColor("#FBBF24")
                AttendanceStatus.CRITICAL -> Color.parseColor("#F87171")
                AttendanceStatus.NO_DATA -> Color.parseColor("#94A3B8")
            }

            val rowRect = RectF(64f, rowY, width - 64f, rowY + rowHeight)
            canvas.drawRoundRect(rowRect, 18f, 18f, cardPaint)
            canvas.drawRoundRect(rowRect, 18f, 18f, borderPaint)

            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val truncatedName = if (item.entity.name.length > 28) item.entity.name.take(26) + "..." else item.entity.name
            canvas.drawText(truncatedName, 90f, rowY + 36f, namePaint)

            val detailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 21f
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
            }
            canvas.drawText("${snap.attended}/${snap.total} • ${item.entity.odMlClasses} OD/ML", 90f, rowY + 62f, detailPaint)

            val rightPct = if (snap.total > 0) String.format(Locale.US, "%.1f%%", snap.percentage) else "--%"
            val rightPctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = barColor
                textSize = 28f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            canvas.drawText(rightPct, width - 90f, rowY + 46f, rightPctPaint)

            rowY += rowHeight + 14f
        }

        // Footer
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 24f
        }
        canvas.drawText("Generated with BunkSmart • Smart Attendance & Bunk Calculator", 64f, height - 48f, footerPaint)

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }

    fun renderBunkPassPngBytes(uiState: AttendanceUiState): ByteArray {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val overall = uiState.overallSnapshot
        val isSafe = overall.status == AttendanceStatus.SAFE
        val isWarning = overall.status == AttendanceStatus.WARNING
        val isCritical = overall.status == AttendanceStatus.CRITICAL

        val accentHex = when {
            isSafe -> "#10B981"
            isWarning -> "#F59E0B"
            isCritical -> "#EF4444"
            else -> "#60A5FA"
        }
        val bgTopHex = when {
            isSafe -> "#06281E"
            isWarning -> "#2B1906"
            isCritical -> "#2E0B10"
            else -> "#0F172A"
        }
        val accentColor = Color.parseColor(accentHex)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                intArrayOf(Color.parseColor(bgTopHex), Color.parseColor("#0B1120")),
                null,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Ticket Card Shell
        val cardLeft = 72f
        val cardTop = 96f
        val cardRight = width - 72f
        val cardBottom = height - 96f
        val cardRect = RectF(cardLeft, cardTop, cardRight, cardBottom)
        val ticketBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111827") }
        val ticketBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawRoundRect(cardRect, 40f, 40f, ticketBg)
        canvas.drawRoundRect(cardRect, 40f, 40f, ticketBorder)

        // Top Colored Banner inside Pass
        val bannerRect = RectF(cardLeft + 24f, cardTop + 24f, cardRight - 24f, cardTop + 210f)
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 38
        }
        canvas.drawRoundRect(bannerRect, 28f, 28f, bannerPaint)

        val tagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 26f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText("BUNKSMART OFFICIAL PASS", cardLeft + 56f, cardTop + 82f, tagPaint)

        val headline = when {
            isSafe -> "CERTIFIED SAFE BUNKER"
            isWarning || isCritical -> "EMERGENCY ATTENDANCE ALERT"
            else -> "BUNK PASS PENDING"
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 44f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(headline, cardLeft + 56f, cardTop + 144f, headPaint)

        val subLine = when (val adv = overall.advice) {
            is BunkAdvice.SafeToBunk -> if (adv.count == 0) {
                "On track — 0 classes safe right now!"
            } else {
                "Certified Safe Bunker — ${adv.count} ${if (adv.count == 1) "class" else "classes"} safe!"
            }
            is BunkAdvice.NeedToAttend -> "Attend next ${adv.count} classes continuously to reach ${adv.targetPercent}%"
            is BunkAdvice.ImpossibleTarget -> "100% target cannot be recovered"
            BunkAdvice.NoClassesYet -> "Log your first class to unlock your pass"
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            textSize = 26f
        }
        canvas.drawText(subLine, cardLeft + 56f, cardTop + 188f, subPaint)

        // Giant Overall % Display
        val bigPct = if (overall.total > 0) String.format(Locale.US, "%.1f%%", overall.percentage) else "--%"
        val bigPctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 148f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        canvas.drawText(bigPct, cardLeft + 56f, cardTop + 400f, bigPctPaint)

        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 28f
        }
        val semesterName = uiState.activeSemester?.name ?: "Semester"
        canvas.drawText(
            "$semesterName • ${overall.attended}/${overall.total} classes • Target ${uiState.targetPercentage}%",
            cardLeft + 56f,
            cardTop + 455f,
            metaPaint,
        )

        // Perforated Divider Line + Ticket Cutouts
        val dividerY = cardTop + 520f
        val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            strokeWidth = 3f
        }
        var dashX = cardLeft + 44f
        while (dashX < cardRight - 44f) {
            canvas.drawLine(dashX, dividerY, (dashX + 18f).coerceAtMost(cardRight - 44f), dividerY, dashPaint)
            dashX += 32f
        }
        val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(bgTopHex) }
        canvas.drawCircle(cardLeft, dividerY, 26f, cutoutPaint)
        canvas.drawCircle(cardRight, dividerY, 26f, cutoutPaint)

        // Streak & Badges Summary Box
        val unlockedCount = uiState.streakSummary.badges.count { it.isUnlocked }
        val streakBox = RectF(cardLeft + 48f, dividerY + 46f, cardRight - 48f, dividerY + 186f)
        val boxBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E293B") }
        canvas.drawRoundRect(streakBox, 24f, 24f, boxBg)

        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(
            "Streak: ${uiState.streakSummary.currentStreakDays}d • Badges Unlocked: $unlockedCount/${uiState.streakSummary.badges.size}",
            cardLeft + 80f,
            dividerY + 104f,
            whiteBold,
        )
        val unlockedNames = uiState.streakSummary.badges.filter { it.isUnlocked }.joinToString(" • ") { it.title }
            .ifEmpty { "Keep attending full days to unlock badges!" }
        canvas.drawText(
            if (unlockedNames.length > 52) unlockedNames.take(50) + "..." else unlockedNames,
            cardLeft + 80f,
            dividerY + 150f,
            subPaint,
        )

        // Top Subjects Mini-List
        var rowY = dividerY + 230f
        canvas.drawText("Subject Status", cardLeft + 52f, rowY, whiteBold)
        rowY += 28f
        uiState.subjects.take(4).forEach { item ->
            val snap = item.snapshot
            val sColor = when (snap.status) {
                AttendanceStatus.SAFE -> Color.parseColor("#34D399")
                AttendanceStatus.WARNING -> Color.parseColor("#FBBF24")
                AttendanceStatus.CRITICAL -> Color.parseColor("#F87171")
                AttendanceStatus.NO_DATA -> Color.parseColor("#94A3B8")
            }
            val rowRect = RectF(cardLeft + 48f, rowY, cardRight - 48f, rowY + 68f)
            canvas.drawRoundRect(rowRect, 16f, 16f, boxBg)
            val nameP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 26f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val nameTxt = if (item.entity.name.length > 26) item.entity.name.take(24) + "..." else item.entity.name
            canvas.drawText(nameTxt, cardLeft + 74f, rowY + 43f, nameP)

            val pctP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = sColor
                textSize = 26f
                textAlign = Paint.Align.RIGHT
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }
            val pctStr = if (snap.total > 0) String.format(Locale.US, "%.1f%%", snap.percentage) else "--%"
            canvas.drawText(pctStr, cardRight - 74f, rowY + 43f, pctP)
            rowY += 82f
        }

        // Bottom Stamp & Date
        val dateStr = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date())
        canvas.drawText("Issued $dateStr • BunkSmart", cardLeft + 56f, cardBottom - 44f, metaPaint)

        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        bitmap.recycle()
        return out.toByteArray()
    }
}
