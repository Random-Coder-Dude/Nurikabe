# Nurikabe

A lightweight, code-driven FRC dashboard runtime built on **Kotlin**, **Skiko** (GPU-accelerated Skia 2D graphics), and **WPILib NetworkTables 4 (NT4)**.

Named after the wall spirit (*Nurikabe*) of Japanese folklore, **Nurikabe** acts as a structured, modular canvas host instead of a rigid drag-and-drop grid: you write self-contained Kotlin modules with direct pixel-level Skia control, lay them out in `1920×1080` coordinates inside a `board.json` file, and hot-reload on the fly.

---

## Features

* **Raw Sub-Canvas Control:** Every module gets an isolated, clipped `org.jetbrains.skia.Canvas` translated to local `(0, 0)` coordinates with automatic scaling from a `1920×1080` virtual layout to any Driver Station window size.
* **Zero-Boilerplate NT4 Binding:** Built-in `NtClient` property delegates (`by ctx.nt.double(...)`, `boolean`, `string`, `doubleArray`, etc., across all 11 NT4 data types) keep telemetry read/write logic right next to your draw calls.
* **Runtime Kotlin Compilation:** Point `board.json` at any external `srcDir` folder—Nurikabe compiles `.kt` files recursively at runtime and maps exact class names to board regions.
* **AI-Ready Module Spec:** Includes [`spec.md`](spec.md) so you can generate compile-ready dashboard modules with AI in a single prompt.
* **Fault Isolation:** Runtime exceptions inside one module render a localized error card inside that module's bounds without crashing the rest of the match dashboard.
* **Cross-Platform Builds:** Develop locally on Linux (including NixOS via `shell.nix`) or download standalone Windows `.exe` builds (standard and console-debug) automatically packaged via GitHub Actions.

---

## Quick Start

### 1. Create a Board Folder
Create a folder anywhere on your machine containing a `board.json` file and a `src/` directory for your Kotlin modules:

```text
my-frc-board/
├── board.json
└── src/
    └── BatteryCard.kt
```

**`board.json`**
```json
{
  "title": "Nurikabe — 2026 Comp Dashboard",
  "ip": "127.0.0.1",
  "width": 1920,
  "height": 1080,
  "background": "#11111B",
  "srcDir": "./src",
  "modules": [
    {
      "module": "BatteryCard",
      "x": 40,
      "y": 40,
      "w": 460,
      "h": 180,
      "params": {
        "topic": "/SmartDashboard/BatteryVoltage",
        "label": "Main Battery"
      }
    }
  ]
}
```
*(To connect via team number on a roboRIO instead of a direct IP, replace `"ip": "127.0.0.1"` with `"team": 1234`.)*

### 2. Write a Module
Drop `.kt` files into your `srcDir` implementing `slate.api.DashboardModule`:

```kotlin
package modules

import org.jetbrains.skia.*
import slate.api.*

class BatteryCard(ctx: ModuleContext) : DashboardModule {
    private val label = ctx.stringParam("label", "Battery")
    private val topic = ctx.stringParam("topic", "/SmartDashboard/BatteryVoltage")
    private val voltage by ctx.nt.double(topic, 0.0)

    private val cardPaint = Paint().apply { color = 0xFF1E1E2E.toInt(); isAntiAlias = true }
    private val barPaint = Paint().apply { color = 0xFFA6E3A1.toInt(); isAntiAlias = true }
    private val textPaint = Paint().apply { color = 0xFFCDD6F4.toInt(); isAntiAlias = true }
    private val font = SlateFonts.bold(28f)

    override fun render(view: SubCanvas) {
        view.canvas.drawRRect(RRect.makeXYWH(0f, 0f, view.width, view.height, 16f), cardPaint)

        val fillRatio = ((voltage - 10.0) / 3.0).toFloat().coerceIn(0f, 1f)
        view.canvas.drawRect(Rect.makeXYWH(24f, view.height - 50f, (view.width - 48f) * fillRatio, 24f), barPaint)

        view.canvas.drawString("label: {"%.2f".format(voltage)} V", 24f, 56f, font, textPaint)
    }
}
```

### 3. Run Nurikabe

#### Windows (Standalone `.exe`)
1. Download **`Nurikabe-Windows`** (or **`Nurikabe-Windows-Debug`** for console logs) from the latest GitHub Actions workflow run.
2. Unzip the folder and double-click **`Nurikabe.exe`**.
3. Select your `board.json` in the file picker (Nurikabe remembers your choice across launches).

#### Linux / NixOS (From Source)
```bash
nix-shell --run "gradle run"
```
*(You can also pass a `board.json` path directly as a CLI argument: `gradle run --args="/path/to/board.json"`.)*

---

## Keyboard Shortcuts

| Shortcut | Action |
| :--- | :--- |
| **`Ctrl + O`** | Open file picker to switch to a different `board.json` |
| **`Ctrl + R`** | Recompile `srcDir` and hot-reload the current `board.json` |

---

## Generating Modules with AI

Feed [`spec.md`](spec.md) to any LLM alongside the NT4 topics and visual layout you want—it documents `DashboardModule`, `SubCanvas`, `ModuleContext`, `NtClient`, and `SlateFonts` so generated modules compile cleanly on the first try.
