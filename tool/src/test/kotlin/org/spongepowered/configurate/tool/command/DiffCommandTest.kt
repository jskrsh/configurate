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

import com.github.ajalt.clikt.testing.test
import java.nio.file.Path
import kotlin.io.path.writeText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class DiffCommandTest {
    @Test
    fun `treats equal values in different formats as equal`(@TempDir directory: Path) {
        val yaml = directory.resolve("config.yml")
        val toml = directory.resolve("config.toml")
        yaml.writeText("a: 1\nb: text\n")
        toml.writeText("b = \"text\"\na = 1\n")

        assertEquals(0, DiffCommand().test(listOf(yaml.toString(), toml.toString())).statusCode)
    }

    @Test
    fun `shows changed, removed and added values`(@TempDir directory: Path) {
        val before = directory.resolve("before.yml")
        val after = directory.resolve("after.yml")
        before.writeText("a: 1\nb: 2\n")
        after.writeText("a: 3\nc: 4\n")

        val result = DiffCommand().test(listOf(before.toString(), after.toString()))

        assertEquals(1, result.statusCode)
        assertEquals(listOf("~ a = 1 -> 3", "- b = 2", "+ c = 4"), result.stdout.trim().lines())
    }
}
