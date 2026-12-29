# Chaos Lucky Blocks (`chaoslucky`)

A complete, lag-free **Minecraft: Java Edition Fabric** mod featuring **3 Lucky Block variants**, **41 weighted outcomes** across four tiers, **6 custom guns**, **9 tactical gadgets**, **telegraphed deadly traps**, **2 custom bosses**, persistent progression, and the **Blade of Chaos** endgame PvP sword.

No Mixins required — built purely on Fabric API events and vanilla registries.

---

## NeoForge Direct Download (`v1.0.0-neoforge`)

No Fabric API required — native NeoForge build for **Minecraft 26.1 (26.1.x)**:

| Loader | Minecraft | Java | NeoForge | Direct JAR Download | ZIP Bundle |
|---|---|---|---|---|---|
| **NeoForge** | **26.1.x** (`[26.1,26.2)`) | 25 | `>=26.1.0-beta` | [chaoslucky-1.0.0+neoforge-26.1.jar](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0-neoforge/downloads/v1.0.0-neoforge/chaoslucky-1.0.0+neoforge-26.1.jar) | [neoforge-mc26.1.zip](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0-neoforge/downloads/v1.0.0-neoforge/chaoslucky-1.0.0-neoforge-mc26.1.zip) |

## Fabric Direct Downloads (`v1.0.0`)

Pick **only the single `.jar`** matching your Minecraft version and drop it into `.minecraft/mods/` alongside the matching **Fabric API** jar.

| Minecraft | Java | Fabric Loader | Fabric API | Direct JAR Download | ZIP Bundle |
|---|---|---|---|---|---|
| **26.4.1** | 25 | `>=0.20.1` | `>=0.170.1+26.4.1` | [chaoslucky-1.0.0+26.4.1.jar](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0+26.4.1.jar) | [mc26.4.1.zip](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0-mc26.4.1.zip) |
| **26.3** | 25 | `>=0.20.1` | `>=0.170.0+26.3` | [chaoslucky-1.0.0+26.3.jar](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0+26.3.jar) | [mc26.3.zip](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0-mc26.3.zip) |
| **26.1** | 25 | `>=0.20.1` | `>=0.145.1+26.1` | [chaoslucky-1.0.0+26.1.jar](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0+26.1.jar) | [mc26.1.zip](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0-mc26.1.zip) |
| **1.21.10** | 21 | `>=0.20.1` | `>=0.138.4+1.21.10` | [chaoslucky-1.0.0+1.21.10.jar](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0+1.21.10.jar) | [mc1.21.10.zip](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0-mc1.21.10.zip) |

- **All-in-one ZIP:** [chaoslucky-1.0.0-ALL-VERSIONS.zip](https://github.com/VASUBOSS99/chaos-lucky-blocks/raw/v1.0.0/downloads/v1.0.0/chaoslucky-1.0.0-ALL-VERSIONS.zip)

> If downloading a `.zip` bundle, unzip it first — Minecraft loads **`.jar`** files inside `mods/`, not `.zip` files.

---

## Features

### Lucky Blocks & Performance Architecture
- **3 Craftable Lucky Blocks:** `Chaos Lucky Block`, `Deadly Lucky Block`, `Jackpot Lucky Block` (dedicated creative tab, custom 16x16 pixel-art textures).
- **41 Weighted Outcomes** (JSON-configurable in `config/chaoslucky.json`):
  - **Super Nice / Jackpot (11):** Chaos Arsenal, God-Tier Netherite Armor, Chaos Totem, Loot Fountain, Supply Bunker, Guardian Squad, Buff Shower, Rare PvP Sword Cache, Tactical Gadget Kit, Treasure Spire, Netherite Stash.
  - **Wild / Funny Chaos (10):** Fireworks Launcher, Bouncy Slime Arena, Rainbow Sheep Rain, Moon Gravity Storm, Hyper Speed & Bonk Stick, Disco Light Beacon, Chicken Popcorn, Skyward Bounce Wave, Cake Party, Bouncy Slime Shower.
  - **Dangerous / High-Risk (10):** Armed Ambush, Lightning Ring Storm, Meteor Barrage, Lava Moat Ring, Fake Loot Trap Chest, **Chaos Warden Knight** mini-boss, Wither Raider Pack, Blaze Squad, Witch Coven, Cobweb Spider Trap.
  - **Deadly Traps (10, all with 1.0–1.5s sound + title + particle telegraphs):** Anvil Ceiling Rain, Obsidian Lava Cage, Iron TNT Drop Cage, Charged Creeper Ambush, Deep Spike Pit Trap, Rigged TNT Spiral, Deadly Arrow Volley Dome, Triple Smite Execution, Floor-Is-Lava Cage, Abyss Shatter Pit.
- **Zero-Freeze Main-Thread Architecture:**
  - `TickBudgetedBlockQueue` caps block edits per tick, skips unloaded chunks, protects bedrock/portals, and auto-restores temporary blocks (frost, slime arena, disco beacon, cages).
  - `TelegraphScheduler` handles trap warnings and fuses safely on the main thread with disconnect/unload cleanup.

### Guns, Ammo & Gadgets
- **6 Guns:** Lucky Pistol, Scatter Shotgun, Chaos SMG (full-auto), RPG Launcher (controlled explosions), Plasma Rifle (piercing beam, rechargeable), Freeze Ray (full-auto chill + temporary ice, rechargeable).
- **4 Craftable Ammo Types:** Light Ammo, Shotgun Shells, Rocket Ammo, Energy Cell.
- **9 Gadgets:** Grapple Hook, Cluster Bomb, Vortex Grenade, Freeze Grenade, Bounce Bomb, Knockback Cannon, Jetpack Boots, Chaos Totem, Combat Stim Injector.

### Progression, Finale Boss & PvP Swords
- Persistent per-player counter (`Lucky Progress: X / 25`, configurable).
- Reaching the milestone spawns the **Avatar of Chaos** (or delivers directly if `finaleMode = "beam"`) with a guaranteed **Blade of Chaos** drop.
- **Blade of Chaos:** Unbreakable, Right-Click **Dash Slash** (4s cd), Shift + Right-Click **Chaos Burst** (12s cd), combo bonus (up to x4), and siphon heal-on-kill (+4 HP + Speed II).
- **Bonus Rare Swords:** **Frostfang Katana** (Ice Blink) and **Thunder Edge** (Chain Bolt).

---

## Controls & Admin Commands
- **Right-Click (gun):** Fire (hold for Chaos SMG & Freeze Ray)
- **`R` key:** Reload gun
- **Hold Space (mid-air, Jetpack Boots equipped):** Vertical burst
- `/chaoslucky give <block|gun|gadget|sword> [player]`
- `/chaoslucky trigger <outcome_id>`
- `/chaoslucky list`
- `/chaoslucky progress set <count> [player]` / `/chaoslucky progress reset [player]`

## Config (`config/chaoslucky.json`)
Auto-generated on first launch with `maxBlockEditsPerTick`, `milestoneCount`, `finaleMode` (`"boss"`, `"beam"`, `"both"`), `rpgBlockDamage`, `meteorBlockDamage`, `tntBlockDamage`, `maxMobsPerOutcome`, `maxDropsPerOutcome`, `temporaryBlockTtlTicks`, `projectileTtlTicks`, `tierMultipliers`, `outcomeWeights`, and `disabledOutcomes`.

## Building from Source
Each folder (`neoforge-26.1/`, `mc-26.4.1/`, `mc-26.3/`, `mc-26.1/`, `mc-1.21.10/`) is a standalone Gradle project:
```bash
cd mc-26.4.1
./gradlew build
```
Use **Java 25** for building (the `mc-1.21.10` build emits Java 21 bytecode via `--release 21`).
