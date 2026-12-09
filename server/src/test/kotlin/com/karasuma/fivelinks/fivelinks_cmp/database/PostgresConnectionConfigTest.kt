package com.karasuma.fivelinks.fivelinks_cmp.database

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PostgresConnectionConfigTest {
    @Test
    fun allianceUsesDirectEndpointForTheSameNeonDatabase() {
        val host = "ep-fivelinks-pooler.ap-southeast-1.aws.neon.tech"
        val pooledUrl = "postgresql://test%40role:sample+%3A%2F@$host:5433/five%20links" +
            "?sslmode=require&channel_binding=require&ApplicationName=FiveLinks"
        val env = mapOf(
            "DATABASE_URL" to pooledUrl,
            "NEON_DATABASE_URL" to "postgresql://other.example/other_db",
            "ALLIANCE_REQUIRE_PERSISTENCE" to "true",
        )

        val leaderboard = parsePostgresUrl(assertNotNull(sharedPostgresUrl(env::get)))
        val alliance = assertNotNull(PostgresAllianceJournal.connectionFromEnvironment(env::get))

        assertEquals("jdbc:postgresql://$host:5433/five%20links?sslmode=require&ApplicationName=FiveLinks", leaderboard.jdbcUrl)
        assertEquals(leaderboard.jdbcUrl.replace("-pooler.", "."), alliance.jdbcUrl)
        assertEquals("test@role", alliance.username)
        assertEquals("sample+:/", alliance.password)
    }

    @Test
    fun neonAliasAndNonNeonHostArePreserved() {
        val env = mapOf(
            "DATABASE_URL" to " ",
            "NEON_DATABASE_URL" to "postgres://test_user@ep-test-pooler.example.org/fivelinks?sslmode=verify-full",
        )

        val config = assertNotNull(PostgresAllianceJournal.connectionFromEnvironment(env::get))
        assertEquals("jdbc:postgresql://ep-test-pooler.example.org:5432/fivelinks?sslmode=verify-full", config.jdbcUrl)
        assertEquals("test_user", config.username)
    }

    @Test
    fun explicitJdbcOverrideStillTakesPrecedence() {
        val jdbcUrl = "jdbc:postgresql://127.0.0.1:5432/alliance?sslmode=disable"
        val env = mapOf(
            "DATABASE_URL" to "postgresql://example.org/leaderboard",
            "ALLIANCE_DATABASE_JDBC_URL" to jdbcUrl,
            "ALLIANCE_DATABASE_USER" to "test_override",
            "ALLIANCE_DATABASE_PASSWORD" to "sample_override",
        )

        val config = assertNotNull(PostgresAllianceJournal.connectionFromEnvironment(env::get))
        assertEquals(jdbcUrl, config.jdbcUrl)
        assertEquals("test_override", config.username)
        assertEquals("sample_override", config.password)
    }

    @Test
    fun databaseUrlIsOnlyRequiredWhenAlliancePersistenceIsRequired() {
        assertNull(PostgresAllianceJournal.connectionFromEnvironment { null })
        val env = mapOf("ALLIANCE_REQUIRE_PERSISTENCE" to "true")
        val failure = assertFailsWith<IllegalStateException> {
            PostgresAllianceJournal.connectionFromEnvironment(env::get)
        }
        assertEquals("DATABASE_URL or NEON_DATABASE_URL is required when ALLIANCE_REQUIRE_PERSISTENCE is enabled", failure.message)
    }

    @Test
    fun malformedUrlErrorOmitsCredentials() {
        val failure = assertFailsWith<IllegalArgumentException> {
            parsePostgresUrl("postgresql://test:sample%invalid@localhost/fivelinks")
        }
        assertEquals("Invalid PostgreSQL connection URL", failure.message)
        assertNull(failure.cause)
    }

    @Test
    fun openOrNullReturnsNullOnRollingDeployLeaseConflict() {
        val config = PostgresConnectionConfig(
            jdbcUrl = "jdbc:postgresql://127.0.0.1:5432/alliance?sslmode=disable",
            username = "test_user",
            password = "test_password",
        )
        val result = PostgresAllianceJournal.openOrNull(config) { _, _, _ ->
            throw IllegalStateException("Alliance journal already has a writer")
        }
        assertNull(result)
    }
}
