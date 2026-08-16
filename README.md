# Ruin Plugin (Paper 1.21.1)

## ⚠️ I could not compile this here
Building requires Maven to download `paper-api` from `repo.papermc.io`. This sandbox's
network is locked to a fixed allowlist (npm, PyPI, crates.io, GitHub, Ubuntu package
archives) that doesn't include Maven Central *or* PaperMC's repo — I confirmed this by
actually running the build here and getting a 403 from `repo.maven.apache.org` itself,
not just PaperMC. Your own machine has normal internet access, so this is a one-command
build for you.

## How to build

### Option A: locally (fastest if you have Java)
1. Install **JDK 21** and **Maven**.
2. From this folder, run:
   ```
   mvn package
   ```
3. The finished jar is at `target/ruin-plugin-1.0.0.jar`.

### Option B: GitHub Actions (no local install needed)
This project includes `.github/workflows/build.yml`, which builds the jar in CI and
attaches it as a downloadable artifact - useful if you don't want to install Java/Maven
locally.

1. Create a new GitHub repository and push this folder's contents to it (or use
   GitHub's web UI: "Add file" → "Upload files" → drag in everything, commit to `main`).
2. Open the repo's **Actions** tab. The "Build Ruin Plugin" workflow runs automatically
   on push (or click **Run workflow** to trigger it manually).
3. Once it finishes (~30-60s), open the completed run and download the `ruin-plugin`
   artifact - that's a zip containing `ruin-plugin-1.0.0.jar`.

Either way, once you have the jar:
4. Drop it into your Paper server's `plugins/` folder and restart.
5. `config.yml` is generated on first run in `plugins/RuinPlugin/` — edit sounds/balance
   there without recompiling anything.

Give yourself the item with:
```
/ruin
```
or give it to someone else:
```
/ruin <player>
```
(requires the `ruinmod.give` permission, defaults to op)

## Optional: the custom model/texture
`resourcepack/` is a standalone resource pack overlay - it retextures vanilla mace
items that carry Ruin's `custom_model_data` (20260816 by default, configurable in
`config.yml`) into the greatblade model, without needing any client-side mod. Zip the
*contents* of `resourcepack/` (so `pack.mcmeta` is at the top level of the zip) and
either host it as your server's resource pack or hand it to players manually. The
texture is a dark-metal/gold/red design generated to match the concept art you shared
earlier; open `assets/ruinmod/models/item/ruin.json` in Blockbench if you want to
refine the geometry further (no code needs to change either way, since the plugin only
ever sets `custom_model_data` — everything else is resource-pack-side).

If you skip the resource pack entirely, Ruin still works exactly as a normal (if
oddly labeled) vanilla mace visually — nothing about the plugin logic depends on it.

## What's implemented, mapped to your spec
- **Identity**: real `Material.MACE` stack + a `PersistentDataContainer` byte tag
  (`ruinmod:ruin_id`). Ordinary vanilla maces have no tag and are never touched by any
  listener - every check starts with `RuinItemFactory.isRuin(stack)`.
- **Vanilla mace behavior preserved**: nothing in this plugin overrides or replaces
  smash damage, knockback, fall-distance scaling, or Wind Burst - those are 100% Paper's
  own vanilla item-type logic. The plugin only *reads* damage events afterward.
- **Attack speed**: `ItemMeta#setAttributeModifiers()` fully replaces the item's
  attribute-modifiers component (rather than adding a second modifier on top of the
  mace's own), landing on exactly 1.6 - the same value Netherite Sword displays.
- **Enchants**: Density IV, Sharpness V, Wind Burst I applied via
  `addEnchant(..., ignoreLevelRestriction=true)`, which bypasses the "swords can't get
  mace-only enchants and vice versa" category check entirely - no data pack/tag hacking
  needed (that was necessary in the earlier Fabric-mod version, not here).
- **Chainbind**: only counts hits classified as a smash (`Player#getFallDistance()` past
  a configurable threshold while airborne - see `SmashDetector`, with a note in-code on
  swapping to a precise `DamageCause` if your Paper build exposes one). 4 consecutive
  smashes on the same target procs a 3s stun. Movement lock is pure event cancellation
  (`PlayerMoveEvent` / Paper's `EntityMoveEvent`) - no per-tick velocity fighting.
  Taking damage from anyone immediately resets your combo (`CombatListener`, checked on
  every `EntityDamageByEntityEvent` where you're the victim).
- **Wrath**: 3 consecutive *normal* (non-smash) hits grant 10s of forced "crit" (a
  1.5x damage modifier applied via `event.setDamage(DamageModifier.BASE, ...)`, which
  composes correctly with armor since it happens mid-pipeline rather than after) plus
  Blindness on every hit while active.
- **Combo bar**: rendered via `Player#sendActionBar` - the vanilla slot directly above
  the hotbar/XP bar. A per-player refresh task only runs while that player has a
  nonzero combo or active Wrath, and stops itself the instant both go idle.
- **Dash**: `PlayerSwapHandItemsEvent` (literally "the offhand key") is cancelled and
  replaced with a strafe-direction velocity burst, a bounded 6-tick particle trail task,
  and 4s of Invisibility. A 10s cooldown is tracked in a plain per-player map (no task
  needed to enforce it - just a timestamp comparison), with a single one-shot delayed
  task to ping "ready" when it clears.
- **Fire/lava immunity**: since `ItemMeta` has no "fireproof" flag, `FireImmunityListener`
  cancels combustion/fire damage specifically for the dropped Ruin item entity.
- **Cleanup**: `PlayerQuitEvent` clears every manager's per-player state so disconnected
  players don't leak map entries.
- **Performance**: the only repeating tasks in the whole plugin are (a) the bounded,
  self-cancelling stun-particle task per Chainbind proc, (b) the bounded 6-tick dash
  trail, and (c) the combo-bar refresh ticker that only exists while a player has
  active state. Nothing runs globally every tick.

## Things worth checking on your exact Paper build
- `Attribute.GENERIC_ATTACK_DAMAGE` / `GENERIC_ATTACK_SPEED`: Paper's `Attribute` enum
  mirrors Mojang's registry keys, which have shifted naming across 1.21.x snapshots. If
  these don't compile, check `org.bukkit.attribute.Attribute` in your API jar for the
  current names (likely just a `GENERIC_` prefix removed).
- `SmashDetector`'s fall-distance heuristic: swap it for an exact
  `EntityDamageEvent.DamageCause` check if your Paper version exposes a dedicated one
  for mace smashes - more precise than inferring from fall state.
- Enchantment level caps: `Enchantment.DENSITY` level 4 requested - vanilla's normal max
  is higher, so this should apply cleanly, but double check in-game if your server runs
  a datapack that changes enchant level caps.

## Project layout
```
pom.xml
src/main/java/net/ruinmod/plugin/
  RuinPlugin.java         wiring + /ruin command
  RuinKeys.java           PDC keys
  item/RuinItemFactory.java
  combat/                 ChainbindManager, WrathManager, CooldownManager, StunManager
  listeners/              CombatListener, ChainbindMovementListener, DashListener,
                           FireImmunityListener, CleanupListener
  hud/ComboBarService.java
  text/GradientText.java
  util/SmashDetector.java, SoundService.java
src/main/resources/
  plugin.yml, config.yml
resourcepack/              optional, standalone - see above
```
