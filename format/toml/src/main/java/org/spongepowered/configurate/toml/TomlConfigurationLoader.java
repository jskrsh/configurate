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
package org.spongepowered.configurate.toml;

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
import org.spongepowered.configurate.serialize.ScalarSerializer;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.serialize.TypeSerializer;
import org.spongepowered.configurate.serialize.TypeSerializerCollection;
import org.spongepowered.configurate.util.UnmodifiableCollections;
import org.tomlj.MutableTomlArray;
import org.tomlj.MutableTomlEntry;
import org.tomlj.MutableTomlTable;
import org.tomlj.Toml;
import org.tomlj.TomlArray;
import org.tomlj.TomlComment;
import org.tomlj.TomlEntry;
import org.tomlj.TomlParseError;
import org.tomlj.TomlParseOptions;
import org.tomlj.TomlParseResult;
import org.tomlj.TomlTable;
import org.tomlj.TomlValue;
import org.tomlj.TomlWriteOptions;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * A loader for TOML-formatted configurations, using the
 * <a href="https://github.com/tomlj/tomlj">TomlJ</a> library for parsing
 * and generation.
 *
 * @since 4.5.0
 */
public final class TomlConfigurationLoader extends AbstractConfigurationLoader<CommentedConfigurationNode> {

    private static final Set<Class<?>> NATIVE_TYPES = UnmodifiableCollections.toSet(
            Double.class, Long.class, Integer.class, Boolean.class, String.class,
            OffsetDateTime.class, LocalDateTime.class, LocalDate.class, LocalTime.class);

    private static final TypeSerializerCollection TOML_SERIALIZERS = TypeSerializerCollection.defaults().childBuilder()
            .registerExact(dateTimeSerializer(OffsetDateTime.class, OffsetDateTime::parse))
            .registerExact(dateTimeSerializer(LocalDateTime.class, LocalDateTime::parse))
            .registerExact(dateTimeSerializer(LocalDate.class, LocalDate::parse))
            .registerExact(dateTimeSerializer(LocalTime.class, LocalTime::parse))
            .build();

    private static final ConfigurationOptions DEFAULT_OPTIONS = ConfigurationOptions.defaults()
            .nativeTypes(NATIVE_TYPES)
            .serializers(TOML_SERIALIZERS);

    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    /**
     * Matches characters that are not allowed in a comment.
     */
    private static final Pattern CONTROL_CHARACTER = Pattern.compile("[\\x00-\\x08\\x0B-\\x1F\\x7F]");

    /**
     * Whether a node's comment is placed on the same line as its value, rather
     * than on the lines above it.
     *
     * <p>If the comment has multiple lines, only the last line is placed on the
     * same line as the value.</p>
     *
     * @since 4.5.0
     */
    public static final RepresentationHint<Boolean> INLINE_COMMENT = RepresentationHint.<Boolean>builder()
            .identifier("configurate:toml/inline-comment")
            .valueType(Boolean.class)
            .defaultValue(false)
            .inheritable(false)
            .build();

    /**
     * Creates a new {@link TomlConfigurationLoader} builder.
     *
     * @return a new builder
     * @since 4.5.0
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Get a {@link TypeSerializerCollection} for handling TOML types.
     *
     * <p>In addition to the default serializers, this collection can handle
     * {@link OffsetDateTime}, {@link LocalDateTime}, {@link LocalDate}, and
     * {@link LocalTime}.</p>
     *
     * @return toml type serializers
     * @since 4.5.0
     */
    public static TypeSerializerCollection tomlSerializers() {
        return TOML_SERIALIZERS;
    }

    /**
     * Builds a {@link TomlConfigurationLoader}.
     *
     * <p>This builder supports the following options:</p>
     * <ul>
     *     <li>{@link #HEADER_MODE}</li>
     *     <li>{@link #INDENT}</li>
     *     <li>{@link #COMMENTS}</li>
     * </ul>
     *
     * @since 4.5.0
     */
    public static final class Builder extends AbstractConfigurationLoader.Builder<Builder, TomlConfigurationLoader> {

        private static final OptionSchema.Mutable UNSAFE_SCHEMA = OptionSchema.childSchema(AbstractConfigurationLoader.Builder.SCHEMA);

        /**
         * A schema of options available to configure the TOML loader.
         *
         * @since 4.5.0
         */
        public static final OptionSchema SCHEMA = UNSAFE_SCHEMA.frozenView();

        /**
         * The amount of spaces to indent the contents of each table with.
         *
         * @see #indent(int)
         * @since 4.5.0
         */
        public static final Option<Integer> INDENT = UNSAFE_SCHEMA.intOption("toml:indent", 0);

        /**
         * Set whether comments will be emitted.
         *
         * @see #emitComments(boolean)
         * @since 4.5.0
         */
        public static final Option<Boolean> COMMENTS = UNSAFE_SCHEMA.booleanOption("toml:emit-comments", true);

        Builder() {
            this.defaultOptions(DEFAULT_OPTIONS);
        }

        @Override
        protected OptionSchema optionSchema() {
            return SCHEMA;
        }

        /**
         * Sets the level of indentation the resultant loader should use.
         *
         * <p>Defaults to 0.</p>
         *
         * @param indent the indent level
         * @return this builder (for chaining)
         * @since 4.5.0
         */
        public Builder indent(final int indent) {
            this.optionStateBuilder().value(INDENT, indent);
            return this;
        }

        /**
         * Gets the level of indentation to be used by the resultant loader.
         *
         * @return the indent level
         * @since 4.5.0
         */
        public int indent() {
            return this.optionState().value(INDENT);
        }

        /**
         * Set whether comments should be emitted.
         *
         * <p>Comments will always be loaded from files and
         * stored in memory.</p>
         *
         * @param emitComments whether to emit comments
         * @return this builder (for chaining)
         * @since 4.5.0
         */
        public Builder emitComments(final boolean emitComments) {
            this.optionStateBuilder().value(COMMENTS, emitComments);
            return this;
        }

        /**
         * Gets whether comments should be emitted by the resultant loader.
         *
         * @return whether to emit comments
         * @since 4.5.0
         */
        public boolean emitComments() {
            return this.optionState().value(COMMENTS);
        }

        @Override
        public TomlConfigurationLoader build() {
            this.defaultOptions(o -> o.nativeTypes(NATIVE_TYPES));
            return new TomlConfigurationLoader(this);
        }
    }

    private final TomlWriteOptions writeOptions;
    private final boolean emitComments;

    private TomlConfigurationLoader(final Builder builder) {
        super(builder, new CommentHandler[] {CommentHandlers.HASH});
        this.writeOptions = TomlWriteOptions.defaults().withIndent(builder.indent());
        this.emitComments = builder.emitComments();
    }

    @Override
    protected void checkCanWrite(final ConfigurationNode node) throws ConfigurateException {
        if (!node.isMap() && !node.isNull()) {
            throw new ConfigurateException(node, "TOML can only write nodes that are in map format!");
        }
    }

    @Override
    protected void loadInternal(final CommentedConfigurationNode node, final BufferedReader reader) throws ParsingException {
        final StringWriter document = new StringWriter();
        try {
            reader.transferTo(document);
        } catch (final IOException ex) {
            throw ParsingException.wrap(node, ex);
        }

        final TomlParseResult result = Toml.parse(document.toString(), TomlParseOptions.sourceless());
        if (result.hasErrors()) {
            final TomlParseError error = result.errors().get(0);
            throw new ParsingException(node, error.position().line(), error.position().column(), null, error.getMessage(), error);
        }
        readTable(result, node);
        node.hint(FOOTER, readFooter(document.toString(), TomlConfigurationLoader::parses, "#"));
    }

    private static boolean parses(final String document) {
        return !Toml.parse(document, TomlParseOptions.sourceless()).hasErrors();
    }

    private static void readTable(final TomlTable table, final CommentedConfigurationNode node) {
        for (final String key : table.keySet()) {
            readEntry(table.entry(List.of(key)), node.node(key));
        }
    }

    private static void readEntry(final TomlEntry entry, final CommentedConfigurationNode node) {
        final List<TomlComment> comments = entry.comments();
        if (!comments.isEmpty()) {
            node.comment(comments.stream()
                .map(TomlComment::text)
                .collect(Collectors.joining(CONFIGURATE_LINE_SEPARATOR)));
            if (comments.get(comments.size() - 1).placement() == TomlComment.Placement.AFTER) {
                node.hint(INLINE_COMMENT, true);
            }
        }

        final Object value = entry.value().get();
        switch (value) {
            case TomlTable table when table.isEmpty() -> node.raw(Collections.emptyMap());
            case TomlTable table -> readTable(table, node);
            case TomlArray array when array.isEmpty() -> node.raw(Collections.emptyList());
            case TomlArray array -> {
                for (int i = 0; i < array.size(); ++i) {
                    readEntry(array.entry(i), node.node(i));
                }
            }
            default -> node.raw(value);
        }
    }

    @Override
    protected boolean emitsFooter() {
        return this.emitComments;
    }

    @Override
    protected void saveInternal(final ConfigurationNode node, final Writer writer) throws ConfigurateException {
        final MutableTomlTable table = writeTable(node);
        try {
            table.toToml(writer, this.writeOptions);
        } catch (final IOException ex) {
            throw new ConfigurateException(node, ex);
        }
    }

    @Override
    protected String replaceInternal(final String document, final Map<NodePath, ?> values) throws ConfigurateException {
        final TomlParseResult result = Toml.parse(document);
        for (final Map.Entry<NodePath, ?> entry : values.entrySet()) {
            try {
                replaceValue(result, entry.getKey(), TomlValue.parse(literal(entry.getValue())));
            } catch (final IllegalArgumentException ex) {
                throw new ConfigurateException(entry.getKey(), "TOML does not support the new value", ex);
            }
        }
        return result.toToml();
    }

    private static void replaceValue(final TomlParseResult document, final NodePath path, final TomlValue value) {
        final int last = path.size() - 1;
        @Nullable Object parent = document;
        for (int i = 0; i < last; ++i) {
            parent = child(parent, path.get(i));
        }

        if (parent instanceof MutableTomlTable table) {
            table.set(List.of(path.get(last).toString()), value);
        } else if (parent instanceof MutableTomlArray array && path.get(last) instanceof Integer index) {
            array.set(index, value);
        }
    }

    private static @Nullable Object child(final @Nullable Object parent, final Object key) {
        if (parent instanceof TomlTable table) {
            return table.get(List.of(key.toString()));
        }
        return parent instanceof TomlArray array && key instanceof Integer index ? array.get(index) : null;
    }

    private MutableTomlTable writeTable(final ConfigurationNode node) throws ConfigurateException {
        final MutableTomlTable table = MutableTomlTable.create();
        for (final Map.Entry<Object, ? extends ConfigurationNode> ent : node.childrenMap().entrySet()) {
            final ConfigurationNode child = ent.getValue();
            if (child.isNull()) { // TOML has no representation for null
                continue;
            }

            final List<String> key = List.of(String.valueOf(ent.getKey()));
            try {
                table.set(key, writeValue(child));
                writeComment(child, table.entry(key));
            } catch (final IllegalArgumentException ex) {
                throw new ConfigurateException(child, ex);
            }
        }
        return table;
    }

    private MutableTomlArray writeArray(final ConfigurationNode node) throws ConfigurateException {
        final MutableTomlArray array = MutableTomlArray.create();
        for (final ConfigurationNode child : node.childrenList()) {
            try {
                array.add(writeValue(child));
                writeComment(child, array.entry(array.size() - 1));
            } catch (final IllegalArgumentException ex) {
                throw new ConfigurateException(child, ex);
            }
        }
        return array;
    }

    private Object writeValue(final ConfigurationNode node) throws ConfigurateException {
        if (node.isMap()) {
            return writeTable(node);
        } else if (node.isList()) {
            return writeArray(node);
        }

        final @Nullable Object value = node.rawScalar();
        if (value == null) {
            throw new ConfigurateException(node, "TOML does not support null values in arrays");
        }
        if (NATIVE_TYPES.contains(value.getClass())) {
            return value;
        }
        // nodes from other formats can have types that don't exist in TOML
        return switch (value) {
            case Float f -> Double.parseDouble(f.toString());
            case Short s -> s.longValue();
            case Byte b -> b.longValue();
            case Number number -> throw new ConfigurateException(node, "TOML does not support the number " + number);
            case byte[] bytes -> Base64.getEncoder().encodeToString(bytes);
            default -> value.toString();
        };
    }

    private void writeComment(final ConfigurationNode node, final MutableTomlEntry entry) {
        if (!this.emitComments || !(node instanceof CommentedConfigurationNodeIntermediary<?> commentedNode)) {
            return;
        }

        final @Nullable String rawComment = commentedNode.comment();
        if (rawComment == null) {
            return;
        }
        final String comment = CONTROL_CHARACTER.matcher(LINE_BREAK.matcher(rawComment).replaceAll(CONFIGURATE_LINE_SEPARATOR)).replaceAll("");

        if (Boolean.TRUE.equals(node.hint(INLINE_COMMENT))) {
            final int lastLine = comment.lastIndexOf(CONFIGURATE_LINE_SEPARATOR);
            if (lastLine != -1) {
                entry.setComment(comment.substring(0, lastLine), TomlComment.Placement.ABOVE);
            }
            entry.setComment(comment.substring(lastLine + 1), TomlComment.Placement.AFTER);
        } else {
            entry.setComment(comment, TomlComment.Placement.ABOVE);
        }
    }

    @Override
    public CommentedConfigurationNode createNode(final ConfigurationOptions options) {
        return CommentedConfigurationNode.root(options.nativeTypes(NATIVE_TYPES));
    }

    private static <T> ScalarSerializer<T> dateTimeSerializer(final Class<T> type, final Function<String, T> parser) {
        return TypeSerializer.of(type, (value, pass) -> value.toString(), value -> {
            try {
                return parser.apply(value.toString());
            } catch (final DateTimeParseException ex) {
                throw new SerializationException(type, ex);
            }
        });
    }

}
