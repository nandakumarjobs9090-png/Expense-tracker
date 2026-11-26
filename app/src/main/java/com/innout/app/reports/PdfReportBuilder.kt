package com.innout.app.reports

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.innout.app.data.AnalyticsCalculator
import com.innout.app.data.CategoryCatalog
import com.innout.app.data.Transaction
import com.innout.app.data.TransactionType
import com.innout.app.util.Money
import java.io.File
import java.io.OutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object PdfReportBuilder {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 40f
    private const val TOP_MARGIN = 48f
    private const val BOTTOM_MARGIN = 795f

    fun writeMonthlyPdf(
        outputStream: OutputStream,
        month: YearMonth,
        allTransactions: List<Transaction>,
        budgets: Map<String, Double>,
        catalog: CategoryCatalog,
        currencyCode: String,
    ) {
        val monthTxs = ReportGenerator.transactionsForMonth(allTransactions, month)
        val analytics = AnalyticsCalculator.compute(
            transactions = allTransactions,
            month = month.monthValue,
            year = month.year,
            budgets = budgets,
            today = LocalDate.now(),
            categoryName = { id -> catalog.category(id).displayName },
            formatMoney = { amount -> Money.format(amount, currencyCode) },
        )

        val monthTitle = "${month.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${month.year}"
        val document = PdfDocument()

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0F292E")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 11f
            isAntiAlias = true
        }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0F292E")
            textSize = 13f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10.5f
            isAntiAlias = true
        }
        val boldBodyPaint = Paint().apply {
            color = Color.BLACK
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val mutedPaint = Paint().apply {
            color = Color.GRAY
            textSize = 9.5f
            isAntiAlias = true
        }
        val rulePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 1f
        }

        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = TOP_MARGIN

        fun newPage() {
            document.finishPage(page)
            pageNumber++
            page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = TOP_MARGIN
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > BOTTOM_MARGIN) newPage()
        }

        // Header
        canvas.drawText("IN N OUT — Monthly Report", MARGIN_X, y, titlePaint)
        y += 18f
        canvas.drawText(
            "$monthTitle  ·  Generated ${LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)}",
            MARGIN_X,
            y,
            subtitlePaint,
        )
        y += 14f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, rulePaint)
        y += 22f

        // Summary
        canvas.drawText("Summary", MARGIN_X, y, sectionPaint)
        y += 18f
        canvas.drawText("Income: ${Money.format(analytics.totalIncome, currencyCode)}", MARGIN_X, y, bodyPaint)
        canvas.drawText("Spent: ${Money.format(analytics.totalSpent, currencyCode)}", 220f, y, bodyPaint)
        canvas.drawText("Net: ${Money.format(analytics.netCashflow, currencyCode)}", 400f, y, boldBodyPaint)
        y += 16f
        if (analytics.budget > 0) {
            val pct = ((analytics.totalSpent / analytics.budget) * 100).toInt()
            canvas.drawText(
                "Monthly Budget: ${Money.format(analytics.budget, currencyCode)} ($pct% used)",
                MARGIN_X,
                y,
                bodyPaint,
            )
            y += 18f
        } else {
            y += 6f
        }

        // Category breakdown
        val categoryTotals = analytics.spendingByCategory.entries.sortedByDescending { it.value }
        if (categoryTotals.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("Spending by Category", MARGIN_X, y, sectionPaint)
            y += 16f
            for ((categoryId, amount) in categoryTotals) {
                ensureSpace(16f)
                val catName = catalog.category(categoryId).displayName
                val share = if (analytics.totalSpent > 0) (amount / analytics.totalSpent) * 100.0 else 0.0
                val pct = String.format(Locale.getDefault(), "%.1f%%", share)
                canvas.drawText(catName, MARGIN_X, y, bodyPaint)
                canvas.drawText(pct, 340f, y, mutedPaint)
                canvas.drawText(Money.format(amount, currencyCode), 430f, y, bodyPaint)
                y += 15f
            }
            y += 10f
        }

        // Transactions table
        ensureSpace(40f)
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, rulePaint)
        y += 18f
        canvas.drawText("Transactions (${monthTxs.size})", MARGIN_X, y, sectionPaint)
        y += 18f

        canvas.drawText("Date", MARGIN_X, y, boldBodyPaint)
        canvas.drawText("Title", 110f, y, boldBodyPaint)
        canvas.drawText("Category", 300f, y, boldBodyPaint)
        canvas.drawText("Amount", 460f, y, boldBodyPaint)
        y += 8f
        canvas.drawLine(MARGIN_X, y, PAGE_WIDTH - MARGIN_X, y, rulePaint)
        y += 14f

        val dateFmt = DateTimeFormatter.ofPattern("MMM d", Locale.getDefault())
        for (tx in monthTxs) {
            ensureSpace(18f)
            val dateStr = Instant.ofEpochMilli(tx.dateMillis)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
                .format(dateFmt)
            val catName = catalog.category(tx.categoryId).displayName.take(20)
            val title = tx.title.take(28)
            val sign = if (tx.type == TransactionType.INCOME) "+" else "-"
            val amtStr = "$sign${Money.format(tx.amount, currencyCode)}"

            canvas.drawText(dateStr, MARGIN_X, y, bodyPaint)
            canvas.drawText(title, 110f, y, bodyPaint)
            canvas.drawText(catName, 300f, y, mutedPaint)
            canvas.drawText(amtStr, 460f, y, bodyPaint)
            y += 16f
        }

        document.finishPage(page)
        document.writeTo(outputStream)
        document.close()
    }

    fun shareReport(
        context: Context,
        fileName: String,
        mimeType: String,
        writeContent: (OutputStream) -> Unit,
    ) {
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.outputStream().use(writeContent)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share $fileName"))
    }
}
