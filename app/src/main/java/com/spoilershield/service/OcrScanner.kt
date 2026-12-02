package com.spoilershield.service

import android.accessibilityservice.AccessibilityService
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.view.Display
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

data class OcrBlock(val text: String, val rect: Rect)

/**
 * On-device OCR of the current screen. The screenshot lives only in memory, is read by ML Kit's
 * bundled (offline) text recogniser and is recycled right away. Nothing is saved or sent anywhere.
 */
class OcrScanner(private val service: AccessibilityService) {
    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }
    private var lastHash = 0
    var busy = false
        private set

    val supported get() = Build.VERSION.SDK_INT >= 30

    /** Calls [done] with null if the screen is unchanged or the screenshot failed. */
    fun scan(done: (List<OcrBlock>?) -> Unit) {
        if (!supported || busy) { done(null); return }
        busy = true
        capture(done)
    }

    private fun capture(done: (List<OcrBlock>?) -> Unit) {
        if (Build.VERSION.SDK_INT < 30) { busy = false; done(null); return }
        try {
            service.takeScreenshot(Display.DEFAULT_DISPLAY, service.mainExecutor,
                object : AccessibilityService.TakeScreenshotCallback {
                    override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                        var bmp: Bitmap? = null
                        try {
                            val hb = result.hardwareBuffer
                            val hw = Bitmap.wrapHardwareBuffer(hb, result.colorSpace)
                            bmp = hw?.copy(Bitmap.Config.ARGB_8888, false)
                            hw?.recycle()
                            hb.close()
                        } catch (_: Throwable) { bmp = null }
                        val b = bmp
                        if (b == null) { busy = false; done(null); return }
                        val h = fingerprint(b)
                        if (h == lastHash) { b.recycle(); busy = false; done(null); return }
                        lastHash = h
                        recognize(b, done)
                    }

                    override fun onFailure(errorCode: Int) { busy = false; done(null) }
                })
        } catch (_: Throwable) { busy = false; done(null) }
    }

    private fun recognize(b: Bitmap, done: (List<OcrBlock>?) -> Unit) {
        try {
            recognizer.process(InputImage.fromBitmap(b, 0))
                .addOnSuccessListener { r ->
                    val out = r.textBlocks.mapNotNull { tb -> tb.boundingBox?.let { OcrBlock(tb.text, Rect(it)) } }
                    b.recycle(); busy = false; done(out)
                }
                .addOnFailureListener { b.recycle(); busy = false; done(null) }
        } catch (_: Throwable) { b.recycle(); busy = false; done(null) }
    }

    /** Cheap 16x32 thumbnail hash so an unchanged screen is never re-recognised. */
    private fun fingerprint(b: Bitmap): Int {
        val s = Bitmap.createScaledBitmap(b, 16, 32, false)
        val px = IntArray(16 * 32)
        s.getPixels(px, 0, 16, 0, 0, 16, 32)
        if (s !== b) s.recycle()
        for (i in px.indices) px[i] = px[i] and 0xFFF0F0F0.toInt()
        return px.contentHashCode()
    }

    fun reset() { lastHash = 0 }
    fun close() { runCatching { recognizer.close() } }
}
