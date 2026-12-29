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
import org.spongepowered.configurate.loader.AbstractConfigurationLoader;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.comments.CommentType;
import org.yaml.snakeyaml.nodes.CollectionNode;
import org.yaml.snakeyaml.nodes.MappingNode;
import org.yaml.snakeyaml.nodes.Node;
import org.yaml.snakeyaml.nodes.NodeTuple;
import org.yaml.snakeyaml.nodes.ScalarNode;
import org.yaml.snakeyaml.nodes.SequenceNode;
import org.yaml.snakeyaml.reader.StreamReader;
import org.yaml.snakeyaml.scanner.Scanner;
import org.yaml.snakeyaml.scanner.ScannerImpl;
import org.yaml.snakeyaml.tokens.CommentToken;
import org.yaml.snakeyaml.tokens.Token;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Finds the comments belonging to each map entry and list item of a document.
 *
 * <p>SnakeYAML's parser rejects some valid documents when it has to process
 * comments. To not affect how values are loaded, comments are taken from the
 * scanner instead, and matched to nodes by their position.</p>
 */
final class YamlCommentCollector {

    /**
     * A comment, as set on a configuration node.
     *
     * @param text the lines of the comment, or null for only blank lines
     * @param inline whether the last line is on the same line as the value
     * @param blankLines the comment lines above each blank line
     */
    record Comment(@Nullable String text, boolean inline, List<Integer> blankLines) {}

    private final int[] document;
    private final Deque<CommentToken> pending = new ArrayDeque<>();
    private final IdentityHashMap<Node, Comment> comments = new IdentityHashMap<>();
    private int position;
    private int lastEntryLine = -1;

    private YamlCommentCollector(final String document) {
        this.document = document.codePoints().toArray();
        final LoaderOptions options = new LoaderOptions()
            .setAcceptTabs(true)
            .setProcessComments(true);
        options.setCodePointLimit(Integer.MAX_VALUE);

        final Scanner scanner = new ScannerImpl(new StreamReader(document), options);
        while (!scanner.checkToken(Token.ID.StreamEnd)) {
            if (scanner.getToken() instanceof CommentToken comment && comment.getCommentType() != CommentType.BLANK_LINE) {
                this.pending.add(comment);
            }
        }
    }

    /**
     * Collect all comments in a document.
     *
     * @param document the source of the document
     * @param root the root node of the document, or null if it is empty
     * @return the collected comments
     */
    static YamlCommentCollector collect(final String document, final @Nullable Node root) {
        final YamlCommentCollector collector = new YamlCommentCollector(document);
        if (root != null) {
            collector.visitChildren(root, Integer.MAX_VALUE);
        }
        return collector;
    }

    /**
     * Get the comments that belong to a value.
     *
     * @return comments by the key node of a map entry, or by the list item
     */
    Map<Node, Comment> comments() {
        return this.comments;
    }

    /**
     * Get the comments after the last value.
     *
     * @return the lines of the comments, or null if there are none
     */
    @Nullable String footer() {
        return this.pending.isEmpty() ? null : text(this.pending.stream());
    }

    private static String text(final Stream<CommentToken> comments) {
        return comments
            .map(CommentToken::getValue)
            .map(line -> line.startsWith(" ") ? line.substring(1) : line)
            .collect(Collectors.joining(AbstractConfigurationLoader.CONFIGURATE_LINE_SEPARATOR));
    }

    private void visitChildren(final Node parent, final int limit) {
        if (parent instanceof MappingNode mapping) {
            final List<NodeTuple> entries = mapping.getValue();
            for (int i = 0; i < entries.size(); ++i) {
                final NodeTuple entry = entries.get(i);
                this.visit(entry.getKeyNode(), entry.getValueNode(),
                    i + 1 < entries.size() ? this.limit(entries.get(i + 1).getKeyNode(), limit) : limit);
            }
        } else if (parent instanceof SequenceNode sequence) {
            final List<Node> items = sequence.getValue();
            for (int i = 0; i < items.size(); ++i) {
                this.visit(null, items.get(i), i + 1 < items.size() ? this.limit(items.get(i + 1), limit) : limit);
            }
        }
    }

    private int limit(final Node next, final int limit) {
        return start(next) < this.position ? limit : start(next); // aliases have the position of their anchor
    }

    /**
     * Visit a map entry or list item.
     *
     * @param key the key, or null for a list item
     * @param value the value
     * @param limit position of whatever follows, which later comments belong to
     */
    private void visit(final @Nullable Node key, final Node value, final int limit) {
        final Node first = key == null ? value : key;
        if (start(first) < this.position) {
            return;
        }

        final boolean block = isBlockCollection(value);
        final List<CommentToken> above = new ArrayList<>();
        final List<CommentToken> inline = new ArrayList<>();

        // comments indented as far as the contents of a list item belong to its first child
        final int column = value.getStartMark().getColumn();
        this.take(above, comment -> start(comment) < start(first)
            && (key != null || !block || comment.getStartMark().getColumn() < column));
        final List<Integer> blankLines = this.blankLines(first, key == null, above);

        this.position = start(first);
        final boolean alias = start(value) < this.position;
        final Node last = key != null && (alias || start(value) == end(value)) ? key : value;
        if (key != null && !alias && block && !isBlockScalar(key)) {
            final int line = key.getEndMark().getLine();
            final int contents = firstChild(value);
            this.take(inline, comment -> start(comment) < contents && comment.getStartMark().getLine() == line);
        }

        if (!alias) {
            this.position = start(value);
            this.visitChildren(value, block ? limit : Math.min(limit, end(value)));
        }
        this.position = end(last);

        if (alias || !block) {
            while (!this.pending.isEmpty() && start(this.pending.peek()) < end(last)) {
                final CommentToken comment = this.pending.remove();
                (this.isInline(comment) ? inline : above).add(comment);
            }
            if (!isBlockScalar(last)) { // these end on the line of the next entry
                final int line = last.getEndMark().getLine();
                this.take(inline, comment -> this.isInline(comment) && start(comment) < limit && comment.getStartMark().getLine() == line);
            }
        }

        if (!above.isEmpty() || !inline.isEmpty() || !blankLines.isEmpty()) {
            final @Nullable String text = above.isEmpty() && inline.isEmpty() ? null : text(Stream.concat(above.stream(), inline.stream()));
            this.comments.put(first, new Comment(text, !inline.isEmpty(), blankLines));
        }
    }

    private List<Integer> blankLines(final Node first, final boolean listItem, final List<CommentToken> comments) {
        final int line = first.getStartMark().getLine();
        final int lineStart = start(first) - first.getStartMark().getColumn();
        if (line == this.lastEntryLine) {
            return List.of();
        }
        this.lastEntryLine = line;
        if (listItem && this.isBlank(lineStart, start(first))) {
            return List.of();
        }

        final List<Integer> blankLines = new ArrayList<>();
        int remaining = comments.size();
        int end = lineStart;
        while (end > 0) {
            final int start = this.previousLine(end);
            if (remaining > 0 && start(comments.get(remaining - 1)) >= start) {
                --remaining;
            } else if (this.isBlank(start, end)) {
                blankLines.add(0, remaining);
            } else {
                return List.copyOf(blankLines);
            }
            end = start;
        }
        blankLines.removeIf(commentsAbove -> commentsAbove == 0);
        return List.copyOf(blankLines);
    }

    private int previousLine(final int end) {
        int start = end - 1;
        while (start > 0 && this.document[start - 1] != '\n') {
            --start;
        }
        return start;
    }

    private boolean isBlank(final int start, final int end) {
        return IntStream.range(start, end).allMatch(index -> Character.isWhitespace(this.document[index]));
    }

    private void take(final List<CommentToken> target, final Predicate<CommentToken> condition) {
        while (!this.pending.isEmpty() && condition.test(this.pending.peek())) {
            target.add(this.pending.remove());
        }
    }

    private static int firstChild(final Node collection) {
        final Node child = collection instanceof MappingNode mapping
            ? mapping.getValue().get(0).getKeyNode()
            : ((SequenceNode) collection).getValue().get(0);
        return Math.max(start(collection), start(child));
    }

    private static boolean isBlockCollection(final Node node) {
        return node instanceof CollectionNode<?> collection
            && collection.getFlowStyle() == DumperOptions.FlowStyle.BLOCK
            && !collection.getValue().isEmpty();
    }

    private static boolean isBlockScalar(final Node node) {
        return node instanceof ScalarNode scalar
            && (scalar.getScalarStyle() == DumperOptions.ScalarStyle.LITERAL || scalar.getScalarStyle() == DumperOptions.ScalarStyle.FOLDED);
    }

    /**
     * Get whether anything precedes the comment on its line. The scanner also
     * reports comments on the lines following an inline comment as inline.
     */
    private boolean isInline(final CommentToken comment) {
        final int lineStart = start(comment) - comment.getStartMark().getColumn();
        for (int i = start(comment) - 1; i >= lineStart; --i) {
            if (!Character.isWhitespace(this.document[i])) {
                return true;
            }
        }
        return false;
    }

    private static int start(final CommentToken comment) {
        return comment.getStartMark().getIndex();
    }

    private static int start(final Node node) {
        return node.getStartMark().getIndex();
    }

    private static int end(final Node node) {
        return node.getEndMark().getIndex();
    }

}
