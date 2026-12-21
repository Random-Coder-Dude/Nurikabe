import math
import time
import ntcore

inst = ntcore.NetworkTableInstance.getDefault()
inst.startServer()  # Listens on 127.0.0.1 (NT4 port 5810 + NT3 port 1735)

battery_pub = inst.getDoubleTopic("/SmartDashboard/BatteryVoltage").publish()
heartbeat_sub = inst.getDoubleTopic("/Slate/Heartbeat").subscribe(0.0)

# Subscribe to all NtTypeTester topics under /SlateTest
prefix = "/SlateTest"
bool_sub = inst.getBooleanTopic(f"{prefix}/Boolean").subscribe(False)
long_sub = inst.getIntegerTopic(f"{prefix}/Long").subscribe(0)
int_sub = inst.getIntegerTopic(f"{prefix}/Int").subscribe(0)
float_sub = inst.getFloatTopic(f"{prefix}/Float").subscribe(0.0)
double_sub = inst.getDoubleTopic(f"{prefix}/Double").subscribe(0.0)
string_sub = inst.getStringTopic(f"{prefix}/String").subscribe("")
raw_sub = inst.getRawTopic(f"{prefix}/Raw").subscribe("raw", b"")

bool_arr_sub = inst.getBooleanArrayTopic(f"{prefix}/BooleanArray").subscribe([])
long_arr_sub = inst.getIntegerArrayTopic(f"{prefix}/LongArray").subscribe([])
float_arr_sub = inst.getFloatArrayTopic(f"{prefix}/FloatArray").subscribe([])
double_arr_sub = inst.getDoubleArrayTopic(f"{prefix}/DoubleArray").subscribe([])
string_arr_sub = inst.getStringArrayTopic(f"{prefix}/StringArray").subscribe([])

print("Mock NT4 robot server running on 127.0.0.1 (Ctrl+C to stop)...")
print("Click 'Write All Types' in Slate's NtTypeTester to see values arrive here!\n")

last_int_val = None
t = 0.0

try:
    while True:
        # Simulate battery voltage oscillating between ~11.8V and ~12.8V
        voltage = 12.3 + 0.5 * math.sin(t)
        battery_pub.set(voltage)

        # Print immediately whenever Slate writes a new batch via NtTypeTester
        current_int = int_sub.get()
        if current_int != last_int_val and current_int != 0:
            last_int_val = current_int
            raw_hex = " ".join(f"{b:02X}" for b in raw_sub.get())
            print("--- Received NtTypeTester Update from Slate ---")
            print(f"  Boolean:      {bool_sub.get()}")
            print(f"  Long / Int:   {long_sub.get()} / {current_int}")
            print(f"  Float:        {float_sub.get():.3f}")
            print(f"  Double:       {double_sub.get():.4f}")
            print(f"  String:       {string_sub.get()!r}")
            print(f"  Raw:          [{raw_hex}]")
            print(f"  BooleanArray: {list(bool_arr_sub.get())}")
            print(f"  LongArray:    {list(long_arr_sub.get())}")
            print(f"  FloatArray:   {[round(x, 2) for x in float_arr_sub.get()]}")
            print(f"  DoubleArray:  {[round(x, 2) for x in double_arr_sub.get()]}")
            print(f"  StringArray:  {list(string_arr_sub.get())}")
            print("-----------------------------------------------\n")

        if int(t * 20) % 40 == 0:
            print(f"[Status] Clients: {len(inst.getConnections())} | Battery: {voltage:.2f}V | Last Int: {current_int}")

        t += 0.05
        time.sleep(0.05)
except KeyboardInterrupt:
    print("\nStopping mock NT4 server.")
    inst.stopServer()
