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

class ShowCommandTest {
    @Test
    fun `prints one path and value per line`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("database:\n  port: 25\nhosts:\n- a.b\n")

        val result = ShowCommand().test(listOf("--flat", file.toString()))

        assertEquals(0, result.statusCode)
        assertEquals(
            listOf("database.port = 25", "hosts.0 = \"a.b\""),
            result.stdout.trim().lines(),
        )
    }

    @Test
    fun `hides nodes below the maximum depth`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("database:\n  port: 25\n")

        val result = ShowCommand().test(listOf("--depth", "1", file.toString()))

        assertTrue("database {1}" in result.stdout)
        assertTrue("port" !in result.stdout)
    }

    @Test
    fun `counts header lines in error positions`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("# header\n\nkey: value: other\n")

        val result = ShowCommand().test(listOf(file.toString()))

        assertEquals(1, result.statusCode)
        assertTrue("config.yml:3:" in result.stderr)
        assertTrue("3 | key: value: other" in result.stderr)
    }
}
