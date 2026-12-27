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
package org.spongepowered.configurate.tool.launcher

import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.core.context
import com.github.ajalt.clikt.core.parse
import com.github.ajalt.clikt.core.subcommands
import com.github.ajalt.clikt.parameters.options.versionOption
import kotlin.system.exitProcess
import org.spongepowered.configurate.tool.Tool
import org.spongepowered.configurate.tool.ToolConstants
import org.spongepowered.configurate.tool.command.ConvertCommand
import org.spongepowered.configurate.tool.command.DiffCommand
import org.spongepowered.configurate.tool.command.FindCommand
import org.spongepowered.configurate.tool.command.InspectCommand
import org.spongepowered.configurate.tool.command.MergeCommand
import org.spongepowered.configurate.tool.command.SaveCommand
import org.spongepowered.configurate.tool.command.ShowCommand
import org.spongepowered.configurate.tool.command.ValidateCommand
import org.spongepowered.configurate.tool.command.WatchCommand

fun main(args: Array<String>) {
    val version = Tool::class.java.`package`.implementationVersion
    val tool =
        Tool()
            .context { autoEnvvarPrefix = "CONFIGURATE" }
            .versionOption(version ?: ToolConstants.DEVELOPMENT_VERSION)
            .subcommands(
                ShowCommand(),
                InspectCommand(),
                FindCommand(),
                ValidateCommand(),
                SaveCommand(),
                DiffCommand(),
                MergeCommand(),
                ConvertCommand(),
                WatchCommand(),
            )

    try {
        tool.parse(args)
    } catch (e: CliktError) {
        tool.echoFormattedHelp(e)
        exitProcess(if (e is UsageError) ToolConstants.EXIT_USAGE else e.statusCode)
    }
}
