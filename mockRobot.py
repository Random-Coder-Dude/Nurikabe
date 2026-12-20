import math
import time
import ntcore

inst = ntcore.NetworkTableInstance.getDefault()
inst.startServer()  # Listens on 127.0.0.1 (NT4 port 5810 + NT3 port 1735)

battery_pub = inst.getDoubleTopic("/SmartDashboard/BatteryVoltage").publish()
heartbeat_sub = inst.getDoubleTopic("/Slate/Heartbeat").subscribe(0.0)

print("Mock NT4 robot server running on 127.0.0.1 (Ctrl+C to stop)...")

t = 0.0
try:
    while True:
        # Simulate battery voltage oscillating between ~11.8V and ~12.8V
        voltage = 12.3 + 0.5 * math.sin(t)
        battery_pub.set(voltage)

        if int(t * 20) % 20 == 0:
            print(f"Clients: {len(inst.getConnections())} | Battery: {voltage:.2f}V | Slate Heartbeat: {heartbeat_sub.get():.0f}")

        t += 0.05
        time.sleep(0.05)
except KeyboardInterrupt:
    print("\nStopping mock NT4 server.")
    inst.stopServer()
