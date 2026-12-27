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

data class Difference(val path: String, val before: String?, val after: String?) {
    fun format(): String =
        when {
            before == null -> TextColors.green("+ $path = $after")
            after == null -> TextColors.red("- $path = $before")
            else -> TextColors.yellow("~ $path = $before -> $after")
        }
}
