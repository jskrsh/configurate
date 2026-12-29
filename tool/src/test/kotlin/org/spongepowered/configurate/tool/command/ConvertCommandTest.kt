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

class ConvertCommandTest {
    @Test
    fun `warns about lost comments`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("a: 1\n# Comment\nb: 2\n")

        val result = ConvertCommand().test(listOf("--to", "json", file.toString()))

        assertEquals(0, result.statusCode)
        assertTrue("\"b\": 2" in result.stdout)
        assertTrue("Lost comments: 1" in result.stderr)
    }

    @Test
    fun `writes the result to the output file`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        val output = directory.resolve("config.toml")
        file.writeText("a: 1\n")

        ConvertCommand().test(listOf("--to", "toml", "-o", output.toString(), file.toString()))

        assertEquals("a = 1", output.readText().trim())
    }

    @Test
    fun `splits keys of properties files`(@TempDir directory: Path) {
        val file = directory.resolve("server.properties")
        val output = directory.resolve("server.yml")
        file.writeText("query.port=25565\n")

        ConvertCommand()
            .test(listOf("--to", "yaml", "--key-separator", ".", "-o", "$output", "$file"))

        assertEquals("query:\n  port: '25565'", output.readText().trim())
    }

    @Test
    fun `keeps binary values`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("data: !!binary AQID\n")

        val result = ConvertCommand().test(listOf("--to", "json", file.toString()))

        assertTrue("\"data\": \"AQID\"" in result.stdout)
        assertEquals("", result.stderr)
    }
}
