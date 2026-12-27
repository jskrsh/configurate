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

import org.yaml.snakeyaml.nodes.NodeId;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.resolver.Resolver;

import java.util.regex.Pattern;

/**
 * Determines the type of plain scalars.
 *
 * <p>YAML 1.1 has some surprising types, which have been removed in YAML 1.2:
 * {@code on} and {@code no} are booleans, {@code 12:30} is the number 750, and
 * {@code 010} is the number 8. These values, as well as dates, are read as
 * strings instead, so they are kept as they have been written.</p>
 */
final class YamlResolver extends Resolver {

    private static final Pattern BOOLEAN = Pattern.compile("true|True|TRUE|false|False|FALSE");
    private static final Pattern INTEGER = Pattern.compile("[-+]?(?:0|[1-9][0-9_]*|0b_*[01][01_]*|0x_*[0-9a-fA-F][0-9a-fA-F_]*)");
    private static final Pattern DECIMAL = Pattern.compile(
        "[-+]?(?:(?:[0-9][0-9_]*\\.[0-9_]*|\\.[0-9][0-9_]*)(?:[eE][-+]?[0-9]+)?|[0-9][0-9_]*[eE][-+]?[0-9]+|\\.(?:inf|Inf|INF))"
            + "|\\.(?:nan|NaN|NAN)");
    private static final int MAX_KEYWORD_LENGTH = 10;

    /**
     * Resolves types the way other YAML 1.1 parsers do.
     */
    private static final Resolver YAML_1_1 = new Resolver();

    /**
     * Get whether a string would be read as another type by YAML 1.1 parsers
     * when it isn't quoted.
     */
    static boolean isAmbiguous(final String value) {
        return !YAML_1_1.resolve(NodeId.scalar, value, true).equals(Tag.STR);
    }

    @Override
    protected void addImplicitResolvers() {
        this.addImplicitResolver(Tag.BOOL, BOOLEAN, "tTfF", MAX_KEYWORD_LENGTH);
        this.addImplicitResolver(Tag.INT, INTEGER, "-+0123456789");
        this.addImplicitResolver(Tag.FLOAT, DECIMAL, "-+0123456789.");
        this.addImplicitResolver(Tag.MERGE, MERGE, "<", MAX_KEYWORD_LENGTH);
        this.addImplicitResolver(Tag.NULL, NULL, "~nN\0", MAX_KEYWORD_LENGTH);
        this.addImplicitResolver(Tag.NULL, EMPTY, null, MAX_KEYWORD_LENGTH);
    }

}
