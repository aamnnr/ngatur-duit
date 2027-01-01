package com.aamnnr.duitku.notif

/** Menentukan aplikasi mana yang notifikasinya boleh dibaca. Kotlin murni agar mudah diuji. */
object FinanceApps {
    /** Pola nama aplikasi di HP → nama sumber. Dipakai bila alamat paketnya belum ada di daftar. */
    private val brands: List<Pair<Regex, String>> = listOf(
        """\bblu\b.*\bbca\b|^blu$""" to "blu",
        """\bbca\b|^mybca\b|^sakuku\b""" to "BCA",
        """\bbrimo\b|^bri\b""" to "BRI",
        """\bwondr\b|\bbni\b""" to "BNI",
        """\blivin\b|\bbank mandiri\b""" to "Mandiri",
        """\bbyond\b.*\bbsi\b|\bbsi\b""" to "BSI",
        """\bbtn\b""" to "BTN",
        """\bocto\b|\bcimb\b""" to "CIMB",
        """\bpermata(?:bank|mobile| me)?\b""" to "Permata",
        """\bdanamon\b|^d-bank\b""" to "Danamon",
        """\bocbc\b""" to "OCBC",
        """\bpanin""" to "Panin",
        """\bmaybank|^m2u\b""" to "Maybank",
        """\bbank mega\b|^m-smile\b""" to "Mega",
        """\bdigibank\b""" to "digibank",
        """^tmrw\b|\buob\b""" to "UOB",
        """\bmuamalat\b""" to "Muamalat",
        """\bsimobi""" to "Sinarmas",
        """\bbjb\b""" to "bjb",
        """\bjakone\b|\bbank dki\b|\bbank jakarta\b""" to "Bank Jakarta",
        """\bjenius\b""" to "Jenius",
        """^(?:bank )?jago\b""" to "Jago",
        """\bseabank\b""" to "SeaBank",
        """\bneobank\b|\bbank neo\b|^neo\+?$""" to "Neo",
        """\ballo bank\b|^allo$""" to "Allo",
        """^krom\b""" to "Krom",
        """\bsuperbank\b""" to "Superbank",
        """\bbank saqu\b|^saqu$""" to "Saqu",
        """\bline bank\b""" to "LINE Bank",
        """\bbank raya\b|^raya$""" to "Raya",
        """\bhibank\b""" to "hibank",
        """\bgopay\b""" to "GoPay",
        """^dana\b(?! pensiun| darurat)""" to "DANA",
        """\bshopeepay\b""" to "ShopeePay",
        """^ovo\b""" to "OVO",
        """\blinkaja\b""" to "LinkAja",
        """\bastrapay\b""" to "AstraPay",
        """^doku\b""" to "DOKU",
        """^i\.?saku\b""" to "i.saku",
        """^flip$""" to "Flip",
    ).map { (p, n) -> Regex("(?i)$p") to n }

    /** Nama sumber bila aplikasi ini dikenal dari alamat paket atau namanya; null bila bukan aplikasi keuangan yang dikenal. */
    fun knownName(packageName: String, label: String?): String? =
        NotificationParser.SOURCES[packageName]
            ?: label?.trim()?.let { l -> brands.firstOrNull { it.first.containsMatchIn(l) }?.second }

    /** Nama sumber bila notifikasinya boleh dibaca. Pilihan pengguna ([choices]) mengalahkan daftar bawaan. */
    fun sourceFor(packageName: String, label: String?, choices: Map<String, Boolean>): String? {
        val known = knownName(packageName, label)
        if (!(choices[packageName] ?: (known != null))) return null
        return known ?: label?.trim()?.ifEmpty { null } ?: packageName
    }

    fun encode(choices: Map<String, Boolean>): String = choices.entries.joinToString("\n") { "${it.key}=${if (it.value) 1 else 0}" }

    fun decode(raw: String?): Map<String, Boolean> = raw.orEmpty().lines().mapNotNull { line ->
        val i = line.lastIndexOf('=')
        if (i <= 0) null else line.substring(0, i) to (line.substring(i + 1) == "1")
    }.toMap()
}
