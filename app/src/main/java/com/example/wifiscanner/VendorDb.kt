package com.example.wifiscanner

import android.content.Context

object VendorDb {
    private val vendors = HashMap<String, String>()
    private val fallback = mapOf(
        "CC:2D:E0" to "MikroTik", "48:8F:5A" to "MikroTik", "64:D1:54" to "MikroTik",
        "94:DB:C9" to "AzureWave", "F4:39:09" to "HP", "00:E0:4C" to "Realtek",
        "A4:83:E7" to "Apple", "F0:18:98" to "Apple", "64:09:80" to "Xiaomi",
        "1C:57:DC" to "Huawei", "00:1A:2A" to "Samsung", "40:B0:76" to "ASUS",
        "A4:C1:38" to "Telink (IoT)"
    )
    @Volatile private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            try {
                context.assets.open("oui.txt").bufferedReader().useLines { lines ->
                    val re = Regex("^\\s*([0-9A-F]{2}-[0-9A-F]{2}-[0-9A-F]{2})\\s+\\(hex\\)\\s+(.+)$")
                    for (line in lines) {
                        val m = re.find(line) ?: continue
                        val oui = m.groupValues[1].replace('-', ':')
                        val name = m.groupValues[2].trim()
                        if (!vendors.containsKey(oui)) vendors[oui] = name
                    }
                }
            } catch (_: Exception) { }
            loaded = true
        }
    }

    fun lookup(mac: String): String {
        val p = mac.take(8).uppercase()
        return vendors[p] ?: fallback[p] ?: ""
    }

    /** Модель по имени устройства (если владелец не отключил вещание имени) */
    fun modelName(hostname: String, vendor: String): String {
        val h = hostname.lowercase().replace('_', ' ').replace('-', ' ')
        return when {
            h.contains("redmi note") -> "Redmi Note"
            h.contains("redmi") -> "Redmi"
            h.contains("poco") -> "POCO"
            h.contains("galaxy watch") -> "Samsung Galaxy Watch"
            h.contains("galaxy") -> "Samsung Galaxy"
            h.contains("pixel") -> "Google Pixel"
            h.contains("iphone") -> "iPhone"
            h.contains("ipad") -> "iPad"
            h.contains("macbook pro") -> "MacBook Pro"
            h.contains("macbook") -> "MacBook"
            h.contains("thinkpad") -> "Lenovo ThinkPad"
            h.contains("ideapad") -> "Lenovo IdeaPad"
            h.contains("bravia") -> "Sony Bravia"
            h.contains("mi box") || h.contains("mibox") -> "Xiaomi Mi Box"
            h.contains("android tv") || h.contains("chromecast") -> "Android TV"
            h.contains("yandex") || h.contains("alice") || h.contains("алиса") -> "Яндекс Станция"
            h.contains("apple watch") || h.contains("watch") -> "Apple Watch"
            h.contains("airpods") -> "AirPods"
            h.contains("echo") || h.contains("alexa") -> "Amazon Echo"
            h.contains("homepod") -> "HomePod"
            h.contains("honor") -> "Honor"
            h.contains("huawei") -> "Huawei"
            h.contains("hp") && vendor.contains("HP", ignoreCase = true) -> "HP"
            h.contains("desk") || h.contains("laptop") || h.contains("pc") -> "ПК (Windows)"
            else -> ""
        }
    }

    /** Тип устройства по имени хоста и производителю */
    fun guessKind(hostname: String, vendor: String): String {
        val h = hostname.lowercase()
        val v = vendor.lowercase()
        return when {
            h.contains("iphone") || h.contains("android") || h.contains("pixel") ||
                h.contains("galaxy s") || h.contains("redmi") || h.contains("poco") ||
                h.contains("mi ") || h.contains("nova") || h.contains("phone") -> "\ud83d\udcf1 Телефон"
            h.contains("macbook") || h.contains("pc") || h.contains("desktop") ||
                h.contains("laptop") || h.contains("notebook") || h.contains("imac") ||
                v == "intel" || v == "hp" || v == "dell" || v == "lenovo" -> "\ud83d\udcbb Компьютер"
            h.contains("tv") || h.contains("tcl") || h.contains("philips") ||
                h.contains("bravia") || v == "sony" -> "\ud83d\udcfa ТВ"
            h.contains("camera") || h.contains("cam") || h.contains("webcam") -> "\ud83d\udcf7 Камера"
            h.contains("watch") || h.contains("band") || h.contains("fit") -> "\u231a Носимое"
            v == "espressif" || v.contains("iot") || v == "philips hue" ||
                v.contains("telink") || v.contains("broadlink") -> "\ud83d\udca1 IoT"
            else -> "\u2753 Устройство"
        }
    }
}
