package com.karasuma.fivelinks.fivelinks_cmp.online

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class AllianceLinkTest {
    @Test
    fun roomAndSpectatorLinksStillOpenOnlineRooms() {
        val play = AllianceLink.fromQuery("?room=abc123")
        assertEquals(AllianceLink.Kind.PLAY, play?.kind)
        assertEquals("ABC123", play?.id)
        assertEquals(AllianceLink.Kind.WATCH, AllianceLink.fromQuery("watch=abc123")?.kind)
    }

    @Test
    fun removedContentLinksDoNotCreateNavigationTargets() {
        val id = "12345678-1234-1234-1234-123456789abc"
        assertNull(AllianceLink.fromQuery("replay=$id"))
        assertNull(AllianceLink.fromQuery("challenge=$id"))
        assertEquals("ABC123", AllianceLink.fromQuery("replay=$id&room=abc123")?.id)
    }
}
