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

import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.NodePath;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.nodes.ScalarNode;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Replaces scalar values in the text of a document.
 */
final class YamlValueReplacer {

    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    private record Replacement(int start, int end, String text) {}

    private YamlValueReplacer() {
    }

    static String replace(
        final String document,
        final Function<NodePath, @Nullable ScalarNode> scalars,
        final Map<NodePath, String> literals
    ) throws ConfigurateException {
        final NavigableMap<Integer, Replacement> replacements = new TreeMap<>();
        for (final Map.Entry<NodePath, String> literal : literals.entrySet()) {
            final @Nullable ScalarNode scalar = scalars.apply(literal.getKey());
            if (scalar == null) {
                throw new ConfigurateException(literal.getKey(), "The value could not be found in the document", null);
            }
            final Replacement replacement = replacement(document, scalar, literal.getValue());
            replacements.put(replacement.start(), replacement);
        }

        final StringBuilder replaced = new StringBuilder(document);
        for (final Replacement replacement : replacements.descendingMap().values()) {
            replaced.replace(replacement.start(), replacement.end(), replacement.text());
        }
        return replaced.toString();
    }

    private static Replacement replacement(final String document, final ScalarNode scalar, final String literal) {
        final int start = document.offsetByCodePoints(0, scalar.getStartMark().getIndex());
        int end = document.offsetByCodePoints(0, scalar.getEndMark().getIndex());
        while (end > start && (document.charAt(end - 1) == '\n' || document.charAt(end - 1) == '\r')) {
            --end;
        }

        final String anchor = scalar.getAnchor() == null ? "" : "&" + scalar.getAnchor() + " ";
        return new Replacement(start, end, anchor + literal + blockComment(scalar, document.substring(start, end)));
    }

    private static String blockComment(final ScalarNode scalar, final String source) {
        if (scalar.getScalarStyle() != DumperOptions.ScalarStyle.LITERAL && scalar.getScalarStyle() != DumperOptions.ScalarStyle.FOLDED) {
            return "";
        }
        final String indicator = LINE_BREAK.split(source, 2)[0];
        final int comment = indicator.indexOf('#');
        return comment == -1 ? "" : " " + indicator.substring(comment);
    }

}
