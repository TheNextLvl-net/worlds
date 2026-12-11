package net.thenextlvl.worlds.hook;

import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.NullMarked;

/**
 * Detects worlds whose portals are handled by another plugin.
 */
@NullMarked
public final class ExternalPortalHandlers {
    private final Plugin plugin;

    public ExternalPortalHandlers(final Plugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Checks whether portals in the given world are handled by another plugin.
     *
     * @param world the world the entity is entering a portal in
     * @return {@code true} if Worlds should not handle portals in this world
     */
    public boolean isHandledExternally(final World world) {
        return isSuperiorSkyblockWorld(world);
    }

    private boolean isSuperiorSkyblockWorld(final World world) {
        if (!SuperiorSkyblockHook.isEnabled(plugin)) return false;
        try {
            return SuperiorSkyblockHook.isIslandsWorld(world);
        } catch (final LinkageError | RuntimeException e) {
            return false;
        }
    }
}
