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
import java.lang.reflect.Type
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.serialize.SerializationException
import org.spongepowered.configurate.tool.util.NodeUtils

class InspectCommand : FileCommand("inspect") {
    private val file by argument(help = "File to read, - for stdin").path(canBeDir = false)
    private val path by argument(help = "Path of the node, such as database.port or list.0")

    override fun help(context: Context): String =
        "Show everything about a single node and which types it can be read as"

    override fun run() {
        val root = load(file)
        val node = NodeUtils.find(root, path) ?: throw CliktError(notFoundMessage(root))

        printRow("Path", NodeUtils.path(node))
        printRow("Type", NodeUtils.type(node))
        printRow("Value", NodeUtils.value(node))
        NodeUtils.comment(node)?.lines().orEmpty().forEach { printRow("Comment", it) }
        NodeUtils.hints(node).forEach { printRow("Hint", it) }
        echo()
        echo("Readable as")
        TYPES.forEach { (name, type) -> printRow("  $name", read(node, type)) }
    }

    private fun notFoundMessage(root: ConfigurationNode): String {
        val suggestion = NodeUtils.suggestPath(root, path) ?: return "There is no node at $path"
        return "There is no node at $path, did you mean $suggestion?"
    }

    private fun read(node: ConfigurationNode, type: Type): String =
        try {
            TextColors.green(NodeUtils.scalar(node.get(type)))
        } catch (e: SerializationException) {
            TextColors.red(e.rawMessage() ?: "not possible")
        }

    private fun printRow(name: String, value: String) {
        echo(TextColors.brightBlue(name.padEnd(COLUMN_WIDTH)) + value)
    }

    companion object {
        private const val COLUMN_WIDTH = 12
        private val TYPES: Map<String, Type> =
            mapOf(
                "String" to String::class.java,
                "int" to Int::class.javaObjectType,
                "long" to Long::class.javaObjectType,
                "float" to Float::class.javaObjectType,
                "double" to Double::class.javaObjectType,
                "boolean" to Boolean::class.javaObjectType,
            )
    }
}
