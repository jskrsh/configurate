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
package org.spongepowered.configurate.loader;

import static java.util.Objects.requireNonNull;
import static org.spongepowered.configurate.loader.ParsingException.UNKNOWN_POS;

import com.google.errorprone.annotations.ForOverride;
import net.kyori.option.Option;
import net.kyori.option.OptionSchema;
import net.kyori.option.OptionState;
import net.kyori.option.value.ValueSource;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.RepresentationHint;
import org.spongepowered.configurate.ScopedConfigurationNode;
import org.spongepowered.configurate.reference.ConfigurationReference;
import org.spongepowered.configurate.util.UnmodifiableCollections;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.LineNumberReader;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.Writer;
import java.math.BigDecimal;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Base class for many stream-based configuration loaders. This class provides
 * conversion from a variety of input sources to {@link BufferedReader}
 * suppliers, providing a consistent API for loaders to read from and write to.
 *
 * <p>Either the source or sink may be null. If this is true, this loader may
 * not support either loading or saving. In this case, implementing classes are
 * expected to throw an {@link IOException} for the unsupported operation.</p>
 *
 * @param <N> the {@link ConfigurationNode} type produced by the loader
 * @since 4.0.0
 */
public abstract class AbstractConfigurationLoader<N extends ScopedConfigurationNode<N>> implements ConfigurationLoader<N> {

    /**
     * The escape sequence used by Configurate to separate comment lines.
     */
    public static final String CONFIGURATE_LINE_SEPARATOR = "\n";

    /**
     * A pattern that will match line breaks in comments.
     */
    public static final Pattern CONFIGURATE_LINE_PATTERN = Pattern.compile(CONFIGURATE_LINE_SEPARATOR);

    /**
     * The comment at the end of a document, after the last value.
     *
     * <p>This is set on the root node. In HOCON and XML, other maps and lists
     * can have one as well. Formats without comments ignore it.</p>
     *
     * @since 4.7.1
     */
    public static final RepresentationHint<String> FOOTER = RepresentationHint.<String>builder()
            .identifier("configurate:footer")
            .valueType(String.class)
            .inheritable(false)
            .build();

    /**
     * The line separator used by the system.
     *
     * @see System#lineSeparator()
     */
    protected static final String SYSTEM_LINE_SEPARATOR = System.lineSeparator();

    private static final char BYTE_ORDER_MARK = '\uFEFF';

    private static final char LINE_SEPARATOR = '\u2028';

    private static final char PARAGRAPH_SEPARATOR = '\u2029';

    private static final Pattern LINE_BREAK = Pattern.compile("\\R");

    private static final Pattern CONTROL_CHARACTER = Pattern.compile("[\\p{Cntrl}&&[^\t]]");

    /**
     * The reader source for this loader.
     *
     * <p>Can be null (for loaders which don't support loading!)</p>
     */
    protected final @Nullable Callable<BufferedReader> source;

    /**
     * The writer sink for this loader.
     *
     * <p>Can be null (for loaders which don't support saving!)</p>
     */
    protected final @Nullable Callable<BufferedWriter> sink;

    /**
     * The comment handlers defined for this loader.
     */
    private final List<CommentHandler> commentHandlers;

    /**
     * The mode used to read/write configuration headers.
     */
    private final HeaderMode headerMode;

    /**
     * The default {@link ConfigurationOptions} used by this loader.
     */
    private final ConfigurationOptions defaultOptions;

    /**
     * Create a loader instance from a builder.
     *
     * @param builder the user-configured builder
     * @param commentHandlers supported comment formats for extracting the
     *      configuration header
     * @since 4.0.0
     */
    protected AbstractConfigurationLoader(final Builder<?, ?> builder, final CommentHandler[] commentHandlers) {
        this.source = builder.source();
        this.sink = builder.sink();
        this.headerMode = builder.optionState().value(Builder.HEADER_MODE);
        this.commentHandlers = UnmodifiableCollections.toList(commentHandlers);
        this.defaultOptions = builder.defaultOptions();
    }

    /**
     * Gets the primary {@link CommentHandler} used by this loader.
     *
     * @return the default comment handler
     * @since 4.0.0
     */
    public CommentHandler defaultCommentHandler() {
        return this.commentHandlers.get(0);
    }

    @Override
    public ConfigurationReference<N> loadToReference() throws ConfigurateException {
        return ConfigurationReference.fixed(this);
    }

    @Override
    public N load(final ConfigurationOptions options) throws ParsingException {
        if (this.source == null) {
            throw new ParsingException(UNKNOWN_POS, UNKNOWN_POS, "", "No source present to read from!", null);
        }
        try (BufferedReader source = this.source.call()) {
            skipByteOrderMark(source);
            final StringWriter content = new StringWriter();
            source.transferTo(content);
            return this.read(content.toString(), options);
        } catch (final ParsingException ex) {
            throw ex;
        } catch (final FileNotFoundException | NoSuchFileException e) {
            // Squash -- there's nothing to read
            return createNode(options);
        } catch (final IOException e) {
            throw new ParsingException(UNKNOWN_POS, UNKNOWN_POS, options.header(), null, e);
        } catch (final Exception e) {
            throw new ParsingException(UNKNOWN_POS, UNKNOWN_POS, options.header(), "Unknown error occurred while loading", e);
        }
    }

    private N read(final String document, final ConfigurationOptions options) throws IOException {
        final LineNumberReader reader = new LineNumberReader(new StringReader(document));
        // any part of the document could turn out to be a comment that isn't a header
        final @Nullable String comment = CommentHandlers.extractComment(reader, this.commentHandlers, document.length() + 1);
        final boolean hasHeader = comment != null && !comment.isEmpty() && this.headerMode != HeaderMode.PRESET;
        final N node = createNode(hasHeader ? options.header(comment) : options);
        final int headerLines = reader.getLineNumber();
        try {
            loadInternal(node, reader);
        } catch (final ParsingException ex) {
            throw ex.offsetLine(headerLines);
        }
        return node;
    }

    /**
     * Skip the byte order mark some editors place at the beginning of a file.
     *
     * @param reader reader positioned at the beginning of the file
     * @throws IOException if unable to read
     * @since 4.7.0
     */
    protected static void skipByteOrderMark(final BufferedReader reader) throws IOException {
        reader.mark(1);
        if (reader.read() != BYTE_ORDER_MARK) {
            reader.reset();
        }
    }

    /**
     * Using a created node, attempt to read a configuration file.
     *
     * <p>The header will already have been read if applicable.</p>
     *
     * @param node node to load into
     * @param reader reader to load from
     * @throws ParsingException if an error occurs at any stage of loading
     * @since 4.0.0
     */
    @ForOverride
    protected abstract void loadInternal(N node, BufferedReader reader) throws ParsingException;

    @Override
    public void save(final ConfigurationNode node) throws ConfigurateException {
        if (this.sink == null) {
            throw new ConfigurateException(node, "No sink present to write to!");
        }
        this.checkCanWrite(node);
        // only open the sink once everything has been written successfully, to not destroy an existing file
        final StringWriter writer = new StringWriter();
        try {
            final StringWriter content = new StringWriter();
            saveInternal(node, content);
            final String separator = lineSeparator(content.toString());

            writeHeaderInternal(writer);
            if (this.headerMode != HeaderMode.NONE) {
                final @Nullable String header = node.options().header();
                if (header != null && !header.isEmpty()) {
                    writeComment(CONFIGURATE_LINE_PATTERN.splitAsStream(header), separator, writer);
                    writer.write(separator);
                }
            }
            writer.write(content.toString());
            final @Nullable String footer = emitsFooter() ? node.ownHint(FOOTER) : null;
            if (footer != null) {
                writeFooter(footer, separator, writer);
            }
            try (Writer output = this.sink.call()) {
                output.write(writer.toString());
            }
        } catch (final ConfigurateException ex) {
            throw ex;
        } catch (final Exception ex) {
            throw new ConfigurateException(node, ex);
        }
    }

    private static String lineSeparator(final String content) {
        return content.contains("\n") && !content.contains("\r\n") ? "\n" : SYSTEM_LINE_SEPARATOR;
    }

    private void writeComment(final Stream<String> comment, final String separator, final Writer writer) throws IOException {
        final Iterator<String> lines = defaultCommentHandler().toComment(comment).iterator();
        while (lines.hasNext()) {
            writer.write(lines.next().stripTrailing());
            writer.write(separator);
        }
    }

    private void writeFooter(final String footer, final String separator, final StringWriter writer) throws IOException {
        final String written = writer.toString();
        if (!written.isEmpty() && !written.endsWith("\n")) {
            writer.write(separator);
        }
        // more than one blank line could change a multi-line string at the end of the document
        if (!written.endsWith("\n\n") && !written.endsWith("\r\n\r\n")) {
            writer.write(separator);
        }
        final Stream<String> lines = LINE_BREAK.splitAsStream(footer)
            .map(line -> " " + CONTROL_CHARACTER.matcher(line).replaceAll(""));
        writeComment(lines, separator, writer);
    }

    /**
     * Replace single values in the text of a document.
     *
     * <p>Everything else is left as it is, except that JSON is formatted
     * anew.</p>
     *
     * @param document the text of the document
     * @param values the new strings, numbers and booleans by path
     * @return the changed document
     * @throws ConfigurateException if a value can't be replaced
     * @since 4.7.2
     */
    public String replaceValues(final String document, final Map<NodePath, ?> values) throws ConfigurateException {
        if (values.isEmpty()) {
            return document;
        }

        final boolean marked = !document.isEmpty() && document.charAt(0) == BYTE_ORDER_MARK;
        final String content = marked ? document.substring(1) : document;
        try {
            final N expected = this.read(content, this.defaultOptions);
            for (final Map.Entry<NodePath, ?> entry : values.entrySet()) {
                final N node = expected.node(entry.getKey());
                if (node.rawScalar() == null) {
                    throw new ConfigurateException(node, "There is no value to replace");
                }
                if (!isReplacement(entry.getValue())) {
                    throw new ConfigurateException(node, "Only strings, finite numbers and booleans can replace a value");
                }
                node.raw(entry.getValue());
            }

            final String replaced = this.replaceInternal(content, values);
            if (!hasSameValues(expected, this.read(replaced, this.defaultOptions))) {
                throw new ConfigurateException("The values can't be replaced without changing other values of the document");
            }
            return marked ? BYTE_ORDER_MARK + replaced : replaced;
        } catch (final ConfigurateException ex) {
            throw ex;
        } catch (final IOException ex) {
            throw new ConfigurateException(ex);
        }
    }

    private static boolean isReplacement(final @Nullable Object value) {
        if (value instanceof Double || value instanceof Float) {
            return Double.isFinite(((Number) value).doubleValue());
        }
        return value instanceof String || value instanceof Boolean || value instanceof Number;
    }

    private static boolean hasSameValues(final ConfigurationNode expected, final ConfigurationNode actual) {
        if (expected.isMap() && actual.isMap()) {
            final Map<Object, ? extends ConfigurationNode> children = expected.childrenMap();
            final Map<Object, ? extends ConfigurationNode> others = actual.childrenMap();
            return children.keySet().equals(others.keySet())
                && children.entrySet().stream().allMatch(child -> hasSameValues(child.getValue(), others.get(child.getKey())));
        } else if (expected.isList() && actual.isList()) {
            final List<? extends ConfigurationNode> children = expected.childrenList();
            final List<? extends ConfigurationNode> others = actual.childrenList();
            return children.size() == others.size()
                && IntStream.range(0, children.size()).allMatch(index -> hasSameValues(children.get(index), others.get(index)));
        }
        return expected.isMap() == actual.isMap()
            && expected.isList() == actual.isList()
            && isSameScalar(expected.rawScalar(), actual.rawScalar());
    }

    private static boolean isSameScalar(final @Nullable Object expected, final @Nullable Object actual) {
        if (Objects.deepEquals(expected, actual)) {
            return true;
        }
        return expected instanceof Number && actual instanceof Number
            && isReplacement(expected) && isReplacement(actual)
            && new BigDecimal(expected.toString()).compareTo(new BigDecimal(actual.toString())) == 0;
    }

    /**
     * Perform a replacement of values that exist in the document.
     *
     * @param document the text of the document
     * @param values the new values by path
     * @return the changed document
     * @throws ConfigurateException if the values can't be replaced
     * @since 4.7.2
     */
    @ForOverride
    protected String replaceInternal(final String document, final Map<NodePath, ?> values) throws ConfigurateException {
        throw new ConfigurateException("Replacing values in the text of a document is not supported for this format");
    }

    /**
     * Get a value as written in YAML and TOML.
     *
     * @param value a string, finite number or boolean
     * @return the text of the value
     * @since 4.7.2
     */
    protected static String literal(final Object value) {
        final String text = value.toString();
        if (value instanceof Boolean) {
            return text;
        } else if (value instanceof Number) {
            if (text.indexOf('E') == -1) {
                return text;
            }
            final String plain = new BigDecimal(text).toPlainString();
            return plain.indexOf('.') == -1 ? plain + ".0" : plain;
        }

        final StringBuilder quoted = new StringBuilder(text.length() + 2).append('"');
        for (int i = 0; i < text.length(); ++i) {
            final char character = text.charAt(i);
            switch (character) {
                case '"' -> quoted.append("\\\"");
                case '\\' -> quoted.append("\\\\");
                case '\b' -> quoted.append("\\b");
                case '\t' -> quoted.append("\\t");
                case '\n' -> quoted.append("\\n");
                case '\f' -> quoted.append("\\f");
                case '\r' -> quoted.append("\\r");
                default -> {
                    if (Character.isISOControl(character) || character == LINE_SEPARATOR || character == PARAGRAPH_SEPARATOR) {
                        quoted.append(String.format(Locale.ROOT, "\\u%04x", (int) character));
                    } else {
                        quoted.append(character);
                    }
                }
            }
        }
        return quoted.append('"').toString();
    }

    /**
     * Get the comment at the end of a document that was parsed successfully.
     *
     * <p>This must not be used for formats where the last value of a document
     * can contain lines that look like a comment.</p>
     *
     * @param document the document to read from
     * @param prefixes the prefixes that begin a comment
     * @return the comment, or null if there is none
     * @since 4.7.1
     */
    protected static @Nullable String readFooter(final String document, final String... prefixes) {
        return readFooter(document, text -> true, prefixes);
    }

    /**
     * Get the comment at the end of a document that was parsed successfully.
     *
     * <p>A line that looks like a comment can also be the end of a string with
     * triple quotes. This is the case if the text above it can't be parsed.</p>
     *
     * @param document the document to read from
     * @param parses whether a text can be parsed
     * @param prefixes the prefixes that begin a comment
     * @return the comment, or null if there is none
     * @since 4.7.4
     */
    protected static @Nullable String readFooter(final String document, final Predicate<String> parses, final String... prefixes) {
        final List<String> lines = document.lines().toList();
        int start = lines.size();
        while (start > 0 && isFooterLine(lines, start - 1, parses, prefixes)) {
            --start;
        }

        final List<String> comment = lines.subList(start, lines.size()).stream()
            .map(String::strip)
            .filter(line -> !line.isEmpty())
            .map(line -> stripPrefix(line, prefixes))
            .toList();
        return comment.isEmpty() ? null : String.join(CONFIGURATE_LINE_SEPARATOR, comment);
    }

    private static boolean isFooterLine(
        final List<String> lines,
        final int index,
        final Predicate<String> parses,
        final String... prefixes
    ) {
        final String line = lines.get(index).strip();
        if (line.isEmpty()) {
            return true;
        }
        if (!isComment(line, prefixes)) {
            return false;
        }
        final boolean hasTripleQuotes = line.contains("\"\"\"") || line.contains("'''");
        return !hasTripleQuotes || parses.test(String.join("\n", lines.subList(0, index)));
    }

    private static boolean isComment(final String line, final String... prefixes) {
        return Stream.of(prefixes).anyMatch(line::startsWith);
    }

    private static String stripPrefix(final String line, final String... prefixes) {
        final String text = Stream.of(prefixes)
            .filter(line::startsWith)
            .findFirst()
            .map(prefix -> line.substring(prefix.length()))
            .orElse(line);
        return text.startsWith(" ") ? text.substring(1) : text;
    }

    /**
     * Get whether the {@link #FOOTER} of a node will be written at the end of
     * the document, using the {@link #defaultCommentHandler()}.
     *
     * @return whether to write the footer
     * @since 4.7.1
     */
    @ForOverride
    protected boolean emitsFooter() {
        return false;
    }

    /**
     * Perform format-specific validation of a node.
     *
     * <p>This method will be called before a writer is opened, allowing the
     * loader to perform any basic validation it may need to before it opens a
     * writer replacing an existing file.</p>
     *
     * @param node the node to write
     * @throws ConfigurateException if any invalid data is present
     * @since 4.1.0
     */
    @ForOverride
    protected void checkCanWrite(final ConfigurationNode node) throws ConfigurateException {}

    /**
     * Write out any implementation-specific file header.
     *
     * @param writer writer to output to
     * @throws IOException if an error occurs in the implementation
     * @since 4.0.0
     */
    @ForOverride
    protected void writeHeaderInternal(final Writer writer) throws IOException {}

    /**
     * Perform a save of the node to the provided writer.
     *
     * @param node node to save
     * @param writer writer to output to
     * @throws ConfigurateException if any of the node's data is unsavable
     * @since 4.0.0
     */
    @ForOverride
    protected abstract void saveInternal(ConfigurationNode node, Writer writer) throws ConfigurateException;

    @Override
    public ConfigurationOptions defaultOptions() {
        return this.defaultOptions;
    }

    @Override
    public final boolean canLoad() {
        return this.source != null;
    }

    @Override
    public final boolean canSave() {
        return this.sink != null;
    }

    /**
     * An abstract builder implementation for {@link AbstractConfigurationLoader}s.
     *
     * @param <T> the builder's own type (for chaining using generic types)
     * @since 4.0.0
     */
    public abstract static class Builder<T extends Builder<T, L>, L extends AbstractConfigurationLoader<?>> {

        private static final String CONFIGURATE_PREFIX = "configurate";

        private static final OptionSchema.Mutable UNSAFE_SCHEMA = OptionSchema.emptySchema();
        protected static final OptionSchema SCHEMA = UNSAFE_SCHEMA.frozenView();

        /**
         * How to read and emit headers discovered on documents processed by
         * the created loader.
         *
         * @since 4.2.0
         */
        public static final Option<HeaderMode> HEADER_MODE = UNSAFE_SCHEMA.enumOption("header", HeaderMode.class, HeaderMode.PRESERVE);

        @Deprecated
        protected HeaderMode headerMode;
        private OptionState.@Nullable Builder optionBuilder;
        private @Nullable OptionState optionState;
        protected @Nullable Callable<BufferedReader> source;
        protected @Nullable Callable<BufferedWriter> sink;
        protected ConfigurationOptions defaultOptions = ConfigurationOptions.defaults();

        /**
         * Create a new builder.
         *
         * @since 4.0.0
         */
        protected Builder() {}

        /**
         * Begin building an option state, initialized from the current
         * environment.
         *
         * @return the pre-initialized option state builder
         * @since 4.2.0
         */
        protected OptionState.Builder optionStateBuilder() {
            this.optionState = null;
            if (this.optionBuilder == null) {
                this.optionBuilder = this.optionSchema().stateBuilder()
                        .values(ValueSource.systemProperty(CONFIGURATE_PREFIX))
                        .values(ValueSource.environmentVariable(CONFIGURATE_PREFIX));
            }
            return this.optionBuilder;
        }

        /**
         * Compute a snapshot of the currently set options for created loaders.
         *
         * @return the option state
         * @since 4.2.0
         */
        public OptionState optionState() {
            if (this.optionState == null) {
                this.optionState = this.optionStateBuilder().build();
            }
            return this.optionState;
        }

        /**
         * Set the option state for this loader to the provided state.
         *
         * <p>The provided state must be within the
         * {@link #optionSchema() loader's schema}.</p>
         *
         * @param state the state
         * @return this builder
         * @since 4.2.0
         */
        public T optionState(final OptionState state) {
            this.optionBuilder = this.optionSchema().stateBuilder()
                    .values(state);
            this.optionState = null;

            return this.self();
        }

        /**
         * Modify the state of loader options set on this loader.
         *
         * @param builderConsumer a consumer that receives the modifier to
         *                        perform changes
         * @return this builder
         * @since 4.2.0
         */
        public T editOptions(final Consumer<OptionState.Builder> builderConsumer) {
            this.optionState = null;
            builderConsumer.accept(this.optionStateBuilder());
            return this.self();
        }

        /**
         * Get the schema of available options that can be set on this loader.
         *
         * <p>This schema should inherit from {@link #UNSAFE_SCHEMA}.</p>
         *
         * @return the option schema
         * @since 4.2.0
         */
        @ForOverride
        protected OptionSchema optionSchema() {
            return SCHEMA; // fallback
        }

        @SuppressWarnings("unchecked")
        private T self() {
            return (T) this;
        }

        /**
         * Sets the sink and source of the resultant loader to the given file.
         *
         * <p>The {@link #source() source} is defined using
         * {@link Files#newBufferedReader(Path)} with UTF-8 encoding.</p>
         *
         * <p>The {@link #sink() sink} is defined using {@link AtomicFiles} with UTF-8
         * encoding.</p>
         *
         * @param file the configuration file
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T file(final File file) {
            return path(requireNonNull(file, "file").toPath());
        }

        /**
         * Sets the sink and source of the resultant loader to the given path.
         *
         * <p>The {@link #source() source} is defined using
         * {@link Files#newBufferedReader(Path)} with UTF-8 encoding.</p>
         *
         * <p>The {@link #sink() sink} is defined using {@link AtomicFiles} with UTF-8
         * encoding.</p>
         *
         * @param path the path of the configuration file
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T path(final Path path) {
            final Path absPath = requireNonNull(path, "path").toAbsolutePath();
            this.source = () -> Files.newBufferedReader(absPath, StandardCharsets.UTF_8);
            this.sink = AtomicFiles.atomicWriterFactory(absPath, StandardCharsets.UTF_8);
            return self();
        }

        /**
         * Sets the source of the resultant loader to the given URL.
         *
         * @param url the URL of the source
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T url(final URL url) {
            requireNonNull(url, "url");
            this.source = () -> new BufferedReader(new InputStreamReader(url.openConnection().getInputStream(), StandardCharsets.UTF_8));
            return self();
        }

        /**
         * Sets the source of the resultant loader.
         *
         * <p>The "source" is used by the loader to load the configuration.</p>
         *
         * @param source the source
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T source(final @Nullable Callable<BufferedReader> source) {
            this.source = source;
            return self();
        }

        /**
         * Gets the source to be used by the resultant loader.
         *
         * @return the source
         * @since 4.0.0
         */
        public @Nullable Callable<BufferedReader> source() {
            return this.source;
        }

        /**
         * Sets the sink of the resultant loader.
         *
         * <p>The "sink" is used by the loader to save the configuration.</p>
         *
         * @param sink the sink
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T sink(final @Nullable Callable<BufferedWriter> sink) {
            this.sink = sink;
            return self();
        }

        /**
         * Gets the sink to be used by the resultant loader.
         *
         * @return the sink
         * @since 4.0.0
         */
        public @Nullable Callable<BufferedWriter> sink() {
            return this.sink;
        }

        /**
         * Sets the header mode of the resultant loader.
         *
         * @param mode the header mode
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T headerMode(final HeaderMode mode) {
            this.optionStateBuilder().value(Builder.HEADER_MODE, mode);
            return self();
        }

        /**
         * Gets the header mode to be used by the resultant loader.
         *
         * @return the header mode
         * @since 4.0.0
         */
        @SuppressWarnings("deprecation")
        public HeaderMode headerMode() {
            // manually overridden for some reason?
            if (this.headerMode != null) {
                this.optionStateBuilder().value(HEADER_MODE, this.headerMode);
                this.headerMode = null;
            }
            return this.optionState().value(HEADER_MODE);
        }

        /**
         * Sets the default configuration options to be used by the
         * resultant loader.
         *
         * @param defaultOptions the options
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T defaultOptions(final ConfigurationOptions defaultOptions) {
            this.defaultOptions = requireNonNull(defaultOptions, "defaultOptions");
            return self();
        }

        /**
         * Sets the default configuration options to be used by the resultant
         * loader by providing a function which takes the current default
         * options and applies any desired changes.
         *
         * @param defaultOptions to transform the existing default options
         * @return this builder (for chaining)
         * @since 4.0.0
         */
        public T defaultOptions(final UnaryOperator<ConfigurationOptions> defaultOptions) {
            this.defaultOptions = requireNonNull(defaultOptions.apply(this.defaultOptions), "defaultOptions (updated)");
            return self();
        }

        /**
         * Gets the default configuration options to be used by the resultant
         * loader.
         *
         * @return the options
         * @since 4.0.0
         */
        public ConfigurationOptions defaultOptions() {
            return this.defaultOptions;
        }

        /**
         * Builds the loader.
         *
         * @return a new loader
         * @since 4.0.0
         */
        public abstract L build();

        /**
         * Configure to read from a string, build, and load in one step.
         *
         * @param input the input to load
         * @return a deserialized node
         * @since 4.1.0
         */
        public ConfigurationNode buildAndLoadString(final String input) throws ConfigurateException {
            return this.source(() -> new BufferedReader(new StringReader(input)))
                    .build()
                    .load();
        }

        /**
         * Configure to write to a string, build, and save in one step.
         *
         * @param output the node to write
         * @return the output string
         * @since 4.1.0
         */
        public String buildAndSaveString(final ConfigurationNode output) throws ConfigurateException {
            requireNonNull(output, "output");
            final StringWriter writer = new StringWriter();
            this.sink(() -> new BufferedWriter(writer))
                    .build()
                    .save(output);
            return writer.toString();
        }

    }

}
