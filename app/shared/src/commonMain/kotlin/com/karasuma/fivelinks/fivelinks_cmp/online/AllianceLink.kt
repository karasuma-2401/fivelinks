package com.karasuma.fivelinks.fivelinks_cmp.online

@ConsistentCopyVisibility
data class AllianceLink private constructor(val kind: Kind, val id: String) {
    enum class Kind(val parameter: String) { PLAY("room"), WATCH("watch"), REPLAY("replay"), CHALLENGE("challenge") }

    fun url(base: String): String = "${base.substringBefore('?').substringBefore('#')}?${kind.parameter}=$id"

    companion object {
        private val uuid = Regex("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")
        private val room = Regex("[A-Z0-9]{6}")

        fun of(kind: Kind, id: String): AllianceLink? {
            val candidate = id.trim()
            val normalized = if (kind == Kind.PLAY || kind == Kind.WATCH) candidate.uppercase() else candidate.lowercase()
            val pattern = if (kind == Kind.PLAY || kind == Kind.WATCH) room else uuid
            return if (pattern.matches(normalized)) AllianceLink(kind, normalized) else null
        }

        fun fromQuery(query: String): AllianceLink? = query.removePrefix("?").substringBefore('#').split('&')
            .firstNotNullOfOrNull { parameter ->
                val name = parameter.substringBefore('=')
                val kind = Kind.entries.firstOrNull { it.parameter == name } ?: return@firstNotNullOfOrNull null
                of(kind, parameter.substringAfter('=', ""))
            }
    }
}
