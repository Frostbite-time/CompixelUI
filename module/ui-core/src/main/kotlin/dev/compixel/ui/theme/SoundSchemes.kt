package dev.compixel.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import dev.compixel.platform.SoundSpec
import java.util.concurrent.ConcurrentHashMap

/**
 * Who owns a sound scheme list, usually one mod: its screens share [schema] and sound schemes under
 * `assets/<namespace>/compixel/sounds/`. [default] is used until a resource pack selects another via
 * `assets/<namespace>/compixel/sounds.json`.
 */
@Immutable
data class SoundSchemeOwner(val namespace: String, val schema: SoundSchema, val default: String = "default") {
    init {
        require(SchemeId.validNamespace(namespace)) { "Invalid sound scheme namespace: $namespace" }
        require(SchemeId.validPath(default)) { "Invalid sound scheme path: $default" }
    }
}

/**
 * What screens resolve their UI sounds from: the sound scheme files `assets/<owner>/compixel/sounds/<path>.json` and
 * owner indexes `assets/<owner>/compixel/sounds.json`, with one file per resource pack, lowest priority first. A
 * [SoundSchemes] snapshot never changes; hosts build a new one after each resource reload.
 *
 * A sound scheme starts from the scheme it `extends`, if any, then its built-in sounds, then its files in priority
 * order. Each role entry in `sounds` accepts:
 * - a string sound event ID or audio resource path (`"minecraft:ui.button.click"`, `"example:sounds/ui/click.ogg"`),
 * - `null`, `""`, or `"none"` for explicit silence ([SoundSpec.None]),
 * - an object `{ "id": "...", "volume": 0.25, "pitch": 1.0 }` with optional `volume` and `pitch`.
 */
@Immutable
class SoundSchemes
private constructor(
    private val schemes: Map<SchemeId, List<SchemeFile>>,
    private val indexes: Map<String, List<SchemeFile>>,
    private val warn: (String) -> Unit,
) {
    private val reported = ConcurrentHashMap.newKeySet<String>()
    private val ordered = ConcurrentHashMap<SoundSchemeOwner, List<String>>()
    private val parsed = ConcurrentHashMap<Pair<SoundSchemeOwner, String>, List<Map<SoundRole, SoundSpec>>>()
    private val resolved = ConcurrentHashMap<Pair<SoundSchemeOwner, String>, SoundValues>()

    /** Every known sound scheme path for [owner] in display order. [SoundSchemeOwner.default] always exists. */
    fun paths(owner: SoundSchemeOwner): List<String> =
        ordered.getOrPut(owner) {
            val builtIn = owner.schema.builtIn.map { it.path }
            val files = schemes.keys.filter { it.namespace == owner.namespace }.map { it.path }.sorted()
            val known = (listOf(owner.default) + builtIn + files).distinct()
            val order =
                index(owner.namespace, "order") { value -> (value as? List<*>)?.takeIf { it.all { it is String } } }
            val listed = order.orEmpty().filterIsInstance<String>().filter { it in known }.distinct()
            listed + known.filter { it !in listed }
        }

    /** The default sound scheme path: the index's `default`, otherwise [SoundSchemeOwner.default]. */
    fun default(owner: SoundSchemeOwner): String =
        index(owner.namespace, "default") { it as? String }?.takeIf { it in paths(owner) } ?: owner.default

    /** Display name or translation key for [path]: its highest file's `name`, or a built-in scheme's label. */
    fun name(owner: SoundSchemeOwner, path: String): String? =
        schemes[SchemeId(owner.namespace, path)].orEmpty().asReversed().firstNotNullOfOrNull {
            it.document["name"] as? String
        } ?: owner.schema.builtIn.find { it.path == path }?.label

    /** The resolved sounds of [path] (defaulting to [default]) for [owner]. */
    fun sounds(owner: SoundSchemeOwner, path: String = default(owner)): SoundValues =
        resolved.getOrPut(owner to path) { owner.schema.resolve(layers(owner, path)) }

    private fun layers(owner: SoundSchemeOwner, path: String): List<Map<SoundRole, SoundSpec>> =
        parsed.getOrPut(owner to path) { layers(owner, path, emptySet()) }

    private fun layers(owner: SoundSchemeOwner, path: String, visiting: Set<String>): List<Map<SoundRole, SoundSpec>> {
        val id = SchemeId(owner.namespace, path)
        val files = schemes[id].orEmpty()
        val base =
            files
                .asReversed()
                .firstOrNull { "extends" in it.document }
                ?.let { file ->
                    val extended = file.document["extends"] as? String
                    when {
                        extended == null || extended !in paths(owner) -> {
                            report("Ignoring extends of ${file.source}: no such sound scheme in ${owner.namespace}")
                            emptyList()
                        }
                        extended == path || extended in visiting -> {
                            report("Ignoring extends of ${file.source}: $id extends itself")
                            emptyList()
                        }
                        else -> layers(owner, extended, visiting + path)
                    }
                } ?: emptyList()
        val builtIn = owner.schema.builtIn.find { it.path == path }?.sounds
        return base + listOfNotNull(builtIn) + files.map { sounds(owner, it) }
    }

    private fun sounds(owner: SoundSchemeOwner, file: SchemeFile): Map<SoundRole, SoundSpec> {
        val section = file.document["sounds"] ?: return emptyMap()
        if (section !is Map<*, *>) {
            report("Ignoring sounds of ${file.source}: expected an object")
            return emptyMap()
        }
        val result = LinkedHashMap<SoundRole, SoundSpec>()
        for ((key, value) in section) {
            val role = (key as? String)?.let(owner.schema::role)
            if (role == null) {
                report("Ignoring sound $key of ${file.source}: ${owner.schema.name} has no such sound")
                continue
            }
            val parsedSpec = parseSpec(value, key, file.source)
            if (parsedSpec != null) result[role] = parsedSpec
        }
        return result
    }

    private fun parseSpec(value: Any?, key: String, source: String): SoundSpec? =
        when (value) {
            null -> SoundSpec.None
            is String -> parseIdString(value, key, source)?.let { if (it.isEmpty()) SoundSpec.None else SoundSpec(it) }
            is Map<*, *> -> {
                for (field in value.keys) {
                    if (field !in SPEC_FIELDS) report("Ignoring $key.$field of $source: unknown field")
                }
                val rawId = value["id"]
                val id =
                    when (rawId) {
                        null -> ""
                        is String -> parseIdString(rawId, key, source) ?: return null
                        else -> {
                            report("Ignoring sound $key of $source: id must be a string or null")
                            return null
                        }
                    }
                if (id.isEmpty()) SoundSpec.None
                else {
                    val volume =
                        parseFloat(value["volume"], SoundSpec.DEFAULT_VOLUME, min = 0f, strictMin = false)
                            ?: run {
                                report("Ignoring sound $key of $source: volume must be a finite number >= 0")
                                return null
                            }
                    val pitch =
                        parseFloat(value["pitch"], 1f, min = 0f, strictMin = true)
                            ?: run {
                                report("Ignoring sound $key of $source: pitch must be a finite number > 0")
                                return null
                            }
                    SoundSpec(id, volume = volume, pitch = pitch)
                }
            }
            else -> {
                report("Ignoring sound $key of $source: expected a sound id, object, or null")
                null
            }
        }

    private fun parseIdString(raw: String, key: String, source: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.equals("none", ignoreCase = true)) return ""
        if (!trimmed.matches(SOUND_ID)) {
            report("Ignoring sound $key of $source: invalid sound id '$raw'")
            return null
        }
        return trimmed
    }

    private fun parseFloat(raw: Any?, default: Float, min: Float, strictMin: Boolean): Float? {
        if (raw == null) return default
        if (raw !is Number) return null
        val value = raw.toFloat()
        if (!value.isFinite()) return null
        if (if (strictMin) value <= min else value < min) return null
        return value
    }

    private fun <T> index(namespace: String, field: String, read: (Any?) -> T?): T? {
        for (file in indexes[namespace].orEmpty().asReversed()) {
            if (field !in file.document) continue
            read(file.document[field])?.let {
                return it
            }
            report("Ignoring $field of ${file.source}: unexpected value")
        }
        return null
    }

    private fun report(message: String) {
        if (reported.add(message)) warn(message)
    }

    override fun equals(other: Any?): Boolean =
        other is SoundSchemes && schemes == other.schemes && indexes == other.indexes

    override fun hashCode(): Int = 31 * schemes.hashCode() + indexes.hashCode()

    companion object {
        /** The format of sound scheme files and indexes, stated in their `format` field. */
        const val FORMAT = 1

        /** No resource-pack sound scheme files: every owner uses its schema's built-in defaults. */
        val Empty = SoundSchemes(emptyMap(), emptyMap()) {}

        private val SCHEME_FIELDS = setOf("format", "name", "extends", "sounds")
        private val INDEX_FIELDS = setOf("format", "default", "order")
        private val SPEC_FIELDS = setOf("id", "volume", "pitch")
        // Accepts namespace:path or bare path (minecraft namespace), supporting both event IDs and .ogg/.wav paths.
        private val SOUND_ID = Regex("(?:[a-z0-9_.-]+:)?[a-z0-9_./-]+")

        /**
         * Builds a sound scheme snapshot of [schemes] and owner [indexes], each list lowest priority first. Files with
         * an unsupported `format` are skipped; unknown fields and invalid entries are reported through [warn].
         */
        fun create(
            schemes: Map<SchemeId, List<SchemeFile>>,
            indexes: Map<String, List<SchemeFile>>,
            warn: (String) -> Unit = {},
        ): SoundSchemes {
            fun accept(files: List<SchemeFile>, fields: Set<String>): List<SchemeFile> = files.mapNotNull { file ->
                val format = file.document["format"]
                if (!(format is Number && format.toDouble() == FORMAT.toDouble())) {
                    warn("Ignoring ${file.source}: format: expected $FORMAT")
                    return@mapNotNull null
                }
                for (field in file.document.keys - fields) warn("Ignoring $field of ${file.source}: unknown field")
                @Suppress("UNCHECKED_CAST") file.copy(document = copyOf(file.document) as Map<String, Any?>)
            }
            return SoundSchemes(
                schemes.mapValues { accept(it.value, SCHEME_FIELDS) }.filterValues { it.isNotEmpty() },
                indexes.mapValues { accept(it.value, INDEX_FIELDS) }.filterValues { it.isNotEmpty() },
                warn,
            )
        }

        private fun copyOf(value: Any?): Any? =
            when (value) {
                is Map<*, *> -> value.entries.associate { (key, child) -> key to copyOf(child) }
                is List<*> -> value.map(::copyOf)
                else -> value
            }
    }
}

/**
 * The sound scheme files of the current resources. Hosts provide a new value after resource reloads, recomposing only
 * the content that reads it without resetting remembered state.
 */
val LocalSoundSchemes = compositionLocalOf { SoundSchemes.Empty }

/** The owner's resolved sounds from [LocalSoundSchemes] (using [path] or the active default scheme). */
@Composable
@ReadOnlyComposable
fun SoundSchemeOwner.sounds(path: String? = null): SoundValues {
    val schemes = LocalSoundSchemes.current
    return schemes.sounds(this, path ?: schemes.default(this))
}

/**
 * Plays a UI [SoundSpec] on the host, such as through Minecraft's SoundManager. Controls read [LocalSoundPlayer] and
 * pass their resolved theme sound or component-level override.
 */
fun interface UiSoundPlayer {
    fun play(sound: SoundSpec)

    companion object {
        /** No audio playback, for example outside a host or in silent tests. */
        val None = UiSoundPlayer {}
    }
}

/** Convenience overload playing [role] from [sounds]. */
fun UiSoundPlayer.play(sounds: SoundValues, role: SoundRole) = play(sounds[role])

/** The host sound player for this composition. */
val LocalSoundPlayer = staticCompositionLocalOf { UiSoundPlayer.None }
