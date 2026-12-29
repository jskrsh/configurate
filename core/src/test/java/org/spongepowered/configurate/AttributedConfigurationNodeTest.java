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
package org.spongepowered.configurate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import java.util.Map;

class AttributedConfigurationNodeTest {

    @Test
    void testIsEmptyIncludesAttributes() {
        final AttributedConfigurationNode node = AttributedConfigurationNode.root();

        assertTrue(node.empty());

        node.addAttribute("pancakes", "blueberry");

        assertFalse(node.empty());
    }

    @Test
    void testSettingAttributeAttaches() {
        final AttributedConfigurationNode node = AttributedConfigurationNode.root();

        final AttributedConfigurationNode child = node.node("yoink");
        assertTrue(child.virtual());
        child.addAttribute("cheese", "cake");
        assertFalse(child.virtual());
    }

    @Test
    void testMergeKeepsExistingAttributes() {
        final AttributedConfigurationNode node = AttributedConfigurationNode.root("custom").addAttribute("a", "user");
        node.raw("value");
        final AttributedConfigurationNode defaults = AttributedConfigurationNode.root("default")
            .addAttribute("a", "default")
            .addAttribute("b", "default");
        defaults.raw("other");
        node.mergeFrom(defaults);

        assertEquals("custom", node.tagName());
        assertEquals("value", node.raw());
        assertEquals(Map.of("a", "user", "b", "default"), node.attributes());
    }

    @Test
    void testOverwriteReplacesAttributes() {
        final AttributedConfigurationNode node = AttributedConfigurationNode.root("custom")
            .addAttribute("a", "old")
            .addAttribute("b", "kept");
        final AttributedConfigurationNode other = AttributedConfigurationNode.root("other").addAttribute("a", "new");
        node.overwriteFrom(other);

        assertEquals("custom", node.tagName());
        assertEquals(Map.of("a", "new", "b", "kept"), node.attributes());
    }

}
