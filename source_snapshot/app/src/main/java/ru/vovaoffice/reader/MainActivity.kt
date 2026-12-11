package ru.vovaoffice.reader

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.ViewGroup
import android.view.ScaleGestureDetector
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.Typeface
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.text.TextPaint
import android.text.StaticLayout
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.ss.usermodel.DataFormatter

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var pageContainer: LinearLayout
    private val pageEditors = mutableListOf<EditText>()
    private lateinit var status: TextView
    private val pickCode = 701
    private val saveCode = 702
    private var pendingSaveText: String = ""
    private var zoomTextSize = 16f
    private var pageZoom = 1f
    private var pageBaseHeight = 0
    private var pageScaleDetector: ScaleGestureDetector? = null
    private var currentUri: Uri? = null
    private var currentName: String = ""
    private var currentType: String = ""

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showSplash()
    }

    private fun showSplash() {
        val splash = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER
            setBackgroundColor(Color.rgb(12, 24, 48))
            alpha = 1f
        }
        val mark = TextView(this).apply {
            text = "VO"
            gravity = android.view.Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
            background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(28).toFloat()
                colors = intArrayOf(Color.rgb(58, 137, 226), Color.rgb(22, 65, 130))
                orientation = android.graphics.drawable.GradientDrawable.Orientation.TL_BR
                setStroke(dp(1), Color.rgb(120, 180, 245))
            }
            elevation = dp(12).toFloat()
            alpha = 0f
            scaleX = 0.55f
            scaleY = 0.55f
            rotation = -12f
        }
        splash.addView(mark, LinearLayout.LayoutParams(dp(112), dp(112)).apply {
            bottomMargin = dp(22)
        })
        val name = TextView(this).apply {
            text = "ВОВА ОФИС"
            setTextColor(Color.WHITE)
            textSize = 25f
            typeface = Typeface.DEFAULT_BOLD
            letterSpacing = 0.12f
            gravity = android.view.Gravity.CENTER
            alpha = 0f
            translationY = dp(16).toFloat()
        }
        splash.addView(name)
        val tagline = TextView(this).apply {
            text = "Работа с документами"
            setTextColor(Color.rgb(160, 190, 225))
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
            alpha = 0f
            translationY = dp(12).toFloat()
        }
        splash.addView(tagline)
        setContentView(splash)

        mark.animate()
            .alpha(1f).scaleX(1f).scaleY(1f).rotation(0f)
            .setDuration(650)
            .setInterpolator(android.view.animation.OvershootInterpolator(1.25f))
            .withEndAction {
                mark.animate().scaleX(1.045f).scaleY(1.045f).setDuration(650)
                    .withEndAction {
                        mark.animate().scaleX(1f).scaleY(1f).setDuration(650).start()
                    }.start()
            }.start()
        name.animate().alpha(1f).translationY(0f).setStartDelay(280)
            .setDuration(550).setInterpolator(android.view.animation.DecelerateInterpolator()).start()
        tagline.animate().alpha(1f).translationY(0f).setStartDelay(480)
            .setDuration(550).setInterpolator(android.view.animation.DecelerateInterpolator()).start()

        Handler(Looper.getMainLooper()).postDelayed({
            splash.animate().alpha(0f).setDuration(260)
                .withEndAction { buildUi() }
                .start()
        }, 1900)
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(12))
            setBackgroundColor(Color.rgb(246, 248, 252))
        }
        val title = TextView(this).apply {
            text = "ВОВА ОФИС"
            setTextColor(Color.rgb(16, 24, 40))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 27f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = android.view.Gravity.CENTER
            textAlignment = TextView.TEXT_ALIGNMENT_CENTER
        }
        val subtitle = TextView(this).apply {
            text = "Редактор Word и Excel • Fold Edition"
            gravity = android.view.Gravity.CENTER
            textAlignment = TextView.TEXT_ALIGNMENT_CENTER
            setTextColor(Color.DKGRAY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(4), 0, dp(10))
        }
        val open = Button(this).apply {
            text = "▣   ОТКРЫТЬ ФАЙЛ"
            contentDescription = "Открыть файл"
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.rgb(0, 112, 220))
            isAllCaps = false
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.WHITE, Color.rgb(226, 234, 245))
            ).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(190, 204, 222))
            }
            elevation = dp(2).toFloat()
            setOnClickListener {
                val i = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf(
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        "application/msword",
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                        "application/vnd.ms-excel"
                    ))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                }
                startActivityForResult(i, pickCode)
            }
        }
        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = android.view.Gravity.CENTER
            setPadding(dp(4), dp(3), dp(4), dp(3))
        }
        fun iosButton(symbol: String, description: String, action: () -> Unit) = Button(this).apply {
            text = symbol
            contentDescription = description
            textSize = 23f
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setTextColor(Color.rgb(0, 112, 220))
            isAllCaps = false
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.WHITE, Color.rgb(226, 234, 245))
            ).apply {
                shape = android.graphics.drawable.GradientDrawable.OVAL
                setStroke(dp(1), Color.rgb(190, 204, 222))
            }
            elevation = dp(2).toFloat()
            setPadding(0, 0, 0, 0)
            setOnClickListener { action() }
        }
        val cut = iosButton("✂", "Вырезать") { cutText() }
        val copy = iosButton("▢", "Копировать") { copyText() }
        val paste = iosButton("▤", "Вставить") { pasteText() }
        val save = iosButton("↓", "Сохранить копию") { saveDocument() }
        actions.addView(cut, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(copy, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(paste, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(save, LinearLayout.LayoutParams(0, dp(48), 1f))
        status = TextView(this).apply {
            text = "Открой DOCX или XLSX. Нажми на текст, чтобы исправлять его. Можно выделять, копировать и вставлять."
            setTextColor(Color.rgb(65, 75, 90))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(8), 0, dp(8))
        }
        editor = EditText(this).apply {
            setTextColor(Color.rgb(25, 35, 50))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding(dp(34), dp(42), dp(34), dp(42))
            gravity = android.view.Gravity.TOP or android.view.Gravity.START
            setBackgroundColor(Color.WHITE)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            isVerticalScrollBarEnabled = true
            setText("Текст документа появится здесь.\n\nНажми «ОТКРЫТЬ ФАЙЛ», чтобы начать.")
        }
        pageContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = android.view.Gravity.CENTER_HORIZONTAL
            setPadding(dp(10), dp(12), dp(10), dp(20))
        }
        pageEditors.clear()
        pageEditors.add(editor)
        pageContainer.addView(editor, pageLayoutParams())
        configurePageEditor(editor)
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(218, 224, 234))
            clipToPadding = false
            addView(pageContainer, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        installPageZoom(scroll)
        root.addView(title)
        root.addView(subtitle)
        root.addView(open, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))
        root.addView(actions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))
        root.addView(status)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }



    private fun pageLayoutParams(): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(650)).apply {
            setMargins(dp(2), dp(8), dp(2), dp(18))
        }

    private fun configurePageEditor(page: EditText) {
        page.setTextColor(Color.rgb(25, 35, 50))
        page.setTextSize(TypedValue.COMPLEX_UNIT_SP, zoomTextSize)
        page.setPadding(dp(34), dp(42), dp(34), dp(42))
        page.gravity = android.view.Gravity.TOP or android.view.Gravity.START
        page.setBackgroundColor(Color.WHITE)
        page.inputType = android.text.InputType.TYPE_CLASS_TEXT or
            android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
            android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        page.isVerticalScrollBarEnabled = true
        page.elevation = dp(3).toFloat()
        page.setOnFocusChangeListener { _, hasFocus -> if (hasFocus) editor = page }
        // Pinch is handled by the document canvas, so the whole page is zoomed.
    }

    private fun setDocumentPages(fullText: String) {
        pageContainer.removeAllViews()
        pageEditors.clear()

        // Split at rendered line boundaries to keep text inside the visible page area.
        // This is a visual fit for extracted text, not the original Word pagination.
        val pageWidth = (resources.displayMetrics.widthPixels - dp(16 * 2 + 20 + 4 + 68)).coerceAtLeast(dp(180))
        val paint = TextPaint(TextPaint.ANTI_ALIAS_FLAG).apply {
            textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f, resources.displayMetrics)
            typeface = Typeface.DEFAULT
        }
        val layout = StaticLayout.Builder.obtain(fullText, 0, fullText.length, paint, pageWidth)
            .setIncludePad(true)
            .setBreakStrategy(android.text.Layout.BREAK_STRATEGY_HIGH_QUALITY)
            .build()
        val contentHeight = dp(650 - 84)
        val lineStep = if (layout.lineCount > 0) (layout.getLineBottom(0) - layout.getLineTop(0)).coerceAtLeast(1) else dp(20)
        val linesPerPage = (contentHeight / lineStep).coerceAtLeast(1)
        val pages = mutableListOf<String>()
        var start = 0
        var line = 0
        while (line < layout.lineCount) {
            val lastLine = minOf(line + linesPerPage - 1, layout.lineCount - 1)
            var end = layout.getLineEnd(lastLine).coerceAtLeast(start)
            if (end <= start) end = minOf(start + 1, fullText.length)
            pages.add(fullText.substring(start, end))
            start = end
            line = lastLine + 1
        }
        if (pages.isEmpty()) pages.add("")

        pages.forEachIndexed { index, pageText ->
            val page = EditText(this)
            page.setText(pageText)
            configurePageEditor(page)
            page.hint = "Лист ${index + 1}"
            pageEditors.add(page)
            pageContainer.addView(page, pageLayoutParams())
        }
        editor = pageEditors.first()
        pageZoom = 1f
        pageContainer.scaleX = 1f
        pageContainer.scaleY = 1f
        pageContainer.pivotX = pageContainer.width / 2f
        pageContainer.pivotY = 0f
        pageContainer.requestLayout()
    }

    override fun dispatchTouchEvent(event: android.view.MotionEvent): Boolean {
        pageScaleDetector?.onTouchEvent(event)
        return super.dispatchTouchEvent(event)
    }

    private fun installPageZoom(scroll: ScrollView) {
        pageBaseHeight = 0
        pageScaleDetector = ScaleGestureDetector(this, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
            override fun onScale(detector: ScaleGestureDetector): Boolean {
                pageZoom = (pageZoom * detector.scaleFactor).coerceIn(0.65f, 2.2f)
                pageContainer.scaleX = pageZoom
                pageContainer.scaleY = pageZoom
                pageContainer.pivotX = pageContainer.width / 2f
                pageContainer.pivotY = 0f
                val lp = pageContainer.layoutParams
                if (pageBaseHeight == 0) pageBaseHeight = pageContainer.height
                if (pageBaseHeight > 0) {
                    lp.height = (pageBaseHeight * pageZoom).toInt()
                    pageContainer.layoutParams = lp
                }
                return true
            }
        })
        scroll.setOnTouchListener { _, event ->
            pageScaleDetector?.onTouchEvent(event)
            event.pointerCount > 1
        }
    }
    private fun cutText() {
        val start = editor.selectionStart.coerceAtLeast(0)
        val end = editor.selectionEnd.coerceAtLeast(0)
        if (start == end) {
            Toast.makeText(this, "Сначала выдели фрагмент текста", Toast.LENGTH_SHORT).show()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Вова Офис", editor.text.subSequence(minOf(start, end), maxOf(start, end))))
        editor.text.delete(minOf(start, end), maxOf(start, end))
        Toast.makeText(this, "Фрагмент вырезан", Toast.LENGTH_SHORT).show()
    }

    private fun copyText() {
        val selected = editor.text.subSequence(editor.selectionStart.coerceAtLeast(0), editor.selectionEnd.coerceAtLeast(0)).toString()
        val value = if (selected.isNotEmpty()) selected else editor.text.toString()
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Вова Офис", value))
        Toast.makeText(this, if (selected.isNotEmpty()) "Выделенный текст скопирован" else "Весь текст скопирован", Toast.LENGTH_SHORT).show()
    }

    private fun pasteText() {
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = clipboard.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val value = clip.getItemAt(0).coerceToText(this)
            val start = editor.selectionStart.coerceAtLeast(0)
            val end = editor.selectionEnd.coerceAtLeast(start)
            editor.text.replace(start, end, value)
        } else {
            Toast.makeText(this, "Буфер обмена пуст", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Android API but widely supported")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickCode && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                currentUri = uri
                currentName = queryName(uri)
                currentType = currentName.substringAfterLast('.', "").lowercase()
                try {
                    val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    contentResolver.takePersistableUriPermission(uri, flags)
                } catch (_: Exception) { }
                status.text = "Открываю $currentName…"
                Thread {
                    val result = runCatching { readDocument(uri) }
                    runOnUiThread {
                        if (result.isSuccess) {
                            setDocumentPages(result.getOrNull().orEmpty())
                            status.text = "$currentName открыт. Документ разделён на листы. Исправляй текст и сохраняй копию."
                        } else {
                            status.text = "Не удалось открыть файл: ${result.exceptionOrNull()?.message}"
                        }
                    }
                }.start()
            }
        }
        if (requestCode == saveCode && resultCode == Activity.RESULT_OK) {
            val target = data?.data
            if (target != null) {
                status.text = "Сохраняю исправленную копию…"
                val textToSave = pendingSaveText
                Thread {
                    val result = runCatching { writeEditedCopy(target, textToSave) }
                    runOnUiThread {
                        if (result.isSuccess) {
                            status.text = "Исправленная копия сохранена. Исходный файл не изменён."
                            Toast.makeText(this, "Копия сохранена", Toast.LENGTH_LONG).show()
                        } else status.text = "Ошибка сохранения: " + result.exceptionOrNull()?.message
                    }
                }.start()
            }
        }
    }

    private fun readDocument(uri: Uri): String {
        val name = queryName(uri).lowercase()
        val input = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Не удалось открыть файл")
        return input.use { stream ->
            when {
                name.endsWith(".docx") -> {
                    val document = XWPFDocument(stream)
                    try { document.paragraphs.joinToString("\n") { it.text } } finally { document.close() }
                }
                name.endsWith(".xlsx") || name.endsWith(".xls") -> {
                    val workbook = WorkbookFactory.create(stream)
                    try { workbookToText(workbook) } finally { workbook.close() }
                }
                name.endsWith(".doc") -> throw IllegalArgumentException("Формат DOC пока можно только читать в другой программе. Для редактирования сохрани его как DOCX.")
                else -> throw IllegalArgumentException("Выбери файл DOCX, XLSX или XLS.")
            }
        }
    }

    private fun workbookToText(workbook: Workbook): String {
        if (workbook.numberOfSheets == 0) return ""
        val sheet = workbook.getSheetAt(0)
        val formatter = DataFormatter()
        val lastRow = sheet.lastRowNum
        val out = StringBuilder()
        for (r in 0..lastRow) {
            val row = sheet.getRow(r)
            val lastCell = row?.lastCellNum?.toInt()?.coerceAtLeast(0) ?: 0
            val cells = (0 until lastCell).map { c -> formatter.formatCellValue(row?.getCell(c)) }
            out.append(cells.joinToString("\t")).append('\n')
        }
        return out.toString().trimEnd()
    }

    private fun saveDocument() {
        if (currentUri == null || currentType != "docx") {
            Toast.makeText(this, "Открой DOCX перед сохранением", Toast.LENGTH_SHORT).show()
            return
        }
        pendingSaveText = pageEditors.joinToString("\n") { it.text.toString() }
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            putExtra(Intent.EXTRA_TITLE, (currentName.substringBeforeLast('.', currentName).ifBlank { "Документ" }) + "_исправленный.docx")
        }
        startActivityForResult(intent, saveCode)
    }

    private fun writeEditedCopy(uri: Uri, text: String) {
        val document = XWPFDocument()
        try {
            text.split("\n").forEach { line -> document.createParagraph().createRun().setText(line) }
            val output = contentResolver.openOutputStream(uri, "wt") ?: throw IllegalArgumentException("Не удалось создать файл")
            output.use { document.write(it) }
        } finally { document.close() }
    }

    private fun saveWord(uri: Uri, text: String) {
        val input = contentResolver.openInputStream(uri) ?: throw IllegalArgumentException("Не удалось открыть исходный файл")
        val document = input.use { XWPFDocument(it) }
        try {
            for (i in document.bodyElements.size - 1 downTo 0) document.removeBodyElement(i)
            text.split("\n").forEach { line ->
                document.createParagraph().createRun().setText(line)
            }
            val output = contentResolver.openOutputStream(uri, "wt")
                ?: throw IllegalArgumentException("Не удалось открыть файл для записи")
            output.use { document.write(it) }
        } finally {
            document.close()
        }
    }

    private fun saveExcel(uri: Uri, text: String) {
        val input = contentResolver.openInputStream(uri) ?: throw IllegalArgumentException("Не удалось открыть исходный файл")
        val workbook = input.use { WorkbookFactory.create(it) }
        try {
            val sheet = if (workbook.numberOfSheets > 0) workbook.getSheetAt(0) else workbook.createSheet("Лист1")
            for (i in sheet.lastRowNum downTo 0) {
                val row = sheet.getRow(i)
                if (row != null) sheet.removeRow(row)
            }
            text.split("\n").forEachIndexed { rowIndex, line ->
                val row = sheet.createRow(rowIndex)
                line.split("\t", ignoreCase = false, limit = Int.MAX_VALUE).forEachIndexed { cellIndex, value ->
                    row.createCell(cellIndex).setCellValue(value)
                }
            }
            val output = contentResolver.openOutputStream(uri, "wt")
                ?: throw IllegalArgumentException("Не удалось открыть файл для записи")
            output.use { workbook.write(it) }
        } finally {
            workbook.close()
        }
    }

    private fun queryName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: ""
        }
        return uri.lastPathSegment ?: ""
    }
}
