package ru.vovaoffice.reader

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.Typeface
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.apache.poi.ss.usermodel.WorkbookFactory
import org.apache.poi.ss.usermodel.Workbook
import org.apache.poi.ss.usermodel.DataFormatter

class MainActivity : Activity() {
    private lateinit var editor: EditText
    private lateinit var status: TextView
    private val pickCode = 701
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
        }
        val mark = TextView(this).apply {
            text = "VO"
            gravity = android.view.Gravity.CENTER
            setTextColor(Color.WHITE)
            textSize = 42f
            typeface = Typeface.DEFAULT_BOLD
            setBackgroundColor(Color.rgb(34, 91, 160))
            elevation = dp(8).toFloat()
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
        }
        splash.addView(name)
        val tagline = TextView(this).apply {
            text = "Работа с документами"
            setTextColor(Color.rgb(160, 190, 225))
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
        }
        splash.addView(tagline)
        setContentView(splash)
        Handler(Looper.getMainLooper()).postDelayed({ buildUi() }, 1400)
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
        }
        val subtitle = TextView(this).apply {
            text = "Редактор Word и Excel • Fold Edition"
            setTextColor(Color.DKGRAY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(4), 0, dp(10))
        }
        val open = Button(this).apply {
            text = "ОТКРЫТЬ ФАЙЛ"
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
        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val copy = Button(this).apply {
            text = "КОПИРОВАТЬ"
            setOnClickListener { copyText() }
        }
        val paste = Button(this).apply {
            text = "ВСТАВИТЬ"
            setOnClickListener { pasteText() }
        }
        val save = Button(this).apply {
            text = "СОХРАНИТЬ"
            setOnClickListener { saveDocument() }
        }
        actions.addView(copy, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(paste, LinearLayout.LayoutParams(0, dp(48), 1f))
        actions.addView(save, LinearLayout.LayoutParams(0, dp(48), 1f))
        status = TextView(this).apply {
            text = "Открой DOCX или XLSX. Нажми на текст, чтобы исправлять его. Можно выделять, копировать и вставлять."
            setTextColor(Color.rgb(65, 75, 90))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setPadding(0, dp(8), 0, dp(8))
        }
        editor = PageEditText(this).apply {
            setTextColor(Color.rgb(25, 35, 50))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding(dp(34), dp(42), dp(34), dp(42))
            gravity = android.view.Gravity.TOP or android.view.Gravity.START
            setBackgroundColor(Color.TRANSPARENT)
            inputType = android.text.InputType.TYPE_CLASS_TEXT or
                android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            isVerticalScrollBarEnabled = true
            setText("Текст документа появится здесь.\n\nНажми «ОТКРЫТЬ ФАЙЛ», чтобы начать.")
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(Color.rgb(231, 235, 242))
            clipToPadding = false
            addView(editor, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(open, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))
        root.addView(actions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(50)))
        root.addView(status)
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
    }

    private inner class PageEditText(context: Context) : EditText(context) {
        private val pagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(215, 221, 230) }

        override fun onDraw(canvas: Canvas) {
            val pageWidth = (width - paddingLeft - paddingRight + dp(68)).coerceAtLeast(dp(240)).toFloat()
            val pageHeight = pageWidth * 1.4142f
            val gap = dp(18).toFloat()
            val left = dp(8).toFloat()
            val right = width - dp(8).toFloat()
            val total = (height + pageHeight + gap).toInt()
            canvas.drawColor(Color.rgb(231, 235, 242))
            var top = 0f
            while (top < total) {
                val rect = RectF(left + dp(2), top + dp(2), right, top + pageHeight)
                canvas.drawRoundRect(RectF(rect.left + dp(2), rect.top + dp(3), rect.right + dp(2), rect.bottom + dp(3)), dp(2).toFloat(), dp(2).toFloat(), shadowPaint)
                canvas.drawRect(rect, pagePaint)
                top += pageHeight + gap
            }
            super.onDraw(canvas)
        }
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
                            editor.setText(result.getOrNull())
                            status.text = "$currentName открыт. Исправляй текст, затем нажми «СОХРАНИТЬ»."
                        } else {
                            status.text = "Не удалось открыть файл: ${result.exceptionOrNull()?.message}"
                        }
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
        val uri = currentUri
        if (uri == null) {
            Toast.makeText(this, "Сначала открой документ", Toast.LENGTH_SHORT).show()
            return
        }
        if (currentType == "doc") {
            Toast.makeText(this, "Сохрани DOC как DOCX, чтобы редактировать его здесь", Toast.LENGTH_LONG).show()
            return
        }
        status.text = "Сохраняю изменения…"
        val text = editor.text.toString()
        Thread {
            val result = runCatching {
                when (currentType) {
                    "docx" -> saveWord(uri, text)
                    "xlsx", "xls" -> saveExcel(uri, text)
                    else -> throw IllegalArgumentException("Этот формат пока не поддерживается для сохранения")
                }
            }
            runOnUiThread {
                if (result.isSuccess) {
                    status.text = "Изменения сохранены в $currentName."
                    Toast.makeText(this, "Файл сохранён", Toast.LENGTH_SHORT).show()
                } else {
                    status.text = "Ошибка сохранения: ${result.exceptionOrNull()?.message}"
                    Toast.makeText(this, "Не удалось сохранить файл", Toast.LENGTH_LONG).show()
                }
            }
        }.start()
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
