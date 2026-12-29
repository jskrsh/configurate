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
package org.spongepowered.configurate.tool.option

import com.github.ajalt.clikt.parameters.groups.OptionGroup
import com.github.ajalt.clikt.parameters.options.check
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.clikt.parameters.types.enum
import org.spongepowered.configurate.loader.HeaderMode
import org.spongepowered.configurate.tool.format.Format

class InputOptions : OptionGroup(name = "Input options") {
    val format by
        option("-f", "--format", help = "Format of the input, detected from the file extension")
            .enum<Format> { it.name.lowercase() }

    val headerMode by
        option("--header-mode", help = "How to handle the header of the input")
            .enum<HeaderMode> { it.name.lowercase() }
            .default(HeaderMode.PRESERVE)

    val keySeparator by
        option("--key-separator", help = "Text that splits keys in properties files, such as .")
            .check("must not be empty") { it.isNotEmpty() }
}
