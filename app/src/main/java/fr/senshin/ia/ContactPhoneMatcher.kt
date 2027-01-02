package fr.senshin.ia

/** Normalizes French national and E.164 contact-number formats for reliable matching. */
internal object ContactPhoneMatcher {
    fun normalize(raw: String): String {
        val compact = raw.trim().replace(Regex("[^0-9+]"), "")
        val digits = compact.filter(Char::isDigit)
        if (digits.isBlank()) return ""
        val frenchInternational = compact.startsWith("+33") || digits.startsWith("0033") ||
            (digits.startsWith("33") && digits.length in 11..12)
        if (frenchInternational) {
            val national = when {
                digits.startsWith("0033") -> digits.drop(4)
                digits.startsWith("33") -> digits.drop(2)
                else -> digits
            }
            return when {
                national.startsWith("0") && national.length == 10 -> national
                national.length == 9 -> "0$national"
                else -> digits
            }
        }
        if (digits.startsWith("00") && digits.length > 4) return digits.drop(2)
        return digits
    }
    fun matches(first: String, second: String): Boolean {
        val left = normalize(first)
        val right = normalize(second)
        return left.isNotBlank() && left == right
    }
}
