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
package org.spongepowered.configurate.properties;

import net.kyori.option.Option;
import net.kyori.option.OptionSchema;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNodeIntermediary;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.RepresentationHint;
import org.spongepowered.configurate.loader.AbstractConfigurationLoader;
import org.spongepowered.configurate.loader.CommentHandler;
import org.spongepowered.configurate.loader.CommentHandlers;
import org.spongepowered.configurate.loader.ParsingException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A loader for {@code .properties} files, as read by {@link Properties}.
 *
 * <p>All values are strings. By default every key is a direct child of the root
 * node, even if it contains dots. See {@link Builder#keySeparator(String)} to
 * load keys as nested nodes.</p>
 *
 * <p>Files that aren't valid UTF-8 are read as ISO-8859-1, like
 * {@link java.util.PropertyResourceBundle} does. They are saved as UTF-8.</p>
 *
 * @since 4.7.1
 */
public final class PropertiesConfigurationLoader extends AbstractConfigurationLoader<CommentedConfigurationNode> {

    private static final Set<Class<?>> NATIVE_TYPES = Set.of(String.class);

    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    private static final String WHITESPACE = " \t\f";

    private static final String KEY_END = "=:" + WHITESPACE;

    /**
     * Whether there is a blank line above a node and its comment.
     *
     * @since 4.7.1
     */
    public static final RepresentationHint<Boolean> BLANK_LINE = RepresentationHint.<Boolean>builder()
            .identifier("configurate:properties/blank-line")
            .valueType(Boolean.class)
            .defaultValue(false)
            .inheritable(false)
            .build();

    /**
     * Creates a new {@link PropertiesConfigurationLoader} builder.
     *
     * @return a new builder
     * @since 4.7.1
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builds a {@link PropertiesConfigurationLoader}.
     *
     * <p>This builder supports the following options:</p>
     * <ul>
     *     <li>{@link #HEADER_MODE}</li>
     *     <li>{@link #KEY_SEPARATOR}</li>
     *     <li>{@link #ESCAPE_UNICODE}</li>
     *     <li>{@link #COMMENTS}</li>
     * </ul>
     *
     * @since 4.7.1
     */
    public static final class Builder extends AbstractConfigurationLoader.Builder<Builder, PropertiesConfigurationLoader> {

        private static final OptionSchema.Mutable UNSAFE_SCHEMA = OptionSchema.childSchema(AbstractConfigurationLoader.Builder.SCHEMA);

        /**
         * A schema of options available to configure the properties loader.
         *
         * @since 4.7.1
         */
        public static final OptionSchema SCHEMA = UNSAFE_SCHEMA.frozenView();

        /**
         * The text that separates the parts of a key.
         *
         * @see #keySeparator(String)
         * @since 4.7.1
         */
        public static final Option<String> KEY_SEPARATOR = UNSAFE_SCHEMA.stringOption("properties:key_separator", null);

        /**
         * Whether characters outside of ASCII will be escaped.
         *
         * @see #escapeUnicode(boolean)
         * @since 4.7.1
         */
        public static final Option<Boolean> ESCAPE_UNICODE = UNSAFE_SCHEMA.booleanOption("properties:escape_unicode", false);

        /**
         * Set whether comments will be emitted.
         *
         * @see #emitComments(boolean)
         * @since 4.7.1
         */
        public static final Option<Boolean> COMMENTS = UNSAFE_SCHEMA.booleanOption("properties:emit_comments", true);

        Builder() {
            this.defaultOptions(o -> o.nativeTypes(NATIVE_TYPES));
        }

        @Override
        protected OptionSchema optionSchema() {
            return SCHEMA;
        }

        @Override
        public Builder path(final Path path) {
            super.path(path);
            final Path absPath = path.toAbsolutePath();
            return this.source(() -> new BufferedReader(new StringReader(decode(Files.readAllBytes(absPath)))));
        }

        private static String decode(final byte[] content) {
            try {
                return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(content)).toString();
            } catch (final CharacterCodingException ex) {
                return new String(content, StandardCharsets.ISO_8859_1);
            }
        }

        /**
         * Sets the text that separates the parts of a key.
         *
         * <p>With {@code .} as separator, {@code query.port} is loaded as the
         * node {@code port} in {@code query}, and nested nodes can be saved. A
         * key can't have both a value and nested keys then.</p>
         *
         * @param separator the separator, or null to not split keys
         * @return this builder (for chaining)
         * @since 4.7.1
         */
        public Builder keySeparator(final @Nullable String separator) {
            if (separator != null && separator.isEmpty()) {
                throw new IllegalArgumentException("The key separator must not be empty");
            }
            this.optionStateBuilder().value(KEY_SEPARATOR, separator);
            return this;
        }

        /**
         * Gets the text that separates the parts of a key.
         *
         * @return the separator, or null if keys are not split
         * @since 4.7.1
         */
        public @Nullable String keySeparator() {
            return this.optionState().value(KEY_SEPARATOR);
        }

        /**
         * Set whether characters outside of ASCII should be escaped.
         *
         * <p>This is only needed if the file is read by a program that does not
         * use UTF-8. Escaped characters can always be loaded.</p>
         *
         * @param escapeUnicode whether to escape characters
         * @return this builder (for chaining)
         * @since 4.7.1
         */
        public Builder escapeUnicode(final boolean escapeUnicode) {
            this.optionStateBuilder().value(ESCAPE_UNICODE, escapeUnicode);
            return this;
        }

        /**
         * Gets whether characters outside of ASCII should be escaped.
         *
         * @return whether to escape characters
         * @since 4.7.1
         */
        public boolean escapeUnicode() {
            return this.optionState().value(ESCAPE_UNICODE);
        }

        /**
         * Set whether comments should be emitted.
         *
         * <p>Comments will always be loaded from files and
         * stored in memory.</p>
         *
         * @param emitComments whether to emit comments
         * @return this builder (for chaining)
         * @since 4.7.1
         */
        public Builder emitComments(final boolean emitComments) {
            this.optionStateBuilder().value(COMMENTS, emitComments);
            return this;
        }

        /**
         * Gets whether comments should be emitted by the resultant loader.
         *
         * @return whether to emit comments
         * @since 4.7.1
         */
        public boolean emitComments() {
            return this.optionState().value(COMMENTS);
        }

        @Override
        public PropertiesConfigurationLoader build() {
            this.defaultOptions(o -> o.nativeTypes(NATIVE_TYPES));
            return new PropertiesConfigurationLoader(this);
        }

    }

    private final @Nullable String keySeparator;
    private final boolean escapeUnicode;
    private final boolean emitComments;

    private PropertiesConfigurationLoader(final Builder builder) {
        super(builder, new CommentHandler[] {CommentHandlers.HASH});
        this.keySeparator = builder.keySeparator();
        this.escapeUnicode = builder.escapeUnicode();
        this.emitComments = builder.emitComments();
    }

    @Override
    protected void checkCanWrite(final ConfigurationNode node) throws ConfigurateException {
        if (!node.isMap() && !node.isNull()) {
            throw new ConfigurateException(node, "Properties can only write nodes that are in map format!");
        }
    }

    @Override
    protected void loadInternal(final CommentedConfigurationNode node, final BufferedReader reader) throws ParsingException {
        final List<String> lines = reader.lines().toList();
        final List<String> comment = new ArrayList<>();
        boolean blankLine = false;
        int index = 0;
        while (index < lines.size()) {
            final String line = stripIndent(lines.get(index));
            if (line.isEmpty()) {
                blankLine |= comment.isEmpty();
                ++index;
                continue;
            }
            if (line.charAt(0) == '#' || line.charAt(0) == '!') {
                comment.add(line.startsWith(" ", 1) ? line.substring(2) : line.substring(1));
                ++index;
                continue;
            }

            final int start = index;
            final StringBuilder entry = new StringBuilder(line);
            while (isContinued(lines.get(index++)) && index < lines.size()) {
                entry.append('\n').append(lines.get(index));
            }
            this.readEntry(node, entry.toString(), start + 1, String.join(CONFIGURATE_LINE_SEPARATOR, comment), blankLine);
            comment.clear();
            blankLine = false;
        }
        if (!comment.isEmpty()) {
            node.hint(FOOTER, String.join(CONFIGURATE_LINE_SEPARATOR, comment));
        }
    }

    private void readEntry(final CommentedConfigurationNode root, final String entry, final int line, final String comment,
            final boolean blankLine) throws ParsingException {
        final Properties properties = new Properties();
        try {
            properties.load(new StringReader(entry));
        } catch (final IOException | IllegalArgumentException ex) { // invalid unicode escape
            throw new ParsingException(root, line, 1, entry, ex.getMessage(), ex);
        }

        for (final String key : properties.stringPropertyNames()) {
            final CommentedConfigurationNode node = this.nodeAt(root, key, entry, line);
            node.raw(properties.getProperty(key));
            if (!comment.isEmpty()) {
                node.comment(comment);
            }
            if (blankLine) {
                node.hint(BLANK_LINE, true);
            }
        }
    }

    private CommentedConfigurationNode nodeAt(final CommentedConfigurationNode root, final String key, final String entry, final int line)
            throws ParsingException {
        if (this.keySeparator == null) {
            return root.node(key);
        }

        CommentedConfigurationNode node = root;
        for (final String part : key.split(Pattern.quote(this.keySeparator), -1)) {
            if (node.rawScalar() != null) {
                throw new ParsingException(node, line, 1, entry, "This key already has a value, so it can't have nested keys", null);
            }
            node = node.node(part);
        }
        if (node.isMap()) {
            throw new ParsingException(node, line, 1, entry, "This key already has nested keys, so it can't have a value", null);
        }
        return node;
    }

    private static String stripIndent(final String line) {
        int start = 0;
        while (start < line.length() && WHITESPACE.indexOf(line.charAt(start)) != -1) {
            ++start;
        }
        return line.substring(start);
    }

    /**
     * Get whether a line ends with a backslash that is not escaped itself.
     */
    private static boolean isContinued(final String line) {
        int end = line.length();
        while (end > 0 && line.charAt(end - 1) == '\\') {
            --end;
        }
        return (line.length() - end) % 2 == 1;
    }

    @Override
    public String replaceValues(final String document, final Map<NodePath, ?> values) throws ConfigurateException {
        final Map<NodePath, String> strings = new LinkedHashMap<>();
        values.forEach((path, value) -> strings.put(path, value.toString()));
        return super.replaceValues(document, strings);
    }

    @Override
    protected String replaceInternal(final String document, final Map<NodePath, ?> values) throws ConfigurateException {
        final StringBuilder replaced = new StringBuilder(document.length());
        final Set<NodePath> found = new HashSet<>();
        int start = 0;
        while (start < document.length()) {
            final int end = entryEnd(document, start);
            final String entry = document.substring(start, end);
            final @Nullable NodePath path = this.path(entry);
            if (path != null && values.containsKey(path)) {
                if (!found.add(path)) {
                    throw new ConfigurateException(path, "The key occurs more than once", null);
                }
                replaced.append(keyAndSeparator(entry)).append(this.escape(values.get(path).toString(), false));
            } else {
                replaced.append(entry);
            }

            start = nextLine(document, end);
            replaced.append(document, end, start);
        }
        return replaced.toString();
    }

    private @Nullable NodePath path(final String entry) throws ConfigurateException {
        final Properties properties = new Properties();
        try {
            properties.load(new StringReader(entry));
        } catch (final IOException | IllegalArgumentException ex) {
            throw new ConfigurateException(ex);
        }
        return properties.stringPropertyNames().stream()
            .findFirst()
            .map(key -> this.keySeparator == null ? NodePath.path(key) : NodePath.of(key.split(Pattern.quote(this.keySeparator), -1)))
            .orElse(null);
    }

    private static int entryEnd(final String document, final int start) {
        int end = lineEnd(document, start);
        final String line = stripIndent(document.substring(start, end));
        if (line.isEmpty() || line.charAt(0) == '#' || line.charAt(0) == '!') {
            return end;
        }

        int lineStart = start;
        while (isContinued(document.substring(lineStart, end)) && nextLine(document, end) < document.length()) {
            lineStart = nextLine(document, end);
            end = lineEnd(document, lineStart);
        }
        return end;
    }

    private static int lineEnd(final String document, final int start) {
        int end = start;
        while (end < document.length() && document.charAt(end) != '\n' && document.charAt(end) != '\r') {
            ++end;
        }
        return end;
    }

    private static int nextLine(final String document, final int lineEnd) {
        return document.startsWith("\r\n", lineEnd) ? lineEnd + 2 : Math.min(lineEnd + 1, document.length());
    }

    private static String keyAndSeparator(final String entry) {
        int keyEnd = skipWhitespace(entry, 0);
        while (keyEnd < entry.length() && KEY_END.indexOf(entry.charAt(keyEnd)) == -1) {
            keyEnd += entry.charAt(keyEnd) == '\\' ? 2 : 1;
        }
        if (keyEnd >= entry.length()) {
            return entry + "=";
        }

        int valueStart = skipWhitespace(entry, keyEnd);
        if (valueStart < entry.length() && (entry.charAt(valueStart) == '=' || entry.charAt(valueStart) == ':')) {
            valueStart = skipWhitespace(entry, valueStart + 1);
        }
        return entry.substring(0, valueStart);
    }

    private static int skipWhitespace(final String text, final int start) {
        int end = start;
        while (end < text.length() && WHITESPACE.indexOf(text.charAt(end)) != -1) {
            ++end;
        }
        return end;
    }

    @Override
    protected boolean emitsFooter() {
        return this.emitComments;
    }

    @Override
    protected void saveInternal(final ConfigurationNode node, final Writer writer) throws ConfigurateException {
        try {
            this.writeChildren(node, "", writer);
        } catch (final IOException ex) {
            throw ConfigurateException.wrap(node, ex);
        }
    }

    private void writeChildren(final ConfigurationNode node, final String prefix, final Writer writer) throws IOException {
        for (final Map.Entry<Object, ? extends ConfigurationNode> ent : node.childrenMap().entrySet()) {
            final ConfigurationNode child = ent.getValue();
            final String key = prefix + ent.getKey();
            if (child.isList()) {
                throw new ConfigurateException(child, "Properties do not support lists");
            } else if (child.isMap()) {
                if (this.keySeparator == null) {
                    throw new ConfigurateException(child, "Properties do not support nested values without a key separator");
                }
                this.writeComment(child, writer);
                this.writeChildren(child, key + this.keySeparator, writer);
            } else if (child.rawScalar() != null) {
                this.writeComment(child, writer);
                writer.write(this.escape(key, true));
                writer.write('=');
                final Object value = child.rawScalar();
                final String text = value instanceof byte[] bytes ? Base64.getEncoder().encodeToString(bytes) : value.toString();
                writer.write(this.escape(text, false));
                writer.write(SYSTEM_LINE_SEPARATOR);
            }
        }
    }

    private void writeComment(final ConfigurationNode node, final Writer writer) throws IOException {
        if (Boolean.TRUE.equals(node.hint(BLANK_LINE))) {
            writer.write(SYSTEM_LINE_SEPARATOR);
        }
        if (!this.emitComments || !(node instanceof CommentedConfigurationNodeIntermediary<?> commentedNode)) {
            return;
        }

        final @Nullable String comment = commentedNode.comment();
        if (comment == null) {
            return;
        }
        for (final String line : LINE_BREAK.split(comment, -1)) {
            writer.write(line.isEmpty() ? "#" : "# " + line);
            writer.write(SYSTEM_LINE_SEPARATOR);
        }
    }

    private String escape(final String text, final boolean key) {
        final StringBuilder escaped = new StringBuilder(text.length());
        for (int i = 0; i < text.length(); ++i) {
            final char character = text.charAt(i);
            switch (character) {
                case '\\' -> escaped.append("\\\\");
                case '\t' -> escaped.append("\\t");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\f' -> escaped.append("\\f");
                case ' ' -> escaped.append(key || i == 0 ? "\\ " : " ");
                case '=', ':', '#', '!' -> escaped.append(key ? "\\" : "").append(character);
                default -> {
                    if (Character.isISOControl(character) || (this.escapeUnicode && character > '~')) {
                        escaped.append(String.format(Locale.ROOT, "\\u%04X", (int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.toString();
    }

    @Override
    public CommentedConfigurationNode createNode(final ConfigurationOptions options) {
        return CommentedConfigurationNode.root(options.nativeTypes(NATIVE_TYPES));
    }

}
