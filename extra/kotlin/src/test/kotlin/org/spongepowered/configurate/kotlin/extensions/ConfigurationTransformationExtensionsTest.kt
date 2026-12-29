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

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.spongepowered.configurate.BasicConfigurationNode
import org.spongepowered.configurate.NodePath
import org.spongepowered.configurate.transformation.ConfigurationTransformation

class ConfigurationTransformationExtensionsTest {
    @Test
    fun `changes every matching node in place`() {
        val node = BasicConfigurationNode.root()
        node.node("servers", "lobby", "port").set(1)
        node.node("servers", "game", "port").set(2)

        ConfigurationTransformation.builder()
            .transform(
                NodePath.path("servers", ConfigurationTransformation.WILDCARD_OBJECT, "port")
            ) { port ->
                port.set(port.int + 10)
            }
            .build()
            .apply(node)

        assertEquals(11, node.node("servers", "lobby", "port").raw())
        assertEquals(12, node.node("servers", "game", "port").raw())
    }

    @Test
    fun `ignores missing nodes`() {
        val node = BasicConfigurationNode.root()

        ConfigurationTransformation.builder()
            .transform(NodePath.path("port")) { port -> port.set(1) }
            .build()
            .apply(node)

        assertTrue(node.node("port").virtual())
    }
}
