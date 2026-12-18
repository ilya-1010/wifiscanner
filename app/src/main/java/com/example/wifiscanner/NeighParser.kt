package com.example.wifiscanner

object NeighParser {

    private val MAC_RE = Regex("lladdr\\s+([0-9a-fA-F:]{17})")

    fun isValidIpv4(ip: String): Boolean {
        val parts = ip.split(".")
        if (parts.size != 4) return false
        return parts.all {
            it.isNotEmpty() && it.length <= 3 && it.all { c -> c.isDigit() } &&
                (it.toInt() in 0..255) && (it.length == 1 || !it.startsWith("0"))
        }
    }

    /** Разбор вывода "ip neigh show".
     *  Отбрасываем IPv6, FAILED/INCOMPLETE, свой MAC; дубли по MAC схлопываем,
     *  приоритет у REACHABLE. */
    fun parse(raw: String, ownMac: String? = null): List<Device> {
        val map = LinkedHashMap<String, Device>()
        for (line in raw.lineSequence()) {
            val ip = line.trim().substringBefore(' ').trim()
            val mac = MAC_RE.find(line)?.groupValues?.get(1)?.uppercase() ?: continue
            if (!ip.contains('.')) continue
            if (!isValidIpv4(ip)) continue
            if (ownMac != null && mac.equals(ownMac, ignoreCase = true)) continue
            val reachable = when {
                line.contains("REACHABLE") || line.contains("DELAY") ||
                    line.contains("PROBE") || line.contains("PERMANENT") -> true
                else -> false
            }
            val old = map[mac]
            if (old == null || (reachable && !old.reachable)) {
                map[mac] = Device(ip, mac, reachable, "")
            }
        }
        return map.values.toList()
    }

    /** Свой MAC из вывода "ip link show wlan0" */
    fun ownMac(raw: String): String? =
        Regex("link/ether\\s+([0-9a-fA-F:]{17})").find(raw)?.groupValues?.get(1)?.uppercase()

    /** Подсеть из вывода "ip -4 addr show wlan0": 192.168.1. */
    fun subnet(raw: String): String? {
        val ip = raw.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.startsWith("inet ") }
            ?.substringAfter("inet ")?.substringBefore("/") ?: return null
        if (!isValidIpv4(ip)) return null
        val o = ip.split(".")
        return "${o[0]}.${o[1]}.${o[2]}."
    }
}
