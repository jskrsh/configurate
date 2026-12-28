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
package org.spongepowered.configurate.tool.format

import java.nio.file.Path
import kotlin.io.path.extension

enum class Format(val extensions: Set<String>, val defaultIndent: Int) {
    YAML(setOf("yml", "yaml"), 2),
    JSON(setOf("json"), 2),
    HOCON(setOf("conf", "hocon"), 4),
    TOML(setOf("toml"), 0),
    XML(setOf("xml"), 2),
    PROPERTIES(setOf("properties"), 0);

    companion object {
        fun detect(file: Path): Format? = entries.find {
            file.extension.lowercase() in it.extensions
        }
    }
}
