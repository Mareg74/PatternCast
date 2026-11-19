# PatternCast Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Construire l’app Android PatternCast, qui dessine treize mires dans un tampon de pixels exact et le copie sur la sortie HDMI ou sur l’écran local.

**Architecture:** Un module JVM `core` contient les mires, la plage de couleur, les préréglages, le routage et le bureau étendu, sans Android. Le module `app` alloue le tampon à la taille du mode obtenu, le copie sans lissage, et affiche le panneau Compose en français.

**Tech Stack:** Kotlin 2.0.21, Gradle 8.11.1, Android Gradle Plugin 8.7.3, Jetpack Compose (BOM 2024.12.01), kotlinx.serialization 1.7.3, JUnit 5 via `kotlin-test`.

## Global Constraints

- Langue de l’interface : français. Le tactile suffit. Pas de logo en v1.
- Kotlin. Jetpack Compose. `minSdk` est 26, `targetSdk` est 34. Le package est `com.patterncast.app`.
- Aucune permission réseau. Fichier privé `patterncast-state.json`.
- L’app n’écrit `force_desktop_mode_on_external_displays` que si l’utilisateur actionne l’interrupteur.
- Commande affichée sans autorisation : `adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS`
- Copie pixel pour pixel, sans lissage. Origine en haut à gauche.
- Plage complète par défaut : noir 0, blanc 255. Plage limitée : `16 + arrondi(v / 255 × 219)`, au plus proche, valeur supérieure en cas d’égalité.
- Côté de panneau LED : 1 à 4096. Colonnes et lignes : 1 à 256.
- Les pixels de sortie non couverts par le mur LED restent 0, 0, 0.
- Le dessin s’arrête quand l’app quitte le premier plan. La veille est empêchée tant qu’elle y est.
- Hors v1 : logo, manette, export des préréglages, dessin en arrière-plan.

La spec de référence est `docs/superpowers/specs/2026-11-19-patterncast-design.md`. Les tâches sont ordonnées. Chaque tâche se termine par un commit.

## Scope

Un seul plan. Le module `core` est testable seul. L’app Android n’a pas de rôle sans ces mires, donc elle suit dans le même plan.

## Fichiers

- `settings.gradle.kts`, `build.gradle.kts` — build des modules `:core` et `:app`.
- `core/src/main/kotlin/com/patterncast/core/color/ColorMath.kt` — arrondi et plage.
- `core/src/main/kotlin/com/patterncast/core/frame/FrameBuffer.kt` — tampon 8 bits.
- `core/src/main/kotlin/com/patterncast/core/pattern/PatternParams.kt` — types et défauts.
- `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt` — dispatch.
- `core/src/main/kotlin/com/patterncast/core/pattern/*Pattern.kt` — une mire par fichier.
- `core/src/main/kotlin/com/patterncast/core/text/BitmapFont.kt` — police 8×8.
- `core/src/main/kotlin/com/patterncast/core/session/Session.kt` — état, préréglages, codec.
- `core/src/main/kotlin/com/patterncast/core/display/Routing.kt` — écrans, mode, bureau étendu.
- `core/src/main/kotlin/com/patterncast/core/player/PatternPlayer.kt` — dessin et cadence.
- `app/src/main/AndroidManifest.xml` — sans permission réseau.
- `app/src/main/kotlin/com/patterncast/output/FrameBlit.kt` — copie sans filtre.
- `app/src/main/kotlin/com/patterncast/display/AndroidDisplays.kt` — classification Android.
- `app/src/main/kotlin/com/patterncast/settings/SecureDesktopMode.kt` — réglage global.
- `app/src/main/kotlin/com/patterncast/ui/ControlPanel.kt` — panneau.
- `app/src/main/kotlin/com/patterncast/MainActivity.kt` — assemblage.

---

### Task 1: Build

**Files:**
- Create: `settings.gradle.kts`
- Create: `build.gradle.kts`
- Create: `core/build.gradle.kts`
- Create: `app/build.gradle.kts`
- Create: `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/kotlin/com/patterncast/MainActivity.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/BuildSmokeTest.kt`

**Interfaces:**
- Consumes: rien
- Produces: modules `:core` (JVM 17) et `:app` (`applicationId` `com.patterncast.app`, minSdk 26, targetSdk 34, compileSdk 34)

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core

import kotlin.test.Test
import kotlin.test.assertEquals

class BuildSmokeTest {
    @Test
    fun testClassLivesInCorePackage() {
        assertEquals("com.patterncast.core", BuildSmokeTest::class.java.packageName)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `gradle wrapper --gradle-version 8.11.1 && ./gradlew :core:test --tests com.patterncast.core.BuildSmokeTest`
Expected: FAIL, projet ou tâche absente

- [ ] **Step 3: Write minimal implementation**

`settings.gradle.kts`

```kotlin
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}
rootProject.name = "PatternCast"
include(":core", ":app")
```

`build.gradle.kts`

```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.jvm") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
}
```

`core/build.gradle.kts`

```kotlin
plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
}
tasks.test { useJUnitPlatform() }
```

`app/build.gradle.kts`

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}
android {
    namespace = "com.patterncast.app"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.patterncast.app"
        minSdk = 26
        targetSdk = 34
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
kotlin { jvmToolchain(17) }
dependencies {
    implementation(project(":core"))
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
}
```

`app/src/main/AndroidManifest.xml`

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <application android:label="PatternCast" android:supportsRtl="false">
        <activity
            android:name=".MainActivity"
            android:exported="true"
            android:keepScreenOn="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
    </application>
</manifest>
```

`MainActivity.kt` affiche le texte `PatternCast` dans un `ComponentActivity` Compose. La tâche 20 remplace ce corps.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.BuildSmokeTest :app:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add settings.gradle.kts build.gradle.kts core app gradle
git commit -m "$(cat <<'EOF'
Ajoute les modules core et app de PatternCast.

EOF
)"
```

---

### Task 2: Plage de couleur

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/color/ColorMath.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/color/ColorMathTest.kt`

**Interfaces:**
- Consumes: rien
- Produces: `enum class ColorRange { FULL, LIMITED }`, `fun roundHalfUp(value: Double): Int`, `fun mapLevel(v: Int, range: ColorRange): Int`, `data class Rgb(val r: Int, val g: Int, val b: Int)`, `fun Rgb.coerceBytes(): Rgb`, `fun Rgb.map(range: ColorRange): Rgb`, `val BLACK`, `val WHITE`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.color

import kotlin.test.Test
import kotlin.test.assertEquals

class ColorMathTest {
    @Test
    fun fullRangeKeepsEndpoints() {
        assertEquals(0, mapLevel(0, ColorRange.FULL))
        assertEquals(255, mapLevel(255, ColorRange.FULL))
    }

    @Test
    fun limitedRangeUsesSpecFormula() {
        assertEquals(16, mapLevel(0, ColorRange.LIMITED))
        assertEquals(235, mapLevel(255, ColorRange.LIMITED))
        assertEquals(180, mapLevel(191, ColorRange.LIMITED))
    }

    @Test
    fun halfRoundsAwayFromZeroOnThePositiveSide() {
        assertEquals(128, roundHalfUp(127.5))
    }

    @Test
    fun levelsOutsideByteAreClampedBeforeMapping() {
        assertEquals(255, mapLevel(300, ColorRange.FULL))
        assertEquals(16, mapLevel(-4, ColorRange.LIMITED))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.color.ColorMathTest`
Expected: FAIL, `Unresolved reference: mapLevel`

- [ ] **Step 3: Write minimal implementation**

```kotlin
package com.patterncast.core.color

import kotlin.math.floor

enum class ColorRange { FULL, LIMITED }

fun roundHalfUp(value: Double): Int = floor(value + 0.5).toInt()

fun mapLevel(v: Int, range: ColorRange): Int {
    val clamped = v.coerceIn(0, 255)
    if (range == ColorRange.FULL) return clamped
    return 16 + roundHalfUp(clamped / 255.0 * 219.0)
}

data class Rgb(val r: Int, val g: Int, val b: Int) {
    fun coerceBytes(): Rgb = Rgb(r.coerceIn(0, 255), g.coerceIn(0, 255), b.coerceIn(0, 255))
    fun map(range: ColorRange): Rgb = Rgb(mapLevel(r, range), mapLevel(g, range), mapLevel(b, range))
}

val BLACK = Rgb(0, 0, 0)
val WHITE = Rgb(255, 255, 255)
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.color.ColorMathTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/color core/src/test/kotlin/com/patterncast/core/color
git commit -m "$(cat <<'EOF'
Ajoute la conversion de plage de couleur.

EOF
)"
```

---

### Task 3: Tampon

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/frame/FrameBuffer.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/frame/FrameBufferTest.kt`

**Interfaces:**
- Consumes: `Rgb`
- Produces: `class FrameBuffer(val width: Int, val height: Int)` avec `get(x, y)`, `set(x, y, rgb)` qui ignore l’extérieur, `fill(rgb)`

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.frame

import com.patterncast.core.color.Rgb
import kotlin.test.Test
import kotlin.test.assertEquals

class FrameBufferTest {
    @Test
    fun writesInsideAndDropsOutside() {
        val buffer = FrameBuffer(2, 2)
        buffer.fill(Rgb(0, 0, 0))
        buffer.set(1, 0, Rgb(255, 0, 0))
        buffer.set(-1, 0, Rgb(0, 255, 0))
        buffer.set(2, 0, Rgb(0, 0, 255))
        assertEquals(Rgb(255, 0, 0), buffer.get(1, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.frame.FrameBufferTest`
Expected: FAIL, `Unresolved reference: FrameBuffer`

- [ ] **Step 3: Write minimal implementation**

```kotlin
package com.patterncast.core.frame

import com.patterncast.core.color.Rgb

class FrameBuffer(val width: Int, val height: Int) {
    private val pixels = Array(width * height) { Rgb(0, 0, 0) }

    fun get(x: Int, y: Int): Rgb = pixels[y * width + x]

    fun set(x: Int, y: Int, rgb: Rgb) {
        if (x < 0 || y < 0 || x >= width || y >= height) return
        pixels[y * width + x] = rgb
    }

    fun fill(rgb: Rgb) {
        for (i in pixels.indices) pixels[i] = rgb
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.frame.FrameBufferTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/frame core/src/test/kotlin/com/patterncast/core/frame
git commit -m "$(cat <<'EOF'
Ajoute le tampon de pixels des mires.

EOF
)"
```

---

### Task 4: Types, défauts et couleur unie

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/PatternParams.kt`
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/SolidPattern.kt`
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/SolidPatternTest.kt`

**Interfaces:**
- Consumes: `ColorRange`, `Rgb`, `FrameBuffer`
- Produces: `enum class PatternId`, `sealed interface PatternParams`, les data classes listées ci-dessous, `fun defaultParams(id: PatternId, width: Int, height: Int, range: ColorRange): PatternParams`, `fun drawSolid(buffer: FrameBuffer, params: SolidParams, range: ColorRange)`, `fun drawPattern(buffer: FrameBuffer, params: PatternParams, range: ColorRange, timeSeconds: Double)`

Data classes et enums dans `PatternParams.kt` :

- `GridParams(pitch, thickness, line, background, scroll, speedPxPerSecond, corners)`
- `LineParams(direction, thickness, speedPxPerSecond, line, background)`
- `SolidParams(choice, custom)`
- `TextParams(text, sizePx, foreground, plate, plateColor, anchor, marginPx)`
- `BarsParams(level)`
- `GrayParams(mode)`
- `CheckerParams(cell, colorA, colorB, colorsCustom)`
- `GeometryParams(circle, cross, frame, corners, foreground, background)`
- `LedParams(panelW, panelH, columns, rows, seam, numbers, placement, offsetX, offsetY)`
- `OverscanParams(percent, foreground, background)`
- `SharpnessParams(axis)`
- `BoxParams(side, speedPxPerSecond, foreground, background)`
- `RatioParams(aspect, foreground, background)`
- `Scroll { NONE, HORIZONTAL, VERTICAL, DIAGONAL_DOWN_RIGHT }`
- `Corners { HIDDEN, L, TICKS }`
- `Direction { VERTICAL, HORIZONTAL, DIAGONAL_BACK, DIAGONAL_FORWARD }`
- `SolidChoice { BLACK, WHITE, RED, GREEN, BLUE, CYAN, MAGENTA, YELLOW, CUSTOM }`
- `Anchor { TOP_LEFT, TOP_CENTER, TOP_RIGHT, MID_LEFT, CENTER, MID_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT }`
- `BarLevel { FULL, SEVENTY_FIVE }`
- `GrayMode { RAMP, STEPS_8, STEPS_16, STEPS_32 }`
- `LedPlacement { ONE_TO_ONE, INTEGER, FILL }`
- `SharpnessAxis { VERTICAL, HORIZONTAL, SPLIT }`
- `Aspect { R4_3, R16_9, R21_9, R1_1 }`

Défauts de `defaultParams` : grille pas 32, trait 1, blanc 255 sur noir 0, `NONE`, 120.0, `HIDDEN`. Ligne `VERTICAL`, trait 4, 240.0, blanc sur noir. Unie `WHITE`. Texte `"${width}x${height}"`, 48, blanc, plaque vraie noire, `CENTER`, marge 32. Barres `FULL`. Gris `RAMP`. Damier case 32, `colorsCustom = false`, noir et blanc déjà passés par `map(range)`. Géométrie quatre drapeaux vrais, blanc sur noir. LED 128×128, 4 colonnes, 3 lignes, joint blanc, numéros faux, `ONE_TO_ONE`, offset 0, 0. Overscan 5, blanc sur noir. Netteté `SPLIT`. Boîte 160, 400.0, blanc sur noir. Ratios `R4_3`, blanc sur noir.

Jusqu’à la tâche 16, `drawPattern` contient les branches déjà écrites et une branche `else`. La tâche 16 retire `else`.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class SolidPatternTest {
    @Test
    fun defaultIsWhiteInFullRange() {
        val params = defaultParams(PatternId.SOLID, 4, 4, ColorRange.FULL) as SolidParams
        val buffer = FrameBuffer(4, 4)
        drawSolid(buffer, params, ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
    }

    @Test
    fun customRedIsMappedInLimitedRange() {
        val buffer = FrameBuffer(1, 1)
        drawSolid(buffer, SolidParams(SolidChoice.CUSTOM, Rgb(255, 0, 0)), ColorRange.LIMITED)
        assertEquals(Rgb(235, 16, 16), buffer.get(0, 0))
    }

    @Test
    fun textDefaultNamesTheResolution() {
        val params = defaultParams(PatternId.TEXT, 3840, 2160, ColorRange.FULL) as TextParams
        assertEquals("3840x2160", params.text)
        assertEquals(48, params.sizePx)
        assertEquals(Anchor.CENTER, params.anchor)
        assertEquals(32, params.marginPx)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.SolidPatternTest`
Expected: FAIL, `Unresolved reference: defaultParams`

- [ ] **Step 3: Write minimal implementation**

`drawSolid` remplit le tampon. Noir `(0,0,0)`, blanc `(255,255,255)`, rouge `(255,0,0)`, vert `(0,255,0)`, bleu `(0,0,255)`, cyan `(0,255,255)`, magenta `(255,0,255)`, jaune `(255,255,0)`. `CUSTOM` utilise `custom.coerceBytes()`. Le résultat passe par `map(range)`.

```kotlin
fun drawPattern(buffer: FrameBuffer, params: PatternParams, range: ColorRange, timeSeconds: Double) {
    when (params) {
        is SolidParams -> drawSolid(buffer, params, range)
        else -> Unit
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.SolidPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern core/src/test/kotlin/com/patterncast/core/pattern
git commit -m "$(cat <<'EOF'
Ajoute les paramètres des mires et la couleur unie.

EOF
)"
```

---

### Task 5: Barres

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/BarsPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/BarsPatternTest.kt`

**Interfaces:**
- Consumes: `BarsParams`, `BarLevel`, `FrameBuffer`, `Rgb.map`
- Produces: `fun drawBars(buffer: FrameBuffer, params: BarsParams, range: ColorRange)`

Huit barres verticales égales, ordre blanc, jaune, cyan, vert, magenta, rouge, bleu, noir. Index `min(7, x * 8 / width)`. 100 % : actif 255, inactif 0. 75 % : blanc et actifs 191, inactifs 0, noir 0. Puis `map(range)`.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class BarsPatternTest {
    @Test
    fun fullBarsArePrimaryOrder() {
        val buffer = FrameBuffer(8, 1)
        drawBars(buffer, BarsParams(BarLevel.FULL), ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 0), buffer.get(1, 0))
        assertEquals(Rgb(0, 255, 255), buffer.get(2, 0))
        assertEquals(Rgb(0, 255, 0), buffer.get(3, 0))
        assertEquals(Rgb(255, 0, 255), buffer.get(4, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(5, 0))
        assertEquals(Rgb(0, 0, 255), buffer.get(6, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(7, 0))
    }

    @Test
    fun seventyFiveWhiteIs191BeforeLimitedMap() {
        val full = FrameBuffer(8, 1)
        drawBars(full, BarsParams(BarLevel.SEVENTY_FIVE), ColorRange.FULL)
        assertEquals(Rgb(191, 191, 191), full.get(0, 0))
        val limited = FrameBuffer(8, 1)
        drawBars(limited, BarsParams(BarLevel.SEVENTY_FIVE), ColorRange.LIMITED)
        assertEquals(Rgb(180, 180, 180), limited.get(0, 0))
        assertEquals(Rgb(16, 16, 16), limited.get(7, 0))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.BarsPatternTest`
Expected: FAIL, `Unresolved reference: drawBars`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawBars(buffer: FrameBuffer, params: BarsParams, range: ColorRange) {
    val peak = if (params.level == BarLevel.FULL) 255 else 191
    val colors = listOf(
        Rgb(peak, peak, peak), Rgb(peak, peak, 0), Rgb(0, peak, peak), Rgb(0, peak, 0),
        Rgb(peak, 0, peak), Rgb(peak, 0, 0), Rgb(0, 0, peak), Rgb(0, 0, 0),
    ).map { it.map(range) }
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            buffer.set(x, y, colors[minOf(7, x * 8 / buffer.width)])
        }
    }
}
```

Ajouter `is BarsParams -> drawBars(buffer, params, range)` dans `drawPattern` avant `else`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.BarsPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/BarsPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/BarsPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute les barres de couleur.

EOF
)"
```

---

### Task 6: Gris

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/GrayPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/GrayPatternTest.kt`

**Interfaces:**
- Consumes: `GrayParams`, `GrayMode`, `roundHalfUp`, `mapLevel`
- Produces: `fun drawGray(buffer: FrameBuffer, params: GrayParams, range: ColorRange)`

Rampe : largeur 1 donne 0, sinon `roundHalfUp(x / (width - 1).toDouble() * 255)`. Marches : `n` vaut 8, 16 ou 32. Bande `min(n - 1, x * n / width)`, niveau `roundHalfUp(i / (n - 1).toDouble() * 255)`. Puis `mapLevel` sur les trois canaux.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class GrayPatternTest {
    @Test
    fun rampEndpointsAndHalfStep() {
        val buffer = FrameBuffer(3, 1)
        drawGray(buffer, GrayParams(GrayMode.RAMP), ColorRange.FULL)
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(128, 128, 128), buffer.get(1, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(2, 0))
    }

    @Test
    fun widthOneIsBlackBeforeRangeMap() {
        val buffer = FrameBuffer(1, 1)
        drawGray(buffer, GrayParams(GrayMode.RAMP), ColorRange.LIMITED)
        assertEquals(Rgb(16, 16, 16), buffer.get(0, 0))
    }

    @Test
    fun eightStepsHitBlackAndWhite() {
        val buffer = FrameBuffer(8, 1)
        drawGray(buffer, GrayParams(GrayMode.STEPS_8), ColorRange.FULL)
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(7, 0))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.GrayPatternTest`
Expected: FAIL, `Unresolved reference: drawGray`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawGray(buffer: FrameBuffer, params: GrayParams, range: ColorRange) {
    val steps = when (params.mode) {
        GrayMode.RAMP -> 0
        GrayMode.STEPS_8 -> 8
        GrayMode.STEPS_16 -> 16
        GrayMode.STEPS_32 -> 32
    }
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            val level = when {
                params.mode == GrayMode.RAMP && buffer.width == 1 -> 0
                params.mode == GrayMode.RAMP -> roundHalfUp(x / (buffer.width - 1).toDouble() * 255)
                else -> {
                    val i = minOf(steps - 1, x * steps / buffer.width)
                    roundHalfUp(i / (steps - 1).toDouble() * 255)
                }
            }
            val mapped = mapLevel(level, range)
            buffer.set(x, y, Rgb(mapped, mapped, mapped))
        }
    }
}
```

Ajouter `is GrayParams -> drawGray(...)` à `drawPattern`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.GrayPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/GrayPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/GrayPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la mire de gris.

EOF
)"
```

---

### Task 7: Netteté

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/SharpnessPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/SharpnessPatternTest.kt`

**Interfaces:**
- Consumes: `SharpnessParams`, `SharpnessAxis`, `mapLevel`
- Produces: `fun drawSharpness(buffer: FrameBuffer, params: SharpnessParams, range: ColorRange)`

Vertical : colonne paire blanche. Horizontal : rangée paire blanche. `SPLIT` : `x < width / 2` utilise la règle verticale, sinon l’horizontale. Blanc et noir passent par `mapLevel`.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class SharpnessPatternTest {
    @Test
    fun verticalAlternatesFromWhite() {
        val buffer = FrameBuffer(2, 1)
        drawSharpness(buffer, SharpnessParams(SharpnessAxis.VERTICAL), ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 0))
    }

    @Test
    fun limitedWhiteIs235() {
        val buffer = FrameBuffer(1, 1)
        drawSharpness(buffer, SharpnessParams(SharpnessAxis.VERTICAL), ColorRange.LIMITED)
        assertEquals(Rgb(235, 235, 235), buffer.get(0, 0))
    }

    @Test
    fun splitChangesRuleAtHalfWidth() {
        val buffer = FrameBuffer(4, 2)
        drawSharpness(buffer, SharpnessParams(SharpnessAxis.SPLIT), ColorRange.FULL)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 1))
        assertEquals(Rgb(0, 0, 0), buffer.get(2, 1))
    }
}
```

`(2, 1)` est dans la moitié droite et sur une rangée impaire, donc noir.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.SharpnessPatternTest`
Expected: FAIL, `Unresolved reference: drawSharpness`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawSharpness(buffer: FrameBuffer, params: SharpnessParams, range: ColorRange) {
    val white = mapLevel(255, range).let { Rgb(it, it, it) }
    val black = mapLevel(0, range).let { Rgb(it, it, it) }
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            val vertical = when (params.axis) {
                SharpnessAxis.VERTICAL -> true
                SharpnessAxis.HORIZONTAL -> false
                SharpnessAxis.SPLIT -> x < buffer.width / 2
            }
            val on = if (vertical) x % 2 == 0 else y % 2 == 0
            buffer.set(x, y, if (on) white else black)
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.SharpnessPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/SharpnessPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/SharpnessPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la mire de netteté.

EOF
)"
```

---

### Task 8: Grille

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/GridPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/GridPatternTest.kt`

**Interfaces:**
- Consumes: `GridParams`, `Scroll`, `Corners`
- Produces: `fun drawGrid(buffer: FrameBuffer, params: GridParams, timeSeconds: Double)`

Fond `background.coerceBytes()`. `pitch` et `thickness` au minimum 1. `shift = floor(timeSeconds * speedPxPerSecond).toInt()`, forcé à 0 si `NONE`. Horizontal décale X, vertical décale Y, diagonal décale les deux. Trait si `((coord - shift) mod pitch + pitch) mod pitch < thickness`. `L` : bras de 64 px dans les quatre coins, épaisseur des traits. `TICKS` : marques de 32 px aux quatre coins et au milieu de chaque bord. Pas de conversion de plage.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class GridPatternTest {
    @Test
    fun linesSitOnPitch() {
        val buffer = FrameBuffer(8, 8)
        drawGrid(buffer, GridParams(4, 1, Rgb(255, 255, 255), Rgb(0, 0, 0), Scroll.NONE, 120.0, Corners.HIDDEN), 0.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 3))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 1))
    }

    @Test
    fun horizontalScrollMovesWithTime() {
        val params = GridParams(4, 1, Rgb(255, 0, 0), Rgb(0, 0, 0), Scroll.HORIZONTAL, 1.0, Corners.HIDDEN)
        val buffer = FrameBuffer(4, 1)
        drawGrid(buffer, params, 1.0)
        assertEquals(Rgb(255, 0, 0), buffer.get(1, 0))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.GridPatternTest`
Expected: FAIL, `Unresolved reference: drawGrid`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawGrid(buffer: FrameBuffer, params: GridParams, timeSeconds: Double) {
    fun mod(value: Int, modulo: Int) = ((value % modulo) + modulo) % modulo
    val pitch = params.pitch.coerceAtLeast(1)
    val thickness = params.thickness.coerceAtLeast(1)
    val shift = if (params.scroll == Scroll.NONE) 0 else floor(timeSeconds * params.speedPxPerSecond).toInt()
    val shiftX = if (params.scroll == Scroll.HORIZONTAL || params.scroll == Scroll.DIAGONAL_DOWN_RIGHT) shift else 0
    val shiftY = if (params.scroll == Scroll.VERTICAL || params.scroll == Scroll.DIAGONAL_DOWN_RIGHT) shift else 0
    buffer.fill(params.background.coerceBytes())
    val ink = params.line.coerceBytes()
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            if (mod(x - shiftX, pitch) < thickness || mod(y - shiftY, pitch) < thickness) buffer.set(x, y, ink)
        }
    }
}
```

Les coins `L` et `TICKS` se dessinent après cette boucle, avec la même encre et `thickness`. Ajouter `is GridParams -> drawGrid(buffer, params, timeSeconds)` à `drawPattern`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.GridPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/GridPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/GridPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la grille.

EOF
)"
```

---

### Task 9: Ligne mobile

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/LinePattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/LinePatternTest.kt`

**Interfaces:**
- Consumes: `LineParams`, `Direction`
- Produces: `fun drawLine(buffer: FrameBuffer, params: LineParams, timeSeconds: Double)`

`origin = floor(timeSeconds * speedPxPerSecond).toInt()`. Vertical : `((x - origin) mod width + width) mod width < thickness`. Horizontal : même formule sur Y. `DIAGONAL_BACK` (`\`) : distance enroulée de `x - y` sur `width + height`, inférieure à `thickness`. `DIAGONAL_FORWARD` (`/`) : distance enroulée de `x + y`. Couleurs via `coerceBytes()` seulement.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class LinePatternTest {
    @Test
    fun verticalLineComesBackFromTheOtherSide() {
        val params = LineParams(Direction.VERTICAL, 1, 10.0, Rgb(255, 255, 255), Rgb(0, 0, 0))
        val later = FrameBuffer(4, 1)
        drawLine(later, params, 0.4)
        assertEquals(Rgb(255, 255, 255), later.get(0, 0))
        assertEquals(Rgb(0, 0, 0), later.get(1, 0))
    }
}
```

`0.4 * 10 = 4`, et `4 mod 4 = 0`.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.LinePatternTest`
Expected: FAIL, `Unresolved reference: drawLine`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun positiveMod(value: Int, modulo: Int): Int = ((value % modulo) + modulo) % modulo

fun drawLine(buffer: FrameBuffer, params: LineParams, timeSeconds: Double) {
    buffer.fill(params.background.coerceBytes())
    val origin = floor(timeSeconds * params.speedPxPerSecond).toInt()
    val ink = params.line.coerceBytes()
    val span = buffer.width + buffer.height
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            val on = when (params.direction) {
                Direction.VERTICAL -> positiveMod(x - origin, buffer.width) < params.thickness
                Direction.HORIZONTAL -> positiveMod(y - origin, buffer.height) < params.thickness
                Direction.DIAGONAL_BACK -> positiveMod(x - y - origin, span) < params.thickness
                Direction.DIAGONAL_FORWARD -> positiveMod(x + y - origin, span) < params.thickness
            }
            if (on) buffer.set(x, y, ink)
        }
    }
}
```

Ajouter `is LineParams -> drawLine(buffer, params, timeSeconds)` à `drawPattern`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.LinePatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/LinePattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/LinePatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la ligne mobile.

EOF
)"
```

---

### Task 10: Damier

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/CheckerPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/CheckerPatternTest.kt`

**Interfaces:**
- Consumes: `CheckerParams`
- Produces: `fun drawChecker(buffer: FrameBuffer, params: CheckerParams)`

`cell` au minimum 1. `(x / cell + y / cell)` pair : `colorA.coerceBytes()`, impair : `colorB`. Pas de plage dans cette fonction.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class CheckerPatternTest {
    @Test
    fun cellsAlternate() {
        val buffer = FrameBuffer(2, 1)
        drawChecker(buffer, CheckerParams(1, Rgb(255, 255, 255), Rgb(0, 0, 0), true))
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(1, 0))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.CheckerPatternTest`
Expected: FAIL, `Unresolved reference: drawChecker`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawChecker(buffer: FrameBuffer, params: CheckerParams) {
    val cell = params.cell.coerceAtLeast(1)
    val a = params.colorA.coerceBytes()
    val b = params.colorB.coerceBytes()
    for (y in 0 until buffer.height) {
        for (x in 0 until buffer.width) {
            buffer.set(x, y, if ((x / cell + y / cell) % 2 == 0) a else b)
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.CheckerPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/CheckerPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/CheckerPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute le damier.

EOF
)"
```

---

### Task 11: Géométrie

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/GeometryPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/GeometryPatternTest.kt`

**Interfaces:**
- Consumes: `GeometryParams`
- Produces: `fun drawGeometry(buffer: FrameBuffer, params: GeometryParams)`

Fond puis trait d’un pixel. Cadre : bord du tampon. Croix : colonne `width / 2`, rangée `height / 2`. Cercle : rayon `floor(min(width, height) / 2.0) - 1`. Pixel allumé si `abs(hypot(x + 0.5 - width / 2.0, y + 0.5 - height / 2.0) - radius) <= 0.5`. Rayon négatif : pas de cercle. L de 64 px dans chaque coin.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class GeometryPatternTest {
    @Test
    fun frameUsesOuterPixels() {
        val buffer = FrameBuffer(5, 5)
        drawGeometry(buffer, GeometryParams(false, false, true, false, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 2))
        assertEquals(Rgb(255, 255, 255), buffer.get(4, 2))
        assertEquals(Rgb(0, 0, 0), buffer.get(2, 2))
    }

    @Test
    fun crossUsesIntegerCenter() {
        val buffer = FrameBuffer(4, 4)
        drawGeometry(buffer, GeometryParams(false, true, false, false, Rgb(255, 0, 0), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 0, 0), buffer.get(2, 0))
        assertEquals(Rgb(255, 0, 0), buffer.get(0, 2))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.GeometryPatternTest`
Expected: FAIL, `Unresolved reference: drawGeometry`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawGeometry(buffer: FrameBuffer, params: GeometryParams) {
    buffer.fill(params.background.coerceBytes())
    val ink = params.foreground.coerceBytes()
    val width = buffer.width
    val height = buffer.height
    if (params.frame) {
        for (x in 0 until width) {
            buffer.set(x, 0, ink)
            buffer.set(x, height - 1, ink)
        }
        for (y in 0 until height) {
            buffer.set(0, y, ink)
            buffer.set(width - 1, y, ink)
        }
    }
    if (params.cross) {
        for (x in 0 until width) buffer.set(x, height / 2, ink)
        for (y in 0 until height) buffer.set(width / 2, y, ink)
    }
    if (params.circle) {
        val radius = floor(minOf(width, height) / 2.0) - 1
        if (radius >= 0) {
            for (y in 0 until height) {
                for (x in 0 until width) {
                    val distance = hypot(x + 0.5 - width / 2.0, y + 0.5 - height / 2.0)
                    if (abs(distance - radius) <= 0.5) buffer.set(x, y, ink)
                }
            }
        }
    }
    if (params.corners) {
        val arm = 64
        for (i in 0 until arm) {
            buffer.set(i, 0, ink)
            buffer.set(0, i, ink)
            buffer.set(width - 1 - i, 0, ink)
            buffer.set(width - 1, i, ink)
            buffer.set(i, height - 1, ink)
            buffer.set(0, height - 1 - i, ink)
            buffer.set(width - 1 - i, height - 1, ink)
            buffer.set(width - 1, height - 1 - i, ink)
        }
    }
}
```

`floor`, `hypot` et `abs` viennent de `kotlin.math`. Ajouter `is GeometryParams -> drawGeometry(buffer, params)` à `drawPattern`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.GeometryPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/GeometryPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/GeometryPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la mire de géométrie.

EOF
)"
```

---

### Task 12: Overscan

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/OverscanPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/OverscanPatternTest.kt`

**Interfaces:**
- Consumes: `OverscanParams`, `roundHalfUp`
- Produces: `fun drawOverscan(buffer: FrameBuffer, params: OverscanParams)`

Pourcentage ramené à 0..100. `insetX = roundHalfUp(width * percent / 100.0)`, de même pour Y. Rectangle d’un pixel. S’il sort du tampon, ne garder que le fond.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class OverscanPatternTest {
    @Test
    fun fivePercentOnHundredPixelsInsetsFive() {
        val buffer = FrameBuffer(100, 100)
        drawOverscan(buffer, OverscanParams(5, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        assertEquals(Rgb(255, 255, 255), buffer.get(5, 5))
        assertEquals(Rgb(0, 0, 0), buffer.get(6, 6))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.OverscanPatternTest`
Expected: FAIL, `Unresolved reference: drawOverscan`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawOverscan(buffer: FrameBuffer, params: OverscanParams) {
    buffer.fill(params.background.coerceBytes())
    val percent = params.percent.coerceIn(0, 100)
    val insetX = roundHalfUp(buffer.width * percent / 100.0)
    val insetY = roundHalfUp(buffer.height * percent / 100.0)
    val right = buffer.width - 1 - insetX
    val bottom = buffer.height - 1 - insetY
    if (insetX > right || insetY > bottom) return
    val ink = params.foreground.coerceBytes()
    for (x in insetX..right) {
        buffer.set(x, insetY, ink)
        buffer.set(x, bottom, ink)
    }
    for (y in insetY..bottom) {
        buffer.set(insetX, y, ink)
        buffer.set(right, y, ink)
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.OverscanPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/OverscanPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/OverscanPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la mire d'overscan.

EOF
)"
```

---

### Task 13: Ratios

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/RatioPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/RatioPatternTest.kt`

**Interfaces:**
- Consumes: `RatioParams`, `Aspect`, `roundHalfUp`
- Produces: `fun drawRatio(buffer: FrameBuffer, params: RatioParams)`

Ratios 4/3, 16/9, 21/9, 1/1. Hauteur d’essai `roundHalfUp(width / ratio)`. Si elle dépasse, largeur `roundHalfUp(height * ratio)` et hauteur égale à la sortie. Centrer avec la division entière. Trait d’un pixel.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class RatioPatternTest {
    @Test
    fun squareOnWideFrameIsCentered() {
        val buffer = FrameBuffer(10, 4)
        drawRatio(buffer, RatioParams(Aspect.R1_1, Rgb(255, 255, 255), Rgb(0, 0, 0)))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 0))
    }
}
```

Le carré 4×4 commence en colonne `(10 - 4) / 2 = 3`.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.RatioPatternTest`
Expected: FAIL, `Unresolved reference: drawRatio`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun drawRatio(buffer: FrameBuffer, params: RatioParams) {
    buffer.fill(params.background.coerceBytes())
    val ratio = when (params.aspect) {
        Aspect.R4_3 -> 4.0 / 3.0
        Aspect.R16_9 -> 16.0 / 9.0
        Aspect.R21_9 -> 21.0 / 9.0
        Aspect.R1_1 -> 1.0
    }
    var rectW = buffer.width
    var rectH = roundHalfUp(buffer.width / ratio)
    if (rectH > buffer.height) {
        rectH = buffer.height
        rectW = roundHalfUp(buffer.height * ratio)
    }
    val left = (buffer.width - rectW) / 2
    val top = (buffer.height - rectH) / 2
    val ink = params.foreground.coerceBytes()
    for (x in left until left + rectW) {
        buffer.set(x, top, ink)
        buffer.set(x, top + rectH - 1, ink)
    }
    for (y in top until top + rectH) {
        buffer.set(left, y, ink)
        buffer.set(left + rectW - 1, y, ink)
    }
}
```

Ajouter `is RatioParams -> drawRatio(buffer, params)` à `drawPattern`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.RatioPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/RatioPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/RatioPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute les cadres de ratio.

EOF
)"
```

---

### Task 14: Texte

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/text/BitmapFont.kt`
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/TextPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/TextPatternTest.kt`

**Interfaces:**
- Consumes: `TextParams`, `Anchor`
- Produces: `fun glyphRows(char: Char): IntArray`, `fun drawText(buffer: FrameBuffer, params: TextParams)`

Huit entiers par glyphe, bit de poids fort à gauche. Inconnu : huit fois `0xFF`. Espace : huit zéros. `1` : `0x18, 0x38, 0x18, 0x18, 0x18, 0x18, 0x18, 0x3C`. `0` : `0x3C, 0x66, 0x6E, 0x76, 0x66, 0x66, 0x3C, 0x00`. `x` : `0x00, 0x00, 0x66, 0x3C, 0x18, 0x3C, 0x66, 0x00`. Échelle `max(1, sizePx / 8)`. Avance `8 * scale`. Ancres de bord : la marge écarte le bloc. `CENTER` ignore la marge. Plaque : rectangle du bloc, puis pixels allumés. `FrameBuffer.set` coupe ce qui sort.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class TextPatternTest {
    @Test
    fun digitOneLightsItsGlyphAndClips() {
        val buffer = FrameBuffer(4, 8)
        drawText(buffer, TextParams("1", 8, Rgb(255, 255, 255), false, Rgb(0, 0, 0), Anchor.TOP_LEFT, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(3, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
    }

    @Test
    fun plateCoversOnlyTheTextBlock() {
        val buffer = FrameBuffer(16, 8)
        drawText(buffer, TextParams(" ", 8, Rgb(255, 0, 0), true, Rgb(0, 0, 255), Anchor.TOP_LEFT, 0))
        assertEquals(Rgb(0, 0, 255), buffer.get(0, 0))
        assertEquals(Rgb(0, 0, 0), buffer.get(8, 0))
    }
}
```

`0x18` allume les colonnes 3 et 4. La colonne 4 est hors du tampon.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.TextPatternTest`
Expected: FAIL, `Unresolved reference: drawText`

- [ ] **Step 3: Write minimal implementation**

`glyphRows` retourne les rangées ci-dessus. `drawText` place le bloc, peint la plaque si demandé, puis agrandit chaque bit allumé en un carré `scale`.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.TextPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/text core/src/main/kotlin/com/patterncast/core/pattern/TextPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/TextPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute le texte sans lissage.

EOF
)"
```

---

### Task 15: Boîte

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/BoxPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/BoxPatternTest.kt`

**Interfaces:**
- Consumes: `BoxParams`
- Produces: `fun bounce(distance: Double, limit: Int, size: Int): Int`, `fun drawBox(buffer: FrameBuffer, params: BoxParams, timeSeconds: Double)`

Départ `(0, 0)`. `side` au minimum 1, plafonné à la plus petite dimension. Même vitesse sur X et sur Y. `span = max(0, limit - size)`. Aller de 0 à `span`, puis retour.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

class BoxPatternTest {
    @Test
    fun positionDependsOnTime() {
        assertEquals(0, bounce(0.0, 10, 2))
        assertEquals(4, bounce(4.0, 10, 2))
        assertEquals(4, bounce(12.0, 10, 2))
        val buffer = FrameBuffer(10, 10)
        drawBox(buffer, BoxParams(2, 1.0, Rgb(255, 255, 255), Rgb(0, 0, 0)), 4.0)
        assertEquals(Rgb(255, 255, 255), buffer.get(4, 4))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.BoxPatternTest`
Expected: FAIL, `Unresolved reference: drawBox`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun bounce(distance: Double, limit: Int, size: Int): Int {
    val span = (limit - size).coerceAtLeast(0)
    if (span == 0) return 0
    val period = span * 2.0
    val mod = ((distance % period) + period) % period
    return if (mod <= span) mod.toInt() else (period - mod).toInt()
}
```

`drawBox` remplit le fond et le carré à `bounce(time * speed, width, side)` et la même valeur en Y.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.BoxPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/BoxPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/BoxPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la boîte rebondissante.

EOF
)"
```

---

### Task 16: LED

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/pattern/LedPattern.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/pattern/LedPatternTest.kt`

**Interfaces:**
- Consumes: `LedParams`, `LedPlacement`, `glyphRows`, `roundHalfUp`
- Produces: `fun integerScale(wallW: Int, wallH: Int, outW: Int, outH: Int): Int?`, `fun sanitizeLed(previous: LedParams, incoming: LedParams): LedParams`, `fun drawLed(buffer: FrameBuffer, params: LedParams)`. `drawPattern` n’a plus de branche `else`.

`sanitizeLed` garde le champ précédent hors 1..4096 pour un côté, ou hors 1..256 pour colonnes et lignes. `integerScale` est le plus grand `n >= 1` qui fait tenir le mur, sinon `null`.

Joint dans l’espace du mur : `x % panelW == panelW - 1` ou `y % panelH == panelH - 1`. Numéros depuis 1, gauche à droite puis haut en bas, police échelle 1. Si le bloc 8×8 ne tient pas avec 2 px de marge, ne pas le dessiner. Encre du numéro : noir si le joint est blanc, sinon blanc. Fond de panneau : `(0,0,0)`.

1:1 : tampon d’abord à `(0,0,0)`, puis pixel mur `(wx, wy)` en `(wx + offsetX, wy + offsetY)`. Échelle entière : si `n` est nul, laisser `(0,0,0)`. Sinon bloc N×N, puis offset. Remplissage : ignorer l’offset. Dimension 1 : index 0. Sinon `roundHalfUp(coord * (wall - 1) / (out - 1).toDouble())`.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.pattern

import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LedPatternTest {
    private fun led(placement: LedPlacement, ox: Int = 0, oy: Int = 0) =
        LedParams(2, 2, 1, 1, Rgb(255, 255, 255), false, placement, ox, oy)

    @Test
    fun oneToOneStartsAtOriginAndOffsetShiftsTen() {
        val origin = FrameBuffer(4, 4)
        drawLed(origin, led(LedPlacement.ONE_TO_ONE))
        assertEquals(Rgb(255, 255, 255), origin.get(1, 0))
        assertEquals(Rgb(0, 0, 0), origin.get(2, 0))
        val shifted = FrameBuffer(12, 12)
        drawLed(shifted, led(LedPlacement.ONE_TO_ONE, 10, 10))
        assertEquals(Rgb(0, 0, 0), shifted.get(10, 10))
        assertEquals(Rgb(255, 255, 255), shifted.get(11, 10))
    }

    @Test
    fun integerScalePicksLargestFitAndRefusesOverflow() {
        assertEquals(2, integerScale(2, 2, 5, 5))
        assertNull(integerScale(6, 6, 5, 5))
        val refused = FrameBuffer(5, 5)
        drawLed(refused, LedParams(6, 6, 1, 1, Rgb(255, 255, 255), false, LedPlacement.INTEGER, 0, 0))
        assertEquals(Rgb(0, 0, 0), refused.get(0, 0))
    }

    @Test
    fun fillMapsCornersAndIgnoresOffset() {
        val buffer = FrameBuffer(2, 2)
        drawLed(buffer, led(LedPlacement.FILL, 9, 9))
        assertEquals(Rgb(0, 0, 0), buffer.get(0, 0))
        assertEquals(Rgb(255, 255, 255), buffer.get(1, 1))
    }

    @Test
    fun sanitizeKeepsPreviousOnBadSize() {
        val previous = led(LedPlacement.ONE_TO_ONE)
        val kept = sanitizeLed(previous, previous.copy(panelW = 0, columns = 999))
        assertEquals(2, kept.panelW)
        assertEquals(1, kept.columns)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.LedPatternTest`
Expected: FAIL, `Unresolved reference: drawLed`

- [ ] **Step 3: Write minimal implementation**

```kotlin
fun integerScale(wallW: Int, wallH: Int, outW: Int, outH: Int): Int? {
    if (wallW <= 0 || wallH <= 0) return null
    val n = minOf(outW / wallW, outH / wallH)
    return if (n >= 1) n else null
}

fun sanitizeLed(previous: LedParams, incoming: LedParams): LedParams {
    fun side(next: Int, old: Int) = if (next in 1..4096) next else old
    fun count(next: Int, old: Int) = if (next in 1..256) next else old
    return incoming.copy(
        panelW = side(incoming.panelW, previous.panelW),
        panelH = side(incoming.panelH, previous.panelH),
        columns = count(incoming.columns, previous.columns),
        rows = count(incoming.rows, previous.rows),
    )
}
```

`drawLed` remplit d’abord le tampon de `Rgb(0, 0, 0)`. Il calcule le mur `panelW * columns` par `panelH * rows`. Pour chaque pixel du mur, la couleur est le joint si `x % panelW == panelW - 1 || y % panelH == panelH - 1`, sinon `Rgb(0, 0, 0)`. En `ONE_TO_ONE`, ce pixel est écrit à `(x + offsetX, y + offsetY)`. En `INTEGER`, si `integerScale` vaut `null`, la fonction s’arrête sur le tampon noir. Sinon chaque pixel du mur devient un bloc N×N décalé par l’offset. En `FILL`, l’offset est ignoré et chaque pixel de sortie copie le pixel du mur donné par la formule d’arrondi de l’interface. Le numéro, s’il est demandé et qu’un glyphe 8×8 tient avec 2 px de marge, est dessiné dans le panneau avec `glyphRows`.

`drawPattern` devient :

```kotlin
fun drawPattern(buffer: FrameBuffer, params: PatternParams, range: ColorRange, timeSeconds: Double) {
    when (params) {
        is GridParams -> drawGrid(buffer, params, timeSeconds)
        is LineParams -> drawLine(buffer, params, timeSeconds)
        is SolidParams -> drawSolid(buffer, params, range)
        is TextParams -> drawText(buffer, params)
        is BarsParams -> drawBars(buffer, params, range)
        is GrayParams -> drawGray(buffer, params, range)
        is CheckerParams -> drawChecker(buffer, params)
        is GeometryParams -> drawGeometry(buffer, params)
        is LedParams -> drawLed(buffer, params)
        is OverscanParams -> drawOverscan(buffer, params)
        is SharpnessParams -> drawSharpness(buffer, params, range)
        is BoxParams -> drawBox(buffer, params, timeSeconds)
        is RatioParams -> drawRatio(buffer, params)
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.pattern.LedPatternTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/pattern/LedPattern.kt core/src/main/kotlin/com/patterncast/core/pattern/Draw.kt core/src/test/kotlin/com/patterncast/core/pattern/LedPatternTest.kt
git commit -m "$(cat <<'EOF'
Ajoute la carte LED.

EOF
)"
```

---

### Task 17: Lecteur

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/player/PatternPlayer.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/player/PatternPlayerTest.kt`

**Interfaces:**
- Consumes: `drawPattern`, `PatternParams`
- Produces: `class PatternPlayer` avec `fun render(...)`, `fun animated(params: PatternParams): Boolean`, `val actualHz: Double`

`animated` est vrai pour une grille dont `scroll != NONE`, pour `LineParams` et pour `BoxParams`. `actualHz` = nombre de rendus animés après le premier, divisé par les secondes entre le premier et le dernier instant passé à `render`. Un seul appel donne 0.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.player

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.Direction
import com.patterncast.core.pattern.LineParams
import com.patterncast.core.pattern.SolidChoice
import com.patterncast.core.pattern.SolidParams
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PatternPlayerTest {
    @Test
    fun lineAtALaterTimeMatchesTheClock() {
        val player = PatternPlayer()
        val buffer = FrameBuffer(4, 1)
        val params = LineParams(Direction.VERTICAL, 1, 10.0, Rgb(255, 255, 255), Rgb(0, 0, 0))
        player.render(buffer, params, ColorRange.FULL, 0.4)
        assertEquals(Rgb(255, 255, 255), buffer.get(0, 0))
        assertTrue(player.animated(params))
        assertFalse(player.animated(SolidParams(SolidChoice.WHITE, Rgb(0, 0, 0))))
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.player.PatternPlayerTest`
Expected: FAIL, `Unresolved reference: PatternPlayer`

- [ ] **Step 3: Write minimal implementation**

```kotlin
class PatternPlayer {
    private var firstAnimated: Double? = null
    private var lastAnimated: Double? = null
    private var animatedRenders = 0

    val actualHz: Double
        get() {
            val start = firstAnimated ?: return 0.0
            val end = lastAnimated ?: return 0.0
            val seconds = end - start
            return if (seconds <= 0.0 || animatedRenders < 2) 0.0 else (animatedRenders - 1) / seconds
        }

    fun animated(params: PatternParams): Boolean = when (params) {
        is GridParams -> params.scroll != Scroll.NONE
        is LineParams, is BoxParams -> true
        else -> false
    }

    fun render(buffer: FrameBuffer, params: PatternParams, range: ColorRange, timeSeconds: Double) {
        drawPattern(buffer, params, range, timeSeconds)
        if (animated(params)) {
            if (firstAnimated == null) firstAnimated = timeSeconds
            lastAnimated = timeSeconds
            animatedRenders += 1
        }
    }
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.player.PatternPlayerTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/player core/src/test/kotlin/com/patterncast/core/player
git commit -m "$(cat <<'EOF'
Ajoute le lecteur de mires.

EOF
)"
```

---

### Task 18: Session et préréglages

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/session/Session.kt`
- Modify: `core/src/main/kotlin/com/patterncast/core/pattern/PatternParams.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/session/SessionTest.kt`

**Interfaces:**
- Consumes: `PatternParams`, `LedParams`, `CheckerParams`, `sanitizeLed`, `defaultParams`, `ColorRange`, `FrameBuffer`
- Produces: `data class VideoMode(val width: Int, val height: Int, val refreshHz: Float)`, `data class Session`, `data class Preset`, `sealed interface SavePresetResult { data object EmptyName; data object Failed; data class Saved(val presets: List<Preset>) }`, `class SessionStore`, `class MemoryCodec`, `fun interface BufferAllocator { fun allocate(width: Int, height: Int): FrameBuffer }`

`Session` : `active`, `params`, `led`, `range`, `requestedMode`, `previewEnabled`, `bottomScreenEnabled`. Départ : unie, LED par défaut, `FULL`, mode `null`, aperçu vrai, bas vrai. `Preset` : `name`, `active`, `params`, `led`, `range`, `requestedMode`. Pas d’aperçu, pas d’écran du bas, pas de bureau étendu.

`save` : nom vide ou espaces → `EmptyName`. Même nom → remplace. `recall` applique le préréglage. `setRange` : si le damier a `colorsCustom == false`, remplacer ses couleurs par le noir et le blanc de la nouvelle plage. `setLed` appelle `sanitizeLed`. `resize` : si `allocate` lève, garder le tampon précédent et `resizeFailed = true`.

`MemoryCodec.encode` / `decode` utilisent les clés JSON `session` et `presets`. JSON illisible : `IllegalArgumentException`. Aucune clé `desktop`.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.session

import com.patterncast.core.color.ColorRange
import com.patterncast.core.color.Rgb
import com.patterncast.core.frame.FrameBuffer
import com.patterncast.core.pattern.CheckerParams
import com.patterncast.core.pattern.PatternId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SessionTest {
    @Test
    fun presetRoundTripOmitsDesktopAndReplacesSameName() {
        val store = SessionStore()
        assertIs<SavePresetResult.EmptyName>(store.save("   "))
        store.save("Mur")
        store.save("Mur")
        assertEquals(1, store.presets.size)
        val json = MemoryCodec().encode(store.session, store.presets)
        assertFalse(json.contains("desktop"))
        assertEquals("Mur", MemoryCodec().decode(json).second.single().name)
    }

    @Test
    fun untouchedCheckerFollowsRange() {
        val store = SessionStore()
        store.select(PatternId.CHECKER, 32, 32)
        store.setRange(ColorRange.LIMITED)
        val checker = store.session.params as CheckerParams
        assertEquals(Rgb(16, 16, 16), checker.colorA)
        assertEquals(Rgb(235, 235, 235), checker.colorB)
    }

    @Test
    fun failedAllocationKeepsPreviousBuffer() {
        val store = SessionStore()
        store.resize({ w, h -> FrameBuffer(w, h) }, VideoMode(2, 2, 60f))
        store.resize({ _, _ -> throw OutOfMemoryError("test") }, VideoMode(8, 8, 60f))
        assertTrue(store.resizeFailed)
        assertEquals(2, store.buffer?.width)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.session.SessionTest`
Expected: FAIL, `Unresolved reference: SessionStore`

- [ ] **Step 3: Write minimal implementation**

Annoter les data classes de paramètres avec `@Serializable`. Sérialiser `Session` et `Preset` avec kotlinx.serialization. `select` copie `defaultParams`, et pour un damier non personnalisé applique tout de suite la plage courante.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.session.SessionTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/session core/src/main/kotlin/com/patterncast/core/pattern/PatternParams.kt core/src/test/kotlin/com/patterncast/core/session
git commit -m "$(cat <<'EOF'
Ajoute la session et les préréglages.

EOF
)"
```

---

### Task 19: Routage, mode et bureau étendu

**Files:**
- Create: `core/src/main/kotlin/com/patterncast/core/display/Routing.kt`
- Test: `core/src/test/kotlin/com/patterncast/core/display/RoutingTest.kt`

**Interfaces:**
- Consumes: `VideoMode`
- Produces: `data class KnownDisplay(val id: Int, val isDefault: Boolean, val internal: Boolean, val current: VideoMode, val modes: List<VideoMode>)`, `sealed interface OutputTarget { data object Local; data class External(val id: Int); data object WaitingForChoice }`, `data class Routing(val primaryId: Int?, val bottomId: Int?, val externals: List<KnownDisplay>, val target: OutputTarget)`, `fun routeDisplays(displays: List<KnownDisplay>, selectedExternalId: Int?): Routing`, `fun applyModeResult(current: VideoMode, requested: VideoMode, accepted: Boolean, reported: VideoMode): VideoMode`, `interface SecureSettings { fun canWrite(): Boolean; fun get(): Int; fun put(value: Int): Boolean }`, `data class DesktopWrite(val written: Boolean, val value: Int?, val adbCommand: String?)`, `fun writeDesktopMode(settings: SecureSettings, enabled: Boolean): DesktopWrite`, `const val ADB_GRANT_COMMAND`

Principal : `isDefault`. Bas : l’autre `internal`. Le reste est externe. Une seule sortie externe est prise. Plusieurs sans id valide : `WaitingForChoice`. Aucune, ou id disparu : `Local`. `applyModeResult` retourne `reported` si `accepted`, sinon `current`. Sans droit d’écriture, `written` est faux et `adbCommand` vaut `adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS`.

- [ ] **Step 1: Write the failing test**

```kotlin
package com.patterncast.core.display

import com.patterncast.core.session.VideoMode
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RoutingTest {
    private val hd = VideoMode(1920, 1080, 60f)
    private fun display(id: Int, default: Boolean, internal: Boolean) =
        KnownDisplay(id, default, internal, hd, listOf(hd))

    @Test
    fun noExternalUsesLocalAndTwoExternalsWait() {
        val only = routeDisplays(listOf(display(0, true, true), display(4, false, true)), null)
        assertEquals(OutputTarget.Local, only.target)
        val waiting = routeDisplays(
            listOf(display(0, true, true), display(35, false, false), display(36, false, false)),
            null,
        )
        assertEquals(OutputTarget.WaitingForChoice, waiting.target)
        val chosen = routeDisplays(
            listOf(display(0, true, true), display(35, false, false), display(36, false, false)),
            36,
        )
        assertEquals(OutputTarget.External(36), chosen.target)
    }

    @Test
    fun refusedModeKeepsCurrent() {
        val current = VideoMode(1920, 1080, 60f)
        val asked = VideoMode(3840, 2160, 60f)
        assertEquals(current, applyModeResult(current, asked, false, current))
        assertEquals(asked, applyModeResult(current, asked, true, asked))
    }

    @Test
    fun desktopWriteNeedsPermission() {
        val denied = writeDesktopMode(FakeSettings(false), true)
        assertFalse(denied.written)
        assertEquals(ADB_GRANT_COMMAND, denied.adbCommand)
        val allowed = writeDesktopMode(FakeSettings(true), false)
        assertTrue(allowed.written)
        assertEquals(0, allowed.value)
    }

    private class FakeSettings(private val allowed: Boolean) : SecureSettings {
        var stored = 0
        override fun canWrite() = allowed
        override fun get() = stored
        override fun put(value: Int): Boolean {
            if (!allowed) return false
            stored = value
            return true
        }
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :core:test --tests com.patterncast.core.display.RoutingTest`
Expected: FAIL, `Unresolved reference: routeDisplays`

- [ ] **Step 3: Write minimal implementation**

```kotlin
const val ADB_GRANT_COMMAND =
    "adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS"

fun applyModeResult(current: VideoMode, requested: VideoMode, accepted: Boolean, reported: VideoMode): VideoMode =
    if (accepted) reported else current

fun writeDesktopMode(settings: SecureSettings, enabled: Boolean): DesktopWrite {
    val next = if (enabled) 1 else 0
    if (!settings.canWrite() || !settings.put(next)) {
        return DesktopWrite(false, settings.get(), ADB_GRANT_COMMAND)
    }
    return DesktopWrite(true, next, null)
}
```

`routeDisplays` classe les écrans comme décrit dans l’interface. Une liste externe de taille 1 sélectionne cet id même si `selectedExternalId` est nul.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test --tests com.patterncast.core.display.RoutingTest`
Expected: PASS

- [ ] **Step 5: Commit**

```bash
git add core/src/main/kotlin/com/patterncast/core/display core/src/test/kotlin/com/patterncast/core/display
git commit -m "$(cat <<'EOF'
Ajoute le routage des écrans et le bureau étendu.

EOF
)"
```

---

### Task 20: App Android

**Files:**
- Create: `app/src/main/kotlin/com/patterncast/output/FrameBlit.kt`
- Create: `app/src/main/kotlin/com/patterncast/display/AndroidDisplays.kt`
- Create: `app/src/main/kotlin/com/patterncast/settings/SecureDesktopMode.kt`
- Create: `app/src/main/kotlin/com/patterncast/ui/ControlPanel.kt`
- Create: `app/src/main/kotlin/com/patterncast/PatternHost.kt`
- Modify: `app/src/main/kotlin/com/patterncast/MainActivity.kt`
- Create: `app/src/main/res/values/strings.xml`

**Interfaces:**
- Consumes: `FrameBuffer`, `SessionStore`, `PatternPlayer`, `routeDisplays`, `applyModeResult`, `writeDesktopMode`, `SecureSettings`, `KnownDisplay`, `OutputTarget`, `MemoryCodec`, `ADB_GRANT_COMMAND`
- Produces: activité qui copie le tampon sans filtre, ouvre la `Presentation` HDMI, place le panneau, et enregistre `filesDir/patterncast-state.json`

- [ ] **Step 1: Write the failing test**

Remplacer le corps de `MainActivity` par un appel à `PatternHost()`. Le test de cette tâche est la compilation.

- [ ] **Step 2: Run test to verify it fails**

Run: `./gradlew :app:assembleDebug`
Expected: FAIL, `Unresolved reference: PatternHost`

- [ ] **Step 3: Write minimal implementation**

`FrameBlit.draw` met `Paint.isFilterBitmap = false` et appelle `canvas.drawBitmap(bitmap, 0f, 0f, paint)`. `bitmapFrom` crée un `ARGB_8888` à la taille du tampon et copie chaque `Rgb` avec `Color.rgb`.

`AndroidDisplays.classify` : display par défaut → `isDefault`. Flag `Display.FLAG_PRESENTATION` → `internal = false`. Les autres → `internal = true`. Mode courant : `display.mode`.

`PatternPresentation` étend `Presentation`. Elle pose `FLAG_KEEP_SCREEN_ON`, assigne `preferredDisplayModeId`, et fixe le `SurfaceView` à `physicalWidth` × `physicalHeight`. Chaque frame : `lockCanvas`, `FrameBlit.draw`, `unlockCanvasAndPost`.

`SecureDesktopMode` lit et écrit `Settings.Global` à la clé `force_desktop_mode_on_external_displays`. `canWrite` teste `WRITE_SECURE_SETTINGS`.

`PatternHost` charge le JSON dans `onStart` et l’écrit dans `onStop`. `Choreographer` ne tourne qu’entre les deux. Une mire fixe ne redessine que si `revision` change. Une mire animée utilise `(nowNanos - startNanos) / 1_000_000_000.0`. Après la demande de mode, `applyModeResult` décide de la taille. Si `resize` échoue, le panneau affiche `Allocation impossible`.

`ControlPanel` liste Grille, Ligne, Unie, Texte, Barres, Gris, Damier, Géométrie, LED, Overscan, Netteté, Boîte, Ratios. Il expose la plage `Complète` / `Limitée`, les modes de la sortie, `Aperçu`, `Écran du bas`, `Bureau étendu`, le champ de préréglage et les actions `Enregistrer`, `Rappeler`, `Supprimer`. Messages exacts : la commande `ADB_GRANT_COMMAND`, `Débranchez puis rebranchez le HDMI.`, `Aucune sortie`, `Choisissez la sortie`, `Nom vide.`, `Enregistrement impossible.`. La cadence affichée est `actualHz` à côté de la fréquence du mode.

Sans externe : mire plein écran sur l’écran principal. Une sortie : `Presentation`. `WaitingForChoice` : pas de `Presentation`. Écran du bas actif : `ActivityOptions.makeBasic().setLaunchDisplayId(bottomId)`. Sinon le panneau est sur l’écran principal, à côté de l’aperçu en HDMI, ou au tap en mode local. Aperçu coupé avec contrôles en bas : l’écran principal montre le nom de la mire et le mode, pas l’image. L’aperçu réduit lit `sourceX = x * sourceWidth / previewWidth`, et de même en Y.

- [ ] **Step 4: Run test to verify it passes**

Run: `./gradlew :core:test :app:assembleDebug`
Expected: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```bash
git add app core
git commit -m "$(cat <<'EOF'
Assemble l'app Android sur le moteur de mires.

EOF
)"
```

---

### Task 21: Passe manuelle Thor

**Files:**
- Modify: aucun, sauf si un écart oblige un correctif

**Interfaces:**
- Consumes: l’APK debug
- Produces: la passe décrite dans la spec. Pas de commit s’il n’y a pas de correctif.

- [ ] **Step 1: Installer**

Run: `./gradlew :app:installDebug`
Expected: APK installée sur la Thor

- [ ] **Step 2: Vérifier la sortie**

HDMI branché. La mire est sur le moniteur, l’aperçu sur l’écran du haut, les contrôles sur l’écran du bas. L’indicateur d’un mode 3840×2160 annonce 3840×2160.

- [ ] **Step 3: Vérifier les interrupteurs**

Couper l’aperçu : nom de la mire et mode, sans image. Couper l’écran du bas : le panneau rejoint l’écran du haut. Débrancher le HDMI : plein écran local et texte `Aucune sortie`. Rebrancher et demander un mode annoncé. Un refus laisse le mode affiché inchangé.

- [ ] **Step 4: Vérifier le bureau étendu**

Sans autorisation, la commande ADB exacte s’affiche et la valeur ne change pas. Après `adb shell pm grant com.patterncast.app android.permission.WRITE_SECURE_SETTINGS`, la valeur passe de 0 à 1 puis de 1 à 0.

- [ ] **Step 5: Corriger seulement un écart observé**

Un écart de mire, de routage, de session ou de bureau étendu reçoit d’abord un test `:core` qui échoue. Le correctif fait passer `./gradlew :core:test :app:assembleDebug`. Rejouer ensuite uniquement le point manuel échoué.
