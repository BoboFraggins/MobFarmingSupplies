package net.bobofraggins.mobfarmingsupplies.gametest;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.architectury.platform.Platform;
import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.FileSystemNotFoundException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Every data file the mod ships actually loaded. Minecraft only logs a broken recipe, loot table,
 * advancement, tag or worldgen file and carries on without it, which is easy to miss.
 *
 * <p>Reads the files straight out of the mod (its jar, or its resources folders in development)
 * and asks the server for each one. Files that only load when another mod is present
 * ({@code neoforge:conditions}, {@code fabric:load_conditions}) are skipped.
 */
final class DataLoadTests {

    private DataLoadTests() {}

    static List<GameTestKit.Spec> all() {
        return List.of(
                GameTestKit.test("data", "recipes", 20, h -> check(h, "recipe",
                        (server, id) -> server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, id)).isPresent())),
                GameTestKit.test("data", "loot_tables", 20, h -> check(h, "loot_table",
                        (server, id) -> server.reloadableRegistries().getLootTable(
                                ResourceKey.create(Registries.LOOT_TABLE, id)) != LootTable.EMPTY)),
                GameTestKit.test("data", "advancements", 20, h -> check(h, "advancement",
                        (server, id) -> server.getAdvancements().get(id) != null)),
                GameTestKit.test("data", "tags", 20, DataLoadTests::checkTags),
                GameTestKit.test("data", "registry_entries", 20, DataLoadTests::checkRegistryEntries),
                GameTestKit.test("data", "structure_templates", 20, DataLoadTests::checkStructures));
    }

    private interface Loaded {
        boolean test(MinecraftServer server, Identifier id);
    }

    /** {@code data/<namespace>/<folder>/<path>.json} for every namespace the mod ships files in. */
    private static void check(GameTestHelper helper, String folder, Loaded loaded) {
        MinecraftServer server = helper.getLevel().getServer();
        GameTestKit.Problems problems = new GameTestKit.Problems();
        int checked = 0;
        for (DataFile file : files(".json")) {
            Identifier id = file.under(folder);
            if (id == null || file.conditional()) continue;
            checked++;
            if (!loaded.test(server, id)) problems.add(folder + " " + id + " did not load");
        }
        if (checked == 0) problems.add("found no " + folder + " files in the mod");
        problems.finish(helper);
    }

    private static void checkTags(GameTestHelper helper) {
        GameTestKit.Problems problems = new GameTestKit.Problems();
        List<Registry<?>> registries = registries(helper);
        int checked = 0;
        for (DataFile file : files(".json")) {
            if (!file.path().startsWith("tags/") || file.conditional()) continue;
            boolean found = false;
            for (Registry<?> registry : registries) {
                Identifier tag = file.under(Registries.tagsDirPath(registry.key()));
                if (tag == null) continue;
                found = true;
                checked++;
                if (!hasTag(registry, tag)) {
                    problems.add("tag #" + tag + " (" + registry.key().identifier() + ") did not load");
                }
                break;
            }
            if (!found) problems.add("tag file " + file + " is in no registry's tag folder");
        }
        if (checked == 0) problems.add("found no tag files in the mod");
        problems.finish(helper);
    }

    /** Files in a data-driven registry's folder (worldgen structures, template pools, ...): each is an entry. */
    private static void checkRegistryEntries(GameTestHelper helper) {
        GameTestKit.Problems problems = new GameTestKit.Problems();
        List<Registry<?>> registries = registries(helper);
        for (DataFile file : files(".json")) {
            if (file.conditional()) continue;
            for (Registry<?> registry : registries) {
                Identifier id = file.under(Registries.elementsDirPath(registry.key()));
                if (id == null) continue;
                if (!registry.containsKey(id)) {
                    problems.add(registry.key().identifier() + " " + id + " did not load");
                }
                break;
            }
        }
        problems.finish(helper);
    }

    private static void checkStructures(GameTestHelper helper) {
        var manager = helper.getLevel().getServer().getStructureTemplateManager();
        GameTestKit.Problems problems = new GameTestKit.Problems();
        int checked = 0;
        for (DataFile file : files(".nbt")) {
            Identifier id = file.under("structure");
            if (id == null) continue;
            checked++;
            try {
                if (manager.get(id).isEmpty()) problems.add("structure " + id + " did not load");
            } catch (RuntimeException e) {
                problems.add("structure " + id + " threw " + e);
            }
        }
        if (checked == 0) problems.add("found no structure files in the mod");
        problems.finish(helper);
    }

    private static List<Registry<?>> registries(GameTestHelper helper) {
        List<Registry<?>> out = new ArrayList<>();
        helper.getLevel().registryAccess().registries().forEach(e -> out.add(e.value()));
        return out;
    }

    private static <T> boolean hasTag(Registry<T> registry, Identifier id) {
        return registry.get(TagKey.create(registry.key(), id)).isPresent();
    }

    /**
     * One file under {@code data/}: its namespace, its path after the namespace without the
     * extension ("recipe/tank"), and whether it has load conditions.
     */
    record DataFile(String namespace, String path, boolean conditional) {
        /** The id of this file within {@code folder} ("recipe" → {@code ns:tank}), or null if it isn't in it. */
        Identifier under(String folder) {
            return path.startsWith(folder + "/") ? Identifier.tryBuild(namespace, path.substring(folder.length() + 1)) : null;
        }

        @Override
        public String toString() {
            return namespace + ":" + path;
        }
    }

    static List<DataFile> files(String extension) {
        List<DataFile> out = new ArrayList<>();
        for (Path data : dataRoots()) {
            try (Stream<Path> walk = Files.walk(data)) {
                for (Path file : (Iterable<Path>) walk.filter(p -> p.toString().endsWith(extension))::iterator) {
                    Path rel = data.relativize(file);
                    if (rel.getNameCount() < 3) continue;
                    String namespace = rel.getName(0).toString();
                    String rest = rel.subpath(1, rel.getNameCount()).toString().replace('\\', '/');
                    rest = rest.substring(0, rest.length() - extension.length());
                    out.add(new DataFile(namespace, rest, extension.equals(".json") && hasConditions(file)));
                }
            } catch (IOException e) {
                throw new IllegalStateException("reading the mod's data files in " + data, e);
            }
        }
        return out;
    }

    /**
     * Every {@code data} folder of the mod. In development the common and loader resources are
     * separate folders (Architectury's {@code findResource} only sees the loader's); in a jar there is one.
     */
    private static List<Path> dataRoots() {
        Set<Path> roots = new LinkedHashSet<>();
        try {
            Enumeration<URL> urls = DataLoadTests.class.getClassLoader().getResources("data/" + GameTestKit.MODID);
            while (urls.hasMoreElements()) roots.add(path(urls.nextElement().toURI()).getParent());
        } catch (IOException | URISyntaxException | RuntimeException e) {
            throw new IllegalStateException("finding the mod's data folders: " + e, e);
        }
        Platform.getMod(GameTestKit.MODID).findResource("data").ifPresent(roots::add);
        if (roots.isEmpty()) throw new IllegalStateException("the mod has no data folder");
        return List.copyOf(roots);
    }

    /** A folder's path, opening the jar it's in if need be (the common module is a jar in NeoForge dev runs). */
    private static Path path(URI uri) throws IOException {
        if (!uri.getScheme().equals("jar")) return Path.of(uri);
        try {
            return Path.of(uri);
        } catch (FileSystemNotFoundException e) {
            FileSystems.newFileSystem(uri, Map.of());
            return Path.of(uri);
        }
    }

    private static boolean hasConditions(Path path) {
        try (Reader reader = Files.newBufferedReader(path)) {
            var element = JsonParser.parseReader(reader);
            if (!element.isJsonObject()) return false;
            JsonObject json = element.getAsJsonObject();
            return json.has("neoforge:conditions") || json.has("fabric:load_conditions");
        } catch (Exception e) {
            return false; // a file that doesn't parse is reported as not loaded
        }
    }
}
