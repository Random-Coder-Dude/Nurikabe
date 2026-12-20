import org.jetbrains.skia.Canvas
import org.jetbrains.skiko.SkiaLayer
import org.jetbrains.skiko.SkikoRenderDelegate
import slate.config.BoardConfig
import slate.loader.ModuleCompiler
import slate.nt.NtClient
import slate.render.BoardRenderer
import java.awt.Dimension
import java.awt.FileDialog
import java.awt.Frame
import java.awt.KeyboardFocusManager
import java.awt.event.*
import java.io.File
import java.util.prefs.Preferences
import javax.swing.*

private val prefs: Preferences = Preferences.userRoot().node("slate/dashboard")
private const val PREF_LAST_JSON = "last_board_json"

private fun promptForBoardJson(owner: Frame?, currentFile: File?): File? {
    val startDir = currentFile?.parentFile?.takeIf { it.exists() }
        ?: File(System.getProperty("user.home")).takeIf { it.exists() }
        ?: File(System.getProperty("user.dir")).takeIf { it.exists() }

    return try {
        val dialog = FileDialog(owner, "Select Slate board.json", FileDialog.LOAD).apply {
            directory = startDir?.absolutePath
            file = "*.json"
            isVisible = true
        }
        val selected = dialog.file ?: return null
        File(dialog.directory, selected).also {
            prefs.put(PREF_LAST_JSON, it.absolutePath)
        }
    } catch (t: Throwable) {
        t.printStackTrace()
        null
    }
}

fun main(args: Array<String>) {
    Thread.setDefaultUncaughtExceptionHandler { _, throwable ->
        throwable.printStackTrace()
        runCatching { File("slate-crash.log").writeText(throwable.stackTraceToString()) }
        JOptionPane.showMessageDialog(
            null,
            throwable.stackTraceToString().take(1500),
            "Slate Fatal Error",
            JOptionPane.ERROR_MESSAGE
        )
    }

    SwingUtilities.invokeLater {
        val cliFile = args.firstOrNull()?.let(::File)?.takeIf { it.exists() }
        val savedFile = prefs.get(PREF_LAST_JSON, null)?.let(::File)?.takeIf { it.exists() }

        var activeJsonFile: File? = cliFile ?: savedFile

        val nt = NtClient("Slate")
        val board = BoardRenderer()
        var frame: JFrame? = null

        fun loadBoard(jsonFile: File) {
            val config = try {
                BoardConfig.load(jsonFile)
            } catch (t: Throwable) {
                JOptionPane.showMessageDialog(
                    frame,
                    "Failed to parse ${jsonFile.name}:\n${t.message}",
                    "Slate Error",
                    JOptionPane.ERROR_MESSAGE
                )
                return
            }

            val srcDir = config.resolveSrcDir(jsonFile)
            val result = ModuleCompiler.compileAndLoad(srcDir)
            if (result.errors.isNotEmpty()) {
                JOptionPane.showMessageDialog(
                    frame,
                    "Compilation errors in ${srcDir.path}:\n\n" + result.errors.joinToString("\n"),
                    "Slate Compile Error",
                    JOptionPane.ERROR_MESSAGE
                )
                return
            }

            board.modules.forEach { it.instance.onDispose() }

            board.designWidth = config.width
            board.designHeight = config.height
            board.backgroundColor = config.parseBackgroundColor()
            board.modules = config.instantiateModules(nt, result.classes)

            if (config.team != null) nt.setTeam(config.team) else nt.setServer(config.ip)
            frame?.title = config.title
            activeJsonFile = jsonFile
        }

        val skiaLayer = SkiaLayer().apply {
            renderDelegate = object : SkikoRenderDelegate {
                override fun onRender(canvas: Canvas, width: Int, height: Int, nanoTime: Long) {
                    board.render(canvas, width, height)
                }
            }
            addMouseMotionListener(object : MouseMotionAdapter() {
                override fun mouseMoved(e: MouseEvent) {
                    board.globalMouseX = e.x.toFloat()
                    board.globalMouseY = e.y.toFloat()
                }
                override fun mouseDragged(e: MouseEvent) {
                    board.globalMouseX = e.x.toFloat()
                    board.globalMouseY = e.y.toFloat()
                }
            })
            addMouseListener(object : MouseAdapter() {
                override fun mousePressed(e: MouseEvent) { board.isMouseDown = true }
                override fun mouseReleased(e: MouseEvent) { board.isMouseDown = false }
                override fun mouseExited(e: MouseEvent) {
                    board.globalMouseX = -1f
                    board.globalMouseY = -1f
                }
            })
        }

        frame = JFrame("Slate").apply {
            defaultCloseOperation = JFrame.EXIT_ON_CLOSE
            contentPane.add(skiaLayer)
            preferredSize = Dimension(1280, 720)
            pack()
            setLocationRelativeTo(null)
            isVisible = true
        }

        if (activeJsonFile != null) {
            loadBoard(activeJsonFile!!)
        } else {
            promptForBoardJson(frame, null)?.let { loadBoard(it) }
        }

        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher { e ->
            if (e.id == KeyEvent.KEY_PRESSED && e.isControlDown) {
                when (e.keyCode) {
                    KeyEvent.VK_O -> {
                        promptForBoardJson(frame, activeJsonFile)?.let { loadBoard(it) }
                        true
                    }
                    KeyEvent.VK_R -> {
                        activeJsonFile?.let { loadBoard(it) }
                        true
                    }
                    else -> false
                }
            } else {
                false
            }
        }

        Timer(16) { skiaLayer.needRender() }.start()
    }
}
