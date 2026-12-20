# Slate Module Development Specification

You are writing a custom dashboard module for **Slate**, a Kotlin + Skiko (Skia) + WPILib NetworkTables 4 (NT4) FRC dashboard.

## 1. File & Class Rules
* Write a single, self-contained `.kt` file (any package name is allowed, or no package).
* The class **must** implement `slate.api.DashboardModule`.
* Constructor must be either:
  * `class MyModule(ctx: ModuleContext) : DashboardModule` (when using NT4 topics or JSON `params`), or
  * `class MyModule : DashboardModule` (no-arg constructor).
* Do **not** use Swing, AWT, Compose, or `Typeface.makeDefault()` / `FontMgr.default.matchFamilyStyle(...)`.
* Always target **Kotlin 1.9 syntax** (avoid Kotlin 2.0+ experimental language features).

---

## 2. Core Host API Reference

### `slate.api.DashboardModule`
```kotlin
interface DashboardModule {
    fun render(view: SubCanvas)
    fun onDispose() {}
}
```

### `slate.api.SubCanvas`
Passed into `render(view)` on every frame (~60 FPS).
* `view.canvas: org.jetbrains.skia.Canvas` — Already clipped to `[0, 0, width, height]` and translated so `(0f, 0f)` is the top-left corner of this module.
* `view.width: Float` — Virtual design width of this module (relative to a `1920x1080` board).
* `view.height: Float` — Virtual design height of this module (relative to a `1920x1080` board).
* `view.mouseX: Float` — Cursor X in local `(0..width)` coordinates.
* `view.mouseY: Float` — Cursor Y in local `(0..height)` coordinates.
* `view.isHovered: Boolean` — `true` when the cursor is inside this module's bounds.
* `view.isMouseDown: Boolean` — `true` when the mouse button is held down while hovering this module.

### `slate.api.ModuleContext` & `slate.nt.NtClient`
* `ctx.nt: NtClient` — Connected NT4 client. Use property delegates as class fields (never inside `render()`):
  * `var v by ctx.nt.double("/Path/Topic", default = 0.0)`
  * `var flag by ctx.nt.boolean("/Path/Topic", default = false)`
  * `var text by ctx.nt.string("/Path/Topic", default = "")`
  * `var arr by ctx.nt.doubleArray("/Path/Topic", default = DoubleArray(0))`
  * `ctx.nt.isConnected: Boolean` — Current NT4 connection state.
* Typed JSON `params` helpers (for values configured in `board.json`):
  * `ctx.stringParam("key", "default")`
  * `ctx.intParam("key", 0)`
  * `ctx.doubleParam("key", 0.0)`
  * `ctx.boolParam("key", false)`

### `slate.api.SlateFonts`
Bundled cross-platform fonts (works identically on Linux and Windows):
* `SlateFonts.regular(size: Float): org.jetbrains.skia.Font`
* `SlateFonts.bold(size: Float): org.jetbrains.skia.Font`

---

## 3. Skiko (`org.jetbrains.skia.*`) Best Practices
* **Pre-allocate `Paint` and `Font` instances as class properties**, never inside `render()`, to avoid garbage collection pauses during matches.
* Skia colors are `ARGB` 32-bit `Int`s: `0xFF1E1E2E.toInt()` (opaque) or `0x8089B4FA.toInt()` (50% alpha).
* **Text baseline note:** `canvas.drawString(text, x, y, font, paint)` draws `y` at the **text baseline**, not the top-left corner.
* Common Skia calls:
  * `canvas.drawRect(Rect.makeXYWH(x, y, w, h), paint)`
  * `canvas.drawRRect(RRect.makeXYWH(x, y, w, h, radius), paint)`
  * `canvas.drawCircle(cx, cy, radius, paint)`
  * `canvas.drawLine(x1, y1, x2, y2, paint)`
  * `canvas.drawArc(Rect.makeXYWH(x, y, w, h), startAngleDeg, sweepAngleDeg, useCenter, paint)`
  * `canvas.drawPath(path, paint)`
  * `canvas.save()` / `canvas.translate(dx, dy)` / `canvas.rotate(degrees)` / `canvas.restore()`

---

## 4. Complete Reference Example

```kotlin
package modules

import org.jetbrains.skia.*
import slate.api.*

class ExampleGauge(ctx: ModuleContext) : DashboardModule {
    private val title = ctx.stringParam("title", "Voltage")
    private val topic = ctx.stringParam("topic", "/SmartDashboard/BatteryVoltage")
    private val value by ctx.nt.double(topic, 0.0)

    private val bgPaint = Paint().apply { color = 0xFF1E1E2E.toInt(); isAntiAlias = true }
    private val trackPaint = Paint().apply { color = 0xFF313244.toInt(); isAntiAlias = true }
    private val fillPaint = Paint().apply { color = 0xFFA6E3A1.toInt(); isAntiAlias = true }
    private val titlePaint = Paint().apply { color = 0xFFA6ADC8.toInt(); isAntiAlias = true }
    private val valPaint = Paint().apply { color = 0xFFCDD6F4.toInt(); isAntiAlias = true }

    private val titleFont = SlateFonts.regular(20f)
    private val valFont = SlateFonts.bold(36f)

    override fun render(view: SubCanvas) {
        val c = view.canvas
        c.drawRRect(RRect.makeXYWH(0f, 0f, view.width, view.height, 16f), bgPaint)

        c.drawString(title, 20f, 34f, titleFont, titlePaint)
        c.drawString("\${"%.2f".format(value)}", 20f, 80f, valFont, valPaint)

        val ratio = ((value - 9.0) / 4.0).toFloat().coerceIn(0f, 1f)
        val barY = view.height - 36f
        val barW = view.width - 40f
        c.drawRRect(RRect.makeXYWH(20f, barY, barW, 16f, 8f), trackPaint)
        c.drawRRect(RRect.makeXYWH(20f, barY, barW * ratio, 16f, 8f), fillPaint)
    }
}
```

---

## 5. `board.json` Placement Format
When suggesting how to place a generated module, provide a JSON snippet using `1920x1080` coordinates where `"module"` matches the exact Kotlin class name:

```json
{
  "module": "ExampleGauge",
  "x": 40,
  "y": 40,
  "w": 360,
  "h": 160,
  "params": {
    "title": "Main Battery",
    "topic": "/SmartDashboard/BatteryVoltage"
  }
}
```
