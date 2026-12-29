/*
 * Configurate
 * Copyright (C) zml and Configurate contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.spongepowered.configurate.tool.util

import java.util.Base64
import org.spongepowered.configurate.CommentedConfigurationNodeIntermediary
import org.spongepowered.configurate.ConfigurationNode

object NodeUtils {
    const val ROOT = "(root)"
    private const val MIN_DISTANCE = 2
    private const val DISTANCE_DIVISOR = 3
    private val SEGMENT = Regex("\"[^\"]*\"|[^.]+")

    fun children(node: ConfigurationNode): List<ConfigurationNode> =
        if (node.isList) node.childrenList() else node.childrenMap().values.toList()

    fun walk(node: ConfigurationNode): Sequence<ConfigurationNode> =
        sequenceOf(node) + children(node).asSequence().flatMap { walk(it) }

    fun leaves(node: ConfigurationNode): List<ConfigurationNode> =
        walk(node).filter { children(it).isEmpty() }.toList()

    fun path(node: ConfigurationNode): String {
        val segments = node.path().map { it.toString() }
        if (segments.isEmpty()) return ROOT
        return segments.joinToString(".") { if (it.isEmpty() || '.' in it) "\"$it\"" else it }
    }

    fun find(root: ConfigurationNode, path: String): ConfigurationNode? {
        val segments = SEGMENT.findAll(path).map { it.value.removeSurrounding("\"") }
        return findChild(root, segments.toList())
    }

    fun suggestPath(root: ConfigurationNode, path: String): String? {
        val limit = maxOf(MIN_DISTANCE, path.length / DISTANCE_DIVISOR)
        return walk(root)
            .drop(1)
            .map { path(it) }
            .map { it to distance(it.lowercase(), path.lowercase()) }
            .filter { (_, distance) -> distance <= limit }
            .minByOrNull { (_, distance) -> distance }
            ?.first
    }

    fun value(node: ConfigurationNode): String {
        val size = children(node).size
        return when {
            node.isMap && size == 0 -> "{}"
            node.isList && size == 0 -> "[]"
            node.isMap -> "{$size}"
            node.isList -> "[$size]"
            else -> scalar(node.rawScalar())
        }
    }

    fun scalar(value: Any?): String {
        if (value is ByteArray) return scalar(Base64.getEncoder().encodeToString(value))
        if (value !is String) return value.toString()
        val escaped =
            value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("\t", "\\t")
        return "\"$escaped\""
    }

    fun type(node: ConfigurationNode): String =
        when {
            node.isMap -> "Map"
            node.isList -> "List"
            else -> node.rawScalar()?.javaClass?.simpleName ?: "null"
        }

    fun comment(node: ConfigurationNode): String? =
        (node as? CommentedConfigurationNodeIntermediary<*>)?.comment()

    fun hints(node: ConfigurationNode): List<String> =
        node.ownHints().map { (hint, value) -> "${hint.identifier()} = $value" }

    private fun findChild(node: ConfigurationNode, segments: List<String>): ConfigurationNode? {
        if (segments.isEmpty()) return node
        val child = children(node).find { it.key().toString() == segments.first() } ?: return null
        return findChild(child, segments.drop(1))
    }

    private fun distance(first: String, second: String): Int {
        val initial = (0..first.length).toList()
        val distances =
            second.fold(initial) { previous, char ->
                first.indices.runningFold(previous.first() + 1) { left, index ->
                    val replaced = previous[index] + if (first[index] == char) 0 else 1
                    minOf(left + 1, previous[index + 1] + 1, replaced)
                }
            }
        return distances.last()
    }
}
