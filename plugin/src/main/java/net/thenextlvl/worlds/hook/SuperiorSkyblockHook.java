package net.thenextlvl.worlds.hook;

import com.bgsoftware.superiorskyblock.api.SuperiorSkyblockAPI;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.jspecify.annotations.NullMarked;

/**
 * Integration with SuperiorSkyblock2.
 * <p>
 * SuperiorSkyblock2 manages its own island worlds (overworld, nether and end) and handles
 * portal teleportation between them itself. Worlds must not interfere with portals in these worlds.
 * <p>
 * This class must only be loaded when SuperiorSkyblock2 is enabled.
 */
@NullMarked
final class SuperiorSkyblockHook {
    static final String PLUGIN_NAME = "SuperiorSkyblock2";

    private SuperiorSkyblockHook() {
    }

    static boolean isIslandsWorld(final World world) {
        final var grid = SuperiorSkyblockAPI.getGrid();
        return grid != null && grid.isIslandsWorld(world);
    }

    static boolean isEnabled(final Plugin plugin) {
        return plugin.getServer().getPluginManager().isPluginEnabled(PLUGIN_NAME);
    }
}
