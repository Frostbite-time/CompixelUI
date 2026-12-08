package dev.compixel.ui.theme

import androidx.compose.runtime.Immutable
import dev.compixel.platform.SoundSpec

/**
 * A design system's UI sound roles, structured symmetrically with [ColorSchema]. Each role is declared once: either a
 * base sound with its default [SoundSpec], or a derived sound that follows other roles through a rule (such as button,
 * toggle, and tab clicks following a base `click` sound).
 *
 * ```kotlin
 * object ExampleSounds : SoundSchema("example") {
 *     val click = sound("click", "general", SoundSpec.DefaultClick)
 *     val toggle = derived("toggle", "selection", click)
 *     val confirm = derived("confirm", "actions", click) { it[click].copy(pitch = 1.15f) }
 * }
 * ```
 *
 * A sound scheme may also set a derived role directly. It keeps that sound until a higher layer, such as a resource
 * pack or scoped theme override, changes a role it follows; it then follows its rule again.
 */
abstract class SoundSchema(val name: String) {
    private val declared = ArrayList<SoundRole>()

    init {
        require(name.matches(SchemeId.NAME)) { "Invalid sound schema name: $name" }
    }

    /** Every sound role in declaration order. */
    val roles: List<SoundRole>
        get() = declared

    private val byKey by lazy { declared.associateBy { it.key } }

    /** The sound role whose key is [key], if this schema has one. */
    fun role(key: String): SoundRole? = byKey[key]

    /** Built-in sound schemes every owner of this schema offers before its own resource-pack files. */
    open val builtIn: List<BuiltInSoundScheme> = emptyList()

    /** The sounds when nothing overrides any role. */
    val defaults: SoundValues by lazy { resolve(emptyList()) }

    protected fun sound(key: String, group: String, default: SoundSpec): SoundRole =
        add(key, group, default, emptyList(), null)

    /**
     * A sound role that follows [follows] through [rule], which may read only those roles. [default] is this schema's
     * own sound for it, kept until a layer changes a role it follows.
     */
    protected fun derived(
        key: String,
        group: String,
        vararg follows: SoundRole,
        default: SoundSpec? = null,
        rule: (SoundValues) -> SoundSpec,
    ): SoundRole {
        require(follows.isNotEmpty()) { "$key: a derived sound follows at least one sound role" }
        require(follows.all { it.schema === this }) { "$key: derived from another schema's sounds" }
        return add(key, group, default, follows.toList(), rule)
    }

    /** A sound role that directly inherits [follows] until overridden. */
    protected fun derived(key: String, group: String, follows: SoundRole, default: SoundSpec? = null): SoundRole =
        derived(key, group, follows, default = default) { it[follows] }

    /** [defaults] with [sounds] set directly. A derived role not listed follows the roles it derives from. */
    fun values(vararg sounds: Pair<SoundRole, SoundSpec>): SoundValues {
        require(sounds.all { it.first.schema === this }) { "Sounds of another schema" }
        return resolve(listOf(sounds.toMap()))
    }

    /** The sounds of the built-in sound scheme at [path]. */
    fun scheme(path: String): SoundValues =
        resolve(
            listOf(
                requireNotNull(builtIn.find { it.path == path }) { "No built-in sound scheme $path in $name" }.sounds
            )
        )

    private fun add(
        key: String,
        group: String,
        default: SoundSpec?,
        follows: List<SoundRole>,
        rule: ((SoundValues) -> SoundSpec)?,
    ): SoundRole {
        require(key.matches(SchemeId.KEY) && group.matches(SchemeId.KEY)) {
            "Invalid sound key or group: $key, $group"
        }
        require(declared.none { it.key == key }) { "Duplicate sound $key in $name" }
        return SoundRole(this, key, group, declared.size, default, follows, rule).also(declared::add)
    }

    /**
     * Applies [layers], lowest first, over the defaults. A derived role set in a layer keeps that sound unless a role
     * it follows was set in a higher layer; otherwise, and when nothing sets it, it follows its rule.
     */
    internal fun resolve(layers: List<Map<SoundRole, SoundSpec>>): SoundValues {
        val specs = Array(declared.size) { SoundSpec.None }
        val level = IntArray(declared.size) { UNSET }
        for (role in declared) role.default?.let {
            specs[role.index] = it
            level[role.index] = -1
        }
        layers.forEachIndexed { index, layer ->
            for ((role, spec) in layer) {
                specs[role.index] = spec
                level[role.index] = index
            }
        }
        val following = BooleanArray(declared.size)
        // Rules read the sounds resolved so far; followed roles are declared, and so resolved, before dependents.
        val resolved = SoundValues(this, specs, following)
        for (role in declared) {
            val rule = role.rule ?: continue
            val followed = role.follows.maxOf { level[it.index] }
            if (level[role.index] == UNSET || followed > level[role.index]) {
                specs[role.index] = rule(resolved)
                level[role.index] = followed
                following[role.index] = true
            }
        }
        return SoundValues(this, specs.copyOf(), following.copyOf())
    }

    override fun toString(): String = "SoundSchema($name)"

    private companion object {
        const val UNSET = Int.MIN_VALUE
    }
}

/** One sound role of a [SoundSchema]: its [key] in sound scheme files, [group], and the roles it follows. */
class SoundRole
internal constructor(
    val schema: SoundSchema,
    val key: String,
    val group: String,
    internal val index: Int,
    internal val default: SoundSpec?,
    /** The roles a derived sound follows; empty for a base sound role. */
    val follows: List<SoundRole>,
    internal val rule: ((SoundValues) -> SoundSpec)?,
) {
    val derived: Boolean
        get() = rule != null

    override fun toString(): String = "${schema.name}.$key"
}

/** One scheme's resolved [SoundSpec] for every role of [schema]. */
@Immutable
class SoundValues
internal constructor(
    val schema: SoundSchema,
    private val specs: Array<SoundSpec>,
    private val following: BooleanArray,
) {
    operator fun get(role: SoundRole): SoundSpec {
        require(role.schema === schema) { "$role is not a sound of $schema" }
        return specs[role.index]
    }

    /** True when [role] is derived and follows its rule here rather than an explicit sound of its own. */
    fun follows(role: SoundRole): Boolean {
        require(role.schema === schema) { "$role is not a sound of $schema" }
        return following[role.index]
    }

    /**
     * Returns derived [SoundValues] with [overrides] applied on top as a higher layer. Overriding a base role cascades
     * automatically to derived roles that follow it, while leaving unrelated explicit overrides intact.
     */
    fun with(vararg overrides: Pair<SoundRole, SoundSpec>): SoundValues {
        if (overrides.isEmpty()) return this
        require(overrides.all { it.first.schema === schema }) { "Sounds of another schema" }
        val base = LinkedHashMap<SoundRole, SoundSpec>(schema.roles.size)
        for (role in schema.roles) {
            if (!following[role.index]) base[role] = specs[role.index]
        }
        return schema.resolve(listOf(base, overrides.toMap()))
    }

    override fun equals(other: Any?): Boolean =
        other is SoundValues &&
            other.schema === schema &&
            other.specs.contentEquals(specs) &&
            other.following.contentEquals(following)

    override fun hashCode(): Int = 31 * specs.contentHashCode() + following.contentHashCode()
}

/** A built-in sound scheme every owner of a [SoundSchema] offers: its [path], translation key [label] and [sounds]. */
@Immutable
class BuiltInSoundScheme(val path: String, val label: String, val sounds: Map<SoundRole, SoundSpec> = emptyMap()) {
    init {
        require(SchemeId.validPath(path)) { "Invalid sound scheme path: $path" }
    }
}
