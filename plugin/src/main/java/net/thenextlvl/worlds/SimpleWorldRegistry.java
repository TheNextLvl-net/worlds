package net.thenextlvl.worlds;

import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.thenextlvl.nbt.NBTInputStream;
import net.thenextlvl.nbt.NBTOutputStream;
import net.thenextlvl.nbt.tag.CompoundTag;
import net.thenextlvl.nbt.tag.Tag;
import net.thenextlvl.worlds.generator.Generator;
import net.thenextlvl.worlds.view.PaperLevelView;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

@NullMarked
public final class SimpleWorldRegistry implements WorldRegistry {
    private final Map<Key, Entry> entries = new ConcurrentHashMap<>();
    private final WorldsPlugin plugin;
    private final Path path;

    public SimpleWorldRegistry(final WorldsPlugin plugin) {
        this.path = plugin.getDataPath().resolve("worlds.dat");
        this.plugin = plugin;
    }

    @Override
    public Optional<Entry> get(final Key key) {
        return Optional.ofNullable(entries.get(key));
    }

    @Override
    public Stream<Entry> entries() {
        return entries.values().stream();
    }

    @Override
    public Stream<Map.Entry<Key, Entry>> entrySet() {
        return entries.entrySet().stream();
    }

    @Override
    public Stream<Key> worlds() {
        return entries.keySet().stream();
    }

    @Override
    public boolean isEnabled(final Key key) {
        return get(key).map(Entry::enabled).orElse(false);
    }

    @Override
    public boolean isRegistered(final Key key) {
        return entries.containsKey(key);
    }

    @Override
    public void register(final Key key, final Dimension dimension, final boolean enabled, @Nullable final Generator generator) {
        final var entry = entries.putIfAbsent(key, new Entry(dimension, enabled, generator));
        if (entry != null) throw new IllegalStateException("World is already registered: " + key);
        persist(key, entries.get(key));
    }

    @Override
    public boolean registerIfAbsent(final Key key, final Dimension dimension, final boolean enabled, @Nullable final Generator generator) {
        final var entry = entries.putIfAbsent(key, new Entry(dimension, enabled, generator));
        if (entry != null) return false;
        persist(key, entries.get(key));
        return true;
    }

    @Override
    public void register(final Level level, final boolean enabled) {
        register(level.key(), level.getDimension(), enabled, level.getGenerator().orElse(null));
    }

    @Override
    public void setEnabled(final Key key, final boolean enabled) {
        final var entry = entries.computeIfPresent(key, (ignored, current) -> current.withEnabled(enabled));
        if (entry == null) throw new IllegalStateException("World is not registered: " + key);
        persist(key, entry);
    }

    @Override
    public void unregister(final Key key) {
        entries.remove(key);
        persist(key, null);
    }

    @SuppressWarnings("PatternValidation")
    public void read() {
        if (!Files.isRegularFile(path)) return;
        try (final var input = NBTInputStream.create(path)) {
            final var root = input.readTag();
            root.forEach((key, tag) -> {
                final Key parsed;
                try {
                    parsed = Key.key(key);
                } catch (final InvalidKeyException e) {
                    plugin.getComponentLogger().warn("Skipping managed world with invalid key '{}' in {}: {}", key, path, e.getMessage());
                    return;
                }
                if (!PaperLevelView.isValidLevelKey(parsed)) {
                    plugin.getComponentLogger().warn("Skipping managed world with invalid key '{}' in {}", key, path);
                    plugin.getComponentLogger().warn("Keys must not contain empty, '.' or '..' path segments or leading/trailing slashes");
                    return;
                }
                final var object = tag.getAsCompound();
                final var enabled = object.optional("enabled").map(Tag::getAsBoolean).orElse(false);
                final var dimension = object.optional("dimension").map(Tag::getAsString).map(this::fromString).orElse(Dimension.OVERWORLD);
                final var generator = object.optional("generator").map(Tag::getAsString).map(Generator::fromString).orElse(null);
                entries.put(parsed, new Entry(dimension, enabled, generator));
            });
        } catch (final Exception e) {
            plugin.getComponentLogger().warn("Failed to read managed worlds from {}", path, e);
        }
    }

    /**
     * Writes a single entry to disk, or removes it if {@code entry} is {@code null}.
     * <p>
     * Only the given entry is changed, all other persisted entries are kept as they are,
     * so changes made before the registry was {@link #read() read} don't overwrite it.
     */
    private synchronized void persist(final Key key, @Nullable final Entry entry) {
        try {
            final var root = new LinkedHashMap<String, Tag>();
            if (Files.isRegularFile(path)) try (final var input = NBTInputStream.create(path)) {
                input.readTag().forEach(root::put);
            }
            if (entry != null) root.put(key.asString(), serialize(entry));
            else root.remove(key.asString());
            Files.createDirectories(path.getParent());
            try (final var output = NBTOutputStream.create(path)) {
                output.writeTag(null, CompoundTag.of(root));
            }
        } catch (final Exception e) {
            plugin.getComponentLogger().warn("Failed to write managed world {} to {}", key, path, e);
        }
    }

    private CompoundTag serialize(final Entry entry) {
        final var compound = CompoundTag.builder()
                .put("enabled", entry.enabled())
                .put("dimension", entry.dimension().key().asString());
        if (entry.generator() != null) compound.put("generator", entry.generator().asString());
        return compound.build();
    }

    @SuppressWarnings("PatternValidation")
    private Dimension fromString(final String string) {
        return new Dimension(Key.key(string));
    }
}
