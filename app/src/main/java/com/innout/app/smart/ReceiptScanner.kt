package com.innout.app.smart

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.innout.app.data.CategoryCatalog
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

object ReceiptScanner {

    suspend fun scanReceipt(
        context: Context,
        imageUri: Uri,
        learnedRules: Map<String, String>,
        catalog: CategoryCatalog,
    ): ParsedTransactionInput? {
        val rawText = recognizeText(context, imageUri) ?: return null
        return TransactionTextParser.parseReceiptText(rawText, learnedRules, catalog)
    }

    private suspend fun recognizeText(context: Context, uri: Uri): String? =
        suspendCancellableCoroutine { cont ->
            val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull()
            if (image == null) {
                cont.resume(null)
                return@suspendCancellableCoroutine
            }
            val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    if (cont.isActive) cont.resume(result.text)
                }
                .addOnFailureListener {
                    recognizer.close()
                    if (cont.isActive) cont.resume(null)
                }
        }
}
