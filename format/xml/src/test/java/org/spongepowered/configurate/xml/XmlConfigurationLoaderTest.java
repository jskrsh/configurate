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
package org.spongepowered.configurate.xml;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.io.Resources;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.AttributedConfigurationNode;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.loader.AtomicFiles;
import org.spongepowered.configurate.loader.ParsingException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Basic sanity checks for the loader.
 */
class XmlConfigurationLoaderTest {

    @Test
    void testSimpleLoading(final @TempDir Path tempDir) throws IOException, ConfigurateException {
        final URL url = this.getClass().getResource("/example.xml");
        final Path saveTest = tempDir.resolve("text1.txt");

        final XmlConfigurationLoader loader = XmlConfigurationLoader.builder()
                .writesExplicitType(false)
                .indent(4)
                .source(() -> new BufferedReader(new InputStreamReader(url.openStream(), UTF_8)))
                .sink(AtomicFiles.atomicWriterFactory(saveTest, UTF_8)).build();

        final AttributedConfigurationNode node = loader.load();

        assertEquals("messages", node.tagName());
        assertEquals("false", node.attribute("secret"));
        assertTrue(node.isList());

        final List<AttributedConfigurationNode> notes = node.childrenList();
        assertEquals(2, notes.size());

        final AttributedConfigurationNode firstNote = notes.get(0);
        assertEquals("501", firstNote.attribute("id"));
        assertTrue(firstNote.isMap());
        assertFalse(firstNote.isList());

        final Map<Object, AttributedConfigurationNode> properties = firstNote.childrenMap();
        assertEquals("Tove", properties.get("to").raw());
        assertEquals("Jani", properties.get("from").raw());
        assertEquals("Don't forget me this weekend!", properties.get("body").raw());
        assertEquals("heading", properties.get("heading").tagName());

        final AttributedConfigurationNode secondNode = notes.get(1);
        assertEquals("502", secondNode.attribute("id"));
        assertFalse(secondNode.isMap());
        assertTrue(secondNode.isList());

        secondNode.childrenList().stream()
            .filter(subNode -> subNode.tagName().equals("heading"))
            .forEach(subNode -> assertEquals("true", subNode.attribute("bold")));

        // roundtrip!
        loader.save(node);
        assertEquals(Resources.readLines(url, UTF_8), Files.readAllLines(saveTest));
    }

    @Test
    void testExplicitTypes(final @TempDir Path tempDir) throws IOException, ConfigurateException {
        final URL url = this.getClass().getResource("/example2.xml");
        final Path saveTest = tempDir.resolve("text2.txt");

        final XmlConfigurationLoader loader = XmlConfigurationLoader.builder()
                .writesExplicitType(true)
                .includesXmlDeclaration(false)
                .indent(4)
                .source(() -> new BufferedReader(new InputStreamReader(url.openStream(), UTF_8)))
                .sink(AtomicFiles.atomicWriterFactory(saveTest, UTF_8)).build();

        final AttributedConfigurationNode node = loader.load();

        final AttributedConfigurationNode list1 = node.node("list1");
        assertTrue(list1.isList());

        final AttributedConfigurationNode list2 = node.node("list2");
        assertTrue(list2.isList());

        final AttributedConfigurationNode map1 = node.node("map1");
        assertTrue(map1.isMap());

        final AttributedConfigurationNode map2 = node.node("map2");
        assertTrue(map2.isMap());

        // roundtrip!
        loader.save(node);
        assertEquals(Resources.readLines(url, UTF_8), Files.readAllLines(saveTest));
    }

    @Test
    void testComments(final @TempDir Path tempDir) throws IOException, ConfigurateException {
        final URL url = this.getClass().getResource("/example3.xml");
        final Path saveTest = tempDir.resolve("text3.txt");

        final XmlConfigurationLoader loader = XmlConfigurationLoader.builder()
                .writesExplicitType(true)
                .includesXmlDeclaration(true)
                .indent(4)
                .source(() -> new BufferedReader(new InputStreamReader(url.openStream(), UTF_8)))
                .sink(AtomicFiles.atomicWriterFactory(saveTest, UTF_8)).build();

        final AttributedConfigurationNode node = loader.createNode(
                loader.defaultOptions().header("test header\ndo multiple lines work\nyes they do!!")
        ).tagName("test");

        node.node("test1").raw("something");
        node.node("test2").raw("I have a comment!").comment("Hi!");

        loader.save(node);
        assertEquals(Resources.readLines(url, UTF_8), Files.readAllLines(saveTest));
    }

    @Test
    void testCommentsRoundtrip(final @TempDir Path tempDir) throws IOException, ConfigurateException {
        final URL original = this.getClass().getResource("/example3.xml");
        final Path destination = tempDir.resolve("test3-roundtrip.xml");

        final XmlConfigurationLoader loader = XmlConfigurationLoader.builder()
                .indent(4)
                .source(() -> new BufferedReader(new InputStreamReader(original.openStream(), UTF_8)))
                .sink(AtomicFiles.atomicWriterFactory(destination, UTF_8))
                .build();

        final AttributedConfigurationNode node = loader.load();
        loader.save(node);

        assertEquals(Resources.readLines(original, UTF_8), Files.readAllLines(destination, UTF_8));
    }

    private static Object reload(final ConfigurationNode node) throws ConfigurateException {
        return XmlConfigurationLoader.builder().buildAndLoadString(XmlConfigurationLoader.builder().buildAndSaveString(node)).raw();
    }

    @Test
    void testTypesAreOnlyGuessedWithoutLoss() throws ConfigurateException {
        final ConfigurationNode node = XmlConfigurationLoader.builder().buildAndLoadString(
            "<r><a>007</a><b>1.10</b><c>+1</c><d>12</d><e>5.0</e><f>1.0E100</f><g>12345678901</g><h>true</h><i>-0</i></r>");
        assertEquals(Map.of("a", "007", "b", "1.10", "c", "+1", "d", 12, "e", 5.0, "f", 1.0E100, "g", 12345678901L, "h", true, "i", "-0"),
            node.raw());
        assertEquals(7, node.node("a").getInt());
        assertEquals(node.raw(), reload(node));
    }

    @Test
    void testEmptyCollectionsAreKept() throws ConfigurateException {
        final AttributedConfigurationNode node = XmlConfigurationLoader.builder().build().createNode();
        node.node("list").raw(Collections.emptyList());
        node.node("map").raw(Collections.emptyMap());
        node.node("string").raw("");
        assertEquals(node.raw(), reload(node));
    }

    @Test
    void testListOrderWithDifferentTags() throws ConfigurateException {
        final ConfigurationNode node = XmlConfigurationLoader.builder().buildAndLoadString("<r><b>1</b><a>2</a><b>3</b></r>");
        assertEquals(List.of(1, 2, 3), node.raw());
    }

    @Test
    void testKeysThatAreNoTagNames() throws ConfigurateException {
        final AttributedConfigurationNode node = XmlConfigurationLoader.builder().build().createNode();
        for (final String key : List.of("1", "2", "with space", "a/b", "minecraft:stone", "a:1", "", "<&>\"", "normal", "über")) {
            node.node(key).raw("value of " + key);
        }
        assertEquals(node.raw(), reload(node));
    }

    @Test
    void testEmptyAndMarkedFiles() throws ConfigurateException {
        assertTrue(XmlConfigurationLoader.builder().buildAndLoadString("").isNull());
        assertTrue(XmlConfigurationLoader.builder().buildAndLoadString(" \n").isNull());
        assertEquals(1, XmlConfigurationLoader.builder().buildAndLoadString("\uFEFF<?xml version=\"1.0\"?><r><a>1</a></r>").node("a").raw());
        assertThrows(ParsingException.class, () -> XmlConfigurationLoader.builder().buildAndLoadString("<r>"));
    }

    @Test
    void testCommentsAtEnd() throws ConfigurateException {
        final ConfigurationNode node = XmlConfigurationLoader.builder()
            .buildAndLoadString("<r><a><b>1</b><!-- nested --></a><!-- The end --></r>");
        final ConfigurationNode loaded = XmlConfigurationLoader.builder()
            .buildAndLoadString(XmlConfigurationLoader.builder().buildAndSaveString(node));
        assertEquals("The end", loaded.hint(XmlConfigurationLoader.FOOTER));
        assertEquals("nested", loaded.node("a").hint(XmlConfigurationLoader.FOOTER));
        assertEquals(node.raw(), loaded.raw());
    }

    @Test
    void testCommentsAfterRoot() throws ConfigurateException {
        final ConfigurationNode node = XmlConfigurationLoader.builder()
            .buildAndLoadString("<!-- Header --><r><a>1</a><!-- inside --></r><!-- after --><!-- last -->");
        assertEquals("Header", node.options().header());
        assertEquals("inside\nafter\nlast", node.hint(XmlConfigurationLoader.FOOTER));

        final ConfigurationNode loaded = XmlConfigurationLoader.builder()
            .buildAndLoadString(XmlConfigurationLoader.builder().buildAndSaveString(node));
        assertEquals("inside\nafter\nlast", loaded.hint(XmlConfigurationLoader.FOOTER));
        assertEquals(node.raw(), loaded.raw());
    }

    @Test
    void testBinaryFromOtherFormats() throws ConfigurateException {
        final AttributedConfigurationNode node = XmlConfigurationLoader.builder().build().createNode();
        node.node("data").set("AQID");
        final ConfigurationNode binary = BasicConfigurationNode.root();
        binary.node("data").raw(new byte[] {1, 2, 3});
        assertEquals(node.raw(), reload(binary));
    }

}
