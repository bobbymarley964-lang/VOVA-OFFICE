#!/usr/bin/env python3
"""Prepare the upstream Libreon source for a VOVA OFFICE arm64 build.
This patch is intentionally applied during CI to keep upstream license notices intact.

The upstream release APK is used only as a source of the matching prebuilt
LibreOfficeKit runtime (native libraries + unpack assets). App code is built
from the GPL source checkout, not from the upstream APK.
"""
from pathlib import Path
import re
import sys

root = Path(sys.argv[1]).resolve()
app_gradle = root / "app/build.gradle.kts"
text = app_gradle.read_text()
text = text.replace('applicationId = "dev.libreon.app"', 'applicationId = "ru.vovaoffice.office"')
text = text.replace('versionCode = 12', 'versionCode = 1')
text = text.replace('versionName = "1.0.1"', 'versionName = "1.0.0-vova"')
text = text.replace('include("arm64-v8a", "x86_64")', 'include("arm64-v8a")')
# LibreOffice runtime ships liboopdf.so through both office and PDF engine modules.
# Keep one identical ARM64 copy when Android merges the app native libraries.
text = text.replace('packaging { jniLibs { useLegacyPackaging = true } }', 'packaging { jniLibs { useLegacyPackaging = true; pickFirsts += "**/liboopdf.so" } }')
app_gradle.write_text(text)

pdf_gradle = root / "engine-pdf/build.gradle.kts"
pdf_text = pdf_gradle.read_text().replace('abiFilters += listOf("arm64-v8a", "x86_64")', 'abiFilters += listOf("arm64-v8a")')
pdf_gradle.write_text(pdf_text)

strings = root / "app/src/main/res/values/strings.xml"
text = strings.read_text().replace("<string name=\"app_name\">Libreon</string>", "<string name=\"app_name\">ВОВА ОФИС</string>")
text = text.replace("<string name=\"app_tagline\">Work freely</string>", "<string name=\"app_tagline\">Документы • полностью офлайн</string>")
strings.write_text(text)

activity = root / "app/src/main/java/dev/offlineoffice/app/MainActivity.kt"
text = activity.read_text()
imports = """import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color as UiColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
"""
anchor = "import androidx.compose.foundation.isSystemInDarkTheme\n"
if "fun SakhalinSplash()" not in text:
    if anchor not in text:
        raise SystemExit("Cannot locate Compose import anchor in MainActivity.kt")
    text = text.replace(anchor, anchor + imports, 1)
    old = """            AppTheme(dark) {
                AppRoot("""
    new = """            var showSakhalinSplash by remember { mutableStateOf(true) }
            LaunchedEffect(Unit) {
                delay(3000)
                showSakhalinSplash = false
            }
            AppTheme(dark) {
                if (showSakhalinSplash) {
                    SakhalinSplash()
                } else AppRoot("""
    if old not in text:
        raise SystemExit("Cannot locate AppTheme/AppRoot block")
    text = text.replace(old, new, 1)
    # Insert a local animated Sakhalin outline before the first top-level class.
    marker = "/** The system's \"save as\" picker for one file: input is (MIME type, suggested name). */"
    splash = r'''@Composable
private fun SakhalinSplash() {
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 2300),
        label = "sakhalin-outline",
    )
    Column(
        modifier = Modifier.fillMaxSize().background(UiColor(0xFF08162E)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(width = 150.dp, height = 285.dp)) {
            val w = size.width
            val h = size.height
            val island = Path().apply {
                moveTo(w * 0.49f, h * 0.015f)
                cubicTo(w * 0.63f, h * 0.025f, w * 0.75f, h * 0.075f, w * 0.76f, h * 0.15f)
                cubicTo(w * 0.77f, h * 0.22f, w * 0.70f, h * 0.27f, w * 0.74f, h * 0.34f)
                cubicTo(w * 0.79f, h * 0.42f, w * 0.82f, h * 0.47f, w * 0.75f, h * 0.53f)
                cubicTo(w * 0.70f, h * 0.59f, w * 0.66f, h * 0.62f, w * 0.69f, h * 0.69f)
                cubicTo(w * 0.73f, h * 0.77f, w * 0.80f, h * 0.81f, w * 0.73f, h * 0.87f)
                cubicTo(w * 0.68f, h * 0.93f, w * 0.61f, h * 0.94f, w * 0.61f, h * 0.97f)
                cubicTo(w * 0.58f, h * 1.015f, w * 0.48f, h * 1.01f, w * 0.43f, h * 0.96f)
                cubicTo(w * 0.40f, h * 0.91f, w * 0.46f, h * 0.86f, w * 0.43f, h * 0.80f)
                cubicTo(w * 0.40f, h * 0.74f, w * 0.32f, h * 0.70f, w * 0.37f, h * 0.63f)
                cubicTo(w * 0.42f, h * 0.56f, w * 0.34f, h * 0.51f, w * 0.38f, h * 0.44f)
                cubicTo(w * 0.42f, h * 0.37f, w * 0.34f, h * 0.32f, w * 0.39f, h * 0.25f)
                cubicTo(w * 0.43f, h * 0.18f, w * 0.36f, h * 0.10f, w * 0.41f, h * 0.055f)
                cubicTo(w * 0.43f, h * 0.03f, w * 0.46f, h * 0.02f, w * 0.49f, h * 0.015f)
                close()
            }
            drawPath(island, UiColor(0x553A91D8))
            drawPath(island, UiColor(0xFF68C5FF), style = Stroke(width = 2.8.dp.toPx()))
            val measure = android.graphics.PathMeasure(island.asAndroidPath(), false)
            val point = FloatArray(2)
            measure.getPosTan(measure.length * progress, point, null)
            drawCircle(UiColor(0xFFFFFFFF), radius = 4.dp.toPx(), center = Offset(point[0], point[1]))
            drawCircle(UiColor(0x8868C5FF), radius = 10.dp.toPx(), center = Offset(point[0], point[1]))
        }
        Text("VO", color = UiColor.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
        Text("ВОВА ОФИС", color = UiColor.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
        Text("Работа с документами • Сахалин", color = UiColor(0xFF9AB9DC), fontSize = 13.sp)
    }
}

'''
    if marker not in text:
        raise SystemExit("Cannot locate insertion point for Sakhalin splash")
    text = text.replace(marker, splash + marker, 1)
    activity.write_text(text)

print("Prepared VOVA OFFICE source overlay for offline build.")
