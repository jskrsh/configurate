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
package org.spongepowered.configurate.tool.format

import org.spongepowered.configurate.gson.GsonConfigurationLoader
import org.spongepowered.configurate.hocon.HoconConfigurationLoader
import org.spongepowered.configurate.loader.AbstractConfigurationLoader
import org.spongepowered.configurate.loader.HeaderMode
import org.spongepowered.configurate.properties.PropertiesConfigurationLoader
import org.spongepowered.configurate.toml.TomlConfigurationLoader
import org.spongepowered.configurate.xml.XmlConfigurationLoader
import org.spongepowered.configurate.yaml.NodeStyle
import org.spongepowered.configurate.yaml.YamlConfigurationLoader

object LoaderFactory {
    fun builder(
        format: Format,
        headerMode: HeaderMode,
        keySeparator: String? = null,
        indent: Int = format.defaultIndent,
        style: NodeStyle? = null,
    ): AbstractConfigurationLoader.Builder<*, *> =
        when (format) {
            Format.YAML ->
                YamlConfigurationLoader.builder()
                    .headerMode(headerMode)
                    .indent(indent)
                    .nodeStyle(style)
            Format.JSON -> GsonConfigurationLoader.builder().headerMode(headerMode).indent(indent)
            Format.HOCON -> HoconConfigurationLoader.builder().headerMode(headerMode).indent(indent)
            Format.TOML -> TomlConfigurationLoader.builder().headerMode(headerMode).indent(indent)
            Format.XML -> XmlConfigurationLoader.builder().headerMode(headerMode).indent(indent)
            Format.PROPERTIES ->
                PropertiesConfigurationLoader.builder()
                    .headerMode(headerMode)
                    .keySeparator(keySeparator)
        }
}
