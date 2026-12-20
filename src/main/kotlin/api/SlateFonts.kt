package slate.api

import org.jetbrains.skia.Data
import org.jetbrains.skia.Font
import org.jetbrains.skia.FontMgr
import org.jetbrains.skia.Typeface

object SlateFonts {
    val regularTypeface: Typeface by lazy { loadResourceTypeface("/fonts/DejaVuSans.ttf") }
    val boldTypeface: Typeface by lazy { loadResourceTypeface("/fonts/DejaVuSans-Bold.ttf") }

    fun regular(size: Float): Font = Font(regularTypeface, size)
    fun bold(size: Float): Font = Font(boldTypeface, size)

    private fun loadResourceTypeface(path: String): Typeface {
        val bytes = SlateFonts::class.java.getResourceAsStream(path)?.readBytes()
            ?: error("Missing bundled font resource: $path")
        return FontMgr.default.makeFromData(Data.makeFromBytes(bytes))
            ?: error("Failed to parse font data: $path")
    }
}
