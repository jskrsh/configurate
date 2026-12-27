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

import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

import java.util.IdentityHashMap;

/**
 * Rejects documents that can't be represented as configuration nodes.
 *
 * <p>Aliases are replaced by a copy of the value they refer to, so they can't
 * be recursive, and must not make the document grow excessively.</p>
 */
final class YamlDocumentChecker {

    private static final long MAX_SIZE_WITH_ALIASES = 10_000_000;
    private static final long IN_PROGRESS = -1;

    private final IdentityHashMap<Node, Long> sizes = new IdentityHashMap<>();
    private long uniqueNodes;

    private YamlDocumentChecker() {}

    static void check(final Node root) {
        new YamlDocumentChecker().size(root);
    }

    /**
     * Get the amount of nodes in a value, including copies made by aliases.
     */
    private long size(final Node node) {
        final Long known = this.sizes.putIfAbsent(node, IN_PROGRESS);
        if (known != null) {
            if (known == IN_PROGRESS) {
                throw new InvalidDocumentException("an alias can't be inside of the value it refers to", node.getStartMark());
            }
            return known;
        }

        ++this.uniqueNodes;
        long size = 1;
        if (node instanceof MappingNode mapping) {
            for (final NodeTuple entry : mapping.getValue()) {
                if (Tag.NULL.equals(entry.getKeyNode().getTag())) {
                    throw new InvalidDocumentException("null can't be used as a key", entry.getKeyNode().getStartMark());
                }
                size += this.size(entry.getKeyNode()) + this.size(entry.getValueNode());
            }
        } else if (node instanceof SequenceNode sequence) {
            for (final Node item : sequence.getValue()) {
                size += this.size(item);
            }
        }
        if (size > MAX_SIZE_WITH_ALIASES && size > this.uniqueNodes) {
            throw new InvalidDocumentException("the document is too large after replacing all aliases", node.getStartMark());
        }
        this.sizes.put(node, size);
        return size;
    }

    private static final class InvalidDocumentException extends MarkedYAMLException {

        private static final long serialVersionUID = 1L;

        InvalidDocumentException(final String problem, final Mark position) {
            super(null, null, problem, position);
        }
    }

}
