package slate.render

import org.jetbrains.skia.*
import slate.api.DashboardModule
import slate.api.SubCanvas

data class PlacedModule(
    val id: String,
    val normX: Float,
    val normY: Float,
    val normW: Float,
    val normH: Float,
    val instance: DashboardModule
)

class BoardRenderer(
    var designWidth: Float = 1920f,
    var designHeight: Float = 1080f
) {
    var backgroundColor: Int = 0xFF11111B.toInt()
    var modules: List<PlacedModule> = emptyList()

    var globalMouseX: Float = -1f
    var globalMouseY: Float = -1f
    var isMouseDown: Boolean = false

    private val bgPaint = Paint()
    private val errorBgPaint = Paint().apply { color = 0x33F38BA8 }
    private val errorBorderPaint = Paint().apply {
        color = 0xFFF38BA8.toInt()
        mode = PaintMode.STROKE
        strokeWidth = 2f
    }
    private val errorTextPaint = Paint().apply { color = 0xFFF38BA8.toInt() }
    private val errorFont = Font(FontMgr.default.matchFamilyStyle("DejaVu Sans", FontStyle.NORMAL), 16f)

    fun render(canvas: Canvas, windowWidth: Int, windowHeight: Int) {
        val winW = windowWidth.toFloat()
        val winH = windowHeight.toFloat()
        if (winW <= 0f || winH <= 0f) return

        bgPaint.color = backgroundColor
        canvas.drawRect(Rect.makeWH(winW, winH), bgPaint)

        // Normalize mouse into 0..1 space
        val normMouseX = if (globalMouseX >= 0f) globalMouseX / winW else -1f
        val normMouseY = if (globalMouseY >= 0f) globalMouseY / winH else -1f

        for (mod in modules) {
            // Actual screen pixel rectangle from 0..1 normalized bounds
            val screenX = mod.normX * winW
            val screenY = mod.normY * winH
            val screenW = mod.normW * winW
            val screenH = mod.normH * winH

            // Virtual pixel size in 1920x1080 design coordinates
            val virtualW = mod.normW * designWidth
            val virtualH = mod.normH * designHeight

            val hovered = normMouseX in mod.normX..(mod.normX + mod.normW) &&
                          normMouseY in mod.normY..(mod.normY + mod.normH)

            // Map mouse into module's local virtual coordinate space (0..virtualW, 0..virtualH)
            val localMouseX = ((normMouseX - mod.normX) / mod.normW) * virtualW
            val localMouseY = ((normMouseY - mod.normY) / mod.normH) * virtualH

            val subCanvas = SubCanvas(
                canvas = canvas,
                width = virtualW,
                height = virtualH,
                mouseX = localMouseX,
                mouseY = localMouseY,
                isHovered = hovered,
                isMouseDown = isMouseDown && hovered
            )

            val saveCount = canvas.save()
            try {
                canvas.clipRect(Rect.makeXYWH(screenX, screenY, screenW, screenH))
                canvas.translate(screenX, screenY)
                canvas.scale(screenW / virtualW, screenH / virtualH)
                mod.instance.render(subCanvas)
            } catch (t: Throwable) {
                canvas.restoreToCount(saveCount)
                canvas.save()
                canvas.clipRect(Rect.makeXYWH(screenX, screenY, screenW, screenH))
                canvas.translate(screenX, screenY)
                canvas.drawRect(Rect.makeWH(screenW, screenH), errorBgPaint)
                canvas.drawRect(Rect.makeWH(screenW, screenH), errorBorderPaint)
                canvas.drawString("Error in '${mod.id}': ${t.message}", 10f, 24f, errorFont, errorTextPaint)
            } finally {
                canvas.restoreToCount(saveCount)
            }
        }
    }
}
