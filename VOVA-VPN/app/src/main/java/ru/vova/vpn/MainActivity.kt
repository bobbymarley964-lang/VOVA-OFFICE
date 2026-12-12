package ru.vova.vpn

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.VpnService
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.wireguard.android.backend.GoBackend
import com.wireguard.android.backend.Tunnel
import com.wireguard.config.Config
import java.io.BufferedReader
import java.io.File
import java.io.StringReader
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var backend: GoBackend
    private lateinit var status: TextView
    private lateinit var profileInfo: TextView
    private lateinit var connectButton: Button
    private var config: Config? = null
    private var isUp = false
    private var pendingConnect = false

    private val tunnel = object : Tunnel {
        override fun getName() = "vova-vpn"
        override fun onStateChange(newState: Tunnel.State) {
            runOnUiThread {
                isUp = newState == Tunnel.State.UP
                renderState()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        backend = GoBackend(this)
        loadSavedConfig()
        buildScreen()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 42, 28, 28)
            setBackgroundColor(Color.rgb(8, 15, 32))
        }
        root.addView(TextView(this).apply {
            text = "V"
            textSize = 42f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(28, 65, 130))
        }, LinearLayout.LayoutParams(92, 92).apply { bottomMargin = 18 })
        root.addView(label("VOVA VPN", 28f, Color.WHITE, true))
        root.addView(label("Личное защищённое соединение", 14f, Color.LTGRAY))
        status = label("Не подключено", 20f, Color.rgb(255, 190, 90), true)
        root.addView(status, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = 54; bottomMargin = 12
        })
        profileInfo = label("", 13f, Color.LTGRAY)
        root.addView(profileInfo)
        connectButton = Button(this).apply {
            text = "ПОДКЛЮЧИТЬ"
            setOnClickListener { connect() }
        }
        root.addView(connectButton, LinearLayout.LayoutParams(-1, 58).apply {
            topMargin = 34; bottomMargin = 12
        })
        root.addView(Button(this).apply {
            text = "Импортировать конфигурацию"
            setOnClickListener { chooseConfig() }
        }, LinearLayout.LayoutParams(-1, 54))
        root.addView(Button(this).apply {
            text = "Отключить"
            setOnClickListener { disconnect() }
        }, LinearLayout.LayoutParams(-1, 54).apply { topMargin = 8 })
        root.addView(label(
            "Нужен личный файл WireGuard (.conf) от вашего VPN-сервера. " +
            "Эта сборка поддерживает стандартный WireGuard; AmneziaWG пока не поддерживается.",
            12f, Color.rgb(170, 184, 207)
        ), LinearLayout.LayoutParams(-1, -2).apply { topMargin = 28 })
        setContentView(root)
        renderState()
    }

    private fun label(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            gravity = Gravity.CENTER
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }

    private fun chooseConfig() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "text/*"
        }
        startActivityForResult(intent, REQUEST_CONFIG)
    }

    @Deprecated("Legacy result API used for broad Android compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIG && resultCode == RESULT_OK) {
            val uri = data?.data ?: return
            try {
                val text = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Не удалось прочитать файл")
                config = Config.parse(BufferedReader(StringReader(text)))
                // Saved only in app-private storage; no credentials are committed to GitHub.
                File(filesDir, "profile.conf").writeText(text)
                renderState()
            } catch (e: Exception) {
                status.text = "Ошибка конфигурации: ${e.message ?: "неверный файл"}"
            }
        } else if (requestCode == REQUEST_VPN_PERMISSION && resultCode == RESULT_OK && pendingConnect) {
            pendingConnect = false
            config?.let { startTunnel(it) }
        } else if (requestCode == REQUEST_VPN_PERMISSION) {
            pendingConnect = false
            status.text = "Разрешение VPN не предоставлено"
        }
    }

    private fun loadSavedConfig() {
        try {
            val file = File(filesDir, "profile.conf")
            if (file.exists()) config = Config.parse(BufferedReader(StringReader(file.readText())))
        } catch (_: Exception) { config = null }
    }

    private fun connect() {
        val selected = config
        if (selected == null) {
            status.text = "Сначала импортируйте файл .conf"
            return
        }
        val permission = VpnService.prepare(this)
        if (permission != null) {
            pendingConnect = true
            startActivityForResult(permission, REQUEST_VPN_PERMISSION)
        } else startTunnel(selected)
    }

    private fun startTunnel(selected: Config) {
        status.text = "Подключение…"
        worker.execute {
            try {
                backend.setState(tunnel, Tunnel.State.UP, selected)
                runOnUiThread { renderState() }
            } catch (e: Exception) {
                runOnUiThread { status.text = "Ошибка подключения: ${e.message ?: "VPN backend"}" }
            }
        }
    }

    private fun disconnect() {
        worker.execute {
            try { backend.setState(tunnel, Tunnel.State.DOWN, null) }
            catch (e: Exception) {
                runOnUiThread { status.text = "Ошибка отключения: ${e.message}" }
            }
        }
    }

    private fun renderState() {
        if (!::status.isInitialized) return
        if (isUp) {
            status.text = "Защищённое соединение активно"
            status.setTextColor(Color.rgb(90, 220, 150))
            connectButton.text = "ПОДКЛЮЧЕНО"
        } else {
            status.text = if (config == null) "Добавьте конфигурацию сервера" else "Готово к подключению"
            status.setTextColor(Color.rgb(255, 190, 90))
            connectButton.text = "ПОДКЛЮЧИТЬ"
        }
        profileInfo.text = if (config == null) "Сервер не настроен" else "Профиль WireGuard сохранён на устройстве"
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }

    companion object {
        private const val REQUEST_CONFIG = 1001
        private const val REQUEST_VPN_PERMISSION = 1002
    }
}
