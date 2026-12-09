package com.netrecon.app.data

object OuiLookup {
    private val ouiMap = mapOf(
        // Ubiquiti
        "00:15:6D" to "Ubiquiti",
        "00:27:22" to "Ubiquiti",
        "04:18:D6" to "Ubiquiti",
        "18:E8:29" to "Ubiquiti",
        "24:5A:4C" to "Ubiquiti",
        "24:A4:3C" to "Ubiquiti",
        "44:D9:E7" to "Ubiquiti",
        "68:72:51" to "Ubiquiti",
        "74:83:C2" to "Ubiquiti",
        "74:AC:B9" to "Ubiquiti",
        "78:8A:20" to "Ubiquiti",
        "80:2A:A8" to "Ubiquiti",
        "B4:FB:E4" to "Ubiquiti",
        "DC:9F:DB" to "Ubiquiti",
        "E0:63:DA" to "Ubiquiti",
        "F0:9F:C2" to "Ubiquiti",
        "FC:EC:DA" to "Ubiquiti",

        // MikroTik
        "00:0C:42" to "MikroTik",
        "08:55:31" to "MikroTik",
        "18:FD:74" to "MikroTik",
        "2C:C8:1B" to "MikroTik",
        "48:8F:5A" to "MikroTik",
        "48:A9:8A" to "MikroTik",
        "4C:5E:0C" to "MikroTik",
        "64:D1:54" to "MikroTik",
        "6C:3B:6B" to "MikroTik",
        "74:4D:28" to "MikroTik",
        "B8:69:F4" to "MikroTik",
        "C4:AD:34" to "MikroTik",
        "CC:2D:E0" to "MikroTik",
        "D4:01:C3" to "MikroTik",
        "D4:CA:6D" to "MikroTik",
        "DC:2C:6E" to "MikroTik",
        "E4:8D:8C" to "MikroTik",

        // Cisco / Meraki
        "00:0A:41" to "Cisco",
        "00:1B:D5" to "Cisco",
        "00:24:14" to "Cisco",
        "00:18:0A" to "Cisco Meraki",
        "0C:8D:DB" to "Cisco Meraki",
        "34:56:FE" to "Cisco Meraki",
        "88:15:44" to "Cisco Meraki",
        "AC:17:C8" to "Cisco Meraki",
        "E0:55:3D" to "Cisco Meraki",
        "F4:CF:E2" to "Cisco",

        // Aruba / HPE
        "00:0B:86" to "Aruba/HPE",
        "00:1A:1E" to "Aruba/HPE",
        "00:24:6C" to "Aruba/HPE",
        "18:64:72" to "Aruba/HPE",
        "20:4C:03" to "Aruba/HPE",
        "24:DE:C6" to "Aruba/HPE",
        "40:E3:D6" to "Aruba/HPE",
        "6C:F3:7F" to "Aruba/HPE",
        "84:D4:7E" to "Aruba/HPE",
        "9C:1C:12" to "Aruba/HPE",
        "AC:A3:1E" to "Aruba/HPE",
        "D8:C7:C8" to "Aruba/HPE",

        // Intelbras
        "00:1A:3F" to "Intelbras",
        "10:C1:72" to "Intelbras",
        "20:0B:C7" to "Intelbras",
        "38:F9:D3" to "Intelbras",
        "40:B0:76" to "Intelbras",
        "58:D5:6E" to "Intelbras",
        "78:44:76" to "Intelbras",
        "A4:2B:B0" to "Intelbras",
        "B8:F0:09" to "Intelbras",
        "C8:3A:35" to "Intelbras",
        "E0:69:95" to "Intelbras",

        // TP-Link
        "00:23:CD" to "TP-Link",
        "14:CC:20" to "TP-Link",
        "18:D6:C7" to "TP-Link",
        "30:B5:C2" to "TP-Link",
        "50:C7:BF" to "TP-Link",
        "54:AF:97" to "TP-Link",
        "60:E3:27" to "TP-Link",
        "74:DA:88" to "TP-Link",
        "98:DA:C4" to "TP-Link",
        "A0:F3:C1" to "TP-Link",
        "B0:BE:76" to "TP-Link",
        "C0:25:E9" to "TP-Link",
        "D8:07:B6" to "TP-Link",
        "E8:94:F6" to "TP-Link",
        "F4:F2:6D" to "TP-Link",

        // Huawei
        "00:18:82" to "Huawei",
        "00:46:4B" to "Huawei",
        "04:F9:38" to "Huawei",
        "28:31:52" to "Huawei",
        "48:46:FB" to "Huawei",
        "54:89:98" to "Huawei",
        "70:72:3C" to "Huawei",
        "88:E3:AB" to "Huawei",
        "AC:E2:15" to "Huawei",
        "D4:6A:A8" to "Huawei",
        "F4:DC:F9" to "Huawei",

        // Ruckus / Fortinet / Juniper / D-Link
        "00:13:92" to "Ruckus",
        "58:93:96" to "Ruckus",
        "C4:10:8A" to "Ruckus",
        "F0:B0:52" to "Ruckus",
        "00:09:0F" to "Fortinet",
        "70:4C:A5" to "Fortinet",
        "90:6C:AC" to "Fortinet",
        "E8:ED:F3" to "Fortinet",
        "00:05:85" to "Juniper",
        "2C:6B:F5" to "Juniper",
        "00:1B:11" to "D-Link",
        "1C:7E:E5" to "D-Link",
        "B8:A3:86" to "D-Link",

        // Common Client Vendors (Apple, Samsung, Dell, Raspberry Pi, Espressif)
        "00:1C:B3" to "Apple",
        "3C:15:C2" to "Apple",
        "AC:BC:32" to "Apple",
        "F0:18:98" to "Apple",
        "00:16:32" to "Samsung",
        "38:AA:3C" to "Samsung",
        "A0:82:1F" to "Samsung",
        "B8:27:EB" to "Raspberry Pi",
        "DC:A6:32" to "Raspberry Pi",
        "E4:5F:01" to "Raspberry Pi",
        "24:6F:28" to "Espressif IoT",
        "30:AE:A4" to "Espressif IoT",
        "00:14:22" to "Dell",
        "F8:B1:56" to "Dell"
    )

    fun lookup(mac: String?): String {
        if (mac.isNullOrBlank() || mac.startsWith("--") || mac == "02:00:00:00:00:00") {
            return "Privado/Desconhecido"
        }
        val normalized = mac.trim().uppercase().replace("-", ":")
        val prefix = normalized.take(8)
        ouiMap[prefix]?.let { return it }

        // Check locally administered bit (random MAC on modern devices)
        val firstByte = normalized.take(2).toIntOrNull(16)
        if (firstByte != null && (firstByte and 0x02) != 0) {
            return "MAC Aleatório (LAA)"
        }
        return "Fabricante OUI $prefix"
    }
}
