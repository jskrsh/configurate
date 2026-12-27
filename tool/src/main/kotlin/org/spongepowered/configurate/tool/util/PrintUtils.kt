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

import com.github.ajalt.mordant.rendering.TextColors
import java.nio.file.Path
import org.spongepowered.configurate.AttributedConfigurationNode
import org.spongepowered.configurate.ConfigurateException
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.loader.ParsingException

object PrintUtils {
    private const val UNKNOWN_ERROR = "Unknown error"
    private const val EMPTY = "   "
    private val UNICODE = System.out.charset().newEncoder().canEncode("├└│─")
    private val BRANCH = if (UNICODE) "├─ " else "+- "
    private val LAST = if (UNICODE) "└─ " else "`- "
    private val LINE = if (UNICODE) "│  " else "|  "

    fun tree(
        root: ConfigurationNode,
        showHints: Boolean = false,
        depth: Int = Int.MAX_VALUE,
    ): List<String> =
        listOf(title(NodeUtils.ROOT, root)) +
            details(root, "", showHints) +
            children(root, "", showHints, depth)

    fun error(file: Path, text: String, error: ConfigurateException): String {
        val messages = listOfNotNull(error.rawMessage(), error.cause?.message).distinct()
        if (error !is ParsingException || error.line() < 1) {
            return "$file: ${messages.joinToString(": ").ifEmpty { UNKNOWN_ERROR }}"
        }

        val line = error.line()
        val column = error.column()
        val location = if (column > 0) "$file:$line:$column" else "$file:$line"
        val source = text.lines().getOrNull(line - 1).orEmpty()
        val prefix = "$line | "
        val hasMarker = column in 1..source.length + 1
        return listOfNotNull(
                "$location: ${messages.firstOrNull() ?: UNKNOWN_ERROR}",
                prefix + source,
                if (hasMarker) " ".repeat(prefix.length + column - 1) + "^" else null,
            )
            .joinToString("\n")
    }

    private fun children(
        parent: ConfigurationNode,
        prefix: String,
        showHints: Boolean,
        depth: Int,
    ): List<String> {
        if (depth == 0) return emptyList()
        val nodes = NodeUtils.children(parent)
        return nodes.flatMapIndexed { index, node ->
            val isLast = index == nodes.lastIndex
            val branch = if (isLast) LAST else BRANCH
            val childPrefix = prefix + if (isLast) EMPTY else LINE
            listOf(TextColors.gray(prefix + branch) + title(node.key().toString(), node)) +
                details(node, childPrefix, showHints) +
                children(node, childPrefix, showHints, depth - 1)
        }
    }

    private fun title(name: String, node: ConfigurationNode): String {
        val key = TextColors.brightBlue(name)
        val value = NodeUtils.value(node)
        if (node.isMap || node.isList) return "$key ${TextColors.gray(value)}"
        val type = TextColors.gray("(${NodeUtils.type(node)})")
        return "$key = ${TextColors.green(value)} $type"
    }

    private fun details(
        node: ConfigurationNode,
        prefix: String,
        showHints: Boolean,
    ): List<String> {
        val comments = NodeUtils.comment(node)?.lines().orEmpty()
        val hints = if (showHints) NodeUtils.hints(node) else emptyList()
        val lines =
            tag(node) +
                comments.map { TextColors.yellow("# $it") } +
                hints.map { TextColors.magenta("@ $it") }
        return lines.map { TextColors.gray(prefix) + it }
    }

    private fun tag(node: ConfigurationNode): List<String> {
        if (node !is AttributedConfigurationNode) return emptyList()
        val attributes = node.attributes().map { (name, value) -> " $name=\"$value\"" }
        return listOf(TextColors.cyan("<${node.tagName()}${attributes.joinToString("")}>"))
    }
}
