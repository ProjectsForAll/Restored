package gg.drak.restored.items;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import gg.drak.restored.data.AugmentType;
import gg.drak.restored.data.PocketAugmentType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class NexoPackTest {

    private static final Path ASSETS = Path.of("src/main/nexo-pack/assets/restored");

    @Test
    void everyItemTypeHasAnItemDefinition() {
        List<String> types = new ArrayList<>(List.of(
                RestoredItems.TYPE_CORE, RestoredItems.TYPE_CHEST, RestoredItems.TYPE_COMPONENT,
                RestoredItems.TYPE_UPGRADE, RestoredItems.TYPE_AUGMENT_COMPONENT, RestoredItems.TYPE_POCKET_LINK,
                RestoredItems.TYPE_POCKET_AUGMENT, RestoredItems.TYPE_CHEST_LINKING_TOOL,
                RestoredItems.TYPE_NETWORK_HOPPER_INPUT, RestoredItems.TYPE_NETWORK_HOPPER_OUTPUT,
                RestoredItems.TYPE_MAGNET_CORE));
        for (AugmentType type : AugmentType.values()) {
            types.add(type.itemTypeTag());
        }
        for (PocketAugmentType type : PocketAugmentType.values()) {
            types.add(type.itemTypeTag());
        }
        for (String type : types) {
            assertTrue(Files.isRegularFile(ASSETS.resolve("items/" + type + ".json")), type);
        }
    }

    @Test
    void everyRestoredReferenceResolves() throws IOException {
        try (Stream<Path> files = Files.walk(ASSETS)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".json")).toList()) {
                check(file, JsonParser.parseString(Files.readString(file)), false);
            }
        }
    }

    private static void check(Path file, JsonElement element, boolean texture) {
        if (element.isJsonObject()) {
            JsonObject object = element.getAsJsonObject();
            for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
                check(file, entry.getValue(), texture || entry.getKey().equals("textures"));
            }
        } else if (element.isJsonArray()) {
            element.getAsJsonArray().forEach(child -> check(file, child, texture));
        } else if (element.getAsString().startsWith("restored:")) {
            String path = element.getAsString().substring("restored:".length());
            Path target = ASSETS.resolve(texture ? "textures/" + path + ".png" : "models/" + path + ".json");
            assertTrue(Files.isRegularFile(target), file + " -> " + element.getAsString());
        }
    }
}
