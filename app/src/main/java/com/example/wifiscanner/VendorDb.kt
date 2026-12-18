package com.example.wifiscanner

object VendorDb {
    // Офлайн-база OUI: первые 3 байта MAC -> производитель
    private val VENDORS = mapOf(
        "A4:83:E7" to "Apple", "00:1A:11" to "Google", "F4:F5:38" to "Google",
        "DC:A6:32" to "Raspberry Pi", "B8:27:EB" to "Raspberry Pi", "E4:5F:01" to "Raspberry Pi",
        "00:1B:63" to "Apple", "3C:22:FB" to "Apple", "F0:18:98" to "Apple",
        "14:99:E2" to "Apple", "6C:19:8F" to "Apple", "D0:03:4B" to "Apple",
        "8C:1D:96" to "Xiaomi", "64:09:80" to "Xiaomi", "C8:58:C0" to "Xiaomi",
        "78:0F:B7" to "Xiaomi", "E8:4A:38" to "Xiaomi", "AC:0A:1F" to "Xiaomi",
        "8C:BE:BE" to "Honor", "1C:57:DC" to "Huawei", "48:E1:91" to "Huawei",
        "34:6B:D3" to "Huawei", "CC:CC:81" to "Huawei", "94:FE:22" to "Huawei",
        "00:1A:2A" to "Samsung", "8C:77:12" to "Samsung", "50:01:BB" to "Samsung",
        "F8:04:2E" to "Samsung", "24:DB:AC" to "Samsung", "A8:05:81" to "Samsung",
        "40:B0:76" to "ASUS", "04:D4:C4" to "ASUS", "AC:9C:FD" to "LG",
        "00:1E:52" to "LG", "00:16:EA" to "Sony", "30:F9:ED" to "Sony",
        "FC:0F:E6" to "Sony", "28:28:5D" to "Sony",
        "C0:25:E9" to "TP-Link", "AC:84:C6" to "TP-Link", "50:C7:BF" to "TP-Link",
        "14:CC:20" to "TP-Link", "30:B5:C2" to "TP-Link", "D8:07:B6" to "TP-Link",
        "08:EA:44" to "TP-Link",
        "00:50:F1" to "Keenetic", "50:FF:5A" to "Keenetic", "9C:3D:CF" to "Keenetic",
        "A0:40:83" to "Keenetic",
        "64:D4:DA" to "Keenetic",
        "00:1C:F0" to "D-Link", "34:08:04" to "D-Link", "B0:C5:54" to "D-Link",
        "2C:F0:5D" to "Xiaomi", "0C:1D:AF" to "Xiaomi",
        "B0:72:BF" to "Intel", "3C:97:0E" to "Intel", "8C:16:45" to "Intel",
        "D4:3D:7E" to "Intel", "E4:BE:ED" to "Intel",
        "84:A9:38" to "Intel", "9C:B6:D0" to "Intel",
        "E8:6A:64" to "Espressif", "5C:CF:7F" to "Espressif", "30:AE:A4" to "Espressif",
        "BC:DD:C2" to "Espressif", "3C:71:BF" to "Espressif",
        "00:1E:E1" to "HP", "F8:BC:12" to "HP", "0C:9A:3C" to "HP",
        "40:B8:9A" to "Dell", "F8:2F:A8" to "Dell", "84:7B:57" to "Dell",
        "44:A8:6C" to "Lenovo", "8C:16:45" to "Intel", "9C:4F:DA" to "Lenovo",
        "2C:30:33" to "Lenovo", "EC:B1:D7" to "Lenovo",
        "98:9E:63" to "Amazon", "44:65:0D" to "Amazon", "F0:F0:A4" to "Amazon",
        "6C:56:97" to "Amazon", "0C:47:3D" to "Amazon",
        "7C:2E:BD" to "Mi Home (ecosystem)", "54:EF:F4" to "Xiaomi",
        "04:CF:8C" to "Xiaomi", "58:2D:34" to "Xiaomi",
        "F0:B4:29" to "Broadlink", "B4:43:0F" to "Netgear",
        "9C:3D:CF" to "Keenetic", "CC:35:3A" to "Netgear",
        "94:10:3E" to "Realme", "48:BF:6B" to "Realme",
        "D0:37:45" to "Realme", "10:46:31" to "OPPO",
        "34:0A:95" to "OPPO", "88:C3:03" to "OnePlus",
        "B4:18:97" to "Nokia", "40:31:3C" to "Nokia",
        "D4:90:9C" to "ITE", "00:17:88" to "Philips Hue",
        "B4:E6:2A" to "Xiaomi", "A4:C1:38" to "Telink (IoT)"
    )

    fun lookup(mac: String): String {
        val p = mac.take(8).uppercase()
        return VENDORS[p] ?: ""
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
