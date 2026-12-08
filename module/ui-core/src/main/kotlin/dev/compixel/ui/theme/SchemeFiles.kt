package dev.compixel.ui.theme

import androidx.compose.runtime.Immutable

/**
 * A scheme file's name: `<namespace>:<path>`, matching `assets/<namespace>/compixel/schemes/<path>.json` for color
 * schemes and `assets/<namespace>/compixel/sounds/<path>.json` for sound schemes.
 */
@Immutable
data class SchemeId(val namespace: String, val path: String) {
    init {
        require(validNamespace(namespace)) { "Invalid scheme namespace: $namespace" }
        require(validPath(path)) { "Invalid scheme path: $path" }
    }

    override fun toString(): String = "$namespace:$path"

    internal companion object {
        val NAME = Regex("[a-z0-9_.-]+")
        val KEY = Regex("[a-zA-Z][a-zA-Z0-9]*")
        private val PATH = Regex("[a-z0-9_./-]+")

        fun validNamespace(namespace: String): Boolean = namespace.matches(NAME)

        fun validPath(path: String): Boolean =
            path.matches(PATH) && path.split('/').none { it.isEmpty() || it == "." || it == ".." }
    }
}

/** A scheme file or an owner's index from one resource pack: its decoded JSON object and, for messages, its source. */
@Immutable data class SchemeFile(val source: String, val document: Map<String, Any?>)
