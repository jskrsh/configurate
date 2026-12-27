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
/**
 * Core API of Configurate, a node-based configuration library.
 */
module com.jskrsh.configurate {
    requires transitive io.leangen.geantyref;
    requires transitive net.kyori.option;
    requires static transitive org.jspecify;
    requires static com.google.errorprone.annotations;
    requires static java.compiler; // generated sources

    exports org.spongepowered.configurate;
    exports org.spongepowered.configurate.loader;
    exports org.spongepowered.configurate.objectmapping;
    exports org.spongepowered.configurate.objectmapping.meta;
    exports org.spongepowered.configurate.reactive;
    exports org.spongepowered.configurate.reference;
    exports org.spongepowered.configurate.serialize;
    exports org.spongepowered.configurate.transformation;
    exports org.spongepowered.configurate.util;

    uses org.spongepowered.configurate.loader.ConfigurationFormat;
}
