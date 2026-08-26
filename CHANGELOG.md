# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added

- Shapeless crafting recipe for the Card Binder: a book and blue dye. Generated via
  `ModRecipeProvider` alongside the matching "know the recipe" advancement.
- Data-driven card sets: cards are declared in `config/tradingcards/cards.json` as a flat JSON
  array, with archetypes and rarities (colours, glint, pack weights) in sibling `archetypes.json`
  and `rarities.json`. Defaults are written out on first run.
- A single registered `trading_card` item carrying the card id in a data component, so any number
  of cards can be added or removed without changing the item registry or breaking multiplayer.
- Per-card appearance by tinting a shared three-layer greyscale template with archetype and rarity
  colours, so a new archetype is a hex colour rather than new artwork.
- Card descriptions and set numbering ("Base Set · #5/10") shown in tooltips and on the inspect
  screen, plus optional per-card `inspect_texture` artwork.
- Sets declared once in `sets.json`, with size derived from how many cards reference the set, so
  adding a card to a set needs no edit to the cards already in it. An explicit `size` overrides the
  count for sets that are only partly built out, and undeclared sets are created on the fly.
- Forgiving config loading: unknown archetypes/rarities, duplicate ids, missing fields and bad
  colours are logged with the offending card named and skipped individually; malformed JSON falls
  back to an empty card set rather than crashing.
- `syncCardConfig` Gradle task, run automatically before every dev launch, which copies the card
  templates into the dev run directory so `src/main/resources/tradingcards/defaults/` is the single
  source of truth while developing. Player configs are still never overwritten.
- `tools/validate_cards.py` for checking a config set (and previewing booster odds) without
  launching the game.

- NeoForge 21.1.248 project scaffolding for Minecraft 1.21.1 on JDK 21, using the official
  ModDevGradle-based MDK, plus VS Code extension recommendations, workspace settings and generated
  Client/Server/Data run configurations.
- The 126-card Base Set, spanning seven colour archetypes (White, Red, Blue, Yellow, Purple,
  Green, Cyan) and five rarities (Common, Rare, Ender, Mythic, Golden Caramel), each card with
  flavour text and a set number.
- Rarity system driving each card's name colour, frame colour, booster-pack weight and glint.
- Card inspect GUI: right-clicking a card in either hand opens a client-only screen showing it at
  7.5x size over a dimmed background, with its name, set number and flavour text, closable with
  Escape or the bound inventory key. The whole composition is centred as one block so long
  descriptions stay on screen at high GUI scales.
- Booster Pack item: a non-food consumable stacking to 16 that grants 5 rarity-weighted random
  cards and consumes one pack. Cards that don't fit are spewed out onto the ground in front of the
  player, fanned out and immediately collectable, rather than being deleted.
- Booster packs generate in chest loot, including chests added by other mods, via a NeoForge global
  loot modifier (which stacks with other mods rather than replacing their loot tables). Rules live
  in `config/tradingcards/loot.json` as regex patterns over loot table ids, checked in order with
  the first match winning; `.*:chests/.*` covers modded structures without naming them. The shipped
  default targets 17 hand-picked vanilla chests (village houses and workstations, mineshafts,
  ruined portals, dungeons, strongholds, desert pyramids, buried treasure and woodland mansions) at
  60% for 1-2 packs. The active rules are logged on every world load.
- Guaranteed "hit" slot: the last card revealed in a pack is rolled from its own rarity table in
  `pack.json` (Rare 70, Ender 22, Mythic 7, Golden Caramel 1 by default) rather than the ordinary
  weighted pull, so every pack ends on a Rare or better. Pack size is configurable there too, and
  rarities with no cards have their odds redistributed rather than producing a short pack.
- Packs reveal their cards one at a time, half a second apart, each with a slightly higher-pitched
  note, instead of granting all five at once. Contents are rolled when the pack is opened. The item
  cooldown (3 seconds) is derived from the reveal length so it always outlasts the last card.
  Outstanding cards are handed over immediately if a player logs out mid-reveal.
- Full-inventory protection for the mod's items: cards are never voided by a full inventory, either
  when a pack grants them or when a player walks over one. Both paths avoid `Inventory#add`'s
  creative-mode behaviour of reporting success while discarding the stack.
- Card Binder item: a right-click GUI filing cards across 9 pages of 9 pockets, with page-turn
  buttons and mouse-wheel paging.
- Binder storage held on the item stack via the vanilla `minecraft:container` data component, so a
  dropped, chested or traded binder keeps its cards.
- Binder safeguards: pockets accept only trading cards and hold one card each, and the open binder
  is locked against being moved, swapped or dropped out of the hand it was opened from.
- "Trading Cards" creative tab containing the booster pack, the card binder and every declared card.
- `tools/generate_placeholder_textures.py` for regenerating the placeholder card art.
