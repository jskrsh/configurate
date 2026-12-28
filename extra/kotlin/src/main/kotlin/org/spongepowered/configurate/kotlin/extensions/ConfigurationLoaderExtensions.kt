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

import org.spongepowered.configurate.ConfigurateException
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.kotlin.typeTokenOf
import org.spongepowered.configurate.loader.AbstractConfigurationLoader
import org.spongepowered.configurate.loader.ConfigurationLoader

/**
 * Support data classes annotated with `@ConfigSerializable` in nodes of the created loader.
 *
 * @since 4.7.1
 */
fun <T : AbstractConfigurationLoader.Builder<T, *>> T.dataClasses(): T {
    return defaultOptions { options -> options.dataClasses() }
}

/**
 * Load a value using the type parameter.
 *
 * If there is nothing to load, this is an object with its default values, or null if the type does
 * not have an empty value.
 *
 * @see ConfigurationLoader.load
 * @since 4.7.1
 */
@Throws(ConfigurateException::class)
inline fun <reified T : Any> ConfigurationLoader<*>.loadAs(): T? {
    return load().get(typeTokenOf<T>())
}

/**
 * Save a [value]. Existing content is loaded first, so comments and unknown keys are kept.
 *
 * @see ConfigurationLoader.save
 * @since 4.7.1
 */
@Throws(ConfigurateException::class)
inline fun <reified T : Any> ConfigurationLoader<*>.save(value: T) {
    val node: ConfigurationNode = if (canLoad()) load() else createNode()
    node.set(typeTokenOf<T>(), value)
    save(node)
}
