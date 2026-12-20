package slate.api

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.jetbrains.skia.Canvas
import slate.nt.NtClient

data class SubCanvas(
    val canvas: Canvas,
    val width: Float,
    val height: Float,
    val mouseX: Float,
    val mouseY: Float,
    val isHovered: Boolean,
    val isMouseDown: Boolean
)

class ModuleContext(
    val nt: NtClient,
    val params: JsonObject = JsonObject(emptyMap())
) {
    fun stringParam(key: String, default: String = ""): String =
        params[key]?.jsonPrimitive?.content ?: default

    fun intParam(key: String, default: Int = 0): Int =
        params[key]?.jsonPrimitive?.intOrNull ?: default

    fun doubleParam(key: String, default: Double = 0.0): Double =
        params[key]?.jsonPrimitive?.doubleOrNull ?: default

    fun boolParam(key: String, default: Boolean = false): Boolean =
        params[key]?.jsonPrimitive?.booleanOrNull ?: default
}

interface DashboardModule {
    fun render(view: SubCanvas)
    fun onDispose() {}
}
