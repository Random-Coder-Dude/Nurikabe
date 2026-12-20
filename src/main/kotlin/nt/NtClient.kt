package slate.nt

import edu.wpi.first.networktables.*
import java.util.concurrent.ConcurrentHashMap
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class NtClient(clientName: String = "Slate") {
    val instance: NetworkTableInstance = NetworkTableInstance.getDefault()

    private val doubleEntries = ConcurrentHashMap<String, DoubleEntry>()
    private val booleanEntries = ConcurrentHashMap<String, BooleanEntry>()
    private val stringEntries = ConcurrentHashMap<String, StringEntry>()
    private val doubleArrayEntries = ConcurrentHashMap<String, DoubleArrayEntry>()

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

    fun double(topic: String, default: Double = 0.0): ReadWriteProperty<Any?, Double> {
        val entry = doubleEntries.computeIfAbsent(topic) {
            instance.getDoubleTopic(it).getEntry(default)
        }
        return object : ReadWriteProperty<Any?, Double> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): Double = entry.get()
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Double) {
                entry.set(value)
            }
        }
    }

    fun boolean(topic: String, default: Boolean = false): ReadWriteProperty<Any?, Boolean> {
        val entry = booleanEntries.computeIfAbsent(topic) {
            instance.getBooleanTopic(it).getEntry(default)
        }
        return object : ReadWriteProperty<Any?, Boolean> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): Boolean = entry.get()
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: Boolean) {
                entry.set(value)
            }
        }
    }

    fun string(topic: String, default: String = ""): ReadWriteProperty<Any?, String> {
        val entry = stringEntries.computeIfAbsent(topic) {
            instance.getStringTopic(it).getEntry(default)
        }
        return object : ReadWriteProperty<Any?, String> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): String = entry.get()
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: String) {
                entry.set(value)
            }
        }
    }

    fun doubleArray(topic: String, default: DoubleArray = DoubleArray(0)): ReadWriteProperty<Any?, DoubleArray> {
        val entry = doubleArrayEntries.computeIfAbsent(topic) {
            instance.getDoubleArrayTopic(it).getEntry(default)
        }
        return object : ReadWriteProperty<Any?, DoubleArray> {
            override fun getValue(thisRef: Any?, property: KProperty<*>): DoubleArray = entry.get()
            override fun setValue(thisRef: Any?, property: KProperty<*>, value: DoubleArray) {
                entry.set(value)
            }
        }
    }

    fun close() {
        doubleEntries.values.forEach { it.close() }
        booleanEntries.values.forEach { it.close() }
        stringEntries.values.forEach { it.close() }
        doubleArrayEntries.values.forEach { it.close() }
        instance.stopClient()
    }
}
