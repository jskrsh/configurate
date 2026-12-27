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
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.path
import org.spongepowered.configurate.tool.ToolConstants
import org.spongepowered.configurate.tool.util.CompareUtils

class DiffCommand : FileCommand("diff") {
    private val before by argument(help = "Original file").path(canBeDir = false)
    private val after by argument(help = "File to compare with").path(canBeDir = false)

    override fun help(context: Context): String =
        "Compare the values of two files, which can have different formats"

    override fun run() {
        val differences = CompareUtils.compareNodes(load(before), load(after))
        if (differences.isEmpty()) {
            echo("No differences")
            return
        }

        differences.forEach { echo(it.format()) }
        throw ProgramResult(ToolConstants.EXIT_FAILURE)
    }
}
