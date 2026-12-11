package net.thenextlvl.worlds.versions;

import dev.faststats.ErrorTracker;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;

public interface PluginAccess extends Plugin {
    ErrorTracker getErrorTracker();

    boolean isRunningFolia();

    /**
     * Checks whether portals in the given world are handled by another plugin (e.g. SuperiorSkyblock2),
     * in which case Worlds must not interfere with them.
     *
     * @param world the world the portal is in
     * @return {@code true} if portals in this world are handled externally
     */
    boolean isPortalHandledExternally(World world);
}
