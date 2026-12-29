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
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.NodePath;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.nodes.CollectionNode;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;

import java.util.Map;

/**
 * Constructs the values of a YAML document, and applies its comments and
 * scalar styles to the resulting configuration nodes.
 */
final class YamlConstructor extends Constructor {

    YamlConstructor(final LoaderOptions options) {
        super(options);
    }

    void construct(final Node document, final Map<Node, YamlCommentCollector.Comment> comments, final CommentedConfigurationNode node) {
        node.raw(this.constructDocument(document));
        this.applyRepresentation(document, comments, node);
    }

    void mergeKeys(final Node document) {
        this.constructDocument(document);
    }

    @Nullable ScalarNode findScalar(final Node document, final NodePath path) {
        @Nullable Node node = document;
        for (final Object key : path) {
            node = this.findChild(node, key);
        }
        return node instanceof ScalarNode scalar ? scalar : null;
    }

    private @Nullable Node findChild(final @Nullable Node parent, final Object key) {
        @Nullable Node child = null;
        if (parent instanceof MappingNode mapping) {
            for (final NodeTuple entry : mapping.getValue()) {
                if (key.equals(this.constructObject(entry.getKeyNode()))) {
                    child = entry.getValueNode();
                }
            }
        } else if (parent instanceof SequenceNode sequence && key instanceof Integer index) {
            child = sequence.getValue().stream()
                .filter(item -> !this.isNull(item))
                .skip(index)
                .findFirst()
                .orElse(null);
        }
        return child;
    }

    private boolean isNull(final Node item) {
        return item instanceof ScalarNode && this.constructObject(item) == null;
    }

    private void applyRepresentation(
        final Node source,
        final Map<Node, YamlCommentCollector.Comment> comments,
        final CommentedConfigurationNode node
    ) {
        if (source instanceof CollectionNode<?> collection && !collection.getValue().isEmpty()) {
            node.hint(YamlConfigurationLoader.COLLECTION_STYLE, NodeStyle.fromSnakeYaml(collection.getFlowStyle()));
        }

        if (source instanceof MappingNode mapping && node.isMap()) {
            for (final NodeTuple entry : mapping.getValue()) {
                final @Nullable Object key = this.constructObject(entry.getKeyNode());
                if (key != null && node.hasChild(key)) {
                    applyComment(comments.get(entry.getKeyNode()), node.node(key));
                    this.applyRepresentation(entry.getValueNode(), comments, node.node(key));
                }
            }
        } else if (source instanceof SequenceNode sequence && node.isList()) {
            int index = 0;
            for (final Node item : sequence.getValue()) {
                if (this.isNull(item)) {
                    continue;
                }
                final CommentedConfigurationNode child = node.node(index++);
                applyComment(comments.get(item), child);
                this.applyRepresentation(item, comments, child);
            }
        } else if (source instanceof ScalarNode scalar && Tag.STR.equals(scalar.getTag())) {
            final @Nullable ScalarStyle style = ScalarStyle.fromSnakeYaml(scalar.getScalarStyle());
            if (style != ScalarStyle.PLAIN || YamlResolver.isAmbiguous(scalar.getValue())) {
                node.hint(YamlConfigurationLoader.SCALAR_STYLE, style);
            }
        }
    }

    private static void applyComment(final YamlCommentCollector.@Nullable Comment comment, final CommentedConfigurationNode node) {
        if (comment == null) {
            return;
        }
        if (comment.text() != null) {
            node.comment(comment.text());
        }
        if (comment.inline()) {
            node.hint(YamlConfigurationLoader.INLINE_COMMENT, true);
        }
        if (!comment.blankLines().isEmpty()) {
            node.hint(YamlConfigurationLoader.BLANK_LINES, comment.blankLines());
        }
    }

}
