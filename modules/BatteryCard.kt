package modules

import org.jetbrains.skia.*
import slate.api.*

class BatteryCard(ctx: ModuleContext) : DashboardModule {
    private val label = ctx.stringParam("label", "Battery")
    private val topic = ctx.stringParam("topic", "/SmartDashboard/BatteryVoltage")
    private val voltage by ctx.nt.double(topic, 0.0)

    private val cardPaint = Paint().apply { color = 0xFF1E1E2E.toInt() }
    private val barPaint = Paint().apply { color = 0xFFA6E3A1.toInt() }
    private val textPaint = Paint().apply { color = 0xFFCDD6F4.toInt() }
    private val font = Font(FontMgr.default.matchFamilyStyle("DejaVu Sans", FontStyle.BOLD), 28f)

    override fun render(view: SubCanvas) {
        view.canvas.drawRRect(RRect.makeXYWH(0f, 0f, view.width, view.height, 16f), cardPaint)

        val fillRatio = ((voltage - 10.0) / 3.0).toFloat().coerceIn(0f, 1f)
        view.canvas.drawRect(Rect.makeXYWH(24f, view.height - 50f, (view.width - 48f) * fillRatio, 24f), barPaint)

        view.canvas.drawString("$label: ${"%.2f".format(voltage)} V", 24f, 56f, font, textPaint)
    }
}
