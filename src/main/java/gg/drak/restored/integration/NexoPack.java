package gg.drak.restored.integration;

import gg.drak.restored.Restored;
import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Hands Restored's item models to Nexo as an external resource pack. Nexo merges everything in
 * {@code pack/external_packs} into the pack it serves, and generates that pack only after all
 * plugins have enabled, so a file written while Restored enables is part of the same startup.
 */
public final class NexoPack {

    private static final String RESOURCE = "nexo/Restored.zip";
    private static final String TARGET = "pack/external_packs/Restored.zip";

    private NexoPack() {
    }

    /**
     * Writes the bundled pack into Nexo's folder when it is missing or differs.
     * @return true if Nexo is installed and holds the bundled pack
     */
    public static boolean install() {
        Plugin nexo = Bukkit.getPluginManager().getPlugin("Nexo");
        if (nexo == null) {
            return false;
        }
        try (InputStream in = Restored.getInstance().getResource(RESOURCE)) {
            if (in == null) {
                Restored.getInstance().logWarning("Item models are missing from this build: " + RESOURCE);
                return false;
            }
            byte[] bundled = in.readAllBytes();
            Path target = nexo.getDataFolder().toPath().resolve(TARGET);
            if (Files.isRegularFile(target) && Arrays.equals(Files.readAllBytes(target), bundled)) {
                return true;
            }
            Files.createDirectories(target.getParent());
            Files.write(target, bundled);
            Restored.getInstance().logInfo("Installed item models into Nexo. If the server was already running, "
                    + "run '/nexo reload all' to rebuild its resource pack.");
            return true;
        } catch (IOException e) {
            Restored.getInstance().logWarning("Could not install item models into Nexo: " + e.getMessage());
            return false;
        }
    }
}
