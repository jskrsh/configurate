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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.NodePath;
import org.spongepowered.configurate.loader.ParsingException;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;

class PropertiesConfigurationLoaderTest {

    private static CommentedConfigurationNode load(final String content) throws ConfigurateException {
        return (CommentedConfigurationNode) PropertiesConfigurationLoader.builder().buildAndLoadString(content);
    }

    private static String save(final ConfigurationNode node) throws ConfigurateException {
        return PropertiesConfigurationLoader.builder().buildAndSaveString(node).replace("\r\n", "\n");
    }

    @Test
    void testLoad() throws ConfigurateException {
        final CommentedConfigurationNode node = load("""
            motd = A \\u00e9 server \\
                with signs
            key\\ with\\:colon:value
              indented value
            path=C:\\\\dir\\\\
            query.port=25565
            empty
            """);

        assertEquals(Map.of(
            "motd", "A é server with signs",
            "key with:colon", "value",
            "indented", "value",
            "path", "C:\\dir\\",
            "query.port", "25565",
            "empty", ""
        ), node.raw());
        assertEquals(25565, node.node("query.port").getInt());
    }

    @Test
    void testRoundTrip() throws ConfigurateException {
        final String content = """
            # Header

            # The name
            # of the server
            motd=Hello: world! é = #1

            pvp=true
            empty=

            # Port
            #
            # for queries
            query.port=25565
            """;
        final CommentedConfigurationNode node = load(content);

        assertEquals("Header", node.options().header());
        assertEquals("The name\nof the server", node.node("motd").comment());
        assertEquals(content, save(node));
    }

    @Test
    void testCommentsAreKept() throws ConfigurateException {
        assertEquals("# first\n# second\na=1\n", save(load("#first\n! second\n\na = 1\n")));
        assertEquals("a=1\n", PropertiesConfigurationLoader.builder().emitComments(false)
            .buildAndSaveString(load("# first\na=1\n")).replace("\r\n", "\n"));
    }

    @Test
    void testSpecialCharacters() throws IOException {
        final List<String> texts = List.of(
            " a b ", "#a", "!a", "a=b:c", "\\", "a\\", "\\u0041", "tab\t", "a\r\nb", "\f", "\u0000", "é \uD83E\uDD84", ""
        );
        for (final String text : texts) {
            for (final boolean escape : new boolean[] {true, false}) {
                final CommentedConfigurationNode node = CommentedConfigurationNode.root();
                node.node(text).raw(text);
                final String saved = PropertiesConfigurationLoader.builder().escapeUnicode(escape).buildAndSaveString(node);

                assertEquals(node.raw(), load(saved).raw());
                final Properties properties = new Properties();
                properties.load(new StringReader(saved));
                assertEquals(node.raw(), properties);
                assertTrue(!escape || saved.chars().allMatch(character -> character < 127));
            }
        }
    }

    @Test
    void testKeySeparator() throws ConfigurateException {
        final String content = "query.port=1\nquery.enabled=true\nname=a\n";
        final ConfigurationNode node = PropertiesConfigurationLoader.builder().keySeparator(".").buildAndLoadString(content);

        assertEquals(Map.of("query", Map.of("port", "1", "enabled", "true"), "name", "a"), node.raw());
        assertEquals(content, PropertiesConfigurationLoader.builder().keySeparator(".").buildAndSaveString(node).replace("\r\n", "\n"));
        assertThrows(ConfigurateException.class, () -> save(node));

        for (final String conflict : List.of("a=1\na.b=2\n", "a.b=2\na=1\n")) {
            final ParsingException thrown = assertThrows(ParsingException.class,
                () -> PropertiesConfigurationLoader.builder().keySeparator(".").buildAndLoadString(conflict));
            assertEquals(2, thrown.line());
        }
    }

    @Test
    void testUnsupportedValues() throws ConfigurateException {
        final CommentedConfigurationNode list = CommentedConfigurationNode.root();
        list.node("a").set(List.of(1, 2));
        assertThrows(ConfigurateException.class, () -> save(list));
        assertThrows(ConfigurateException.class, () -> save(CommentedConfigurationNode.root().set("a")));
        assertEquals("", save(CommentedConfigurationNode.root()));
    }

    @Test
    void testInvalidEscapeHasPosition() {
        final ParsingException thrown = assertThrows(ParsingException.class, () -> load("# Header\n\na=1\nb=\\u00zz\n"));
        assertEquals(4, thrown.line());
    }

    @Test
    void testValuesAreStoredAsStrings() throws ConfigurateException {
        final CommentedConfigurationNode node = PropertiesConfigurationLoader.builder().build().createNode();
        node.node("port").set(25565);
        node.node("pvp").set(true);

        assertEquals(Map.of("port", "25565", "pvp", "true"), node.raw());
        assertEquals("port=25565\npvp=true\n", save(node));
    }

    @Test
    void testCommentsAtEnd() throws ConfigurateException {
        for (final String content : List.of("a=1\n\n# The end\n#\n#   of the file\n", "\n# only a comment\n")) {
            assertEquals(content, save(load(content)));
        }
    }

    @Test
    void testReplaceValues() throws ConfigurateException {
        final PropertiesConfigurationLoader loader = PropertiesConfigurationLoader.builder().build();
        final String content = "# port=1\r\n\r\n  query.port = 1\r\nmotd: a \\\r\n  b\r\nkey\\ with\\:colon value\nempty\nlast=\\\\";

        assertEquals(
            "# port=1\r\n\r\n  query.port = 25565\r\nmotd: \\ c\\n\r\nkey\\ with\\:colon true\nempty=x\nlast=\\\\",
            loader.replaceValues(content, Map.of(
                NodePath.path("query.port"), 25565,
                NodePath.path("motd"), " c\n",
                NodePath.path("key with:colon"), true,
                NodePath.path("empty"), "x"
            )));
        assertEquals("a.b=2\n", PropertiesConfigurationLoader.builder().keySeparator(".").build()
            .replaceValues("a.b=1\n", Map.of(NodePath.path("a", "b"), "2")));
        assertThrows(ConfigurateException.class, () -> loader.replaceValues(content, Map.of(NodePath.path("port"), "x")));
        assertThrows(ConfigurateException.class, () -> loader.replaceValues("a=1\na=2\n", Map.of(NodePath.path("a"), "x")));
    }

    @Test
    void testFilesThatAreNotUtf8(final @TempDir Path tempDir) throws IOException {
        final Path file = tempDir.resolve("test.properties");
        Files.writeString(file, "motd=\u00a7aHello\n", StandardCharsets.ISO_8859_1);
        final PropertiesConfigurationLoader loader = PropertiesConfigurationLoader.builder().path(file).build();

        final CommentedConfigurationNode node = loader.load();
        assertEquals("\u00a7aHello", node.node("motd").raw());

        loader.save(node);
        assertEquals("\u00a7aHello", loader.load().node("motd").raw());
        assertEquals("motd=\u00a7aHello", Files.readString(file).strip());
    }

}
