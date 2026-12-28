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
package org.spongepowered.configurate.kotlin

import java.net.URI
import java.net.URL
import java.util.UUID
import org.junit.jupiter.api.Test
import org.spongepowered.configurate.kotlin.extensions.child
import org.spongepowered.configurate.kotlin.extensions.plusAssign

class BuildersTest {
    @Test
    fun `builds attributed nodes`() {
        attributed(
            "ServerPack",
            "version" to "1.15.2",
            "url" to "https://permissionsex.stellardrift.ca",
        ) {
            this.node("a").set("Hello")
            this.node("Game, over").set(5)
            child("Haa") { set("nope") }
            child("list") {
                attributes(mapOf("parameter" to "test"))
                comment("I'm a list!")
                this += "hello"
                this += "world"
            }
        }
    }

    @Test
    fun `builds commented nodes`() {
        commented {
            child("a") {
                set("b")
                comment("The most important thing")
            }
            this.node("cow").set("potato")
            set(UUID.randomUUID())
        }
    }

    @Test
    fun `builds basic nodes`() {
        node {
            this.node("test").set("hello")
            this.node("value").set(URL::class.java, URI.create("https://spongepowered.org").toURL())
        }
    }
}
