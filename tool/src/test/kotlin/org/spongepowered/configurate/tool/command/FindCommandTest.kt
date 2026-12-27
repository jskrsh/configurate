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

class FindCommandTest {
    @Test
    fun `finds values ignoring case`(@TempDir directory: Path) {
        val file = directory.resolve("config.json")
        file.writeText("""{"name": "Example", "other": 1}""")

        val result = FindCommand().test(listOf(file.toString(), "example"))

        assertEquals("name = \"Example\"", result.stdout.trim())
        assertEquals(1, FindCommand().test(listOf(file.toString(), "missing")).statusCode)
    }
}
