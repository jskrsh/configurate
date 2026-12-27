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
import kotlin.io.path.readText
import kotlin.io.path.writeText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class SaveCommandTest {
    @Test
    fun `shows changes without writing the file`(@TempDir directory: Path) {
        val file = directory.resolve("config.json")
        val text = """{"key":1}"""
        file.writeText(text)

        val result = SaveCommand().test(listOf(file.toString()))

        assertEquals(1, result.statusCode)
        assertTrue("+  \"key\": 1" in result.stdout)
        assertEquals(text, file.readText())
    }

    @Test
    fun `writes the file when requested`(@TempDir directory: Path) {
        val file = directory.resolve("config.json")
        file.writeText("""{"key":1}""")

        assertEquals(0, SaveCommand().test(listOf("--write", file.toString())).statusCode)

        val result = SaveCommand().test(listOf(file.toString()))
        assertEquals(0, result.statusCode)
        assertEquals("Nothing changes", result.stdout.trim())
    }
}
