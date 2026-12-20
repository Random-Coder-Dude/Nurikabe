package slate.loader

import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.common.arguments.K2JVMCompilerArguments
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSeverity
import org.jetbrains.kotlin.cli.common.messages.CompilerMessageSourceLocation
import org.jetbrains.kotlin.cli.common.messages.MessageCollector
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler
import org.jetbrains.kotlin.config.Services
import slate.api.DashboardModule
import java.io.File
import java.net.URLClassLoader
import java.nio.file.Files

object ModuleCompiler {
    data class CompileResult(
        val classes: Map<String, Class<out DashboardModule>>,
        val errors: List<String>
    )

    fun compileAndLoad(srcDir: File): CompileResult {
        if (!srcDir.exists() || !srcDir.isDirectory) {
            return CompileResult(emptyMap(), listOf("Source directory not found: ${srcDir.absolutePath}"))
        }

        val hostSrcRoot = File("src/main/kotlin").canonicalFile
        val ktFiles = srcDir.walkTopDown()
            .filter { it.isFile && it.extension == "kt" && !it.canonicalFile.startsWith(hostSrcRoot) }
            .toList()

        if (ktFiles.isEmpty()) {
            return CompileResult(emptyMap(), emptyList())
        }

        val outDir = Files.createTempDirectory("slate-modules-").toFile().apply { deleteOnExit() }
        val errors = mutableListOf<String>()

        val collector = object : MessageCollector {
            override fun clear() = errors.clear()
            override fun hasErrors(): Boolean = errors.isNotEmpty()
            override fun report(
                severity: CompilerMessageSeverity,
                message: String,
                location: CompilerMessageSourceLocation?
            ) {
                if (severity.isError) {
                    val loc = location?.let { "${File(it.path).name}:${it.line}: " } ?: ""
                    errors.add("$loc$message")
                }
            }
        }

        val args = K2JVMCompilerArguments().apply {
            freeArgs = ktFiles.map { it.absolutePath }
            destination = outDir.absolutePath
            classpath = System.getProperty("java.class.path")
            jdkHome = System.getProperty("java.home")
            noStdlib = true
            noReflect = true
            jvmTarget = "21"
            languageVersion = "1.9"
            apiVersion = "1.9"
            useK2 = false
            skipMetadataVersionCheck = true
        }

        val exitCode = K2JVMCompiler().exec(collector, Services.EMPTY, args)
        if (exitCode != ExitCode.OK || errors.isNotEmpty()) {
            return CompileResult(emptyMap(), errors.ifEmpty { listOf("Compilation failed ($exitCode)") })
        }

        val loader = URLClassLoader(arrayOf(outDir.toURI().toURL()), this::class.java.classLoader)
        val discovered = mutableMapOf<String, Class<out DashboardModule>>()

        outDir.walkTopDown()
            .filter { it.isFile && it.extension == "class" && !it.name.contains('$') }
            .forEach { classFile ->
                val className = classFile.relativeTo(outDir).path
                    .removeSuffix(".class")
                    .replace(File.separatorChar, '.')

                val clazz = loader.loadClass(className)
                if (DashboardModule::class.java.isAssignableFrom(clazz) && !clazz.isInterface) {
                    @Suppress("UNCHECKED_CAST")
                    val modClass = clazz as Class<out DashboardModule>
                    discovered[modClass.simpleName] = modClass
                    discovered[modClass.name] = modClass
                }
            }

        return CompileResult(discovered, emptyList())
    }
}
