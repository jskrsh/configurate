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

class ValidateCommandTest {
    @Test
    fun `reports valid and invalid files`(@TempDir directory: Path) {
        val correct = directory.resolve("correct.toml")
        val broken = directory.resolve("broken.toml")
        correct.writeText("key = 1\n")
        broken.writeText("key = \n")

        val result = ValidateCommand().test(listOf(correct.toString(), broken.toString()))

        assertEquals(1, result.statusCode)
        assertTrue("correct.toml" in result.stdout)
        assertTrue("broken.toml:1" in result.stderr)
    }
}
