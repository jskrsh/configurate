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

class MergeCommandTest {
    @Test
    fun `takes missing values from the defaults`(@TempDir directory: Path) {
        val config = directory.resolve("config.yml")
        val defaults = directory.resolve("defaults.yml")
        config.writeText("a: 1\n")
        defaults.writeText("a: 2\nb: 3\n")

        val result = MergeCommand().test(listOf(config.toString(), defaults.toString()))

        assertEquals(0, result.statusCode)
        assertTrue("a = 1" in result.stdout)
        assertTrue("+ b = 3" in result.stdout)
    }
}
