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
import org.yaml.snakeyaml.DumperOptions;

/**
 * Representation of strings in a YAML document.
 *
 * @see YamlConfigurationLoader#SCALAR_STYLE
 * @since 4.6.0
 */
public enum ScalarStyle {

    /**
     * Without any quotes.
     *
     * @since 4.7.0
     */
    PLAIN(DumperOptions.ScalarStyle.PLAIN),

    /**
     * Surrounded by double quotes, with support for escape sequences.
     */
    DOUBLE_QUOTED(DumperOptions.ScalarStyle.DOUBLE_QUOTED),

    /**
     * Surrounded by single quotes.
     */
    SINGLE_QUOTED(DumperOptions.ScalarStyle.SINGLE_QUOTED),

    /**
     * A block introduced by {@code |}, which preserves line breaks.
     */
    LITERAL(DumperOptions.ScalarStyle.LITERAL),

    /**
     * A block introduced by {@code >}, where single line breaks are only used
     * to wrap long lines.
     */
    FOLDED(DumperOptions.ScalarStyle.FOLDED)
    ;

    private final DumperOptions.ScalarStyle snake;

    ScalarStyle(final DumperOptions.ScalarStyle snake) {
        this.snake = snake;
    }

    static DumperOptions.ScalarStyle asSnakeYaml(final ScalarStyle style) {
        return style.snake;
    }

    static @Nullable ScalarStyle fromSnakeYaml(final DumperOptions.ScalarStyle snake) {
        for (final ScalarStyle style : values()) {
            if (style.snake == snake) {
                return style;
            }
        }
        return null;
    }

}
