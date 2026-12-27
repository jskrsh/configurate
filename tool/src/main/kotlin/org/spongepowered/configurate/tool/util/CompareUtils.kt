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
package org.spongepowered.configurate.tool.util

import com.github.ajalt.mordant.rendering.TextColors
import com.github.difflib.DiffUtils
import com.github.difflib.UnifiedDiffUtils
import org.spongepowered.configurate.ConfigurationNode

object CompareUtils {
    private const val CONTEXT_LINES = 3

    fun compareNodes(before: ConfigurationNode, after: ConfigurationNode): List<Difference> {
        val oldValues = values(before)
        val newValues = values(after)
        return (oldValues.keys + newValues.keys)
            .map { Difference(it, oldValues[it], newValues[it]) }
            .filter { it.before != it.after }
    }

    fun compareText(name: String, before: String, after: String): List<String> {
        val lines = before.lines()
        val patch = DiffUtils.diff(lines, after.lines())
        return UnifiedDiffUtils.generateUnifiedDiff(
                name,
                "$name (saved)",
                lines,
                patch,
                CONTEXT_LINES,
            )
            .map { color(it) }
    }

    private fun values(root: ConfigurationNode): Map<String, String> =
        NodeUtils.leaves(root).associate { NodeUtils.path(it) to NodeUtils.value(it) }

    private fun color(line: String): String =
        when (line.firstOrNull()) {
            '+' -> TextColors.green(line)
            '-' -> TextColors.red(line)
            '@' -> TextColors.cyan(line)
            else -> line
        }
}
