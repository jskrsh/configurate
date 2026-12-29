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

import io.leangen.geantyref.TypeToken;
import net.kyori.option.Option;
import net.kyori.option.OptionSchema;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.RepresentationHint;
import org.spongepowered.configurate.loader.AbstractConfigurationLoader;
import org.spongepowered.configurate.loader.CommentHandler;
import org.spongepowered.configurate.loader.CommentHandlers;
import org.spongepowered.configurate.loader.ParsingException;
import org.spongepowered.configurate.util.UnmodifiableCollections;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;
import org.yaml.snakeyaml.error.YAMLException;
import org.yaml.snakeyaml.nodes.Node;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.math.BigInteger;
import java.sql.Timestamp;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * A loader for YAML-formatted configurations, using the SnakeYAML library for
 * parsing and generation.
 *
 * @since 4.0.0
 */
public final class YamlConfigurationLoader extends AbstractConfigurationLoader<CommentedConfigurationNode> {

    /**
     * YAML native types from <a href="https://yaml.org/type/">YAML 1.1 Global tags</a>.
     *
     * <p>using SnakeYaml representation: https://bitbucket.org/snakeyaml/snakeyaml/wiki/Documentation#markdown-header-yaml-tags-and-java-types
     */
    private static final Set<Class<?>> NATIVE_TYPES = UnmodifiableCollections.toSet(
            Boolean.class, Integer.class, Long.class, BigInteger.class, Double.class, // numeric
            byte[].class, String.class, Date.class, java.sql.Date.class, Timestamp.class); // complex types

    private static final int MAX_NESTING_DEPTH = 500;

    /**
     * Whether a node's comment is placed on the same line as its value, rather
     * than on the lines above it.
     *
     * <p>If the comment has multiple lines, only the last line is placed on the
     * same line as the value. Comments in flow style collections, and on list
     * items that span multiple lines, are always placed above.</p>
     *
     * @since 4.6.0
     */
    public static final RepresentationHint<Boolean> INLINE_COMMENT = RepresentationHint.<Boolean>builder()
            .identifier("configurate:yaml/inline-comment")
            .valueType(Boolean.class)
            .defaultValue(false)
            .inheritable(false)
            .build();

    /**
     * The blank lines above a node, each as the amount of comment lines above
     * it.
     *
     * <p>{@code 0} is a blank line above the comment of the node.</p>
     *
     * @since 4.7.2
     */
    public static final RepresentationHint<List<Integer>> BLANK_LINES = RepresentationHint.<List<Integer>>builder()
            .identifier("configurate:yaml/blank-lines")
            .valueType(new TypeToken<List<Integer>>() {})
            .inheritable(false)
            .build();

    /**
     * The style a string is written in.
     *
     * <p>This is set for all strings that aren't plain when loading, and for
     * plain strings that other parsers might read as a different type, such as
     * {@code 12:30}. It only applies to string values. If a string can't be
     * represented in the chosen style, another one will be used. Without a
     * style, one is chosen based on the contents of the string.</p>
     *
     * @since 4.6.0
     */
    public static final RepresentationHint<ScalarStyle> SCALAR_STYLE = RepresentationHint.<ScalarStyle>builder()
            .identifier("configurate:yaml/scalar-style")
            .valueType(ScalarStyle.class)
            .inheritable(false)
            .build();

    /**
     * The style a map or list is written in.
     *
     * <p>This is set for all maps and lists that aren't empty when loading, and
     * only applies if no {@linkplain Builder#nodeStyle(NodeStyle) node style}
     * has been set for the loader. Without a style, one is chosen based on the
     * contents.</p>
     *
     * @since 4.7.0
     */
    public static final RepresentationHint<NodeStyle> COLLECTION_STYLE = RepresentationHint.<NodeStyle>builder()
            .identifier("configurate:yaml/collection-style")
            .valueType(NodeStyle.class)
            .inheritable(false)
            .build();

    /**
     * Creates a new {@link YamlConfigurationLoader} builder.
     *
     * @return a new builder
     * @since 4.0.0
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Builds a {@link YamlConfigurationLoader}.
     *
     * <p>This builder supports the following options:</p>
     * <dl>
     *     <dt>&lt;prefix&gt;.yaml.node-style</dt>
     *     <dd>Equivalent to {@link #nodeStyle(NodeStyle)}</dd>
     *     <dt>&lt;prefix&gt;.yaml.emit_comments</dt>
     *     <dd>Equivalent to {@link #emitComments(boolean)}</dd>
     * </dl>
     *
     * @since 4.0.0
     */
    public static final class Builder extends AbstractConfigurationLoader.Builder<Builder, YamlConfigurationLoader> {

        private static final OptionSchema.Mutable UNSAFE_SCHEMA = OptionSchema.childSchema(AbstractConfigurationLoader.Builder.SCHEMA);

        /**
         * A schema of options available to configure the YAML loader.
         *
         * @since 4.2.0
         */
        public static final OptionSchema SCHEMA = UNSAFE_SCHEMA.frozenView();

        /**
         * The collection node style to use globally when emitting with
         * this loader.
         *
         * @see #nodeStyle(NodeStyle)
         * @since 4.2.0
         */
        public static final Option<NodeStyle> NODE_STYLE = UNSAFE_SCHEMA.enumOption("yaml:node_style", NodeStyle.class, null);

        /**
         * The indent size (in spaces) to use for documents emitted by
         * the created loader.
         *
         * @see #indent(int)
         * @since 4.2.0
         */
        public static final Option<Integer> INDENT = UNSAFE_SCHEMA.intOption("yaml:indent", 2);

        /**
         * Set whether comments will be emitted.
         *
         * @see #emitComments(boolean)
         * @since 4.6.0
         */
        public static final Option<Boolean> COMMENTS = UNSAFE_SCHEMA.booleanOption("yaml:emit_comments", true);

        private final DumperOptions options = new DumperOptions();

        Builder() {
            this.defaultOptions(o -> o.nativeTypes(NATIVE_TYPES));
        }

        @Override
        protected OptionSchema optionSchema() {
            return SCHEMA;
        }

        /**
         * Sets the level of indentation the resultant loader should use.
         *
         * @param indent the indent level
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public Builder indent(final int indent) {
            this.optionStateBuilder().value(INDENT, indent);
            return this;
        }

        /**
         * Gets the level of indentation to be used by the resultant loader.
         *
         * @return the indent level
         * @since 4.0.0
         */
        public int indent() {
            return this.optionState().value(INDENT);
        }

        /**
         * Sets the node style the built loader should use.
         *
         * <dl><dt>Flow</dt>
         * <dd>the compact, json-like representation.<br>
         * Example: <code>
         *     {value: [list, of, elements], another: value}
         * </code></dd>
         *
         * <dt>Block</dt>
         * <dd>expanded, traditional YAML<br>
         * Example: <code>
         *     value:
         *     - list
         *     - of
         *     - elements
         *     another: value
         * </code></dd>
         * </dl>
         *
         * <p>A {@code null} value will tell the loader to pick a value
         * automatically based on the contents of each non-scalar node.</p>
         *
         * @param style the node style to use
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public Builder nodeStyle(final @Nullable NodeStyle style) {
            this.optionStateBuilder().value(NODE_STYLE, style);
            return this;
        }

        /**
         * Gets the node style to be used by the resultant loader.
         *
         * @return the node style
         * @since 4.0.0
         */
        public @Nullable NodeStyle nodeStyle() {
            return this.optionState().value(NODE_STYLE);
        }

        /**
         * Set whether comments should be emitted.
         *
         * <p>Comments will always be loaded from files and
         * stored in memory.</p>
         *
         * @param emitComments whether to emit comments
         * @return this builder (for chaining)
         * @since 4.6.0
         */
        public Builder emitComments(final boolean emitComments) {
            this.optionStateBuilder().value(COMMENTS, emitComments);
            return this;
        }

        /**
         * Gets whether comments should be emitted by the resultant loader.
         *
         * @return whether to emit comments
         * @since 4.6.0
         */
        public boolean emitComments() {
            return this.optionState().value(COMMENTS);
        }

        @Override
        public YamlConfigurationLoader build() {
            return new YamlConfigurationLoader(this);
        }
    }

    private final LoaderOptions loaderOpts;
    private final DumperOptions dumperOpts;

    private YamlConfigurationLoader(final Builder builder) {
        super(builder, new CommentHandler[] {CommentHandlers.HASH});
        this.loaderOpts = new LoaderOptions()
            .setAcceptTabs(true)
            .setProcessComments(false);
        this.loaderOpts.setCodePointLimit(Integer.MAX_VALUE);
        this.loaderOpts.setNestingDepthLimit(MAX_NESTING_DEPTH);
        this.loaderOpts.setMaxAliasesForCollections(Integer.MAX_VALUE); // limited by YamlDocumentChecker instead

        this.dumperOpts = builder.options;
        this.dumperOpts.setDefaultFlowStyle(NodeStyle.asSnakeYaml(builder.optionState().value(Builder.NODE_STYLE)));
        this.dumperOpts.setIndent(builder.optionState().value(Builder.INDENT));
        this.dumperOpts.setSplitLines(false);
        this.dumperOpts.setNonPrintableStyle(DumperOptions.NonPrintableStyle.ESCAPE);
        this.dumperOpts.setProcessComments(builder.optionState().value(Builder.COMMENTS));
    }

    @Override
    protected void loadInternal(final CommentedConfigurationNode node, final BufferedReader reader) throws ParsingException {
        final StringWriter document = new StringWriter();
        try {
            reader.transferTo(document);
        } catch (final IOException ex) {
            throw ParsingException.wrap(node, ex);
        }

        final YamlConstructor constructor = new YamlConstructor(this.loaderOpts);
        try {
            final @Nullable Node root = this.compose(document.toString());
            if (root != null) {
                YamlDocumentChecker.check(root);
            }
            final YamlCommentCollector comments = YamlCommentCollector.collect(document.toString(), root);
            if (root != null) {
                constructor.construct(root, comments.comments(), node);
            }
            node.hint(FOOTER, comments.footer());
        } catch (final MarkedYAMLException ex) {
            throw parseError(node, document.toString(), ex);
        } catch (final YAMLException ex) {
            throw new ParsingException(node, ParsingException.UNKNOWN_POS, ParsingException.UNKNOWN_POS, null, ex.getMessage(), ex);
        }
    }

    private static ParsingException parseError(final ConfigurationNode node, final String document, final MarkedYAMLException ex) {
        final String message = Stream.of(ex.getContext(), ex.getProblem())
            .filter(Objects::nonNull)
            .collect(Collectors.joining(", "));
        final @Nullable Mark mark = ex.getProblemMark() == null ? ex.getContextMark() : ex.getProblemMark();
        if (mark == null) {
            return new ParsingException(node, ParsingException.UNKNOWN_POS, ParsingException.UNKNOWN_POS, null, message, ex);
        }
        final @Nullable String line = document.lines().skip(mark.getLine()).findFirst().orElse(null);
        return new ParsingException(node, mark.getLine() + 1, mark.getColumn() + 1, line, message, ex);
    }

    @Override
    protected boolean emitsFooter() {
        return this.dumperOpts.isProcessComments();
    }

    @Override
    protected void saveInternal(final ConfigurationNode node, final Writer writer) {
        this.createYaml(new YamlConstructor(this.loaderOpts)).dump(node, writer);
    }

    @Override
    protected String replaceInternal(final String document, final Map<NodePath, ?> values) throws ConfigurateException {
        final Map<NodePath, String> literals = new LinkedHashMap<>();
        values.forEach((path, value) -> literals.put(path, literal(value)));

        final YamlConstructor constructor = new YamlConstructor(this.loaderOpts);
        try {
            final Node root = this.compose(document);
            constructor.mergeKeys(root);
            return YamlValueReplacer.replace(document, path -> constructor.findScalar(root, path), literals);
        } catch (final YAMLException ex) {
            throw new ConfigurateException(ex);
        }
    }

    private @Nullable Node compose(final String document) {
        return new YamlComposer(document, new YamlResolver(), this.loaderOpts).getSingleNode();
    }

    private Yaml createYaml(final YamlConstructor constructor) {
        final YamlRepresenter representer = new YamlRepresenter(this.dumperOpts, this.dumperOpts.isProcessComments());
        return new Yaml(constructor, representer, this.dumperOpts, this.loaderOpts, new YamlResolver());
    }

    @Override
    public CommentedConfigurationNode createNode(final ConfigurationOptions options) {
        return CommentedConfigurationNode.root(options);
    }

}
