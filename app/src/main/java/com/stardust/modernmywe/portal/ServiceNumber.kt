package com.stardust.modernmywe.portal

/**
 * What the portal can tell from the number alone.
 *
 * The portal asks a landline which service it is on (WE OneHome, LandLine or Internet) and never
 * asks a mobile: its own page shows the service-type control for every number that does not start
 * with 01 once it is eight digits long, and shows nothing at all for one that does. That rule is
 * the portal's, checked against the live page, and it is the reason the app never opens the
 * service-type control for a mobile.
 */
enum class LineKind {
    /** A mobile: eleven digits, starting 01. The portal's form has no service type for it. */
    Mobile,

    /** A landline or home line: the portal asks which service it is on. */
    Landline,

    /** Not enough digits yet to say, so nothing is asked and nothing is looked up. */
    Incomplete,
}

object ServiceNumbers {

    const val MAX_DIGITS = 11

    /**
     * The digits the user typed, with the separators people use dropped. A number pasted in its
     * international form is put back into the local one the portal's own field asks for:
     * +20 100 000 0000 is 01000000000.
     */
    fun digits(raw: String): String {
        val d = raw.filter { it.isDigit() }
        if (d.length == 12 && d.startsWith("20")) return "0" + d.substring(2)
        return d.take(MAX_DIGITS)
    }

    fun kind(raw: String): LineKind {
        val d = digits(raw)
        return when {
            d.length < 8 -> LineKind.Incomplete
            d.startsWith("01") -> LineKind.Mobile
            else -> LineKind.Landline
        }
    }

    /** Whether the number is long enough to send at all. */
    fun complete(raw: String): Boolean = kind(raw) != LineKind.Incomplete

    /**
     * The page's own options, kept in its own order and words, with the two things that are never a
     * service type removed: a blank entry, and an entry that is only digits (a line number). The
     * app shows exactly what the page offers, and refuses to show a number where a service goes.
     */
    fun options(raw: List<String>): List<String> {
        val out = LinkedHashSet<String>()
        for (item in raw) {
            val text = item.replace(Regex("\\s+"), " ").trim()
            if (text.isEmpty()) continue
            if (text.all { it.isDigit() || it == ' ' || it == '+' || it == '-' || it == '(' || it == ')' }) continue
            out.add(text)
        }
        return out.toList()
    }
}
