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
package org.spongepowered.configurate.yaml;

import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.composer.Composer;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.parser.ParserImpl;
import org.yaml.snakeyaml.reader.StreamReader;

import java.util.regex.Pattern;

/**
 * Reads the nodes of a YAML document.
 *
 * <p>Keys like {@code on} are strings, even though the same values are read as
 * booleans.</p>
 */
final class YamlComposer extends Composer {

    private static final Pattern TRUE_OR_FALSE = Pattern.compile("true|false", Pattern.CASE_INSENSITIVE);

    YamlComposer(final String document, final YamlResolver resolver, final LoaderOptions options) {
        super(new ParserImpl(new StreamReader(document), options), resolver, options);
    }

    @Override
    protected Node composeKeyNode(final MappingNode node) {
        final Node key = super.composeKeyNode(node);
        if (key instanceof ScalarNode scalar && Tag.BOOL.equals(scalar.getTag()) && !TRUE_OR_FALSE.matcher(scalar.getValue()).matches()) {
            scalar.setTag(Tag.STR);
        }
        return key;
    }

}
