package com.innout.app.capture

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.lifecycleScope
import com.innout.app.QuickAddActivity
import com.innout.app.data.InNOutRepository
import com.innout.app.smart.ParsedTransactionInput
import com.innout.app.smart.ReceiptScanner
import com.innout.app.smart.TransactionTextParser
import kotlinx.coroutines.launch

/**
 * Receives shared payment text or receipt images from other apps' Share sheet, parses them, and
 * forwards pre-filled details into [QuickAddActivity].
 */
class ShareEntryActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val repo = InNOutRepository.get(this)
        val settings = repo.settings
        val learned = settings.learnedCategoryRules.value
        val catalog = settings.catalog.value

        if (intent?.action != Intent.ACTION_SEND) {
            finishAndRemoveTask()
            return
        }

        val mime = intent.type.orEmpty()
        when {
            mime.startsWith("text/") -> {
                val text = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
                val parsed = TransactionTextParser.parseVoiceOrSharedText(text, learned, catalog)
                launchQuickAdd(parsed, fallbackNotice = "Couldn't find an amount in shared text.")
            }
            mime.startsWith("image/") -> {
                val uri = extractStreamUri(intent)
                if (uri == null) {
                    Toast.makeText(this, "No image received.", Toast.LENGTH_SHORT).show()
                    finishAndRemoveTask()
                    return
                }
                lifecycleScope.launch {
                    val parsed = ReceiptScanner.scanReceipt(this@ShareEntryActivity, uri, learned, catalog)
                    launchQuickAdd(parsed, fallbackNotice = "Couldn't read a total from that receipt.")
                }
            }
            else -> finishAndRemoveTask()
        }
    }

    @Suppress("DEPRECATION")
    private fun extractStreamUri(intent: Intent): Uri? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            intent.getParcelableExtra(Intent.EXTRA_STREAM)
        }

    private fun launchQuickAdd(parsed: ParsedTransactionInput?, fallbackNotice: String) {
        if (parsed == null) {
            Toast.makeText(this, fallbackNotice, Toast.LENGTH_SHORT).show()
            startActivity(Intent(this, QuickAddActivity::class.java))
        } else {
            val quickIntent = Intent(this, QuickAddActivity::class.java).apply {
                putExtra(QuickAddActivity.EXTRA_PREFILL_AMOUNT, parsed.amount)
                putExtra(QuickAddActivity.EXTRA_PREFILL_TITLE, parsed.title)
                putExtra(QuickAddActivity.EXTRA_PREFILL_TYPE, parsed.type.key)
                parsed.paymentMethod?.let { putExtra(QuickAddActivity.EXTRA_PREFILL_PAYMENT_METHOD, it.key) }
                parsed.cardLast4?.let { putExtra(QuickAddActivity.EXTRA_CARD_LAST4, it) }
                parsed.cardRuleKey?.let { putExtra(QuickAddActivity.EXTRA_CARD_RULE_KEY, it) }
                parsed.categoryId?.let { putExtra(QuickAddActivity.EXTRA_CATEGORY_ID, it) }
                putExtra(QuickAddActivity.EXTRA_SOURCE_LABEL, "Share")
            }
            startActivity(quickIntent)
        }
        finishAndRemoveTask()
    }
}
