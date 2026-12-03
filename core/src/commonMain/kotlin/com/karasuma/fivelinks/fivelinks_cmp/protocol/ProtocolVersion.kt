package com.karasuma.fivelinks.fivelinks_cmp.protocol

object ProtocolVersion {
    const val MAJOR = 1
    const val MINOR = 3
    const val STRING = "$MAJOR.$MINOR"
    override fun toString(): String {
        return STRING
    }
    fun majorCompatible(remote: String): Boolean {
        val major = remote.substringBefore('.').toIntOrNull() ?: return  false
        return major == MAJOR
    }
    fun supportsAlliance(remote: String): Boolean =
        majorCompatible(remote) && (remote.substringAfter('.', "").toIntOrNull() ?: 0) >= 2

    fun supportsSpectators(remote: String): Boolean =
        majorCompatible(remote) && (remote.substringAfter('.', "").toIntOrNull() ?: 0) >= 3
}
