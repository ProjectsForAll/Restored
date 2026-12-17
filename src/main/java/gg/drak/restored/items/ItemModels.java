package gg.drak.restored.items;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.Objects;

/**
 * Gives Restored items their custom look through the {@code item_model} component. The model id is
 * {@code restored:<type tag>}, matching {@code assets/restored/items/<type tag>.json} in the
 * bundled Nexo pack.
 * <p>
 * The component is part of an item's identity for stacking, crafting (ExactChoice) and network
 * storage keys, so every Restored item, however old, has to carry the same one. {@link #apply} is
 * therefore run on new items and on every existing item the plugin comes across.
 */
public final class ItemModels {

    public static final String NAMESPACE = "restored";

    /** {@code ItemMeta#setItemModel} exists from Minecraft 1.21.4. */
    private static final boolean SUPPORTED = isSupported();

    private static volatile boolean enabled;

    private ItemModels() {
    }

    /**
     * Must be decided before networks load or recipes register, since both build item identities.
     * Clients without the pack draw an unknown model as a missing texture, so this is only for
     * servers that send it.
     */
    public static void setEnabled(boolean value) {
        enabled = value && SUPPORTED;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    /**
     * Brings a Restored item's model in line with the current setting, removing Restored's own
     * model when models are off. Other items are left alone.
     * @return true if the stack changed
     */
    public static boolean apply(ItemStack stack) {
        if (!SUPPORTED) {
            return false;
        }
        String type = RestoredItems.getType(stack).orElse(null);
        if (type == null) {
            return false;
        }
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return false;
        }
        NamespacedKey wanted = enabled ? new NamespacedKey(NAMESPACE, type) : null;
        NamespacedKey current = meta.hasItemModel() ? meta.getItemModel() : null;
        if (Objects.equals(wanted, current)) {
            return false;
        }
        if (wanted == null && !NAMESPACE.equals(current.getNamespace())) {
            return false;
        }
        meta.setItemModel(wanted);
        stack.setItemMeta(meta);
        return true;
    }

    private static boolean isSupported() {
        try {
            ItemMeta.class.getMethod("setItemModel", NamespacedKey.class);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }
}
