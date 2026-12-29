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

import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.CliktError
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.groups.provideDelegate
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.isRegularFile
import org.spongepowered.configurate.ConfigurateException
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.loader.HeaderMode
import org.spongepowered.configurate.tool.ToolConstants
import org.spongepowered.configurate.tool.format.Format
import org.spongepowered.configurate.tool.format.LoaderFactory
import org.spongepowered.configurate.tool.option.InputOptions
import org.spongepowered.configurate.tool.option.OutputOptions
import org.spongepowered.configurate.tool.util.PrintUtils

abstract class FileCommand(name: String) : CliktCommand(name) {
    protected val input by InputOptions()

    protected fun load(file: Path): ConfigurationNode = parse(file, readFile(file))

    protected fun readFile(file: Path): String {
        if (isStdin(file)) return System.`in`.bufferedReader().readText()
        if (!file.isRegularFile()) throw UsageError("$file is not a file")
        return try {
            Files.readString(file)
        } catch (e: IOException) {
            throw CliktError("Could not read $file: $e", e)
        }
    }

    protected fun writeFile(file: Path, text: String) {
        try {
            Files.writeString(file, text)
        } catch (e: IOException) {
            throw CliktError("Could not write $file: $e", e)
        }
    }

    protected fun parse(file: Path, text: String): ConfigurationNode {
        val format = formatOf(file)
        return try {
            LoaderFactory.builder(format, input.headerMode, input.keySeparator)
                .buildAndLoadString(text)
        } catch (e: ConfigurateException) {
            val error = findErrorWithoutHeader(format, text) ?: e
            throw CliktError(PrintUtils.error(file, text, error), error)
        }
    }

    protected fun serialize(
        node: ConfigurationNode,
        format: Format,
        output: OutputOptions,
    ): String {
        val indent = output.indent ?: format.defaultIndent
        return try {
            LoaderFactory.builder(
                    format,
                    input.headerMode,
                    input.keySeparator,
                    indent,
                    output.style,
                )
                .buildAndSaveString(node)
        } catch (e: ConfigurateException) {
            throw CliktError("Could not save as ${format.name}: ${e.message}", e)
        }
    }

    protected fun formatOf(file: Path): Format =
        input.format
            ?: Format.detect(file)
            ?: throw UsageError("Could not detect the format of $file, set it with --format")

    protected fun isStdin(file: Path): Boolean = file.toString() == ToolConstants.STDIN

    private fun findErrorWithoutHeader(format: Format, text: String): ConfigurateException? =
        try {
            LoaderFactory.builder(format, HeaderMode.PRESET, input.keySeparator)
                .buildAndLoadString(text)
            null
        } catch (e: ConfigurateException) {
            e
        }
}
