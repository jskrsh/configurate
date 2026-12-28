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
package org.spongepowered.configurate.kotlin.extensions

import java.nio.file.Path
import kotlin.io.path.readText
import kotlin.io.path.writeText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.spongepowered.configurate.objectmapping.ConfigSerializable
import org.spongepowered.configurate.yaml.NodeStyle
import org.spongepowered.configurate.yaml.YamlConfigurationLoader

class ConfigurationLoaderExtensionsTest {
    @ConfigSerializable data class Server(val host: String = "localhost", val maxPlayers: Int = 20)

    private fun loader(file: Path): YamlConfigurationLoader {
        return YamlConfigurationLoader.builder()
            .path(file)
            .nodeStyle(NodeStyle.BLOCK)
            .dataClasses()
            .build()
    }

    @Test
    fun `loads and saves data classes`(@TempDir directory: Path) {
        val loader = loader(directory.resolve("config.yml"))
        assertNull(loader.loadAs<Server>())

        loader.save(Server("example.com"))
        assertEquals(Server("example.com", 20), loader.loadAs<Server>())
    }

    @Test
    fun `keeps comments and unknown keys when saving`(@TempDir directory: Path) {
        val file = directory.resolve("config.yml")
        file.writeText("# The address\nhost: localhost # inline\nother: 1\n")

        loader(file).save(Server("example.com", 5))

        val lines = file.readText().lines()
        assertEquals("host: example.com # inline", lines.single { it.startsWith("host") })
        assertEquals("other: 1", lines.single { it.startsWith("other") })
        assertEquals("max-players: 5", lines.single { it.startsWith("max-players") })
    }
}
