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
import com.github.ajalt.clikt.core.ProgramResult
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.arguments.multiple
import com.github.ajalt.clikt.parameters.types.path
import com.github.ajalt.mordant.rendering.TextColors
import java.nio.file.Path
import org.spongepowered.configurate.tool.ToolConstants

class ValidateCommand : FileCommand("validate") {
    private val files by
        argument(help = "Files to check, - for stdin")
            .path(canBeDir = false)
            .multiple(required = true)

    override fun help(context: Context): String = "Check whether files can be loaded"

    override fun run() {
        val results = files.map { validate(it) }
        if (false in results) throw ProgramResult(ToolConstants.EXIT_FAILURE)
    }

    private fun validate(file: Path): Boolean =
        try {
            load(file)
            echo("${TextColors.green("valid")} $file")
            true
        } catch (e: CliktError) {
            echo("${TextColors.red("invalid")} ${e.message}", err = true)
            false
        }
}
