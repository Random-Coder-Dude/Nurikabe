import org.jetbrains.skia.*
import org.jetbrains.skiko.*
import slate.nt.NtClient
import java.awt.Dimension
import javax.swing.JFrame
import javax.swing.SwingUtilities
import javax.swing.Timer

fun main() = SwingUtilities.invokeLater {
    val nt = NtClient("Slate").apply {
        setServer("127.0.0.1") // Or setTeam(yourTeamNumber)
    }

    var batteryVoltage by nt.double("/SmartDashboard/BatteryVoltage", 0.0)
    var testCounter by nt.double("/Slate/Heartbeat", 0.0)

    val skiaLayer = SkiaLayer()
    skiaLayer.renderDelegate = object : SkikoRenderDelegate {
        private val bgPaint = Paint().apply { color = 0xFF1E1E2E.toInt() }
        private val connectedPaint = Paint().apply { color = 0xFFA6E3A1.toInt() }
        private val disconnectedPaint = Paint().apply { color = 0xFFF38BA8.toInt() }
        private val textPaint = Paint().apply { color = 0xFF11111B.toInt() }
        private val typeface = FontMgr.default.matchFamilyStyle("DejaVu Sans", FontStyle.BOLD)
        private val font = Font(typeface, 22f)

        override fun onRender(canvas: Canvas, width: Int, height: Int, nanoTime: Long) {
            testCounter += 1.0

            canvas.drawRect(Rect.makeWH(width.toFloat(), height.toFloat()), bgPaint)

            val pillPaint = if (nt.isConnected) connectedPaint else disconnectedPaint
            val statusText = if (nt.isConnected) "NT4: CONNECTED" else "NT4: DISCONNECTED (127.0.0.1)"

            canvas.drawRRect(RRect.makeXYWH(40f, 40f, 440f, 130f, 12f), pillPaint)
            canvas.drawString(statusText, 65f, 88f, font, textPaint)
            canvas.drawString("Battery: ${"%.2f".format(batteryVoltage)} V", 65f, 132f, font, textPaint)
        }
    }

    JFrame("Slate").apply {
        defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        contentPane.add(skiaLayer)
        preferredSize = Dimension(800, 600)
        pack()
        setLocationRelativeTo(null)
        isVisible = true
    }

    // ~60 FPS repaint loop
    Timer(16) { skiaLayer.needRedraw() }.start()
}
