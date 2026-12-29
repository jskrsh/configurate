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
package org.spongepowered.configurate.gson;

import static java.util.Objects.requireNonNull;

import com.google.gson.stream.JsonWriter;
import org.jspecify.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.ConfigurationVisitor;
import org.spongepowered.configurate.NodePath;

import java.io.IOException;
import java.math.BigInteger;
import java.util.Base64;

final class GsonVisitor implements ConfigurationVisitor<JsonWriter, Void, ConfigurateException> {

    static final ThreadLocal<GsonVisitor> INSTANCE = ThreadLocal.withInitial(GsonVisitor::new);

    private @Nullable ConfigurationNode start;

    private GsonVisitor() {
    }

    @Override
    public JsonWriter newState() {
        throw new UnsupportedOperationException("Writer must be provided");
    }

    @Override
    public void beginVisit(final ConfigurationNode node, final JsonWriter state) throws ConfigurateException {
        this.start = node;
        if (node.isNull()) { // these are not visited any further
            try {
                state.beginObject();
                state.endObject();
            } catch (final IOException ex) {
                throw new ConfigurateException(node, ex);
            }
        }
    }

    @SuppressWarnings("ReferenceEquality")
    @Override
    public void enterNode(final ConfigurationNode node, final JsonWriter state) throws ConfigurateException {
        final @Nullable ConfigurationNode parent = node.parent();
        if (node != this.start && parent != null && parent.isMap()) {
            try {
                state.name(requireNonNull(node.key(), "Node must have key to be a value in a mapping").toString());
            } catch (final IllegalStateException | IOException ex) {
                throw new ConfigurateException(node, ex);
            }
        }
    }

    @Override
    public void enterMappingNode(final ConfigurationNode node, final JsonWriter state) throws ConfigurateException {
        try {
            state.beginObject();
        } catch (final IllegalStateException | IOException ex) {
            throw new ConfigurateException(node, ex);
        }
    }

    @Override
    public void enterListNode(final ConfigurationNode node, final JsonWriter state) throws ConfigurateException {
        try {
            state.beginArray();
        } catch (final IllegalStateException | IOException ex) {
            throw new ConfigurateException(node, ex);
        }
    }

    @Override
    public void enterScalarNode(final ConfigurationNode node, final JsonWriter writer) throws ConfigurateException {
        final @Nullable Object value = node.rawScalar();
        try {
            switch (value) {
                case Double d -> writer.value(d);
                case Float f -> writer.value(f);
                case Long l -> writer.value(l);
                case Integer i -> writer.value(i);
                case BigInteger i -> writer.value(i);
                case Boolean b -> writer.value(b);
                case null -> writer.nullValue();
                case byte[] bytes -> writer.value(Base64.getEncoder().encodeToString(bytes));
                default -> writer.value(value.toString());
            }
        } catch (final IllegalStateException | IllegalArgumentException | IOException ex) {
            throw new ConfigurateException(node, ex);
        }
    }

    @Override
    public void exitMappingNode(final ConfigurationNode node, final JsonWriter state) throws ConfigurateException {
        try {
            state.endObject();
        } catch (final IllegalStateException | IOException ex) {
            throw new ConfigurateException(node, ex);
        }
    }

    @Override
    public void exitListNode(final ConfigurationNode node, final JsonWriter state) throws ConfigurateException {
        try {
            state.endArray();
        } catch (final IllegalStateException | IOException ex) {
            throw new ConfigurateException(node, ex);
        }
    }

    @Override
    public Void endVisit(final JsonWriter state) throws ConfigurateException {
        final @Nullable ConfigurationNode start = this.start;
        this.start = null;
        try {
            state.flush();
        } catch (final IllegalStateException | IOException ex) {
            throw new ConfigurateException(start == null ? NodePath.path() : start.path(), null, ex);
        }
        return null;
    }

}
