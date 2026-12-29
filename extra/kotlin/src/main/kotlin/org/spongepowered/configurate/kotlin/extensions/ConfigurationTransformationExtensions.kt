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

import org.spongepowered.configurate.ConfigurationNode
import org.spongepowered.configurate.NodePath
import org.spongepowered.configurate.transformation.ConfigurationTransformation

/**
 * Change the node at [path] without moving it. Nothing happens if there is no such node.
 *
 * @see ConfigurationTransformation.Builder.addAction
 * @since 4.7.3
 */
fun ConfigurationTransformation.Builder.transform(
    path: NodePath,
    action: (ConfigurationNode) -> Unit,
): ConfigurationTransformation.Builder {
    return addAction(path) { _, node ->
        action(node)
        null
    }
}
