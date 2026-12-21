package slate.nt

import edu.wpi.first.networktables.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class NtClient(clientName: String = "Slate") {
    val instance: NetworkTableInstance = NetworkTableInstance.getDefault()

    private val booleanEntries = ConcurrentHashMap<String, BooleanEntry>()
    private val integerEntries = ConcurrentHashMap<String, IntegerEntry>()
    private val floatEntries = ConcurrentHashMap<String, FloatEntry>()
    private val doubleEntries = ConcurrentHashMap<String, DoubleEntry>()
    private val stringEntries = ConcurrentHashMap<String, StringEntry>()
    private val rawEntries = ConcurrentHashMap<String, RawEntry>()

    private val booleanArrayEntries = ConcurrentHashMap<String, BooleanArrayEntry>()
    private val integerArrayEntries = ConcurrentHashMap<String, IntegerArrayEntry>()
    private val floatArrayEntries = ConcurrentHashMap<String, FloatArrayEntry>()
    private val doubleArrayEntries = ConcurrentHashMap<String, DoubleArrayEntry>()
    private val stringArrayEntries = ConcurrentHashMap<String, StringArrayEntry>()

    init {
        instance.startClient4(clientName)
    }

    /** Connect to a roboRIO by team number (e.g. 1234 -> 10.12.34.2 / mDNS) */
    fun setTeam(teamNumber: Int) {
        instance.setServerTeam(teamNumber)
    }

    /** Connect directly to an IP or localhost (use "127.0.0.1" for robot sim) */
    fun setServer(host: String, port: Int = NetworkTableInstance.kDefaultPort4) {
        instance.setServer(host, port)
    }

    val isConnected: Boolean
        get() = instance.isConnected

    /** Immediately push queued outgoing writes instead of waiting for the periodic flush */
    fun flush() {
        instance.flush()
    }

    // --- Scalar Types ---

    fun boolean(topic: String, default: Boolean = false): ReadWriteProperty<Any?, Boolean> {
        val entry = booleanEntries.computeIfAbsent(topic) {
            instance.getBooleanTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun long(topic: String, default: Long = 0L): ReadWriteProperty<Any?, Long> {
        val entry = integerEntries.computeIfAbsent(topic) {
            instance.getIntegerTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    /** Convenience Int delegate backed by NT4's 64-bit IntegerTopic */
    fun int(topic: String, default: Int = 0): ReadWriteProperty<Any?, Int> {
        val entry = integerEntries.computeIfAbsent(topic) {
            instance.getIntegerTopic(it).getEntry(default.toLong())
        }
        return delegate({ entry.get().toInt() }, { entry.set(it.toLong()) })
    }

    fun float(topic: String, default: Float = 0f): ReadWriteProperty<Any?, Float> {
        val entry = floatEntries.computeIfAbsent(topic) {
            instance.getFloatTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun double(topic: String, default: Double = 0.0): ReadWriteProperty<Any?, Double> {
        val entry = doubleEntries.computeIfAbsent(topic) {
            instance.getDoubleTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun string(topic: String, default: String = ""): ReadWriteProperty<Any?, String> {
        val entry = stringEntries.computeIfAbsent(topic) {
            instance.getStringTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun raw(topic: String, typeString: String = "raw", default: ByteArray = ByteArray(0)): ReadWriteProperty<Any?, ByteArray> {
        val entry = rawEntries.computeIfAbsent(topic) {
            instance.getRawTopic(it).getEntry(typeString, default)
        }
        return delegate(entry::get, entry::set)
    }

    // --- Array Types ---

    fun booleanArray(topic: String, default: BooleanArray = BooleanArray(0)): ReadWriteProperty<Any?, BooleanArray> {
        val entry = booleanArrayEntries.computeIfAbsent(topic) {
            instance.getBooleanArrayTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun longArray(topic: String, default: LongArray = LongArray(0)): ReadWriteProperty<Any?, LongArray> {
        val entry = integerArrayEntries.computeIfAbsent(topic) {
            instance.getIntegerArrayTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun floatArray(topic: String, default: FloatArray = FloatArray(0)): ReadWriteProperty<Any?, FloatArray> {
        val entry = floatArrayEntries.computeIfAbsent(topic) {
            instance.getFloatArrayTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun doubleArray(topic: String, default: DoubleArray = DoubleArray(0)): ReadWriteProperty<Any?, DoubleArray> {
        val entry = doubleArrayEntries.computeIfAbsent(topic) {
            instance.getDoubleArrayTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    fun stringArray(topic: String, default: Array<String> = emptyArray()): ReadWriteProperty<Any?, Array<String>> {
        val entry = stringArrayEntries.computeIfAbsent(topic) {
            instance.getStringArrayTopic(it).getEntry(default)
        }
        return delegate(entry::get, entry::set)
    }

    private inline fun <T> delegate(
        crossinline getter: () -> T,
        crossinline setter: (T) -> Unit
    ): ReadWriteProperty<Any?, T> = object : ReadWriteProperty<Any?, T> {
        override fun getValue(thisRef: Any?, property: KProperty<*>): T = getter()
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) = setter(value)
    }

    fun close() {
        booleanEntries.values.forEach { it.close() }
        integerEntries.values.forEach { it.close() }
        floatEntries.values.forEach { it.close() }
        doubleEntries.values.forEach { it.close() }
        stringEntries.values.forEach { it.close() }
        rawEntries.values.forEach { it.close() }
        booleanArrayEntries.values.forEach { it.close() }
        integerArrayEntries.values.forEach { it.close() }
        floatArrayEntries.values.forEach { it.close() }
        doubleArrayEntries.values.forEach { it.close() }
        stringArrayEntries.values.forEach { it.close() }
        instance.stopClient()
    }
}
