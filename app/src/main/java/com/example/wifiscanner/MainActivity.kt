package com.example.wifiscanner

import android.content.Intent
import android.os.Bundle
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.text.Editable
import android.text.TextWatcher
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import java.net.InetAddress

class MainActivity : AppCompatActivity() {

    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private val allDevices = mutableListOf<Device>()
    private lateinit var adapter: DeviceAdapter
    private lateinit var status: TextView
    private lateinit var btnScan: Button
    private var scanning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        VendorDb.init(applicationContext)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        status = findViewById(R.id.status)
        btnScan = findViewById(R.id.btnScan)
        val recycler = findViewById<RecyclerView>(R.id.recycler)
        adapter = DeviceAdapter(allDevices)
        recycler.layoutManager = LinearLayoutManager(this)
        recycler.adapter = adapter

        btnScan.setOnClickListener { onScan() }
        findViewById<Button>(R.id.btnExport).setOnClickListener { onExport() }

        findViewById<EditText>(R.id.search).addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { adapter.filter(s?.toString() ?: "") }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })

        Shizuku.addBinderReceivedListenerSticky { runOnUiThread { updateStatus() } }
        Shizuku.addBinderDeadListener { runOnUiThread { updateStatus() } }
        Shizuku.addRequestPermissionResultListener(permListener)
        updateStatus()
    }

    private val permListener = Shizuku.OnRequestPermissionResultListener { _, _ -> updateStatus() }
    override fun onDestroy() {
        scope.cancel()
        runCatching { Shizuku.removeRequestPermissionResultListener(permListener) }
        super.onDestroy()
    }

    // ---------- Shizuku ----------

    private fun binderAlive(): Boolean =
        runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    private fun hasPermission(): Boolean =
        runCatching { Shizuku.checkSelfPermission() == android.content.pm.PackageManager.PERMISSION_GRANTED }.getOrDefault(false)

    private fun updateStatus() {
        status.text = when {
            !binderAlive() -> "Shizuku не запущен — открой приложение Shizuku и запусти сервер (root или беспроводная отладка)"
            hasPermission() -> "Shizuku: доступ есть. Нажми «Сканировать»"
            else -> "Shizuku: нужно разрешение — нажми «Сканировать» и подтверди"
        }
    }

    // ---------- Scan ----------

    private fun onScan() {
        if (scanning) return
        if (!binderAlive()) {
            toast("Установи и запусти Shizuku (Google Play), затем повтори")
            return
        }
        if (!hasPermission()) {
            runCatching { Shizuku.requestPermission(REQUEST_CODE) }
                .onFailure { toast("Shizuku недоступен: ${it.message}") }
            return
        }
        scanning = true
        btnScan.isEnabled = false
        status.text = "Сканирую…"

        scope.launch {
            try {
                val result = withContext(Dispatchers.IO) { runScan() }
                allDevices.clear()
                allDevices.addAll(result)
                adapter.refilter()
                status.text = "Найдено устройств: ${result.size} • VPN: ${if (vpnActive()) "вкл" else "выкл"}"
            } catch (e: Exception) {
                status.text = "Ошибка: ${e.message}"
            }
            scanning = false
            btnScan.isEnabled = true
        }
    }

    private fun runScan(): List<Device> {
        val linkInfo = runShell("ip link show wlan0")
        val ownMac = NeighParser.ownMac(linkInfo)
        val subnet = NeighParser.subnet(runShell("ip -4 addr show wlan0")) ?: "192.168.1."

        // Пинг-свип: заставляем «молчаливые» устройства появиться в таблице соседей
        val sweep = (1..254).map { last ->
            Thread {
                runCatching { InetAddress.getByName("$subnet$last").isReachable(300) }
            }.also { it.isDaemon = true; it.start() }
        }
        sweep.forEach { it.join(80) } // ждем каждый поток максимум 80 мс

        Thread.sleep(800) // даём системе обновить таблицу

        val devices = NeighParser.parse(runShell("ip neigh show"), ownMac)

        // Классификация: шлюз и рандомизированные MAC
        devices.forEach { d ->
            val first = d.mac.split(":").firstOrNull()?.toIntOrNull(16) ?: 0
            d.kind = when {
                d.ip.endsWith(".1") -> "Роутер (шлюз)"
                (first and 0x02) != 0 -> "Телефон (случайный MAC)"
                else -> "Устройство"
            }
        }

        // Имена хостов: параллельно, таймаут на всё
        kotlinx.coroutines.runBlocking {
            val jobs = devices.map { d ->
                launch(Dispatchers.IO) {
                    runCatching {
                        val name = InetAddress.getByName(d.ip).hostName
                        if (name != d.ip) d.hostname = name
                    }
                }
            }
            withTimeoutOrNull(10_000) { jobs.joinAll() }
        }

        devices.forEach { it.vendor = VendorDb.lookup(it.mac); it.model = VendorDb.modelName(it.hostname, it.vendor); val g = VendorDb.guessKind(it.hostname, it.vendor); if (g.isNotBlank() && !g.endsWith("Устройство")) it.kind = g }

        devices.forEach { d -> val b = d.mac.split(":").firstOrNull()?.toIntOrNull(16) ?: 0; d.kind = when { d.ip.endsWith(".1") -> "Роутер (шлюз)"; (b and 0x02) != 0 -> "Телефон (случайный MAC)"; else -> d.kind } }
        val ownIp = devices.firstOrNull()?.ip
        return devices.sortedWith(
            compareBy<Device> { it.reachable.not() }
                .thenBy { it.ip.split(".").lastOrNull()?.toIntOrNull() ?: 999 }
        )
    }

    private fun vpnActive(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        return cm.allNetworks.any { n ->
            val caps = cm.getNetworkCapabilities(n)
            caps != null && caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)
        }
    }
    private fun runShell(cmd: String): String = try {
        val p = Shizuku.newProcess(arrayOf("sh", "-c", cmd), null, null)
        val reader = BufferedReader(InputStreamReader(p.inputStream))
        val out = StringBuilder()
        val t = Thread {
            runCatching {
                reader.useLines { lines -> lines.forEach { out.append(it).append("\n") } }
            }
        }
        t.isDaemon = true
        t.start()
        t.join(10_000)
        if (t.isAlive) p.destroy()
        out.toString()
    } catch (e: Exception) {
        ""
    }

    // ---------- Export ----------

    private fun onExport() {
        if (allDevices.isEmpty()) { toast("Сначала просканируй сеть"); return }
        val file = File(cacheDir, "wifi_devices.csv")
        file.writeText(CsvUtil.toCsv(allDevices))
        val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { startActivity(Intent.createChooser(intent, "Экспорт CSV")) }
            .onFailure { toast("Не удалось открыть выбор приложения") }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    companion object { private const val REQUEST_CODE = 101 }
}
