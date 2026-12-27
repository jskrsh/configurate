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
import com.github.ajalt.clikt.parameters.types.path
import org.spongepowered.configurate.tool.util.CompareUtils
import org.spongepowered.configurate.tool.util.PrintUtils

class MergeCommand : FileCommand("merge") {
    private val config by argument(help = "File with the current values").path(canBeDir = false)
    private val defaults by argument(help = "File with the default values").path(canBeDir = false)

    override fun help(context: Context): String =
        "Show the result of merging defaults into a file, without changing it"

    override fun run() {
        val current = load(config)
        val merged = current.copy().mergeFrom(load(defaults))
        PrintUtils.tree(merged).forEach { echo(it) }

        echo()
        val differences = CompareUtils.compareNodes(current, merged)
        if (differences.isEmpty()) {
            echo("Nothing is taken from the defaults")
            return
        }
        echo("Taken from the defaults")
        differences.forEach { echo(it.format()) }
    }
}
