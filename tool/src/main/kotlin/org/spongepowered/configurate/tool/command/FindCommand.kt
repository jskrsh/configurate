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
package org.spongepowered.configurate.tool.command

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.path
import com.github.ajalt.mordant.rendering.TextColors
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.tool.util.NodeUtils

class FindCommand : FileCommand("find") {
    private val file by argument(help = "File to search, - for stdin").path(canBeDir = false)
    private val text by argument(help = "Text to search for, ignoring case")

    override fun help(context: Context): String = "Search keys, values and comments for a text"

    override fun run() {
        val nodes = NodeUtils.walk(load(file)).filter { matches(it) }.toList()
        if (nodes.isEmpty()) throw CliktError("Nothing found for $text")
        nodes.forEach { printNode(it) }
    }

    private fun matches(node: ConfigurationNode): Boolean {
        val candidates = listOfNotNull(node.key(), node.rawScalar(), NodeUtils.comment(node))
        return candidates.any { it.toString().contains(text, ignoreCase = true) }
    }

    private fun printNode(node: ConfigurationNode) {
        echo("${NodeUtils.path(node)} = ${TextColors.green(NodeUtils.value(node))}")
        val comments = NodeUtils.comment(node)?.lines().orEmpty()
        comments
            .filter { it.contains(text, ignoreCase = true) }
            .forEach { echo(TextColors.yellow("  # $it")) }
    }
}
