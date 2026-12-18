package com.example.wifiscanner

object CsvUtil {
    /** Защита от формульной инъекции в Excel */
    fun escape(s: String): String =
        if (s.startsWith("=") || s.startsWith("+") || s.startsWith("-") || s.startsWith("@") ||
            s.startsWith("\t")) {
            "'" + s
        } else s

    fun field(s: String): String =
        if (s.contains('"') || s.contains(',') || s.contains('\n') || s.contains(';')) {
            "\"" + s.replace("\"", "\"\"") + "\""
        } else s

    fun toCsv(devices: List<Device>): String {
        val sb = StringBuilder("IP;MAC;Статус;Производитель;Тип;Имя хоста\n")
        for (d in devices) {
            sb.append(field(escape(d.ip))).append(';')
            sb.append(field(escape(d.mac))).append(';')
            sb.append(field(if (d.reachable) "онлайн" else "не в сети")).append(';')
            sb.append(field(escape(if (d.vendor.isEmpty()) "-" else d.vendor))).append(';')
            sb.append(field(escape(if (d.kind.isEmpty()) "-" else d.kind))).append(';')
            sb.append(field(escape(if (d.hostname.isEmpty()) "-" else d.hostname)))
            sb.append('\n')
        }
        return sb.toString()
    }
}
