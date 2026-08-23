#!/usr/bin/env python3
"""Validates a Trading Cards config set without launching Minecraft.

Applies the same rules as CardConfigLoader, so anything reported here is what the game would
log at startup. Handy when hand-editing a large cards.json.

Usage:
    python3 tools/validate_cards.py                    # checks the bundled defaults
    python3 tools/validate_cards.py run/config/tradingcards
"""

import json
import pathlib
import re
import sys

DEFAULTS = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/tradingcards/defaults"
COLOR = re.compile(r"^#?[0-9a-fA-F]{6}$")
RESOURCE_LOCATION = re.compile(r"^[a-z0-9_.-]+:[a-z0-9_./-]+$")


def load(folder, name, expected):
    path = folder / name
    if not path.exists():
        return None, [f"{name}: file not found"]
    try:
        value = json.loads(path.read_text())
    except json.JSONDecodeError as e:
        return None, [f"{name}: invalid JSON at line {e.lineno} column {e.colno} ({e.msg})"]
    if not isinstance(value, expected):
        want = "an array" if expected is list else "an object"
        return None, [f"{name}: must contain {want}"]
    return value, []


def main():
    folder = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULTS
    print(f"Validating {folder}\n")

    errors, warnings = [], []

    archetypes, e = load(folder, "archetypes.json", dict)
    errors += e
    rarities, e = load(folder, "rarities.json", dict)
    errors += e
    cards, e = load(folder, "cards.json", list)
    errors += e
    sets, e = load(folder, "sets.json", dict)
    if sets is None:
        sets, e = {}, []          # sets.json is optional
    errors += e
    pack, e = load(folder, "pack.json", dict)
    if pack is None:
        pack, e = {}, []          # pack.json is optional
    errors += e
    loot, e = load(folder, "loot.json", dict)
    if loot is None:
        loot, e = {}, []          # loot.json is optional
    errors += e

    if archetypes is None or rarities is None or cards is None:
        for line in errors:
            print(f"  ERROR   {line}")
        return 1

    for name, body in archetypes.items():
        for key in ("color", "accent"):
            if key in body and not COLOR.match(str(body[key])):
                warnings.append(f"archetype '{name}': '{body[key]}' is not a #RRGGBB colour")

    total_weight = 0
    for name, body in rarities.items():
        if "color" in body and not COLOR.match(str(body["color"])):
            warnings.append(f"rarity '{name}': '{body['color']}' is not a #RRGGBB colour")
        if not isinstance(body.get("weight", 1), int) or body.get("weight", 1) < 0:
            errors.append(f"rarity '{name}': weight must be a non-negative integer")

    seen = set()
    per_rarity = {}
    set_counts = {}
    for i, card in enumerate(cards):
        if not isinstance(card, dict):
            errors.append(f"cards.json entry {i}: must be an object")
            continue

        card_id = card.get("id")
        where = f"card '{card_id}'" if card_id else f"cards.json entry {i}"
        if not card_id:
            errors.append(f"{where}: missing required field 'id'")
            continue
        if card_id in seen:
            errors.append(f"{where}: duplicate card id")
            continue
        seen.add(card_id)

        archetype = card.get("archetype")
        rarity = card.get("rarity")
        if not archetype:
            errors.append(f"{where}: missing required field 'archetype'")
        elif archetype not in archetypes:
            errors.append(f"{where}: unknown archetype '{archetype}' "
                          f"(known: {', '.join(archetypes)})")
        if not rarity:
            errors.append(f"{where}: missing required field 'rarity'")
        elif rarity not in rarities:
            errors.append(f"{where}: unknown rarity '{rarity}' (known: {', '.join(rarities)})")
        else:
            per_rarity[rarity] = per_rarity.get(rarity, 0) + 1
            total_weight += max(0, rarities[rarity].get("weight", 1))

        if "set_size" in card:
            warnings.append(f"{where}: 'set_size' is no longer read; delete it "
                            f"(a set's size lives in sets.json or is counted from its cards)")
        set_id = card.get("set")
        if set_id:
            set_counts[set_id] = set_counts.get(set_id, 0) + 1

        texture = card.get("inspect_texture")
        if texture and not RESOURCE_LOCATION.match(texture):
            warnings.append(f"{where}: '{texture}' is not a valid namespace:path texture")
        if not card.get("name"):
            warnings.append(f"{where}: no 'name', the id will be shown in game")

    import re as _re
    loot_rules = loot.get("rules", []) or []
    for i, rule in enumerate(loot_rules):
        rid = rule.get("id", f"rule {i}")
        patterns = rule.get("tables", []) or []
        if not patterns:
            errors.append(f"loot.json '{rid}': no 'tables' patterns, so it matches nothing")
        for pat in patterns:
            try:
                _re.compile(pat)
            except _re.error as exc:
                errors.append(f"loot.json '{rid}': '{pat}' is not a valid pattern ({exc})")
        chance = rule.get("chance", 1.0)
        if not isinstance(chance, (int, float)) or not 0 <= chance <= 1:
            errors.append(f"loot.json '{rid}': chance must be between 0 and 1, got {chance}")
        count = rule.get("count", {}) or {}
        if count.get("min", 1) > count.get("max", count.get("min", 1)):
            errors.append(f"loot.json '{rid}': count.min is greater than count.max")

    for line in errors:
        print(f"  ERROR   {line}")
    for line in warnings:
        print(f"  WARN    {line}")
    if not errors and not warnings:
        print("  no problems found")

    usable = len(seen) - sum(1 for line in errors if "unknown" in line or "duplicate" in line)
    print(f"\n{len(archetypes)} archetypes, {len(rarities)} rarities, "
          f"{len(cards)} card entries ({max(0, usable)} loadable)")

    if set_counts or sets:
        print("\nSets:")
        for set_id in dict.fromkeys(list(sets) + list(set_counts)):
            declared = sets.get(set_id, {})
            counted = set_counts.get(set_id, 0)
            explicit = declared.get("size", 0)
            size = explicit if explicit else counted
            name = declared.get("name", set_id)
            note = "explicit" if explicit else "counted from cards"
            if set_id not in sets:
                note += ", not declared in sets.json"
            if explicit and counted > explicit:
                warnings.append(f"set '{set_id}': declares size {explicit} "
                                f"but {counted} cards reference it")
            print(f"  {name:<20} size {size:<5} ({counted} cards, {note})")

    ordinary = {}
    if per_rarity and total_weight > 0:
        print("\nOrdinary pull (used for every card except the last):")
        for rarity, count in sorted(per_rarity.items(),
                                    key=lambda kv: -rarities[kv[0]].get("weight", 1)):
            weight = max(0, rarities[rarity].get("weight", 1))
            share = weight * count / total_weight
            ordinary[rarity] = share
            print(f"  {rarity:<16} {count:>3} cards  weight {weight:<4} {share*100:5.2f}%")
    elif per_rarity:
        print("\nWARN: every rarity has weight 0, so booster packs will yield nothing")

    per_pack = max(0, pack.get("cards_per_pack", 5))
    raw_odds = pack.get("final_card_odds", {}) or {}
    final_odds = {}
    for rarity, weight in raw_odds.items():
        if rarity not in rarities:
            errors.append(f"pack.json: final_card_odds names unknown rarity '{rarity}'")
        elif not per_rarity.get(rarity):
            warnings.append(f"pack.json: final_card_odds gives '{rarity}' odds "
                            f"but no card uses that rarity; its share is redistributed")
        elif weight > 0:
            final_odds[rarity] = weight

    if final_odds:
        total_final = sum(final_odds.values())
        print(f"\nFinal card of the pack ({per_pack} cards per pack, last one revealed):")
        for rarity, weight in final_odds.items():
            print(f"  {rarity:<16} {per_rarity.get(rarity, 0):>3} cards  odds {weight:<4} "
                  f"{100.0*weight/total_final:5.2f}%")
        final = {r: w / total_final for r, w in final_odds.items()}
    else:
        print(f"\nFinal card of the pack: no final_card_odds set, "
              f"so all {per_pack} cards use the ordinary pull")
        final = ordinary

    if ordinary and per_pack > 0:
        n_ord = per_pack - 1 if final_odds else per_pack
        print(f"\nChance a whole {per_pack}-card pack contains at least one...")
        for rarity in rarities:
            miss = (1 - ordinary.get(rarity, 0)) ** n_ord
            if final_odds:
                miss *= (1 - final.get(rarity, 0))
            print(f"  {rarity:<16} {100 * (1 - miss):6.2f}%")
        all_common_ord = ordinary.get("common", 0) ** n_ord
        if final_odds:
            all_common = all_common_ord * final.get("common", 0)
        else:
            all_common = all_common_ord
        label = "all commons" if not final_odds else "all commons (needs the final slot too)"
        print(f"\n  P(pack is {label}) = {100*all_common:.2f}%")

    if loot_rules:
        print("\nLoot injection (first matching rule wins):")
        for i, rule in enumerate(loot_rules):
            rid = rule.get("id", f"rule {i}")
            chance = rule.get("chance", 1.0)
            count = rule.get("count", {}) or {}
            lo = count.get("min", 1)
            hi = count.get("max", lo)
            avg = chance * (lo + hi) / 2
            print(f"  {rid:<18} {chance*100:3.0f}%  {lo}-{hi} packs  "
                  f"(avg {avg:.2f}/chest)  {len(rule.get('tables', []))} pattern(s)")
    elif loot:
        print("\nLoot injection: no rules, so no packs generate in chests")

    return 1 if errors else 0


if __name__ == "__main__":
    sys.exit(main())
