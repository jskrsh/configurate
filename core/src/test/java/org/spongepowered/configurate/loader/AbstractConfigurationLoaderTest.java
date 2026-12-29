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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationOptions;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.StringReader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.stream.Stream;

class AbstractConfigurationLoaderTest {

    @Test
    void testLoadNonexistentPath(final @TempDir Path tempDir) throws ConfigurateException {
        final Path tempPath = tempDir.resolve("text5.txt").getRoot().resolve("does-not-exist-dont-edit-testdir");
        final TestConfigurationLoader loader = TestConfigurationLoader.builder().path(tempPath).build();
        loader.load();
    }

    @Test
    void testLoadNonexistentFile(final @TempDir Path tempDir) throws ConfigurateException {
        final File tempFile = new File(tempDir.resolve("text5.txt").getRoot().toFile(), "does-not-exist-dont-edit-testdir");
        final TestConfigurationLoader loader = TestConfigurationLoader.builder().file(tempFile).build();
        loader.load();
    }

    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "windows FS has transient permissions issues")
    void testSaveFollowsSymbolicLinks(final @TempDir Path tempDir) throws IOException {
        final Path actualFile = tempDir.resolve(Paths.get("first", "second", "third.json"));
        Files.createDirectories(actualFile.getParent());
        final Path layerOne = tempDir.resolve("general.json");
        final Path layerTwo = tempDir.resolve("general2.json");

        Files.createFile(actualFile);
        Files.createSymbolicLink(layerOne, actualFile);
        Files.createSymbolicLink(layerTwo, layerOne);

        try (BufferedWriter writer = AtomicFiles.atomicBufferedWriter(layerTwo, StandardCharsets.UTF_8)) {
            writer.write("I should follow symlinks!\n");
        }

        // We expect links are preserved, and the underlying file is written to
        assertTrue(Files.isSymbolicLink(layerTwo));
        assertTrue(Files.isSymbolicLink(layerOne));
        assertEquals(layerOne, Files.readSymbolicLink(layerTwo));
        assertEquals(actualFile, Files.readSymbolicLink(layerOne));
        assertEquals("I should follow symlinks!\n", readToString(layerTwo));
    }

    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "Symlink permissions on windows are inconsistent")
    void testSaveFollowsRelativeSymbolicLinks(final @TempDir Path tempDir) throws IOException {
        final Path actualFile = Files.createDirectories(tempDir.resolve("shared")).resolve("config.json");
        final Path link = Files.createDirectories(tempDir.resolve("server")).resolve("config.json");
        final Path target = Paths.get("..", "shared", "config.json");
        Files.createFile(actualFile);
        Files.createSymbolicLink(link, target);

        try (BufferedWriter writer = AtomicFiles.atomicBufferedWriter(link, StandardCharsets.UTF_8)) {
            writer.write("relative\n");
        }

        assertEquals(target, Files.readSymbolicLink(link));
        assertEquals("relative\n", readToString(actualFile));
    }

    @Test
    @DisabledOnOs(value = OS.WINDOWS, disabledReason = "Symlink permissions on windows are inconsistent")
    void testWriteFileInSymlinkedDirectory(final @TempDir Path tempDir) throws IOException {
        final Path realDirectory = tempDir.resolve("real");
        Files.createDirectories(realDirectory);
        final Path linked = tempDir.resolve("link");
        Files.createSymbolicLink(linked, realDirectory);

        final Path configFile = linked.resolve("config.yaml");

        final String contents = "helo friends\n";
        try (BufferedWriter writer = AtomicFiles.atomicBufferedWriter(configFile, StandardCharsets.UTF_8)) {
            writer.write(contents);
        }

        assertEquals(contents, readToString(configFile));
        assertEquals(contents, readToString(realDirectory.resolve("config.yaml")));
    }

    private static String readToString(final Path file) throws IOException {
        final StringBuilder builder = new StringBuilder();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            final char[] buffer = new char[4096];
            int read;
            while ((read = reader.read(buffer)) != -1) {
                builder.append(buffer, 0, read);
            }
        }
        return builder.toString();
    }

    @Test
    void testLoadFromString() throws ConfigurateException {
        final ConfigurationNode expected = TestConfigurationLoader.builder().buildAndLoadString("hi there!");

        assertEquals("hi there!", expected.getString());
    }

    @Test
    void testSaveToString() throws ConfigurateException {
        final String expected = TestConfigurationLoader.builder().buildAndSaveString(BasicConfigurationNode.root().raw("i'm a shortcut!"));

        assertEquals("i'm a shortcut!", expected);
    }

    @Test
    void testFailedSaveKeepsExistingFile(final @TempDir Path tempDir) throws IOException {
        final Path file = tempDir.resolve("existing.txt");
        Files.writeString(file, "important");
        final TestConfigurationLoader loader = new TestConfigurationLoader(TestConfigurationLoader.builder().path(file)) {
            @Override
            protected void saveInternal(final ConfigurationNode node, final Writer writer) throws ConfigurateException {
                super.saveInternal(node, writer);
                throw new ConfigurateException("failed after writing");
            }
        };

        assertThrows(ConfigurateException.class, () -> loader.save(BasicConfigurationNode.root().raw("incomplete")));
        assertEquals("important", Files.readString(file));
        try (Stream<Path> files = Files.list(tempDir)) {
            assertEquals(1, files.count());
        }
    }

    @Test
    void testByteOrderMarkIsSkipped() throws ConfigurateException {
        final ConfigurationNode node = TestConfigurationLoader.builder().buildAndLoadString("\uFEFF# header\n\ncontent");
        assertEquals("header", node.options().header());
        assertEquals("content", node.getString());
    }

    @Test
    void testPresetHeaderReplacesExistingOne() throws ConfigurateException {
        final TestConfigurationLoader.Builder builder = TestConfigurationLoader.builder()
            .headerMode(HeaderMode.PRESET)
            .defaultOptions((ConfigurationOptions o) -> o.header("preset"));
        final ConfigurationNode node = builder.buildAndLoadString("# old\n\ncontent");
        assertEquals("preset", node.options().header());
        assertEquals("content", node.getString());
    }

    @Test
    void testErrorLineIncludesHeader() {
        final TestConfigurationLoader loader = new TestConfigurationLoader(TestConfigurationLoader.builder()
            .source(() -> new BufferedReader(new StringReader("# one\n# two\n\ncontent")))) {
            @Override
            protected void loadInternal(final BasicConfigurationNode node, final BufferedReader reader) throws ParsingException {
                throw new ParsingException(node, 1, 2, "content", "invalid");
            }
        };

        final ParsingException thrown = assertThrows(ParsingException.class, loader::load);
        assertEquals(4, thrown.line());
        assertEquals(2, thrown.column());
        assertEquals("invalid", thrown.rawMessage());
    }

    @Test
    void testLongCommentThatIsNoHeader() throws ConfigurateException {
        final String document = "# a very long comment\n".repeat(2000) + "key: value";
        assertEquals(document, TestConfigurationLoader.builder().buildAndLoadString(document).getString());
    }

}
