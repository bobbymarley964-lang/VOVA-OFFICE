package ru.vovaoffice.reader

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.net.Uri
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Typeface
import android.graphics.Color
import android.util.TypedValue
import org.apache.poi.xwpf.usermodel.XWPFDocument
import org.apache.poi.xssf.usermodel.XSSFWorkbook
import org.apache.poi.hwpf.HWPFDocument
import org.apache.poi.hssf.usermodel.HSSFWorkbook
import java.io.BufferedInputStream

class MainActivity : Activity() {
    private lateinit var content: TextView
    private val pickCode = 701
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(12))
            setBackgroundColor(Color.rgb(246, 248, 252))
        }
        val title = TextView(this).apply {
            text = "ВОВА ОФИС"
            setTextColor(Color.rgb(16, 24, 40))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 27f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val subtitle = TextView(this).apply {
            text = "Чтение Word и Excel • Fold Edition"
            setTextColor(Color.DKGRAY)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            setPadding(0, dp(4), 0, dp(14))
        }
        val open = Button(this).apply {
            text = "ОТКРЫТЬ ДОКУМЕНТ"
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
                }
                startActivityForResult(i, pickCode)
            }
        }
        content = TextView(this).apply {
            text = "Выбери файл Word или Excel на телефоне.\n\nПоддерживаются DOC, DOCX, XLS и XLSX. Содержимое отображается в текстовом виде; сложная вёрстка, изображения и формулы могут отображаться не так, как в Microsoft Office."
            setTextColor(Color.rgb(35, 45, 60))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setPadding(dp(14), dp(14), dp(14), dp(14))
        }
        val scroll = ScrollView(this).apply {
            addView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        root.addView(title)
        root.addView(subtitle)
        root.addView(open, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(54)))
        root.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f).apply { topMargin = dp(14) })
        setContentView(root)
    }

    @Deprecated("Deprecated in Android API but widely supported")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == pickCode && resultCode == Activity.RESULT_OK) {
            data?.data?.let { uri ->
                content.text = "Открываю файл…"
                Thread {
                    val result = runCatching { readDocument(uri) }.getOrElse { "Не удалось прочитать файл: ${it.message}" }
                    runOnUiThread { content.text = result }
                }.start()
            }
        }
    }

    private fun readDocument(uri: Uri): String {
        val name = queryName(uri).lowercase()
        val input = contentResolver.openInputStream(uri)
            ?: throw IllegalArgumentException("Не удалось открыть файл")

        return BufferedInputStream(input).use { stream ->
            when {
                name.endsWith(".docx") -> {
                    val document = XWPFDocument(stream)
                    try {
                        document.paragraphs.map { paragraph -> paragraph.text }
                            .joinToString(separator = "\n")
                    } finally {
                        document.close()
                    }
                }
                name.endsWith(".doc") -> {
                    val document = HWPFDocument(stream)
                    try {
                        document.range.text
                    } finally {
                        document.close()
                    }
                }
                name.endsWith(".xlsx") -> {
                    val workbook = XSSFWorkbook(stream)
                    try { workbookText(workbook) } finally { workbook.close() }
                }
                name.endsWith(".xls") -> {
                    val workbook = HSSFWorkbook(stream)
                    try { workbookText(workbook) } finally { workbook.close() }
                }
                else -> "Формат не распознан. Выбери файл DOC, DOCX, XLS или XLSX."
            }
        }
    }

    private fun workbookText(wb: org.apache.poi.ss.usermodel.Workbook): String {
        val out = StringBuilder()
        val formatter = org.apache.poi.ss.usermodel.DataFormatter()
        for (sheet in wb) {
            out.append("ЛИСТ: ").append(sheet.sheetName).append("\n\n")
            for (row in sheet) {
                val cells = (0 until row.lastCellNum.coerceAtLeast(0)).map { idx -> formatter.formatCellValue(row.getCell(idx)) }
                out.append(cells.joinToString("   |   ")).append('\n')
            }
            out.append("\n------------------------------\n\n")
        }
        return out.toString().ifBlank { "В книге нет данных." }
    }

    private fun queryName(uri: Uri): String {
        contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) return c.getString(0) ?: ""
        }
        return uri.lastPathSegment ?: ""
    }
}
