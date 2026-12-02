package com.spoilershield.engine

import android.graphics.Bitmap

/**
 * Extension point for FUTURE on-device OCR (memes, screenshots, thumbnails, video captions).
 * Not implemented in v1: no OCR runs and no images are captured. A future implementation would
 * use an on-device recogniser (e.g. ML Kit bundled text recognition), run only on user request or
 * on throttled, explicitly-enabled surfaces, and feed its text through [KeywordMatcher].
 */
interface ImageSpoilerDetector {
    suspend fun extractText(image: Bitmap): String
}

object NoOpImageSpoilerDetector : ImageSpoilerDetector {
    override suspend fun extractText(image: Bitmap): String = ""
}
