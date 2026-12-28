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
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.spongepowered.configurate.BasicConfigurationNode
import org.spongepowered.configurate.NodePath
import org.spongepowered.configurate.serialize.SerializationException

class ConfigurationNodeExtensionsTest {
    @Test
    fun `finds nested paths`() {
        val node = BasicConfigurationNode.root()
        node.node("a", "b").set(1)

        assertTrue(arrayOf<Any>("a", "b") in node)
        assertFalse(arrayOf<Any>("a", "c") in node)
        assertTrue(NodePath.path("a", "b") in node)
        assertTrue("a" in node)
    }

    @Test
    fun `requires a value`() {
        val node = BasicConfigurationNode.root()
        node.node("port").set("8080")

        assertEquals(8080, node.node("port").require<Int>())

        val thrown = assertThrows<SerializationException> { node.node("host").require<String>() }
        assertEquals(NodePath.path("host"), thrown.path())
    }

    @Test
    fun `reads and writes lists`() {
        val node = BasicConfigurationNode.root()
        node.node("ports").setList(listOf(1, 2))
        node.node("ports") += 3

        assertEquals(listOf(1, 2, 3), node.node("ports").getList<Int>())
        assertEquals(emptyList<String>(), node.node("missing").getList<String>())
    }

    @Test
    fun `configures a child`() {
        val node = BasicConfigurationNode.root()
        val child = node.child("server", "port") { set(8080) }

        assertEquals(8080, child.raw())
        assertEquals(8080, node.node("server", "port").raw())
    }
}
