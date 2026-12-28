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
package org.spongepowered.configurate;

import java.util.List;
import java.util.Map;

/**
 * How lists that are present in both nodes are handled when merging.
 *
 * @see ConfigurationNode#mergeFrom(ConfigurationNode, ListMergeStrategy)
 * @since 4.7.1
 */
public enum ListMergeStrategy {

    /**
     * Keep the existing list without any changes.
     */
    KEEP,

    /**
     * Merge the entries with the same index if both lists only contain maps.
     * Additional entries of the other list are added at the end.
     *
     * <p>Any other list, as well as an empty one, is kept without
     * any changes.</p>
     */
    BY_INDEX;

    /**
     * Merge the entries of all lists below nodes that are already merged.
     *
     * @param target the node to change
     * @param source the node to take missing values from
     */
    static void mergeEntries(final ConfigurationNode target, final ConfigurationNode source) {
        if (target.isMap() && source.isMap()) {
            for (final Map.Entry<Object, ? extends ConfigurationNode> entry : source.childrenMap().entrySet()) {
                mergeEntries(target.node(entry.getKey()), entry.getValue());
            }
        } else if (isListOfMaps(target) && isListOfMaps(source)) {
            final int existing = target.childrenList().size();
            final List<? extends ConfigurationNode> entries = source.childrenList();
            for (int i = 0; i < entries.size(); ++i) {
                if (i < existing) {
                    target.node(i).mergeFrom(entries.get(i), BY_INDEX);
                } else {
                    target.appendListNode().from(entries.get(i));
                }
            }
        }
    }

    private static boolean isListOfMaps(final ConfigurationNode node) {
        final List<? extends ConfigurationNode> children = node.childrenList();
        return !children.isEmpty() && children.stream().allMatch(ConfigurationNode::isMap);
    }

}
