package com.aamnnr.duitku.data.ocr

import android.graphics.Bitmap
import com.aamnnr.duitku.data.remote.CategoryRef
import com.aamnnr.duitku.data.remote.DraftPayload
import com.aamnnr.duitku.data.remote.ReceiptItem
import com.aamnnr.duitku.data.remote.ScanResponse
import com.aamnnr.duitku.domain.OcrLine
import com.aamnnr.duitku.domain.ReceiptParser
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Scan struk tanpa internet: model OCR ada di dalam aplikasi dan fotonya tidak dikirim ke mana pun. */
object LocalReceiptScanner {
    /** [guessed] = total hanya perkiraan karena baris "Total" tidak ditemukan. */
    data class Result(val response: ScanResponse, val guessed: Boolean)

    suspend fun scan(bitmap: Bitmap, categories: List<CategoryRef>, today: LocalDate = LocalDate.now()): Result {
        val text = recognize(bitmap)
        return withContext(Dispatchers.Default) {
            val rows = ReceiptParser.rows(text.textBlocks.flatMap { it.lines }.mapNotNull { l ->
                l.boundingBox?.let { OcrLine(l.text, it.left, it.top, it.bottom) }
            })
            val r = ReceiptParser.parse(rows, today)
            val draft = r.total?.let {
                DraftPayload(
                    type = "EXPENSE",
                    amount = it,
                    categoryId = ReceiptParser.guessCategory(r.merchant, rows, categories.filter { c -> c.type == "EXPENSE" }.map { c -> c.id to c.name }),
                    note = r.merchant,
                    date = (r.date ?: today).toString(),
                )
            }
            Result(ScanResponse(isReceipt = draft != null, merchant = r.merchant, items = r.items.map { ReceiptItem(it.first, it.second) }, draft = draft), r.guessed)
        }
    }

    private suspend fun recognize(bitmap: Bitmap): Text {
        val client = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            suspendCancellableCoroutine { cont ->
                client.process(InputImage.fromBitmap(bitmap, 0))
                    .addOnSuccessListener { cont.resume(it) }
                    .addOnFailureListener { cont.resumeWithException(it) }
            }
        } finally {
            client.close()
        }
    }
}
