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
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.int
import com.github.ajalt.clikt.parameters.types.path
import com.github.ajalt.clikt.parameters.types.restrictTo
import com.github.ajalt.mordant.rendering.TextColors
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.tool.util.NodeUtils
import org.spongepowered.configurate.tool.util.PrintUtils

class ShowCommand : FileCommand("show") {
    private val file by argument(help = "File to show, - for stdin").path(canBeDir = false)
    private val flat by option("--flat", help = "Print one path and value per line").flag()
    private val hints by option("--hints", help = "Show representation hints").flag()
    private val depth by
        option("--depth", help = "Maximum depth of the tree")
            .int()
            .restrictTo(min = 0)
            .default(Int.MAX_VALUE)

    override fun help(context: Context): String = "Show the nodes of a file"

    override fun run() {
        val root = load(file)
        if (flat) {
            printFlat(root)
            return
        }

        val header = root.options().header()?.lines().orEmpty()
        header.forEach { echo(TextColors.yellow("# $it")) }
        PrintUtils.tree(root, hints, depth).forEach { echo(it) }
    }

    private fun printFlat(root: ConfigurationNode) {
        NodeUtils.leaves(root).forEach {
            echo("${NodeUtils.path(it)} = ${TextColors.green(NodeUtils.value(it))}")
        }
    }
}
