package slate.config

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import slate.api.DashboardModule
import slate.api.ModuleContext
import slate.nt.NtClient
import slate.render.PlacedModule
import java.io.File

@Serializable
data class ModulePlacement(
    val module: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val params: JsonObject = JsonObject(emptyMap())
)

@Serializable
data class BoardConfig(
    val title: String = "Slate",
    val ip: String = "127.0.0.1",
    val team: Int? = null,
    val width: Float = 1920f,
    val height: Float = 1080f,
    val background: String = "#11111B",
    val srcDir: String = "./src",
    val modules: List<ModulePlacement> = emptyList()
) {
    fun resolveSrcDir(jsonFile: File): File {
        val raw = File(srcDir)
        return if (raw.isAbsolute) raw else File(jsonFile.parentFile, srcDir).canonicalFile
    }

    fun parseBackgroundColor(): Int {
        val hex = background.removePrefix("#")
        return when (hex.length) {
            6 -> (0xFF000000L or hex.toLong(16)).toInt()
            8 -> hex.toLong(16).toInt()
            else -> 0xFF11111B.toInt()
        }
    }

    fun instantiateModules(
        nt: NtClient,
        loadedClasses: Map<String, Class<out DashboardModule>>
    ): List<PlacedModule> = modules.mapNotNull { entry ->
        val clazz = loadedClasses[entry.module] ?: run {
            println("Warning: Class '${entry.module}' not found in compiled modules.")
            return@mapNotNull null
        }

        val instance = try {
            val ctxCtor = clazz.constructors.firstOrNull {
                it.parameterCount == 1 && it.parameterTypes[0] == ModuleContext::class.java
            }
            if (ctxCtor != null) {
                ctxCtor.newInstance(ModuleContext(nt, entry.params)) as DashboardModule
            } else {
                clazz.getDeclaredConstructor().newInstance() as DashboardModule
            }
        } catch (t: Throwable) {
            println("Error instantiating '${entry.module}': ${t.message}")
            return@mapNotNull null
        }

        PlacedModule(
            id = entry.module,
            normX = entry.x / width,
            normY = entry.y / height,
            normW = entry.w / width,
            normH = entry.h / height,
            instance = instance
        )
    }

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun load(file: File): BoardConfig =
            json.decodeFromString(file.readText())
    }
}
