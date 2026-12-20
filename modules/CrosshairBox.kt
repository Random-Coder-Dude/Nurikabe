package modules

import org.jetbrains.skia.*
import slate.api.*

class CrosshairBox : DashboardModule {
    private val bgPaint = Paint().apply { color = 0xFF181825.toInt() }
    private val linePaint = Paint().apply { color = 0xFF89B4FA.toInt(); strokeWidth = 3f }

    override fun render(view: SubCanvas) {
        view.canvas.drawRect(Rect.makeWH(view.width, view.height), bgPaint)
        if (view.isHovered) {
            view.canvas.drawLine(0f, view.mouseY, view.width, view.mouseY, linePaint)
            view.canvas.drawLine(view.mouseX, 0f, view.mouseX, view.height, linePaint)
            view.canvas.drawCircle(view.mouseX, view.mouseY, 24f, linePaint)
        }
    }
}
