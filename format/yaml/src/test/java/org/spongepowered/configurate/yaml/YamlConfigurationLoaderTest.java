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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.leangen.geantyref.TypeToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.loader.ConfigurationLoader;
import org.spongepowered.configurate.loader.ParsingException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Basic sanity checks for the loader.
 */
class YamlConfigurationLoaderTest {

    @Test
    void testSimpleLoading() throws ConfigurateException {
        final URL url = this.getClass().getResource("/example.yml");
        final ConfigurationLoader<CommentedConfigurationNode> loader = YamlConfigurationLoader.builder()
                .url(url).build();
        final ConfigurationNode node = loader.load();
        assertEquals("unicorn", node.node("test", "op-level").raw());
        assertEquals("dragon", node.node("other", "op-level").raw());
        assertEquals("dog park", node.node("other", "location").raw());


        final List<Map<String, List<String>>> fooList = new ArrayList<>(node.node("foo")
            .getList(new TypeToken<Map<String, List<String>>>() {}));
        assertEquals(0, fooList.get(0).get("bar").size());
    }

    @Test
    void testReadWithTabs() throws ConfigurateException {
        final ConfigurationNode expected = CommentedConfigurationNode.root(n -> {
            n.node("document").act(d -> {
                d.node("we").raw("support tabs");
                d.node("and").raw("literal tabs\tin strings");
                d.node("with").act(w -> {
                    w.appendListNode().raw("more levels");
                    w.appendListNode().raw("of indentation");
                });
            });
        });

        final URL url = this.getClass().getResource("/tab-example.yml");
        final ConfigurationLoader<CommentedConfigurationNode> loader = YamlConfigurationLoader.builder()
                .url(url).build();
        final ConfigurationNode node = loader.load();
        assertEquals(expected, node);
    }

    @Test
    void testWriteBasicFile(final @TempDir Path tempDir) throws ConfigurateException, IOException {
        final Path target = tempDir.resolve("write-basic.yml");
        final ConfigurationNode node = BasicConfigurationNode.root(n -> {
            n.node("mapping", "first").set("hello");
            n.node("mapping", "second").set("world");

            n.node("list").act(c -> {
                c.appendListNode().set(1);
                c.appendListNode().set(2);
                c.appendListNode().set(3);
                c.appendListNode().set(4);
            });
        });

        final YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .path(target)
                .nodeStyle(NodeStyle.BLOCK)
                .build();

        loader.save(node);

        assertEquals(readLines(this.getClass().getResource("write-expected.yml")), Files.readAllLines(target, StandardCharsets.UTF_8));
    }

    @Test
    void testLoadComments() throws ConfigurateException {
        final CommentedConfigurationNode node = YamlConfigurationLoader.builder()
                .url(this.getClass().getResource("comments.yml"))
                .build()
                .load();

        assertEquals("Example configuration", node.options().header());
        assertNull(node.node("title").comment());
        assertEquals("The port to listen on\nMust be unused\nnot 80", node.node("port").comment());
        assertEquals(true, node.node("port").hint(YamlConfigurationLoader.INLINE_COMMENT));
        assertEquals("Server settings", node.node("server").comment());
        assertEquals("where to listen", node.node("server", "host").comment());
        assertEquals("shown on join", node.node("server", "motd").comment());
        assertEquals("First product", node.node("products", 0).comment());
        assertNull(node.node("products", 0, "name").comment());
        assertEquals("Internal name", node.node("products", 1, "name").comment());
        assertEquals("all of them", node.node("tags").comment());
    }

    @Test
    void testRoundTripComments(final @TempDir Path tempDir) throws IOException {
        final URL url = this.getClass().getResource("comments.yml");
        final Path saveTo = tempDir.resolve("roundtrip.yml");
        final YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .path(saveTo)
                .nodeStyle(NodeStyle.BLOCK)
                .url(url)
                .build();

        loader.save(loader.load());
        assertEquals(readLines(url), Files.readAllLines(saveTo, StandardCharsets.UTF_8));
    }

    @Test
    void testRoundTripScalarStyles(final @TempDir Path tempDir) throws IOException {
        final URL url = this.getClass().getResource("scalar-styles.yml");
        final Path saveTo = tempDir.resolve("roundtrip.yml");
        final YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                .path(saveTo)
                .nodeStyle(NodeStyle.BLOCK)
                .url(url)
                .build();

        final CommentedConfigurationNode node = loader.load();
        assertNull(node.node("plain").hint(YamlConfigurationLoader.SCALAR_STYLE));
        assertEquals(ScalarStyle.FOLDED, node.node("folded").hint(YamlConfigurationLoader.SCALAR_STYLE));

        loader.save(node);
        assertEquals(readLines(url), Files.readAllLines(saveTo, StandardCharsets.UTF_8));
    }

    @Test
    void testScalarStyleOnlyAppliesToStrings() throws ConfigurateException {
        final YamlConfigurationLoader.Builder builder = YamlConfigurationLoader.builder().nodeStyle(NodeStyle.BLOCK);
        final ConfigurationNode node = builder.buildAndLoadString("port: \"8080\"");
        node.node("port").set(9090);

        assertEquals(List.of("port: 9090"), builder.buildAndSaveString(node).lines().toList());
    }

    @Test
    void testCommentsDoNotAffectValues() throws ConfigurateException {
        final String source = """
            base: &base
              # in anchor
              x: 1
            merged:
              <<: *base # merge
              y: 2
            set: !!set # tagged
              ? a
            flow: { # opening
              a: 1, # first
              # second
              b: [1,
                2] # last
            }
            list:
            - ~ # dropped
            # kept
            - \uD83E\uDD84 # unicorn
            """;
        final CommentedConfigurationNode node = (CommentedConfigurationNode) YamlConfigurationLoader.builder().buildAndLoadString(source);

        assertEquals(Map.of("x", 1, "y", 2), node.node("merged").raw());
        assertEquals("in anchor", node.node("merged", "x").comment());
        assertEquals(List.of("a"), node.node("set").raw());
        assertEquals(Map.of("a", 1, "b", List.of(1, 2)), node.node("flow").raw());
        assertEquals("opening\nfirst", node.node("flow", "a").comment());
        assertEquals("second\nlast", node.node("flow", "b").comment());
        assertEquals(1, node.node("list").childrenList().size());
        assertEquals("kept\nunicorn", node.node("list", 0).comment());
    }

    @Test
    void testCommentCannotEscapeLine() throws ConfigurateException {
        final CommentedConfigurationNode node = CommentedConfigurationNode.root();
        node.node("key").set("value").comment("first\rinjected: true");

        final ConfigurationNode loaded = YamlConfigurationLoader.builder()
                .buildAndLoadString(YamlConfigurationLoader.builder().buildAndSaveString(node));
        assertEquals(node.raw(), loaded.raw());
    }

    @Test
    void testCommentsNotEmitted() throws ConfigurateException {
        final CommentedConfigurationNode node = CommentedConfigurationNode.root();
        node.node("key").set("value").comment("hidden");

        final String output = YamlConfigurationLoader.builder()
                .nodeStyle(NodeStyle.BLOCK)
                .emitComments(false)
                .buildAndSaveString(node);
        assertEquals(List.of("key: value"), output.lines().toList());
    }

    @Test
    void testParseErrorHasPosition() {
        final ParsingException ex = assertThrows(ParsingException.class, () ->
                YamlConfigurationLoader.builder().buildAndLoadString("a: 1\nb: ]\n"));
        assertEquals(2, ex.line());
        assertEquals(4, ex.column());
        assertEquals("b: ]", ex.context());
    }

    private static List<String> readLines(final URL source) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(source.openStream(), StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.toList());
        }
    }

    private static String reload(final String content) throws ConfigurateException {
        return YamlConfigurationLoader.builder().buildAndSaveString(YamlConfigurationLoader.builder().buildAndLoadString(content));
    }

    @Test
    void testAmbiguousValuesAreStrings() throws ConfigurateException {
        final String content = """
            time: 12:30
            mode: '010'
            date: 2024-01-01
            quoted: 'off'
            """;
        final ConfigurationNode node = YamlConfigurationLoader.builder().buildAndLoadString(content);
        assertEquals("12:30", node.node("time").raw());
        assertEquals(10, YamlConfigurationLoader.builder().buildAndLoadString("mode: 010").node("mode").getInt());
        assertEquals("2024-01-01", node.node("date").raw());
        assertEquals(content, reload(content));
    }

    @Test
    void testBooleanWords() throws ConfigurateException {
        final ConfigurationNode node = YamlConfigurationLoader.builder()
            .buildAndLoadString("on: [yes, No, on, OFF, true, 'yes', null, y]");

        assertEquals(Map.of("on", List.of(true, false, true, false, true, "yes", "y")), node.raw());
    }

    @Test
    void testAmbiguousStringsAreQuoted() throws ConfigurateException {
        final CommentedConfigurationNode node = YamlConfigurationLoader.builder().nodeStyle(NodeStyle.BLOCK).build().createNode();
        node.node("a").raw("yes");
        node.node("b").raw("12:30");
        node.node("c").raw("plain");
        assertEquals("a: 'yes'\nb: '12:30'\nc: plain\n",
            YamlConfigurationLoader.builder().nodeStyle(NodeStyle.BLOCK).buildAndSaveString(node));
    }

    @Test
    void testNumbersAndConstants() throws ConfigurateException {
        final ConfigurationNode node = YamlConfigurationLoader.builder()
            .buildAndLoadString("[0, -12, 1_000, 0xFF, 0b11, 1.5, .5, 1e3, -.inf, true, False, ~, null, '1', 9999999999]");
        assertEquals(List.of(0, -12, 1000, 255, 3, 1.5, 0.5, 1000.0, Double.NEGATIVE_INFINITY, true, false, "1", 9999999999L), node.raw());
    }

    @Test
    void testCollectionStyleIsKept() throws ConfigurateException {
        final String content = """
            block:
              a: 1
              b: 2
            flow: {a: 1, b: 2}
            list:
            - 1
            - 2
            inline: [1, 2]
            """;
        assertEquals(content, reload(content));
        assertEquals("a: 1\n", reload("a: 1\n"));
        assertEquals("{a: 1}\n", YamlConfigurationLoader.builder().nodeStyle(NodeStyle.FLOW)
            .buildAndSaveString(YamlConfigurationLoader.builder().buildAndLoadString("a: 1\n")));
    }

    @Test
    void testInvalidAliases() throws ConfigurateException {
        final ParsingException recursive = assertThrows(ParsingException.class,
            () -> YamlConfigurationLoader.builder().buildAndLoadString("a: &a\n  b: *a\n"));
        assertEquals(1, recursive.line());

        final StringBuilder bomb = new StringBuilder("a0: &a0 [x, x, x, x, x, x, x, x, x, x]\n");
        for (int i = 1; i < 20; ++i) {
            bomb.append('a').append(i).append(": &a").append(i).append(" [").append(("*a" + (i - 1) + ", ").repeat(10)).append("]\n");
        }
        assertThrows(ParsingException.class, () -> YamlConfigurationLoader.builder().buildAndLoadString(bomb.toString()));
    }

    @Test
    void testManyAliasesAndLevels() throws ConfigurateException {
        final String aliases = "base: &base {k: 1}\nlist: [" + "*base, ".repeat(500) + "]\n";
        assertEquals(500, YamlConfigurationLoader.builder().buildAndLoadString(aliases).node("list").childrenList().size());

        final String nested = "[".repeat(200) + "]".repeat(200);
        assertTrue(YamlConfigurationLoader.builder().buildAndLoadString(nested).isList());
    }

    @Test
    void testNullKeyIsAnError() {
        final ParsingException thrown = assertThrows(ParsingException.class,
            () -> YamlConfigurationLoader.builder().buildAndLoadString("a: 1\n~: 2\n"));
        assertEquals(2, thrown.line());
    }

    @Test
    void testSpecialCharacters() throws ConfigurateException {
        for (final String value : List.of("a\u0000b", "bell\u0007", "next\u0085line", "line\u2028separator", "esc\u001B[0m\nsecond")) {
            final CommentedConfigurationNode node = YamlConfigurationLoader.builder().build().createNode();
            node.node("a").raw(value);
            final String saved = YamlConfigurationLoader.builder().buildAndSaveString(node);
            assertEquals(value, YamlConfigurationLoader.builder().buildAndLoadString(saved).node("a").raw());
        }
    }

    @Test
    void testValuesFromOtherFormats() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        node.node("date").raw(LocalDate.of(2024, 1, 2));
        assertEquals("date: '2024-01-02'\n", YamlConfigurationLoader.builder().buildAndSaveString(node));
    }

    @Test
    void testEnumsAreSavedByName() throws ConfigurateException {
        final CommentedConfigurationNode created = YamlConfigurationLoader.builder().build().createNode();
        for (final ConfigurationNode node : List.of(created, CommentedConfigurationNode.root())) {
            node.node("value").set(ScalarStyle.LITERAL);
            node.node("list").set(List.of(ScalarStyle.LITERAL));
            node.node("map").set(Map.of(ScalarStyle.LITERAL, 1));
            assertEquals("""
                value: LITERAL
                list:
                - LITERAL
                map:
                  LITERAL: 1
                """, YamlConfigurationLoader.builder().nodeStyle(NodeStyle.BLOCK).buildAndSaveString(node));
        }
    }

    @Test
    void testCommentsAtEnd() throws ConfigurateException {
        for (final String content : List.of(
            "# Header\n\na: 1 # inline\nb:\n- 1\n\n# The end\n#\n#   of the file\n",
            "a: |+\n  text\n\n# The end\n"
        )) {
            final ConfigurationNode node = YamlConfigurationLoader.builder().buildAndLoadString(content);
            assertEquals(content, YamlConfigurationLoader.builder().nodeStyle(NodeStyle.BLOCK).buildAndSaveString(node));
        }

        final ConfigurationNode nested = YamlConfigurationLoader.builder().buildAndLoadString("a:\n  b: |\n    # text\n  # The end\n");
        assertEquals("# text\n", nested.node("a", "b").raw());
        assertEquals("The end", nested.hint(YamlConfigurationLoader.FOOTER));
    }

    @Test
    void testBlankLinesAreKept() throws ConfigurateException {
        final YamlConfigurationLoader.Builder builder = YamlConfigurationLoader.builder().nodeStyle(NodeStyle.BLOCK);
        for (final String content : List.of(
            """
                # Header

                # in the middle

                port: 1


                # first

                # second
                # third
                server:

                  host: a # inline

                  # above
                  name: b
                list:
                - x: 1

                  y: 2

                # item

                - x: 3
                text: |
                  a

                  b

                last: true
                """,
            "a: |+\n  text\n\nb: 1\n"
        )) {
            assertEquals(content, builder.buildAndSaveString(builder.buildAndLoadString(content)));
        }

        final ConfigurationNode node = builder.buildAndLoadString("a: 1\n\n# comment\n\nb: 2\n\nc: 3\n");
        assertEquals(List.of(0, 1), node.node("b").hint(YamlConfigurationLoader.BLANK_LINES));
        assertEquals("comment", ((CommentedConfigurationNode) node.node("b")).comment());
        ((CommentedConfigurationNode) node.node("b")).comment(null);
        node.node("a").set("text\n\n");
        assertEquals(node, builder.buildAndLoadString(builder.buildAndSaveString(node)));
        assertEquals(-1, builder.emitComments(false).buildAndSaveString(node.node("a").set(1).parent()).indexOf("\n\n"));
    }

    @Test
    void testReplaceValues() throws ConfigurateException {
        final YamlConfigurationLoader loader = YamlConfigurationLoader.builder().build();
        final String content = """
            # Header

            server:   # section
              host: 'a'  # inline
              port: "{{ port }}"

            empty: null
            list: [null, 1, {name: \uD83E\uDD84}]
            text: | # block
              a
              b
            1: number
            '1': string
            """;
        assertEquals("""
            # Header

            server:   # section
              host: "a\\"b\\n"  # inline
              port: 25565

            empty: null
            list: [null, true, {name: "x"}]
            text: "c" # block
            1: 10000000000.0
            '1': string
            """, loader.replaceValues(content, Map.of(
                NodePath.path("server", "host"), "a\"b\n",
                NodePath.path("server", "port"), 25565L,
                NodePath.path("list", 0), true,
                NodePath.path("list", 1, "name"), "x",
                NodePath.path("text"), "c",
                NodePath.path(1), 1.0E10
            )));
        assertEquals("\uFEFFa: \"c\"\r\nb: 2", loader.replaceValues("\uFEFFa: 1\r\nb: 2", Map.of(NodePath.path("a"), "c")));
    }

    @Test
    void testReplaceValuesWithAliases() throws ConfigurateException {
        final YamlConfigurationLoader loader = YamlConfigurationLoader.builder().build();
        final String content = "base: &base\n  x: &x 1\nmerged:\n  <<: *base\n  y: 2\n";

        assertEquals("base: &base\n  x: &x 1\nmerged:\n  <<: *base\n  y: 3\n",
            loader.replaceValues(content, Map.of(NodePath.path("merged", "y"), 3)));
        assertEquals("base: &base\n  x: &x 3\nmerged:\n  <<: *base\n  y: 2\n",
            loader.replaceValues(content, Map.of(NodePath.path("base", "x"), 3, NodePath.path("merged", "x"), 3)));
        assertThrows(ConfigurateException.class, () -> loader.replaceValues(content, Map.of(NodePath.path("base", "x"), 3)));
    }

    @Test
    void testReplaceMissingValues() {
        final YamlConfigurationLoader loader = YamlConfigurationLoader.builder().build();
        for (final NodePath path : List.of(NodePath.path("b"), NodePath.path("map"), NodePath.path("none"), NodePath.path("a", "b"))) {
            assertThrows(ConfigurateException.class, () -> loader.replaceValues("a: 1\nmap: {x: 1}\nnone: null\n", Map.of(path, "x")));
        }
        assertThrows(ConfigurateException.class, () -> loader.replaceValues("a: 1\n", Map.of(NodePath.path("a"), List.of())));
    }

}
