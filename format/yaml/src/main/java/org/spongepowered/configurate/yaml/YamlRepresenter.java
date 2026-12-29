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
import org.spongepowered.configurate.CommentedConfigurationNodeIntermediary;
import org.spongepowered.configurate.ConfigurationNode;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.comments.CommentLine;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.nodes.CollectionNode;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.nodes.Tag;
import org.yaml.snakeyaml.representer.Representer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Represents configuration nodes as YAML, including their comments and
 * scalar styles.
 */
final class YamlRepresenter extends Representer {

    /**
     * Matches everything YAML treats as a line break, which would otherwise
     * end the comment early.
     */
    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    private static final Pattern UNICODE_LINE_BREAK = Pattern.compile("[\\x85\\u2028\\u2029]");

    private static final Pattern TRAILING_BLANK_LINE = Pattern.compile("(^|\\n)\\n\\z");

    private static final CommentLine BLANK_LINE = new CommentLine(null, null, "", CommentType.BLANK_LINE);

    private final int maxSimpleKeyLength;
    private final boolean emitComments;

    YamlRepresenter(final DumperOptions options, final boolean emitComments) {
        super(options);
        this.maxSimpleKeyLength = options.getMaxSimpleKeyLength();
        this.emitComments = emitComments;
        this.multiRepresenters.put(ConfigurationNode.class, data -> this.representNode((ConfigurationNode) data));
    }

    private Node representNode(final ConfigurationNode node) {
        if (node.isMap()) {
            return this.representMap(node.childrenMap(), this.collectionStyle(node));
        } else if (node.isList()) {
            return this.representList(node.childrenList(), this.collectionStyle(node));
        } else {
            return this.representScalar(node);
        }
    }

    private Node representScalar(final ConfigurationNode node) {
        final @Nullable Object value = node.rawScalar();
        final Node represented = this.representData(isSupported(value) ? value : value.toString());
        if (!(represented instanceof ScalarNode scalar) || !Tag.STR.equals(scalar.getTag())) {
            return represented;
        }

        @Nullable ScalarStyle style = node.hint(YamlConfigurationLoader.SCALAR_STYLE);
        if (UNICODE_LINE_BREAK.matcher(scalar.getValue()).find()) { // only kept when escaped
            style = ScalarStyle.DOUBLE_QUOTED;
        } else if (YamlResolver.isAmbiguous(scalar.getValue())) {
            style = style == null ? ScalarStyle.SINGLE_QUOTED : style;
        } else if (style == ScalarStyle.PLAIN) {
            // the default is better at handling multiple lines
            style = null;
        }
        return style == null ? represented : this.representScalar(scalar.getTag(), scalar.getValue(), ScalarStyle.asSnakeYaml(style));
    }

    /**
     * Get whether a value can be read again. Nodes from other formats can have
     * types that don't exist in YAML.
     */
    private static boolean isSupported(final @Nullable Object value) {
        return value == null || value instanceof Number || value instanceof Boolean || value instanceof Date || value instanceof byte[];
    }

    private DumperOptions.FlowStyle collectionStyle(final ConfigurationNode node) {
        if (this.getDefaultFlowStyle() != DumperOptions.FlowStyle.AUTO) { // chosen for the whole loader
            return DumperOptions.FlowStyle.AUTO;
        }
        return NodeStyle.asSnakeYaml(node.hint(YamlConfigurationLoader.COLLECTION_STYLE));
    }

    private Node representMap(final Map<Object, ? extends ConfigurationNode> children, final DumperOptions.FlowStyle style) {
        final MappingNode mapping = (MappingNode) this.representMapping(Tag.MAP, children, style);
        this.preferBlockStyle(mapping, children.values());

        final Iterator<? extends ConfigurationNode> nodes = children.values().iterator();
        @Nullable Node previous = null;
        for (final NodeTuple tuple : mapping.getValue()) {
            this.writeComment(nodes.next(), mapping, previous, tuple.getKeyNode(), tuple.getValueNode());
            previous = tuple.getValueNode();
        }
        return mapping;
    }

    private Node representList(final List<? extends ConfigurationNode> children, final DumperOptions.FlowStyle style) {
        final SequenceNode sequence = (SequenceNode) this.representSequence(Tag.SEQ, children, style);
        this.preferBlockStyle(sequence, children);

        final Iterator<? extends ConfigurationNode> nodes = children.iterator();
        @Nullable Node previous = null;
        for (final Node item : sequence.getValue()) {
            this.writeComment(nodes.next(), sequence, previous, null, item);
            previous = item;
        }
        return sequence;
    }

    /**
     * When no style has been chosen by the user, collections with comments are
     * easier to read in block style.
     */
    private void preferBlockStyle(final CollectionNode<?> collection, final Iterable<? extends ConfigurationNode> children) {
        if (this.getDefaultFlowStyle() != DumperOptions.FlowStyle.AUTO) {
            return;
        }
        for (final ConfigurationNode child : children) {
            if (this.comment(child) != null) {
                collection.setFlowStyle(DumperOptions.FlowStyle.BLOCK);
                return;
            }
        }
    }

    private void writeComment(final ConfigurationNode node, final CollectionNode<?> parent, final @Nullable Node previous,
            final @Nullable Node key, final Node value) {
        final @Nullable String comment = this.comment(node);
        final String[] lines = comment == null ? new String[0] : LINE_BREAK.split(comment, -1);
        int blockLines = lines.length;
        final boolean inline = Boolean.TRUE.equals(node.hint(YamlConfigurationLoader.INLINE_COMMENT));
        if (inline && blockLines > 0 && parent.getFlowStyle() == DumperOptions.FlowStyle.BLOCK) {
            final @Nullable Node target = spansLines(value) ? key : value;
            if (target != null && (key == null || this.isSimpleKey(key))) {
                --blockLines;
                target.setInLineComments(commentLines(Stream.of(lines[blockLines]), CommentType.IN_LINE));
            }
        }

        final List<CommentLine> block = new ArrayList<>(commentLines(Stream.of(lines).limit(blockLines), CommentType.BLOCK));
        for (final int commentsAbove : this.blankLines(node, parent, previous)) {
            if (commentsAbove <= blockLines) {
                block.add(commentsAbove, BLANK_LINE);
            }
        }
        if (!block.isEmpty()) {
            (key == null ? value : key).setBlockComments(block);
        }
    }

    private List<Integer> blankLines(final ConfigurationNode node, final CollectionNode<?> parent, final @Nullable Node previous) {
        final @Nullable List<Integer> blankLines = node.ownHint(YamlConfigurationLoader.BLANK_LINES);
        if (blankLines == null || !this.emitComments || parent.getFlowStyle() != DumperOptions.FlowStyle.BLOCK) {
            return List.of();
        }
        final int first = previous != null && endsWithBlankLine(previous) ? 1 : 0;
        return blankLines.stream()
            .filter(commentsAbove -> commentsAbove >= first)
            .sorted(Comparator.reverseOrder())
            .toList();
    }

    private static boolean endsWithBlankLine(final Node value) {
        if (value instanceof MappingNode mapping && !mapping.getValue().isEmpty()) {
            return endsWithBlankLine(mapping.getValue().get(mapping.getValue().size() - 1).getValueNode());
        } else if (value instanceof SequenceNode sequence && !sequence.getValue().isEmpty()) {
            return endsWithBlankLine(sequence.getValue().get(sequence.getValue().size() - 1));
        }
        return value instanceof ScalarNode scalar && TRAILING_BLANK_LINE.matcher(scalar.getValue()).find();
    }

    private @Nullable String comment(final ConfigurationNode node) {
        return this.emitComments && node instanceof CommentedConfigurationNodeIntermediary<?> commented ? commented.comment() : null;
    }

    /**
     * Get whether the key will be written on the same line as its value, with
     * the same conditions as SnakeYAML's emitter.
     */
    private boolean isSimpleKey(final Node key) {
        return key instanceof ScalarNode scalar
            && scalar.getScalarStyle() != DumperOptions.ScalarStyle.LITERAL
            && !scalar.getValue().isEmpty()
            && scalar.getValue().length() + scalar.getTag().getValue().length() < this.maxSimpleKeyLength;
    }

    /**
     * Get whether the value begins on the line after its key, so an inline
     * comment has to follow the key instead.
     */
    private static boolean spansLines(final Node value) {
        if (value instanceof CollectionNode<?> collection) {
            return collection.getFlowStyle() == DumperOptions.FlowStyle.BLOCK && !collection.getValue().isEmpty();
        }
        return value instanceof ScalarNode scalar
            && (scalar.getScalarStyle() == DumperOptions.ScalarStyle.LITERAL || scalar.getScalarStyle() == DumperOptions.ScalarStyle.FOLDED);
    }

    private static List<CommentLine> commentLines(final Stream<String> lines, final CommentType type) {
        return lines
            .map(line -> new CommentLine(null, null, line.isEmpty() ? line : " " + line, type))
            .toList();
    }

}
