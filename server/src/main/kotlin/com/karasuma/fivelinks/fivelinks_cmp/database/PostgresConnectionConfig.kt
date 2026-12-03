package com.karasuma.fivelinks.fivelinks_cmp.database

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

internal class PostgresConnectionConfig(
    val jdbcUrl: String,
    val username: String?,
    val password: String?,
)

internal fun sharedPostgresUrl(getenv: (String) -> String?): String? =
    getenv("DATABASE_URL")?.takeIf { it.isNotBlank() }
        ?: getenv("NEON_DATABASE_URL")?.takeIf { it.isNotBlank() }

internal fun parsePostgresUrl(rawUrl: String, directNeon: Boolean = false): PostgresConnectionConfig {
    val trimmed = rawUrl.trim()
    val normalized = when {
        trimmed.startsWith("jdbc:postgresql://") -> trimmed.removePrefix("jdbc:")
        trimmed.startsWith("postgres://") -> "postgresql://" + trimmed.removePrefix("postgres://")
        else -> trimmed
    }
    if (!normalized.startsWith("postgresql://")) {
        require(trimmed.startsWith("jdbc:postgresql:")) { "Expected a PostgreSQL connection URL" }
        return PostgresConnectionConfig(trimmed, username = null, password = null)
    }

    val uri = try {
        URI(normalized)
    } catch (_: URISyntaxException) {
        throw IllegalArgumentException("Invalid PostgreSQL connection URL")
    }
    val userInfo = uri.rawUserInfo
    val username = userInfo?.substringBefore(':')?.let(::decodeUserInfo)
    val password = userInfo?.substringAfter(':', "")?.takeIf { it.isNotEmpty() }?.let(::decodeUserInfo)

    val host = if (uri.rawAuthority == null) "localhost" else requireNotNull(uri.host) {
        "Invalid PostgreSQL host in connection URL"
    }
    val endpoint = host.substringBefore('.')
    val poolerSuffix = "-pooler"
    // Alliance keeps an advisory lock for the lifetime of its PostgreSQL session.
    val databaseHost = if (directNeon && host.endsWith(".neon.tech", ignoreCase = true) &&
        endpoint.startsWith("ep-", ignoreCase = true) && endpoint.endsWith(poolerSuffix, ignoreCase = true)
    ) {
        host.removeRange(endpoint.length - poolerSuffix.length, endpoint.length)
    } else {
        host
    }
    val port = if (uri.port > 0) uri.port else 5432
    val path = uri.rawPath?.takeIf { it.isNotEmpty() } ?: "/neondb"

    // The bundled pgjdbc version does not use libpq's channel_binding option.
    val supportedParams = uri.rawQuery.orEmpty().split('&').filter { param ->
        val key = param.substringBefore('=')
        key.isNotBlank() && !key.equals("channel_binding", ignoreCase = true)
    }.joinToString("&")
    val query = supportedParams.ifEmpty { "sslmode=require" }
    return PostgresConnectionConfig("jdbc:postgresql://$databaseHost:$port$path?$query", username, password)
}

private fun decodeUserInfo(value: String): String =
    URLDecoder.decode(value.replace("+", "%2B"), StandardCharsets.UTF_8)
