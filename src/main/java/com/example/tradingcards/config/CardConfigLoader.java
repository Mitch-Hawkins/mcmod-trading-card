package com.example.tradingcards.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import javax.annotation.Nullable;

import com.example.tradingcards.TradingCardsMod;
import com.example.tradingcards.card.CardArchetype;
import com.example.tradingcards.card.CardDefinition;
import com.example.tradingcards.card.CardLibrary;
import com.example.tradingcards.card.CardRarity;
import com.example.tradingcards.card.CardSet;
import com.example.tradingcards.card.PackRules;
import com.example.tradingcards.loot.LootRule;
import com.example.tradingcards.loot.LootRules;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.loading.FMLPaths;

import org.slf4j.Logger;

/**
 * Reads the card set from {@code config/tradingcards/}.
 *
 * <p>Six files make up the configuration: {@code archetypes.json} and {@code rarities.json} define
 * the styles, {@code sets.json} names the collections, {@code cards.json} is a flat array of card
 * entries referencing them, {@code pack.json} describes how a booster pack is built, and
 * {@code loot.json} says which loot tables get packs. Any file that is missing is written out from
 * the defaults bundled in the mod jar, so a fresh install has a working set to edit.
 *
 * <p>Loading is deliberately forgiving: a malformed entry is logged and skipped rather than
 * crashing the game, because this file is meant to be hand-edited.
 */
public final class CardConfigLoader {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Gson GSON = new Gson();

    private static final String CONFIG_FOLDER = TradingCardsMod.MOD_ID;
    private static final String ARCHETYPES_FILE = "archetypes.json";
    private static final String RARITIES_FILE = "rarities.json";
    private static final String SETS_FILE = "sets.json";
    private static final String CARDS_FILE = "cards.json";
    private static final String PACK_FILE = "pack.json";
    private static final String LOOT_FILE = "loot.json";

    /** Where the bundled defaults live inside the mod jar. */
    private static final String DEFAULTS_RESOURCE_ROOT = "/tradingcards/defaults/";

    private CardConfigLoader() {}

    /** Loads the card set into {@link CardLibrary}. Never throws; falls back to an empty set. */
    public static void load() {
        try {
            Path folder = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FOLDER);
            Files.createDirectories(folder);

            Map<String, CardArchetype> archetypes =
                    readArchetypes(readJsonObject(folder, ARCHETYPES_FILE));
            Map<String, CardRarity> rarities =
                    readRarities(readJsonObject(folder, RARITIES_FILE));
            Map<String, DeclaredSet> declaredSets = readSets(readJsonObject(folder, SETS_FILE));
            LinkedHashMap<String, CardDefinition> cards =
                    readCards(readJsonArray(folder, CARDS_FILE), archetypes, rarities);
            Map<String, CardSet> sets = resolveSets(declaredSets, cards);
            PackRules packRules = readPackRules(readJsonObject(folder, PACK_FILE), rarities);

            CardLibrary.replaceContents(archetypes, rarities, sets, cards, packRules);
            LOGGER.info("Loaded {} trading cards ({} archetypes, {} rarities, {} sets) from {}",
                    cards.size(), archetypes.size(), rarities.size(), sets.size(), folder);
            LOGGER.info("Booster packs hold {} cards; the final card rolls from {}",
                    packRules.cardsPerPack(),
                    packRules.hasFinalCardSlot() ? packRules.finalCardOdds() : "the ordinary table");

            List<LootRule> lootRules = readLootRules(readJsonObject(folder, LOOT_FILE));
            LootRules.replaceContents(lootRules);
            LOGGER.info("Loot injection: {} rule(s) - {}", lootRules.size(),
                    lootRules.stream().map(LootRule::id).toList());
        } catch (Exception e) {
            LOGGER.error("Failed to load the trading card config; starting with an empty card set", e);
            CardLibrary.replaceContents(Map.of(), Map.of(), Map.of(), new LinkedHashMap<>(),
                    PackRules.DEFAULT);
            LootRules.replaceContents(List.of());
        }
    }

    // ---------------------------------------------------------------- file handling

    /** Reads a config file, writing out the bundled default first if it isn't there yet. */
    private static String readOrCreate(Path folder, String fileName) throws IOException {
        Path file = folder.resolve(fileName);
        if (!Files.exists(file)) {
            try (InputStream defaults =
                    CardConfigLoader.class.getResourceAsStream(DEFAULTS_RESOURCE_ROOT + fileName)) {
                if (defaults == null) {
                    throw new IOException("Bundled default for " + fileName + " is missing");
                }
                Files.write(file, defaults.readAllBytes());
                LOGGER.info("Wrote default {} to {}", fileName, file);
            }
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return readFully(reader);
        }
    }

    private static String readFully(Reader reader) throws IOException {
        StringBuilder text = new StringBuilder();
        char[] buffer = new char[8192];
        int read;
        while ((read = reader.read(buffer)) != -1) {
            text.append(buffer, 0, read);
        }
        return text.toString();
    }

    private static JsonObject readJsonObject(Path folder, String fileName) throws IOException {
        JsonElement root = JsonParser.parseString(readOrCreate(folder, fileName));
        if (!root.isJsonObject()) {
            throw new IOException(fileName + " must contain a JSON object");
        }
        return root.getAsJsonObject();
    }

    private static JsonArray readJsonArray(Path folder, String fileName) throws IOException {
        JsonElement root = JsonParser.parseString(readOrCreate(folder, fileName));
        if (!root.isJsonArray()) {
            throw new IOException(fileName + " must contain a JSON array of card objects");
        }
        return root.getAsJsonArray();
    }

    // ---------------------------------------------------------------- parsing

    private static Map<String, CardArchetype> readArchetypes(JsonObject json) {
        Map<String, CardArchetype> archetypes = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String id = entry.getKey();
            try {
                JsonObject body = entry.getValue().getAsJsonObject();
                int color = readColor(body, "color", 0x808080);
                archetypes.put(id, new CardArchetype(
                        id,
                        optionalString(body, "name", id),
                        color,
                        readColor(body, "accent", lighten(color))));
            } catch (Exception e) {
                LOGGER.error("Skipping archetype '{}' in {}: {}", id, ARCHETYPES_FILE, e.getMessage());
            }
        }
        return archetypes;
    }

    private static Map<String, CardRarity> readRarities(JsonObject json) {
        Map<String, CardRarity> rarities = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String id = entry.getKey();
            try {
                JsonObject body = entry.getValue().getAsJsonObject();
                rarities.put(id, new CardRarity(
                        id,
                        optionalString(body, "name", id),
                        readColor(body, "color", 0xAAAAAA),
                        body.has("glint") && body.get("glint").getAsBoolean(),
                        Math.max(0, optionalInt(body, "weight", 1))));
            } catch (Exception e) {
                LOGGER.error("Skipping rarity '{}' in {}: {}", id, RARITIES_FILE, e.getMessage());
            }
        }
        return rarities;
    }

    /**
     * Reads the loot injection rules.
     *
     * <p>A rule whose patterns will not compile is dropped with the offending regex named, rather
     * than taking the whole file down: one bad pattern should not stop packs generating everywhere
     * else.
     */
    private static List<LootRule> readLootRules(JsonObject json) {
        List<LootRule> rules = new ArrayList<>();
        if (!json.has("rules")) {
            return rules;
        }

        JsonArray array = json.getAsJsonArray("rules");
        for (int i = 0; i < array.size(); i++) {
            String where = LOOT_FILE + " rule " + i;
            try {
                JsonObject body = array.get(i).getAsJsonObject();
                String id = optionalString(body, "id", "rule " + i);
                where = LOOT_FILE + " rule '" + id + "'";

                List<Pattern> tables = new ArrayList<>();
                for (JsonElement table : body.getAsJsonArray("tables")) {
                    String raw = table.getAsString();
                    try {
                        tables.add(Pattern.compile(raw));
                    } catch (PatternSyntaxException e) {
                        LOGGER.error("{}: '{}' is not a valid pattern; ignoring it", where, raw);
                    }
                }
                if (tables.isEmpty()) {
                    LOGGER.error("Skipping {}: it matches no loot tables", where);
                    continue;
                }

                float chance = body.has("chance") ? body.get("chance").getAsFloat() : 1.0F;
                int min = 1;
                int max = 1;
                if (body.has("count")) {
                    JsonObject count = body.getAsJsonObject("count");
                    min = Math.max(0, optionalInt(count, "min", 1));
                    max = Math.max(min, optionalInt(count, "max", min));
                }

                rules.add(new LootRule(id, List.copyOf(tables),
                        Math.clamp(chance, 0.0F, 1.0F), min, max));
            } catch (Exception e) {
                LOGGER.error("Skipping {}: {}", where, e.getMessage());
            }
        }
        return rules;
    }

    /**
     * Reads the booster pack layout.
     *
     * <p>Odds naming a rarity that does not exist are dropped with a warning rather than silently
     * skewing the table, since a typo here would otherwise just make the final card commoner.
     */
    private static PackRules readPackRules(JsonObject json, Map<String, CardRarity> rarities) {
        int cardsPerPack = Math.max(0, optionalInt(json, "cards_per_pack",
                PackRules.DEFAULT.cardsPerPack()));

        Map<String, Integer> odds = new LinkedHashMap<>();
        if (json.has("final_card_odds")) {
            for (Map.Entry<String, JsonElement> entry
                    : json.getAsJsonObject("final_card_odds").entrySet()) {
                String rarityId = entry.getKey();
                if (!rarities.containsKey(rarityId)) {
                    LOGGER.error("{}: final_card_odds names unknown rarity '{}'. Known rarities: {}",
                            PACK_FILE, rarityId, rarities.keySet());
                    continue;
                }
                int weight = Math.max(0, entry.getValue().getAsInt());
                if (weight > 0) {
                    odds.put(rarityId, weight);
                }
            }
        }
        return new PackRules(cardsPerPack, odds);
    }

    /** A set as written in sets.json, before its size is worked out. */
    private record DeclaredSet(String displayName, int explicitSize) {}

    private static Map<String, DeclaredSet> readSets(JsonObject json) {
        Map<String, DeclaredSet> sets = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            String id = entry.getKey();
            try {
                JsonObject body = entry.getValue().getAsJsonObject();
                sets.put(id, new DeclaredSet(
                        optionalString(body, "name", id),
                        Math.max(0, optionalInt(body, "size", 0))));
            } catch (Exception e) {
                LOGGER.error("Skipping set '{}' in {}: {}", id, SETS_FILE, e.getMessage());
            }
        }
        return sets;
    }

    /**
     * Works out the final size of every set.
     *
     * <p>A set's size defaults to the number of cards that actually declare it, so adding a card
     * needs no edit anywhere else. Declaring {@code size} in {@code sets.json} overrides that,
     * which is what you want for a set that is only partly filled in.
     *
     * <p>Sets referenced by a card but never declared are created on the fly, so {@code sets.json}
     * is optional for simple card sets.
     */
    private static Map<String, CardSet> resolveSets(Map<String, DeclaredSet> declared,
            Map<String, CardDefinition> cards) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (CardDefinition card : cards.values()) {
            if (!card.setId().isBlank()) {
                counts.merge(card.setId(), 1, Integer::sum);
            }
        }

        Map<String, CardSet> sets = new LinkedHashMap<>();
        declared.forEach((id, set) -> sets.put(id, new CardSet(
                id,
                set.displayName(),
                set.explicitSize() > 0 ? set.explicitSize() : counts.getOrDefault(id, 0))));

        counts.forEach((id, count) -> {
            if (!sets.containsKey(id)) {
                LOGGER.info("Set '{}' is used by {} card(s) but not declared in {}; "
                        + "using it as-is with a derived size", id, count, SETS_FILE);
                sets.put(id, new CardSet(id, id, count));
            }
        });
        return sets;
    }

    private static LinkedHashMap<String, CardDefinition> readCards(JsonArray json,
            Map<String, CardArchetype> archetypes, Map<String, CardRarity> rarities) {
        LinkedHashMap<String, CardDefinition> cards = new LinkedHashMap<>();

        for (int i = 0; i < json.size(); i++) {
            String where = CARDS_FILE + " entry " + i;
            try {
                JsonObject body = json.get(i).getAsJsonObject();
                String id = requiredString(body, "id");
                where = CARDS_FILE + " card '" + id + "'";

                if (cards.containsKey(id)) {
                    LOGGER.error("Skipping {}: duplicate card id", where);
                    continue;
                }

                String archetypeId = requiredString(body, "archetype");
                String rarityId = requiredString(body, "rarity");
                if (!archetypes.containsKey(archetypeId)) {
                    LOGGER.error("Skipping {}: unknown archetype '{}'. Known archetypes: {}",
                            where, archetypeId, archetypes.keySet());
                    continue;
                }
                if (!rarities.containsKey(rarityId)) {
                    LOGGER.error("Skipping {}: unknown rarity '{}'. Known rarities: {}",
                            where, rarityId, rarities.keySet());
                    continue;
                }

                if (body.has("set_size")) {
                    LOGGER.warn("{}: 'set_size' is no longer read; a set's size now lives in {} "
                            + "(or is counted from its cards). You can delete the field.",
                            where, SETS_FILE);
                }

                cards.put(id, new CardDefinition(
                        id,
                        optionalString(body, "name", id),
                        archetypeId,
                        rarityId,
                        optionalString(body, "description", ""),
                        optionalString(body, "set", ""),
                        Math.max(0, optionalInt(body, "number", 0)),
                        readTexture(body, where)));
            } catch (Exception e) {
                LOGGER.error("Skipping {}: {}", where, e.getMessage());
            }
        }
        return cards;
    }

    // ---------------------------------------------------------------- field helpers

    @Nullable
    private static ResourceLocation readTexture(JsonObject body, String where) {
        if (!body.has("inspect_texture")) {
            return null;
        }
        String raw = body.get("inspect_texture").getAsString();
        if (raw.isBlank()) {
            return null;
        }
        ResourceLocation texture = ResourceLocation.tryParse(raw);
        if (texture == null) {
            LOGGER.error("{}: '{}' is not a valid texture path; using the default card art",
                    where, raw);
        }
        return texture;
    }

    private static String requiredString(JsonObject body, String key) {
        if (!body.has(key)) {
            throw new IllegalArgumentException("missing required field '" + key + "'");
        }
        String value = body.get(key).getAsString();
        if (value.isBlank()) {
            throw new IllegalArgumentException("field '" + key + "' must not be blank");
        }
        return value;
    }

    private static String optionalString(JsonObject body, String key, String fallback) {
        return body.has(key) ? body.get(key).getAsString() : fallback;
    }

    private static int optionalInt(JsonObject body, String key, int fallback) {
        return body.has(key) ? body.get(key).getAsInt() : fallback;
    }

    /** Parses {@code "#RRGGBB"} (the leading hash is optional) into a packed RGB int. */
    private static int readColor(JsonObject body, String key, int fallback) {
        if (!body.has(key)) {
            return fallback;
        }
        String raw = body.get(key).getAsString().trim();
        String digits = raw.startsWith("#") ? raw.substring(1) : raw;
        try {
            return Integer.parseInt(digits, 16) & 0xFFFFFF;
        } catch (NumberFormatException e) {
            LOGGER.error("'{}' is not a valid #RRGGBB colour for '{}'; using the default",
                    raw, key.toLowerCase(Locale.ROOT));
            return fallback;
        }
    }

    /** Default accent: a brighter version of the base colour, for archetypes that omit one. */
    private static int lighten(int color) {
        int r = Math.min(255, (color >> 16 & 0xFF) + 0x40);
        int g = Math.min(255, (color >> 8 & 0xFF) + 0x40);
        int b = Math.min(255, (color & 0xFF) + 0x40);
        return r << 16 | g << 8 | b;
    }
}
