# ElementGems 4.0.0

ElementGems is a Paper plugin for 24 offhand-bound elemental relics. Each relic has one passive, two unlockable active abilities and a Tier III ultimate. The 4.0 branch rebuilds the ability dispatcher around distinct elemental set-pieces rather than one shared effect pattern.

> **Status:** Java 25 / Paper 26.1.2 Maven build and JAR artifact upload pass on the `overhaul/4.0-rebuild` branch. This is not a claim that every visual, protection integration or PvP interaction has been verified on a live server. Use a staging server before promoting this branch to production.

## Build

- Java: 25
- Paper API: `26.1.2.build.74-stable`
- Build: `mvn --batch-mode --no-transfer-progress clean package`
- Output: `target/ElementGems.jar`

The GitHub Actions workflow builds pushes to `main` and `overhaul/**`, pull requests into `main`, and manual dispatches. It uploads an artifact named `ElementGems-JAR`.

## Install

1. Back up the current plugin JAR, plugin data folder and world.
2. Stop the server.
3. Put `ElementGems.jar` into the server's `plugins` directory.
4. Install the matching ElementGems resource pack that uses the `elementgems:gems/<gem>_t<tier>` item-model keys.
5. Start the server and inspect the console for the ElementGems startup message.
6. Test on a staging world before switching a live PvP world.

Do not replace a production JAR solely because the CI build passed. CI verifies compilation and packaging; it does not simulate a live PvP server.

## Player controls

| Command | Purpose |
|---|---|
| `/gems` | Open the field manual / command guide |
| `/gems menu` | Open the 24-relic archive |
| `/gems list` | List elemental relics |
| `/gems info <gem>` | Read an element's abilities and passive |
| `/gems status` | Inspect the active offhand relic, tier and Pristine |
| `/gems recipes` | View recipes available to your rank |
| `/ability 1` | Cast the Tier I ability |
| `/ability 2` | Cast the unlocked Tier II ability |
| `/ultimate` | Cast the unlocked Tier III ultimate |
| `/trust <player>` | Make your abilities ignore that player |
| `/trustlist` | Show trusted players |
| `/untrust <player>` | Remove a player from your trust list |
| `/toggle ability` | Toggle ability cast messages in chat |

Administrative commands require the ElementGems admin permission (default: OP): `/gem give`, `/gem allowance`, `/gem nocooldown` and `/gem reload`.

The gem must be in the player's offhand to activate abilities. The plugin prevents dropping gems. Survival players cannot store gems in containers; Creative players can. Crafting, armor and bundle slots remain restricted.

## Progression and combat

- Tier I: passive + Ability 1.
- First Upgrader: unlocks Ability 2 (Tier II).
- Second Upgrader: unlocks the ultimate (Tier III) and broadcasts the awakening title.
- A PvP death reduces Pristine by one. A Tier III death to another player drops an Upgrader and falls to Tier II; a second PvP death at Tier II drops another and falls to Tier I.
- Pristine ranges from -3 (broken) to +3. A broken gem cannot cast abilities. Repair Kit, Energy Bottle and Restoration Core have separate rules described in the item lore.
- Base cooldown targets: 30 seconds (mobility), 90 seconds (major), 240 seconds (ultimate). Positive Pristine improves cooldown recovery.
- Damage is calculated to target roughly 2 hearts for standard damaging hits and roughly 3.5–4 hearts for damaging ultimates against full Protection IV armor. Actual damage varies with other effects, enchantments, shields, server plugins and event modifiers. The 5-heart configured ceiling is a cap, not a promise that every ultimate deals that amount.
- Charge abilities show a boss-bar progress indicator. Changing or removing the offhand gem interrupts charging.

## Element archive

| Element | Ability 1 | Ability 2 | Ultimate | Passive identity |
|---|---|---|---|---|
| Tide | Riptide Rail | Undertow Well | Leviathan Breaker | Deep Current — underwater mobility and recovery |
| Gale | Jetstream Launch | Pressure Guillotine | Cyclone Engine | Slipstream — controlled descent |
| Terra | Kinetic Boulder | Bastion Rise | Faultline | Stonebound — grounded knockback resistance |
| Pyre | Emberwake | Furnace Line | Solar Crown | Fireproof Core — reduced burning |
| Alloy | Aegis Orbit | Railshot | Magnetar Cage | Reactive Plating — timed defensive parry |
| Wraith | Veilwalk | Soul Tether | Requiem Court | Afterimage — concealment after a heavy hit |
| Flora | Thorn Snare | Heartwood Bastion | Verdant Catacomb | Rooted Harvest — slow recovery on living ground |
| Rift | Riftstep | Exchange Gate | Event Horizon | Phase Recall — brief protection after pearl arrival |
| Chrono | Rewind Step | Second Hand Lock | Paradox Field | Tempo Theft — trims active cooldowns on a clean hit |
| Prism | Shard Relay | Refractive Bastion | Spectrum Cathedral | Refraction — timed projectile reversal |
| Mire | Sludge Mortar | Sinking Ground | Drowned Fen | Fen Strider — traversal across bog terrain |
| Magma | Molten Core | Caldera Charge | Volcanic Heart | Lavaheart — fire/lava protection |
| Cinder | Ashfall Cutter | Smoke Vanish | Pyroclastic Front | Ashen Lungs — clears blindness and darkness |
| Haze | Smoke Veil | Mirror Shift | Dead Air Maze | Still Mist — stationary crouch concealment |
| Glacier | Ice Needle | Permafrost Cocoon | Absolute Zero | Cold Blooded — slowness and freeze resistance |
| Crimson | Sanguine Thread | Heartbeat Rush | Red Eclipse | Blood Rebate — health recovery after a PvP elimination |
| Vapor | Vapor Slip | Dewguard | Whiteout Chamber | Soft Landing — reduced fall damage and landing momentum |
| Toxin | Venom Spike | Caustic Pool | Plague Engine | Venomous Edge — occasional venom on a confirmed melee hit |
| Phantom | Dread Pulse | Nightmare Cage | Endless Slumber | Dream Guard — resists disorientation |
| Volt | Arc Lock | Capacitor Beam | Thunderhead | Live Wire — sprint charge discharged on a melee hit |
| Orbit | Orbital Slam | Gravity Well | Black Hole | Mass Anchor — grounded knockback resistance |
| Eclipse | Umbral Fade | Nightglass Prison | Total Eclipse | Night Sovereign — darkness-powered precision strike |
| Echo | Resonance Ray | Bell Breaker | Catastrophic Resonance | Resonant Radar — directional hostile-player sonar |
| Decay | Rotseed | Parasite Harvest | Necrotic Orchard | Rotproof — wither resistance and a melee decay mark |

## Safety and compatibility notes

- Ability targets pass through the plugin's target-eligibility and trust checks.
- Temporary terrain is restored after its configured lifetime. The plugin checks supported claim protections and is configured to fail closed for unknown protection plugins rather than editing claimed terrain blindly.
- WorldGuard and GriefPrevention are the currently intended protection integrations. Other claim plugins need a dedicated adapter and should be tested before enabling destructive-looking terrain abilities on a public server.
- Concealment is implemented as player visibility hiding for other online players. Third-party vanish, spectator, replay, tab, name-tag or chat-format plugins can alter what clients see.
- Purple Tier III tab/display names are set by the plugin. A custom chat formatter may ignore the display name and require its own formatting integration.

## Staging test checklist

Before merging to `main`, test on the actual server version and with the actual plugin stack:

- Tier I / II / III unlock, awakening title, sound, tab name and chat name.
- All 24 passives, especially Flora (no launch/flight), Gale and the grounded knockback passives.
- Every ability animation from first frame to cleanup; check that temporary blocks restore even if the caster logs out or dies.
- Damage with full Protection IV armor, Resistance, Absorption, shields and region protection.
- Trusted players are unaffected by direct hits, area effects, tethers, pulls, cages and delayed explosions.
- Survival container blocking, Creative container storage, crafting/armor/bundle restrictions, death drops and reconnect.
- Charge cancellation, cooldowns, ability-chat toggle and command permissions.
- Compatibility with the server's actual protection, chat, vanish and combat plugins.

If a test fails, capture the server log around the ability and the exact gem / tier / Pristine / target armor / other active effects.