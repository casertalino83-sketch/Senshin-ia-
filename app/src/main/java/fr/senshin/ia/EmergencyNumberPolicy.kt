package fr.senshin.ia

/** Shared, side-effect-free rules for emergency numbers in France. */
internal object EmergencyNumberPolicy {
    private val numbers = setOf(
        "15", "17", "18", "112", "114", "115", "119",
        "191", "196", "197", "116000", "116117"
    )

    fun normalize(value: String): String =
        value.filterIndexed { index, char -> char.isDigit() || (char == '+' && index == 0) }

    fun isEmergency(value: String): Boolean = normalize(value) in numbers

    fun isValidPersonalTestNumber(value: String): Boolean {
        val normalized = normalize(value)
        return normalized.filter(Char::isDigit).length >= 6 && !isEmergency(normalized)
    }
}


/** Short, process-local debounce. A later SOS can always be retried. */
internal class EmergencyTriggerGate(private val duplicateWindowMs: Long = 2_500L) {
    private var lastAcceptedAt = Long.MIN_VALUE

    @Synchronized
    fun accept(nowElapsedMs: Long): Boolean {
        if (lastAcceptedAt != Long.MIN_VALUE && nowElapsedMs >= lastAcceptedAt &&
            nowElapsedMs - lastAcceptedAt < duplicateWindowMs
        ) return false
        lastAcceptedAt = nowElapsedMs
        return true
    }
}
