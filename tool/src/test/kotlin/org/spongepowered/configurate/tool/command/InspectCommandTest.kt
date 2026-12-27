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
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class InspectCommandTest {
    @Test
    fun `shows type and comment of a node`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("database:\n  # The port\n  port: 25\n")

        val result = InspectCommand().test(listOf(file.toString(), "database.port"))

        assertEquals(0, result.statusCode)
        assertTrue("Integer" in result.stdout)
        assertTrue("The port" in result.stdout)
    }

    @Test
    fun `finds keys that contain dots`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("a.b:\n  c: 1\n")

        val result = InspectCommand().test(listOf(file.toString(), "\"a.b\".c"))

        assertEquals(0, result.statusCode)
    }

    @Test
    fun `suggests a similar path`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("database:\n  port: 25\n")

        val result = InspectCommand().test(listOf(file.toString(), "databse.port"))

        assertEquals(1, result.statusCode)
        assertTrue("did you mean database.port?" in result.stderr)
    }
}
