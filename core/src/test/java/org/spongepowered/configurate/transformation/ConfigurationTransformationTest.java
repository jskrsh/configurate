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
package org.spongepowered.configurate.transformation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.spongepowered.configurate.NodePath.path;

import org.junit.jupiter.api.Test;
import org.spongepowered.configurate.BasicConfigurationNode;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.NodePath;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

class ConfigurationTransformationTest {

    private static Object[] arr(final Object... path) {
        return path;
    }

    @Test
    void testComparator() throws ConfigurateException {
        this.doTestComparator(BasicConfigurationNode.root());
    }

    private void doTestComparator(final ConfigurationNode node) throws ConfigurateException {
        final List<NodePath> unsortedKeys = Arrays.asList(
                path("a", "c", "c"),
                path("a", "b"),
                path("a", "b", "c"),
                path("a", "b", "d"),
                path("a", "b", "c", "d"),
                path("a", "c"),
                path("a", "b", "b")
                                                         );
        final List<NodePath> autoSortedKeys = new ArrayList<>();
        final List<NodePath> expectedSortedKeys = Arrays.asList(
                path("a", "b", "b"),
                path("a", "b", "c", "d"),
                path("a", "b", "c"),
                path("a", "b", "d"),
                path("a", "b"),
                path("a", "c", "c"),
                path("a", "c")
        );

        final TransformAction action = (inputPath, valueAtPath) -> {
            autoSortedKeys.add(inputPath.copy());
            return null;
        };

        final ConfigurationTransformation.Builder build = ConfigurationTransformation.builder();
        for (final NodePath path : unsortedKeys) {
            build.addAction(path, action);
        }
        for (final NodePath path : unsortedKeys) {
            final ConfigurationNode child = node.node(path);
            if (child.virtual()) {
                child.raw("meaningless test value");
            }
        }
        build.build().apply(node);
        assertEquals(expectedSortedKeys, autoSortedKeys);
    }

    @Test
    void testWildcardMatching() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        final List<NodePath> wildcardMatch = Arrays.asList(
                path("a", ConfigurationTransformation.WILDCARD_OBJECT, "c"),
                path("a", ConfigurationTransformation.WILDCARD_OBJECT, "d"),
                path("a", "c", "c"),
                path("b", ConfigurationTransformation.WILDCARD_OBJECT, "d", ConfigurationTransformation.WILDCARD_OBJECT,
                        "f")
        );
        final List<NodePath> populatedResults = new ArrayList<>();
        final List<NodePath> expectedResult = Arrays.asList(
                path("a", "c", "c"),
                path("a", "c", "c"),
                path("a", "d", "c"),
                path("a", "b", "c"),
                path("a", "c", "d"),
                path("a", "d", "d"),
                path("b", "c", "d", "e", "f"),
                path("b", "c", "d", "f", "f"),
                path("b", "d", "d", "e", "f"),
                path("b", "d", "d", "f", "f")
        );

        final TransformAction action = (path, valueAthPath) -> {
            populatedResults.add(path.copy());
            return null;
        };
        final ConfigurationTransformation.Builder build = ConfigurationTransformation.builder();
        for (final NodePath path : wildcardMatch) {
            build.addAction(path, action);
        }
        for (final NodePath path : expectedResult) {
            node.node(path).raw("lame");
        }
        build.build().apply(node);
        assertEquals(expectedResult, populatedResults);
    }

    @Test
    void testMoveNode() throws ConfigurateException {

        final BasicConfigurationNode node = BasicConfigurationNode.root();
        final Object nodeValue = new Object();
        node.node("old", "path").raw(nodeValue);
        ConfigurationTransformation.builder()
                .addAction(path("old", "path"),
                    (inputPath, valueAtPath) -> arr("new", "path"))
                .build().apply(node);
        assertTrue(node.node("old", "path").virtual());
        assertEquals(nodeValue, node.node("new", "path").raw());
    }

    @Test
    void testChainedTransformations() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        node.node("a").raw("something?");
        final List<String> actualOutput = new ArrayList<>();
        final List<String> expectedOutput = Arrays.asList("one", "two");
        this.transformChained(actualOutput, node);
        assertEquals(expectedOutput, actualOutput);
    }

    private void transformChained(final List<String> actualOutput, final ConfigurationNode node)
            throws ConfigurateException {
        ConfigurationTransformation.chain(ConfigurationTransformation.builder().addAction(path("a"), (inputPath, valueAtPath) -> {
            actualOutput.add("one");
            return null;
        }).build(), ConfigurationTransformation.builder().addAction(path("a"), (inputPath, valueAtPath) -> {
            actualOutput.add("two");
            return null;
        }).build()).apply(node);
    }

    @Test
    void testMoveToBase() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        node.node("sub", "key").raw("value");
        node.node("at-parent").raw("until-change");
        this.transformMoveToBase(node);
        assertEquals("value", node.node("key").raw());
        assertNull(node.node("at-parent").raw());
    }

    private void transformMoveToBase(final ConfigurationNode node) throws ConfigurateException {
        ConfigurationTransformation.builder()
                .addAction(path("sub"), (inputPath, valueAtPath) -> {
                    return new Object[0];
                }).build().apply(node);
    }

    @Test
    void testMoveStrategy() throws ConfigurateException {
        final ConfigurationTransformation.Builder build = ConfigurationTransformation.builder()
                .addAction(path("one"), (inputPath, valueAtPath) -> arr("two"));
        final BasicConfigurationNode overwritten = this.createMoveNode();
        final BasicConfigurationNode merged = this.createMoveNode();
        build.moveStrategy(MoveStrategy.OVERWRITE).build().apply(overwritten);
        build.moveStrategy(MoveStrategy.MERGE).build().apply(merged);

        assertEquals("always", overwritten.node("two", "fun").raw());
        assertEquals("always", merged.node("two", "fun").raw());
        assertNull(overwritten.node("two", "evil").raw());
        assertEquals("always", merged.node("two", "evil").raw());
    }

    private BasicConfigurationNode createMoveNode() {
        final BasicConfigurationNode ret = BasicConfigurationNode.root();
        ret.node("one", "fun").raw("always");
        ret.node("two", "evil").raw("always");
        return ret;
    }

    @Test
    void testCorrectNodePassed() throws ConfigurateException {
        final BasicConfigurationNode node = BasicConfigurationNode.root();
        final BasicConfigurationNode child = node.node("childNode").raw("something");
        ConfigurationTransformation.builder()
                .addAction(path("childNode"), (inputPath, valueAtPath) -> {
                    assertEquals(child, valueAtPath);
                    return null;
                }).build().apply(node);
    }

    @Test
    void testVersionedTransformation() throws ConfigurateException {
        final BasicConfigurationNode target = BasicConfigurationNode.root();
        target.node("dummy").raw("whatever");
        final List<Integer> updatedVersions = new ArrayList<>();
        this.buildVersionedTransformation(updatedVersions).apply(target);
        assertEquals(2, target.node("version").getInt());
        assertEquals(Arrays.asList(0, 1, 2), updatedVersions);
    }

    private ConfigurationTransformation buildVersionedTransformation(final List<Integer> updatedVersions) {
        return ConfigurationTransformation.versionedBuilder()
                .addVersion(0, ConfigurationTransformation.builder()
                        .addAction(path("dummy"), (inputPath, valueAtPath) -> {
                            updatedVersions.add(0);
                            return null;
                        }).build())
                .addVersion(2, ConfigurationTransformation.builder()
                        .addAction(path("dummy"), (inputPath, valueAtPath) -> {
                            updatedVersions.add(2);
                            return null;
                        }).build())
                .addVersion(1, ConfigurationTransformation.builder()
                        .addAction(path("dummy"), (inputPath, valueAtPath) -> {
                            updatedVersions.add(1);
                            return null;
                        }).build())
                .build();

    }

    @Test
    void testVersionedTransformationMoveChildToRoot() throws ConfigurateException {
        final BasicConfigurationNode original = BasicConfigurationNode.root(b -> {
            b.node("test").act(t -> {
                t.node("calico").raw("purr");
                t.node("sphynx").raw("meow");
                t.node("russian-blue").raw("mrow");
            });
        });
        final BasicConfigurationNode transformed = BasicConfigurationNode.root(b -> {
            b.node("calico").raw("purr");
            b.node("sphynx").raw("meow");
            b.node("russian-blue").raw("mrow");
            b.node("version").raw(1);
        });
        final ConfigurationTransformation.Versioned xform =
                ConfigurationTransformation.versionedBuilder()
                .makeVersion(1, version -> {
                    version.addAction(path("test"), (path, value) -> new Object[0]);
                    version.moveStrategy(MoveStrategy.MERGE);
                })
                .build();
        xform.apply(original);

        assertEquals(transformed, original);
    }

    private static TransformAction throwing(final String message) {
        return (path, value) -> {
            throw new ConfigurateException(message);
        };
    }

    private void assertConfigurateEx(final ConfigurationNode root, final ConfigurationTransformation transformation, final int suppressedAmount) {
        final ConfigurateException ex = assertThrows(ConfigurateException.class, () -> transformation.apply(root));
        assertEquals(ex.rawMessage(), "test exception");

        final Throwable[] suppressedArr = ex.getSuppressed();
        assertEquals(suppressedArr.length, suppressedAmount);

        for (final Throwable throwable : suppressedArr) {
            assertEquals(throwable.getClass(), ConfigurateException.class);
            final ConfigurateException suppressedEx = (ConfigurateException) throwable;
            assertEquals(suppressedEx.rawMessage(), "test suppressed exception");
        }
    }

    @Test
    void testSingleTransformationThrowsConfigurateException() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root(b -> {
            b.node("test-key").raw("test-value");
            b.node("zzz").raw("zzz");
            b.node("zzzz").raw("zzzz");
        });

        final ConfigurationTransformation transformation = ConfigurationTransformation.builder()
                .addAction(path("test-key"), throwing("test exception"))
                .addAction(path("zzz"), throwing("test suppressed exception"))
                .addAction(path("zzzz"), throwing("test suppressed exception"))
                .build();

        this.assertConfigurateEx(root, transformation, 2);
    }

    private ConfigurationTransformation createWildcardTransformation() {
        return ConfigurationTransformation.builder()
                .addAction(path("test", ConfigurationTransformation.WILDCARD_OBJECT), (path, value) -> {
                    if (value.getString().equals("value1")) {
                        throw new ConfigurateException("test exception");
                    } else {
                        throw new ConfigurateException("test suppressed exception");
                    }
                })
                .build();
    }

    @Test
    void testSingleTransformationWildcardMapThrowsConfigurateException() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root(b -> {
            b.node("test").act(t -> {
                t.node("child1").raw("value1");
                t.node("child2").raw("value2");
                t.node("child3").raw("value3");
            });
        });

        final ConfigurationTransformation transformation = this.createWildcardTransformation();

        this.assertConfigurateEx(root, transformation, 2);
    }

    @Test
    void testSingleTransformationWildcardListThrowsConfigurateException() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root(b -> {
            b.node("test").setList(String.class, Arrays.asList("value1", "value2", "value3"));
        });

        final ConfigurationTransformation transformation = this.createWildcardTransformation();

        this.assertConfigurateEx(root, transformation, 2);
    }

    @Test
    void testVersionedTransformationThrowsConfigurateException() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root(b -> {
            b.node("test").raw("test value");
            b.node("zzz").raw("zzz");
            b.node("zzzz").raw("zzzz");
        });

        final ConfigurationTransformation.Versioned transformation = ConfigurationTransformation.versionedBuilder()
            .makeVersion(0, (version) -> {
                version.addAction(path("test"), (path, value) -> null);
            })
            .makeVersion(1, (version) -> {
                version.addAction(path("test"), throwing("test exception"));
                version.addAction(path("zzz"), throwing("test suppressed exception"));
                version.addAction(path("zzzz"), throwing("test suppressed exception"));
            })
            .build();

        this.assertConfigurateEx(root, transformation, 2);
    }

    @Test
    void testChainedTransformationThrowsConfigurateException() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root(b -> {
            b.node("test").raw("test");
            b.node("zzz").raw("zzz");
            b.node("zzzz").raw("zzzz");
        });

        final ConfigurationTransformation transformation = ConfigurationTransformation.chain(
            ConfigurationTransformation.builder()
                    .addAction(path("test"), throwing("test exception"))
                    .build(),
            ConfigurationTransformation.builder()
                    .addAction(path("zzz"), throwing("test suppressed exception"))
                    .build(),
            ConfigurationTransformation.builder()
                    .addAction(path("zzzz"), throwing("test suppressed exception"))
                    .build()
        );

        this.assertConfigurateEx(root, transformation, 2);
    }

    @Test
    @SuppressWarnings("PMD.ControlFlowInTest")
    void testRemoveListElementsByWildcard() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root();
        root.node("list").set(Arrays.asList(1, 2, 3, 4, 6, 7));
        ConfigurationTransformation.builder()
            .addAction(path("list", ConfigurationTransformation.WILDCARD_OBJECT), (path, value) -> {
                value.raw(value.getInt() % 2 == 0 ? null : value.raw());
                return null;
            })
            .build()
            .apply(root);
        assertEquals(Arrays.asList(1, 3, 7), root.node("list").raw());
    }

    @Test
    void testMoveIntoOwnChildAndBack() throws ConfigurateException {
        for (final MoveStrategy strategy : MoveStrategy.values()) {
            final BasicConfigurationNode root = BasicConfigurationNode.root();
            root.node("a").raw("value");
            ConfigurationTransformation.builder()
                .moveStrategy(strategy)
                .addAction(path("a"), (path, value) -> new Object[] {"a", "b"})
                .build()
                .apply(root);
            assertEquals(Map.of("a", Map.of("b", "value")), root.raw());

            root.node("a", "b").raw(Map.of("b", "nested"));
            ConfigurationTransformation.builder()
                .moveStrategy(strategy)
                .addAction(path("a", "b"), (path, value) -> new Object[] {"a"})
                .build()
                .apply(root);
            assertEquals(Map.of("a", Map.of("b", "nested")), root.raw());
        }
    }

    @Test
    void testPathsWithDifferentKeyTypes() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root();
        root.node("a", 1).raw("x");
        final List<Object> visited = new ArrayList<>();
        ConfigurationTransformation.builder()
            .addAction(path("a", "b"), (path, value) -> null)
            .addAction(path("a", 1), (path, value) -> {
                visited.add(value.raw());
                return null;
            })
            .build()
            .apply(root);
        assertEquals(List.of("x"), visited);
    }

    @Test
    void testMoveToPath() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root();
        root.node("old", "port").raw(1);

        ConfigurationTransformation.builder()
            .addAction(path("old", "port"), TransformAction.move(path("server", "port")))
            .build()
            .apply(root);

        assertEquals(1, root.node("server", "port").raw());
        assertTrue(root.node("old", "port").virtual());
    }

    @Test
    void testReplaceDefault() throws ConfigurateException {
        final BasicConfigurationNode root = BasicConfigurationNode.root();
        root.node("unchanged").raw("old");
        root.node("changed").raw("custom");
        root.node("list").raw(List.of("a"));

        ConfigurationTransformation.builder()
            .addAction(path("unchanged"), TransformAction.replaceDefault("old", "new"))
            .addAction(path("changed"), TransformAction.replaceDefault("old", "new"))
            .addAction(path("list"), TransformAction.replaceDefault(List.of("a"), List.of("a", "b")))
            .addAction(path("missing"), TransformAction.replaceDefault("old", "new"))
            .build()
            .apply(root);

        assertEquals("new", root.node("unchanged").raw());
        assertEquals("custom", root.node("changed").raw());
        assertEquals(List.of("a", "b"), root.node("list").raw());
        assertTrue(root.node("missing").virtual());
    }

}
