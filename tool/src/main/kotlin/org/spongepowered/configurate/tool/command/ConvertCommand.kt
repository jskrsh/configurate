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

import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.core.terminal
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.options.required
import com.github.ajalt.clikt.parameters.types.enum
import com.github.ajalt.clikt.parameters.types.path
import com.github.ajalt.mordant.rendering.TextColors
import org.spongepowered.configurate.AttributedConfigurationNode
import org.spongepowered.configurate.ConfigurateException
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.loader.AbstractConfigurationLoader
import org.spongepowered.configurate.tool.format.Format
import org.spongepowered.configurate.tool.format.LoaderFactory
import org.spongepowered.configurate.tool.option.OutputOptions
import org.spongepowered.configurate.tool.util.CompareUtils
import org.spongepowered.configurate.tool.util.NodeUtils

class ConvertCommand : FileCommand("convert") {
    private val file by argument(help = "File to convert, - for stdin").path(canBeDir = false)
    private val target by
        option("-t", "--to", help = "Format to convert to")
            .enum<Format> { it.name.lowercase() }
            .required()
    private val destination by
        option("-o", "--output", help = "File to write to instead of stdout").path(canBeDir = false)
    private val output by OutputOptions()

    override fun help(context: Context): String = "Convert a file to another format"

    override fun run() {
        val source = load(file)
        val text = serialize(source, target, output)
        findLosses(source, text).forEach { echo(it, err = true) }

        val path = destination
        if (path == null) {
            terminal.rawPrint(text)
            return
        }
        writeFile(path, text)
        echo("Converted $file to $path")
    }

    private fun findLosses(source: ConfigurationNode, text: String): List<String> {
        val converted =
            try {
                LoaderFactory.builder(target, input.headerMode, input.keySeparator)
                    .buildAndLoadString(text)
            } catch (e: ConfigurateException) {
                return listOf(TextColors.red("The result can not be loaded again: ${e.message}"))
            }
        val comments = countComments(source) - countComments(converted)
        val attributes = countAttributes(source) - countAttributes(converted)
        val differences = CompareUtils.compareNodes(source, converted).map { it.format() }
        return listOfNotNull(
            if (comments > 0) TextColors.yellow("Lost comments: $comments") else null,
            if (attributes > 0) TextColors.yellow("Lost attributes: $attributes") else null,
            if (differences.isEmpty()) null else TextColors.yellow("Changed values:"),
        ) + differences
    }

    private fun countComments(root: ConfigurationNode): Int =
        NodeUtils.walk(root).sumOf {
            listOfNotNull(NodeUtils.comment(it), it.ownHint(AbstractConfigurationLoader.FOOTER))
                .size
        }

    private fun countAttributes(root: ConfigurationNode): Int =
        NodeUtils.walk(root).filterIsInstance<AttributedConfigurationNode>().sumOf {
            it.attributes().size
        }
}
