package dev.compixel.forge.theme

import com.mojang.logging.LogUtils
import dev.compixel.platform.SoundSpec
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.util.concurrent.CompletableFuture
import java.util.concurrent.CompletionException
import java.util.concurrent.ConcurrentHashMap
import javax.sound.sampled.AudioFormat
import javax.sound.sampled.AudioInputStream
import javax.sound.sampled.AudioSystem
import net.minecraft.Util
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.sounds.AbstractSoundInstance
import net.minecraft.client.resources.sounds.SimpleSoundInstance
import net.minecraft.client.resources.sounds.Sound
import net.minecraft.client.resources.sounds.SoundInstance
import net.minecraft.client.sounds.AudioStream
import net.minecraft.client.sounds.SoundBufferLibrary
import net.minecraft.client.sounds.SoundManager
import net.minecraft.client.sounds.WeighedSoundEvents
import net.minecraft.resources.ResourceLocation
import net.minecraft.sounds.SoundEvent
import net.minecraft.sounds.SoundSource
import net.minecraft.util.valueproviders.ConstantFloat
import org.lwjgl.BufferUtils

/**
 * Plays CompixelUI [SoundSpec] values through Minecraft's native [SoundManager]:
 * - Sound event IDs (such as `minecraft:ui.button.click` or custom `sounds.json` events) play via
 *   [SimpleSoundInstance.forUI], inheriting vanilla volume sliders and resource-pack overrides.
 * - Direct `.ogg` resource paths under `sounds/` use Minecraft's cached static OpenAL buffer library.
 * - Direct `.ogg` paths outside `sounds/` stream through Minecraft's built-in Ogg decoder.
 * - Direct `.wav` resource paths decode via JDK `AudioSystem` into 16-bit PCM streamed to OpenAL.
 */
internal object MinecraftSoundPlayer {
    private val logger = LogUtils.getLogger()
    private val warned = ConcurrentHashMap.newKeySet<String>()

    fun onReload() {
        warned.clear()
    }

    internal enum class SoundRoute {
        SILENT,
        EVENT,
        DIRECT_OGG,
        STREAMING_OGG,
        WAV,
        INVALID,
    }

    internal data class ResolvedSound(
        val route: SoundRoute,
        val namespace: String = "",
        val path: String = "",
        val strippedOggPath: String = "",
        val volume: Float = 0f,
        val pitch: Float = 1f,
    )

    internal fun resolveRoute(spec: SoundSpec): ResolvedSound {
        if (spec.isSilent) return ResolvedSound(SoundRoute.SILENT)
        val location = tryParseId(spec.id) ?: return ResolvedSound(SoundRoute.INVALID)
        val volume = spec.volume.coerceIn(0f, 1f)
        val pitch = spec.pitch.coerceIn(0.5f, 2f)
        if (!spec.isAudioResource) {
            return ResolvedSound(SoundRoute.EVENT, location.namespace, location.path, volume = volume, pitch = pitch)
        }
        return when {
            location.path.endsWith(".ogg", ignoreCase = true) -> {
                val stripped =
                    if (location.path.startsWith("sounds/")) location.path.removePrefix("sounds/").removeSuffix(".ogg")
                    else ""
                if (stripped.isNotEmpty()) {
                    ResolvedSound(SoundRoute.DIRECT_OGG, location.namespace, location.path, stripped, volume, pitch)
                } else {
                    ResolvedSound(
                        SoundRoute.STREAMING_OGG,
                        location.namespace,
                        location.path,
                        volume = volume,
                        pitch = pitch,
                    )
                }
            }
            location.path.endsWith(".wav", ignoreCase = true) ->
                ResolvedSound(SoundRoute.WAV, location.namespace, location.path, volume = volume, pitch = pitch)
            else -> ResolvedSound(SoundRoute.INVALID)
        }
    }

    fun play(spec: SoundSpec) {
        val resolved = resolveRoute(spec)
        if (resolved.route == SoundRoute.SILENT || resolved.route == SoundRoute.INVALID) return
        val location = ResourceLocation.tryBuild(resolved.namespace, resolved.path) ?: return
        val minecraft = Minecraft.getInstance()

        if (resolved.route == SoundRoute.EVENT) {
            minecraft.soundManager.play(
                SimpleSoundInstance.forUI(
                    SoundEvent.createVariableRangeEvent(location),
                    resolved.pitch,
                    resolved.volume,
                )
            )
            return
        }

        if (minecraft.resourceManager.getResource(location).isEmpty) {
            warnOnce("missing:$location", "Skipping missing UI sound resource: $location")
            return
        }

        val instance =
            when (resolved.route) {
                SoundRoute.DIRECT_OGG ->
                    DirectOggSoundInstance(
                        location,
                        "${location.namespace}:${resolved.strippedOggPath}",
                        resolved.volume,
                        resolved.pitch,
                    )
                SoundRoute.STREAMING_OGG -> StreamingOggSoundInstance(location, resolved.volume, resolved.pitch)
                SoundRoute.WAV -> WavSoundInstance(location, resolved.volume, resolved.pitch)
                else -> return
            }
        minecraft.soundManager.play(instance)
    }

    private fun tryParseId(raw: String): ResourceLocation? {
        val separator = raw.indexOf(':')
        val namespace = if (separator < 0) "minecraft" else raw.substring(0, separator)
        val path = if (separator < 0) raw else raw.substring(separator + 1)
        return ResourceLocation.tryBuild(namespace, path)
            ?: run {
                warnOnce("invalid:$raw", "Ignoring invalid UI sound id '$raw'")
                null
            }
    }

    private fun warnOnce(key: String, message: String) {
        if (warned.add(key)) logger.warn("{}", message)
    }

    private class DirectOggSoundInstance(
        location: ResourceLocation,
        private val soundId: String,
        volume: Float,
        pitch: Float,
    ) : AbstractSoundInstance(location, SoundSource.MASTER, SoundInstance.createUnseededRandom()) {
        init {
            this.volume = volume
            this.pitch = pitch
            this.attenuation = SoundInstance.Attenuation.NONE
            this.relative = true
        }

        override fun resolve(soundManager: SoundManager): WeighedSoundEvents {
            this.sound =
                Sound(soundId, ConstantFloat.of(1f), ConstantFloat.of(1f), 1, Sound.Type.FILE, false, false, 16)
            return WeighedSoundEvents(location, null)
        }
    }

    private class StreamingOggSoundInstance(
        location: ResourceLocation,
        volume: Float,
        pitch: Float,
    ) : AbstractSoundInstance(location, SoundSource.MASTER, SoundInstance.createUnseededRandom()) {
        init {
            this.volume = volume
            this.pitch = pitch
            this.attenuation = SoundInstance.Attenuation.NONE
            this.relative = true
        }

        override fun resolve(soundManager: SoundManager): WeighedSoundEvents {
            this.sound =
                Sound(
                    location.toString(),
                    ConstantFloat.of(1f),
                    ConstantFloat.of(1f),
                    1,
                    Sound.Type.FILE,
                    true,
                    false,
                    16,
                )
            return WeighedSoundEvents(location, null)
        }

        override fun getStream(
            soundBuffers: SoundBufferLibrary,
            sound: Sound,
            looping: Boolean,
        ): CompletableFuture<AudioStream> = soundBuffers.getStream(location, looping)
    }

    private class WavSoundInstance(
        location: ResourceLocation,
        volume: Float,
        pitch: Float,
    ) : AbstractSoundInstance(location, SoundSource.MASTER, SoundInstance.createUnseededRandom()) {
        init {
            this.volume = volume
            this.pitch = pitch
            this.attenuation = SoundInstance.Attenuation.NONE
            this.relative = true
        }

        override fun resolve(soundManager: SoundManager): WeighedSoundEvents {
            this.sound =
                Sound(
                    location.toString(),
                    ConstantFloat.of(1f),
                    ConstantFloat.of(1f),
                    1,
                    Sound.Type.FILE,
                    true,
                    false,
                    16,
                )
            return WeighedSoundEvents(location, null)
        }

        override fun getStream(
            soundBuffers: SoundBufferLibrary,
            sound: Sound,
            looping: Boolean,
        ): CompletableFuture<AudioStream> =
            CompletableFuture.supplyAsync(
                {
                    try {
                        val bytes = Minecraft.getInstance().resourceManager.open(location).use { it.readAllBytes() }
                        openWavStream(bytes)
                    } catch (error: Exception) {
                        warnOnce("decode:$location", "Cannot decode WAV UI sound $location: ${error.message}")
                        throw CompletionException(error)
                    }
                },
                Util.ioPool(),
            )
    }

    internal fun openWavStream(bytes: ByteArray): AudioStream {
        val raw = AudioSystem.getAudioInputStream(BufferedInputStream(ByteArrayInputStream(bytes)))
        val source = raw.format
        val channels = source.channels.coerceIn(1, 2)
        val pcm16 =
            AudioFormat(
                AudioFormat.Encoding.PCM_SIGNED,
                source.sampleRate,
                16,
                channels,
                channels * 2,
                source.sampleRate,
                false,
            )
        val stream =
            if (
                source.encoding == AudioFormat.Encoding.PCM_SIGNED &&
                    source.sampleSizeInBits == 16 &&
                    !source.isBigEndian &&
                    source.channels in 1..2
            ) {
                raw
            } else {
                AudioSystem.getAudioInputStream(pcm16, raw)
            }
        return PcmAudioStream(stream)
    }

    private class PcmAudioStream(private val input: AudioInputStream) : AudioStream {
        override fun getFormat(): AudioFormat = input.format

        override fun read(size: Int): ByteBuffer {
            val frameSize = input.format.frameSize.coerceAtLeast(1)
            val aligned = ((size.coerceAtLeast(frameSize)) / frameSize) * frameSize
            val chunk = ByteArray(aligned)
            var total = 0
            while (total < aligned) {
                val read = input.read(chunk, total, aligned - total)
                if (read <= 0) break
                total += read
            }
            val buffer = BufferUtils.createByteBuffer(total)
            if (total > 0) buffer.put(chunk, 0, total)
            buffer.flip()
            return buffer
        }

        override fun close() = input.close()
    }
}
