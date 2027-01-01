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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.google.common.collect.ImmutableMap;
import com.google.common.io.Resources;
import com.typesafe.config.ConfigValue;
import com.typesafe.config.ConfigValueFactory;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;
import org.spongepowered.configurate.loader.AtomicFiles;
import org.spongepowered.configurate.loader.ParsingException;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.ObjectMapper;
import org.spongepowered.configurate.objectmapping.meta.Setting;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

/**
 * Basic sanity checks for the loader.
 */
@SuppressWarnings("UnusedVariable")
class HoconConfigurationLoaderTest {

    @Test
    void testSimpleLoading(final @TempDir Path tempDir) throws IOException {
        final URL url = this.requireResource("example.conf");
        final Path saveTest = tempDir.resolve("text1.txt");

        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .source(() -> new BufferedReader(new InputStreamReader(url.openStream(), StandardCharsets.UTF_8)))
                .sink(AtomicFiles.atomicWriterFactory(saveTest, StandardCharsets.UTF_8)).build();
        final CommentedConfigurationNode node = loader.load();
        assertEquals("unicorn", node.node("test", "op-level").raw());
        assertEquals("dragon", node.node("other", "op-level").raw());
        final CommentedConfigurationNode testNode = node.node("test");
        assertEquals("Test node", testNode.comment());
        assertEquals("dog park", node.node("other", "location").raw());
        loader.save(node);
        assertIterableEquals(Resources.readLines(this.requireResource("roundtrip-test.conf"), StandardCharsets.UTF_8), Files
                .readAllLines(saveTest, StandardCharsets.UTF_8));
    }

    @Test
    void testSplitLineCommentInput(final @TempDir Path tempDir) throws IOException {
        final Path saveTo = tempDir.resolve("text2.txt");
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .path(saveTo)
                .url(this.requireResource("splitline-comment-input.conf"))
                .build();
        final CommentedConfigurationNode node = loader.load();
        loader.save(node);

        assertIterableEquals(Resources.readLines(this.requireResource("splitline-comment-output.conf"), StandardCharsets.UTF_8),
                Files.readAllLines(saveTo, StandardCharsets.UTF_8));
    }

    @Test
    void testHeaderSaved(final @TempDir Path tempDir) throws IOException {
        final Path saveTo = tempDir.resolve("text3.txt");
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .path(saveTo)
                .build();
        final CommentedConfigurationNode node = loader.createNode(ConfigurationOptions.defaults().header("Hi! I am a header!\n"
                        + "Look at meeeeeee!!!"));
        node.node("node").comment("I have a comment").node("party").set("now");

        loader.save(node);
        assertIterableEquals(Resources.readLines(this.requireResource("header.conf"), StandardCharsets.UTF_8),
                Files.readAllLines(saveTo, StandardCharsets.UTF_8));

    }

    @Test
    void testBooleansNotShared(final @TempDir Path tempDir) throws IOException {
        final URL url = this.requireResource("comments-test.conf");
        final Path saveTo = tempDir.resolve("text4.txt");
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .path(saveTo).url(url).build();

        final CommentedConfigurationNode node = loader.createNode(ConfigurationOptions.defaults());
        node.node("test", "apple").comment("fruit").set(false);
        node.node("test", "donut").set(true).comment("tasty");
        node.node("test", "guacamole").set(true).comment("and chips?");
        node.node("test", "third").set(false).comment("really?");

        loader.save(node);
        assertIterableEquals(Resources.readLines(url, StandardCharsets.UTF_8), Files.readAllLines(saveTo, StandardCharsets.UTF_8));
    }

    @Test
    void testNewConfigObject() {
        final Map<String, ConfigValue> entries = ImmutableMap.of("a", ConfigValueFactory.fromAnyRef("hi"), "b", ConfigValueFactory.fromAnyRef("bye"));
        HoconConfigurationLoader.newConfigObject(entries);
    }

    @Test
    void testNewConfigList() {
        final List<ConfigValue> entries = Arrays.asList(ConfigValueFactory.fromAnyRef("hello"), ConfigValueFactory.fromAnyRef("goodbye"));
        HoconConfigurationLoader.newConfigList(entries);
    }

    @Test
    void testRoundtripAndMergeEmpty(final @TempDir Path tempDir) throws IOException {
        // https://github.com/SpongePowered/Configurate/issues/44
        final URL rsrc = this.requireResource("empty-values.conf");
        final Path output = tempDir.resolve("load-merge-empty.conf");
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .path(output)
                .url(rsrc).build();

        final CommentedConfigurationNode source = loader.load();
        final CommentedConfigurationNode destination = loader.createNode();
        destination.mergeFrom(source);
        loader.save(source);
        assertIterableEquals(Resources.readLines(rsrc, StandardCharsets.UTF_8), Files.readAllLines(output, StandardCharsets.UTF_8));
        loader.save(destination);
        assertIterableEquals(Resources.readLines(rsrc, StandardCharsets.UTF_8), Files.readAllLines(output, StandardCharsets.UTF_8));
    }

    static class OuterConfig {
        static final Class<OuterConfig> TYPE = OuterConfig.class;
        @Setting
        private Section section = new Section();
    }

    @ConfigSerializable
    static class Section {
        @Setting
        private Map<String, String> aliases = new HashMap<>();
    }

    @Test
    void testCreateEmptyObjectMappingSection(final @TempDir Path tempDir) throws IOException {
        // https://github.com/SpongePowered/Configurate/issues/40
        final URL rsrc = this.requireResource("empty-section.conf");
        final Path output = tempDir.resolve("empty-section.conf");
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .defaultOptions(o -> o.shouldCopyDefaults(true))
                .path(output)
                .url(rsrc).build();

        final CommentedConfigurationNode source = loader.createNode();
        ObjectMapper.factory().get(OuterConfig.TYPE).load(source);
        loader.save(source);
        assertIterableEquals(Resources.readLines(rsrc, StandardCharsets.UTF_8), Files.readAllLines(output, StandardCharsets.UTF_8));
    }

    @Test
    void testCommentAtBeginningStripped() throws ConfigurateException {
        final URL resource = this.requireResource("comments-test.conf");

        final CommentedConfigurationNode root = HoconConfigurationLoader.builder()
            .url(resource)
            .build()
            .load();

        assertEquals("fruit", root.node("test", "apple").comment());
        assertEquals("tasty", root.node("test", "donut").comment());
    }

    @Test
    void test2Indent(final @TempDir Path tempDir) throws IOException {
        final URL resource = requireResource("2indent.conf");
        final Path out = tempDir.resolve("outout.conf");

        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
            .indent(2).path(out).url(resource).build();

        final CommentedConfigurationNode loaded = loader.load();
        loader.save(loaded);

        assertIterableEquals(Resources.readLines(resource, StandardCharsets.UTF_8),
            Resources.readLines(out.toUri().toURL(), StandardCharsets.UTF_8));
    }

    @Test
    void testCommentFormattingRoundTrip(final @TempDir Path tempDir) throws IOException {
        final URL resource = this.requireResource("comment-formatting.conf");
        final Path out = tempDir.resolve("out.conf");

        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
            .path(out)
            .url(resource)
            .build();

        loader.save(loader.load());

        assertIterableEquals(
            Resources.readLines(resource, StandardCharsets.UTF_8),
            Resources.readLines(out.toUri().toURL(), StandardCharsets.UTF_8)
        );
    }

    @Test
    void testCommentFormattingEdgeCase() throws IOException {
        // This test is here to let us know if behavior changes,
        // ideally all comments would be perfectly round-tripped
        // but this is an edge case we accept for now.

        final String in = "# #\nkey=value\n";
        final String expectedOut = "##\nkey=value\n";
        final ByteArrayOutputStream s = new ByteArrayOutputStream();
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
            .source(() -> new BufferedReader(new StringReader(in)))
            .sink(() -> new BufferedWriter(new OutputStreamWriter(s, StandardCharsets.UTF_8)))
            .build();
        loader.save(loader.load());
        final String out = s.toString(StandardCharsets.UTF_8);
        assertEquals(expectedOut, out);
    }

    @Test
    void testSaveEmptyCommentLine() throws IOException {
        final String in = """
                ##
                #
                ##
                key=value
                """;
        final String expectedOut = """
                ##
                #\s
                ##
                key=value
                """;
        final ByteArrayOutputStream s = new ByteArrayOutputStream();
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder()
                .source(() -> new BufferedReader(new StringReader(in)))
                .sink(() -> new BufferedWriter(new OutputStreamWriter(s, StandardCharsets.UTF_8)))
                .build();
        loader.save(loader.load());
        final String out = s.toString(StandardCharsets.UTF_8);
        assertEquals(expectedOut, out);
    }

    private static String roundtrip(final String in, final UnaryOperator<HoconConfigurationLoader.Builder> options) throws IOException {
        final StringWriter out = new StringWriter();
        final HoconConfigurationLoader loader = options.apply(HoconConfigurationLoader.builder())
                .source(() -> new BufferedReader(new StringReader(in)))
                .sink(() -> new BufferedWriter(out))
                .build();
        loader.save(loader.load());
        return out.toString();
    }

    @Test
    void testBlankLinesPreserved() throws IOException {
        final String in = """
                # first
                first=1


                # section
                # with two lines
                section {

                    text="# not a comment"
                    "quoted key"=2

                    empty {}

                    list=[
                        1,

                        # two
                        2,
                        {
                            a=1

                            b=2
                        }
                    ]
                }

                last=3
                """;
        assertEquals(in, roundtrip(in, b -> b));
        assertEquals(in, roundtrip(in.replace("\n", "\r\n"), b -> b));
    }

    @Test
    void testBlankLinesAfterMultilineString() throws IOException {
        final String in = """
                text=\"""
                a

                # b
                c\"""
                object {
                    a=1
                }

                other {
                    b=2
                }
                """;
        final String expected = """
                text="\\na\\n\\n# b\\nc"
                object {
                    a=1
                }

                other {
                    b=2
                }
                """;
        assertEquals(expected, roundtrip(in, b -> b));
    }

    @Test
    void testBlankLinesOnlyOnFirstNodeOfLine() throws IOException {
        final String in = """
                a.b.c=1

                d.e=2

                g { h=4, i=[5, 6] }
                j=${g}
                """;
        final String expected = """
                a {
                    b {
                        c=1
                    }
                }

                d {
                    e=2
                }

                g {
                    h=4
                    i=[
                        5,
                        6
                    ]
                }
                j {
                    h=4
                    i=[
                        5,
                        6
                    ]
                }
                """;
        assertEquals(expected, roundtrip(in, b -> b));
    }

    @Test
    void testBlankLinesWithOptions() throws IOException {
        final String in = """
                a=1

                # comment
                b=2
                """;
        assertEquals("a=1\n\nb=2\n", roundtrip(in, b -> b.emitComments(false)));
        assertEquals("a=1,b=2", roundtrip(in, b -> b.emitComments(false).prettyPrinting(false)));
        assertEquals("{\n    \"a\" : 1,\n\n    \"b\" : 2\n}\n", roundtrip(in, b -> b.emitComments(false).emitJsonCompatible(true)));
    }

    @Test
    void testBlankLinesAtBeginningIgnored() throws IOException {
        final StringWriter out = new StringWriter();
        final HoconConfigurationLoader loader = HoconConfigurationLoader.builder().sink(() -> new BufferedWriter(out)).build();
        final CommentedConfigurationNode node = loader.createNode();
        node.node("a").set(1).hint(HoconConfigurationLoader.BLANK_LINES, 2);
        node.node("b").set(2).hint(HoconConfigurationLoader.BLANK_LINES, 1);
        loader.save(node);
        assertEquals("a=1\n\nb=2\n", out.toString());
    }

    private URL requireResource(final String path) {
        final @Nullable URL resource = this.getClass().getResource('/' + path);
        assertNotNull(resource, () -> "Resource " + path + " was not present when expected to be!");
        return resource;
    }

    @Test
    void testListsWithNull() throws ConfigurateException {
        final ConfigurationNode node = HoconConfigurationLoader.builder()
            .buildAndLoadString("a = [1, null, 3]\nb = [null, 1]\nc = [null]\nd = { e = null }\n");
        assertEquals(Map.of("a", List.of(1, 3), "b", List.of(1), "c", List.of(), "d", Map.of()), node.raw());
    }

    @Test
    void testCommentsFollowedByBlankLine() throws ConfigurateException {
        final ConfigurationNode node = HoconConfigurationLoader.builder()
            .buildAndLoadString("a = 1\n\n# section\n\n# b\nb = 2\nc = [\n  # element\n\n  1\n]\n");
        assertEquals("section\nb", ((CommentedConfigurationNode) node.node("b")).comment());
        assertEquals("element", ((CommentedConfigurationNode) node.node("c", 0)).comment());
    }

    @Test
    void testOrderOfMergedObjects() throws ConfigurateException {
        final ConfigurationNode node = HoconConfigurationLoader.builder()
            .buildAndLoadString("a.z = 1\na.y = 2\na { x = 3 }\na.y = 4\n");
        assertEquals(List.of("z", "y", "x"), List.copyOf(node.node("a").childrenMap().keySet()));
        assertEquals(4, node.node("a", "y").raw());
    }

    @Test
    void testErrorHasMessageAndLine() {
        final ParsingException thrown = assertThrows(ParsingException.class,
            () -> HoconConfigurationLoader.builder().buildAndLoadString("# header\n\na = 1\nb = ${missing}\n"));
        assertEquals(4, thrown.line());
        assertEquals("b = ${missing}", thrown.context());
        assertEquals("Could not resolve substitution to a value: ${missing}", thrown.rawMessage());
    }

    @Test
    void testValuesFromOtherFormats() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        node.node("date").raw(LocalDate.of(2024, 1, 2));
        assertEquals("date=\"2024-01-02\"", HoconConfigurationLoader.builder().buildAndSaveString(node).strip());
    }

    @Test
    void testCommentsAtEnd() throws ConfigurateException {
        final ConfigurationNode node = HoconConfigurationLoader.builder()
            .buildAndLoadString("# Header\n\na = 1 # inline\n\n# The end\n//   of the file\n");
        assertEquals("The end\n  of the file", node.hint(HoconConfigurationLoader.FOOTER));
        assertEquals("# Header\n\n# inline\na=1\n\n# The end\n#   of the file\n", HoconConfigurationLoader.builder().buildAndSaveString(node));
    }

    @Test
    void testStringAtEndIsNoComment() throws ConfigurateException {
        for (final String prefix : List.of("#", "//")) {
            final ConfigurationNode node = HoconConfigurationLoader.builder()
                .buildAndLoadString("a = \"\"\"b\n" + prefix + " c\"\"\"\n# The \"\"\" end\n");
            assertEquals("b\n" + prefix + " c", node.node("a").raw());
            assertEquals("The \"\"\" end", node.hint(HoconConfigurationLoader.FOOTER));
        }
    }

    @Test
    void testCommentsBeforeClosingBrace() throws ConfigurateException {
        final String document = """
            # section
            section {
                a=1
                # b=2
                # c=3
            }
            list=[
                1,
                2
                # 3
            ]
            # same
            empty {
                # same
            }
            last=1
            """;
        final ConfigurationNode node = HoconConfigurationLoader.builder().buildAndLoadString(document);
        assertEquals("b=2\nc=3", node.node("section").hint(HoconConfigurationLoader.FOOTER));
        assertEquals("3", node.node("list").hint(HoconConfigurationLoader.FOOTER));
        assertEquals("same", node.node("empty").hint(HoconConfigurationLoader.FOOTER));
        assertEquals(document, HoconConfigurationLoader.builder().buildAndSaveString(node));

        final ConfigurationNode compact = HoconConfigurationLoader.builder()
            .buildAndLoadString(HoconConfigurationLoader.builder().prettyPrinting(false).buildAndSaveString(node));
        assertEquals(node.raw(), compact.raw());
        assertEquals("b=2\nc=3", compact.node("section").hint(HoconConfigurationLoader.FOOTER));

        final ConfigurationNode withBraces = HoconConfigurationLoader.builder().buildAndLoadString("{\n  a = 1\n  # end\n}\n");
        assertEquals("a=1\n\n# end\n", HoconConfigurationLoader.builder().buildAndSaveString(withBraces));
    }

    @Test
    void testBinaryFromOtherFormats() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        node.node("data").raw(new byte[] {1, 2, 3});
        assertEquals("data=AQID", HoconConfigurationLoader.builder().buildAndSaveString(node).strip());
    }

}
