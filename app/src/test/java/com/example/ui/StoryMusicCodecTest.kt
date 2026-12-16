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
}
