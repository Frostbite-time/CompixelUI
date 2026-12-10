package dev.compixel.forge

import dev.compixel.forge.theme.MinecraftSoundPlayer
import dev.compixel.forge.theme.MinecraftSoundPlayer.SoundRoute
import dev.compixel.platform.SoundSpec
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import javax.sound.sampled.AudioFileFormat
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import kotlin.test.*
import org.junit.jupiter.api.Test

class SoundAndUriTest {
    @Test
    fun `uri handler allows only http and https urls with non-blank authority`() {
        assertEquals(
            "https://github.com/Frostbite-time/CompixelUI",
            MinecraftUriHandler.parseExternalUri("  https://github.com/Frostbite-time/CompixelUI  ")?.toString(),
        )
        assertEquals(
            "http://example.com/docs?v=3",
            MinecraftUriHandler.parseExternalUri("http://example.com/docs?v=3")?.toString(),
        )
        assertNotNull(MinecraftUriHandler.parseExternalUri("HTTPS://EXAMPLE.COM"))

        for (rejected in
            listOf(
                "",
                "   ",
                "file:///etc/passwd",
                "file://C:/Windows/System32",
                "javascript:alert(1)",
                "ftp://example.com/file.zip",
                "https:///missing-host",
                "http://",
                "not a valid uri :///",
            )) {
            assertNull(MinecraftUriHandler.parseExternalUri(rejected), "Should reject URI: $rejected")
        }
    }

    @Test
    fun `sound player routes silent, events, ogg, wav, and invalid ids cleanly`() {
        assertEquals(SoundRoute.SILENT, MinecraftSoundPlayer.resolveRoute(SoundSpec.None).route)
        assertEquals(
            SoundRoute.SILENT,
            MinecraftSoundPlayer.resolveRoute(SoundSpec("minecraft:ui.button.click", volume = 0f)).route,
        )

        val defaultEvent = MinecraftSoundPlayer.resolveRoute(SoundSpec("ui.button.click", volume = 2f, pitch = 0.1f))
        assertEquals(SoundRoute.EVENT, defaultEvent.route)
        assertEquals("minecraft", defaultEvent.namespace)
        assertEquals("ui.button.click", defaultEvent.path)
        assertEquals(1f, defaultEvent.volume)
        assertEquals(0.5f, defaultEvent.pitch)

        val highPitchEvent =
            MinecraftSoundPlayer.resolveRoute(SoundSpec("example:custom.event", volume = 0.4f, pitch = 5f))
        assertEquals(SoundRoute.EVENT, highPitchEvent.route)
        assertEquals("example", highPitchEvent.namespace)
        assertEquals("custom.event", highPitchEvent.path)
        assertEquals(0.4f, highPitchEvent.volume)
        assertEquals(2f, highPitchEvent.pitch)

        val directOgg = MinecraftSoundPlayer.resolveRoute(SoundSpec("example:sounds/ui/click.ogg"))
        assertEquals(SoundRoute.DIRECT_OGG, directOgg.route)
        assertEquals("example", directOgg.namespace)
        assertEquals("sounds/ui/click.ogg", directOgg.path)
        assertEquals("ui/click", directOgg.strippedOggPath)

        val streamingOgg = MinecraftSoundPlayer.resolveRoute(SoundSpec("example:audio/click.ogg"))
        assertEquals(SoundRoute.STREAMING_OGG, streamingOgg.route)
        assertEquals("audio/click.ogg", streamingOgg.path)

        val emptyStrippedOgg = MinecraftSoundPlayer.resolveRoute(SoundSpec("example:sounds/.ogg"))
        assertEquals(SoundRoute.STREAMING_OGG, emptyStrippedOgg.route)

        val wav = MinecraftSoundPlayer.resolveRoute(SoundSpec("example:sounds/ui/chime.wav"))
        assertEquals(SoundRoute.WAV, wav.route)
        assertEquals("sounds/ui/chime.wav", wav.path)

        assertEquals(SoundRoute.INVALID, MinecraftSoundPlayer.resolveRoute(SoundSpec("INVALID:UPPER")).route)
        assertEquals(SoundRoute.INVALID, MinecraftSoundPlayer.resolveRoute(SoundSpec("example:bad space")).route)
    }

    @Test
    fun `wav decoder streams 16-bit pcm directly and converts 8-bit unsigned pcm`() {
        val pcm16Format = AudioFormat(AudioFormat.Encoding.PCM_SIGNED, 22050f, 16, 1, 2, 22050f, false)
        val wav16 = writeWav(pcm16Format, ByteArray(16) { (it * 7).toByte() })
        MinecraftSoundPlayer.openWavStream(wav16).use { stream ->
            assertEquals(16, stream.format.sampleSizeInBits)
            assertEquals(AudioFormat.Encoding.PCM_SIGNED, stream.format.encoding)
            assertFalse(stream.format.isBigEndian)
            // Odd request size aligns down to frame size (2 bytes) cleanly.
            val chunk = stream.read(7)
            assertEquals(6, chunk.remaining())
            val rest = stream.read(64)
            assertEquals(10, rest.remaining())
            assertEquals(0, stream.read(16).remaining())
        }

        val pcm8Format = AudioFormat(AudioFormat.Encoding.PCM_UNSIGNED, 22050f, 8, 1, 1, 22050f, false)
        val wav8 = writeWav(pcm8Format, ByteArray(12) { 128.toByte() })
        MinecraftSoundPlayer.openWavStream(wav8).use { stream ->
            assertEquals(16, stream.format.sampleSizeInBits)
            assertEquals(AudioFormat.Encoding.PCM_SIGNED, stream.format.encoding)
            assertFalse(stream.format.isBigEndian)
            val all = stream.read(128)
            assertEquals(24, all.remaining())
        }

        assertFailsWith<Exception> { MinecraftSoundPlayer.openWavStream(byteArrayOf(1, 2, 3, 4)) }
    }

    private fun writeWav(format: AudioFormat, data: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        AudioInputStream(ByteArrayInputStream(data), format, (data.size / format.frameSize).toLong()).use { stream ->
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, out)
        }
        return out.toByteArray()
    }
}
