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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertIterableEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.loader.ParsingException;
import org.spongepowered.configurate.objectmapping.ConfigSerializable;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

/**
 * Basic sanity checks for the loader.
 */
class TomlConfigurationLoaderTest {

    @Test
    void testSimpleLoading() throws ConfigurateException {
        final CommentedConfigurationNode node = TomlConfigurationLoader.builder()
                .url(this.requireResource("example.toml"))
                .build()
                .load();

        assertEquals("Example configuration", node.options().header());
        assertEquals("unicorn", node.node("title").raw());
        assertEquals(8080, node.node("port").getInt());
        assertEquals(0.5d, node.node("ratio").raw());
        assertEquals(OffsetDateTime.parse("1979-05-27T07:32:00Z"), node.node("created").raw());
        assertEquals(List.of("a", "b"), node.node("tags").getList(String.class));
        assertEquals("localhost", node.node("server", "host").raw());
        assertEquals("nail", node.node("product", 1, "name").raw());
        assertTrue(node.node("empty").isMap());
    }

    @Test
    void testLoadComments() throws ConfigurateException {
        final CommentedConfigurationNode node = TomlConfigurationLoader.builder()
                .url(this.requireResource("example.toml"))
                .build()
                .load();

        assertNull(node.node("title").comment());
        assertEquals("The port to listen on\nMust be unused\nnot 80", node.node("port").comment());
        assertEquals("between 0 and 1", node.node("ratio").comment());
        assertEquals(true, node.node("ratio").hint(TomlConfigurationLoader.INLINE_COMMENT));
        assertEquals("http", node.node("ports", 0).comment());
        assertEquals("https", node.node("ports", 1).comment());
        assertEquals("Server settings", node.node("server").comment());
        assertEquals("First product", node.node("product", 0).comment());
    }

    @Test
    void testRoundTrip(final @TempDir Path tempDir) throws IOException {
        final URL url = this.requireResource("example.toml");
        final Path saveTo = tempDir.resolve("roundtrip.toml");
        final TomlConfigurationLoader loader = TomlConfigurationLoader.builder()
                .path(saveTo)
                .url(url)
                .build();

        loader.save(loader.load());
        assertIterableEquals(readLines(url), Files.readAllLines(saveTo, StandardCharsets.UTF_8));
    }

    @Test
    void testWriteIndented(final @TempDir Path tempDir) throws IOException {
        final Path saveTo = tempDir.resolve("indented.toml");
        final TomlConfigurationLoader loader = TomlConfigurationLoader.builder()
                .path(saveTo)
                .indent(2)
                .build();

        final CommentedConfigurationNode node = loader.createNode();
        node.node("server", "tls", "enabled").set(true);
        node.node("server", "host").set("localhost").comment("where to listen");
        node.node("dotted.key").set(1);
        node.node("unset").comment("has no value");

        loader.save(node);
        assertIterableEquals(readLines(this.requireResource("indented.toml")), Files.readAllLines(saveTo, StandardCharsets.UTF_8));
    }

    @Test
    void testOnlyLastCommentLineInline() throws ConfigurateException {
        final CommentedConfigurationNode node = CommentedConfigurationNode.root();
        node.node("key").set("value")
                .comment("first\nsecond")
                .hint(TomlConfigurationLoader.INLINE_COMMENT, true);

        final String output = TomlConfigurationLoader.builder().buildAndSaveString(node);
        assertEquals(List.of("# first", "key = \"value\"  # second"), output.lines().toList());
    }

    @Test
    void testCommentsNotEmitted() throws ConfigurateException {
        final CommentedConfigurationNode node = CommentedConfigurationNode.root();
        node.node("key").set("value").comment("hidden");

        final String output = TomlConfigurationLoader.builder().emitComments(false).buildAndSaveString(node);
        assertEquals(List.of("key = \"value\""), output.lines().toList());
    }

    @ConfigSerializable
    record Schedule(LocalDate day, LocalTime time) {}

    @Test
    void testDateTimesInObjectMapper() throws ConfigurateException {
        final ConfigurationNode loaded = TomlConfigurationLoader.builder().buildAndLoadString("""
                day = 1979-05-27
                time = "07:32:00"
                """);
        final Schedule expected = new Schedule(LocalDate.of(1979, 5, 27), LocalTime.of(7, 32));
        assertEquals(expected, loaded.get(Schedule.class));

        loaded.set(Schedule.class, expected);
        assertEquals(LocalTime.of(7, 32), loaded.node("time").raw());
    }

    @Test
    void testParseErrorHasPosition() {
        final ParsingException ex = assertThrows(ParsingException.class, () ->
                TomlConfigurationLoader.builder().buildAndLoadString("a = 1\nb = = 2\n"));
        assertEquals(2, ex.line());
        assertEquals(5, ex.column());
    }

    @Test
    void testUnsupportedValueHasPath() {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        node.node("section", "value").raw(BigInteger.ONE);

        final ConfigurateException ex = assertThrows(ConfigurateException.class, () ->
                TomlConfigurationLoader.builder().buildAndSaveString(node));
        assertEquals(NodePath.path("section", "value"), ex.path());
    }

    @Test
    void testRootMustBeMap() {
        final BasicConfigurationNode node = BasicConfigurationNode.root().raw("scalar");
        assertThrows(ConfigurateException.class, () -> TomlConfigurationLoader.builder().buildAndSaveString(node));
    }

    private URL requireResource(final String path) {
        final @Nullable URL resource = this.getClass().getResource('/' + path);
        assertNotNull(resource, () -> "Resource " + path + " was not present when expected to be!");
        return resource;
    }

    private static List<String> readLines(final URL source) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(source.openStream(), StandardCharsets.UTF_8))) {
            return reader.lines().toList();
        }
    }

    @Test
    void testCommentWithControlCharacters() throws ConfigurateException {
        final CommentedConfigurationNode node = TomlConfigurationLoader.builder().build().createNode();
        node.node("a").raw(1L).comment("first\r\nsecond\rthird\u0007");
        final String saved = TomlConfigurationLoader.builder().buildAndSaveString(node);
        final ConfigurationNode loaded = TomlConfigurationLoader.builder().buildAndLoadString(saved).node("a");
        assertEquals("first\nsecond\nthird", ((CommentedConfigurationNode) loaded).comment());
    }

    @Test
    void testValuesFromOtherFormats() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        node.node("float").raw(0.1f);
        node.node("character").raw('c');
        final ConfigurationNode loaded = TomlConfigurationLoader.builder()
            .buildAndLoadString(TomlConfigurationLoader.builder().buildAndSaveString(node));
        assertEquals(0.1, loaded.node("float").raw());
        assertEquals("c", loaded.node("character").raw());
    }

    @Test
    void testCommentsAtEnd() throws ConfigurateException {
        final ConfigurationNode node = TomlConfigurationLoader.builder()
            .buildAndLoadString("a = 1\n\n[b]\nc = \"\"\"\n# text\n\"\"\"\n\n# The end\n\n#   of the file\n");
        assertEquals("The end\n  of the file", node.hint(TomlConfigurationLoader.FOOTER));
        assertEquals("# text\n", node.node("b", "c").raw());

        final List<String> saved = TomlConfigurationLoader.builder().buildAndSaveString(node).lines().toList();
        assertEquals(List.of("", "# The end", "#   of the file"), saved.subList(saved.size() - 3, saved.size()));
        assertEquals(-1, TomlConfigurationLoader.builder().emitComments(false).buildAndSaveString(node).indexOf("The end"));
    }

    @Test
    void testStringAtEndIsNoComment() throws ConfigurateException {
        final ConfigurationNode node = TomlConfigurationLoader.builder()
            .buildAndLoadString("a = \"\"\"\nb\n# c\"\"\"\n# The ''' end\n");
        assertEquals("b\n# c", node.node("a").raw());
        assertEquals("The ''' end", node.hint(TomlConfigurationLoader.FOOTER));
    }

    @Test
    void testReplaceValues() throws ConfigurateException {
        final TomlConfigurationLoader loader = TomlConfigurationLoader.builder().build();
        final String content = """
            # Header

            title  =  'a' # inline
            hex = 0xFF
            point = { x = 1, y = 2 }

              [server]
              "quoted.key" = "v"


            [[users]]
            name = "a"
            [[users]]
            name = "b" # second
            roles = ["x", "y"]
            """;
        assertEquals("""
            # Header

            title  =  "c\\"\\n" # inline
            hex = 0xFF
            point = { x = 10000000000.0, y = 2 }

              [server]
              "quoted.key" = 5


            [[users]]
            name = "a"
            [[users]]
            name = "d" # second
            roles = ["x", true]
            """, loader.replaceValues(content, Map.of(
                NodePath.path("title"), "c\"\n",
                NodePath.path("point", "x"), 1.0E10,
                NodePath.path("server", "quoted.key"), 5,
                NodePath.path("users", 1, "name"), "d",
                NodePath.path("users", 1, "roles", 1), true
            )));
        assertThrows(ConfigurateException.class, () -> loader.replaceValues(content, Map.of(NodePath.path("missing"), "x")));
    }

}
