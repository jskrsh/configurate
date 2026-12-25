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

import io.leangen.geantyref.TypeToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.loader.ConfigurationLoader;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

    private static List<String> readLines(final URL source) throws IOException {
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(source.openStream(), StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.toList());
        }
    }

}
