package com.elementalgems;

import net.kyori.adventure.text.Component;
import io.papermc.paper.event.player.PlayerFlowerPotManipulateEvent;
import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;
import io.papermc.paper.event.player.PlayerSwapWithEquipmentSlotEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.TileState;
import org.bukkit.block.Container;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.Vector;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.lang.reflect.Method;
import java.util.function.Consumer;

/**
 * ElementGems — 24 offhand-bound elemental relics with temporary terrain choreography.
 * Animated block displays are short-lived ability effects only; no gem/item orbits the player.
 */
public final class ElementalGemsPlugin extends JavaPlugin implements Listener, TabCompleter {

    private enum Utility { UPGRADER, ENERGY, TRADER, REPAIR, RESTORATION }

    private record Ability(String name, String description, String icon, int cooldown) { }
    private record Gem(String id, String name, int rgb, String symbol,
                       String auraPrimary, String auraSecondary,
                       Ability one, Ability two, Ability ultimate,
                       String passiveName, String passiveDescription,
                       String soundOne, String soundTwo, String soundUltimate) { }
    private record GemState(String id, int tier, int pristine, String token) { }
    private record Snapshot(Location location, double health, long at) { }
    private record TemporaryBlock(BlockState original, Material placed) { }

    private static final List<Gem> GEMS = List.of(
        gem("tide", "Tide", 0x25DFFF, "◈", "FALLING_WATER", "SPLASH",
            a("Riptide Rail", "Launch inside a focused water-current dash. A segmented prismarine breaker races beside you, sweeping targets off your line and dousing fire in its wake.", "➤", 35),
            a("Undertow Well", "Plant a rotating whirlpool at your aim point. Its layered water rings pull enemies toward the eye, hold them in a slow current, then release a final undertow shove.", "◎", 103),
            a("Leviathan Breaker", "A towering 5-block wall of blue ice and prismarine rolls forward as a real animated wave. It sweeps a wide lane, extinguishes flames and crashes enemies away at the crest.", "🌊", 273),
            "Deep Current", "While submerged, move quickly through water and slowly recover a little health after sustained time underwater.",
            "minecraft:entity.dolphin.splash", "minecraft:block.conduit.activate", "minecraft:entity.ender_dragon.flap"),
        gem("gale", "Gale", 0xEAF7FF, "✧", "CLOUD", "SMALL_GUST",
            a("Jetstream Launch", "Compress the air beneath your boots and blast upward. A ring of moving cloud-glass deflects incoming arrows and leaves you with controlled slow-falling momentum.", "⬆", 35),
            a("Pressure Guillotine", "Fire a razor-thin pressure front down a long lane. A travelling wall of calcite displays marks its path; targets are cut by the shock front and thrown clear.", "⌁", 103),
            a("Cyclone Engine", "A towering spiral of white glass blocks forms around the target zone. It lifts enemies through several rotating passes before collapsing them into a focused downburst.", "⟲", 273),
            "Slipstream", "A long fall briefly lets you steer and brake your descent; it never launches you or stacks jump effects.",
            "minecraft:entity.phantom.flap", "minecraft:entity.player.attack.sweep", "minecraft:entity.warden.sonic_boom"),
        gem("terra", "Terra", 0x7B673F, "▲", "BLOCK", "HAPPY_VILLAGER",
            a("Kinetic Boulder", "Tear a full stone boulder from the ground and launch it as a moving block projectile. The first enemy or wall it reaches takes the impact and a short knockback.", "◆", 35),
            a("Bastion Rise", "Raise a temporary 5-by-3 stone barricade in front of you. The wall physically blocks the lane, knocks back enemies caught in the rise and crumbles after its short lifetime.", "▥", 103),
            a("Faultline", "A jagged fault surges forward as deepslate plates erupt from the floor. Enemies on the rupture are launched, then struck by the final tectonic shockwave.", "⛰", 273),
            "Stonebound", "While grounded, horizontal knockback is strongly reduced, making you difficult to displace.",
            "minecraft:block.stone.hit", "minecraft:block.deepslate.break", "minecraft:entity.generic.explode"),
        gem("pyre", "Pyre", 0xFF6A16, "♨", "FLAME", "LAVA",
            a("Emberwake", "Dash through the fight as a molten streak. The ground you cross becomes temporary netherrack and magma for 12 seconds; enemies caught in the wake are scorched.", "➤", 35),
            a("Furnace Line", "Split the ground with a glowing molten seam. Netherrack plates appear first, then magma spines punch upward in sequence down the line, striking only when each vent erupts.", "♨", 103),
            a("Solar Crown", "A blazing magma core descends from overhead, ringed by rotating solar flares. It crashes into the battlefield, leaves a temporary magma crater and detonates in one high-impact solar shock.", "✹", 273),
            "Fireproof Core", "Burning fades rapidly, and fire-based terrain cannot keep you burning for long.",
            "minecraft:item.firecharge.use", "minecraft:entity.blaze.shoot", "minecraft:entity.generic.explode"),
        gem("alloy", "Alloy", 0xC7D1D8, "◇", "CRIT", "ELECTRIC_SPARK",
            a("Aegis Orbit", "Three heavy iron plates rotate around you for 6 seconds. The first incoming hit is sharply reduced; the plates then snap outward and repel nearby attackers.", "▣", 35),
            a("Railshot", "Fire a high-speed iron slug down your crosshair. The travelling iron block display punches through the first target and detonates in a tight metallic burst.", "✣", 103),
            a("Magnetar Cage", "A magnetic field drags enemies toward a chosen point and raises a temporary iron-bar cage around them. The cage collapses into a heavy metal slam.", "⛓", 273),
            "Reactive Plating", "Every 18 seconds, the first direct hit against you is reduced and answered by a metallic parry.",
            "minecraft:block.anvil.land", "minecraft:item.trident.throw", "minecraft:block.beacon.activate"),
        gem("wraith", "Wraith", 0x48D9D0, "☽", "SOUL_FIRE_FLAME", "SOUL",
            a("Veilwalk", "Disappear completely from other players: your model, armor, held items and particles are hidden. You phase several blocks forward and leave a brief soul gate behind.", "◌", 35),
            a("Soul Tether", "Bind the enemy under your crosshair to your life-force. For 5 seconds, a portion of damage you take is echoed into the tethered target while you gain a short speed surge.", "⌁", 103),
            a("Requiem Court", "Spectral pylons rise around the target area and three hunting wisps strike in sequence. Each successful hit returns a small amount of health to you.", "☠", 273),
            "Afterimage", "A heavy confirmed hit briefly hides your full character, armor and held items to help you break line of sight.",
            "minecraft:entity.allay.ambient_with_item", "minecraft:entity.ghast.scream", "minecraft:entity.evoker.prepare_summon"),
        gem("flora", "Flora", 0xF58BCB, "❀", "CHERRY_LEAVES", "HAPPY_VILLAGER",
            a("Thorn Snare", "A thorn root erupts beneath your target and locks their feet. The ground blooms into a temporary moss-and-root patch that slows anyone crossing it.", "❧", 35),
            a("Heartwood Bastion", "A living wall of temporary logs and leaves grows in front of you. Allies behind it are restored while enemies touching the thorns are pushed away.", "♧", 103),
            a("Verdant Catacomb", "A ring of roots and leaves rises into a temporary thorn garden. Enemies are rooted and cut by thorn lashes; allies standing within the grove are healed.", "✿", 273),
            "Rooted Harvest", "Standing still on living ground slowly restores a small amount of health. It never grants jump boost or launches anyone.",
            "minecraft:block.azalea.break", "minecraft:block.roots.place", "minecraft:block.beehive.shear"),
        gem("rift", "Rift", 0x9C42E8, "⟡", "PORTAL", "REVERSE_PORTAL",
            a("Riftstep", "Tear open a violet doorway and blink up to 12 blocks along your sightline. A pair of rotating purple-glass frames marks your departure and arrival points.", "⟡", 35),
            a("Exchange Gate", "Lock the enemy under your crosshair and exchange positions in a snapping two-way rift. Both endpoints flare and the target is briefly slowed.", "⇄", 103),
            a("Event Horizon", "Open a true visual singularity: an obsidian core with orbiting void blocks. Nearby enemies are pulled into its center before the hole implodes in a final burst.", "◉", 273),
            "Phase Recall", "An ender-pearl landing briefly protects you from the fall and impact that normally follow a risky teleport.",
            "minecraft:block.portal.travel", "minecraft:entity.enderman.teleport", "minecraft:entity.warden.sonic_boom"),
        gem("chrono", "Chrono", 0xE7C65B, "◷", "ENCHANT", "END_ROD",
            a("Rewind Step", "Rewind your position and health to a recent snapshot from the last few seconds. A golden clock-ring marks the point you left and the point you return to.", "↶", 35),
            a("Second Hand Lock", "Trap the target in a short-lived golden stasis frame. Their movement and attack timing are suppressed while the clockwork cage holds them in place.", "⌛", 103),
            a("Paradox Field", "A large time-dome records enemies inside it, suspends their movement for several seconds, then snaps them back to their recorded positions in a final temporal pulse.", "◷", 273),
            "Tempo Theft", "A clean melee hit trims a small amount from your active gem cooldowns, with a strict interval between steals.",
            "minecraft:block.note_block.chime", "minecraft:block.amethyst_block.chime", "minecraft:block.conduit.deactivate"),
        gem("prism", "Prism", 0xD77BFF, "✧", "END_ROD", "WITCH",
            a("Shard Relay", "Charge a crystal focus, then launch six amethyst shards in a staggered volley. Each shard bends toward your marked target and the final shard bursts into splinters.", "✦", 35),
            a("Refractive Bastion", "A faceted amethyst shell forms around you and absorbs incoming pressure. When its protection ends, the crystal shell fractures outward and knocks nearby enemies back.", "⬡", 103),
            a("Spectrum Cathedral", "Crystal spires erupt at several points around the arena. They connect in a bright lattice, then detonate one by one in focused shard bursts.", "✧", 273),
            "Refraction", "A timed crystal guard reverses the first incoming projectile and then needs time to reform.",
            "minecraft:block.amethyst_block.break", "minecraft:block.glass.break", "minecraft:entity.ender_dragon.growl"),
        gem("mire", "Mire", 0x60452E, "◍", "FALLING_DUST", "BUBBLE",
            a("Sludge Mortar", "Launch a heavy animated mud glob. It splashes on impact and leaves a temporary mud crater that drags down anyone who crosses it.", "●", 35),
            a("Sinking Ground", "The earth beneath a chosen area becomes a temporary mudflat. Enemies sink into the mire, are pulled toward its center and struggle to sprint out.", "〰", 103),
            a("Drowned Fen", "A wide patch of ground turns into a temporary fen of mud and rooted dirt. The bog draws enemies inward in repeated pulses before a final sinking surge.", "◉", 273),
            "Fen Strider", "Mud, soul sand and powder snow no longer apply their usual movement penalty while your gem is active.",
            "minecraft:block.mud.place", "minecraft:block.bubble_column.upwards_ambient", "minecraft:entity.slime.squish"),
        gem("magma", "Magma", 0xFF5A12, "♨", "DRIPPING_LAVA", "SMOKE",
            a("Molten Core", "Hurl a glowing magma block projectile. On impact it bursts into molten fragments, burns nearby enemies and scars the floor with a short-lived hot patch.", "●", 35),
            a("Caldera Charge", "Build pressure behind a visible charge bar, then release a line of magma vents. Netherrack scars appear first; each magma spine erupts in sequence after the charge completes.", "⬟", 103),
            a("Volcanic Heart", "A volcanic vent field opens around your target point. Basalt spires rise, magma plates spread for 12 seconds and several geysers erupt beneath enemies.", "▲", 273),
            "Lavaheart", "Contact with lava or magma clears burning and grants a brief fireproof window.",
            "minecraft:block.lava.pop", "minecraft:item.firecharge.use", "minecraft:entity.generic.explode"),
        gem("cinder", "Cinder", 0xA6A6A6, "☄", "ASH", "WHITE_ASH",
            a("Ashfall Cutter", "Fan three razor-edged blackstone shards down your crosshair. Each shard travels as a distinct moving blade; the first clean collision cuts once and scatters ash.", "☄", 35),
            a("Smoke Vanish", "Dissolve into ash and become fully hidden from other players, including armor and held items. Reappear at a nearby shadow point with a short speed burst.", "↝", 103),
            a("Pyroclastic Front", "A broad moving curtain of basalt and blackstone sweeps across the arena. Enemies caught inside are scorched, blinded and driven out of the ash front.", "☁", 273),
            "Ashen Lungs", "Blindness and darkness are cleared quickly, so smoke-based control cannot hold your vision.",
            "minecraft:block.fire.extinguish", "minecraft:block.campfire.crackle", "minecraft:entity.blaze.ambient"),
        gem("haze", "Haze", 0xA6A6B8, "☁", "CAMPFIRE_COSY_SMOKE", "LARGE_SMOKE",
            a("Smoke Veil", "Deploy a real screen of pale glass-like smoke panels, then vanish completely from other players for a brief reposition. Your armor and held items disappear with you.", "☁", 35),
            a("Mirror Shift", "Place a departure mirror and a second mirror at your escape point. You blink between them, leaving two temporary translucent screens that break line of sight.", "◉", 103),
            a("Dead Air Maze", "Raise a temporary maze of translucent grey panels across a wide area. Enemies are slowed and disoriented inside while you move unseen through the smoke.", "☷", 273),
            "Still Mist", "Crouch in place to dissolve from view for a short concealment window. Its separate recovery prevents repeated vanish chaining.",
            "minecraft:block.fire.ambient", "minecraft:entity.phantom.ambient", "minecraft:entity.illusioner.mirror_move"),
        gem("glacier", "Glacier", 0xBDEEFF, "❄", "SNOWFLAKE", "END_ROD",
            a("Ice Needle", "Launch a compact packed-ice projectile that freezes the first target it touches. A sharp crystal shell forms around the impact point and cracks away moments later.", "❄", 35),
            a("Permafrost Cocoon", "Encapsulate yourself in a temporary packed-ice cocoon. You are heavily protected and healed while inside; the shell melts away after a short defensive window.", "▱", 103),
            a("Absolute Zero", "Flash-freeze enemies in a broad radius inside visible ice prisons. The shells hold them in place, then shatter together in a focused frost burst.", "✥", 273),
            "Cold Blooded", "Slowness is shaken off and freeze damage is reduced; no repeated speed potion is applied.",
            "minecraft:block.glass.hit", "minecraft:block.powder_snow.step", "minecraft:block.glass.break"),
        gem("crimson", "Crimson", 0xB51235, "♥", "DAMAGE_INDICATOR", "DRIPPING_WATER",
            a("Sanguine Thread", "A blood-red tether stays visibly attached for four heartbeats. Each pulse lands one deliberate impact and returns a small portion of the target's vitality to you.", "♥", 35),
            a("Heartbeat Rush", "Enter a combat rhythm: your next melee hit is empowered with a wound effect, while a short regeneration surge keeps you fighting.", "†", 103),
            a("Red Eclipse", "A crimson field blooms around you. Your strikes gain lifesteal and nearby enemies are marked by a blood-moon pulse before the field detonates.", "☾", 273),
            "Blood Rebate", "A player elimination restores a limited amount of health once per cooldown, rewarding a confirmed finish.",
            "minecraft:entity.player.hurt", "minecraft:entity.wither.shoot", "minecraft:entity.wither.ambient"),
        gem("vapor", "Vapor", 0xB8E9F5, "≈", "CLOUD", "WHITE_ASH",
            a("Vapor Slip", "Burst into mist and dash through a short lane. You are fully concealed from other players during the slip, including armor and held items.", "≈", 35),
            a("Dewguard", "Four pale-blue glass plates rotate close around you as a moving guard. The mist clears flames, restores a little health and softens the next incoming hit.", "❋", 103),
            a("Whiteout Chamber", "A long corridor of moving fog-panels closes the enemy's escape lanes. The walls push intruders outward while you disappear completely and reposition through the whiteout.", "☁", 273),
            "Soft Landing", "Fall damage is reduced, and a hard landing converts a little impact into forward momentum.",
            "minecraft:entity.breeze.idle_air", "minecraft:block.campfire.crackle", "minecraft:entity.phantom.flap"),
        gem("toxin", "Toxin", 0xA3F02B, "☣", "ENTITY_EFFECT", "BUBBLE",
            a("Venom Spike", "Fire a fast green slime-core projectile that bursts on contact. The target is poisoned and their armor is corroded by the caustic splash.", "☣", 35),
            a("Caustic Pool", "Flood a patch of ground with a lime-green acid slick. The surface bubbles and splashes on contact, delivering one clear caustic hit and a short venom mark.", "●", 103),
            a("Plague Engine", "Raise a ring of toxic vents across a broad acid field. Each vent telegraphs, erupts as a moving slime-core spire and leaves a final spreading venom bloom.", "☠", 273),
            "Venomous Edge", "A confirmed melee hit occasionally adds a venom wound and a small damage bonus, never a random poison tick at range.",
            "minecraft:entity.slime.squish", "minecraft:entity.warden.attack_impact", "minecraft:entity.wither.spawn"),
        gem("phantom", "Phantom", 0xC6A0FF, "☾", "WITCH", "ENCHANT",
            a("Dread Pulse", "A compressed cone of violet pressure bursts from your hand. Five nightmare shards flare at the focus; enemies caught in the cone take one impact and are thrown off their line.", "☾", 35),
            a("Nightmare Cage", "Lock one target inside a temporary purple-glass prison. Their movement is held by a server-side stasis lock until the glass fractures.", "↯", 103),
            a("Endless Slumber", "Several nightmare cages rise around nearby enemies at once. They hold briefly, then fracture together in a psychic detonation.", "✧", 273),
            "Dream Guard", "Nausea and darkness are cleared quickly; the passive is defensive and never grants random Strength or Speed.",
            "minecraft:entity.warden.sonic_boom", "minecraft:entity.illusioner.cast_spell", "minecraft:entity.ghast.scream"),
        gem("volt", "Volt", 0xFFF05A, "ϟ", "ELECTRIC_SPARK", "CRIT",
            a("Arc Lock", "Snap a bolt of lightning onto the target under your crosshair. The current chains to nearby enemies and briefly locks their movement.", "ϟ", 35),
            a("Capacitor Beam", "Build a visible five-part charge bar, then release a piercing golden beam down your crosshair. The beam strikes each target in its lane once and throws them off line.", "➤", 103),
            a("Thunderhead", "Call a storm of lightning pylons around the target zone. Each strike is telegraphed by a rising yellow rod before the bolt lands.", "ϟ", 273),
            "Live Wire", "Sprinting builds up to five visible charges; your next confirmed melee hit discharges them in a lightning strike.",
            "minecraft:entity.lightning_bolt.impact", "minecraft:entity.lightning_bolt.thunder", "minecraft:entity.ender_dragon.flap"),
        gem("orbit", "Orbit", 0x7134B8, "◎", "REVERSE_PORTAL", "PORTAL",
            a("Orbital Slam", "Lift the target into a tight orbit, suspend them for a heartbeat, then drive them straight into the ground with a crushing impact.", "↟", 35),
            a("Gravity Well", "Three dark blocks orbit around you as a gravity field pulls enemies inward. The orbiting mass then flings them away from the center.", "⊙", 103),
            a("Black Hole", "Create a dark event horizon with a visible obsidian core and rotating debris. It drags enemies toward its center, compresses them, then implodes.", "◉", 273),
            "Mass Anchor", "While grounded, knockback is strongly dampened. It gives no free damage or random potion effects.",
            "minecraft:block.beacon.power_select", "minecraft:entity.generic.explode", "minecraft:block.end_portal.spawn"),
        gem("eclipse", "Eclipse", 0x17121F, "◐", "SQUID_INK", "REVERSE_PORTAL",
            a("Umbral Fade", "Melt into a shadow pool and become completely hidden from other players, including armor and held items. Reappear several blocks forward with a burst of speed.", "◐", 35),
            a("Nightglass Prison", "Black-glass tendrils rise into a temporary cage around your target. The darkness binds their feet and blocks their escape for a short duration.", "⛓", 103),
            a("Total Eclipse", "A dome of dark glass closes over the arena. You blink between marked enemies from behind while the eclipse field suppresses their movement.", "◑", 273),
            "Night Sovereign", "Your first clean strike while it is genuinely dark gains a controlled bonus, then the passive has a recovery.",
            "minecraft:entity.enderman.stare", "minecraft:entity.wither.ambient", "minecraft:entity.ender_dragon.growl"),
        gem("echo", "Echo", 0x39C9B6, "≋", "SCULK_SOUL", "SONIC_BOOM",
            a("Resonance Ray", "Charge a focused sonic tone, then release a razor-straight sonic lance down your crosshair. The beam hits targets in the lane with a single concussive impact and visible quartz resonance.", "≋", 35),
            a("Bell Breaker", "A huge resonant bell-ring expands from your position. It repels enemies, reverses nearby projectiles and briefly disrupts shields and attacks.", "♢", 103),
            a("Catastrophic Resonance", "Four visible shock rings expand in sequence, each formed by a moving ring of stone displays. The final resonance detonates beneath every target caught in the wave.", "◉", 273),
            "Resonant Radar", "A directional sonar ping reports the nearest hostile player's bearing and distance without outlining them.",
            "minecraft:block.note_block.bell", "minecraft:block.bell.use", "minecraft:entity.warden.sonic_boom"),
        gem("decay", "Decay", 0x59405D, "✥", "SPORE_BLOSSOM_AIR", "ASH",
            a("Rotseed", "Plant a visible rotseed beneath your feet. A mycelium stain blooms outward and releases one immediate spore burst against enemies caught in the patch.", "✥", 35),
            a("Parasite Harvest", "A visible ash-thread parasite latches onto one target. Four timed impacts travel down the tether, then leave a brief wither mark while returning stolen vitality to you.", "⌁", 103),
            a("Necrotic Orchard", "A dead grove of mycelium and roots spreads through the arena. Enemies are trapped in its briar cages and withered by a final necrotic bloom.", "✥", 273),
            "Rotproof", "Wither is cleared quickly, and a confirmed melee hit occasionally leaves a short decay mark.",
            "minecraft:block.spore_blossom.big", "minecraft:entity.wither.ambient", "minecraft:block.sculk.spread")
    );

    private final Map<String, Long> cooldownUntil = new HashMap<>();
    private final Map<UUID, Deque<Snapshot>> history = new HashMap<>();
    private final Map<UUID, Long> phaseUntil = new HashMap<>();
    private final Map<UUID, Long> guardUntil = new HashMap<>();
    private final Map<UUID, UUID> soulTethers = new HashMap<>();
    private final Map<UUID, Long> soulTetherUntil = new HashMap<>();
    private final Map<UUID, Long> bloodFrenzyUntil = new HashMap<>();
    private final Map<UUID, Long> bloodPriceReady = new HashMap<>();
    private final Map<UUID, Long> afterimageReady = new HashMap<>();
    private final Map<UUID, Long> prismDeflectReady = new HashMap<>();
    private final Set<UUID> empoweredHits = new HashSet<>();
    private final Map<UUID, ItemStack> pendingGemReturns = new HashMap<>();
    private final Set<UUID> noCooldown = new HashSet<>();
    private final Map<Location, TemporaryBlock> temporaryBlocks = new HashMap<>();
    private final Set<BlockDisplay> activeDisplays = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Long> concealedUntil = new HashMap<>();
    private final Map<UUID, BukkitTask> chargeTasks = new HashMap<>();
    private final Map<UUID, BossBar> chargeBars = new HashMap<>();
    private final Map<UUID, Long> globalAbilityReady = new HashMap<>();
    private final Set<UUID> abilityChatEnabled = new HashSet<>();
    private final Map<String, Long> passiveCooldowns = new HashMap<>();
    private final Map<UUID, Long> movementLockUntil = new HashMap<>();
    private final Map<UUID, Integer> voltCharge = new HashMap<>();

    private NamespacedKey gemIdKey, tierKey, pristineKey, tokenKey, utilityKey;
    private long ticks;

    private static Ability a(String name, String description, String icon, int cooldown) {
        int balancedCooldown = cooldown >= 200 ? 240 : cooldown >= 60 ? 90 : 30;
        return new Ability(name, description, icon, balancedCooldown);
    }
    private static Gem gem(String id, String name, int rgb, String symbol, String a1, String a2,
                           Ability one, Ability two, Ability ultimate, String passiveName,
                           String passiveDescription, String s1, String s2, String su) {
        return new Gem(id, name, rgb, symbol, a1, a2, one, two, ultimate,
            passiveName, passiveDescription, s1, s2, su);
    }

    @Override public void onEnable() {
        saveDefaultConfig();
        gemIdKey = new NamespacedKey(this, "gem_id");
        tierKey = new NamespacedKey(this, "gem_tier");
        pristineKey = new NamespacedKey(this, "gem_pristine");
        tokenKey = new NamespacedKey(this, "gem_token");
        utilityKey = new NamespacedKey(this, "utility_item");
        registerRecipes();
        Objects.requireNonNull(getCommand("gem"), "gem command missing from plugin.yml").setExecutor(this);
        Objects.requireNonNull(getCommand("gem"), "gem command missing from plugin.yml").setTabCompleter(this);
        Objects.requireNonNull(getCommand("ability"), "ability command missing from plugin.yml").setExecutor(this);
        Objects.requireNonNull(getCommand("ultimate"), "ultimate command missing from plugin.yml").setExecutor(this);
        for (String command : List.of("trust", "trustlist", "untrust", "toggle")) {
            if (getCommand(command) != null) {
                getCommand(command).setExecutor(this);
                getCommand(command).setTabCompleter(this);
            }
        }
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::tickPlayers, 1L, 2L);
        getLogger().info("ElementGems 4.0 loaded: 24 element-specific ability suites, distinct passives, protected terrain and PvP progression.");
    }

    @Override public void onDisable() {
        cooldownUntil.clear();
        history.clear();
        passiveCooldowns.clear();
        movementLockUntil.clear();
        phaseUntil.clear();
        guardUntil.clear();
        soulTethers.clear();
        soulTetherUntil.clear();
        bloodFrenzyUntil.clear();
        voltCharge.clear();
        pendingGemReturns.clear();
        for (BukkitTask task : chargeTasks.values()) task.cancel();
        chargeTasks.clear();
        for (BossBar bar : chargeBars.values()) bar.removeAll();
        chargeBars.clear();
        for (BlockDisplay display : new ArrayList<>(activeDisplays)) if (display.isValid()) display.remove();
        activeDisplays.clear();
        restoreAllTemporaryBlocks();
        for (UUID id : new HashSet<>(concealedUntil.keySet())) {
            Player hidden = Bukkit.getPlayer(id);
            if (hidden != null) for (Player viewer : Bukkit.getOnlinePlayers()) if (viewer != hidden) viewer.showPlayer(this, hidden);
        }
        concealedUntil.clear();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String root = command.getName().toLowerCase(Locale.ROOT);
        if (root.equals("ability")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            if (args.length != 1 || !(args[0].equals("1") || args[0].equals("2"))) {
                p.sendMessage(Component.text("Usage: /ability <1|2>", NamedTextColor.YELLOW)); return true;
            }
            cast(p, Integer.parseInt(args[0]));
            return true;
        }
        if (root.equals("ultimate")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            cast(p, 3);
            return true;
        }
        if (root.equals("trust")) return trustCommand(sender, args, false);
        if (root.equals("trustlist")) return trustCommand(sender, args, true);
        if (root.equals("untrust")) return untrustCommand(sender, args);
        if (root.equals("toggle")) return toggleCommand(sender, args);
        return gemCommand(sender, args);
    }

    private boolean gemCommand(CommandSender sender, String[] args) {
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) { sendCommandGuide(sender); return true; }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("menu")) {
            if (sender instanceof Player p) openGemMenu(p); else sender.sendMessage("Players only.");
            return true;
        }
        if (sub.equals("list")) {
            sender.sendMessage(Component.text("✦ THE 24 ELEMENT GEMS ✦", NamedTextColor.AQUA, TextDecoration.BOLD));
            for (int start = 0; start < GEMS.size(); start += 6) {
                List<Component> row = new ArrayList<>();
                for (Gem g : GEMS.subList(start, Math.min(start + 6, GEMS.size())))
                    row.add(Component.text(g.symbol() + " " + g.name(), TextColor.color(g.rgb())));
                sender.sendMessage(Component.empty().append(row.stream().reduce(Component.empty(), (a, b) -> a.append(b).append(Component.text("   ", NamedTextColor.DARK_GRAY)))));
            }
            return true;
        }
        if (sub.equals("info") && args.length >= 2) {
            Gem g = findGem(args[1]);
            if (g == null) sender.sendMessage(Component.text("Unknown gem. Use /gems list.", NamedTextColor.RED));
            else if (sender instanceof Player p) openGemDetails(p, g);
            else sendGemInfo(sender, g);
            return true;
        }
        if (sub.equals("trust")) return trustCommand(sender, args.length >= 2 ? new String[]{args[1]} : new String[0], false);
        if (sub.equals("trustlist")) return trustCommand(sender, new String[0], true);
        if (sub.equals("untrust")) return untrustCommand(sender, args.length >= 2 ? new String[]{args[1]} : new String[0]);
        if (sub.equals("toggle")) return toggleCommand(sender, args.length >= 2 ? new String[]{args[1]} : new String[0]);
        if (sub.equals("status")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            GemState state = activeGem(p);
            if (state == null) { p.sendMessage(Component.text("Place one Element Gem in your offhand to activate it.", NamedTextColor.YELLOW)); return true; }
            Gem g = findGem(state.id());
            p.sendMessage(Component.text(g.symbol() + " " + g.name() + "  •  Tier " + roman(state.tier()) + "  •  Pristine " + state.pristine(), TextColor.color(g.rgb())));
            p.sendMessage(Component.text("Passive: " + g.passiveName() + " — " + g.passiveDescription(), NamedTextColor.GRAY));
            return true;
        }
        if (sub.equals("give")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            if (args.length < 2) { sender.sendMessage(Component.text("Usage: /gem give <gem> [player]", NamedTextColor.YELLOW)); return true; }
            Gem g = findGem(args[1]);
            if (g == null) { sender.sendMessage(Component.text("Unknown gem. Use /gems list.", NamedTextColor.RED)); return true; }
            Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : (sender instanceof Player p ? p : null);
            if (target == null) { sender.sendMessage(Component.text("Specify an online player.", NamedTextColor.YELLOW)); return true; }
            if (countGems(target) >= gemLimit(target.getUniqueId())) {
                sender.sendMessage(Component.text(target.getName() + " has reached their gem carry limit. Use /gem allowance first.", NamedTextColor.RED)); return true;
            }
            give(target, makeGem(g, 1, 0, UUID.randomUUID().toString()));
            sender.sendMessage(Component.text("✦ Gave " + g.name() + " to " + target.getName() + ".", TextColor.color(g.rgb())));
            return true;
        }
        if (sub.equals("allowance")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            if (args.length != 3) { sender.sendMessage(Component.text("Usage: /gem allowance <player> <number>", NamedTextColor.YELLOW)); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            int limit;
            try { limit = Integer.parseInt(args[2]); } catch (NumberFormatException ex) { limit = -1; }
            if (target == null || limit < 1 || limit > 24) { sender.sendMessage(Component.text("Player must be online; limit must be 1–24.", NamedTextColor.RED)); return true; }
            getConfig().set("limits." + target.getUniqueId(), limit);
            saveConfig();
            sender.sendMessage(Component.text("Set " + target.getName() + "'s gem carry limit to " + limit + ".", NamedTextColor.GREEN));
            target.sendMessage(Component.text("Your gem carry limit is now " + limit + ".", NamedTextColor.AQUA));
            return true;
        }
        if (sub.equals("nocooldown")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            if (args.length != 3) { sender.sendMessage(Component.text("Usage: /gem nocooldown <player> <on|off>", NamedTextColor.YELLOW)); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            boolean enable = args[2].equalsIgnoreCase("on") || args[2].equalsIgnoreCase("true");
            if (target == null || !(enable || args[2].equalsIgnoreCase("off") || args[2].equalsIgnoreCase("false"))) {
                sender.sendMessage(Component.text("Player must be online; choose on or off.", NamedTextColor.RED)); return true;
            }
            if (enable) noCooldown.add(target.getUniqueId()); else noCooldown.remove(target.getUniqueId());
            sender.sendMessage(Component.text("No-cooldown " + (enable ? "enabled" : "disabled") + " for " + target.getName() + ".", NamedTextColor.GREEN));
            return true;
        }
        if (sub.equals("recipes")) { sendRecipes(sender); return true; }
        if (sub.equals("reload")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            reloadConfig(); sender.sendMessage(Component.text("ElementGems configuration reloaded.", NamedTextColor.GREEN)); return true;
        }
        sender.sendMessage(Component.text("Unknown command. Use /gems for the command guide.", NamedTextColor.RED));
        return true;
    }

    private void sendCommandGuide(CommandSender sender) {
        sender.sendMessage(Component.text("╔══════════════════════════════════════════╗", NamedTextColor.DARK_PURPLE));
        sender.sendMessage(Component.text("  ✦  ELEMENTGEMS  /  FIELD MANUAL", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        sender.sendMessage(Component.text("  24 RELICS   •   24 PASSIVES   •   72 POWERS", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("╚══════════════════════════════════════════╝", NamedTextColor.DARK_PURPLE));

        sender.sendMessage(Component.text("01  /  EQUIP & CAST", NamedTextColor.AQUA, TextDecoration.BOLD));
        commandLine(sender, "Ⅰ", "/ability 1", "Cast your first ability.", NamedTextColor.GREEN);
        commandLine(sender, "Ⅱ", "/ability 2", "Cast your unlocked second ability.", NamedTextColor.GREEN);
        commandLine(sender, "✹", "/ultimate", "Cast your unlocked Tier III ultimate.", NamedTextColor.LIGHT_PURPLE);

        sender.sendMessage(Component.text("02  /  CODEX & STATUS", NamedTextColor.AQUA, TextDecoration.BOLD));
        commandLine(sender, "✦", "/gems", "Open this command field manual.", NamedTextColor.AQUA);
        commandLine(sender, "▣", "/gems menu", "Open the 24-relic archive.", NamedTextColor.AQUA);
        commandLine(sender, "◇", "/gems list", "List all elemental relics.", NamedTextColor.AQUA);
        commandLine(sender, "⌕", "/gems info <gem>", "Read powers, passive and combat role.", NamedTextColor.AQUA);
        commandLine(sender, "◉", "/gems status", "Inspect offhand gem, tier and Pristine.", NamedTextColor.AQUA);
        commandLine(sender, "⚒", "/gems recipes", "View recipes available to your rank.", NamedTextColor.AQUA);

        sender.sendMessage(Component.text("03  /  ALLY PROTECTION", NamedTextColor.GREEN, TextDecoration.BOLD));
        commandLine(sender, "♧", "/trust <player>", "Your abilities cannot affect this player.", NamedTextColor.GREEN);
        commandLine(sender, "♧", "/trustlist", "Show everyone on your trust list.", NamedTextColor.GREEN);
        commandLine(sender, "♧", "/untrust <player>", "Remove a player from your trust list.", NamedTextColor.GREEN);
        commandLine(sender, "◌", "/toggle ability", "Hide or restore cast announcements in chat.", NamedTextColor.GREEN);

        sender.sendMessage(Component.text("04  /  OPERATOR TOOLS", NamedTextColor.GOLD, TextDecoration.BOLD));
        adminCommandLine(sender, "/gem give <gem> [player]", "Create a Tier I elemental relic.");
        adminCommandLine(sender, "/gem allowance <player> <number>", "Set a player's maximum gem count.");
        adminCommandLine(sender, "/gem nocooldown <player> <on|off>", "Toggle a player's cooldown bypass.");
        adminCommandLine(sender, "/gem reload", "Reload plugin configuration.");

        sender.sendMessage(Component.text("05  /  COMBAT RULES", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        sender.sendMessage(Component.text("30s  MOBILITY     /     90s  MAJOR     /     240s  ULTIMATE", NamedTextColor.WHITE, TextDecoration.BOLD));
        sender.sendMessage(Component.text("+Pristine lowers cooldowns.  −3 BROKEN disables abilities.", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Gem must stay in your OFFHAND. Survival container storage is blocked; Creative storage is allowed.", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("Use /gems info <gem> to inspect a power before choosing it.", NamedTextColor.DARK_GRAY));
    }

        private void commandLine(CommandSender sender, String icon, String syntax, String description, NamedTextColor color) {
        sender.sendMessage(Component.text(icon + "  " + syntax, color)
            .append(Component.text("  — " + description, NamedTextColor.GRAY)));
    }
    private void adminCommandLine(CommandSender sender, String syntax, String description) {
        sender.sendMessage(Component.text(isAdmin(sender) ? "◆  " : "🔒  ", NamedTextColor.GOLD)
            .append(Component.text(syntax, isAdmin(sender) ? NamedTextColor.YELLOW : NamedTextColor.DARK_GRAY))
            .append(Component.text("  — " + description, NamedTextColor.GRAY)));
    }

    private void sendGemInfo(CommandSender sender, Gem g) {
        sender.sendMessage(Component.text(g.symbol() + " " + g.name().toUpperCase(Locale.ROOT), TextColor.color(g.rgb()), TextDecoration.BOLD));
        sender.sendMessage(Component.text("Passive — " + g.passiveName() + ": " + g.passiveDescription(), NamedTextColor.GRAY));
        sender.sendMessage(Component.text("I  " + g.one().name() + " — " + g.one().description(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("II  " + g.two().name() + " — " + g.two().description(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("✹  " + g.ultimate().name() + " — " + g.ultimate().description(), NamedTextColor.LIGHT_PURPLE));
    }

    private void sendRecipes(CommandSender sender) {
        sender.sendMessage(Component.text("⚒  ELEMENTGEMS FORGE", NamedTextColor.AQUA, TextDecoration.BOLD));
        recipeLine(sender, "Energy Bottle", "8 Glowstone Dust surrounding a Glass Bottle", NamedTextColor.YELLOW);
        recipeLine(sender, "Repair Kit", "Iron Ingots surrounding an Amethyst Shard", NamedTextColor.YELLOW);
        recipeLine(sender, "Restoration Core", "Echo Shards + Netherite + Totem of Undying", NamedTextColor.LIGHT_PURPLE);
        recipeLine(sender, "Trader Token", "Emeralds + Paper + Lectern + Bell", NamedTextColor.GREEN);
        if (isAdmin(sender)) recipeLine(sender, "Ability Upgrader", "Diamonds + Amethyst Shards + Ender Eye (OP recipe visibility)", NamedTextColor.GOLD);
        else sender.sendMessage(Component.text("🔒  Ability Upgrader recipe — hidden from non-operators.", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("Hold a utility item in your main hand and the gem to modify in your offhand, then right-click.", NamedTextColor.GRAY));
    }
    private void recipeLine(CommandSender sender, String name, String recipe, NamedTextColor color) {
        sender.sendMessage(Component.text("✦ " + name + "  ", color).append(Component.text("— " + recipe, NamedTextColor.GRAY)));
    }

    private void openGemMenu(Player p) {
        MenuHolder holder = new MenuHolder("catalog", null);
        Inventory inv = Bukkit.createInventory(holder, 54,
            Component.text("✦  ELEMENTAL ARCHIVE  /  SELECT A RELIC", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        holder.bind(inv);
        fillFrame(inv, Material.BLACK_STAINED_GLASS_PANE);

        // A simple six-column catalogue grid: four clean rows, no scattered or ambiguous slots.
        int[] slots = {
            10, 11, 12, 13, 14, 15,
            19, 20, 21, 22, 23, 24,
            28, 29, 30, 31, 32, 33,
            37, 38, 39, 40, 41, 42
        };
        for (int i = 0; i < GEMS.size(); i++) {
            Gem gem = GEMS.get(i);
            ItemStack icon = makeGem(gem, 1, 0, "codex-" + gem.id());
            ItemMeta meta = icon.getItemMeta();
            List<Component> lore = new ArrayList<>(meta.lore() == null ? List.of() : meta.lore());
            lore.add(Component.empty());
            lore.add(Component.text("PASSIVE  /  " + gem.passiveName(), TextColor.color(gem.rgb()), TextDecoration.BOLD));
            lore.add(Component.text(gem.passiveDescription(), NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("CLICK TO OPEN RELIC DOSSIER", NamedTextColor.WHITE, TextDecoration.BOLD));
            meta.lore(lore);
            icon.setItemMeta(meta);
            inv.setItem(slots[i], icon);
        }

        inv.setItem(4, named(Material.NETHER_STAR,
            Component.text("THE ELEMENTAL CODEX", NamedTextColor.AQUA, TextDecoration.BOLD),
            List.of(
                Component.text("24 distinct elements  /  24 passives  /  72 abilities", NamedTextColor.GRAY),
                Component.text("Each relic has its own combat identity and ultimate.", NamedTextColor.DARK_GRAY),
                Component.text("Your powers activate from the OFFHAND slot.", NamedTextColor.YELLOW, TextDecoration.BOLD)
            )));
        inv.setItem(49, named(Material.BOOK,
            Component.text("FIELD MANUAL  /  COMMANDS", NamedTextColor.YELLOW, TextDecoration.BOLD),
            List.of(Component.text("Use /gems to open the command guide.", NamedTextColor.GRAY),
                    Component.text("Use /gems info <gem> for text-only details.", NamedTextColor.DARK_GRAY))));
        inv.setItem(50, named(Material.CLOCK,
            Component.text("COOLDOWN RHYTHM", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD),
            List.of(Component.text("30s mobility  /  90s major  /  240s ultimate", NamedTextColor.GRAY),
                    Component.text("Higher Pristine improves cooldown recovery.", NamedTextColor.DARK_GRAY))));
        p.openInventory(inv);
    }

        private void openGemDetails(Player p, Gem g) {
        MenuHolder holder = new MenuHolder("detail", g.id());
        Inventory inv = Bukkit.createInventory(holder, 45, Component.text("✦  " + g.name().toUpperCase(Locale.ROOT) + "  /  RELIC DOSSIER", TextColor.color(g.rgb()), TextDecoration.BOLD));
        holder.bind(inv);
        fillFrame(inv, Material.PURPLE_STAINED_GLASS_PANE);
        inv.setItem(4, named(Material.NETHER_STAR, Component.text("ELEMENT PROFILE  /  " + g.name().toUpperCase(Locale.ROOT), TextColor.color(g.rgb()), TextDecoration.BOLD),
            List.of(Component.text("A relic of the " + g.name() + " element", NamedTextColor.GRAY),
                    Component.text("Select a tier below to inspect its power", NamedTextColor.DARK_GRAY))));
        inv.setItem(13, makeGem(g, 1, 0, "profile-" + g.id()));
        GemState held = stateOf(p.getInventory().getItemInOffHand());
        int tier = held != null && held.id().equals(g.id()) ? held.tier() : 0;
        inv.setItem(20, abilityIcon(Material.PRISMARINE_SHARD, "Ⅰ", g.one(), NamedTextColor.AQUA, "TIER I  /  ALWAYS AVAILABLE", g.rgb()));
        inv.setItem(22, abilityIcon(Material.AMETHYST_SHARD, "Ⅱ", g.two(), tier >= 2 ? NamedTextColor.GREEN : NamedTextColor.LIGHT_PURPLE, tier >= 2 ? "UNLOCKED  /  TIER II" : "LOCKED  /  USE AN UPGRADER", g.rgb()));
        inv.setItem(24, abilityIcon(Material.NETHER_STAR, "✹", g.ultimate(), tier >= 3 ? NamedTextColor.GREEN : NamedTextColor.GOLD, tier >= 3 ? "UNLOCKED  /  TIER III" : "LOCKED  /  SECOND UPGRADER", g.rgb()));
        inv.setItem(31, named(Material.FLOWERING_AZALEA, Component.text("PASSIVE  /  " + g.passiveName(), TextColor.color(g.rgb()), TextDecoration.BOLD),
            List.of(Component.text(g.passiveDescription(), NamedTextColor.GRAY), Component.text("Active while this gem is in your offhand.", NamedTextColor.DARK_GRAY))));
        inv.setItem(40, named(Material.ARROW, Component.text("←  BACK TO CODEX", NamedTextColor.YELLOW, TextDecoration.BOLD), List.of(Component.text("Return to all 24 elements.", NamedTextColor.GRAY))));
        inv.setItem(36, named(Material.ENCHANTED_BOOK, Component.text("CASTING", NamedTextColor.AQUA, TextDecoration.BOLD),
            List.of(Component.text("Keep this gem in your offhand.", NamedTextColor.GRAY), Component.text("/ability 1  •  /ability 2  •  /ultimate", NamedTextColor.DARK_GRAY))));
        inv.setItem(44, named(Material.CLOCK, Component.text("COOLDOWN RHYTHM", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD),
            List.of(Component.text("30s dash  •  90s major  •  240s ultimate", NamedTextColor.GRAY), Component.text("+3 Pristine reduces cooldown by up to 12%.", NamedTextColor.DARK_GRAY))));
        p.openInventory(inv);
    }

    private ItemStack abilityIcon(Material material, String symbol, Ability ability, NamedTextColor color, String unlock, int rgb) {
        return named(material, Component.text(symbol + "  " + ability.name(), TextColor.color(rgb), TextDecoration.BOLD),
            List.of(Component.text(unlock, color), Component.empty(), Component.text(ability.description(), NamedTextColor.GRAY), Component.empty(),
                Component.text("Cooldown: " + ability.cooldown() + "s base  •  " + (int)Math.ceil(ability.cooldown() * 0.88) + "s at +3 Pristine", NamedTextColor.DARK_GRAY),
                Component.text("Cast: " + (Set.of("Shard Relay", "Caldera Charge", "Capacitor Beam", "Resonance Ray").contains(ability.name()) ? "CHARGED RELEASE" : "INSTANT / ACTIVE"), NamedTextColor.DARK_GRAY)));
    }

    private void fillFrame(Inventory inv, Material pane) {
        ItemStack border = named(pane, Component.text(" ", NamedTextColor.BLACK), List.of());
        for (int i = 0; i < inv.getSize(); i++) {
            int row = i / 9, col = i % 9;
            if (row == 0 || row == inv.getSize() / 9 - 1 || col == 0 || col == 8) inv.setItem(i, border.clone());
        }
    }

    private ItemStack named(Material material, Component title, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(title.decoration(TextDecoration.ITALIC, false));
        meta.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) return;
        if (holder.page().equals("catalog")) {
            int[] slots = {10,11,12,13,14,15,19,20,21,22,23,24,28,29,30,31,32,33,37,38,39,40,41,42};
            for (int i = 0; i < slots.length && i < GEMS.size(); i++) if (slots[i] == slot) { openGemDetails(p, GEMS.get(i)); return; }
        } else if (holder.page().equals("detail") && slot == 40) openGemMenu(p);
    }
    @EventHandler public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) event.setCancelled(true);
    }

    private void registerRecipes() {
        registerShaped("upgrader", makeUtility(Utility.UPGRADER), new String[]{"DAD", "AEA", "DAD"}, Map.of('D', Material.DIAMOND, 'A', Material.AMETHYST_SHARD, 'E', Material.ENDER_EYE));
        registerShaped("energy_bottle", makeUtility(Utility.ENERGY), new String[]{"GGG", "GBG", "GGG"}, Map.of('G', Material.GLOWSTONE_DUST, 'B', Material.GLASS_BOTTLE));
        registerShaped("repair_kit", makeUtility(Utility.REPAIR), new String[]{"III", "IAI", "III"}, Map.of('I', Material.IRON_INGOT, 'A', Material.AMETHYST_SHARD));
        registerShaped("restoration_core", makeUtility(Utility.RESTORATION), new String[]{"ENE", "NTN", "ENE"}, Map.of('E', Material.ECHO_SHARD, 'N', Material.NETHERITE_INGOT, 'T', Material.TOTEM_OF_UNDYING));
        registerShaped("trader_token", makeUtility(Utility.TRADER), new String[]{"EEE", "PLP", "EBE"}, Map.of('E', Material.EMERALD, 'P', Material.PAPER, 'L', Material.LECTERN, 'B', Material.BELL));
    }
    private void registerShaped(String id, ItemStack result, String[] shape, Map<Character, Material> ingredients) {
        NamespacedKey key = new NamespacedKey(this, id);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape);
        ingredients.forEach(recipe::setIngredient);
        Bukkit.addRecipe(recipe);
    }

    private ItemStack makeGem(Gem g, int tier, int pristine, String token) {
        ItemStack item = new ItemStack(Material.PAPER);
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(gemIdKey, PersistentDataType.STRING, g.id());
        pdc.set(tierKey, PersistentDataType.INTEGER, tier);
        pdc.set(pristineKey, PersistentDataType.INTEGER, pristine);
        pdc.set(tokenKey, PersistentDataType.STRING, token);
        applyGemMeta(meta, g, tier, pristine);
        item.setItemMeta(meta);
        return item;
    }

    private void applyGemMeta(ItemMeta meta, Gem g, int tier, int pristine) {
        boolean cracked = pristine < 0 && tier <= 2;
        String model = "gems/" + g.id() + "_t" + tier + (cracked ? "_cracked" : "");
        // Every tier/condition receives a custom model; never fall back to the PAPER/vanilla icon.
        meta.setItemModel(new NamespacedKey("elementgems", model));
        meta.displayName(Component.text(g.symbol() + "  " + g.name() + " Element Gem  /  Tier " + roman(tier), TextColor.color(g.rgb()), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("AN ELEMENTAL RELIC", NamedTextColor.DARK_GRAY, TextDecoration.BOLD));
        lore.add(Component.text(g.passiveName() + "  •  " + g.passiveDescription(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("PRISTINE  " + (pristine > 0 ? "+" : "") + pristine + "  /  " + conditionName(pristine), pristineColor(pristine)));
        lore.add(Component.text("TIER  " + roman(tier) + " / III", NamedTextColor.WHITE));
        lore.add(Component.empty());
        lore.add(Component.text("Ⅰ  " + g.one().name(), TextColor.color(g.rgb()), TextDecoration.BOLD));
        lore.add(Component.text(g.one().description(), NamedTextColor.GRAY));
        lore.add(Component.text("Cooldown  " + g.one().cooldown() + "s", NamedTextColor.DARK_GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("Ⅱ  " + g.two().name() + (tier >= 2 ? "" : "  /  LOCKED"), tier >= 2 ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.DARK_GRAY, TextDecoration.BOLD));
        lore.add(Component.text(tier >= 2 ? g.two().description() : "Use an Upgrader to unlock this ability.", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("✹  " + g.ultimate().name() + (tier >= 3 ? "" : "  /  LOCKED"), tier >= 3 ? NamedTextColor.GOLD : NamedTextColor.DARK_GRAY, TextDecoration.BOLD));
        lore.add(Component.text(tier >= 3 ? g.ultimate().description() : "A second Upgrader awakens your ultimate.", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("HOLD IN OFFHAND TO CHANNEL THIS GEM", NamedTextColor.AQUA, TextDecoration.BOLD));
        lore.add(Component.text("/ability 1  •  /ability 2  •  /ultimate", NamedTextColor.GRAY));
        if (pristine == -3) lore.add(Component.text("BROKEN — RESTORE TO PRISTINE 0", NamedTextColor.RED, TextDecoration.BOLD));
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        meta.setEnchantmentGlintOverride(tier >= 3 && pristine > -3);
    }

    private ItemStack makeUtility(Utility utility) {
        Material material = switch (utility) {
            case UPGRADER -> Material.AMETHYST_SHARD;
            case ENERGY -> Material.EXPERIENCE_BOTTLE;
            case TRADER -> Material.BELL;
            case REPAIR -> Material.IRON_INGOT;
            case RESTORATION -> Material.NETHER_STAR;
        };
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(utilityKey, PersistentDataType.STRING, utility.name().toLowerCase(Locale.ROOT));
        meta.displayName(Component.text(utilityName(utility), utilityColor(utility), TextDecoration.BOLD));
        meta.lore(switch (utility) {
            case UPGRADER -> List.of(Component.text("Right-click in main hand while your gem is in offhand.", NamedTextColor.GRAY), Component.text("Tier I → II → III.", NamedTextColor.LIGHT_PURPLE));
            case ENERGY -> List.of(Component.text("Adds +1 Pristine at 0 or higher. Maximum +3.", NamedTextColor.GRAY));
            case TRADER -> List.of(Component.text("Right-click to summon an Elemental Trader.", NamedTextColor.GRAY));
            case REPAIR -> List.of(Component.text("Adds +1 Pristine at -1 or -2. Cannot repair -3.", NamedTextColor.GRAY));
            case RESTORATION -> List.of(Component.text("Restores a fully broken gem from -3 to 0.", NamedTextColor.GRAY));
        });
        item.setItemMeta(meta);
        return item;
    }
    private String utilityName(Utility u) { return switch (u) {
        case UPGRADER -> "✦ Ability Upgrader"; case ENERGY -> "✧ Energy Bottle"; case TRADER -> "♙ Elemental Trader Token";
        case REPAIR -> "⚒ Gem Repair Kit"; case RESTORATION -> "✹ Gem Restoration Core"; }; }
    private NamedTextColor utilityColor(Utility u) { return switch (u) {
        case UPGRADER -> NamedTextColor.LIGHT_PURPLE; case ENERGY -> NamedTextColor.AQUA; case TRADER -> NamedTextColor.GREEN;
        case REPAIR -> NamedTextColor.YELLOW; case RESTORATION -> NamedTextColor.GOLD; }; }

    private boolean isAdmin(CommandSender sender) { return sender.hasPermission("elementgems.admin") || sender.isOp(); }
    private void noPermission(CommandSender sender) { sender.sendMessage(Component.text("You do not have permission to use that command.", NamedTextColor.RED)); }
    private void give(Player p, ItemStack item) {
        Map<Integer, ItemStack> overflow = p.getInventory().addItem(item);
        overflow.values().forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
    }
    private Gem findGem(String id) {
        if (id == null) return null;
        return GEMS.stream().filter(g -> g.id().equalsIgnoreCase(id) || g.name().equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    private boolean isGem(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        return item.getItemMeta().getPersistentDataContainer().has(gemIdKey, PersistentDataType.STRING);
    }
    private GemState stateOf(ItemStack item) {
        if (!isGem(item)) return null;
        PersistentDataContainer pdc = item.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(gemIdKey, PersistentDataType.STRING);
        String token = pdc.get(tokenKey, PersistentDataType.STRING);
        if (findGem(id) == null) return null;
        if (token == null || token.isBlank()) {
            token = UUID.randomUUID().toString();
            ItemMeta meta = item.getItemMeta();
            meta.getPersistentDataContainer().set(tokenKey, PersistentDataType.STRING, token);
            item.setItemMeta(meta);
        }
        return new GemState(id, clamp(pdc.getOrDefault(tierKey, PersistentDataType.INTEGER, 1), 1, 3), clamp(pdc.getOrDefault(pristineKey, PersistentDataType.INTEGER, 0), -3, 3), token);
    }
    private GemState activeGem(Player p) { return stateOf(p.getInventory().getItemInOffHand()); }
    private void writeState(ItemStack item, GemState state) {
        if (!isGem(item)) return;
        Gem g = findGem(state.id()); if (g == null) return;
        ItemMeta meta = item.getItemMeta(); PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(gemIdKey, PersistentDataType.STRING, state.id()); pdc.set(tierKey, PersistentDataType.INTEGER, state.tier());
        pdc.set(pristineKey, PersistentDataType.INTEGER, state.pristine()); pdc.set(tokenKey, PersistentDataType.STRING, state.token());
        applyGemMeta(meta, g, state.tier(), state.pristine()); item.setItemMeta(meta);
    }
    private Utility parseUtility(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        String raw = item.getItemMeta().getPersistentDataContainer().get(utilityKey, PersistentDataType.STRING);
        if (raw == null) return null;
        try { return Utility.valueOf(raw.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException ex) { return null; }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != org.bukkit.inventory.EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = event.getPlayer(); ItemStack main = p.getInventory().getItemInMainHand(); Utility utility = parseUtility(main);
        if (utility == null) return;
        event.setCancelled(true);
        if (utility == Utility.TRADER) { spawnTrader(p); consumeMainHand(p); return; }
        ItemStack offhand = p.getInventory().getItemInOffHand(); GemState state = activeGem(p);
        if (state == null) { p.sendMessage(Component.text("Place a Element Gem in your offhand first.", NamedTextColor.RED)); return; }
        boolean applied = switch (utility) {
            case UPGRADER -> applyUpgrader(p, offhand, state);
            case ENERGY -> applyEnergy(p, offhand, state);
            case REPAIR -> applyRepair(p, offhand, state);
            case RESTORATION -> applyRestoration(p, offhand, state);
            case TRADER -> false;
        };
        if (applied) consumeMainHand(p);
    }
    private boolean applyUpgrader(Player p, ItemStack item, GemState state) {
        if (state.pristine() == -3) { p.sendMessage(Component.text("This gem is broken. Restore it before upgrading.", NamedTextColor.RED)); return false; }
        if (state.tier() >= 3) { p.sendMessage(Component.text("Your ultimate is already awakened.", NamedTextColor.YELLOW)); return false; }
        GemState updated = new GemState(state.id(), state.tier() + 1, state.pristine(), state.token()); writeState(item, updated);
        Gem g = findGem(state.id());
        p.sendMessage(Component.text(g.symbol() + " " + g.name() + " advanced to Tier " + roman(updated.tier()) + ".", TextColor.color(g.rgb()), TextDecoration.BOLD));
        play(p, updated.tier() == 3 ? "minecraft:ui.toast.challenge_complete" : "minecraft:block.amethyst_block.chime", 1f, updated.tier() == 3 ? 0.82f : 1.35f);
        if (updated.tier() == 3) announceAwakening(p, g);
        return true;
    }
    private boolean applyEnergy(Player p, ItemStack item, GemState state) {
        if (state.pristine() < 0) { p.sendMessage(Component.text("Energy Bottles work only at Pristine 0 or higher. Use a Repair Kit first.", NamedTextColor.RED)); return false; }
        if (state.pristine() >= 3) { p.sendMessage(Component.text("Your gem is already at +3 Pristine.", NamedTextColor.YELLOW)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), state.pristine() + 1, state.token()));
        p.sendMessage(Component.text("✧ Pristine increased to +" + (state.pristine() + 1) + ".", NamedTextColor.AQUA)); play(p, "minecraft:block.brewing_stand.brew", 0.8f, 1.35f); return true;
    }
    private boolean applyRepair(Player p, ItemStack item, GemState state) {
        if (state.pristine() == -3) { p.sendMessage(Component.text("A Repair Kit cannot repair a fully broken gem. Use a Restoration Core.", NamedTextColor.RED)); return false; }
        if (state.pristine() >= 0) { p.sendMessage(Component.text("Repair Kits only work at Pristine -1 or -2.", NamedTextColor.YELLOW)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), state.pristine() + 1, state.token()));
        p.sendMessage(Component.text("⚒ Pristine restored to " + (state.pristine() + 1) + ".", NamedTextColor.GREEN)); play(p, "minecraft:block.anvil.use", 0.8f, 1.4f); return true;
    }
    private boolean applyRestoration(Player p, ItemStack item, GemState state) {
        if (state.pristine() != -3) { p.sendMessage(Component.text("Restoration Cores are only for fully broken gems at -3.", NamedTextColor.YELLOW)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), 0, state.token()));
        p.sendMessage(Component.text("✹ " + findGem(state.id()).name() + " has been restored to Pristine 0.", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        play(p, "minecraft:block.beacon.activate", 1f, 0.9f); return true;
    }
    private void consumeMainHand(Player p) {
        if (p.getGameMode() == GameMode.CREATIVE) return;
        ItemStack held = p.getInventory().getItemInMainHand();
        if (held.getAmount() <= 1) p.getInventory().setItemInMainHand(null); else held.setAmount(held.getAmount() - 1);
    }
    private void announceAwakening(Player p, Gem g) {
        Component headline = Component.text("✦  " + p.getName() + " HAS AWAKENED  ✦",
            TextColor.color(g.rgb()), TextDecoration.BOLD);
        Component subtitle = Component.text(g.symbol() + "  " + g.name().toUpperCase(Locale.ROOT) + " ULTIMATE UNLOCKED",
            NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD);
        Bukkit.broadcast(headline);
        net.kyori.adventure.title.Title title = net.kyori.adventure.title.Title.title(headline, subtitle,
            net.kyori.adventure.title.Title.Times.times(
                java.time.Duration.ofMillis(400), java.time.Duration.ofSeconds(4), java.time.Duration.ofMillis(900)));
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showTitle(title);
            online.sendMessage(Component.text("✦ " + p.getName() + " has awakened ", NamedTextColor.LIGHT_PURPLE)
                .append(Component.text(g.name(), TextColor.color(g.rgb()), TextDecoration.BOLD))
                .append(Component.text(" and unlocked their ultimate!", NamedTextColor.LIGHT_PURPLE)));
            online.playSound(online.getLocation(), "minecraft:ui.toast.challenge_complete",
                SoundCategory.MASTER, 1.0f, 0.78f);
        }
    }

        private void spawnTrader(Player p) {
        Location at = p.getLocation().clone().add(p.getLocation().getDirection().normalize().multiply(2));
        Villager v = p.getWorld().spawn(at, Villager.class, villager -> { villager.setCustomName("§b✦ Elemental Trader"); villager.setCustomNameVisible(true); villager.setProfession(Villager.Profession.CLERIC); villager.setVillagerLevel(5); villager.setPersistent(true); });
        MerchantRecipe energy = new MerchantRecipe(makeUtility(Utility.ENERGY), 9999); energy.addIngredient(new ItemStack(Material.EMERALD, 8));
        MerchantRecipe repair = new MerchantRecipe(makeUtility(Utility.REPAIR), 9999); repair.addIngredient(new ItemStack(Material.EMERALD, 16));
        MerchantRecipe restore = new MerchantRecipe(makeUtility(Utility.RESTORATION), 9999); restore.addIngredient(new ItemStack(Material.EMERALD, 32));
        v.setRecipes(List.of(energy, repair, restore)); p.openMerchant(v, true);
    }
    private int countGems(Player p) {
        int total = 0;
        for (ItemStack item : p.getInventory().getStorageContents()) if (isGem(item)) total += item.getAmount();
        if (isGem(p.getInventory().getItemInOffHand())) total += p.getInventory().getItemInOffHand().getAmount();
        return total;
    }
    private int gemLimit(UUID uuid) { return Math.max(1, getConfig().getInt("limits." + uuid, getConfig().getInt("default-gem-limit", 1))); }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isGem(event.getItemDrop().getItemStack())) { event.setCancelled(true); event.getPlayer().sendActionBar(Component.text("Your Element Gem is bound and cannot be dropped.", NamedTextColor.RED)); }
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player p) || !isGem(event.getItem().getItemStack())) return;
        if (countGems(p) >= gemLimit(p.getUniqueId())) { event.setCancelled(true); p.sendActionBar(Component.text("Gem carry limit reached: " + gemLimit(p.getUniqueId()) + ".", NamedTextColor.RED)); }
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p) || event.getView().getTopInventory().getHolder() instanceof MenuHolder) return;
        ItemStack current = event.getCurrentItem(), cursor = event.getCursor();
        boolean creativeStorage = p.getGameMode() == GameMode.CREATIVE;
        if (event.getAction().name().startsWith("DROP") && isGem(current)) { event.setCancelled(true); return; }
        Inventory clicked = event.getClickedInventory();
        boolean clickedTop = clicked != null && clicked == event.getView().getTopInventory() && clicked != p.getInventory();
        boolean cursorIntoStorage = !creativeStorage && clickedTop && isGem(cursor);
        boolean swapHotbarIntoStorage = !creativeStorage && clickedTop && event.getHotbarButton() >= 0 && isGem(p.getInventory().getItem(event.getHotbarButton()));
        boolean swapOffhandIntoStorage = !creativeStorage && clickedTop && event.getClick().name().equals("SWAP_OFFHAND") && isGem(p.getInventory().getItemInOffHand());
        boolean movingGemWithinTop = !creativeStorage && clickedTop && isGem(current) && (event.isShiftClick() || event.getAction().name().contains("MOVE"));
        boolean shiftPlayerGemIntoContainer = !creativeStorage && !clickedTop && event.isShiftClick() && isGem(current)
            && event.getView().getTopInventory().getType() != org.bukkit.event.inventory.InventoryType.CRAFTING;
        boolean restrictedPlayerSlot = clicked == p.getInventory()
            && (isGem(cursor) || (event.getClick().name().equals("SWAP_OFFHAND") && isGem(p.getInventory().getItemInOffHand())) || (event.getHotbarButton() >= 0 && isGem(p.getInventory().getItem(event.getHotbarButton()))))
            && (event.getSlotType() == org.bukkit.event.inventory.InventoryType.SlotType.ARMOR
                || event.getSlotType() == org.bukkit.event.inventory.InventoryType.SlotType.CRAFTING
                || event.getSlotType() == org.bukkit.event.inventory.InventoryType.SlotType.RESULT);
        boolean bundleInteraction = (current != null && current.getType() == Material.BUNDLE || cursor != null && cursor.getType() == Material.BUNDLE)
            && (isGem(current) || isGem(cursor));
        if (cursorIntoStorage || swapHotbarIntoStorage || swapOffhandIntoStorage || movingGemWithinTop || shiftPlayerGemIntoContainer || restrictedPlayerSlot || bundleInteraction) {
            // Taking a wrongly stored gem back out is allowed; inserting or shift-moving one is not.
            if (!(event.isShiftClick() && clickedTop && isGem(current) && !isGem(cursor))) {
                event.setCancelled(true);
                p.sendActionBar(Component.text("Gems can only occupy normal inventory slots or your offhand — never containers, armor, crafting slots, or bundles.", NamedTextColor.RED));
                return;
            }
        }
        boolean shiftTake = event.isShiftClick() && clickedTop && isGem(current);
        if (shiftTake && countGems(p) >= gemLimit(p.getUniqueId())) event.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player p) || event.getView().getTopInventory().getHolder() instanceof MenuHolder) return;
        boolean gemCursor = isGem(event.getOldCursor());
        int topSize = event.getView().getTopInventory().getSize();
        boolean touchesContainer = event.getRawSlots().stream().anyMatch(slot -> slot < topSize);
        boolean touchesRestrictedPlayerSlot = event.getRawSlots().stream().anyMatch(slot -> slot >= topSize
            && (event.getView().getSlotType(slot) == org.bukkit.event.inventory.InventoryType.SlotType.ARMOR
                || event.getView().getSlotType(slot) == org.bukkit.event.inventory.InventoryType.SlotType.CRAFTING
                || event.getView().getSlotType(slot) == org.bukkit.event.inventory.InventoryType.SlotType.RESULT));
        if (gemCursor && ((p.getGameMode() != GameMode.CREATIVE && touchesContainer) || touchesRestrictedPlayerSlot)) {
            event.setCancelled(true);
            p.sendActionBar(Component.text("Survival gems stay in your inventory or offhand. Creative mode may store them; crafting and armor slots remain blocked.", NamedTextColor.RED));
            return;
        }
        if (gemCursor && countGems(p) >= gemLimit(p.getUniqueId())
            && event.getRawSlots().stream().anyMatch(slot -> slot >= topSize)) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMoveGemInInventory(InventoryMoveItemEvent event) {
        // Creative storage is allowed. Survival players cannot insert gems into containers
        // through their inventory, and allowing hopper movement keeps creative storage usable.
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHopperPickupGem(InventoryPickupItemEvent event) {
        // Do not cancel: gems placed in containers by a creative player may be moved by hoppers.
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraftWithGem(CraftItemEvent event) {
        if (isGem(event.getCurrentItem())) { event.setCancelled(true); return; }
        for (ItemStack ingredient : event.getInventory().getMatrix()) if (isGem(ingredient)) { event.setCancelled(true); break; }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwapGemHands(PlayerSwapHandItemsEvent event) {
        // Both locations are allowed; this handler intentionally does not block offhand swapping.
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwapGemIntoEquipment(PlayerSwapWithEquipmentSlotEvent event) {
        if (isGem(event.getItemInHand())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("Gems can only be held in your inventory or offhand.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmorStandGemStorage(PlayerArmorStandManipulateEvent event) {
        // Depositing a gem is blocked; retrieving an old gem from a stand remains possible.
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE && isGem(event.getPlayerItem())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("Gems cannot be stored on armor stands.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemFrameGemStorage(PlayerItemFrameChangeEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE && event.getAction() != PlayerItemFrameChangeEvent.ItemFrameChangeAction.REMOVE && isGem(event.getItemStack())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("Gems cannot be stored in item frames.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFlowerPotGemStorage(PlayerFlowerPotManipulateEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE && event.isPlacing() && isGem(event.getItem())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("Gems cannot be stored in flower pots.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTemporaryWaterFlow(BlockFromToEvent event) {
        if (temporaryBlocks.containsKey(event.getBlock().getLocation()) || temporaryBlocks.containsKey(event.getToBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonMoveTemporaryBlock(BlockPistonExtendEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> temporaryBlocks.containsKey(block.getLocation()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPistonRetractTemporaryBlock(BlockPistonRetractEvent event) {
        if (event.getBlocks().stream().anyMatch(block -> temporaryBlocks.containsKey(block.getLocation()))) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBreakTemporaryBlock(BlockBreakEvent event) {
        Location key = event.getBlock().getLocation();
        if (temporaryBlocks.containsKey(key)) { event.setCancelled(true); event.getPlayer().sendActionBar(Component.text("That terrain is temporarily altered by a gem ability.",NamedTextColor.RED)); }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlaceAgainstTemporaryBlock(BlockPlaceEvent event) {
        if (temporaryBlocks.containsKey(event.getBlockPlaced().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBurnTemporaryBlock(BlockBurnEvent event) {
        if (temporaryBlocks.containsKey(event.getBlock().getLocation())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onEntityExplosion(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> temporaryBlocks.containsKey(block.getLocation()));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onBlockExplosion(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> temporaryBlocks.containsKey(block.getLocation()));
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        Player joining = event.getPlayer();
        for (UUID id : concealedUntil.keySet()) {
            Player hidden = Bukkit.getPlayer(id);
            if (hidden != null && hidden != joining && concealedUntil.getOrDefault(id,0L) > System.currentTimeMillis()) joining.hidePlayer(this, hidden);
        }
        updateNameStyle(joining);
    }
    @EventHandler public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        history.remove(id); phaseUntil.remove(id); guardUntil.remove(id); soulTethers.remove(id); soulTetherUntil.remove(id);
        bloodFrenzyUntil.remove(id); bloodPriceReady.remove(id); afterimageReady.remove(id); prismDeflectReady.remove(id); empoweredHits.remove(id); noCooldown.remove(id); voltCharge.remove(id);
        concealedUntil.remove(id); cancelCharge(id, false); abilityChatEnabled.remove(id); globalAbilityReady.remove(id); movementLockUntil.remove(id);
        passiveCooldowns.keySet().removeIf(key -> key.startsWith(id + ":"));
        cooldownUntil.keySet().removeIf(key -> key.startsWith(id + ":"));
    }
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer(), killer = victim.getKiller();
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId())) {
            GemState killerGem = activeGem(killer);
            if (killerGem != null && killerGem.pristine() > -3 && killerGem.id().equals("crimson")
                && passiveReady(killer, "crimson-rebate", 20000L)) {
                heal(killer, 6.0);
                effect(killer, PotionEffectType.REGENERATION, 50, 0);
                killer.sendActionBar(Component.text("♥ BLOOD REBATE  /  +3 HEARTS", NamedTextColor.RED, TextDecoration.BOLD));
                play(killer, "minecraft:entity.player.levelup", 0.8f, 1.25f);
            }
        }
        if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) return;
        ItemStack offhand = victim.getInventory().getItemInOffHand(); GemState state = stateOf(offhand);
        if (state == null) return;
        int tier = state.tier(); boolean lostTier = false;
        if (tier == 3) { tier = 2; lostTier = true; } else if (tier == 2) { tier = 1; lostTier = true; }
        int pristine = Math.max(-3, state.pristine() - 1);
        GemState updated = new GemState(state.id(), tier, pristine, state.token()); writeState(offhand, updated);
        if (lostTier) event.getDrops().add(makeUtility(Utility.UPGRADER));
        if (!event.getKeepInventory()) {
            ItemStack returnItem = offhand.clone(); event.getDrops().removeIf(drop -> sameToken(drop, state.token()));
            pendingGemReturns.put(victim.getUniqueId(), returnItem); victim.getInventory().setItemInOffHand(null);
        }
        Bukkit.broadcast(Component.text("⚔ " + victim.getName() + " was defeated by " + killer.getName() + ".", NamedTextColor.RED));
        victim.sendMessage(Component.text("Pristine: " + (pristine > 0 ? "+" : "") + pristine + "  /  " + conditionName(pristine), pristineColor(pristine)));
        if (lostTier) victim.sendMessage(Component.text("You dropped an Upgrader and lost one ability tier.", NamedTextColor.GOLD));
        if (pristine == -3) victim.sendMessage(Component.text("Your gem is BROKEN. Abilities are disabled until a Restoration Core returns it to 0.", NamedTextColor.RED, TextDecoration.BOLD));
    }
    @EventHandler public void onRespawn(PlayerRespawnEvent event) {
        ItemStack item = pendingGemReturns.remove(event.getPlayer().getUniqueId()); if (item == null) return;
        Player p = event.getPlayer(); Bukkit.getScheduler().runTask(this, () -> {
            if (p.getInventory().getItemInOffHand() == null || p.getInventory().getItemInOffHand().getType().isAir()) {
                p.getInventory().setItemInOffHand(item);
            } else {
                Map<Integer, ItemStack> overflow = p.getInventory().addItem(item);
                overflow.values().forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
            }
        });
    }
    private boolean sameToken(ItemStack item, String token) {
        return isGem(item) && token.equals(item.getItemMeta().getPersistentDataContainer().get(tokenKey, PersistentDataType.STRING));
    }

    private void tickPlayers() {
        ticks += 2;
        long now = System.currentTimeMillis();
        tickConcealment();
        movementLockUntil.entrySet().removeIf(entry -> entry.getValue() <= now);
        passiveCooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (ticks % 20 == 0) updateNameStyle(p);
            if (p.isDead()) continue;
            GemState state = activeGem(p);
            if (state == null) { p.sendActionBar(Component.empty()); voltCharge.remove(p.getUniqueId()); continue; }
            if (!state.id().equals("volt")) voltCharge.remove(p.getUniqueId());
            Gem g = findGem(state.id()); if (g == null) continue;
            boolean concealed = concealedUntil.getOrDefault(p.getUniqueId(), 0L) > now;
            if (!concealed && ticks % 10 == 0) spawnAmbientAura(p, g, state);
            if (!concealed && ticks % 10 == 0 && p.getVelocity().getX() * p.getVelocity().getX() + p.getVelocity().getZ() * p.getVelocity().getZ() > 0.02) {
                particle(p.getLocation().clone().subtract(0, 0.82, 0), "DUST", 1, 0.02, 0.02, 0.02, 0, g.rgb(), 0.85f);
            }
            if (ticks % 4 == 0) updateHud(p, g, state, now);
            if (ticks % 20 == 0 && state.pristine() > -3) applyPassive(p, g);
            Deque<Snapshot> q = history.computeIfAbsent(p.getUniqueId(), k -> new ArrayDeque<>());
            q.addLast(new Snapshot(p.getLocation().clone(), p.getHealth(), now));
            while (q.size() > 100) q.removeFirst();
        }
        phaseUntil.entrySet().removeIf(e -> e.getValue() <= now);
        guardUntil.entrySet().removeIf(e -> e.getValue() <= now);
        soulTetherUntil.entrySet().removeIf(e -> e.getValue() <= now);
        bloodFrenzyUntil.entrySet().removeIf(e -> e.getValue() <= now);
    }

    private void spawnAmbientAura(Player p, Gem g, GemState state) {
        Location base = p.getLocation(); double phase = ticks * 0.045;
        // Sparse, low-profile accents. No ItemDisplay or item entity is created.
        for (int i = 0; i < 2; i++) {
            double a = phase + i * Math.PI;
            Location at = base.clone().add(Math.cos(a) * 0.68, 0.35 + i * 0.68, Math.sin(a) * 0.68);
            particle(at, i == 0 ? g.auraPrimary() : g.auraSecondary(), 1, 0.015, 0.02, 0.015, 0.005, g.rgb(), 0.9f);
        }
        if (ticks % 20 == 0) for (int i = 0; i < 6; i++) {
            double a = phase * 0.7 + i * Math.PI / 3;
            Location foot = base.clone().add(Math.cos(a) * 0.72, 0.06, Math.sin(a) * 0.72);
            particle(foot, "DUST", 1, 0, 0, 0, 0, auraColor(g, i), 0.8f);
        }
        // Tier III's awakened halo sits above the head, not in front of the camera.
        if (state.tier() >= 3 && state.pristine() > -3 && ticks % 20 == 0) {
            Location center = base.clone().add(0, 2.18, 0);
            for (int i = 0; i < 8; i++) {
                double a = phase + i * Math.PI / 4;
                Location point = center.clone().add(Math.cos(a) * 0.42, Math.sin(a) * 0.11, Math.sin(a) * 0.42);
                particle(point, "DUST", 1, 0, 0, 0, 0, i % 3 == 0 ? 0xFFF2B0 : g.rgb(), 1.05f);
            }
            if (ticks % 40 == 0) particle(center.clone().add(0, 0.18, 0), "END_ROD", 1, 0.02, 0.03, 0.02, 0.01, g.rgb(), 1f);
        }
    }

    private int auraColor(Gem g, int index) {
        if (g.id().equals("chrono") && index % 2 == 0) return 0x40DCCF;
        if (g.id().equals("prism")) return java.awt.Color.HSBtoRGB((float) ((ticks * 0.002 + index / 6.0) % 1.0), 1f, 1f) & 0xFFFFFF;
        if (g.id().equals("eclipse") && index % 3 == 0) return 0xECA34A;
        return g.rgb();
    }

    private void updateHud(Player p, Gem g, GemState state, long now) {
        String prefix = p.getUniqueId() + ":" + state.token() + ":";
        String one = state.pristine() == -3 ? "BROKEN" : cooldownText(cooldownUntil.getOrDefault(prefix + "1", 0L), now);
        String two = state.pristine() == -3 ? "BROKEN" : state.tier() < 2 ? "LOCKED" : cooldownText(cooldownUntil.getOrDefault(prefix + "2", 0L), now);
        String ult = state.pristine() == -3 ? "BROKEN" : state.tier() < 3 ? "LOCKED" : cooldownText(cooldownUntil.getOrDefault(prefix + "3", 0L), now);
        if (noCooldown.contains(p.getUniqueId())) {
            if (!one.equals("BROKEN")) one = "READY";
            if (state.tier() >= 2) two = "READY";
            if (state.tier() >= 3) ult = "READY";
        }
        Component hud = Component.text(g.symbol() + " " + g.name() + "  ", TextColor.color(g.rgb()), TextDecoration.BOLD)
            .append(statusPart("Ⅰ " + one, one))
            .append(Component.text("  /  ", NamedTextColor.DARK_GRAY))
            .append(statusPart("Ⅱ " + two, two))
            .append(Component.text("  /  ", NamedTextColor.DARK_GRAY))
            .append(statusPart("✹ " + ult, ult));
        if (g.id().equals("volt")) {
            hud = hud.append(Component.text("  ϟ " + voltCharge.getOrDefault(p.getUniqueId(), 0) + "/5",
                TextColor.color(g.rgb()), TextDecoration.BOLD));
        }
        p.sendActionBar(hud);
    }
    private Component statusPart(String value, String status) {
        NamedTextColor c = status.equals("READY") ? NamedTextColor.GREEN : status.equals("BROKEN") ? NamedTextColor.RED : status.equals("LOCKED") ? NamedTextColor.DARK_GRAY : NamedTextColor.YELLOW;
        return Component.text(value, c);
    }
    private String cooldownText(long until, long now) {
        long left = Math.max(0L, until - now);
        return left <= 0 ? "READY" : ((left + 999) / 1000) + "s";
    }

    private boolean passiveReady(Player p, String passive, long cooldownMillis) {
        String key = p.getUniqueId() + ":" + passive;
        long now = System.currentTimeMillis();
        if (passiveCooldowns.getOrDefault(key, 0L) > now) return false;
        passiveCooldowns.put(key, now + cooldownMillis);
        return true;
    }

    private void applyPassive(Player p, Gem g) {
        Location feet = p.getLocation();
        Material ground = feet.clone().subtract(0, 1, 0).getBlock().getType();
        switch (g.id()) {
            case "tide" -> {
                if (p.isInWater() || p.isSwimming()) {
                    effect(p, PotionEffectType.DOLPHINS_GRACE, 45, 0);
                    if (p.getRemainingAir() < p.getMaximumAir()) p.setRemainingAir(Math.min(p.getMaximumAir(), p.getRemainingAir() + 8));
                    if (p.getHealth() < p.getMaxHealth() && passiveReady(p, "tide-deep-current", 18000L)) heal(p, 1.0);
                }
            }
            case "gale" -> {
                if (!p.isOnGround() && p.getVelocity().getY() < -0.55 && p.getFallDistance() > 4.0f
                    && passiveReady(p, "gale-slipstream", 12000L)) {
                    Vector v = p.getVelocity();
                    p.setVelocity(new Vector(v.getX() * 1.08, Math.max(-0.28, v.getY()), v.getZ() * 1.08));
                    particle(feet, "CLOUD", 5, 0.2, 0.12, 0.2, 0.01, g.rgb(), 0.8f);
                }
            }
            case "terra" -> { /* Stonebound is handled by incoming knockback. */ }
            case "pyre" -> {
                if (p.getFireTicks() > 0) {
                    p.setFireTicks(Math.max(0, p.getFireTicks() - 25));
                    if (passiveReady(p, "pyre-cinderheart", 12000L))
                        particle(feet, "FLAME", 5, 0.18, 0.2, 0.18, 0.01, g.rgb(), 0.9f);
                }
            }
            case "alloy" -> { /* Reactive Plating triggers on a direct incoming hit. */ }
            case "wraith" -> { /* Afterimage triggers after a heavy confirmed hit. */ }
            case "flora" -> {
                boolean fertile = ground == Material.GRASS_BLOCK || ground == Material.MOSS_BLOCK
                    || ground == Material.ROOTED_DIRT || ground == Material.MUD
                    || ground.name().endsWith("_LEAVES") || ground.name().contains("FLOWER")
                    || ground.name().contains("MUSHROOM");
                boolean still = p.getVelocity().getX() * p.getVelocity().getX()
                    + p.getVelocity().getZ() * p.getVelocity().getZ() < 0.006;
                if (fertile && still && p.getHealth() < p.getMaxHealth()
                    && passiveReady(p, "flora-rooted-harvest", 18000L)) {
                    heal(p, 1.0);
                    particle(feet.clone().subtract(0, 0.25, 0), "CHERRY_LEAVES", 5, 0.18, 0.08, 0.18, 0.01, g.rgb(), 0.8f);
                }
            }
            case "rift" -> { /* Phase Recall triggers on ender-pearl arrival. */ }
            case "chrono" -> { /* Tempo Theft triggers on a confirmed melee hit. */ }
            case "prism" -> { /* Refraction is a timed projectile parry. */ }
            case "mire" -> {
                if (ground == Material.MUD || ground == Material.SOUL_SAND || ground == Material.POWDER_SNOW)
                    p.removePotionEffect(PotionEffectType.SLOWNESS);
            }
            case "magma" -> {
                Material feetBlock = feet.getBlock().getType();
                if (feetBlock == Material.LAVA || ground == Material.MAGMA_BLOCK) {
                    p.setFireTicks(0);
                    if (feetBlock == Material.LAVA) effect(p, PotionEffectType.FIRE_RESISTANCE, 45, 0);
                }
            }
            case "cinder" -> {
                p.removePotionEffect(PotionEffectType.BLINDNESS);
                p.removePotionEffect(PotionEffectType.DARKNESS);
            }
            case "haze" -> { /* Still Mist is triggered by crouching while stationary. */ }
            case "glacier" -> p.removePotionEffect(PotionEffectType.SLOWNESS);
            case "crimson" -> { /* Blood Rebate triggers on a confirmed elimination. */ }
            case "vapor" -> { /* Soft Landing is applied to fall damage. */ }
            case "toxin" -> { /* Venomous Edge triggers on a confirmed melee hit. */ }
            case "phantom" -> {
                p.removePotionEffect(PotionEffectType.NAUSEA);
                p.removePotionEffect(PotionEffectType.DARKNESS);
            }
            case "volt" -> {
                if (p.isSprinting() && passiveReady(p, "volt-live-wire", 1000L)) {
                    int charge = Math.min(5, voltCharge.getOrDefault(p.getUniqueId(), 0) + 1);
                    voltCharge.put(p.getUniqueId(), charge);
                    if (charge == 5) {
                        p.sendActionBar(Component.text("ϟ LIVE WIRE FULL  /  NEXT MELEE HIT DISCHARGES",
                            TextColor.color(g.rgb()), TextDecoration.BOLD));
                        p.getWorld().playSound(feet, "minecraft:block.beacon.ambient", SoundCategory.PLAYERS, 0.28f, 1.8f);
                    }
                } else if (!p.isSprinting()) {
                    voltCharge.computeIfPresent(p.getUniqueId(), (id, value) -> value <= 1 ? null : value - 1);
                }
            }
            case "orbit" -> { /* Mass Anchor is handled by incoming knockback. */ }
            case "eclipse" -> { /* Night Sovereign empowers a clean strike only in darkness. */ }
            case "echo" -> {
                if (passiveReady(p, "echo-resonant-radar", 9000L)) {
                    Player nearest = Bukkit.getOnlinePlayers().stream()
                        .filter(other -> other != p && other.getWorld() == p.getWorld()
                            && other.getGameMode() != GameMode.SPECTATOR && other.getGameMode() != GameMode.CREATIVE
                            && !isTrusted(p, other))
                        .min(Comparator.comparingDouble(other -> other.getLocation().distanceSquared(feet))).orElse(null);
                    if (nearest != null && nearest.getLocation().distanceSquared(feet) <= 20 * 20) {
                        double distance = Math.sqrt(nearest.getLocation().distanceSquared(feet));
                        Vector delta = nearest.getLocation().toVector().subtract(feet.toVector());
                        String direction = Math.abs(delta.getX()) > Math.abs(delta.getZ())
                            ? (delta.getX() > 0 ? "EAST" : "WEST") : (delta.getZ() > 0 ? "SOUTH" : "NORTH");
                        p.sendActionBar(Component.text("≋ CONTACT  /  " + direction + "  /  " + Math.round(distance) + "m",
                            TextColor.color(g.rgb()), TextDecoration.BOLD));
                        p.playSound(feet, "minecraft:block.note_block.bell", SoundCategory.PLAYERS, 0.38f, 0.7f);
                    }
                }
            }
            case "decay" -> p.removePotionEffect(PotionEffectType.WITHER);
            default -> { }
        }
    }

        private void cast(Player p, int slot) {
        ItemStack offhand = p.getInventory().getItemInOffHand();
        GemState state = stateOf(offhand);
        if (state == null) { p.sendActionBar(Component.text("Hold a Element Gem in your OFFHAND to use its powers.", NamedTextColor.RED)); return; }
        Gem g = findGem(state.id());
        if (state.pristine() == -3) { p.sendActionBar(Component.text("✕ GEM BROKEN  /  Restoration Core required", NamedTextColor.RED)); return; }
        if (slot == 2 && state.tier() < 2) { p.sendActionBar(Component.text("Ability II is locked. Use an Upgrader.", NamedTextColor.YELLOW)); return; }
        if (slot == 3 && state.tier() < 3) { p.sendActionBar(Component.text("Ultimate locked. Use the second Upgrader.", NamedTextColor.LIGHT_PURPLE)); return; }
        Ability ability = slot == 1 ? g.one() : slot == 2 ? g.two() : g.ultimate();
        String key = p.getUniqueId() + ":" + state.token() + ":" + slot;
        long now = System.currentTimeMillis(), ready = cooldownUntil.getOrDefault(key, 0L);
        if (!noCooldown.contains(p.getUniqueId()) && ready > now) {
            p.sendActionBar(Component.text("◷  " + ability.name() + "  /  " + ((ready - now + 999) / 1000) + "s", NamedTextColor.YELLOW)); return;
        }
        double pristineBonus = Math.max(0, state.pristine()) * 0.04;
        long cooldown = (long) (ability.cooldown() * 1000L * (1.0 - pristineBonus));
        if (globalAbilityReady.getOrDefault(p.getUniqueId(), 0L) > now) {
            p.sendActionBar(Component.text("◷  Ability rhythm  /  " + ((globalAbilityReady.get(p.getUniqueId()) - now + 999) / 1000) + "s", NamedTextColor.YELLOW));
            return;
        }
        globalAbilityReady.put(p.getUniqueId(), now + Math.max(0L, getConfig().getLong("combat.global-cooldown-milliseconds", 1200L)));
        p.sendActionBar(Component.text(g.symbol() + "  " + ability.name() + "  ✦  CAST", TextColor.color(g.rgb()), TextDecoration.BOLD));
        if (abilityChatEnabled.contains(p.getUniqueId())) p.sendMessage(Component.text("✦ " + ability.name() + " activated.", TextColor.color(g.rgb())));
        int chargeTicks = chargeTicksFor(g.id(), slot);
        if (chargeTicks > 0) {
            if (!noCooldown.contains(p.getUniqueId())) cooldownUntil.put(key, now + cooldown);
            beginCharge(p, g, state, slot, chargeTicks);
            return;
        }
        if (!noCooldown.contains(p.getUniqueId())) cooldownUntil.put(key, now + cooldown);
        performAbility(p, g.id(), slot, lookTarget(p, 24));
    }

    private LivingEntity lookTarget(Player p, double range) {
        Vector dir = p.getEyeLocation().getDirection().normalize();
        return p.getNearbyEntities(range, range, range).stream()
            .filter(e -> e instanceof LivingEntity && e != p).map(e -> (LivingEntity) e)
            .filter(e -> e.getWorld() == p.getWorld() && e.isValid() && canAffect(p, (LivingEntity)e))
            .filter(e -> { Vector to = e.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector()); double d = to.length(); return d > 0.1 && d <= range && dir.dot(to.normalize()) > 0.94; })
            .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation()))).orElse(null);
    }
    private List<LivingEntity> nearby(Player p, double radius) {
        return p.getNearbyEntities(radius, radius, radius).stream().filter(e -> e instanceof LivingEntity && e != p)
            .map(e -> (LivingEntity) e).filter(e -> e.isValid() && canAffect(p, e)).toList();
    }
    private List<LivingEntity> nearby(Location center, double radius, Player exclude) {
        return center.getWorld().getNearbyEntities(center, radius, radius, radius).stream().filter(e -> e instanceof LivingEntity && e != exclude)
            .map(e -> (LivingEntity) e).filter(Entity::isValid).filter(e -> exclude == null || canAffect(exclude, e)).toList();
    }
    private boolean canAffect(Player caster, LivingEntity target) {
        if (target == null || !target.isValid() || target == caster) return false;
        if (target instanceof Player other) {
            if (other.getGameMode() == GameMode.CREATIVE || other.getGameMode() == GameMode.SPECTATOR) return false;
            if (isTrusted(caster, other)) return false;
        }
        return true;
    }

    // Treat the values in the ability scripts as a damage budget, then solve backwards for
    // vanilla damage so full Netherite Protection IV does not erase almost every hit.
    private void hit(Player p, LivingEntity target, double budget) {
        if (!canAffect(p, target)) return;
        double minimumNormal = Math.max(1.0, getConfig().getDouble("combat.min-normal-hit-health", 4.0));
        double maximumSingle = Math.max(minimumNormal, getConfig().getDouble("combat.max-single-hit-health", 10.0));
        // Regular hits settle at two hearts against full Protection IV; ultimates are tuned to ~3.5–4 hearts.
        double desired = Math.max(budget >= 4.5 ? minimumNormal : 0.65, Math.min(maximumSingle, budget * 0.50));
        target.damage(rawDamageFor(target, desired), p);
    }

    private double rawDamageFor(LivingEntity target, double desired) {
        double armor = 0, toughness = 0, protection = 0;
        if (target instanceof Player player) {
            for (ItemStack item : player.getInventory().getArmorContents()) {
                if (item == null || item.getType().isAir()) continue;
                String n = item.getType().name();
                if (n.contains("HELMET")) armor += armorPiece(n, 0);
                else if (n.contains("CHESTPLATE")) armor += armorPiece(n, 1);
                else if (n.contains("LEGGINGS")) armor += armorPiece(n, 2);
                else if (n.contains("BOOTS")) armor += armorPiece(n, 3);
                if (n.startsWith("NETHERITE_")) toughness += 3;
                else if (n.startsWith("DIAMOND_")) toughness += 2;
                for (var enchant : item.getEnchantments().entrySet()) {
                    NamespacedKey key = enchant.getKey().getKey();
                    if (key.getKey().equals("protection")) protection += Math.max(0, enchant.getValue());
                }
            }
        }
        final double a = armor, t = toughness, prot = Math.min(20.0, protection);
        double low = 0.01, high = Math.max(1.0, desired);
        while (mitigatedDamage(high, a, t, prot) < desired && high < 120) high *= 2;
        for (int i = 0; i < 28; i++) {
            double mid = (low + high) / 2;
            if (mitigatedDamage(mid, a, t, prot) < desired) low = mid; else high = mid;
        }
        return high;
    }

    private double armorPiece(String material, int slot) {
        if (material.startsWith("NETHERITE_") || material.startsWith("DIAMOND_")) return switch (slot) { case 0,3 -> 3; case 1 -> 8; default -> 6; };
        if (material.startsWith("IRON_") || material.startsWith("CHAINMAIL_")) return switch (slot) { case 0 -> 2; case 1 -> material.startsWith("IRON_") ? 6 : 5; case 2 -> material.startsWith("IRON_") ? 5 : 4; default -> material.startsWith("IRON_") ? 2 : 1; };
        if (material.startsWith("GOLDEN_")) return switch (slot) { case 0 -> 2; case 1 -> 5; case 2 -> 3; default -> 1; };
        if (material.startsWith("LEATHER_")) return switch (slot) { case 0,3 -> 1; case 1 -> 3; default -> 2; };
        return 0;
    }

    private double mitigatedDamage(double raw, double armor, double toughness, double protection) {
        double reduction = Math.min(20.0, Math.max(armor / 5.0, armor - raw / (2.0 + toughness / 4.0))) / 25.0;
        return raw * (1.0 - reduction) * (1.0 - protection / 25.0);
    }
    private void potion(LivingEntity e, PotionEffectType type, int duration, int amp) { if (e != null && e.isValid()) e.addPotionEffect(new PotionEffect(type, duration, amp, true, true, true)); }
    private void effect(Player p, PotionEffectType type, int duration, int amp) { p.addPotionEffect(new PotionEffect(type, duration, amp, true, false, true)); }
    private void heal(Player p, double amount) { p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + amount)); }
    private void push(Player p, LivingEntity e, double strength, double lift) {
        if (!canAffect(p, e)) return;
        Vector v = e.getLocation().toVector().subtract(p.getLocation().toVector()); if (v.lengthSquared() < 0.001) v = p.getLocation().getDirection();
        e.setVelocity(v.normalize().multiply(strength).setY(lift));
    }
    private void pull(Player p, LivingEntity e, double strength, double lift) {
        if (!canAffect(p, e)) return;
        Vector v = p.getLocation().toVector().subtract(e.getLocation().toVector()); if (v.lengthSquared() > 0.001) e.setVelocity(v.normalize().multiply(strength).setY(lift));
    }
    private void pullTo(Player owner, Location center, LivingEntity target, double strength, double lift) {
        if (center == null || center.getWorld() == null || target == null || !target.isValid() || target.getWorld() != center.getWorld() || !canAffect(owner, target)) return;
        Vector velocity = center.clone().add(0, 0.55, 0).toVector().subtract(target.getLocation().toVector());
        if (velocity.lengthSquared() > 0.001) target.setVelocity(velocity.normalize().multiply(strength).setY(lift));
    }
    private void dash(Player p, double strength, double lift) {
        Vector v = p.getLocation().getDirection().normalize().multiply(strength); v.setY(Math.max(lift, v.getY() * 0.35)); p.setVelocity(v);
    }
    private boolean safeTeleport(Player p, Location to) {
        Location feet = to.clone(); feet.setYaw(p.getLocation().getYaw()); feet.setPitch(p.getLocation().getPitch());
        if (!feet.getBlock().isPassable() || !feet.clone().add(0, 1, 0).getBlock().isPassable()) return false;
        return p.teleport(feet);
    }

    // ---- ElementGems 3.0 command and combat systems -----------------------------------------

    private boolean trustCommand(CommandSender sender, String[] args, boolean list) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (list) {
            List<String> names = getConfig().getStringList("trusted." + p.getUniqueId());
            if (names.isEmpty()) { p.sendMessage(Component.text("Your trust list is empty.", NamedTextColor.GRAY)); return true; }
            p.sendMessage(Component.text("♧ TRUSTED PLAYERS", NamedTextColor.GREEN, TextDecoration.BOLD));
            for (String id : names) {
                try { String name = Bukkit.getOfflinePlayer(UUID.fromString(id)).getName(); p.sendMessage(Component.text("• " + (name == null ? id : name), NamedTextColor.GRAY)); }
                catch (IllegalArgumentException ignored) { }
            }
            return true;
        }
        if (args.length != 1) { p.sendMessage(Component.text("Usage: /trust <player>", NamedTextColor.YELLOW)); return true; }
        org.bukkit.OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null || (!target.hasPlayedBefore() && !target.isOnline())) { p.sendMessage(Component.text("Player not found. They must have joined this server before.", NamedTextColor.RED)); return true; }
        if (target.getUniqueId().equals(p.getUniqueId())) { p.sendMessage(Component.text("You cannot trust yourself.", NamedTextColor.RED)); return true; }
        List<String> ids = new ArrayList<>(getConfig().getStringList("trusted." + p.getUniqueId()));
        if (ids.contains(target.getUniqueId().toString())) { p.sendMessage(Component.text(target.getName() + " is already trusted.", NamedTextColor.YELLOW)); return true; }
        ids.add(target.getUniqueId().toString()); getConfig().set("trusted." + p.getUniqueId(), ids); saveConfig();
        p.sendMessage(Component.text("♧ " + target.getName() + " is now protected from your gem abilities.", NamedTextColor.GREEN));
        return true;
    }

    private boolean untrustCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (args.length != 1) { p.sendMessage(Component.text("Usage: /untrust <player>", NamedTextColor.YELLOW)); return true; }
        org.bukkit.OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null || (!target.hasPlayedBefore() && !target.isOnline())) { p.sendMessage(Component.text("Player not found.", NamedTextColor.RED)); return true; }
        List<String> ids = new ArrayList<>(getConfig().getStringList("trusted." + p.getUniqueId()));
        if (!ids.remove(target.getUniqueId().toString())) { p.sendMessage(Component.text(target.getName() + " is not on your trust list.", NamedTextColor.YELLOW)); return true; }
        getConfig().set("trusted." + p.getUniqueId(), ids); saveConfig();
        p.sendMessage(Component.text("Removed " + target.getName() + " from your trust list.", NamedTextColor.GREEN)); return true;
    }

    private boolean toggleCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (args.length != 1 || !args[0].equalsIgnoreCase("ability")) {
            p.sendMessage(Component.text("Usage: /toggle ability", NamedTextColor.YELLOW)); return true;
        }
        if (abilityChatEnabled.remove(p.getUniqueId())) p.sendMessage(Component.text("Ability chat notices are now OFF.", NamedTextColor.GRAY));
        else { abilityChatEnabled.add(p.getUniqueId()); p.sendMessage(Component.text("Ability chat notices are now ON.", NamedTextColor.GREEN)); }
        return true;
    }

    private boolean isTrusted(Player owner, Player target) {
        if (owner == null || target == null) return false;
        return getConfig().getStringList("trusted." + owner.getUniqueId()).contains(target.getUniqueId().toString());
    }

    private int chargeTicksFor(String gem, int slot) {
        if (gem.equals("prism") && slot == 1) return 36;
        if (gem.equals("magma") && slot == 2) return 44;
        if (gem.equals("volt") && slot == 2) return 50;
        if (gem.equals("echo") && slot == 1) return 32;
        return 0;
    }

    private void beginCharge(Player p, Gem gem, GemState state, int slot, int chargeTicks) {
        cancelCharge(p.getUniqueId(), false);
        Ability ability = slot == 1 ? gem.one() : slot == 2 ? gem.two() : gem.ultimate();
        BarColor color = gem.id().equals("magma") || gem.id().equals("volt") ? BarColor.YELLOW : gem.id().equals("prism") ? BarColor.PURPLE : BarColor.BLUE;
        BossBar bar = Bukkit.createBossBar("✦ " + ability.name() + "  /  CHARGING", color, BarStyle.SEGMENTED_20);
        bar.addPlayer(p); bar.setProgress(0.0); chargeBars.put(p.getUniqueId(), bar);
        p.sendActionBar(Component.text("CHARGING  /  " + ability.name(), TextColor.color(gem.rgb()), TextDecoration.BOLD));
        BukkitTask task = new BukkitRunnable() {
            int elapsed = 0;
            @Override public void run() {
                GemState heldNow = stateOf(p.getInventory().getItemInOffHand());
                if (!p.isOnline() || p.isDead() || heldNow == null || !state.token().equals(heldNow.token()) || !state.id().equals(heldNow.id())) {
                    cancelCharge(p.getUniqueId(), true); cancel(); return;
                }
                elapsed += 2;
                double progress = Math.min(1.0, elapsed / (double) chargeTicks);
                bar.setProgress(progress);
                bar.setTitle("✦ " + ability.name() + "  /  " + Math.round(progress * 100) + "%");
                if (elapsed >= chargeTicks) {
                    cancelCharge(p.getUniqueId(), false);
                    p.playSound(p.getLocation(), "minecraft:block.beacon.activate", SoundCategory.PLAYERS, 0.8f, 1.7f);
                    performAbility(p, gem.id(), slot, lookTarget(p, 24));
                    cancel();
                }
            }
        }.runTaskTimer(this, 0L, 2L);
        chargeTasks.put(p.getUniqueId(), task);
    }

    private void cancelCharge(UUID id, boolean interrupted) {
        BukkitTask task = chargeTasks.remove(id); if (task != null) task.cancel();
        BossBar bar = chargeBars.remove(id); if (bar != null) bar.removeAll();
        if (interrupted) { Player p = Bukkit.getPlayer(id); if (p != null) p.sendActionBar(Component.text("Charge interrupted — keep the gem in your offhand.", NamedTextColor.RED)); }
    }

    private boolean hasAwakenedGem(Player p) {
        for (ItemStack item : p.getInventory().getStorageContents()) {
            GemState state = stateOf(item);
            if (state != null && state.tier() >= 3 && state.pristine() > -3) return true;
        }
        GemState off = stateOf(p.getInventory().getItemInOffHand());
        return off != null && off.tier() >= 3 && off.pristine() > -3;
    }

    private void updateNameStyle(Player p) {
        Component name = hasAwakenedGem(p)
            ? Component.text("✦ " + p.getName(), NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD)
            : Component.text(p.getName(), NamedTextColor.WHITE);
        p.playerListName(name);
        p.displayName(name);
    }

    private void conceal(Player p, int ticksHidden) {
        long until = System.currentTimeMillis() + ticksHidden * 50L;
        concealedUntil.put(p.getUniqueId(), Math.max(until, concealedUntil.getOrDefault(p.getUniqueId(), 0L)));
        for (Player viewer : Bukkit.getOnlinePlayers()) if (!viewer.equals(p)) viewer.hidePlayer(this, p);
        Bukkit.getScheduler().runTaskLater(this, () -> revealIfExpired(p), ticksHidden + 2L);
    }

    private void revealIfExpired(Player p) {
        long until = concealedUntil.getOrDefault(p.getUniqueId(), 0L);
        if (until > System.currentTimeMillis()) return;
        concealedUntil.remove(p.getUniqueId());
        for (Player viewer : Bukkit.getOnlinePlayers()) if (!viewer.equals(p)) viewer.showPlayer(this, p);
    }

    private void tickConcealment() {
        long now = System.currentTimeMillis();
        for (UUID id : new ArrayList<>(concealedUntil.keySet())) if (concealedUntil.getOrDefault(id, 0L) <= now) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) revealIfExpired(p); else concealedUntil.remove(id);
        }
    }

    private boolean terrainProtectionAllows(Player owner, Location at, Material changingTo) {
        if (!getConfig().getBoolean("terrain-effects.enabled", true)) return false;
        if (at == null || at.getWorld() == null || changingTo == null) return false;
        try {
            Plugin worldGuard = Bukkit.getPluginManager().getPlugin("WorldGuard");
            if (worldGuard != null && worldGuard.isEnabled()) {
                Class<?> pluginClass = Class.forName("com.sk89q.worldguard.bukkit.WorldGuardPlugin");
                Object instance = pluginClass.getMethod("inst").invoke(null);
                boolean bypass = false;
                try {
                    Object value = pluginClass.getMethod("hasBypass", Player.class, World.class).invoke(instance, owner, at.getWorld());
                    bypass = Boolean.TRUE.equals(value);
                } catch (ReflectiveOperationException ignored) { }
                if (!bypass) {
                    Class<?> adapter = Class.forName("com.sk89q.worldguard.bukkit.BukkitAdapter");
                    Object wgLocation = adapter.getMethod("adapt", Location.class).invoke(null, at);
                    Object localPlayer = pluginClass.getMethod("wrapPlayer", Player.class).invoke(instance, owner);
                    Class<?> worldGuardClass = Class.forName("com.sk89q.worldguard.WorldGuard");
                    Object wg = worldGuardClass.getMethod("getInstance").invoke(null);
                    Object platform = wg.getClass().getMethod("getPlatform").invoke(wg);
                    Object regions = platform.getClass().getMethod("getRegionContainer").invoke(platform);
                    Object query = regions.getClass().getMethod("createQuery").invoke(regions);
                    Boolean allowed = null;
                    for (Method method : query.getClass().getMethods()) {
                        if (method.getName().equals("testBuild") && method.getParameterCount() == 2) {
                            Object result = method.invoke(query, wgLocation, localPlayer);
                            if (result instanceof Boolean value) { allowed = value; break; }
                        }
                    }
                    if (!Boolean.TRUE.equals(allowed)) return false;
                }
            }

            Plugin grief = Bukkit.getPluginManager().getPlugin("GriefPrevention");
            if (grief != null && grief.isEnabled()) {
                Object dataStore = grief.getClass().getMethod("getDataStore").invoke(grief);
                Class<?> claimClass = Class.forName("me.ryanhamshire.GriefPrevention.Claim");
                Object claim = dataStore.getClass().getMethod("getClaimAt", Location.class, boolean.class, claimClass)
                    .invoke(dataStore, at, true, null);
                if (claim != null) {
                    Object reason = claimClass.getMethod("allowBuild", Player.class, Material.class).invoke(claim, owner, changingTo);
                    if (reason != null) return false;
                }
            }

            if (getConfig().getBoolean("terrain-effects.fail-closed-on-unknown-protection-plugin", true)) {
                for (String name : List.of("Lands", "Towny", "Residence", "PlotSquared", "RedProtect", "GriefDefender", "HuskClaims")) {
                    Plugin protection = Bukkit.getPluginManager().getPlugin(name);
                    if (protection != null && protection.isEnabled()) return false;
                }
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError ex) {
            getLogger().warning("A protection check could not be completed; temporary terrain edits are disabled at " + at.getWorld().getName() + ".");
            return false;
        }
    }

    private boolean setTemporaryBlock(Player owner, Location location, Material material, int durationTicks) {
        if (location == null || location.getWorld() == null || !terrainProtectionAllows(owner, location, material)) return false;
        Location key = new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
        Block block = key.getBlock();
        String existingType = block.getType().name();
        if (Set.of("BEDROCK", "BARRIER", "END_PORTAL", "END_PORTAL_FRAME", "END_GATEWAY", "NETHER_PORTAL",
                "STRUCTURE_BLOCK", "JIGSAW", "COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK",
                "SPAWNER", "END_CRYSTAL").contains(existingType)) return false;
        if (block.getType() == material || block.getState() instanceof TileState || block.getState() instanceof Container || block.getType().isInteractable()) return false;
        if (!block.getType().isAir() && !block.getType().isSolid()) return false;
        TemporaryBlock existing = temporaryBlocks.get(key);
        BlockState original = existing == null ? block.getState() : existing.original();
        if (existing == null) temporaryBlocks.put(key, new TemporaryBlock(original, material));
        else temporaryBlocks.put(key, new TemporaryBlock(existing.original(), material));
        block.setType(material, false);
        BlockData placedData = block.getBlockData();
        if (placedData instanceof org.bukkit.block.data.type.Leaves leaves) {
            leaves.setPersistent(true); // Prevent temporary root cages from naturally decaying before restoration.
            block.setBlockData(leaves, false);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> restoreTemporaryBlock(key, material), durationTicks);
        return true;
    }

    private void restoreTemporaryBlock(Location location, Material expected) {
        TemporaryBlock temp = temporaryBlocks.get(location);
        if (temp == null || temp.placed() != expected) return;
        Block block = location.getBlock();
        if (block.getType() == expected) temp.original().update(true, false);
        temporaryBlocks.remove(location);
    }

    private void restoreAllTemporaryBlocks() {
        for (Map.Entry<Location, TemporaryBlock> entry : new ArrayList<>(temporaryBlocks.entrySet())) {
            if (entry.getKey().getWorld() != null && entry.getKey().getBlock().getType() == entry.getValue().placed()) entry.getValue().original().update(true, false);
        }
        temporaryBlocks.clear();
    }

    private void temporaryFloor(Player owner, Location center, int radius, Material material, int durationTicks) {
        int y = center.getBlockY() - 1;
        for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
            if (x*x + z*z > radius*radius) continue;
            Location floor = new Location(center.getWorld(), center.getBlockX()+x, y, center.getBlockZ()+z);
            if (floor.getBlock().getType().isSolid()) setTemporaryBlock(owner, floor, material, durationTicks);
        }
    }

    private void temporaryTrail(Player owner, Location start, Vector direction, int length, Material material, int durationTicks) {
        Vector flat = direction.clone().setY(0).normalize();
        for (int i = 0; i < length; i++) {
            Location floor = start.clone().add(flat.clone().multiply(i)); floor.setY(floor.getBlockY()-1);
            if (floor.getBlock().getType().isSolid()) setTemporaryBlock(owner, floor, material, durationTicks);
        }
    }

    private void temporaryWall(Player owner, Location center, Vector direction, int width, int height, Material material, int durationTicks) {
        Vector flat = direction.clone().setY(0).normalize(); Vector right = new Vector(-flat.getZ(), 0, flat.getX());
        Location base = center.clone().add(flat.clone().multiply(2));
        for (int x = -width/2; x <= width/2; x++) for (int y = 0; y < height; y++) {
            Location at = base.clone().add(right.clone().multiply(x)).add(0, y, 0);
            if (at.getBlock().getType().isAir()) setTemporaryBlock(owner, at, material, durationTicks);
        }
    }

    private void temporaryCage(Player owner, LivingEntity target, Material material, int durationTicks) {
        if (target == null || !target.isValid() || (target != owner && !canAffect(owner, target))) return;
        Location base = target.getLocation().getBlock().getLocation();
        for (int y = 0; y <= 2; y++) for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8.0;
            Location at = base.clone().add(Math.round(Math.cos(a)*1.2), y, Math.round(Math.sin(a)*1.2));
            if (at.getBlock().getType().isAir()) setTemporaryBlock(owner, at, material, durationTicks);
        }
    }

    private BlockDisplay displayBlock(Location at, Material material) {
        if (at == null || at.getWorld() == null || !material.isBlock()) return null;
        try {
            BlockDisplay display = at.getWorld().spawn(at, BlockDisplay.class);
            display.setBlock(material.createBlockData());
            display.setGravity(false);
            display.setInterpolationDuration(2);
            display.setTeleportDuration(2);
            display.setViewRange(1.6f);
            activeDisplays.add(display);
            return display;
        } catch (IllegalArgumentException ex) { return null; }
    }

    private void removeDisplay(BlockDisplay display) {
        if (display == null) return;
        activeDisplays.remove(display);
        if (display.isValid()) display.remove();
    }

    private void removeDisplaysLater(List<BlockDisplay> displays, long delay) {
        Bukkit.getScheduler().runTaskLater(this, () -> displays.forEach(this::removeDisplay), delay);
    }

    private void displayProjectile(Player owner, Material material, double range, double speed, double radius,
                                   double damageBudget, PotionEffectType effect, int effectTicks, int effectAmp) {
        Location origin = owner.getEyeLocation().clone().add(owner.getEyeLocation().getDirection().multiply(1.2));
        Vector dir = owner.getEyeLocation().getDirection().normalize();
        BlockDisplay projectile = displayBlock(origin, material);
        if (projectile == null) return;
        new BukkitRunnable() {
            double travelled = 0;
            @Override public void run() {
                if (!owner.isOnline() || !projectile.isValid() || travelled >= range) { removeDisplay(projectile); cancel(); return; }
                Location next = projectile.getLocation().add(dir.clone().multiply(speed));
                if (!next.getBlock().isPassable()) { particle(next, "BLOCK", 18, 0.25, 0.25, 0.25, 0.05, 0xFFFFFF, 1f); removeDisplay(projectile); cancel(); return; }
                projectile.teleport(next); travelled += speed;
                for (LivingEntity target : nearby(next, radius, owner)) {
                    strikeImpact(owner, target, damageBudget, material, 0.75, 0.25);
                    if (effect != null) potion(target, effect, effectTicks, effectAmp);
                    if (material == Material.SLIME_BLOCK) corrodeArmor(target);
                    if (material == Material.PACKED_ICE) {
                        temporaryCage(owner, target, Material.PACKED_ICE, 42);
                        if (target instanceof Player player) lockMovement(player, 28);
                        else immobilize(target, 28);
                    }
                    removeDisplay(projectile); cancel(); return;
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void animatedBlockWave(Player owner, Vector direction, int length, int width, int height,
                                   Material material, double damageBudget, PotionEffectType effect, int effectTicks, int effectAmp,
                                   double knockback, double lift) {
        Vector forward = direction.clone().setY(0).normalize(); Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = owner.getLocation().clone().add(0, 0.15, 0);
        List<BlockDisplay> wall = new ArrayList<>();
        for (int x = -width/2; x <= width/2; x++) for (int y = 0; y < height; y++) {
            BlockDisplay d = displayBlock(origin.clone().add(forward.clone().multiply(1)).add(right.clone().multiply(x)).add(0,y,0), material);
            if (d != null) wall.add(d);
        }
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (!owner.isOnline() || step >= length) { wall.forEach(ElementalGemsPlugin.this::removeDisplay); cancel(); return; }
                Location front = origin.clone().add(forward.clone().multiply(step+1));
                int index = 0;
                for (int x=-width/2; x<=width/2; x++) for (int y=0; y<height; y++) {
                    if (index < wall.size() && wall.get(index).isValid()) wall.get(index).teleport(front.clone().add(right.clone().multiply(x)).add(0,y,0));
                    index++;
                }
                for (LivingEntity e : nearby(front, width/2.0+1.1, owner)) {
                    if (!hit.add(e.getUniqueId()) || e.getLocation().distanceSquared(front) > (width/2.0+1.3)*(width/2.0+1.3)) continue;
                    hit(owner, e, damageBudget); if (effect != null) potion(e, effect, effectTicks, effectAmp); push(owner, e, knockback, lift);
                    if (e instanceof Player player) player.setFireTicks(0);
                }
                if (step % 2 == 0) particle(front, "SPLASH", 6, width*0.3, 0.4, width*0.3, 0.02, 0x8BEAFF, 1f);
                step++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void animatedWaterWave(Player owner, Vector direction, int length, int width, int height,
                                   double damageBudget, int waterLifeTicks) {
        Vector forward = direction.clone().setY(0).normalize();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = owner.getLocation().clone().add(0, 0.05, 0);
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (!owner.isOnline() || step >= length) { cancel(); return; }
                Location front = origin.clone().add(forward.clone().multiply(step + 1));
                for (int side = -width / 2; side <= width / 2; side++) {
                    for (int y = 0; y < height; y++) {
                        Location water = front.clone().add(right.clone().multiply(side)).add(0, y, 0);
                        if (water.getBlock().getType().isAir()) setTemporaryBlock(owner, water, Material.WATER, waterLifeTicks);
                    }
                }
                for (LivingEntity entity : nearby(front, width / 2.0 + 1.25, owner)) {
                    if (!hit.add(entity.getUniqueId())) continue;
                    if (entity.getLocation().distanceSquared(front) <= Math.pow(width / 2.0 + 1.25, 2)) {
                        hit(owner, entity, damageBudget);
                        potion(entity, PotionEffectType.SLOWNESS, 65, 1);
                        push(owner, entity, 1.0, 0.45);
                        entity.setFireTicks(0);
                    }
                }
                owner.getWorld().playSound(front, "minecraft:entity.player.splash", SoundCategory.PLAYERS, 0.6f, 0.85f + step * 0.015f);
                step++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private List<BlockDisplay> displayRing(Location center, Material material, int count, double radius, double y) {
        List<BlockDisplay> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double a = i * Math.PI * 2 / count;
            BlockDisplay d = displayBlock(center.clone().add(Math.cos(a)*radius, y, Math.sin(a)*radius), material);
            if (d != null) out.add(d);
        }
        return out;
    }

    private void animatedRing(Location center, Material material, int count, double radius, double y, int durationTicks, double spin) {
        List<BlockDisplay> blocks = displayRing(center, material, count, radius, y);
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (age >= durationTicks) { blocks.forEach(ElementalGemsPlugin.this::removeDisplay); cancel(); return; }
                for (int i=0;i<blocks.size();i++) {
                    BlockDisplay d = blocks.get(i); if (!d.isValid()) continue;
                    double a = i*Math.PI*2/count + age*spin;
                    d.teleport(center.clone().add(Math.cos(a)*radius, y + Math.sin(a*2)*0.25, Math.sin(a)*radius));
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void gravityDisplay(Player owner, Location center, double radius, int durationTicks, int rgb, Material core, double finalDamage) {
        BlockDisplay centerBlock = displayBlock(center.clone().add(0, 0.8, 0), core);
        List<BlockDisplay> debris = new ArrayList<>();
        for (int i=0;i<8;i++) {
            double a=i*Math.PI/4;
            BlockDisplay d=displayBlock(center.clone().add(Math.cos(a)*radius, 0.5+(i%3)*0.45, Math.sin(a)*radius), i%2==0?Material.OBSIDIAN:Material.CRYING_OBSIDIAN);
            if (d!=null) debris.add(d);
        }
        new BukkitRunnable() {
            int age=0; Set<UUID> hit=new HashSet<>();
            @Override public void run() {
                if (!owner.isOnline() || age>=durationTicks) {
                    novaAt(center, radius*0.9, rgb, 28);
                    for (LivingEntity e : nearby(center, radius + 1, owner)) {
                        if (hit.add(e.getUniqueId())) strikeImpact(owner, e, finalDamage, core, 1.25, 0.6);
                    }
                    removeDisplay(centerBlock); debris.forEach(ElementalGemsPlugin.this::removeDisplay); cancel(); return;
                }
                double r = radius * (1.0 - age/100.0);
                for(int i=0;i<debris.size();i++) { BlockDisplay d=debris.get(i); if(!d.isValid())continue; double a=age*0.15+i*Math.PI*2/debris.size(); d.teleport(center.clone().add(Math.cos(a)*Math.max(0.8,r),0.7+Math.sin(a*1.7)*0.7,Math.sin(a)*Math.max(0.8,r))); }
                for (LivingEntity e : nearby(center, radius, owner)) {
                    pullTo(owner, center, e, Math.min(1.35, 0.55 + age * 0.015), 0.14);
                }
                if (age % 8 == 0) {
                    particle(center, "REVERSE_PORTAL", 14, 0.35, 0.45, 0.35, 0.06, rgb, 1f);
                    spiral(center.clone().add(0, 0.45, 0), Math.max(1.0, r), 2.0, 18, "REVERSE_PORTAL", rgb);
                }
                age+=2;
            }
        }.runTaskTimer(this,0L,2L);
    }

    private void cinderCut(Player owner, Vector direction, int range, double damage) {
        Vector forward = direction.clone().setY(0).normalize();
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = owner.getEyeLocation().clone();
        List<BlockDisplay> blades = new ArrayList<>();
        List<Vector> paths = new ArrayList<>();
        for (int i = -1; i <= 1; i++) {
            Vector path = forward.clone().add(side.clone().multiply(i * 0.16)).normalize();
            BlockDisplay blade = displayBlock(origin.clone().add(path.clone().multiply(0.7)), i == 0 ? Material.BLACKSTONE : Material.BASALT);
            if (blade != null) {
                blades.add(blade);
                paths.add(path);
            }
        }
        Set<UUID> struck = new HashSet<>();
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= range * 2 || blades.isEmpty()) {
                    blades.forEach(ElementalGemsPlugin.this::removeDisplay);
                    cancel();
                    return;
                }
                for (int i = blades.size() - 1; i >= 0; i--) {
                    BlockDisplay blade = blades.get(i);
                    Vector path = paths.get(i);
                    Location next = origin.clone().add(path.clone().multiply(0.7 + age * 0.48));
                    if (!next.getBlock().isPassable()) {
                        particle(next, "WHITE_ASH", 6, 0.15, 0.2, 0.15, 0.01, 0xA6A6A6, 0.9f);
                        removeDisplay(blade);
                        blades.remove(i);
                        paths.remove(i);
                        continue;
                    }
                    blade.teleport(next);
                    particle(next, "WHITE_ASH", 2, 0.04, 0.06, 0.04, 0.01, 0xA6A6A6, 0.7f);
                    LivingEntity victim = nearby(next, 1.0, owner).stream()
                        .filter(e -> !struck.contains(e.getUniqueId()))
                        .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(next)))
                        .orElse(null);
                    if (victim != null) {
                        struck.add(victim.getUniqueId());
                        strikeImpact(owner, victim, damage, Material.BLACKSTONE, 0.85, 0.22);
                        removeDisplay(blade);
                        blades.remove(i);
                        paths.remove(i);
                    }
                }
                age++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void solarCrown(Player owner, Location center, double radius, double damage, int terrainTicks) {
        List<BlockDisplay> crown = new ArrayList<>();
        BlockDisplay core = displayBlock(center.clone().add(0, 9, 0), Material.MAGMA_BLOCK);
        if (core != null) crown.add(core);
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            BlockDisplay flare = displayBlock(center.clone().add(Math.cos(angle) * 2.4, 8.2, Math.sin(angle) * 2.4),
                i % 2 == 0 ? Material.ORANGE_GLAZED_TERRACOTTA : Material.MAGMA_BLOCK);
            if (flare != null) crown.add(flare);
        }
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= 18) {
                    crown.forEach(ElementalGemsPlugin.this::removeDisplay);
                    temporaryFloor(owner, center, (int) Math.ceil(radius), Material.MAGMA_BLOCK, terrainTicks);
                    temporaryFloor(owner, center, 2, Material.NETHERRACK, terrainTicks);
                    novaAt(center.clone().add(0, 0.5, 0), radius, 0xFF6A16, 36);
                    Set<UUID> struck = new HashSet<>();
                    for (LivingEntity e : nearby(center, radius, owner)) {
                        if (struck.add(e.getUniqueId())) {
                            strikeImpact(owner, e, damage, Material.MAGMA_BLOCK, 1.1, 0.65);
                            e.setFireTicks(100);
                        }
                    }
                    owner.getWorld().playSound(center, "minecraft:entity.generic.explode", SoundCategory.PLAYERS, 1.25f, 0.55f);
                    cancel();
                    return;
                }
                double y = 9.0 - age * 0.43;
                if (core != null && core.isValid()) core.teleport(center.clone().add(0, y, 0));
                for (int i = 1; i < crown.size(); i++) {
                    double angle = age * 0.16 + (i - 1) * Math.PI / 4;
                    crown.get(i).teleport(center.clone().add(Math.cos(angle) * (2.4 - age * 0.045),
                        y - 0.8 + Math.sin(angle * 2) * 0.35, Math.sin(angle) * (2.4 - age * 0.045)));
                }
                if (age % 3 == 0) particle(center.clone().add(0, y, 0), "FLAME", 8, 0.4, 0.35, 0.4, 0.02, 0xFF6A16, 1f);
                age++;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void cinderFront(Player owner, Vector direction, int length, double damage) {
        Vector forward = direction.clone().setY(0).normalize();
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = owner.getLocation().clone().add(0, 0.4, 0);
        List<BlockDisplay> debris = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            double lateral = ((i % 5) - 2) * 0.65;
            double height = 0.2 + (i % 4) * 0.62;
            Location at = origin.clone().add(forward.clone().multiply((i % 3) * 0.45)).add(side.clone().multiply(lateral)).add(0, height, 0);
            BlockDisplay bit = displayBlock(at, i % 3 == 0 ? Material.BLACKSTONE : Material.BASALT);
            if (bit != null) debris.add(bit);
        }
        Set<UUID> struck = new HashSet<>();
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= length * 2) {
                    debris.forEach(ElementalGemsPlugin.this::removeDisplay);
                    cancel();
                    return;
                }
                Location front = origin.clone().add(forward.clone().multiply(age * 0.5));
                for (int i = 0; i < debris.size(); i++) {
                    BlockDisplay bit = debris.get(i);
                    double lateral = ((i % 5) - 2) * 0.65;
                    double height = 0.2 + (i % 4) * 0.62;
                    Location at = front.clone().add(forward.clone().multiply((i % 3) * 0.45))
                        .add(side.clone().multiply(lateral)).add(0, height + Math.sin(age * 0.25 + i) * 0.18, 0);
                    bit.teleport(at);
                }
                if (age % 2 == 0) {
                    particle(front.clone().add(0, 1.0, 0), "WHITE_ASH", 18, 1.0, 0.8, 1.0, 0.02, 0xA6A6A6, 1f);
                    for (LivingEntity e : nearby(front, 2.25, owner)) {
                        if (struck.add(e.getUniqueId())) {
                            strikeImpact(owner, e, damage, Material.BASALT, 1.2, 0.35);
                            e.setFireTicks(70);
                        }
                    }
                }
                age++;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void echoRay(Player owner, double range, double damage) {
        Location start = owner.getEyeLocation().clone();
        Vector direction = start.getDirection().normalize();
        Location end = start.clone().add(direction.clone().multiply(range));
        drawBeam(start, end, "SONIC_BOOM", 0x39C9B6, 42);
        spiral(start.clone().add(direction.clone().multiply(range * 0.45)), 1.25, 0.8, 36, "SCULK_SOUL", 0x39C9B6);
        Set<UUID> struck = new HashSet<>();
        for (LivingEntity e : lineTargets(owner, direction, range, 1.35)) {
            if (!struck.add(e.getUniqueId())) continue;
            strikeImpact(owner, e, damage, Material.QUARTZ_BLOCK, 1.0, 0.3);
        }
    }

    private void nightmareBurst(Player owner, double range, double damage) {
        coneVisual(owner, range, 0xC6A0FF, "WITCH");
        for (LivingEntity e : coneTargets(owner, range, 0.72)) {
            strikeImpact(owner, e, damage, Material.PURPLE_STAINED_GLASS, 0.65, 0.2);
            potion(e, PotionEffectType.DARKNESS, 28, 0);
        }
        Location focal = owner.getEyeLocation().clone().add(owner.getEyeLocation().getDirection().multiply(range * 0.6));
        for (int i = 0; i < 5; i++) {
            double angle = i * Math.PI * 2 / 5;
            BlockDisplay shard = displayBlock(focal.clone().add(Math.cos(angle) * 0.8, (i % 2) * 0.4, Math.sin(angle) * 0.8),
                Material.PURPLE_STAINED_GLASS);
            if (shard != null) removeDisplaysLater(List.of(shard), 18L);
        }
    }

    private void displayDome(Location center, Material material, double radius, int rings, int segments, int lifetime) {
        List<BlockDisplay> parts = new ArrayList<>();
        for (int y=0;y<rings;y++) {
            double phi = Math.PI*(y+1)/(rings+1);
            double ringRadius = radius*Math.sin(phi);
            double height = radius*Math.cos(phi);
            for(int i=0;i<segments;i++) {
                double a = i*Math.PI*2/segments;
                BlockDisplay d=displayBlock(center.clone().add(Math.cos(a)*ringRadius,height,Math.sin(a)*ringRadius),material);
                if(d!=null)parts.add(d);
            }
        }
        removeDisplaysLater(parts,lifetime);
    }

    private void animatedPylon(Player owner, Location point, Material material, long delay, double damageBudget) {
        BlockDisplay pylon=displayBlock(point.clone().add(0,-2,0),material);
        if(pylon==null)return;
        new BukkitRunnable(){ int rise=0; @Override public void run(){
            if(!owner.isOnline()||rise>=8){
                for(LivingEntity e:nearby(point,2.5,owner)){hit(owner,e,damageBudget);push(owner,e,0.7,0.85);}
                particle(point,"EXPLOSION",2,0.25,0.3,0.25,0.02,0xFFF0A0,1f); removeDisplay(pylon); cancel(); return;
            }
            pylon.teleport(point.clone().add(0,-2+rise*0.32,0)); rise++;
        }}.runTaskTimer(this,delay,2L);
    }

    private void performAbilityV4(Player p, String id, int slot, LivingEntity target) {
        Vector forward = flatDirection(p);
        Location center = target == null
            ? p.getLocation().clone().add(forward.clone().multiply(5))
            : target.getLocation().clone();

        switch (id) {
            case "tide" -> {
                if (slot == 1) {
                    Location start = p.getLocation().clone();
                    dash(p, 1.6, 0.12);
                    temporaryTrail(p, start, forward, 7, Material.BLUE_ICE, 100);
                    animatedWaterWave(p, forward, 9, 5, 2, 6.0, 100);
                    play(p, "minecraft:entity.dolphin.splash", 1.15f, 1.15f);
                } else if (slot == 2) {
                    tidalVortex(p, center, 4.2, 84);
                    play(p, "minecraft:block.conduit.activate", 1.1f, 0.65f);
                } else {
                    animatedWaterWave(p, forward, 17, 7, 3, 14.0, 120);
                    temporaryFloor(p, center, 4, Material.PRISMARINE, 100);
                    play(p, "minecraft:entity.ender_dragon.flap", 1.2f, 0.55f);
                }
            }
            case "gale" -> {
                if (slot == 1) {
                    p.setVelocity(new Vector(p.getVelocity().getX() * 0.35, 1.15, p.getVelocity().getZ() * 0.35));
                    rotatingGuard(p, Material.WHITE_STAINED_GLASS, 30, 1.35, 0.95);
                    for (Entity e : p.getNearbyEntities(5, 4, 5))
                        if (e instanceof Projectile projectile) projectile.setVelocity(projectile.getVelocity().multiply(-0.9));
                    play(p, "minecraft:entity.phantom.flap", 1.15f, 1.45f);
                } else if (slot == 2) {
                    animatedBlockWave(p, forward, 15, 1, 3, Material.CALCITE, 9.0, null, 0, 0, 1.2, 0.25);
                    drawArc(p, 8, 1.15, "SWEEP_ATTACK", 0xEAF7FF);
                    play(p, "minecraft:entity.warden.sonic_boom", 1.0f, 1.2f);
                } else {
                    cycloneFunnel(p, center, Material.WHITE_STAINED_GLASS, 7.0, 78, 13.0);
                    play(p, "minecraft:entity.warden.sonic_boom", 1.15f, 1.4f);
                }
            }
            case "terra" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.COBBLESTONE, 16, 0.8, 1.7, 8.0, null, 0, 0);
                    play(p, "minecraft:block.stone.break", 1.0f, 0.7f);
                } else if (slot == 2) {
                    temporaryWall(p, p.getLocation(), forward, 5, 4, Material.POLISHED_DEEPSLATE, 180);
                    Location impact = p.getLocation().clone().add(forward.clone().multiply(3));
                    for (LivingEntity e : nearby(impact, 3.0, p))
                        strikeImpact(p, e, 6.0, Material.DEEPSLATE, 1.0, 0.35);
                    play(p, "minecraft:block.deepslate.break", 1.1f, 0.55f);
                } else {
                    eruptLine(p, center.clone().subtract(forward.clone().multiply(5)), forward, 12,
                        Material.DEEPSLATE, Material.DEEPSLATE_BRICKS, 13.5, 2);
                    play(p, "minecraft:entity.generic.explode", 1.15f, 0.5f);
                }
            }
            case "pyre" -> {
                if (slot == 1) {
                    Location start = p.getLocation().clone();
                    dash(p, 1.85, 0.15);
                    temporaryTrail(p, start, forward, 8, Material.NETHERRACK, 220);
                    for (LivingEntity e : lineTargets(p, forward, 8, 1.5)) {
                        strikeImpact(p, e, 7.0, Material.MAGMA_BLOCK, 0.9, 0.35);
                        e.setFireTicks(100);
                    }
                    play(p, "minecraft:item.firecharge.use", 1.1f, 1.1f);
                } else if (slot == 2) {
                    eruptLine(p, center.clone().subtract(forward.clone().multiply(4)), forward, 9,
                        Material.MAGMA_BLOCK, Material.NETHERRACK, 10.0, 2);
                    temporaryFloor(p, center, 3, Material.MAGMA_BLOCK, 180);
                    play(p, "minecraft:entity.blaze.shoot", 1.2f, 0.65f);
                } else {
                    solarCrown(p, center, 6.5, 15.0, 205);
                    play(p, "minecraft:entity.generic.explode", 1.3f, 0.55f);
                }
            }
            case "alloy" -> {
                if (slot == 1) {
                    guardUntil.put(p.getUniqueId(), System.currentTimeMillis() + 6500L);
                    rotatingGuard(p, Material.IRON_BLOCK, 120, 1.35, 1.0);
                    effect(p, PotionEffectType.RESISTANCE, 80, 1);
                    play(p, "minecraft:block.anvil.land", 1.0f, 1.15f);
                } else if (slot == 2) {
                    displayProjectile(p, Material.IRON_BLOCK, 18, 1.05, 1.4, 9.0, null, 0, 0);
                    play(p, "minecraft:block.anvil.use", 1.0f, 0.8f);
                } else {
                    for (LivingEntity e : nearby(center, 7.0, p)) {
                        pullTo(p, center, e, 0.85, 0.16);
                        temporaryCage(p, e, Material.IRON_BARS, 100);
                    }
                    rotatingGuardAt(center, Material.IRON_BLOCK, 72, 5.0, 0.7);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(center, 7.0, p))
                            strikeImpact(p, e, 14.0, Material.IRON_BLOCK, 1.35, 0.75);
                    }, 68L);
                    play(p, "minecraft:block.anvil.land", 1.3f, 0.5f);
                }
            }
            case "wraith" -> {
                if (slot == 1) {
                    Location origin = p.getLocation().clone();
                    conceal(p, 88);
                    dash(p, 1.45, 0.12);
                    soulAfterimages(p, 5);
                    soulGate(origin, 40);
                    play(p, "minecraft:entity.ghast.scream", 0.7f, 1.6f);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy to bind Soul Tether.", NamedTextColor.YELLOW)); return; }
                    soulTethers.put(p.getUniqueId(), target.getUniqueId());
                    soulTetherUntil.put(p.getUniqueId(), System.currentTimeMillis() + 6500L);
                    startTetherVisual(p, target, 130, 0x48D9D0, "SOUL");
                    strikeImpact(p, target, 5.0, Material.SOUL_SAND, 0.2, 0.05);
                    play(p, "minecraft:entity.allay.ambient_with_item", 1.0f, 0.65f);
                } else {
                    soulCourt(p, center, 4.5, 3, 14.0);
                    play(p, "minecraft:entity.evoker.prepare_summon", 1.1f, 0.6f);
                }
            }
            case "flora" -> {
                if (slot == 1) {
                    Location rootPoint = target == null ? center : target.getLocation().clone();
                    temporaryFloor(p, rootPoint, 2, Material.MOSS_BLOCK, 120);
                    rootSnare(p, rootPoint, 2.5, 48, 0xF58BCB);
                    for (LivingEntity e : nearby(rootPoint, 2.5, p))
                        strikeImpact(p, e, 6.0, Material.ROOTED_DIRT, 0.3, 0.05);
                    play(p, "minecraft:block.roots.place", 1.1f, 0.65f);
                } else if (slot == 2) {
                    temporaryWall(p, p.getLocation(), forward, 5, 4, Material.OAK_LOG, 180);
                    canopyBridge(p, p.getLocation().clone().add(forward.clone().multiply(2)), forward, 5, 160);
                    healTrustedNearby(p, 7.0, 3.0);
                    play(p, "minecraft:block.azalea.break", 1.1f, 0.65f);
                } else {
                    rootGarden(p, center, 6.0, 58, 13.0);
                    healTrustedAt(p, center, 6.0, 4.0);
                    play(p, "minecraft:block.beehive.shear", 1.0f, 0.6f);
                }
            }
            case "rift" -> {
                if (slot == 1) {
                    Location from = p.getLocation().clone();
                    Location to = from.clone().add(forward.clone().multiply(11));
                    for (int i = 0; i < 8 && (!to.getBlock().isPassable() || !to.clone().add(0, 1, 0).getBlock().isPassable()); i++)
                        to.subtract(forward.clone());
                    riftGate(from, 38);
                    if (safeTeleport(p, to)) riftGate(to, 38);
                    play(p, "minecraft:entity.enderman.teleport", 1.0f, 0.8f);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy to exchange places.", NamedTextColor.YELLOW)); return; }
                    Location casterFrom = p.getLocation().clone();
                    Location targetFrom = target.getLocation().clone();
                    if (safeTeleport(p, targetFrom) && target.teleport(casterFrom)) {
                        riftGate(casterFrom, 42);
                        riftGate(targetFrom, 42);
                        strikeImpact(p, target, 5.0, Material.PURPLE_STAINED_GLASS, 0.45, 0.15);
                    }
                    play(p, "minecraft:entity.enderman.teleport", 1.0f, 0.6f);
                } else {
                    riftShear(p, center, 7.0, 15.0);
                    play(p, "minecraft:block.portal.travel", 1.1f, 0.55f);
                }
            }
            case "chrono" -> {
                if (slot == 1) {
                    Deque<Snapshot> snapshots = history.get(p.getUniqueId());
                    Snapshot snapshot = snapshots == null ? null : snapshots.stream()
                        .filter(x -> System.currentTimeMillis() - x.at() >= 2500 && System.currentTimeMillis() - x.at() <= 6500)
                        .findFirst().orElse(null);
                    if (snapshot == null) {
                        p.sendActionBar(Component.text("No safe rewind snapshot is available.", NamedTextColor.YELLOW));
                    } else {
                        Location old = p.getLocation().clone();
                        safeTeleport(p, snapshot.location());
                        heal(p, Math.max(0, Math.min(3.0, snapshot.health() - p.getHealth())));
                        clockFlash(old);
                        clockFlash(p.getLocation());
                    }
                    play(p, "minecraft:block.note_block.chime", 1.0f, 1.35f);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy to stop their clock.", NamedTextColor.YELLOW)); return; }
                    temporaryCage(p, target, Material.YELLOW_STAINED_GLASS, 62);
                    if (target instanceof Player player) lockMovement(player, 48); else immobilize(target, 48);
                    rotatingPointClock(target.getLocation().clone().add(0, 1, 0), 48);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (target.isValid() && canAffect(p, target))
                            strikeImpact(p, target, 8.0, Material.YELLOW_STAINED_GLASS, 0.4, 0.08);
                    }, 46L);
                    play(p, "minecraft:block.amethyst_block.chime", 1.0f, 0.55f);
                } else {
                    temporalParadox(p, center, 8.0, 72, 14.0);
                    play(p, "minecraft:block.conduit.deactivate", 1.1f, 0.6f);
                }
            }
            case "prism" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target before releasing Shard Relay.", NamedTextColor.YELLOW)); return; }
                    Set<UUID> struckByVolley = new HashSet<>();
                    for (int i = 0; i < 6; i++) {
                        final int shard = i;
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            if (!p.isOnline() || !target.isValid() || !canAffect(p, target)) return;
                            Location mark = target.getLocation().clone().add((shard % 3 - 1) * 0.4, 0.8 + (shard / 3) * 0.35, 0);
                            displayProjectileAt(p, mark, Material.AMETHYST_BLOCK, 28, 0.82, 5.2, struckByVolley);
                        }, i * 3L);
                    }
                    play(p, "minecraft:block.amethyst_block.chime", 1.0f, 1.65f);
                } else if (slot == 2) {
                    guardUntil.put(p.getUniqueId(), System.currentTimeMillis() + 5200L);
                    rotatingGuard(p, Material.AMETHYST_BLOCK, 104, 1.7, 1.1);
                    effect(p, PotionEffectType.RESISTANCE, 70, 1);
                    for (LivingEntity e : nearby(p.getLocation(), 2.5, p)) push(p, e, 1.0, 0.25);
                    play(p, "minecraft:block.glass.break", 1.0f, 1.2f);
                } else {
                    crystalCathedral(p, center, 6.0, 7, 14.0);
                    play(p, "minecraft:entity.ender_dragon.growl", 1.0f, 0.7f);
                }
            }
            case "mire" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.MUD, 15, 0.85, 1.65, 7.0, null, 0, 0);
                    play(p, "minecraft:block.mud.place", 1.0f, 0.7f);
                } else if (slot == 2) {
                    temporaryFloor(p, center, 4, Material.MUD, 180);
                    temporaryFloor(p, center, 2, Material.ROOTED_DIRT, 180);
                    mudSink(p, center, 4.5, 76, 8.0);
                    play(p, "minecraft:entity.slime.squish", 1.15f, 0.6f);
                } else {
                    temporaryFloor(p, center, 7, Material.MUD, 230);
                    temporaryFloor(p, center, 3, Material.MUD_BRICKS, 230);
                    mudSink(p, center, 7.0, 105, 14.0);
                    play(p, "minecraft:block.bubble_column.upwards_ambient", 1.0f, 0.5f);
                }
            }
            case "magma" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.MAGMA_BLOCK, 15, 0.82, 1.7, 8.0, null, 0, 0);
                    play(p, "minecraft:block.lava.pop", 1.15f, 0.55f);
                } else if (slot == 2) {
                    eruptLine(p, center.clone().subtract(forward.clone().multiply(4)), forward, 8,
                        Material.MAGMA_BLOCK, Material.NETHERRACK, 11.0, 2);
                    temporaryFloor(p, center, 3, Material.MAGMA_BLOCK, 180);
                    play(p, "minecraft:entity.blaze.shoot", 1.1f, 0.55f);
                } else {
                    volcanoField(p, center, 6.5, Material.MAGMA_BLOCK, Material.BASALT, 15.0, 235);
                    play(p, "minecraft:entity.generic.explode", 1.2f, 0.5f);
                }
            }
            case "cinder" -> {
                if (slot == 1) {
                    cinderCut(p, forward, 10, 7.0);
                    play(p, "minecraft:block.campfire.crackle", 1.0f, 0.55f);
                } else if (slot == 2) {
                    Location old = p.getLocation().clone();
                    conceal(p, 74);
                    dash(p, -0.95, 0.08);
                    ashTrail(p, old, 8, 0xA6A6A6);
                    play(p, "minecraft:entity.illusioner.mirror_move", 0.9f, 0.6f);
                } else {
                    cinderFront(p, forward, 18, 13.5);
                    play(p, "minecraft:entity.blaze.ambient", 1.2f, 0.55f);
                }
            }
            case "haze" -> {
                if (slot == 1) {
                    temporaryWall(p, p.getLocation(), forward, 8, 4, Material.LIGHT_GRAY_STAINED_GLASS, 100);
                    conceal(p, 75);
                    play(p, "minecraft:block.fire.ambient", 1.0f, 0.7f);
                } else if (slot == 2) {
                    Location origin = p.getLocation().clone();
                    Location mirror = target == null
                        ? origin.clone().subtract(forward.clone().multiply(5))
                        : target.getLocation().clone().subtract(target.getLocation().getDirection().multiply(2));
                    if (safeTeleport(p, mirror)) {
                        temporaryWall(p, origin, forward, 5, 3, Material.GRAY_STAINED_GLASS, 70);
                        temporaryWall(p, mirror, forward, 5, 3, Material.GRAY_STAINED_GLASS, 70);
                    }
                    play(p, "minecraft:entity.phantom.ambient", 1.0f, 0.75f);
                } else {
                    hazeMaze(p, center, forward, 7, 3, 170);
                    conceal(p, 105);
                    for (LivingEntity e : nearby(center, 7.0, p)) {
                        if (e instanceof Player player) lockMovement(player, 16);
                    }
                    play(p, "minecraft:entity.illusioner.mirror_move", 1.0f, 0.55f);
                }
            }
            case "glacier" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.PACKED_ICE, 16, 0.95, 1.45, 7.5, null, 0, 0);
                    play(p, "minecraft:block.glass.hit", 1.0f, 0.7f);
                } else if (slot == 2) {
                    temporaryCage(p, p, Material.PACKED_ICE, 84);
                    iceCocoon(p, 84);
                    heal(p, 2.0);
                    play(p, "minecraft:block.glass.break", 1.0f, 0.8f);
                } else {
                    for (LivingEntity e : nearby(center, 7.0, p)) {
                        temporaryCage(p, e, Material.PACKED_ICE, 76);
                        if (e instanceof Player player) lockMovement(player, 52); else immobilize(e, 52);
                    }
                    rotatingPointClock(center, 62);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(center, 7.0, p))
                            strikeImpact(p, e, 14.0, Material.PACKED_ICE, 1.1, 0.5);
                    }, 56L);
                    play(p, "minecraft:block.glass.break", 1.15f, 0.5f);
                }
            }
            case "crimson" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy to attach Sanguine Thread.", NamedTextColor.YELLOW)); return; }
                    drainingTether(p, target, 4, 20, 2.0, Material.REDSTONE_BLOCK, 0xB51235,
                        "DAMAGE_INDICATOR", 0.5, null, 0);
                    play(p, "minecraft:entity.player.hurt", 1.0f, 0.6f);
                } else if (slot == 2) {
                    empoweredHits.add(p.getUniqueId());
                    bloodFrenzyUntil.put(p.getUniqueId(), System.currentTimeMillis() + 7000L);
                    play(p, "minecraft:entity.wither.shoot", 1.0f, 0.7f);
                    p.sendActionBar(Component.text("♥ HEARTBEAT ARMED  /  NEXT MELEE HIT IS EMPOWERED",
                        NamedTextColor.RED, TextDecoration.BOLD));
                } else {
                    bloodFrenzyUntil.put(p.getUniqueId(), System.currentTimeMillis() + 9000L);
                    temporaryFloor(p, p.getLocation(), 5, Material.RED_NETHER_BRICKS, 180);
                    rotatingGuardAt(p.getLocation(), Material.RED_STAINED_GLASS, 95, 4.2, 0.9);
                    for (LivingEntity e : nearby(p.getLocation(), 6.5, p))
                        strikeImpact(p, e, 14.0, Material.REDSTONE_BLOCK, 0.55, 0.25);
                    heal(p, 3.0);
                    play(p, "minecraft:entity.wither.ambient", 1.1f, 0.65f);
                }
            }
            case "vapor" -> {
                if (slot == 1) {
                    Location origin = p.getLocation().clone();
                    conceal(p, 66);
                    dash(p, 1.65, 0.12);
                    ashTrail(p, origin, 6, 0xB8E9F5);
                    play(p, "minecraft:entity.breeze.idle_air", 1.0f, 1.4f);
                } else if (slot == 2) {
                    guardUntil.put(p.getUniqueId(), System.currentTimeMillis() + 5200L);
                    rotatingGuard(p, Material.LIGHT_BLUE_STAINED_GLASS, 100, 2.0, 1.0);
                    heal(p, 2.0);
                    p.setFireTicks(0);
                    play(p, "minecraft:block.campfire.crackle", 0.8f, 1.5f);
                } else {
                    mistCorridor(p, center, forward, 8, 4, 125);
                    for (LivingEntity e : nearby(center, 7.0, p)) push(p, e, 1.0, 0.25);
                    conceal(p, 95);
                    play(p, "minecraft:entity.phantom.flap", 1.1f, 0.6f);
                }
            }
            case "toxin" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.SLIME_BLOCK, 15, 0.9, 1.35, 7.0, PotionEffectType.POISON, 55, 0);
                    play(p, "minecraft:entity.slime.squish", 1.0f, 0.65f);
                } else if (slot == 2) {
                    temporaryFloor(p, center, 4, Material.LIME_TERRACOTTA, 150);
                    acidPool(p, center, 4.5, 64);
                    play(p, "minecraft:entity.warden.attack_impact", 1.0f, 0.7f);
                } else {
                    temporaryFloor(p, center, 6, Material.LIME_TERRACOTTA, 210);
                    toxicBloom(p, center, 6.5, 7, 13.5);
                    play(p, "minecraft:entity.wither.spawn", 1.0f, 0.55f);
                }
            }
            case "phantom" -> {
                if (slot == 1) {
                    nightmareBurst(p, 7.0, 6.5);
                    play(p, "minecraft:entity.warden.sonic_boom", 0.9f, 0.9f);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target to open Nightmare Cage.", NamedTextColor.YELLOW)); return; }
                    temporaryCage(p, target, Material.PURPLE_STAINED_GLASS, 88);
                    if (target instanceof Player player) lockMovement(player, 62); else immobilize(target, 62);
                    strikeImpact(p, target, 8.0, Material.PURPLE_STAINED_GLASS, 0.25, 0.1);
                    play(p, "minecraft:entity.illusioner.cast_spell", 1.0f, 0.55f);
                } else {
                    nightmareCrown(p, center, 8.0, 76, 14.0);
                    play(p, "minecraft:entity.ghast.scream", 1.0f, 0.55f);
                }
            }
            case "volt" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy to start Arc Lock.", NamedTextColor.YELLOW)); return; }
                    chainLightning(p, target, 3, 8.0);
                    play(p, "minecraft:entity.lightning_bolt.impact", 1.0f, 1.35f);
                } else if (slot == 2) {
                    Location from = p.getEyeLocation().clone();
                    Vector direction = from.getDirection().normalize();
                    Location end = from.clone().add(direction.clone().multiply(18));
                    drawBeam(from, end, "ELECTRIC_SPARK", 0xFFF05A, 55);
                    Set<UUID> struck = new HashSet<>();
                    for (LivingEntity e : lineTargets(p, direction, 18, 1.15))
                        if (struck.add(e.getUniqueId())) strikeImpact(p, e, 12.0, Material.YELLOW_STAINED_GLASS, 0.65, 0.25);
                    play(p, "minecraft:entity.lightning_bolt.thunder", 1.2f, 0.9f);
                } else {
                    lightningArray(p, center, 7, 5.5, 14.0);
                    play(p, "minecraft:entity.ender_dragon.flap", 1.1f, 0.8f);
                }
            }
            case "orbit" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy to lock Orbital Slam.", NamedTextColor.YELLOW)); return; }
                    Location locked = target.getLocation().clone();
                    target.setVelocity(new Vector(0, 1.3, 0));
                    rotatingPointClock(locked, 24);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (target.isValid() && canAffect(p, target)) {
                            target.setVelocity(new Vector(0, -1.8, 0));
                            strikeImpact(p, target, 8.0, Material.OBSIDIAN, 0.5, 0.0);
                        }
                    }, 25L);
                    play(p, "minecraft:block.beacon.power_select", 1.0f, 0.6f);
                } else if (slot == 2) {
                    gravityDisplay(p, p.getLocation().clone().add(0, 0.6, 0), 6.0, 70, 0x7134B8, Material.CRYING_OBSIDIAN, 9.0);
                    play(p, "minecraft:entity.generic.explode", 0.9f, 1.25f);
                } else {
                    gravityDisplay(p, center, 9.0, 100, 0x7134B8, Material.BLACK_CONCRETE, 15.0);
                    play(p, "minecraft:block.end_portal.spawn", 1.0f, 0.5f);
                }
            }
            case "eclipse" -> {
                if (slot == 1) {
                    Location old = p.getLocation().clone();
                    conceal(p, 88);
                    dash(p, 1.5, 0.12);
                    shadowRift(old, 34);
                    play(p, "minecraft:entity.enderman.stare", 0.9f, 0.65f);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy for Nightglass Prison.", NamedTextColor.YELLOW)); return; }
                    temporaryCage(p, target, Material.BLACK_STAINED_GLASS, 90);
                    if (target instanceof Player player) lockMovement(player, 62); else immobilize(target, 62);
                    strikeImpact(p, target, 8.0, Material.OBSIDIAN, 0.25, 0.08);
                    play(p, "minecraft:entity.wither.ambient", 0.8f, 0.55f);
                } else {
                    shadowHunt(p, center, 10.5, 4, 14.0);
                    play(p, "minecraft:entity.ender_dragon.growl", 1.0f, 0.6f);
                }
            }
            case "echo" -> {
                if (slot == 1) {
                    echoRay(p, 15.0, 9.0);
                    play(p, "minecraft:entity.warden.sonic_boom", 0.95f, 1.1f);
                } else if (slot == 2) {
                    resonancePulse(p, p.getLocation().clone(), Material.SEA_LANTERN, 6.0, 25, 7.0, 1.7, 0.5);
                    for (Entity e : p.getNearbyEntities(7, 5, 7))
                        if (e instanceof Projectile projectile) projectile.setVelocity(projectile.getVelocity().multiply(-1.25));
                    play(p, "minecraft:block.bell.use", 1.2f, 0.55f);
                } else {
                    echoCataclysm(p, p.getLocation().clone(), 8.5, 14.0);

                    play(p, "minecraft:entity.warden.sonic_boom", 1.1f, 0.65f);
                }
            }
            case "decay" -> {
                if (slot == 1) {
                    temporaryFloor(p, p.getLocation(), 3, Material.MYCELIUM, 140);
                    decayPatch(p, p.getLocation().clone(), 4.0, 6.0, 54);
                    play(p, "minecraft:block.spore_blossom.big", 1.0f, 0.65f);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at an enemy to attach Parasite Harvest.", NamedTextColor.YELLOW)); return; }
                    drainingTether(p, target, 4, 20, 2.0, Material.MYCELIUM, 0x59405D,
                        "ASH", 0.45, PotionEffectType.WITHER, 70);
                    play(p, "minecraft:entity.wither.ambient", 1.0f, 1.0f);
                } else {
                    necroticGrove(p, center, 6.0, 70, 14.0);
                    play(p, "minecraft:block.sculk.spread", 1.0f, 0.55f);
                }
            }
            default -> p.sendActionBar(Component.text("This relic has no registered choreography.", NamedTextColor.RED));
        }
    }

    private void strikeImpact(Player owner, LivingEntity target, double damage, Material impactBlock, double knockback, double lift) {
        if (!canAffect(owner, target)) return;
        hit(owner, target, damage);
        Location impact = target.getLocation().clone().add(0, 0.8, 0);
        target.getWorld().spawnParticle(Particle.BLOCK, impact, 12, 0.22, 0.28, 0.22, 0.02, impactBlock.createBlockData());
        target.getWorld().spawnParticle(Particle.DAMAGE_INDICATOR, impact, 5, 0.16, 0.2, 0.16, 0.02);
        target.getWorld().playSound(target.getLocation(), "minecraft:entity.player.hurt", SoundCategory.PLAYERS, 0.7f, 1.15f);
        if (knockback > 0) push(owner, target, knockback, lift);
    }

    private void rotatingGuard(Player owner, Material material, int duration, double radius, double height) {
        rotatingGuardAt(owner.getLocation(), material, duration, radius, height);
    }

    private void rotatingGuardAt(Location center, Material material, int duration, double radius, double height) {
        List<BlockDisplay> plates = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2;
            BlockDisplay plate = displayBlock(center.clone().add(Math.cos(angle) * radius, height, Math.sin(angle) * radius), material);
            if (plate != null) plates.add(plate);
        }
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (age >= duration || plates.isEmpty()) { plates.forEach(ElementalGemsPlugin.this::removeDisplay); cancel(); return; }
                for (int i = 0; i < plates.size(); i++) {
                    BlockDisplay plate = plates.get(i);
                    if (!plate.isValid()) continue;
                    double angle = age * 0.075 + i * Math.PI / 2;
                    plate.teleport(center.clone().add(Math.cos(angle) * radius,
                        height + Math.sin(angle * 2) * 0.18, Math.sin(angle) * radius));
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void tidalVortex(Player owner, Location center, double radius, int duration) {
        List<BlockDisplay> inner = displayRing(center.clone().add(0, 0.1, 0), Material.BLUE_ICE, 12, radius * 0.55, 0.25);
        List<BlockDisplay> outer = displayRing(center.clone().add(0, 0.3, 0), Material.PRISMARINE, 16, radius, 1.1);
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= duration) {
                    inner.forEach(ElementalGemsPlugin.this::removeDisplay);
                    outer.forEach(ElementalGemsPlugin.this::removeDisplay);
                    for (LivingEntity e : nearby(center, radius, owner)) strikeImpact(owner, e, 8.0, Material.BLUE_ICE, 1.0, 0.35);
                    cancel();
                    return;
                }
                double shrink = Math.max(0.7, 1.0 - age / (double) duration * 0.28);
                for (int i = 0; i < inner.size(); i++) {
                    double angle = age * 0.11 + i * Math.PI * 2 / inner.size();
                    inner.get(i).teleport(center.clone().add(Math.cos(angle) * radius * 0.55 * shrink,
                        0.15 + Math.sin(angle * 2) * 0.22, Math.sin(angle) * radius * 0.55 * shrink));
                }
                for (int i = 0; i < outer.size(); i++) {
                    double angle = -age * 0.07 + i * Math.PI * 2 / outer.size();
                    outer.get(i).teleport(center.clone().add(Math.cos(angle) * radius, 0.75 + Math.sin(angle * 2) * 0.25,
                        Math.sin(angle) * radius));
                }
                if (age % 8 == 0) for (LivingEntity e : nearby(center, radius, owner)) pullTo(owner, center, e, 0.32, 0.04);
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void cycloneFunnel(Player owner, Location center, Material material, double radius, int duration, double damage) {
        List<BlockDisplay> shards = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            BlockDisplay shard = displayBlock(center.clone().add(Math.cos(angle) * radius, 0.4, Math.sin(angle) * radius), material);
            if (shard != null) shards.add(shard);
        }
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= duration) {
                    shards.forEach(ElementalGemsPlugin.this::removeDisplay);
                    for (LivingEntity e : nearby(center, radius + 0.5, owner)) strikeImpact(owner, e, damage, material, 0.9, 0.8);
                    cancel();
                    return;
                }
                double squeeze = Math.max(0.8, radius * (1.0 - age / (double) duration * 0.7));
                for (int i = 0; i < shards.size(); i++) {
                    double angle = age * 0.16 + i * Math.PI * 2 / shards.size();
                    shards.get(i).teleport(center.clone().add(Math.cos(angle) * squeeze,
                        0.45 + (age / 5.0 % 3) * 0.45, Math.sin(angle) * squeeze));
                }
                if (age % 8 == 0) for (LivingEntity e : nearby(center, radius, owner)) pullTo(owner, center, e, 0.4, 0.35);
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void eruptAt(Player owner, Location point, Material spike, double damage, long delay, Set<UUID> alreadyHit) {
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (!owner.isOnline()) return;
            BlockDisplay display = displayBlock(point.clone().add(0, -1.8, 0), spike);
            if (display == null) return;
            new BukkitRunnable() {
                int rise = 0;
                @Override public void run() {
                    if (!owner.isOnline() || rise >= 7) {
                        for (LivingEntity e : nearby(point, 2.25, owner)) {
                            if (alreadyHit.add(e.getUniqueId())) strikeImpact(owner, e, damage, spike, 0.75, 0.45);
                        }
                        particle(point.clone().add(0, 0.7, 0), "EXPLOSION", 1, 0.1, 0.12, 0.1, 0.01, 0xFFB05C, 1f);
                        removeDisplay(display);
                        cancel();
                        return;
                    }
                    display.teleport(point.clone().add(0, -1.8 + rise * 0.34, 0));
                    rise++;
                }
            }.runTaskTimer(ElementalGemsPlugin.this, 0L, 2L);
        }, delay);
    }

    private void eruptLine(Player owner, Location start, Vector direction, int length, Material spike, Material floor,
                           double damage, int width) {
        Set<UUID> hitTargets = new HashSet<>();
        Vector forward = direction.clone().setY(0).normalize();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        for (int step = 1; step <= length; step++) {
            final int index = step;
            Bukkit.getScheduler().runTaskLater(this, () -> {
                Location point = start.clone().add(forward.clone().multiply(index));
                for (int side = -width; side <= width; side++) {
                    Location tile = point.clone().add(right.clone().multiply(side)).subtract(0, 1, 0);
                    if (tile.getBlock().getType().isSolid()) setTemporaryBlock(owner, tile, floor, 150);
                }
                eruptAt(owner, point, spike, damage, 0L, hitTargets);
            }, step * 2L);
        }
    }

    private void volcanoField(Player owner, Location center, double radius, Material spike, Material floor, double damage, int lifetime) {
        temporaryFloor(owner, center, (int) Math.ceil(radius), floor, lifetime);
        Set<UUID> hitTargets = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            Location vent = center.clone().add(Math.cos(angle) * radius * 0.62, 0, Math.sin(angle) * radius * 0.62);
            eruptAt(owner, vent, spike, damage, i * 5L, hitTargets);
        }
        eruptAt(owner, center, spike, damage, 42L, hitTargets);
    }

    private void rootGarden(Player owner, Location center, double radius, int lockTicks, double damage) {
        temporaryFloor(owner, center, (int) Math.ceil(radius), Material.MOSS_BLOCK, 150);
        Set<UUID> hitTargets = new HashSet<>();
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            Vector direction = new Vector(Math.cos(angle), 0, Math.sin(angle));
            Location thorn = center.clone().add(direction.clone().multiply(radius * 0.8));
            eruptAt(owner, thorn, Material.ROOTED_DIRT, damage, i * 4L, hitTargets);
            Location wallStart = center.clone().add(direction.clone().multiply(radius * 0.45));
            temporaryWall(owner, wallStart, direction, 3, 2, Material.OAK_LOG, 100);
        }
        for (LivingEntity e : nearby(center, radius, owner)) {
            if (e instanceof Player player) lockMovement(player, lockTicks);
            else immobilize(e, lockTicks);
        }
    }

    private void healTrustedNearby(Player owner, double radius, double amount) {
        for (Player ally : Bukkit.getOnlinePlayers()) {
            if (ally.getWorld() == owner.getWorld()
                && ally.getLocation().distanceSquared(owner.getLocation()) <= radius * radius
                && (ally.equals(owner) || isTrusted(owner, ally))) heal(ally, amount);
        }
    }

    private void healTrustedAt(Player owner, Location center, double radius, double amount) {
        for (Player ally : Bukkit.getOnlinePlayers()) {
            if (ally.getWorld() == center.getWorld() && ally.getLocation().distanceSquared(center) <= radius * radius
                && (ally.equals(owner) || isTrusted(owner, ally))) heal(ally, amount);
        }
    }

    private void riftGate(Location center, int duration) {
        animatedRing(center.clone().add(0, 0.2, 0), Material.PURPLE_STAINED_GLASS, 12, 1.4, 0.2, duration, 0.16);
        animatedRing(center.clone().add(0, 0.3, 0), Material.CRYING_OBSIDIAN, 8, 0.8, 1.0, duration, -0.12);
    }

    private void riftShear(Player owner, Location center, double radius, double damage) {
        Vector x = new Vector(1, 0, 0), z = new Vector(0, 0, 1);
        temporaryWall(owner, center, x, 9, 4, Material.PURPLE_STAINED_GLASS, 100);
        temporaryWall(owner, center, z, 9, 4, Material.CRYING_OBSIDIAN, 100);
        drawBeam(center.clone().add(-radius, 1, 0), center.clone().add(radius, 1, 0), "REVERSE_PORTAL", 0x9C42E8, 32);
        drawBeam(center.clone().add(0, 1, -radius), center.clone().add(0, 1, radius), "REVERSE_PORTAL", 0x9C42E8, 32);
        for (LivingEntity e : nearby(center, radius, owner)) strikeImpact(owner, e, damage, Material.PURPLE_STAINED_GLASS, 1.0, 0.35);
    }

    private void soulGate(Location center, int duration) {
        animatedRing(center.clone().add(0, 0.15, 0), Material.SOUL_SAND, 10, 1.15, 0.1, duration, 0.18);
        animatedRing(center.clone().add(0, 0.2, 0), Material.CRYING_OBSIDIAN, 8, 0.65, 0.8, duration, -0.15);
    }

    private void soulAfterimages(Player owner, int count) {
        Location origin = owner.getLocation().clone();
        Vector back = origin.getDirection().normalize().multiply(-0.8);
        for (int i = 0; i < count; i++) {
            Location at = origin.clone().add(back.clone().multiply(i + 1)).add(0, 0.8, 0);
            BlockDisplay remnant = displayBlock(at, Material.SOUL_SAND);
            if (remnant != null) removeDisplaysLater(List.of(remnant), 16 + i * 3L);
        }
    }

    private void startTetherVisual(Player owner, LivingEntity target, int duration, int rgb, String particleName) {
        UUID targetId = target.getUniqueId();
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                Entity entity = Bukkit.getEntity(targetId);
                if (!owner.isOnline() || !(entity instanceof LivingEntity victim) || !victim.isValid() || age >= duration) {
                    cancel();
                    return;
                }
                drawBeam(owner.getEyeLocation(), victim.getEyeLocation(), particleName, rgb, 10);
                age += 4;
            }
        }.runTaskTimer(this, 0L, 4L);
    }

    private void drainingTether(Player owner, LivingEntity target, int pulses, int intervalTicks,
                                 double pulseBudget, Material impactMaterial, int rgb, String beamParticle,
                                 double healingPerPulse, PotionEffectType finishingEffect, int finishingTicks) {
        if (!canAffect(owner, target) || pulses <= 0) return;
        UUID targetId = target.getUniqueId();
        new BukkitRunnable() {
            int age = 0;
            int delivered = 0;
            @Override public void run() {
                Entity entity = Bukkit.getEntity(targetId);
                if (!owner.isOnline() || !(entity instanceof LivingEntity victim)
                    || !victim.isValid() || !canAffect(owner, victim) || age > pulses * intervalTicks + 6) {
                    cancel();
                    return;
                }
                drawBeam(owner.getEyeLocation(), victim.getEyeLocation(), beamParticle, rgb, 12);
                if (age % intervalTicks == 0 && delivered < pulses) {
                    strikeImpact(owner, victim, pulseBudget, impactMaterial, 0.18, 0.04);
                    if (healingPerPulse > 0) heal(owner, healingPerPulse);
                    victim.getWorld().playSound(victim.getLocation(), "minecraft:block.conduit.ambient",
                        SoundCategory.PLAYERS, 0.35f, 0.8f + delivered * 0.12f);
                    delivered++;
                    if (delivered >= pulses) {
                        if (finishingEffect != null && finishingTicks > 0)
                            potion(victim, finishingEffect, finishingTicks, 0);
                        cancel();
                        return;
                    }
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void soulCourt(Player owner, Location center, double radius, int pylons, double damage) {
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < pylons; i++) {
            double angle = i * Math.PI * 2 / pylons;
            Location point = center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            eruptAt(owner, point, Material.SOUL_SAND, damage, i * 15L, struck);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            if (owner.isOnline() && !struck.isEmpty()) heal(owner, 1.0);
        }, pylons * 15L + 20L);
    }

    private void rotatingPointClock(Location center, int duration) {
        List<BlockDisplay> hands = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            double angle = i * Math.PI / 2;
            BlockDisplay hand = displayBlock(center.clone().add(Math.cos(angle) * 1.5, Math.sin(angle) * 0.8, Math.sin(angle) * 1.5),
                Material.LIGHT_BLUE_STAINED_GLASS);
            if (hand != null) hands.add(hand);
        }
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (age >= duration) { hands.forEach(ElementalGemsPlugin.this::removeDisplay); cancel(); return; }
                for (int i = 0; i < hands.size(); i++) {
                    double angle = -age * 0.12 + i * Math.PI / 2;
                    hands.get(i).teleport(center.clone().add(Math.cos(angle) * 1.5, Math.sin(angle) * 0.8, Math.sin(angle) * 1.5));
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void clockFlash(Location center) {
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            Location point = center.clone().add(Math.cos(angle) * 1.45, 0.75, Math.sin(angle) * 1.45);
            BlockDisplay mark = displayBlock(point, Material.YELLOW_STAINED_GLASS);
            if (mark != null) removeDisplaysLater(List.of(mark), 18L);
        }
        particle(center.clone().add(0, 1, 0), "END_ROD", 14, 0.35, 0.45, 0.35, 0.02, 0xE7C65B, 1f);
    }

    private void temporalParadox(Player owner, Location center, double radius, int duration, double damage) {
        Map<UUID, Location> snapshots = new HashMap<>();
        for (LivingEntity entity : nearby(center, radius, owner)) {
            snapshots.put(entity.getUniqueId(), entity.getLocation().clone());
            if (entity instanceof Player player) lockMovement(player, duration);
            else immobilize(entity, duration);
        }
        rotatingPointClock(center.clone().add(0, 1, 0), duration);
        Bukkit.getScheduler().runTaskLater(this, () -> {
            for (Map.Entry<UUID, Location> entry : snapshots.entrySet()) {
                Entity entity = Bukkit.getEntity(entry.getKey());
                if (!(entity instanceof LivingEntity victim) || !victim.isValid() || !canAffect(owner, victim)) continue;
                Location previous = entry.getValue();
                if (previous.getWorld() == victim.getWorld() && previous.getBlock().isPassable()
                    && previous.clone().add(0, 1, 0).getBlock().isPassable()) victim.teleport(previous);
                strikeImpact(owner, victim, damage, Material.YELLOW_STAINED_GLASS, 0.6, 0.3);
            }
        }, duration + 2L);
    }

    private void mudSink(Player owner, Location center, double radius, int duration, double damage) {
        Set<UUID> struck = new HashSet<>();
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= duration) {
                    for (LivingEntity e : nearby(center, radius, owner))
                        if (struck.add(e.getUniqueId())) strikeImpact(owner, e, damage, Material.MUD, 0.7, 0.25);
                    cancel();
                    return;
                }
                if (age % 10 == 0) {
                    for (LivingEntity e : nearby(center, radius, owner)) pullTo(owner, center, e, 0.32, 0.02);
                    ring(center.clone().add(0, 0.12, 0), Math.max(1.0, radius - age * 0.025), 18, "BUBBLE", 0x60452E, 0.9f, 0.05);
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void iceCocoon(Player owner, int duration) {
        List<BlockDisplay> shell = new ArrayList<>();
        for (int y = 0; y < 3; y++) for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            BlockDisplay part = displayBlock(owner.getLocation().clone().add(Math.cos(angle) * 0.95, y * 0.75 + 0.1,
                Math.sin(angle) * 0.95), Material.PACKED_ICE);
            if (part != null) shell.add(part);
        }
        effect(owner, PotionEffectType.RESISTANCE, duration, 2);
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= duration) { shell.forEach(ElementalGemsPlugin.this::removeDisplay); cancel(); return; }
                if (age % 18 == 0) heal(owner, 1.0);
                Location base = owner.getLocation();
                for (int i = 0; i < shell.size(); i++) {
                    int ring = i / 8, point = i % 8;
                    double angle = point * Math.PI / 4;
                    shell.get(i).teleport(base.clone().add(Math.cos(angle) * 0.95, ring * 0.75 + 0.1, Math.sin(angle) * 0.95));
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void crystalCathedral(Player owner, Location center, double radius, int count, double damage) {
        List<Location> pillars = new ArrayList<>();
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            Location point = center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            pillars.add(point);
            eruptAt(owner, point, Material.AMETHYST_BLOCK, damage, i * 9L, struck);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            for (Location point : pillars) drawBeam(point.clone().add(0, 2.5, 0), center.clone().add(0, 1, 0), "END_ROD", 0xD77BFF, 12);
            for (LivingEntity e : nearby(center, radius + 1.2, owner))
                if (struck.add(e.getUniqueId())) strikeImpact(owner, e, 5.0, Material.AMETHYST_BLOCK, 0.65, 0.25);
        }, count * 9L + 20L);
    }

    private void chainLightning(Player owner, LivingEntity first, int maxTargets, double damage) {
        Set<UUID> chained = new HashSet<>();
        LivingEntity current = first;
        Location origin = owner.getEyeLocation();
        for (int i = 0; i < maxTargets && current != null; i++) {
            if (!canAffect(owner, current) || !chained.add(current.getUniqueId())) break;
            drawBeam(origin, current.getEyeLocation(), "ELECTRIC_SPARK", 0xFFF05A, 18);
            owner.getWorld().strikeLightningEffect(current.getLocation());
            strikeImpact(owner, current, damage, Material.YELLOW_STAINED_GLASS, 0.65, 0.22);
            Location from = current.getLocation();
            current = nearby(from, 5.0, owner).stream().filter(e -> !chained.contains(e.getUniqueId()))
                .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(from))).orElse(null);
            origin = from.clone().add(0, 1, 0);
        }
    }

    private void shadowRift(Location center, int duration) {
        animatedRing(center, Material.OBSIDIAN, 8, 1.4, 0.15, duration, 0.18);
        animatedRing(center.clone().add(0, 0.25, 0), Material.BLACK_STAINED_GLASS, 8, 0.85, 0.9, duration, -0.16);
    }

    private void shadowHunt(Player owner, Location center, double radius, int maxTargets, double damage) {
        List<LivingEntity> victims = nearby(center, radius, owner).stream()
            .sorted(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(owner.getLocation())))
            .limit(maxTargets).toList();
        shadowRift(center, 95);
        for (int i = 0; i < victims.size(); i++) {
            LivingEntity victim = victims.get(i);
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (!victim.isValid() || !canAffect(owner, victim)) return;
                Location behind = victim.getLocation().clone().subtract(victim.getLocation().getDirection().multiply(1.25));
                if (safeTeleport(owner, behind)) strikeImpact(owner, victim, damage, Material.OBSIDIAN, 0.8, 0.25);
            }, i * 10L);
        }
    }

    private void resonancePulse(Player owner, Location center, Material material, double radius, int duration,
                                double damage, double knockback, double lift) {
        List<BlockDisplay> wave = new ArrayList<>();
        int count = 18;
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            BlockDisplay shard = displayBlock(center.clone().add(Math.cos(angle) * 0.5, 0.15, Math.sin(angle) * 0.5), material);
            if (shard != null) wave.add(shard);
        }
        Set<UUID> struck = new HashSet<>();
        new BukkitRunnable() {
            int age = 0;
            double previous = 0.4;
            @Override public void run() {
                if (!owner.isOnline() || age >= duration) { wave.forEach(ElementalGemsPlugin.this::removeDisplay); cancel(); return; }
                double current = 0.5 + (radius - 0.5) * age / (double) duration;
                for (int i = 0; i < wave.size(); i++) {
                    double angle = i * Math.PI * 2 / wave.size();
                    wave.get(i).teleport(center.clone().add(Math.cos(angle) * current,
                        0.1 + Math.sin(angle * 3 + age * 0.1) * 0.18, Math.sin(angle) * current));
                }
                if (age % 2 == 0) for (LivingEntity e : nearby(center, current + 1.0, owner)) {
                    double distance = e.getLocation().distance(center);
                    if (distance >= previous - 0.85 && distance <= current + 0.85 && struck.add(e.getUniqueId()))
                        strikeImpact(owner, e, damage, material, knockback, lift);
                }
                previous = current;
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void echoCataclysm(Player owner, Location center, double radius, double damage) {
        Set<UUID> struck = new HashSet<>();
        for (int pulse = 0; pulse < 4; pulse++) {
            final int wave = pulse;
            Bukkit.getScheduler().runTaskLater(this, () -> {
                List<BlockDisplay> ring = new ArrayList<>();
                for (int i = 0; i < 20; i++) {
                    double angle = i * Math.PI * 2 / 20;
                    BlockDisplay shard = displayBlock(center.clone().add(Math.cos(angle) * 0.4, 0.25, Math.sin(angle) * 0.4),
                        wave == 3 ? Material.SEA_LANTERN : Material.QUARTZ_BLOCK);
                    if (shard != null) ring.add(shard);
                }
                new BukkitRunnable() {
                    int age = 0;
                    @Override public void run() {
                        if (!owner.isOnline() || age >= 34) {
                            ring.forEach(ElementalGemsPlugin.this::removeDisplay);
                            cancel();
                            return;
                        }
                        double currentRadius = 0.4 + (radius - 0.4) * age / 34.0;
                        for (int i = 0; i < ring.size(); i++) {
                            double angle = i * Math.PI * 2 / ring.size();
                            ring.get(i).teleport(center.clone().add(Math.cos(angle) * currentRadius,
                                0.18 + Math.sin(angle * 4 + age * 0.08) * 0.14,
                                Math.sin(angle) * currentRadius));
                        }
                        if (age % 3 == 0) {
                            for (LivingEntity e : nearby(center, currentRadius + 0.8, owner)) {
                                double distance = e.getLocation().distance(center);
                                if (Math.abs(distance - currentRadius) <= 0.9 && struck.add(e.getUniqueId())) {
                                    strikeImpact(owner, e, damage, wave == 3 ? Material.SEA_LANTERN : Material.QUARTZ_BLOCK,
                                        1.1, 0.35);
                                }
                            }
                        }
                        age += 2;
                    }
                }.runTaskTimer(this, 0L, 2L);
            }, pulse * 10L);
        }
    }

    private void nightmareCrown(Player owner, Location center, double radius, int duration, double damage) {
        List<BlockDisplay> shards = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double angle = i * Math.PI / 4;
            BlockDisplay shard = displayBlock(center.clone().add(Math.cos(angle) * radius, 0.2, Math.sin(angle) * radius),
                Material.PURPLE_STAINED_GLASS);
            if (shard != null) shards.add(shard);
        }
        Map<UUID, Location> marked = new HashMap<>();
        for (LivingEntity e : nearby(center, radius, owner)) {
            marked.put(e.getUniqueId(), e.getLocation().clone());
            if (e instanceof Player player) lockMovement(player, duration);
            else immobilize(e, duration);
            temporaryCage(owner, e, Material.PURPLE_STAINED_GLASS, duration + 12);
        }
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= duration) {
                    shards.forEach(ElementalGemsPlugin.this::removeDisplay);
                    for (UUID id : marked.keySet()) {
                        Entity entity = Bukkit.getEntity(id);
                        if (entity instanceof LivingEntity victim && victim.isValid() && canAffect(owner, victim))
                            strikeImpact(owner, victim, damage, Material.MAGENTA_STAINED_GLASS, 1.0, 0.4);
                    }
                    cancel();
                    return;
                }
                for (int i = 0; i < shards.size(); i++) {
                    double angle = age * 0.09 + i * Math.PI * 2 / shards.size();
                    shards.get(i).teleport(center.clone().add(Math.cos(angle) * radius,
                        0.3 + Math.sin(angle * 2) * 0.5, Math.sin(angle) * radius));
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void ashBurst(Player owner, Location center, double radius, double damage) {
        sphere(center.clone().add(0, 1, 0), radius, 44, "WHITE_ASH", 0xA6A6A6, 1.1f);
        for (LivingEntity e : nearby(center, radius, owner)) {
            strikeImpact(owner, e, damage, Material.BLACKSTONE, 0.75, 0.25);
            if (e instanceof Player player) player.removePotionEffect(PotionEffectType.BLINDNESS);
        }
        owner.getWorld().playSound(center, "minecraft:block.fire.extinguish", SoundCategory.PLAYERS, 1.0f, 0.65f);
    }

    private void ashTrail(Player owner, Location origin, int length, int rgb) {
        Vector direction = flatDirection(owner).multiply(-1);
        for (int i = 0; i < length; i++) {
            Location point = origin.clone().add(direction.clone().multiply(i)).add(0, 0.3, 0);
            particle(point, "WHITE_ASH", 3, 0.18, 0.25, 0.18, 0.01, rgb, 0.9f);
        }
    }

    private void hazeMaze(Player owner, Location center, Vector forward, int width, int height, int lifetime) {
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        for (int lane = -1; lane <= 1; lane += 2) {
            Location start = center.clone().add(side.clone().multiply(lane * width / 2.0));
            temporaryWall(owner, start, forward, width, height, Material.GRAY_STAINED_GLASS, lifetime);
        }
        for (int depth = 2; depth <= 6; depth += 2) {
            Location cross = center.clone().add(forward.clone().multiply(depth));
            temporaryWall(owner, cross, side, width, height, Material.LIGHT_GRAY_STAINED_GLASS, lifetime);
        }
    }

    private void mistCorridor(Player owner, Location center, Vector forward, int length, int height, int lifetime) {
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        for (int lane : new int[]{-1, 1}) {
            Location wall = center.clone().add(side.clone().multiply(lane * 3.0));
            temporaryWall(owner, wall, forward, length, height, Material.LIGHT_BLUE_STAINED_GLASS, lifetime);
        }
        for (int i = 0; i < length; i += 2) {
            Location point = center.clone().add(forward.clone().multiply(i));
            particle(point.add(0, 1.2, 0), "CLOUD", 5, 0.7, 0.35, 0.7, 0.01, 0xB8E9F5, 0.9f);
        }
    }

    private void canopyBridge(Player owner, Location center, Vector forward, int width, int lifetime) {
        Vector side = new Vector(-forward.getZ(), 0, forward.getX());
        for (int x = -width / 2; x <= width / 2; x++) {
            Location trunk = center.clone().add(side.clone().multiply(x)).subtract(0, 1, 0);
            if (trunk.getBlock().getType().isSolid()) setTemporaryBlock(owner, trunk, Material.OAK_LOG, lifetime);
            Location leaf = center.clone().add(side.clone().multiply(x)).add(0, 2.5, 0);
            if (leaf.getBlock().getType().isAir()) setTemporaryBlock(owner, leaf, Material.OAK_LEAVES, lifetime);
        }
    }

    private void acidPool(Player owner, Location center, double radius, int duration) {
        Set<UUID> marked = new HashSet<>();
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= duration) { cancel(); return; }
                if (age % 12 == 0) {
                    for (LivingEntity e : nearby(center, radius, owner)) {
                        if (marked.add(e.getUniqueId())) strikeImpact(owner, e, 6.0, Material.LIME_TERRACOTTA, 0.35, 0.1);
                        else if (e instanceof Player player) player.setFireTicks(Math.max(player.getFireTicks(), 10));
                    }
                    ring(center, Math.max(0.8, radius - age * 0.03), 24, "BUBBLE", 0xA3F02B, 0.9f, 0.1);
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void toxicBloom(Player owner, Location center, double radius, int vents, double damage) {
        temporaryFloor(owner, center, (int) Math.ceil(radius), Material.LIME_TERRACOTTA, 180);
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < vents; i++) {
            double angle = i * Math.PI * 2 / vents;
            Location vent = center.clone().add(Math.cos(angle) * radius * 0.65, 0, Math.sin(angle) * radius * 0.65);
            eruptAt(owner, vent, Material.SLIME_BLOCK, damage, i * 6L, struck);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            for (LivingEntity e : nearby(center, radius, owner)) {
                if (struck.add(e.getUniqueId())) strikeImpact(owner, e, 5.0, Material.LIME_TERRACOTTA, 0.6, 0.25);
            }
        }, vents * 6L + 18L);
    }

    private void decayPatch(Player owner, Location center, double radius, double damage, int duration) {
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < 12; i++) {
            double angle = i * Math.PI / 6;
            Location spore = center.clone().add(Math.cos(angle) * radius, 0.1, Math.sin(angle) * radius);
            particle(spore, "SPORE_BLOSSOM_AIR", 5, 0.08, 0.15, 0.08, 0.01, 0x59405D, 1f);
        }
        for (LivingEntity e : nearby(center, radius, owner)) {
            if (struck.add(e.getUniqueId())) {
                strikeImpact(owner, e, damage, Material.MYCELIUM, 0.5, 0.15);
                potion(e, PotionEffectType.WITHER, duration, 0);
            }
        }
    }

    private void necroticGrove(Player owner, Location center, double radius, int duration, double damage) {
        temporaryFloor(owner, center, (int) Math.ceil(radius), Material.MYCELIUM, 210);
        temporaryFloor(owner, center, 3, Material.ROOTED_DIRT, 210);
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < 10; i++) {
            double angle = i * Math.PI * 2 / 10;
            Vector direction = new Vector(Math.cos(angle), 0, Math.sin(angle));
            Location root = center.clone().add(direction.clone().multiply(radius * 0.72));
            temporaryWall(owner, root, direction, 3, 2, Material.MOSS_BLOCK, 130);
            eruptAt(owner, root, Material.MYCELIUM, damage, i * 5L, struck);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> {
            for (LivingEntity e : nearby(center, radius, owner)) {
                if (struck.add(e.getUniqueId())) strikeImpact(owner, e, 5.0, Material.MYCELIUM, 0.75, 0.3);
                potion(e, PotionEffectType.WITHER, duration, 0);
            }
        }, 68L);
    }

    private void lightningArray(Player owner, Location center, int strikes, double radius, double damage) {
        Set<UUID> struck = new HashSet<>();
        for (int i = 0; i < strikes; i++) {
            final int strike = i;
            double angle = i * Math.PI * 2 / strikes;
            Location point = center.clone().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius);
            BlockDisplay rod = displayBlock(point.clone().add(0, 3.5, 0), Material.LIGHTNING_ROD);
            Bukkit.getScheduler().runTaskLater(this, () -> {
                if (rod != null) removeDisplay(rod);
                if (!owner.isOnline()) return;
                owner.getWorld().strikeLightningEffect(point);
                for (LivingEntity e : nearby(point, 2.6, owner)) {
                    if (struck.add(e.getUniqueId())) strikeImpact(owner, e, damage, Material.YELLOW_STAINED_GLASS, 0.8, 0.35);
                }
                owner.getWorld().playSound(point, "minecraft:entity.lightning_bolt.impact", SoundCategory.PLAYERS, 0.7f, 1.3f + strike * 0.03f);
            }, i * 7L + 12L);
        }
    }

    private boolean hitAllowed(LivingEntity target, Player caster) { return canAffect(caster, target); }

    private void displayProjectileAt(Player owner, Location destination, Material material, int steps,
                                      double speed, double damage, Set<UUID> alreadyHit) {
        if (destination == null || destination.getWorld() != owner.getWorld()) return;
        Location start = owner.getEyeLocation().clone();
        Vector delta = destination.toVector().subtract(start.toVector());
        if (delta.lengthSquared() < 0.01) return;
        Vector direction = delta.normalize();
        BlockDisplay shard = displayBlock(start, material);
        if (shard == null) return;
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || !shard.isValid() || age++ >= steps) {
                    removeDisplay(shard);
                    cancel();
                    return;
                }
                Location next = shard.getLocation().clone().add(direction.clone().multiply(speed));
                if (!next.getBlock().isPassable() && next.distanceSquared(destination) > 2.25) {
                    owner.getWorld().spawnParticle(Particle.BLOCK, next, 8, 0.12, 0.12, 0.12,
                        Bukkit.createBlockData(material));
                    removeDisplay(shard);
                    cancel();
                    return;
                }
                shard.teleport(next);
                owner.getWorld().spawnParticle(Particle.BLOCK, next, 2, 0.025, 0.025, 0.025,
                    Bukkit.createBlockData(material));
                for (LivingEntity victim : nearby(next, 1.0, owner)) {
                    if (victim.getLocation().distanceSquared(next) > 2.4) continue;
                    if (!alreadyHit.add(victim.getUniqueId())) {
                        removeDisplay(shard);
                        cancel();
                        return;
                    }
                    strikeImpact(owner, victim, damage, material, 0.7, 0.18);
                    owner.getWorld().playSound(victim.getLocation(), "minecraft:block.amethyst_block.hit",
                        SoundCategory.PLAYERS, 0.85f, 1.25f);
                    removeDisplay(shard);
                    cancel();
                    return;
                }
                if (next.distanceSquared(destination) < 0.5) {
                    removeDisplay(shard);
                    cancel();
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

        private void performAbility(Player p, String id, int slot, LivingEntity target) {
        performAbilityV4(p, id, slot, target);
    }

    // ---- Ability choreography helpers -------------------------------------------------------

    private void play(Player p, String sound, float volume, float pitch) {
        p.playSound(p.getLocation(), sound, SoundCategory.PLAYERS, volume, pitch);
    }

    private void particle(Location at, String particleName, int count, double ox, double oy, double oz,
                          double extra, int rgb, float size) {
        try {
            Particle particle = Particle.valueOf(particleName);
            if (particle == Particle.DUST) {
                at.getWorld().spawnParticle(particle, at, count, ox, oy, oz, extra, new Particle.DustOptions(Color.fromRGB(rgb), size));
            } else if (particle == Particle.BLOCK) {
                at.getWorld().spawnParticle(particle, at, count, ox, oy, oz, Material.MOSS_BLOCK.createBlockData());
            } else {
                at.getWorld().spawnParticle(particle, at, count, ox, oy, oz, extra);
            }
        } catch (IllegalArgumentException ignored) { }
    }

    private void drawLine(Location start, Vector direction, double length, double spacing, String particleName, int rgb, int heightSteps) {
        Vector dir = direction.clone().normalize(); int points = Math.max(2, (int) (length / Math.max(0.15, spacing)));
        for (int i = 1; i <= points; i++) {
            Location at = start.clone().add(dir.clone().multiply(i * length / points));
            particle(at, particleName, 1, 0.015, 0.02, 0.015, 0.005, rgb, 1f);
            if (heightSteps > 1 && i % 2 == 0) particle(at.clone().add(0, 0.25, 0), "DUST", 1, 0, 0, 0, 0, rgb, 0.9f);
        }
    }

    private void drawBeam(Location start, Location end, String particleName, int rgb, int count) {
        if (start.getWorld() != end.getWorld()) return;
        Vector delta = end.toVector().subtract(start.toVector()); double length = delta.length(); if (length < 0.1) return;
        Vector dir = delta.normalize(); int points = Math.max(4, count);
        for (int i = 0; i <= points; i++) particle(start.clone().add(dir.clone().multiply(length * i / points)), particleName, 1, 0.025, 0.025, 0.025, 0.003, rgb, 1f);
    }

    private void ring(Location center, double radius, int points, String particleName, int rgb, float size, double y) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            particle(center.clone().add(Math.cos(a) * radius, y, Math.sin(a) * radius), particleName, 1, 0.015, 0.02, 0.015, 0.003, rgb, size);
        }
    }

    private void sphere(Location center, double radius, int points, String particleName, int rgb, float size) {
        int count = Math.max(12, points);
        for (int i = 0; i < count; i++) {
            double y = 1.0 - 2.0 * (i + 0.5) / count;
            double r = Math.sqrt(Math.max(0, 1 - y * y));
            double theta = Math.PI * (1 + Math.sqrt(5)) * i;
            Location at = center.clone().add(Math.cos(theta) * r * radius, y * radius, Math.sin(theta) * r * radius);
            particle(at, particleName, 1, 0, 0, 0, 0, rgb, size);
        }
    }

    private void spiral(Location center, double radius, double height, int points, String particleName, int rgb) {
        for (int i = 0; i < points; i++) {
            double t = i / (double) points, angle = t * Math.PI * 5;
            Location at = center.clone().add(Math.cos(angle) * radius * (0.45 + t * 0.55), t * height, Math.sin(angle) * radius * (0.45 + t * 0.55));
            particle(at, particleName, 1, 0.015, 0.02, 0.015, 0.003, rgb, 1f);
        }
    }

    private void drawArc(Player p, double length, double width, String particleName, int rgb) {
        Vector forward = flatDirection(p), right = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = p.getLocation().clone().add(0, 1, 0);
        for (int i = 0; i <= 20; i++) {
            double t = i / 20.0, angle = Math.PI * t;
            Vector offset = forward.clone().multiply(Math.sin(angle) * length * 0.55).add(right.clone().multiply(Math.cos(angle) * width));
            particle(origin.clone().add(offset), particleName, 2, 0.025, 0.025, 0.025, 0.003, rgb, 1f);
        }
    }

    private void coneVisual(Player p, double length, int rgb, String particleName) {
        Vector forward = p.getLocation().getDirection().normalize(), right = new Vector(-forward.getZ(), 0, forward.getX()).normalize();
        Location eye = p.getEyeLocation();
        for (int step = 1; step <= 8; step++) {
            double distance = length * step / 8.0, width = distance * 0.38;
            for (int side = -2; side <= 2; side++) {
                Location at = eye.clone().add(forward.clone().multiply(distance)).add(right.clone().multiply(width * side / 2.0));
                particle(at, particleName, 1, 0.03, 0.03, 0.03, 0.003, rgb, 1f);
            }
        }
    }

    private void groundRing(Location center, double radius, int points, org.bukkit.block.data.BlockData blockData, int rgb) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            Location at = center.clone().add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius);
            try { at.getWorld().spawnParticle(Particle.BLOCK, at, 3, 0.12, 0.04, 0.12, blockData); } catch (IllegalArgumentException ignored) { }
            if (i % 2 == 0) particle(at, "DUST", 1, 0, 0, 0, 0, rgb, 0.9f);
        }
    }

    private void nova(Player p, double radius, int rgb, int points) { novaAt(p.getLocation().add(0, 1, 0), radius, rgb, points); }
    private void novaAt(Location center, double radius, int rgb, int points) {
        ring(center, radius, points, "FLAME", rgb, 1f, 0.05);
        ring(center, radius * 0.66, points, "DUST", rgb, 1.4f, 0.25);
        particle(center, "END_ROD", 16, 0.45, 0.35, 0.45, 0.03, rgb, 1.1f);
    }

    private void emberTrail(Player p, Location start, Vector dir, int length, int rgb, double lift) {
        for (int i = 0; i < length; i++) {
            Location at = start.clone().add(dir.clone().multiply(i));
            particle(at.clone().subtract(0, 0.75, 0), "DUST", 2, 0.18, 0.02, 0.18, 0, rgb, 1.05f);
            particle(at.clone().subtract(0, 0.45, 0), rgb == 0xFF6A16 ? "FLAME" : "FALLING_DUST", 1, 0.12, 0.08, 0.12, 0.004, rgb, 0.9f);
        }
    }

    private Vector flatDirection(Player p) {
        Vector v = p.getLocation().getDirection().clone(); v.setY(0);
        if (v.lengthSquared() < 0.01) v = new Vector(0, 0, 1);
        return v.normalize();
    }

    private List<LivingEntity> lineTargets(Player p, Vector dir, double length, double width) {
        List<LivingEntity> found = new ArrayList<>(); Location start = p.getLocation().clone().add(0, 0.9, 0);
        for (LivingEntity e : nearby(p, length + 2)) {
            Vector rel = e.getLocation().clone().add(0, 0.9, 0).toVector().subtract(start.toVector());
            double along = rel.dot(dir); if (along < 0 || along > length) continue;
            double side = rel.subtract(dir.clone().multiply(along)).length(); if (side <= width) found.add(e);
        }
        return found;
    }

    private List<LivingEntity> coneTargets(Player p, double range, double dot) {
        Vector dir = p.getEyeLocation().getDirection().normalize();
        return nearby(p, range).stream().filter(e -> {
            Vector to = e.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector());
            return to.length() <= range && to.lengthSquared() > 0.01 && dir.dot(to.normalize()) >= dot;
        }).toList();
    }

    private void movingWave(Player p, Vector dir, int length, double width, String particleName, int rgb,
                            double damage, double knockback, double lift, PotionEffectType effectType, int effectDuration, int effectAmp) {
        Location start = p.getLocation().clone(); Vector forward = dir.clone().normalize(), right = new Vector(-forward.getZ(), 0, forward.getX());
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() { int step = 0; public void run() {
            if (!p.isOnline() || step >= length) { cancel(); return; }
            Location front = start.clone().add(forward.clone().multiply(step + 1));
            for (int side = -2; side <= 2; side++) {
                Location at = front.clone().add(right.clone().multiply(side * width / 2)).add(0, 0.65 + (side % 2 == 0 ? 0.45 : 0), 0);
                particle(at, particleName, 2, 0.08, 0.22, 0.08, 0.008, rgb, 1f); particle(at.clone().subtract(0, 0.55, 0), "DUST", 1, 0.02, 0, 0.02, 0, rgb, 1f);
            }
            for (LivingEntity e : nearby(front, width / 2 + 1.2, p)) if (hit.add(e.getUniqueId()) && e.getLocation().distanceSquared(front) <= (width / 2 + 1.2) * (width / 2 + 1.2)) {
                hit(p, e, damage); push(p, e, knockback, lift); if (effectType != null) potion(e, effectType, effectDuration, effectAmp);
            }
            step++;
        }}.runTaskTimer(this, 0L, 1L);
    }

    private void whirlpool(Player p, Location center, double radius, int pulses, String particleName, int rgb, PotionEffectType effectType) {
        new BukkitRunnable() { int step = 0; public void run() {
            if (step >= pulses || !p.isOnline()) { cancel(); return; }
            double r = radius - step * 0.45; ring(center.clone().add(0, 0.2 + step * 0.08, 0), r, 24, particleName, rgb, 1f, 0.1);
            for (LivingEntity e : nearby(center, radius + 1, p)) { pullTo(p, center, e, 0.45 + step * 0.08, 0.08); if (effectType != null) potion(e, effectType, 35, 1); if (step % 2 == 0) hit(p, e, 1.2); }
            step++;
        }}.runTaskTimer(this, 0L, 4L);
    }

    private void tornado(Player p, Location center, double radius, double height, int seconds, int rgb) {
        new BukkitRunnable() { int step = 0; public void run() {
            if (!p.isOnline() || step >= seconds * 4) { cancel(); return; }
            for (int y = 0; y < 6; y++) {
                double a = step * 0.42 + y * 0.8, r = radius * (0.25 + y / 7.5);
                particle(center.clone().add(Math.cos(a) * r, y * height / 6.0, Math.sin(a) * r), "CLOUD", 2, 0.12, 0.12, 0.12, 0.01, rgb, 1f);
            }
            for (LivingEntity e : nearby(center, radius, p)) { pull(p, e, 0.38, 0.34); if (step % 6 == 0) { hit(p, e, 2.5); push(p, e, 0.35, 0.75); } }
            step++;
        }}.runTaskTimer(this, 0L, 5L);
    }

    private void groundFault(Player p, double radius, int segments, int rgb, org.bukkit.block.data.BlockData data) {
        Location center = p.getLocation(); Vector forward = flatDirection(p), right = new Vector(-forward.getZ(), 0, forward.getX());
        for (int i = 1; i <= segments; i++) { final int step = i; new BukkitRunnable() { public void run() {
            double dist = radius * step / segments;
            for (int side = -2; side <= 2; side++) {
                Location at = center.clone().add(forward.clone().multiply(dist)).add(right.clone().multiply(side * 0.6));
                try { at.getWorld().spawnParticle(Particle.BLOCK, at, 7, 0.22, 0.12, 0.22, data); } catch (IllegalArgumentException ignored) { }
                particle(at.clone().add(0, 0.1, 0), "DUST", 2, 0.05, 0.01, 0.05, 0, rgb, 1f);
            }
        }}.runTaskLater(this, i * 2L); }
    }

    private void delayedMetalSlam(Player p, int pulses, int delay) {
        for (int i = 0; i < pulses; i++) { final int n = i; new BukkitRunnable() { public void run() {
            ring(p.getLocation(), 2.5 + n * 1.8, 22, "CRIT", 0xC7D1D8, 1f, 0.15);
            for (LivingEntity e : nearby(p, 8)) { pull(p, e, 0.4, 0.7); if (n == pulses - 1) hit(p, e, 5); }
        }}.runTaskLater(this, i * delay); }
    }

    private void lockMovement(Player target, int durationTicks) {
        if (target == null || !target.isOnline() || durationTicks <= 0) return;
        long until = System.currentTimeMillis() + durationTicks * 50L;
        movementLockUntil.merge(target.getUniqueId(), until, Math::max);
        target.setVelocity(new Vector(0, 0, 0));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMovementLocked(PlayerMoveEvent event) {
        if (event instanceof PlayerTeleportEvent) return;
        Player player = event.getPlayer();
        long until = movementLockUntil.getOrDefault(player.getUniqueId(), 0L);
        if (until <= System.currentTimeMillis()) {
            movementLockUntil.remove(player.getUniqueId());
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;
        if (from.getWorld() != to.getWorld()
            || from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
            event.setTo(new Location(from.getWorld(), from.getX(), from.getY(), from.getZ(), to.getYaw(), to.getPitch()));
            player.setVelocity(new Vector(0, 0, 0));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onLockedTeleport(PlayerTeleportEvent event) {
        long until = movementLockUntil.getOrDefault(event.getPlayer().getUniqueId(), 0L);
        if (until > System.currentTimeMillis()
            && event.getCause() != PlayerTeleportEvent.TeleportCause.PLUGIN) {
            event.setCancelled(true);
        }
    }

    private void immobilize(LivingEntity entity, int durationTicks) {
        if (entity == null || !entity.isValid()) return;
        entity.setVelocity(new Vector(0, 0, 0));
        if (entity instanceof Player player) lockMovement(player, durationTicks);
        else potion(entity, PotionEffectType.SLOWNESS, durationTicks, 8);
    }

    private void rootSnare(Player p, Location center, double radius, int duration, int rgb) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI * 2 / 16; Location at = center.clone().add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius);
            particle(at, "CHERRY_LEAVES", 2, 0.04, 0.03, 0.04, 0.01, rgb, 1f); particle(at.clone().add(0, 0.65, 0), "HAPPY_VILLAGER", 1, 0, 0.12, 0, 0, 0x77E08C, 1f);
        }
        for (LivingEntity e : nearby(center, radius, p)) immobilize(e, duration);
    }

    private void ashStorm(Player p, Location center, double radius, int seconds) {
        new BukkitRunnable() { int step = 0; public void run() {
            if (!p.isOnline() || step >= seconds * 2) { cancel(); return; }
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8 + step * 0.15;
                Location at = center.clone().add(Math.cos(a) * radius * ((i % 3) + 1) / 3.0, 0.4 + (i % 4) * 0.35, Math.sin(a) * radius * ((i % 3) + 1) / 3.0);
                particle(at, "WHITE_ASH", 1, 0.12, 0.3, 0.12, 0.01, 0xA6A6A6, 1f);
            }
            step++;
        }}.runTaskTimer(this, 0L, 5L);
    }

    private void smokeBomb(Player p, Location center, double radius) {
        sphere(center.clone().add(0, 1, 0), radius, 48, "CAMPFIRE_COSY_SMOKE", 0xA6A6B8, 1.2f);
        for (LivingEntity e : nearby(center, radius, p)) { potion(e, PotionEffectType.NAUSEA, 65, 0); potion(e, PotionEffectType.SLOWNESS, 55, 1); }
    }

    private void flowerBloom(Location center, double radius, int rgb) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4; Location petal = center.clone().add(Math.cos(a) * radius, 0.3, Math.sin(a) * radius);
            particle(petal, "CHERRY_LEAVES", 10, 0.25, 0.4, 0.25, 0.01, rgb, 1f);
            particle(petal.clone().add(0, 0.5, 0), "HAPPY_VILLAGER", 4, 0.12, 0.25, 0.12, 0.01, 0x77E08C, 1f);
        }
    }

    private void corrodeArmor(LivingEntity target) {
        if (!(target instanceof Player player)) return;
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor == null || armor.getType().isAir()) continue;
            short max = armor.getType().getMaxDurability();
            if (max <= 0 || !(armor.getItemMeta() instanceof org.bukkit.inventory.meta.Damageable damageable)) continue;
            damageable.setDamage(Math.min(max - 1, damageable.getDamage() + 7));
            armor.setItemMeta((ItemMeta) damageable);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        UUID id = victim.getUniqueId();
        long now = System.currentTimeMillis();
        if (phaseUntil.getOrDefault(id, 0L) > now
            && event.getCause() != EntityDamageEvent.DamageCause.VOID
            && event.getCause() != EntityDamageEvent.DamageCause.SUFFOCATION) {
            event.setCancelled(true);
            return;
        }
        GemState state = activeGem(victim);
        if (state != null && state.pristine() > -3) {
            if (state.id().equals("gale") && event.getCause() == EntityDamageEvent.DamageCause.FALL)
                event.setDamage(event.getDamage() * 0.45);
            if (state.id().equals("vapor") && event.getCause() == EntityDamageEvent.DamageCause.FALL) {
                event.setDamage(event.getDamage() * 0.55);
                Bukkit.getScheduler().runTask(this, () -> {
                    if (victim.isOnline() && victim.isOnGround()) {
                        Vector v = victim.getVelocity();
                        victim.setVelocity(new Vector(v.getX() * 1.12, Math.max(0.12, v.getY()), v.getZ() * 1.12));
                    }
                });
            }
            if (state.id().equals("glacier") && event.getCause() == EntityDamageEvent.DamageCause.FREEZE)
                event.setDamage(event.getDamage() * 0.4);
            if (state.id().equals("alloy") && event instanceof EntityDamageByEntityEvent
                && passiveReady(victim, "alloy-reactive-plating", 18000L)) {
                event.setDamage(event.getDamage() * 0.78);
                victim.getWorld().playSound(victim.getLocation(), "minecraft:block.anvil.land",
                    SoundCategory.PLAYERS, 0.55f, 1.5f);
                particle(victim.getLocation().add(0, 1, 0), "CRIT", 9, 0.18, 0.3, 0.18, 0.01, 0xC7D1D8, 0.9f);
            }
            if (state.id().equals("alloy") && guardUntil.getOrDefault(id, 0L) > now
                && event instanceof EntityDamageByEntityEvent by) {
                event.setDamage(event.getDamage() * 0.55);
                Entity attacker = by.getDamager() instanceof Projectile projectile
                    && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living) {
                    Bukkit.getScheduler().runTask(this, () -> {
                        if (living.isValid() && canAffect(victim, living)) living.damage(2.5, victim);
                    });
                }
                particle(victim.getLocation().add(0, 1, 0), "CRIT", 10, 0.25, 0.3, 0.25, 0.01, 0xC7D1D8, 1f);
            }
            if (state.id().equals("magma") && guardUntil.getOrDefault(id, 0L) > now
                && event instanceof EntityDamageByEntityEvent by) {
                Entity attacker = by.getDamager() instanceof Projectile projectile
                    && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living && canAffect(victim, living)) {
                    living.setFireTicks(65);
                    particle(living.getLocation().add(0, 1, 0), "FLAME", 8, 0.2, 0.3, 0.2, 0.01, 0xFF5A12, 1f);
                }
            }
            if (state.id().equals("mire") && event instanceof EntityDamageByEntityEvent by) {
                Entity attacker = by.getDamager() instanceof Projectile projectile
                    && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living && passiveReady(victim, "mire-silt", 9000L)) {
                    living.setVelocity(living.getVelocity().multiply(0.72));
                    particle(living.getLocation().add(0, 0.8, 0), "FALLING_DUST", 6, 0.18, 0.2, 0.18, 0.01, 0x60452E, 1f);
                }
            }
            if ((state.id().equals("terra") || state.id().equals("orbit"))
                && event instanceof EntityDamageByEntityEvent && victim.isOnGround()) {
                double resistance = state.id().equals("terra") ? 0.42 : 0.60;
                Bukkit.getScheduler().runTask(this, () -> {
                    if (victim.isOnline() && victim.isOnGround()) {
                        Vector velocity = victim.getVelocity();
                        victim.setVelocity(new Vector(velocity.getX() * resistance, velocity.getY(), velocity.getZ() * resistance));
                    }
                });
            }
            if (state.id().equals("wraith") && event.getFinalDamage() >= 4.0
                && now >= afterimageReady.getOrDefault(id, 0L)) {
                afterimageReady.put(id, now + 24000L);
                conceal(victim, 34);
                particle(victim.getLocation().add(0, 1, 0), "SOUL_FIRE_FLAME", 16, 0.3, 0.45, 0.3, 0.01, 0x48D9D0, 1f);
                victim.getWorld().playSound(victim.getLocation(), "minecraft:entity.allay.ambient_with_item",
                    SoundCategory.PLAYERS, 0.7f, 0.7f);
            }
            if (state.id().equals("prism") && event instanceof EntityDamageByEntityEvent by
                && by.getDamager() instanceof Projectile projectile
                && now >= prismDeflectReady.getOrDefault(id, 0L)) {
                prismDeflectReady.put(id, now + 22000L);
                event.setCancelled(true);
                projectile.setVelocity(projectile.getVelocity().multiply(-1.15));
                particle(victim.getLocation().add(0, 1, 0), "END_ROD", 14, 0.25, 0.35, 0.25, 0.01, 0xD77BFF, 1f);
                victim.getWorld().playSound(victim.getLocation(), "minecraft:block.amethyst_block.chime",
                    SoundCategory.PLAYERS, 0.8f, 1.7f);
            }
        }
        UUID tether = soulTethers.get(id);
        if (tether != null && soulTetherUntil.getOrDefault(id, 0L) > now && event.getFinalDamage() > 0) {
            Entity linked = Bukkit.getEntity(tether);
            if (linked instanceof LivingEntity le && le.isValid() && canAffect(victim, le)) {
                double transferred = event.getFinalDamage() * 0.35;
                Bukkit.getScheduler().runTask(this, () -> {
                    if (le.isValid() && canAffect(victim, le)) le.damage(transferred, victim);
                });
            }
        }
    }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        Player player = event.getPlayer();
        Vector velocity = player.getVelocity();
        if (!player.isOnGround() || velocity.getX() * velocity.getX() + velocity.getZ() * velocity.getZ() > 0.0025) return;
        GemState state = activeGem(player);
        if (state == null || !state.id().equals("haze") || state.pristine() == -3) return;
        if (passiveReady(player, "haze-still-mist", 14000L)) {
            conceal(player, 40);
            player.getWorld().playSound(player.getLocation(), "minecraft:block.fire.extinguish", SoundCategory.PLAYERS, 0.75f, 1.15f);
            particle(player.getLocation().add(0, 1, 0), "CAMPFIRE_COSY_SMOKE", 20, 0.3, 0.55, 0.3, 0.015, 0xA6A6B8, 1f);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPearlTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;
        GemState state = activeGem(event.getPlayer());
        if (state == null || !state.id().equals("rift") || state.pristine() == -3) return;
        Player player = event.getPlayer();
        phaseUntil.put(player.getUniqueId(), System.currentTimeMillis() + 850L);
        player.setFallDistance(0);
        if (event.getTo() != null) {
            particle(event.getTo(), "PORTAL", 18, 0.3, 0.45, 0.3, 0.01, 0x9C42E8, 1f);
            player.getWorld().playSound(event.getTo(), "minecraft:block.portal.travel", SoundCategory.PLAYERS, 0.7f, 1.3f);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMelee(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player player) attacker = player;
        else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player player) attacker = player;
        if (attacker == null || !(event.getEntity() instanceof LivingEntity target)) return;
        Player source = attacker;
        UUID id = source.getUniqueId();
        GemState state = activeGem(source);
        if (state == null || state.pristine() == -3 || !canAffect(source, target)) return;

        if (empoweredHits.remove(id) && state.id().equals("crimson")) {
            event.setDamage(event.getDamage() + 4.0);
            particle(target.getLocation().add(0, 1, 0), "DAMAGE_INDICATOR", 10, 0.2, 0.3, 0.2, 0.01, 0xB51235, 1f);
            source.getWorld().playSound(target.getLocation(), "minecraft:entity.player.attack.strong", SoundCategory.PLAYERS, 0.9f, 0.65f);
        }
        if (state.id().equals("chrono") && passiveReady(source, "chrono-tempo-theft", 12000L)) {
            long now = System.currentTimeMillis();
            cooldownUntil.replaceAll((key, until) -> key.startsWith(id + ":") ? Math.max(now, until - 3500L) : until);
            source.sendActionBar(Component.text("◷ TEMPO STOLEN  /  3.5s RECOVERED", NamedTextColor.GOLD, TextDecoration.BOLD));
            particle(source.getLocation().add(0, 1, 0), "END_ROD", 8, 0.22, 0.35, 0.22, 0.01, 0xE7C65B, 1f);
        }
        if (state.id().equals("toxin") && passiveReady(source, "toxin-venomous-edge", 12000L)) {
            event.setDamage(event.getDamage() + 1.0);
            potion(target, PotionEffectType.POISON, 40, 0);
            particle(target.getLocation().add(0, 0.9, 0), "ENTITY_EFFECT", 7, 0.12, 0.18, 0.12, 0.01, 0xA3F02B, 0.9f);
        }
        if (state.id().equals("decay") && passiveReady(source, "decay-rotproof-mark", 12000L)) {
            potion(target, PotionEffectType.WITHER, 45, 0);
            particle(target.getLocation().add(0, 0.8, 0), "ASH", 8, 0.16, 0.2, 0.16, 0.01, 0x59405D, 0.9f);
        }
        if (state.id().equals("volt") && voltCharge.getOrDefault(id, 0) >= 5) {
            voltCharge.remove(id);
            event.setDamage(event.getDamage() + 3.0);
            source.getWorld().strikeLightningEffect(target.getLocation());
            source.getWorld().playSound(target.getLocation(), "minecraft:entity.lightning_bolt.impact", SoundCategory.PLAYERS, 0.9f, 1.45f);
            particle(target.getLocation().add(0, 1, 0), "ELECTRIC_SPARK", 18, 0.2, 0.35, 0.2, 0.08, 0xFFF05A, 1f);
        }
        if (state.id().equals("eclipse")) {
            long time = source.getWorld().getTime();
            boolean dark = (time >= 13000 && time <= 23000) || source.getLocation().getBlock().getLightLevel() <= 4;
            if (dark && passiveReady(source, "eclipse-night-sovereign", 12000L)) {
                event.setDamage(event.getDamage() + 2.0);
                particle(target.getLocation().add(0, 1, 0), "SQUID_INK", 10, 0.16, 0.28, 0.16, 0.01, 0x17121F, 0.9f);
            }
        }
        if (state.id().equals("crimson") && bloodFrenzyUntil.getOrDefault(id, 0L) > System.currentTimeMillis()) {
            event.setDamage(event.getDamage() + 1.5);
            Bukkit.getScheduler().runTask(this, () -> { if (source.isOnline()) heal(source, 1.0); });
        }
    }

        @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String root = command.getName().toLowerCase(Locale.ROOT);
        if (root.equals("trust") || root.equals("untrust")) return args.length == 1 ? Bukkit.getOnlinePlayers().stream().map(Player::getName).filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList() : List.of();
        if (root.equals("toggle")) return args.length == 1 ? List.of("ability") : List.of();
        if (!root.equals("gem")) return List.of();
        if (args.length == 1) return List.of("help", "menu", "list", "info", "status", "recipes", "trust", "trustlist", "untrust", "toggle", "give", "allowance", "nocooldown", "reload").stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("give"))) return GEMS.stream().map(Gem::id).filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && (args[0].equalsIgnoreCase("allowance") || args[0].equalsIgnoreCase("nocooldown") || args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("nocooldown")) return List.of("on", "off");
        if (args.length == 3 && args[0].equalsIgnoreCase("allowance")) return List.of("1", "2", "3", "4", "5");
        if (args.length == 2 && args[0].equalsIgnoreCase("toggle")) return List.of("ability");
        return List.of();
    }

    private String roman(int n) { return n == 1 ? "I" : n == 2 ? "II" : "III"; }
    private String conditionName(int value) {
        return switch (value) {
            case 3 -> "PERFECT"; case 2 -> "PRISTINE"; case 1 -> "POLISHED"; case 0 -> "NORMAL";
            case -1 -> "CRACKED"; case -2 -> "HEAVILY CRACKED"; default -> "BROKEN";
        };
    }
    private NamedTextColor pristineColor(int value) { return value < 0 ? NamedTextColor.RED : value > 0 ? NamedTextColor.GREEN : NamedTextColor.WHITE; }
    private int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    private static final class MenuHolder implements InventoryHolder {
        private final String page;
        private final String gemId;
        private Inventory inventory;
        private MenuHolder(String page, String gemId) { this.page = page; this.gemId = gemId; }
        private void bind(Inventory inventory) { this.inventory = inventory; }
        public String page() { return page; }
        public String gemId() { return gemId; }
        @Override public Inventory getInventory() { return inventory; }
    }
}
