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

import kotlin.reflect.KClass
import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.NodePath
import org.spongepowered.configurate.ScopedConfigurationNode
import org.spongepowered.configurate.kotlin.typeTokenOf
import org.spongepowered.configurate.serialize.SerializationException

/**
 * An implementation of `contains` that can traverse multiple levels in [path].
 *
 * @see ConfigurationNode.hasChild
 */
operator fun ConfigurationNode.contains(path: Array<Any>): Boolean {
    return hasChild(*path)
}

/**
 * An implementation of `contains` that can traverse multiple levels in [path].
 *
 * @see ConfigurationNode.hasChild
 */
operator fun ConfigurationNode.contains(path: NodePath): Boolean {
    return hasChild(path)
}

/**
 * Contains for a single level.
 *
 * @param path a single path element
 * @see ConfigurationNode.hasChild
 */
operator fun ConfigurationNode.contains(path: Any): Boolean {
    return hasChild(path)
}

/**
 * Get a value from the receiver using the type parameter.
 *
 * @see ConfigurationNode.get
 */
@Throws(SerializationException::class)
inline fun <reified V : Any> ConfigurationNode.get(): V? {
    return get(typeTokenOf<V>())
}

/**
 * Get a value from the receiver using the type parameter.
 *
 * @see ConfigurationNode.get
 */
@Throws(SerializationException::class)
inline fun <reified V : Any> ConfigurationNode.get(default: V): V {
    return get(typeTokenOf(), default)
}

/**
 * Get a value from the receiver using the type parameter.
 *
 * @see ConfigurationNode.get
 */
fun <T : Any> ConfigurationNode.get(type: KClass<T>): T? {
    return get(type.java)
}

/**
 * Get a value from the receiver using the type parameter.
 *
 * @see ConfigurationNode.get
 */
fun <T : Any> ConfigurationNode.get(type: KClass<T>, default: T): T {
    return get(type.java, default)
}

/**
 * Get a value from the receiver using the type parameter.
 *
 * @see ConfigurationNode.get
 */
fun <T : Any> ConfigurationNode.get(type: KClass<T>, default: () -> T): T {
    return get(type.java, default)
}

/**
 * Get a value from the receiver using the type parameter.
 *
 * @see ConfigurationNode.get
 */
@Throws(SerializationException::class)
inline fun <reified V : Any> ConfigurationNode.get(noinline default: () -> V): V {
    return get(typeTokenOf<V>(), default)
}

/**
 * Get a value from the receiver using the type parameter, or throw an exception that contains the
 * path if there is none.
 *
 * @see ConfigurationNode.require
 * @since 4.7.1
 */
@Throws(SerializationException::class)
inline fun <reified V : Any> ConfigurationNode.require(): V {
    return require(typeTokenOf<V>())
}

/**
 * Set a value from the receiver using the type parameter to resolve a serializer.
 *
 * @see ConfigurationNode.set
 */
@Throws(SerializationException::class)
inline fun <reified V : Any> ConfigurationNode.typedSet(value: V?) {
    set(typeTokenOf(), value)
}

/**
 * Get a list value from the receiver using a Kotlin type.
 *
 * @see ConfigurationNode.getList
 */
fun <T : Any> ConfigurationNode.getList(type: KClass<T>): List<T>? {
    return getList(type.java)
}

/**
 * Get a list value from the receiver using a Kotlin type.
 *
 * @see ConfigurationNode.getList
 */
fun <T : Any> ConfigurationNode.getList(type: KClass<T>, default: List<T>): List<T> {
    return getList(type.java, default)
}

/**
 * Get a list from the receiver using the type parameter for its elements, or an empty list if there
 * is none.
 *
 * @see ConfigurationNode.getList
 * @since 4.7.1
 */
@Throws(SerializationException::class)
inline fun <reified V : Any> ConfigurationNode.getList(): List<V> {
    return getList(typeTokenOf<V>()).orEmpty()
}

/**
 * Set a list on the receiver using the type parameter for its elements.
 *
 * @see ConfigurationNode.setList
 * @since 4.7.1
 */
@Throws(SerializationException::class)
inline fun <reified V : Any> ConfigurationNode.setList(values: List<V>?): ConfigurationNode {
    return setList(typeTokenOf<V>(), values)
}

/**
 * Get the child at [path] and configure it with [init].
 *
 * @since 4.7.1
 */
fun <N : ScopedConfigurationNode<N>> N.child(vararg path: Any, init: N.() -> Unit): N {
    val child = node(*path)
    child.init()
    return child
}

/**
 * Add [value] to the end of the list in the receiver.
 *
 * @see ConfigurationNode.appendListNode
 * @since 4.7.1
 */
@Throws(SerializationException::class)
operator fun ConfigurationNode.plusAssign(value: Any) {
    appendListNode().set(value)
}

/**
 * Set a value on the receiver described by a kotlin class.
 *
 * @see ConfigurationNode.set
 */
fun <T : Any> ConfigurationNode.set(type: KClass<T>, value: T?): ConfigurationNode {
    return set(type.java, value)
}

/**
 * Set a value on the receiver described by a kotlin class.
 *
 * @see ConfigurationNode.set
 */
fun <T : Any, N : ScopedConfigurationNode<N>> N.set(type: KClass<T>, value: T?): N {
    return set(type.java, value)
}
