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
package org.spongepowered.configurate.hocon;

import com.typesafe.config.Config;
import com.typesafe.config.ConfigException;
import com.typesafe.config.ConfigFactory;
import com.typesafe.config.ConfigList;
import com.typesafe.config.ConfigObject;
import com.typesafe.config.ConfigOrigin;
import com.typesafe.config.ConfigOriginFactory;
import com.typesafe.config.ConfigRenderOptions;
import com.typesafe.config.ConfigValue;
import com.typesafe.config.ConfigValueFactory;
import com.typesafe.config.ConfigValueType;
import com.typesafe.config.impl.ConfigNodeComment;
import net.kyori.option.Option;
import net.kyori.option.OptionSchema;
import net.kyori.option.OptionState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNodeIntermediary;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.RepresentationHint;
import org.spongepowered.configurate.loader.AbstractConfigurationLoader;
import org.spongepowered.configurate.loader.CommentHandler;
import org.spongepowered.configurate.loader.CommentHandlers;
import org.spongepowered.configurate.loader.ParsingException;
import org.spongepowered.configurate.util.UnmodifiableCollections;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A loader for HOCON (Hodor)-formatted configurations, using the
 * <a href="https://github.com/lightbend/config">lightbend config</a> library
 * for parsing and generation.
 *
 * @since 4.0.0
 */
public final class HoconConfigurationLoader extends AbstractConfigurationLoader<CommentedConfigurationNode> {

    private static final Set<Class<?>> NATIVE_TYPES = UnmodifiableCollections.toSet(
            Double.class, Long.class, Integer.class, Boolean.class, String.class, Number.class);

    /**
     * The default render options used by configurate.
     */
    private static final ConfigRenderOptions DEFAULT_RENDER_OPTIONS = ConfigRenderOptions.defaults()
            .setOriginComments(false)
            .setJson(false);

    /**
     * An instance of {@link ConfigOrigin} for configurate.
     */
    private static final ConfigOrigin CONFIGURATE_ORIGIN = ConfigOriginFactory.newSimple("configurate-hocon");

    /**
     * A comment that is rendered in place of a blank line. No other comment
     * has the same contents, since those start with a space or hash.
     */
    private static final ConfigNodeComment BLANK_LINE = ConfigNodeComment.hashComment("\0");
    private static final Pattern RENDERED_BLANK_LINE = Pattern.compile("^ *#\0$", Pattern.MULTILINE);

    /**
     * The amount of blank lines above a node and its comment.
     *
     * <p>This is set when loading, and only applies when
     * {@linkplain Builder#prettyPrinting(boolean) pretty-printing}. Blank lines
     * at the beginning of a file are ignored.</p>
     *
     * @since 4.7.0
     */
    public static final RepresentationHint<Integer> BLANK_LINES = RepresentationHint.<Integer>builder()
            .identifier("configurate:hocon/blank-lines")
            .valueType(Integer.class)
            .defaultValue(0)
            .inheritable(false)
            .build();

    /**
     * Creates a new {@link HoconConfigurationLoader} builder.
     *
     * @return a new builder
     * @since 4.0.0
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builds a {@link HoconConfigurationLoader}.
     *
     * <p>This builder supports the following options:</p>
     * <ul>
     *     <li>{@link #HEADER_MODE}</li>
     *     <li>{@link #PRETTY_PRINTING}</li>
     *     <li>{@link #INDENT}</li>
     *     <li>{@link #COMMENTS}</li>
     *     <li>{@link #JSON_COMPATIBLE}</li>
     * </ul>
     *
     * @since 4.0.0
     */
    public static final class Builder extends AbstractConfigurationLoader.Builder<Builder, HoconConfigurationLoader> {
        private static final OptionSchema.Mutable UNSAFE_SCHEMA = OptionSchema.childSchema(AbstractConfigurationLoader.Builder.SCHEMA);

        /**
         * A schema of options available to configure the Hocon loader.
         *
         * @since 4.2.0
         */
        public static final OptionSchema SCHEMA = UNSAFE_SCHEMA.frozenView();

        /**
         * Set whether output from this loader will be pretty-printed or not.
         *
         * @see #prettyPrinting(boolean)
         * @since 4.2.0
         */
        public static final Option<Boolean> PRETTY_PRINTING =
                UNSAFE_SCHEMA.booleanOption("hocon:pretty-printing", DEFAULT_RENDER_OPTIONS.getFormatted());

        /**
         * Set the amount of spaces to indent with when {@link #prettyPrinting(boolean)} is on.
         *
         * @see #indent(int)
         * @since 4.2.0
         */
        public static final Option<Integer> INDENT = UNSAFE_SCHEMA.intOption("hocon:indent", DEFAULT_RENDER_OPTIONS.getIndent());

        /**
         * Set whether comments will be emitted.
         *
         * @see #emitComments(boolean)
         * @since 4.2.0
         */
        public static final Option<Boolean> COMMENTS = UNSAFE_SCHEMA.booleanOption("hocon:emit-comments", DEFAULT_RENDER_OPTIONS.getComments());

        /**
         * Set whether JSON compatible output mode will be used.
         *
         * @see #emitJsonCompatible(boolean)
         * @since 4.2.0
         */
        public static final Option<Boolean> JSON_COMPATIBLE = UNSAFE_SCHEMA.booleanOption("hocon:json-compatible", DEFAULT_RENDER_OPTIONS.getJson());

        /**
         * Create a new builder.
         *
         * @since 4.0.0
         */
        public Builder() {
        }

        @Override
        protected OptionSchema optionSchema() {
            return SCHEMA;
        }

        /**
         * Set whether output from this loader will be pretty-printed or not.
         *
         * @param prettyPrinting whether to pretty-print
         * @return this builder
         * @since 4.0.0
         */
        public Builder prettyPrinting(final boolean prettyPrinting) {
            this.optionStateBuilder().value(PRETTY_PRINTING, prettyPrinting);
            return this;
        }

        /**
         * Set the amount of spaces to indent with when
         * {@link #prettyPrinting(boolean)} is on.
         *
         * <p>Defaults to 4.</p>
         *
         * @param indent indent level
         * @return this builder
         * @since 4.2.0
         */
        public Builder indent(final int indent) {
            this.optionStateBuilder().value(INDENT, indent);
            return this;
        }

        /**
         * Set whether comments should be emitted.
         *
         * <p>Comments will always be loaded from files and
         * stored in memory.</p>
         *
         * @param emitComments whether to emit comments
         * @return this builder
         * @since 4.0.0
         */
        public Builder emitComments(final boolean emitComments) {
            this.optionStateBuilder().value(COMMENTS, emitComments);
            return this;
        }

        /**
         * Set whether output generated by this loader should be
         * json-compatible.
         *
         * <p>Whatever format input is received in, this will output
         * JSON. To be fully spec-compliant, comment output must also
         * be disabled.</p>
         *
         * @param jsonCompatible to emit json-format output
         * @return this builder
         * @since 4.0.0
         */
        public Builder emitJsonCompatible(final boolean jsonCompatible) {
            this.optionStateBuilder().value(JSON_COMPATIBLE, jsonCompatible);
            return this;
        }

        ConfigRenderOptions renderOptions() {
            final OptionState opt = this.optionState();
            return DEFAULT_RENDER_OPTIONS
                    .setFormatted(opt.value(PRETTY_PRINTING))
                    .setIndent(opt.value(INDENT))
                    .setComments(opt.value(COMMENTS))
                    .setJson(opt.value(JSON_COMPATIBLE));
        }

        @Override
        public HoconConfigurationLoader build() {
            defaultOptions(o -> o.nativeTypes(NATIVE_TYPES));
            return new HoconConfigurationLoader(this);
        }
    }

    private final ConfigRenderOptions render;

    private HoconConfigurationLoader(final Builder build) {
        super(build, new CommentHandler[] {CommentHandlers.HASH, CommentHandlers.DOUBLE_SLASH});
        this.render = build.renderOptions();
    }

    @Override
    protected void checkCanWrite(final ConfigurationNode node) throws ConfigurateException {
        if (!node.isMap() && !node.virtual() && node.raw() != null) {
            throw new ConfigurateException(node, "HOCON can only write nodes that are in map format!");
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

        Config hoconConfig;
        try {
            hoconConfig = ConfigFactory.parseReader(new StringReader(document.toString()));
            hoconConfig = hoconConfig.resolve();
        } catch (final ConfigException ex) {
            throw parseError(node, document.toString(), ex);
        }

        final String[] lines = document.toString().split("\n", -1);
        int line = 0;
        for (Map.Entry<String, ConfigValue> ent : hoconConfig.root().entrySet()) {
            line = readConfigValue(ent.getValue(), ent.getKey(), node.node(ent.getKey()), lines, line);
        }
        final @Nullable String footer = readFooter(document.toString(), HoconConfigurationLoader::parses, "#", "//");
        node.hint(FOOTER, footer == null ? readComment(hoconConfig.root(), true) : footer);
    }

    private static boolean parses(final String document) {
        try {
            ConfigFactory.parseString(document);
            return true;
        } catch (final ConfigException ex) {
            return false;
        }
    }

    private static @Nullable String readComment(final ConfigValue value, final boolean trailing) {
        final List<String> lines = value.origin().comments().stream()
            .filter(comment -> comment.isTrailing() == trailing)
            .map(comment -> comment.commentText().replace("\r", ""))
            .map(line -> line.startsWith(" ") ? line.substring(1) : line)
            .toList();
        return lines.isEmpty() ? null : String.join(CONFIGURATE_LINE_SEPARATOR, lines);
    }

    private static ParsingException parseError(final ConfigurationNode node, final String document, final ConfigException ex) {
        final @Nullable ConfigOrigin origin = ex.origin();
        if (origin == null || origin.lineNumber() < 1 || origin.filename() != null || origin.url() != null || origin.resource() != null) {
            return new ParsingException(node, ParsingException.UNKNOWN_POS, ParsingException.UNKNOWN_POS, null, ex.getMessage(), ex);
        }
        final String prefix = origin.description() + ": ";
        final String message = ex.getMessage().startsWith(prefix) ? ex.getMessage().substring(prefix.length()) : ex.getMessage();
        final @Nullable String line = document.lines().skip(origin.lineNumber() - 1).findFirst().orElse(null);
        return new ParsingException(node, origin.lineNumber(), 0, line, message, ex);
    }

    /**
     * Read a value to a node.
     *
     * @param value the value
     * @param key the key of the value, or null for a list element
     * @param node the node to read to
     * @param lines the lines of the document
     * @param previousLine the line of the previous value, starting at 1
     * @return the line of this value, or the previous line if this value isn't
     *         at the beginning of a later line
     */
    private static int readConfigValue(final ConfigValue value, final @Nullable String key, final CommentedConfigurationNode node,
            final String[] lines, final int previousLine) {
        final @Nullable String comment = readComment(value, false);
        if (comment != null) {
            node.comment(comment);
        }

        final int line = value.origin().lineNumber();
        final boolean startsLine = line > previousLine && startsLine(value.origin(), key, lines);
        if (startsLine && value.valueType() != ConfigValueType.NULL) {
            final int blankLines = blankLinesAbove(lines, line);
            if (blankLines > 0) {
                node.hint(BLANK_LINES, blankLines);
            }
        }

        switch (value.valueType()) {
            case OBJECT -> {
                final ConfigObject object = (ConfigObject) value;
                int childLine = line;
                for (Map.Entry<String, ConfigValue> ent : object.entrySet()) {
                    childLine = readConfigValue(ent.getValue(), ent.getKey(), node.node(ent.getKey()), lines, childLine);
                }
                if (node.isNull()) {
                    node.raw(Collections.emptyMap());
                }
                node.hint(FOOTER, readComment(value, true));
            }
            case LIST -> {
                final ConfigList list = (ConfigList) value;
                int childLine = line;
                for (final ConfigValue element : list) {
                    if (element.valueType() != ConfigValueType.NULL) { // list nodes don't contain nulls
                        childLine = readConfigValue(element, null, node.appendListNode(), lines, childLine);
                    }
                }
                if (node.isNull()) {
                    node.raw(Collections.emptyList());
                }
                node.hint(FOOTER, readComment(value, true));
            }
            case NULL -> { }
            default -> node.raw(value.unwrapped());
        }
        return startsLine ? line : previousLine;
    }

    /**
     * Get whether a value, or its key, is the first thing on its line. This is
     * not the case for values that come from a substitution or another file.
     */
    private static boolean startsLine(final ConfigOrigin origin, final @Nullable String key, final String[] lines) {
        final int line = origin.lineNumber();
        if (line < 1 || line > lines.length || origin.filename() != null || origin.url() != null || origin.resource() != null) {
            return false;
        }
        final String text = lines[line - 1].strip();
        return key == null || text.startsWith(key) || text.startsWith('"' + key + '"');
    }

    private static int blankLinesAbove(final String[] lines, final int line) {
        int above = line - 2;
        while (above >= 0 && isComment(lines[above])) {
            --above;
        }
        int blankLines = 0;
        while (above >= 0 && lines[above].isBlank()) {
            --above;
            ++blankLines;
        }
        return blankLines;
    }

    private static boolean isComment(final String line) {
        final String text = line.strip();
        return text.startsWith("#") || text.startsWith("//");
    }

    @Override
    protected boolean emitsFooter() {
        return this.render.getComments();
    }

    @Override
    protected void saveInternal(final ConfigurationNode node, final Writer writer) throws ConfigurateException {
        try {
            if (!node.isMap() && (node.virtual() || node.raw() == null)) {
                writer.write(SYSTEM_LINE_SEPARATOR);
                return;
            }
            final ConfigValue value = this.fromValue(node);
            final String renderedValue = value.render(this.render.setComments(true)); // unwanted comments are never added
            writer.write(RENDERED_BLANK_LINE.matcher(renderedValue).replaceAll("").replaceFirst("^\n+", ""));
        } catch (final IOException io) {
            throw new ConfigurateException(node, io);
        }
    }

    private ConfigValue fromValue(final ConfigurationNode node) {
        final ConfigValue ret;
        if (node.isMap()) {
            final Map<String, ConfigValue> children = node.options().mapFactory().create();
            for (Map.Entry<Object, ? extends ConfigurationNode> ent : node.childrenMap().entrySet()) {
                children.put(String.valueOf(ent.getKey()), this.fromValue(ent.getValue()));
            }
            ret = newConfigObject(children);
        } else if (node.isList()) {
            final List<ConfigValue> children = new ArrayList<>();
            for (ConfigurationNode ent : node.childrenList()) {
                children.add(this.fromValue(ent));
            }
            ret = newConfigList(children);

        } else {
            final @Nullable Object value = node.rawScalar();
            // nodes from other formats can have types that don't exist in HOCON, such as dates
            final @Nullable Object supported = switch (value) {
                case null -> null;
                case BigInteger number -> number.toString();
                case Number number -> number;
                case Boolean bool -> bool;
                case byte[] bytes -> Base64.getEncoder().encodeToString(bytes);
                default -> value.toString();
            };
            ret = ConfigValueFactory.fromAnyRef(supported, CONFIGURATE_ORIGIN.description());
        }

        final List<ConfigNodeComment> nodes = new ArrayList<>();
        final @Nullable Integer blankLines = node.hint(BLANK_LINES);
        if (this.render.getFormatted() && blankLines != null) {
            for (int i = 0; i < blankLines; ++i) {
                nodes.add(BLANK_LINE);
            }
        }
        if (this.render.getComments() && node instanceof CommentedConfigurationNodeIntermediary<?> commentedNode) {
            final @Nullable String origComment = commentedNode.comment();
            if (origComment != null) {
                nodes.addAll(writeComment(origComment));
            }
        }
        final @Nullable String footer = node.ownHint(FOOTER);
        if (this.render.getComments() && footer != null) {
            writeComment(footer).stream().map(ConfigNodeComment::asTrailing).forEach(nodes::add);
        }
        return nodes.isEmpty() ? ret : ret.withOrigin(ret.origin().withComments(nodes));
    }

    private static List<ConfigNodeComment> writeComment(final String comment) {
        return CONFIGURATE_LINE_PATTERN.splitAsStream(comment)
            // allow lines that are only the comment character, for box drawing
            .map(line -> ConfigNodeComment.hashComment(line.startsWith("#") ? line : ' ' + line))
            .toList();
    }

    static ConfigValue newConfigObject(final Map<String, ConfigValue> vals) {
        try {
            return CONFIG_OBJECT_CONSTRUCTOR.newInstance(CONFIGURATE_ORIGIN, vals);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e); // rethrow
        }

    }

    static ConfigValue newConfigList(final List<ConfigValue> vals) {
        try {
            return CONFIG_LIST_CONSTRUCTOR.newInstance(CONFIGURATE_ORIGIN, vals);
        } catch (InstantiationException | IllegalAccessException | InvocationTargetException e) {
            throw new RuntimeException(e); // rethrow
        }
    }

    @Override
    public CommentedConfigurationNode createNode(final ConfigurationOptions options) {
        return CommentedConfigurationNode.root(options.nativeTypes(NATIVE_TYPES));
    }

    // -- Comment handling -- this might have to be updated as the hocon dep changes
    // (But tests should detect this breakage)
    private static final Constructor<? extends ConfigValue> CONFIG_OBJECT_CONSTRUCTOR;
    private static final Constructor<? extends ConfigValue> CONFIG_LIST_CONSTRUCTOR;

    static {
        final Class<? extends ConfigValue> objectClass;
        final Class<? extends ConfigValue> listClass;
        try {
            objectClass = Class.forName("com.typesafe.config.impl.SimpleConfigObject").asSubclass(ConfigValue.class);
            listClass = Class.forName("com.typesafe.config.impl.SimpleConfigList").asSubclass(ConfigValue.class);
        } catch (final ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }

        try {
            CONFIG_OBJECT_CONSTRUCTOR = objectClass.getDeclaredConstructor(ConfigOrigin.class, Map.class);
            CONFIG_OBJECT_CONSTRUCTOR.setAccessible(true);
            CONFIG_LIST_CONSTRUCTOR = listClass.getDeclaredConstructor(ConfigOrigin.class, List.class);
            CONFIG_LIST_CONSTRUCTOR.setAccessible(true);
        } catch (final NoSuchMethodException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

}
