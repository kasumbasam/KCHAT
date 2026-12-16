package com.example.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryMusicCodecTest {

    @Test
    fun `encode and parse preserves music-only story with sticker transform`() {
        val track = KchatMusicCatalog.byId("kampala_nights")!!
        val attachment = StoryMusicAttachment(
            track = track,
            startSec = 24,
            clipDurationSec = 35,
            stickerStyle = MusicStickerStyle.VINYL,
            offsetX = 0.18f,
            offsetY = -0.22f,
            scale = 1.35f
        )

        val encoded = StoryAttachmentCodec.encode(
            cleanText = "",
            mediaKind = "photo",
            music = attachment
        )

        val parsed = StoryAttachmentCodec.parse(rawText = encoded, rawCaption = null)
        assertEquals("", parsed.cleanText)
        assertEquals("photo", parsed.mediaKind)
        assertNotNull(parsed.music)
        assertEquals("kampala_nights", parsed.music!!.track.id)
        assertEquals(24, parsed.music!!.startSec)
        assertEquals(35, parsed.music!!.clipDurationSec)
        assertEquals(MusicStickerStyle.VINYL, parsed.music!!.stickerStyle)
        assertEquals(0.18f, parsed.music!!.offsetX, 0.02f)
        assertEquals(-0.22f, parsed.music!!.offsetY, 0.02f)
        assertEquals(1.35f, parsed.music!!.scale, 0.02f)
    }

    @Test
    fun `encode and parse preserves video mediaKind and 75s music clip with caption`() {
        val track = KchatMusicCatalog.byId("neon_horizon")!!
        val attachment = StoryMusicAttachment(
            track = track,
            startSec = 40,
            clipDurationSec = 75,
            stickerStyle = MusicStickerStyle.CASSETTE,
            offsetX = -0.10f,
            offsetY = 0.12f,
            scale = 0.90f
        )

        val encoded = StoryAttachmentCodec.encode(
            cleanText = "Evening skyline clip",
            mediaKind = "video",
            music = attachment
        )

        assertTrue(encoded.length <= 300)

        val parsed = StoryAttachmentCodec.parse(rawText = "Media story", rawCaption = encoded)
        assertEquals("Evening skyline clip", parsed.cleanText)
        assertEquals("video", parsed.mediaKind)
        assertEquals(MusicStickerStyle.CASSETTE, parsed.music!!.stickerStyle)
        assertEquals(75, parsed.music!!.clipDurationSec)
    }

    @Test
    fun `gif mediaKind strips music cleanly and parses gif type`() {
        val encoded = StoryAttachmentCodec.encode(
            cleanText = "Funny reaction",
            mediaKind = "gif",
            music = null
        )
        val parsed = StoryAttachmentCodec.parse(rawText = "Media story", rawCaption = encoded)
        assertEquals("Funny reaction", parsed.cleanText)
        assertEquals("gif", parsed.mediaKind)
        assertNull(parsed.music)
    }

    @Test
    fun `catalog contains all four sticker styles and tracks`() {
        assertTrue(KchatMusicCatalog.tracks.size >= 8)
        assertEquals(4, MusicStickerStyle.entries.size)
        assertEquals(MusicStickerStyle.LYRICS, MusicStickerStyle.fromKey("lyrics"))
        assertEquals(MusicStickerStyle.VINYL, MusicStickerStyle.fromKey("vinyl"))
        assertEquals(MusicStickerStyle.CASSETTE, MusicStickerStyle.fromKey("cassette"))
        assertEquals(MusicStickerStyle.BANNER, MusicStickerStyle.fromKey("banner"))
    }

    @Test
    fun `encode and parse preserves zoomable emojis and photo sticker transform`() {
        val emojis = listOf(
            StoryEmojiSticker(id = "e1", emoji = "🔥", offsetX = -0.20f, offsetY = 0.14f, scale = 2.40f),
            StoryEmojiSticker(id = "e2", emoji = "❤️", offsetX = 0.30f, offsetY = -0.15f, scale = 1.65f)
        )
        val photoTransform = StoryPhotoStickerTransform(offsetX = 0.12f, offsetY = -0.25f, scale = 1.80f)

        val encoded = StoryAttachmentCodec.encode(
            cleanText = "Feeling blessed",
            mediaKind = "video",
            music = null,
            emojis = emojis,
            photoSticker = photoTransform
        )

        val parsed = StoryAttachmentCodec.parse(rawText = encoded, rawCaption = null)
        assertEquals("Feeling blessed", parsed.cleanText)
        assertEquals("video", parsed.mediaKind)
        assertEquals(2, parsed.emojis.size)
        assertEquals("🔥", parsed.emojis[0].emoji)
        assertEquals(-0.20f, parsed.emojis[0].offsetX, 0.02f)
        assertEquals(0.14f, parsed.emojis[0].offsetY, 0.02f)
        assertEquals(2.40f, parsed.emojis[0].scale, 0.02f)
        assertEquals("❤️", parsed.emojis[1].emoji)
        assertEquals(1.65f, parsed.emojis[1].scale, 0.02f)
        assertNotNull(parsed.photoSticker)
        assertEquals(0.12f, parsed.photoSticker!!.offsetX, 0.02f)
        assertEquals(-0.25f, parsed.photoSticker!!.offsetY, 0.02f)
        assertEquals(1.80f, parsed.photoSticker!!.scale, 0.02f)
    }

    @Test
    fun `pack and split media with photo sticker works for text, photo, video, and voice stories`() {
        val sticker = "data:image/jpeg;base64,STICKER123"

        // Word/text story (no primary media)
        val textPacked = StoryMediaHelper.packMediaWithSticker(null, sticker)
        val (textMain, textSticker) = StoryMediaHelper.splitMediaAndSticker(textPacked)
        assertNull(textMain)
        assertEquals(sticker, textSticker)

        // Photo/Video/Voice story (has primary media)
        val voiceAudio = "data:audio/mp4;base64,AUDIO456"
        val voicePacked = StoryMediaHelper.packMediaWithSticker(voiceAudio, sticker)
        val (voiceMain, voiceSticker) = StoryMediaHelper.splitMediaAndSticker(voicePacked)
        assertEquals(voiceAudio, voiceMain)
        assertEquals(sticker, voiceSticker)

        // No sticker returns original primary media cleanly
        val plain = StoryMediaHelper.packMediaWithSticker(voiceAudio, null)
        val (plainMain, plainSticker) = StoryMediaHelper.splitMediaAndSticker(plain)
        assertEquals(voiceAudio, plainMain)
        assertNull(plainSticker)
    }

    @Test
    fun `relative and exact story timestamps format as expected`() {
        val now = 1_765_879_200_000L
        val justNow = com.google.firebase.Timestamp(java.util.Date(now - 20_000L))
        val fiveMinsAgo = com.google.firebase.Timestamp(java.util.Date(now - 5L * 60_000L))
        val twoHoursAgo = com.google.firebase.Timestamp(java.util.Date(now - 2L * 3_600_000L))

        assertEquals("Just now", formatRelativeStoryTime(justNow, now))
        assertEquals("5 minutes ago", formatRelativeStoryTime(fiveMinsAgo, now))
        assertEquals("2 hours ago", formatRelativeStoryTime(twoHoursAgo, now))
        assertTrue(formatExactStoryTime(justNow, now).startsWith("Today, "))
    }
}
