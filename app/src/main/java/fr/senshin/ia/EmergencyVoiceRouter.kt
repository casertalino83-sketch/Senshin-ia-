package fr.senshin.ia

/**
 * Deterministic routing for explicit French emergency-service voice commands.
 * This resolver intentionally runs before address-book contact matching.
 */
internal data class EmergencyCallTarget(
    val number: String,
    val label: String,
    val command: String
)

internal object EmergencyVoiceRouter {
    private val commandPrefixes = listOf(
        "je voudrais que tu appelles ",
        "je veux que tu appelles ",
        "je souhaite que tu appelles ",
        "est ce que tu pourrais appeler ",
        "est ce que tu peux appeler ",
        "je voudrais surtout appeler ",
        "je veux surtout appeler ",
        "je voudrais appeler ",
        "je souhaite appeler ",
        "j aimerais appeler ",
        "je veux appeler ",
        "je veux contacter ",
        "je voudrais contacter ",
        "je souhaite contacter ",
        "peux tu appeler ",
        "pourrais tu appeler ",
        "tu peux appeler ",
        "appelle moi ",
        "appel moi ",
        "appelle ",
        "appel ",
        "contacte moi ",
        "contacte ",
        "contacter ",
        "mets moi en relation avec ",
        "joindre ",
        "appeler ",
        "compose le ",
        "compose "
    )

    fun resolve(spoken: String): EmergencyCallTarget? {
        var normalized = normalize(spoken)
        if (normalized.isBlank()) return null

        normalized = normalized.replace(
            Regex("^(?:hey )?(?:senshin(?: ia)?|senshine|shenzhen|shen zhen|sen shin|san shin|sain shin|sein shin|sin shin|sun shin|une scene|une chine|scene chine|sunshine|sun shine)(?: |$)"),
            ""
        ).trim()

        normalized = normalized.replace(
            Regex("\\s+(?:s il te plait|s il vous plait|stp|svp|merci|maintenant|tout de suite|rapidement|vite)$"),
            ""
        ).trim()

        val prefix = commandPrefixes.firstOrNull { normalized.startsWith(it) }
        var target = if (prefix != null) {
            normalized.removePrefix(prefix).trim()
        } else {
            // A bare spoken number is explicit; a bare service name is not an instruction
            // to call and must never trigger emergency dialing by itself.
            if (normalized !in setOf(
                    "15", "17", "18", "112", "114", "115", "119", "191", "196", "197",
                    "116000", "116 000", "116117", "116 117",
                    "quinze", "dix sept", "dix huit", "cent douze", "cent quatre vingt dix sept",
                    "cent seize mille", "cent seize cent dix sept"
                )
            ) return null
            normalized
        }

        target = target.replace(
            Regex("\\s+(?:s il te plait|s il vous plait|stp|svp|merci|maintenant|tout de suite|rapidement|vite)$"),
            ""
        ).trim()

        while (target.startsWith("les ") || target.startsWith("des ") ||
            target.startsWith("le ") || target.startsWith("la ") ||
            target.startsWith("un ") || target.startsWith("une ") ||
            target.startsWith("l ")) {
            target = when {
                target.startsWith("les ") -> target.removePrefix("les ")
                target.startsWith("des ") -> target.removePrefix("des ")
                target.startsWith("le ") -> target.removePrefix("le ")
                target.startsWith("la ") -> target.removePrefix("la ")
                target.startsWith("un ") -> target.removePrefix("un ")
                target.startsWith("une ") -> target.removePrefix("une ")
                else -> target.removePrefix("l ")
            }.trim()
        }
        if (target.startsWith("numero ")) target = target.removePrefix("numero ").trim()
        if (target.startsWith("d alerte ")) target = target.removePrefix("d ").trim()

        // Police municipale is a local service/contact, not the national 17 dispatch.
        if (target.startsWith("police municipale")) return null

        return when {
            target in setOf(
                "pompiers", "pompier", "sapeurs pompiers", "sapeur pompier",
                "18", "dix huit", "dix huit pompiers"
            ) || target.startsWith("pompier ") || target.startsWith("pompiers ") ||
                target.startsWith("sapeur pompier ") || target.startsWith("sapeurs pompier ") ||
                target.startsWith("sapeurs pompiers ") ->
                EmergencyCallTarget("18", "les pompiers, 18", "appelle les pompiers")

            target in setOf("samu social", "samusocial") ||
                target.startsWith("samu social ") || target.startsWith("samusocial ") ->
                EmergencyCallTarget("115", "le SAMU social, 115", "appelle le SAMU social")

            target in setOf(
                "samu", "15", "quinze", "urgence medicale", "urgences medicales",
                "aide medicale urgente"
            ) || target.startsWith("samu ") ->
                EmergencyCallTarget("15", "le SAMU, 15", "appelle le SAMU")

            target in setOf(
                "forces de l ordre", "force de l ordre", "forces de police",
                "police", "police nationale", "police secours", "flic", "flics",
                "policier", "policiers", "gendarmerie", "gendarme", "gendarmes",
                "17", "dix sept"
            ) || target.startsWith("police ") ||
                target.startsWith("flic ") || target.startsWith("flics ") ||
                target.startsWith("policier ") || target.startsWith("policiers ") ||
                target.startsWith("force de l ordre ") || target.startsWith("forces de l ordre ") ||
                target.startsWith("forces de police ") || target.startsWith("gendarme ") ||
                target.startsWith("gendarmes ") || target.startsWith("gendarmerie ") ->
                EmergencyCallTarget("17", "la police / gendarmerie, 17", "appelle la police")

            target in setOf(
                "112", "cent douze", "secours", "urgence", "urgences",
                "urgence europeenne"
            ) || target.startsWith("secours ") || target.startsWith("urgences ") ->
                EmergencyCallTarget("112", "les secours, 112", "appelle les secours")

            target in setOf("114", "cent quatorze") ->
                EmergencyCallTarget("114", "Urgence 114 (SMS, tchat ou visio)", "appelle le 114")
            target in setOf("115", "cent quinze") ->
                EmergencyCallTarget("115", "le 115", "appelle le 115")
            target in setOf("119", "cent dix neuf") ->
                EmergencyCallTarget("119", "le 119", "appelle le 119")
            target in setOf("191", "cent quatre vingt onze") ->
                EmergencyCallTarget("191", "le 191", "appelle le 191")
            target in setOf("196", "cent quatre vingt seize") ->
                EmergencyCallTarget("196", "le 196", "appelle le 196")
            target in setOf("197", "cent quatre vingt dix sept", "alerte attentat", "alerte enlevement") ||
                target.startsWith("alerte attentat ") || target.startsWith("alerte enlevement ") ->
                EmergencyCallTarget("197", "le 197, alerte attentat / enlèvement", "appelle le 197")
            target in setOf("116000", "116 000", "cent seize mille", "enfants disparus") ||
                target.startsWith("enfants disparus ") ->
                EmergencyCallTarget("116000", "le 116 000, enfants disparus", "appelle le 116 000")
            target in setOf("116117", "116 117", "cent seize cent dix sept", "medecin de garde", "medecins de garde") ->
                EmergencyCallTarget("116117", "le 116 117, médecins de garde", "appelle le 116 117")
            else -> null
        }
    }

    private fun normalize(value: String): String {
        val decomposed = java.text.Normalizer.normalize(
            value.lowercase(java.util.Locale.FRANCE).replace("’", "'"),
            java.text.Normalizer.Form.NFD
        )
        return decomposed.replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .trim()
            .replace(Regex("\\s+"), " ")
    }
}
