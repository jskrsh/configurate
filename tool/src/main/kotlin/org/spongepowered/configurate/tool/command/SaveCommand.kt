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
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import com.github.ajalt.clikt.parameters.options.flag
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.path
import org.spongepowered.configurate.tool.ToolConstants
import org.spongepowered.configurate.tool.option.OutputOptions
import org.spongepowered.configurate.tool.util.CompareUtils

class SaveCommand : FileCommand("save") {
    private val file by argument(help = "File to load and save, - for stdin").path(canBeDir = false)
    private val write by option("-w", "--write", help = "Write the result to the file").flag()
    private val output by OutputOptions()

    override fun help(context: Context): String =
        "Show what changes when Configurate loads and saves a file"

    override fun run() {
        if (write && isStdin(file)) throw UsageError("--write needs a file")

        val before = readFile(file)
        val after = serialize(parse(file, before), formatOf(file), output)
        val changes = CompareUtils.compareText(file.toString(), before, after)
        if (changes.isEmpty()) {
            echo("Nothing changes")
            return
        }

        changes.forEach { echo(it) }
        if (!write) throw ProgramResult(ToolConstants.EXIT_FAILURE)
        writeFile(file, after)
    }
}
