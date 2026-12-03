package com.karasuma.fivelinks.fivelinks_cmp.online

@ConsistentCopyVisibility
data class AllianceLink private constructor(val kind: Kind, val id: String) {
    enum class Kind(val parameter: String) { PLAY("room"), WATCH("watch") }

    fun url(base: String): String = "${base.substringBefore('?').substringBefore('#')}?${kind.parameter}=$id"

    companion object {
        private val room = Regex("[A-Z0-9]{6}")

        fun of(kind: Kind, id: String): AllianceLink? {
            val candidate = id.trim()
            val normalized = candidate.uppercase()
            return if (room.matches(normalized)) AllianceLink(kind, normalized) else null
        }

        fun fromQuery(query: String): AllianceLink? = query.removePrefix("?").substringBefore('#').split('&')
            .firstNotNullOfOrNull { parameter ->
                val name = parameter.substringBefore('=')
                val kind = Kind.entries.firstOrNull { it.parameter == name } ?: return@firstNotNullOfOrNull null
                of(kind, parameter.substringAfter('=', ""))
            }
    }
}
