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
package org.spongepowered.configurate.util;

import static java.util.Objects.requireNonNull;

import org.jspecify.annotations.Nullable;

import java.util.Locale;

/**
 * Utility class for more flexible enum lookup.
 *
 * <p>While normally case and punctuation have to match exactly, this method
 * performs lookup that:</p>
 *
 * <ul>
 *     <li>is case-insensitive</li>
 *     <li>ignores underscores, dashes, and surrounding whitespace</li>
 * </ul>
 *
 * <p>If the enum has two fields that are equal except for case and underscores,
 * an exact match will return the appropriate value, and any fuzzy matches will
 * map to the first value in the enum that is applicable.</p>
 *
 * @since 4.0.0
 */
public final class EnumLookup {

    private EnumLookup() {

    }

    private static String processKey(final String key) {
        return key.trim().toLowerCase(Locale.ROOT).replace("_", "").replace("-", "");
    }

    /**
     * Perform a fuzzy lookup of {@code key} in enum {@code clazz}.
     *
     * @param clazz class to find key in
     * @param key key to find
     * @param <T> type of value
     * @return optionally the enum
     * @since 4.0.0
     */
    public static <T extends Enum<T>> @Nullable T lookupEnum(final Class<T> clazz, final String key) {
        requireNonNull(key, "key");
        final T[] constants = requireNonNull(clazz, "clazz").getEnumConstants();
        for (final T constant : constants) {
            if (constant.name().equals(key)) {
                return constant;
            }
        }

        final String processed = processKey(key);
        for (final T constant : constants) {
            if (processKey(constant.name()).equals(processed)) {
                return constant;
            }
        }
        return null;
    }

}
