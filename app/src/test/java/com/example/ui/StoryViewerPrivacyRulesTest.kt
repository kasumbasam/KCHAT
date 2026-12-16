package com.example.ui

import com.example.data.PublicProfile
import com.example.data.StoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryViewerPrivacyRulesTest {

    @Test
    fun `shouldRecordStoryView enforces read receipts, non-author, and single-count`() {
        val story = StoryItem(
            id = "s1",
            authorId = "author_1",
            viewedBy = listOf("viewer_existing")
        )

        // Author's own view is never recorded
        assertFalse(StoryViewerPrivacyRules.shouldRecordStoryView(story, "author_1", viewerReadReceiptsOn = true))

        // Disabled read receipts prevents recording
        assertFalse(StoryViewerPrivacyRules.shouldRecordStoryView(story, "viewer_new", viewerReadReceiptsOn = false))

        // Replay by an existing viewer is ignored (single count only)
        assertFalse(StoryViewerPrivacyRules.shouldRecordStoryView(story, "viewer_existing", viewerReadReceiptsOn = true))

        // First view by contact with read receipts on is recorded
        assertTrue(StoryViewerPrivacyRules.shouldRecordStoryView(story, "viewer_new", viewerReadReceiptsOn = true))
    }

    @Test
    fun `recordFirstViewTimestamp keeps initial timestamp on replay`() {
        val first = StoryViewerPrivacyRules.recordFirstViewTimestamp(
            existing = emptyMap(),
            viewerUid = "bob",
            timestampMs = 1_700_000_000_000L
        )
        assertEquals(1_700_000_000_000L, first["bob"])

        val replay = StoryViewerPrivacyRules.recordFirstViewTimestamp(
            existing = first,
            viewerUid = "bob",
            timestampMs = 1_700_000_999_000L
        )
        assertEquals(1_700_000_000_000L, replay["bob"])
    }

    @Test
    fun `visibleStoryViewers hides list when my read receipts off or viewer read receipts off`() {
        val story = StoryItem(
            id = "s1",
            authorId = "alice",
            viewedBy = listOf("alice", "bob", "charlie", "bob"),
            viewerTimestamps = mapOf("bob" to 1_700_000_100_000L, "charlie" to 1_700_000_200_000L),
            likedBy = listOf("bob")
        )
        val profiles = mapOf(
            "bob" to PublicProfile(userId = "bob", username = "Bob", readReceipts = true),
            "charlie" to PublicProfile(userId = "charlie", username = "Charlie", readReceipts = false)
        )

        // When author turns off Read Receipts, viewer list is completely hidden
        val hiddenForAuthorOff = StoryViewerPrivacyRules.visibleStoryViewers(
            story = story,
            myUserId = "alice",
            myReadReceiptsOn = false,
            profilesByUid = profiles
        )
        assertTrue(hiddenForAuthorOff.isEmpty())

        // When author has Read Receipts on, Charlie (who disabled read receipts) & duplicate/author entries are excluded
        val visible = StoryViewerPrivacyRules.visibleStoryViewers(
            story = story,
            myUserId = "alice",
            myReadReceiptsOn = true,
            profilesByUid = profiles
        )
        assertEquals(1, visible.size)
        assertEquals("bob", visible[0].profile.userId)
        assertEquals(1_700_000_100_000L, visible[0].viewedAtMillis)
        assertTrue(visible[0].liked)
    }

    @Test
    fun `filterActiveStories enforces 6h, 12h, and 24h expiry limits`() {
        val now = 1_700_100_000_000L
        val sixHoursMs = 6L * 3_600_000L
        val expired6h = StoryItem(id = "expired_6h", expiresAtMillis = now - 1_000L)
        val active6h = StoryItem(id = "active_6h", expiresAtMillis = now + sixHoursMs)
        val active12h = StoryItem(id = "active_12h", expiresAtMillis = now + 12L * 3_600_000L)
        val active24h = StoryItem(id = "active_24h", expiresAtMillis = now + 24L * 3_600_000L)

        val active = StoryViewerPrivacyRules.filterActiveStories(
            stories = listOf(expired6h, active6h, active12h, active24h),
            nowMs = now
        )
        assertEquals(listOf("active_6h", "active_12h", "active_24h"), active.map { it.id })
        assertEquals(listOf(6L, 12L, 24L), StoryViewerPrivacyRules.allowedExpiryHours)
    }
}
