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
import com.github.ajalt.clikt.core.UsageError
import com.github.ajalt.clikt.parameters.arguments.argument
import com.github.ajalt.clikt.parameters.types.path
import java.nio.file.FileSystems
import java.nio.file.Path
import java.nio.file.StandardWatchEventKinds
import java.nio.file.WatchKey
import java.nio.file.WatchService
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.tool.ToolConstants
import org.spongepowered.configurate.tool.util.CompareUtils

class WatchCommand : FileCommand("watch") {
    private val file by argument(help = "File to watch").path(canBeDir = false)

    override fun help(context: Context): String =
        "Show changed values and errors every time a file is saved"

    override fun run() {
        if (isStdin(file)) throw UsageError("watch needs a file")
        val initial = load(file)
        val target = file.toRealPath()

        FileSystems.getDefault().newWatchService().use { service ->
            target.parent.register(
                service,
                StandardWatchEventKinds.ENTRY_CREATE,
                StandardWatchEventKinds.ENTRY_MODIFY,
            )
            echo("Watching $file, press Ctrl+C to stop")
            watch(service, target.fileName, initial)
        }
    }

    private tailrec fun watch(service: WatchService, name: Path, previous: ConfigurationNode) {
        val current = if (isChanged(service.take(), name)) reload(previous) else previous
        watch(service, name, current)
    }

    private fun isChanged(key: WatchKey, name: Path): Boolean {
        Thread.sleep(ToolConstants.WATCH_DELAY_MILLIS)
        val changed = key.pollEvents().any { it.context() == name }
        key.reset()
        return changed
    }

    private fun reload(previous: ConfigurationNode): ConfigurationNode =
        try {
            val current = load(file)
            val differences = CompareUtils.compareNodes(previous, current)
            if (differences.isNotEmpty()) echo()
            differences.forEach { echo(it.format()) }
            current
        } catch (e: CliktError) {
            echo()
            echo(e.message, err = true)
            previous
        }
}
