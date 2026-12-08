package com.elementalgems;

import io.papermc.paper.event.player.PlayerFlowerPotManipulateEvent;
import io.papermc.paper.event.player.PlayerItemFrameChangeEvent;
import io.papermc.paper.event.player.PlayerSwapWithEquipmentSlotEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.Particle;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Container;
import org.bukkit.block.TileState;
import org.bukkit.block.data.BlockData;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.CraftItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryPickupItemEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerArmorStandManipulateEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

import java.lang.reflect.Method;
import java.time.Duration;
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

/**
 * ElementGems 4.0 — 24 offhand-bound elemental relics with kinetic &amp; domain choreography,
 * clean overhead ultimate display, armor-mitigated damage, trust, and PvP progression.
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

    private static final int[] CODEX_SLOTS = {
        10, 11, 12, 14, 15, 16,
        19, 20, 21, 23, 24, 25,
        28, 29, 30, 32, 33, 34,
        37, 38, 39, 41, 42, 43
    };

    private static final List<Gem> GEMS = List.of(
        gem("tide", "Tide", 0x25DFFF, "◈", "FALLING_WATER", "SPLASH",
            a("Riptide Hook", "Launch along a high-speed water line while a prismarine current sweeps targets sideways and douses fire.", "➤", 35),
            a("Undertow Vise", "Anchor a rotating current well that yanks enemies inward, drags them down, then snaps them outward.", "◎", 103),
            a("Leviathan Surge", "Unleash a multi-lane prismarine & blue-ice wave that crashes through targets and hurls them off-line.", "🌊", 273),
            "Tidal Momentum", "Submerged movement grants water agility and breath; surfacing triggers a brief current surge.",
            "minecraft:entity.dolphin.splash", "minecraft:block.conduit.activate", "minecraft:entity.ender_dragon.flap"),
        gem("gale", "Gale", 0xEAF7FF, "✧", "CLOUD", "SMALL_GUST",
            a("Jetstream Vault", "Vault skyward inside a rotating wind-glass barrier that deflects incoming projectiles and cushions descent.", "⬆", 35),
            a("Razor Shear", "Fire a high-velocity pressure blade downrange that slices through enemies and launches them sideways.", "⌁", 103),
            a("Cyclone Maelstrom", "Spin a towering glass vortex that pulls foes into an ascending spiral before slamming them down.", "⟲", 273),
            "Updraft Reserve", "High-speed falls engage a controlled air cushion without allowing infinite fall-reset spam.",
            "minecraft:entity.phantom.flap", "minecraft:entity.player.attack.sweep", "minecraft:entity.warden.sonic_boom"),
        gem("terra", "Terra", 0x7B673F, "▲", "BLOCK", "HAPPY_VILLAGER",
            a("Siege Boulder", "Hurl a spinning stone boulder that shatters on the first enemy or obstacle with heavy impact.", "◆", 35),
            a("Bastion Bulwark", "Snap up a 5x3 cobblestone barricade ahead of you, shoving nearby foes out of the lane.", "▥", 103),
            a("Tectonic Rupture", "Detonate sequential deepslate pillars down a fault line that launch enemies skyward.", "⛰", 273),
            "Fault Anchor", "Grounded stance dampens incoming knockback and reduces heavy fall shock.",
            "minecraft:block.stone.hit", "minecraft:block.deepslate.break", "minecraft:entity.generic.explode"),
        gem("pyre", "Pyre", 0xFF6A16, "♨", "FLAME", "LAVA",
            a("Emberwake Dash", "Streak forward leaving a temporary netherrack & magma wake that scorches enemies along your path.", "➤", 35),
            a("Furnace Ring", "Ignite a rotating magma ring and scorched floor plates that burn and blast back nearby foes.", "♨", 103),
            a("Solar Cataclysm", "Erupt a wide magma basin and solar shockwave that blasts enemies outward in a flare.", "✹", 273),
            "Cinderheart", "Natural fire resistance with accelerated flame dissipation on your body.",
            "minecraft:item.firecharge.use", "minecraft:entity.blaze.shoot", "minecraft:entity.generic.explode"),
        gem("alloy", "Alloy", 0xC7D1D8, "◇", "CRIT", "ELECTRIC_SPARK",
            a("Aegis Orbit", "Orbit three iron plates around you for 6.5s that guard incoming blows and counter-shove attackers.", "▣", 35),
            a("Railshot", "Launch a high-speed iron slug that pierces into targets with a sharp metallic impact.", "✣", 103),
            a("Magnetar Slam", "Pull foes toward your point inside iron bars, then detonate an outward metallic shock-slam.", "⛓", 273),
            "Reactive Alloy", "Reinforced plating cuts incoming melee force and counters close-range hits.",
            "minecraft:block.anvil.land", "minecraft:item.trident.throw", "minecraft:block.beacon.activate"),
        gem("wraith", "Wraith", 0x48D9D0, "☽", "SOUL_FIRE_FLAME", "SOUL",
            a("Veilwalk", "Vanish completely from other players—armor, held items, and name—while phasing forward with a speed burst.", "◌", 35),
            a("Soul Tether", "Link your target for 5s so a share of damage you take echoes back into them while you sprint.", "⌁", 103),
            a("Requiem Triad", "Raise three soul pylons that strike in sequence, siphoning life back into you on each hit.", "☠", 273),
            "Death Echo", "Heavy blows trigger a soul slip with speed; crouching in low light grants night vision.",
            "minecraft:entity.allay.ambient_with_item", "minecraft:entity.ghast.scream", "minecraft:entity.evoker.prepare_summon"),
        gem("flora", "Flora", 0xF58BCB, "❀", "CHERRY_LEAVES", "HAPPY_VILLAGER",
            a("Thorn Snare", "Bloom a moss patch and root-snare around your target, immobilizing and striking nearby foes.", "❧", 35),
            a("Heartwood Wall", "Grow a living timber & leaf barrier ahead while mending you and trusted allies nearby.", "♧", 103),
            a("Verdant Grove", "Raise a moss sanctuary with leaf cages that bind enemies and restore vitality to allies.", "✿", 273),
            "Verdant Renewal", "Standing on fertile soil, moss, or foliage periodically restores health.",
            "minecraft:block.azalea.break", "minecraft:block.roots.place", "minecraft:block.beehive.shear"),
        gem("rift", "Rift", 0x9C42E8, "⟡", "PORTAL", "REVERSE_PORTAL",
            a("Riftstep", "Blink up to 10 blocks along your sightline between twin purple-glass rift frames.", "⟡", 35),
            a("Exchange Gate", "Swap positions instantaneously with the enemy under your crosshair in a snapping rift.", "⇄", 103),
            a("Event Horizon", "Open an obsidian gravity well that drags foes inward before imploding in a shock burst.", "◉", 273),
            "Phase Traction", "Ender pearl arrivals grant a quick repositioning speed surge.",
            "minecraft:block.portal.travel", "minecraft:entity.enderman.teleport", "minecraft:entity.warden.sonic_boom"),
        gem("chrono", "Chrono", 0xE7C65B, "◷", "ENCHANT", "END_ROD",
            a("Rewind Step", "Snap back to your position and health from a few seconds ago inside golden stasis rings.", "↶", 35),
            a("Stasis Lock", "Trap your target inside a golden glass cage, locking their movement and actions.", "⌛", 103),
            a("Paradox Field", "Freeze enemies in time for 4s, then warp them back to their starting spots with a temporal pulse.", "◷", 273),
            "Borrowed Seconds", "Clean melee hits shave cooldown time off your active gem abilities on an internal timer.",
            "minecraft:block.note_block.chime", "minecraft:block.amethyst_block.chime", "minecraft:block.conduit.deactivate"),
        gem("prism", "Prism", 0xD77BFF, "✧", "END_ROD", "WITCH",
            a("Shard Relay", "Charge up, then fire six staggered amethyst shards aimed straight at your marked target.", "✦", 35),
            a("Refractive Shell", "Wrap yourself in an amethyst barrier with absorption and resistance that shoves back nearby foes.", "⬡", 103),
            a("Spectrum Spires", "Erupt seven amethyst spires in a ring that detonate in sequential crystal bursts.", "✧", 273),
            "Prismatic Parry", "Periodically deflects incoming projectiles back toward their source.",
            "minecraft:block.amethyst_block.break", "minecraft:block.glass.break", "minecraft:entity.ender_dragon.growl"),
        gem("mire", "Mire", 0x60452E, "◍", "FALLING_DUST", "BUBBLE",
            a("Sludge Mortar", "Launch a heavy mud glob that splashes on impact and drags targets down.", "●", 35),
            a("Sinking Bog", "Turn the ground into a temporary mud & rooted-dirt bog that pulls enemies inward.", "〰", 103),
            a("Drowned Fen", "Flood a wide basin with mud and mud bricks, pulling and crushing foes over repeated pulses.", "◉", 273),
            "Bogwalker", "Move freely across mud, soul sand, and powder snow without losing momentum.",
            "minecraft:block.mud.place", "minecraft:block.bubble_column.upwards_ambient", "minecraft:entity.slime.squish"),
        gem("magma", "Magma", 0xFF5A12, "♨", "DRIPPING_LAVA", "SMOKE",
            a("Molten Orb", "Hurl a glowing magma block projectile that scorches and weakens the first enemy hit.", "●", 35),
            a("Caldera Surge", "Charge heat, then erupt magma & netherrack plates with a spinning magma ring and blast.", "⬟", 103),
            a("Volcanic Heart", "Raise a magma & basalt crater with eight erupting magma vents and a heavy blast.", "▲", 273),
            "Lavaheart", "Lava and magma contact grant fire immunity and extinguish flames immediately.",
            "minecraft:block.lava.pop", "minecraft:item.firecharge.use", "minecraft:entity.generic.explode"),
        gem("cinder", "Cinder", 0xA6A6A6, "☄", "ASH", "WHITE_ASH",
            a("Ashfall Cutter", "Send a rolling blackstone & ash front downrange that shoves foes and clouds sight.", "☄", 35),
            a("Smoke Vanish", "Dissolve into ash with full player concealment and a dash to flank behind enemies.", "↝", 103),
            a("Pyroclastic Front", "Sweep a wide basalt wave and ash storm across the arena, scorching and blinding foes.", "☁", 273),
            "Ashen Lungs", "Clears blindness and darkness effects so your sightline stays sharp.",
            "minecraft:block.fire.extinguish", "minecraft:block.campfire.crackle", "minecraft:entity.blaze.ambient"),
        gem("haze", "Haze", 0xA6A6B8, "☁", "CAMPFIRE_COSY_SMOKE", "LARGE_SMOKE",
            a("Smoke Veil", "Raise a light-gray glass screen ahead while slipping into full concealment.", "☁", 35),
            a("Mirror Shift", "Pop a gray-glass mirage dome at your target point while slipping backward to reposition.", "◉", 103),
            a("Dead Air Maze", "Surround the zone with glass barriers and a mist dome while you move concealed inside.", "☷", 273),
            "Still Mist", "Sneaking triggers a brief mist concealment burst to slip past or reset angles.",
            "minecraft:block.fire.ambient", "minecraft:entity.phantom.ambient", "minecraft:entity.illusioner.mirror_move"),
        gem("glacier", "Glacier", 0xBDEEFF, "❄", "SNOWFLAKE", "END_ROD",
            a("Ice Lance", "Fire a high-speed packed-ice projectile that chills and pierces targets.", "❄", 35),
            a("Permafrost Cocoon", "Encase yourself in packed ice with heavy resistance and periodic healing.", "▱", 103),
            a("Absolute Zero", "Freeze enemies inside packed-ice cages and shatter them together in a frost blast.", "✥", 273),
            "Permafrost", "Resists slowness and freeze damage while moving smoothly through powder snow.",
            "minecraft:block.glass.hit", "minecraft:block.powder_snow.step", "minecraft:block.glass.break"),
        gem("crimson", "Crimson", 0xB51235, "♥", "DAMAGE_INDICATOR", "DRIPPING_WATER",
            a("Sanguine Thread", "Latch a crimson beam onto your target, draining vitality in pulses back into you.", "♥", 35),
            a("Heartbeat Rush", "Empower your next melee strike with bonus damage and wither alongside speed and regen.", "†", 103),
            a("Red Eclipse", "Ignite a crimson dome that empowers your strikes with lifesteal and bursts nearby foes.", "☾", 273),
            "Blood Rebate", "Eliminating an enemy player restores health and grants brief regeneration.",
            "minecraft:entity.player.hurt", "minecraft:entity.wither.shoot", "minecraft:entity.wither.ambient"),
        gem("vapor", "Vapor", 0xB8E9F5, "≈", "CLOUD", "WHITE_ASH",
            a("Vapor Slip", "Dash through a mist burst with full concealment and a light-blue glass shell.", "≈", 35),
            a("Dewguard", "Form a mist barrier that heals you, extinguishes fire, and softens incoming blows.", "❋", 103),
            a("Whiteout Chamber", "Raise a wide whiteout dome that slows and disorients foes while granting you speed and stealth.", "☁", 273),
            "Soft Landing", "Reduces fall damage so high drops stay safe and fast.",
            "minecraft:entity.breeze.idle_air", "minecraft:block.campfire.crackle", "minecraft:entity.phantom.flap"),
        gem("toxin", "Toxin", 0xA3F02B, "☣", "ENTITY_EFFECT", "BUBBLE",
            a("Venom Spike", "Fire a slime-core spike that poisons the target and corrodes armor durability.", "☣", 35),
            a("Caustic Pool", "Corrode the floor into lime terracotta and moss that poisons and weakens foes.", "●", 103),
            a("Plague Engine", "Expand a toxic lime dome that poisons, weakens, and blasts enemies inside.", "☠", 273),
            "Venomous Edge", "Periodic melee strikes apply a controlled venom mark to your target.",
            "minecraft:entity.slime.squish", "minecraft:entity.warden.attack_impact", "minecraft:entity.wither.spawn"),
        gem("phantom", "Phantom", 0xC6A0FF, "☾", "WITCH", "ENCHANT",
            a("Dread Pulse", "Expand a purple shock dome that blasts enemies back and disorients them.", "☾", 35),
            a("Nightmare Cage", "Trap your target in a purple glass cage with darkness and heavy restraint.", "↯", 103),
            a("Endless Slumber", "Cage nearby enemies in purple glass and detonate a psychic shockwave.", "✧", 273),
            "Dream Guard", "Clears nausea and darkness effects so disorientation cannot lock you down.",
            "minecraft:entity.warden.sonic_boom", "minecraft:entity.illusioner.cast_spell", "minecraft:entity.ghast.scream"),
        gem("volt", "Volt", 0xFFF05A, "ϟ", "ELECTRIC_SPARK", "CRIT",
            a("Arc Lock", "Strike your target with lightning and chain arcs across up to two nearby enemies.", "ϟ", 35),
            a("Capacitor Beam", "Charge up and fire a high-voltage beam downrange that shocks and shoves targets.", "➤", 103),
            a("Thunderhead", "Raise seven yellow storm pylons that call down lightning strikes in sequence.", "ϟ", 273),
            "Storm Circuit", "Sprinting in storms boosts speed and empowers occasional strikes with a lightning arc.",
            "minecraft:entity.lightning_bolt.impact", "minecraft:entity.lightning_bolt.thunder", "minecraft:entity.ender_dragon.flap"),
        gem("orbit", "Orbit", 0x7134B8, "◎", "REVERSE_PORTAL", "PORTAL",
            a("Orbital Slam", "Launch your enemy skyward in an obsidian ring, then slam them back down hard.", "↟", 35),
            a("Gravity Well", "Orbit obsidian masses that pull enemies inward before launching them outward.", "⊙", 103),
            a("Black Hole", "Collapse a dark singularity that pulls foes inward and detonates in a heavy blast.", "◉", 273),
            "Mass Anchor", "Reduces incoming melee impact while anchoring your stance.",
            "minecraft:block.beacon.power_select", "minecraft:entity.generic.explode", "minecraft:block.end_portal.spawn"),
        gem("eclipse", "Eclipse", 0x17121F, "◐", "SQUID_INK", "REVERSE_PORTAL",
            a("Umbral Fade", "Melt into shadow with full player concealment, a speed surge, and a flank dash.", "◐", 35),
            a("Nightglass Prison", "Lock your target inside a black glass cage with darkness and restraint.", "⛓", 103),
            a("Total Eclipse", "Close a black glass dome and blink behind up to four nearby foes in rapid strikes.", "◑", 273),
            "Night Sovereign", "Empowers your movement and precision strikes in darkness or at night.",
            "minecraft:entity.enderman.stare", "minecraft:entity.wither.ambient", "minecraft:entity.ender_dragon.growl"),
        gem("echo", "Echo", 0x39C9B6, "≋", "SCULK_SOUL", "SONIC_BOOM",
            a("Resonance Ray", "Charge a sonic wave and fire a travelling quartz shock-front that knocks foes back.", "≋", 35),
            a("Bell Breaker", "Ring out a sea-lantern shock ring that shoves enemies and reflects projectiles.", "♢", 103),
            a("Catastrophic Resonance", "Send four expanding quartz shock rings outward in sequence with a heavy final pulse.", "◉", 273),
            "Resonant Radar", "Periodically pings the nearest hostile player's distance with a sonar pulse.",
            "minecraft:block.note_block.bell", "minecraft:block.bell.use", "minecraft:entity.warden.sonic_boom"),
        gem("decay", "Decay", 0x59405D, "✥", "SPORE_BLOSSOM_AIR", "ASH",
            a("Rotseed", "Spread temporary mycelium and a spore dome that withers and slows nearby enemies.", "✥", 35),
            a("Parasite Harvest", "Drain vitality from your target in timed pulses while siphoning health back to you.", "⌁", 103),
            a("Necrotic Orchard", "Spread mycelium, moss cages, and wither across the zone before a final decay burst.", "✥", 273),
            "Rotproof", "Cleanses wither effects and marks targets on periodic melee hits.",
            "minecraft:block.spore_blossom.big", "minecraft:entity.wither.ambient", "minecraft:block.sculk.spread")
    );

    private static final Set<String> CHARGED_ABILITIES = Set.of(
        "Shard Relay", "Caldera Surge", "Capacitor Beam", "Resonance Ray"
    );

    private static final Set<String> UNBREAKABLE_BLOCKS = Set.of(
        "BEDROCK", "BARRIER", "END_PORTAL", "END_PORTAL_FRAME", "END_GATEWAY", "NETHER_PORTAL",
        "STRUCTURE_BLOCK", "JIGSAW", "COMMAND_BLOCK", "REPEATING_COMMAND_BLOCK", "CHAIN_COMMAND_BLOCK",
        "SPAWNER", "END_CRYSTAL"
    );

    private static final List<String> KNOWN_PROTECTION_PLUGINS = List.of(
        "Lands", "Towny", "Residence", "PlotSquared", "RedProtect", "GriefDefender", "HuskClaims"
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
    private final Map<UUID, UUID> overheadDisplays = new ConcurrentHashMap<>();
    private final Map<UUID, Long> concealedUntil = new HashMap<>();
    private final Map<UUID, BukkitTask> chargeTasks = new HashMap<>();
    private final Map<UUID, BossBar> chargeBars = new HashMap<>();
    private final Map<UUID, Long> globalAbilityReady = new HashMap<>();
    private final Set<UUID> abilityChatEnabled = new HashSet<>();
    private final Map<String, Long> passiveCooldowns = new HashMap<>();
    private final Map<UUID, Long> movementLockUntil = new HashMap<>();

    private NamespacedKey gemIdKey, tierKey, pristineKey, tokenKey, utilityKey;
    private long ticks;

    private static Ability a(String name, String description, String icon, int cooldown) {
        return new Ability(name, description, icon, cooldown);
    }

    private static Gem gem(String id, String name, int rgb, String symbol, String a1, String a2,
                           Ability one, Ability two, Ability ultimate, String passiveName,
                           String passiveDescription, String s1, String s2, String su) {
        return new Gem(id, name, rgb, symbol, a1, a2, one, two, ultimate,
            passiveName, passiveDescription, s1, s2, su);
    }

    @Override
    public void onEnable() {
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
        getLogger().info("ElementGems 4.0 loaded: 24 gems, 72 abilities, overhead ultimate indicator, temporary terrain, trust & charge bars.");
    }

    @Override
    public void onDisable() {
        cooldownUntil.clear();
        history.clear();
        passiveCooldowns.clear();
        movementLockUntil.clear();
        phaseUntil.clear();
        guardUntil.clear();
        soulTethers.clear();
        soulTetherUntil.clear();
        bloodFrenzyUntil.clear();
        pendingGemReturns.clear();

        for (BukkitTask task : chargeTasks.values()) task.cancel();
        chargeTasks.clear();

        for (BossBar bar : chargeBars.values()) bar.removeAll();
        chargeBars.clear();

        for (BlockDisplay display : new ArrayList<>(activeDisplays)) {
            if (display.isValid()) display.remove();
        }
        activeDisplays.clear();

        for (UUID playerId : new ArrayList<>(overheadDisplays.keySet())) {
            removeOverheadDisplay(playerId);
        }

        restoreAllTemporaryBlocks();

        for (UUID id : new HashSet<>(concealedUntil.keySet())) {
            Player hidden = Bukkit.getPlayer(id);
            if (hidden != null) {
                for (Player viewer : Bukkit.getOnlinePlayers()) {
                    if (viewer != hidden) viewer.showPlayer(this, hidden);
                }
            }
        }
        concealedUntil.clear();
    }

    // ---- Commands & Tab Completion ---------------------------------------------------------

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String root = command.getName().toLowerCase(Locale.ROOT);
        if (root.equals("ability")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            if (args.length != 1 || !(args[0].equals("1") || args[0].equals("2"))) {
                p.sendMessage(Component.text("Usage: /ability <1|2>", NamedTextColor.YELLOW));
                return true;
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
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            sendCommandGuide(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if (sub.equals("menu")) {
            if (sender instanceof Player p) openGemMenu(p);
            else sender.sendMessage("Players only.");
            return true;
        }
        if (sub.equals("list")) {
            sender.sendMessage(Component.text("✦  THE 24 ELEMENT GEMS  ✦", NamedTextColor.AQUA, TextDecoration.BOLD));
            for (int start = 0; start < GEMS.size(); start += 6) {
                Component line = Component.empty();
                for (Gem g : GEMS.subList(start, Math.min(start + 6, GEMS.size()))) {
                    line = line.append(Component.text(g.symbol() + " " + g.name(), TextColor.color(g.rgb())))
                               .append(Component.text("   ", NamedTextColor.DARK_GRAY));
                }
                sender.sendMessage(line);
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
            if (state == null) {
                p.sendMessage(Component.text("Place one Bliss Gem in your offhand to activate it.", NamedTextColor.YELLOW));
                return true;
            }
            Gem g = findGem(state.id());
            if (g == null) return true;
            p.sendMessage(Component.text(g.symbol() + " " + g.name() + "  •  Tier " + roman(state.tier()) + "  •  Pristine " + formatPristine(state.pristine()), TextColor.color(g.rgb())));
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
                sender.sendMessage(Component.text(target.getName() + " has reached their gem carry limit. Use /gem allowance first.", NamedTextColor.RED));
                return true;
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
            if (target == null || limit < 1 || limit > 24) {
                sender.sendMessage(Component.text("Player must be online; limit must be 1–24.", NamedTextColor.RED));
                return true;
            }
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
            boolean on = args[2].equalsIgnoreCase("on") || args[2].equalsIgnoreCase("true");
            boolean off = args[2].equalsIgnoreCase("off") || args[2].equalsIgnoreCase("false");
            if (target == null || (!on && !off)) {
                sender.sendMessage(Component.text("Player must be online; choose on or off.", NamedTextColor.RED));
                return true;
            }
            if (on) noCooldown.add(target.getUniqueId()); else noCooldown.remove(target.getUniqueId());
            sender.sendMessage(Component.text("No-cooldown " + (on ? "enabled" : "disabled") + " for " + target.getName() + ".", NamedTextColor.GREEN));
            return true;
        }
        if (sub.equals("recipes")) { sendRecipes(sender); return true; }
        if (sub.equals("reload")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            reloadConfig();
            sender.sendMessage(Component.text("ElementGems configuration reloaded.", NamedTextColor.GREEN));
            return true;
        }
        sender.sendMessage(Component.text("Unknown command. Use /gems for the command guide.", NamedTextColor.RED));
        return true;
    }

    private void sendCommandGuide(CommandSender sender) {
        sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("✦  ELEMENTGEMS 4.0  /  COMMAND INDEX", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        sender.sendMessage(Component.text("PLAYER ACCESS  •  AVAILABLE TO EVERYONE", NamedTextColor.AQUA, TextDecoration.BOLD));
        commandLine(sender, "✦", "/gems menu", "Open the elemental archive.", NamedTextColor.AQUA);
        commandLine(sender, "◇", "/gems list", "List all 24 relics.", NamedTextColor.AQUA);
        commandLine(sender, "▣", "/gems info <gem>", "Read powers, passive and details.", NamedTextColor.AQUA);
        commandLine(sender, "⌁", "/gems status", "Inspect your offhand relic, tier and condition.", NamedTextColor.AQUA);
        commandLine(sender, "⚒", "/gems recipes", "View crafting recipes available to you.", NamedTextColor.AQUA);
        commandLine(sender, "Ⅰ", "/ability 1", "Cast your first ability.", NamedTextColor.GREEN);
        commandLine(sender, "Ⅱ", "/ability 2", "Cast your unlocked second ability.", NamedTextColor.GREEN);
        commandLine(sender, "✹", "/ultimate", "Cast your Tier III ultimate.", NamedTextColor.LIGHT_PURPLE);
        commandLine(sender, "♧", "/trust <player>", "Make your abilities harmless to this player.", NamedTextColor.GREEN);
        commandLine(sender, "♧", "/trustlist", "Display your trusted players.", NamedTextColor.GREEN);
        commandLine(sender, "♧", "/untrust <player>", "Remove someone from your trust list.", NamedTextColor.GREEN);
        commandLine(sender, "◉", "/toggle ability", "Show or hide ability announcements in chat.", NamedTextColor.GREEN);
        sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("OPERATOR ACCESS  •  PERMISSION REQUIRED", NamedTextColor.GOLD, TextDecoration.BOLD));
        adminCommandLine(sender, "/gem give <gem> [player]", "Create a Tier I relic.");
        adminCommandLine(sender, "/gem allowance <player> <number>", "Set a player's relic carry limit.");
        adminCommandLine(sender, "/gem nocooldown <player> <on|off>", "Toggle ability cooldown bypass.");
        adminCommandLine(sender, "/gem reload", "Reload plugin configuration.");
        sender.sendMessage(Component.text("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━", NamedTextColor.DARK_GRAY));
        sender.sendMessage(Component.text("35s mobility  •  103s major  •  273s ultimate  •  +3 Pristine = -12% CD", NamedTextColor.GRAY));
        sender.sendMessage(Component.text("Hold gem in OFFHAND to cast. Survival storage restricted; Creative allowed.", NamedTextColor.DARK_GRAY));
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
        sender.sendMessage(Component.text("Ⅰ  " + g.one().name() + " — " + g.one().description(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("Ⅱ  " + g.two().name() + " — " + g.two().description(), NamedTextColor.WHITE));
        sender.sendMessage(Component.text("✹  " + g.ultimate().name() + " — " + g.ultimate().description(), NamedTextColor.LIGHT_PURPLE));
    }

    private void sendRecipes(CommandSender sender) {
        sender.sendMessage(Component.text("⚒  ELEMENTGEMS FORGE", NamedTextColor.AQUA, TextDecoration.BOLD));
        recipeLine(sender, "Energy Bottle", "8 Glowstone Dust surrounding a Glass Bottle", NamedTextColor.YELLOW);
        recipeLine(sender, "Repair Kit", "Iron Ingots surrounding an Amethyst Shard", NamedTextColor.YELLOW);
        recipeLine(sender, "Restoration Core", "Echo Shards + Netherite + Totem of Undying", NamedTextColor.LIGHT_PURPLE);
        recipeLine(sender, "Trader Token", "Emeralds + Paper + Lectern + Bell", NamedTextColor.GREEN);
        if (isAdmin(sender)) {
            recipeLine(sender, "Ability Upgrader", "Diamonds + Amethyst Shards + Ender Eye", NamedTextColor.GOLD);
        } else {
            sender.sendMessage(Component.text("🔒  Ability Upgrader recipe — hidden from non-operators.", NamedTextColor.DARK_GRAY));
        }
        sender.sendMessage(Component.text("Hold a utility item in your main hand and your gem in your offhand, then right-click.", NamedTextColor.GRAY));
    }

    private void recipeLine(CommandSender sender, String name, String recipe, NamedTextColor color) {
        sender.sendMessage(Component.text("✦ " + name + "  ", color).append(Component.text("— " + recipe, NamedTextColor.GRAY)));
    }

    // ---- GUI Menus -------------------------------------------------------------------------

    private void openGemMenu(Player p) {
        MenuHolder holder = new MenuHolder("catalog", null);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text("✦  RELIC ARCHIVE  /  24 ELEMENTS  ✦", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        holder.bind(inv);
        fillFrame(inv, Material.BLACK_STAINED_GLASS_PANE);
        fillInnerAccent(inv, Material.GRAY_STAINED_GLASS_PANE);

        for (int i = 0; i < GEMS.size(); i++) {
            Gem g = GEMS.get(i);
            ItemStack icon = makeGem(g, 1, 0, "codex-" + g.id());
            ItemMeta meta = icon.getItemMeta();
            List<Component> lore = new ArrayList<>(meta.lore() == null ? List.of() : meta.lore());
            lore.add(Component.empty());
            lore.add(Component.text("CLICK TO INSPECT ELEMENT DOSSIER", TextColor.color(g.rgb()), TextDecoration.BOLD));
            meta.lore(lore);
            icon.setItemMeta(meta);
            inv.setItem(CODEX_SLOTS[i], icon);
        }

        inv.setItem(4, named(Material.NETHER_STAR, Component.text("THE ELEMENTAL CODEX", NamedTextColor.AQUA, TextDecoration.BOLD),
            List.of(Component.text("24 elements • 24 passives • 72 abilities", NamedTextColor.GRAY),
                    Component.text("Active gem power comes from your offhand slot.", NamedTextColor.DARK_GRAY))));
        inv.setItem(49, named(Material.BOOK, Component.text("COMMAND INDEX  /  /gems", NamedTextColor.YELLOW, TextDecoration.BOLD),
            List.of(Component.text("Use /gems for full command and progression details.", NamedTextColor.GRAY))));
        p.openInventory(inv);
    }

    private void openGemDetails(Player p, Gem g) {
        MenuHolder holder = new MenuHolder("detail", g.id());
        Inventory inv = Bukkit.createInventory(holder, 45, Component.text("✦  " + g.name().toUpperCase(Locale.ROOT) + "  /  RELIC DOSSIER", TextColor.color(g.rgb()), TextDecoration.BOLD));
        holder.bind(inv);
        fillFrame(inv, Material.PURPLE_STAINED_GLASS_PANE);
        fillInnerAccent(inv, Material.BLACK_STAINED_GLASS_PANE);

        inv.setItem(4, named(Material.NETHER_STAR, Component.text("ELEMENT PROFILE  /  " + g.name().toUpperCase(Locale.ROOT), TextColor.color(g.rgb()), TextDecoration.BOLD),
            List.of(Component.text("Relic of the " + g.name() + " element", NamedTextColor.GRAY),
                    Component.text("Inspect passives, abilities, and cooldown tiers", NamedTextColor.DARK_GRAY))));
        inv.setItem(13, makeGem(g, 1, 0, "profile-" + g.id()));

        GemState held = stateOf(p.getInventory().getItemInOffHand());
        int tier = held != null && held.id().equals(g.id()) ? held.tier() : 0;

        inv.setItem(20, abilityIcon(Material.PRISMARINE_SHARD, "Ⅰ", g.one(), NamedTextColor.AQUA, "TIER I  /  ALWAYS AVAILABLE", g.rgb()));
        inv.setItem(22, abilityIcon(Material.AMETHYST_SHARD, "Ⅱ", g.two(), tier >= 2 ? NamedTextColor.GREEN : NamedTextColor.LIGHT_PURPLE,
            tier >= 2 ? "UNLOCKED  /  TIER II" : "LOCKED  /  USE AN UPGRADER", g.rgb()));
        inv.setItem(24, abilityIcon(Material.NETHER_STAR, "✹", g.ultimate(), tier >= 3 ? NamedTextColor.GREEN : NamedTextColor.GOLD,
            tier >= 3 ? "AWAKENED  /  TIER III" : "LOCKED  /  SECOND UPGRADER", g.rgb()));

        inv.setItem(31, named(Material.FLOWERING_AZALEA, Component.text("PASSIVE  /  " + g.passiveName(), TextColor.color(g.rgb()), TextDecoration.BOLD),
            List.of(Component.text(g.passiveDescription(), NamedTextColor.GRAY),
                    Component.text("Active while this gem is equipped in your offhand.", NamedTextColor.DARK_GRAY))));
        inv.setItem(40, named(Material.ARROW, Component.text("←  BACK TO CODEX", NamedTextColor.YELLOW, TextDecoration.BOLD),
            List.of(Component.text("Return to all 24 elements.", NamedTextColor.GRAY))));
        inv.setItem(36, named(Material.ENCHANTED_BOOK, Component.text("CASTING", NamedTextColor.AQUA, TextDecoration.BOLD),
            List.of(Component.text("Keep this gem in your offhand.", NamedTextColor.GRAY),
                    Component.text("/ability 1  •  /ability 2  •  /ultimate", NamedTextColor.DARK_GRAY))));
        inv.setItem(44, named(Material.CLOCK, Component.text("COOLDOWN RHYTHM", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD),
            List.of(Component.text("35s dash  •  103s major  •  273s ultimate", NamedTextColor.GRAY),
                    Component.text("+3 Pristine trims cooldowns by up to 12%.", NamedTextColor.DARK_GRAY))));
        p.openInventory(inv);
    }

    private ItemStack abilityIcon(Material material, String symbol, Ability ability, NamedTextColor statusColor, String unlock, int rgb) {
        String castMode = CHARGED_ABILITIES.contains(ability.name()) ? "CHARGED RELEASE" : "INSTANT / ACTIVE";
        int pristineTrimmed = (int) Math.ceil(ability.cooldown() * 0.88);
        return named(material, Component.text(symbol + "  " + ability.name(), TextColor.color(rgb), TextDecoration.BOLD),
            List.of(
                Component.text(unlock, statusColor),
                Component.empty(),
                Component.text(ability.description(), NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Cooldown: " + ability.cooldown() + "s base  •  " + pristineTrimmed + "s at +3 Pristine", NamedTextColor.DARK_GRAY),
                Component.text("Cast Type: " + castMode, NamedTextColor.DARK_GRAY)
            ));
    }

    private void fillFrame(Inventory inv, Material pane) {
        ItemStack border = named(pane, Component.text(" ", NamedTextColor.BLACK), List.of());
        int rows = inv.getSize() / 9;
        for (int i = 0; i < inv.getSize(); i++) {
            int row = i / 9, col = i % 9;
            if (row == 0 || row == rows - 1 || col == 0 || col == 8) inv.setItem(i, border.clone());
        }
    }

    private void fillInnerAccent(Inventory inv, Material pane) {
        ItemStack accent = named(pane, Component.text(" ", NamedTextColor.BLACK), List.of());
        int rows = inv.getSize() / 9;
        for (int i = 0; i < inv.getSize(); i++) {
            int row = i / 9, col = i % 9;
            if (row > 0 && row < rows - 1 && col > 0 && col < 8 && inv.getItem(i) == null) {
                inv.setItem(i, accent.clone());
            }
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

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p)) return;
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder() instanceof MenuHolder holder)) return;
        event.setCancelled(true);
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= top.getSize()) return;
        if ("catalog".equals(holder.page())) {
            for (int i = 0; i < CODEX_SLOTS.length && i < GEMS.size(); i++) {
                if (CODEX_SLOTS[i] == slot) {
                    openGemDetails(p, GEMS.get(i));
                    return;
                }
            }
        } else if ("detail".equals(holder.page()) && slot == 40) {
            openGemMenu(p);
        }
    }

    @EventHandler
    public void onMenuDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof MenuHolder) event.setCancelled(true);
    }

    // ---- Recipes, Items & Utility Application ----------------------------------------------

    private void registerRecipes() {
        registerShaped("upgrader", makeUtility(Utility.UPGRADER),
            new String[]{"DAD", "AEA", "DAD"},
            Map.of('D', Material.DIAMOND, 'A', Material.AMETHYST_SHARD, 'E', Material.ENDER_EYE));
        registerShaped("energy_bottle", makeUtility(Utility.ENERGY),
            new String[]{"GGG", "GBG", "GGG"},
            Map.of('G', Material.GLOWSTONE_DUST, 'B', Material.GLASS_BOTTLE));
        registerShaped("repair_kit", makeUtility(Utility.REPAIR),
            new String[]{"III", "IAI", "III"},
            Map.of('I', Material.IRON_INGOT, 'A', Material.AMETHYST_SHARD));
        registerShaped("restoration_core", makeUtility(Utility.RESTORATION),
            new String[]{"ENE", "NTN", "ENE"},
            Map.of('E', Material.ECHO_SHARD, 'N', Material.NETHERITE_INGOT, 'T', Material.TOTEM_OF_UNDYING));
        registerShaped("trader_token", makeUtility(Utility.TRADER),
            new String[]{"EEE", "PLP", "EBE"},
            Map.of('E', Material.EMERALD, 'P', Material.PAPER, 'L', Material.LECTERN, 'B', Material.BELL));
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
        meta.setItemModel(new NamespacedKey("elementgems", model));
        meta.displayName(Component.text(g.symbol() + "  " + g.name() + " Bliss Gem  /  Tier " + roman(tier),
            TextColor.color(g.rgb()), TextDecoration.BOLD).decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("AN ELEMENTAL RELIC", NamedTextColor.DARK_GRAY, TextDecoration.BOLD));
        lore.add(Component.text(g.passiveName() + "  •  " + g.passiveDescription(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("PRISTINE  " + formatPristine(pristine) + "  /  " + conditionName(pristine), pristineColor(pristine)));
        lore.add(Component.text("TIER  " + roman(tier) + " / III", NamedTextColor.WHITE));
        lore.add(Component.empty());
        lore.add(Component.text("Ⅰ  " + g.one().name(), TextColor.color(g.rgb()), TextDecoration.BOLD));
        lore.add(Component.text(g.one().description(), NamedTextColor.GRAY));
        lore.add(Component.text("Cooldown  " + g.one().cooldown() + "s", NamedTextColor.DARK_GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("Ⅱ  " + g.two().name() + (tier >= 2 ? "" : "  /  LOCKED"),
            tier >= 2 ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.DARK_GRAY, TextDecoration.BOLD));
        lore.add(Component.text(tier >= 2 ? g.two().description() : "Use an Upgrader to unlock this ability.", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("✹  " + g.ultimate().name() + (tier >= 3 ? "" : "  /  LOCKED"),
            tier >= 3 ? NamedTextColor.GOLD : NamedTextColor.DARK_GRAY, TextDecoration.BOLD));
        lore.add(Component.text(tier >= 3 ? g.ultimate().description() : "A second Upgrader awakens your ultimate.", NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("HOLD IN OFFHAND TO CHANNEL THIS GEM", NamedTextColor.AQUA, TextDecoration.BOLD));
        lore.add(Component.text("/ability 1  •  /ability 2  •  /ultimate", NamedTextColor.GRAY));
        if (pristine == -3) {
            lore.add(Component.text("BROKEN — RESTORE TO PRISTINE 0", NamedTextColor.RED, TextDecoration.BOLD));
        }
        meta.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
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
        meta.displayName(Component.text(utilityName(utility), utilityColor(utility), TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));
        List<Component> rawLore = switch (utility) {
            case UPGRADER -> List.of(
                Component.text("Right-click in main hand while your gem is in offhand.", NamedTextColor.GRAY),
                Component.text("Tier I → II → III.", NamedTextColor.LIGHT_PURPLE));
            case ENERGY -> List.of(Component.text("Adds +1 Pristine at 0 or higher. Maximum +3.", NamedTextColor.GRAY));
            case TRADER -> List.of(Component.text("Right-click to summon an Elemental Trader.", NamedTextColor.GRAY));
            case REPAIR -> List.of(Component.text("Adds +1 Pristine at -1 or -2. Cannot repair -3.", NamedTextColor.GRAY));
            case RESTORATION -> List.of(Component.text("Restores a fully broken gem from -3 to 0.", NamedTextColor.GRAY));
        };
        meta.lore(rawLore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
        item.setItemMeta(meta);
        return item;
    }

    private String utilityName(Utility u) {
        return switch (u) {
            case UPGRADER -> "✦ Ability Upgrader";
            case ENERGY -> "✧ Energy Bottle";
            case TRADER -> "♙ Elemental Trader Token";
            case REPAIR -> "⚒ Gem Repair Kit";
            case RESTORATION -> "✹ Gem Restoration Core";
        };
    }

    private NamedTextColor utilityColor(Utility u) {
        return switch (u) {
            case UPGRADER -> NamedTextColor.LIGHT_PURPLE;
            case ENERGY -> NamedTextColor.AQUA;
            case TRADER -> NamedTextColor.GREEN;
            case REPAIR -> NamedTextColor.YELLOW;
            case RESTORATION -> NamedTextColor.GOLD;
        };
    }

    private boolean isAdmin(CommandSender sender) { return sender.hasPermission("elementgems.admin") || sender.isOp(); }

    private void noPermission(CommandSender sender) {
        sender.sendMessage(Component.text("You do not have permission to use that command.", NamedTextColor.RED));
    }

    private void give(Player p, ItemStack item) {
        Map<Integer, ItemStack> overflow = p.getInventory().addItem(item);
        overflow.values().forEach(left -> p.getWorld().dropItemNaturally(p.getLocation(), left));
    }

    private Gem findGem(String id) {
        if (id == null) return null;
        return GEMS.stream()
            .filter(g -> g.id().equalsIgnoreCase(id) || g.name().equalsIgnoreCase(id))
            .findFirst().orElse(null);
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
        return new GemState(id,
            clamp(pdc.getOrDefault(tierKey, PersistentDataType.INTEGER, 1), 1, 3),
            clamp(pdc.getOrDefault(pristineKey, PersistentDataType.INTEGER, 0), -3, 3),
            token);
    }

    private GemState activeGem(Player p) { return stateOf(p.getInventory().getItemInOffHand()); }

    private void writeState(ItemStack item, GemState state) {
        if (!isGem(item)) return;
        Gem g = findGem(state.id());
        if (g == null) return;
        ItemMeta meta = item.getItemMeta();
        PersistentDataContainer pdc = meta.getPersistentDataContainer();
        pdc.set(gemIdKey, PersistentDataType.STRING, state.id());
        pdc.set(tierKey, PersistentDataType.INTEGER, state.tier());
        pdc.set(pristineKey, PersistentDataType.INTEGER, state.pristine());
        pdc.set(tokenKey, PersistentDataType.STRING, state.token());
        applyGemMeta(meta, g, state.tier(), state.pristine());
        item.setItemMeta(meta);
    }

    private Utility parseUtility(ItemStack item) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return null;
        String raw = item.getItemMeta().getPersistentDataContainer().get(utilityKey, PersistentDataType.STRING);
        if (raw == null) return null;
        try { return Utility.valueOf(raw.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException ex) { return null; }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player p = event.getPlayer();
        ItemStack main = p.getInventory().getItemInMainHand();
        Utility utility = parseUtility(main);
        if (utility == null) return;
        event.setCancelled(true);

        if (utility == Utility.TRADER) {
            spawnTrader(p);
            consumeMainHand(p);
            return;
        }

        ItemStack offhand = p.getInventory().getItemInOffHand();
        GemState state = activeGem(p);
        if (state == null) {
            p.sendMessage(Component.text("Place a Bliss Gem in your offhand first.", NamedTextColor.RED));
            return;
        }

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
        GemState updated = new GemState(state.id(), state.tier() + 1, state.pristine(), state.token());
        writeState(item, updated);
        Gem g = findGem(state.id());
        p.sendMessage(Component.text(g.symbol() + " " + g.name() + " advanced to Tier " + roman(updated.tier()) + ".", TextColor.color(g.rgb()), TextDecoration.BOLD));
        play(p, updated.tier() == 3 ? "minecraft:ui.toast.challenge_complete" : "minecraft:block.amethyst_block.chime",
            1f, updated.tier() == 3 ? 0.82f : 1.35f);
        if (updated.tier() == 3) announceAwakening(p, g);
        return true;
    }

    private boolean applyEnergy(Player p, ItemStack item, GemState state) {
        if (state.pristine() < 0) { p.sendMessage(Component.text("Energy Bottles work only at Pristine 0 or higher. Use a Repair Kit first.", NamedTextColor.RED)); return false; }
        if (state.pristine() >= 3) { p.sendMessage(Component.text("Your gem is already at +3 Pristine.", NamedTextColor.YELLOW)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), state.pristine() + 1, state.token()));
        p.sendMessage(Component.text("✧ Pristine increased to +" + (state.pristine() + 1) + ".", NamedTextColor.AQUA));
        play(p, "minecraft:block.brewing_stand.brew", 0.8f, 1.35f);
        return true;
    }

    private boolean applyRepair(Player p, ItemStack item, GemState state) {
        if (state.pristine() == -3) { p.sendMessage(Component.text("A Repair Kit cannot repair a fully broken gem. Use a Restoration Core.", NamedTextColor.RED)); return false; }
        if (state.pristine() >= 0) { p.sendMessage(Component.text("Repair Kits only work at Pristine -1 or -2.", NamedTextColor.YELLOW)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), state.pristine() + 1, state.token()));
        p.sendMessage(Component.text("⚒ Pristine restored to " + formatPristine(state.pristine() + 1) + ".", NamedTextColor.GREEN));
        play(p, "minecraft:block.anvil.use", 0.8f, 1.4f);
        return true;
    }

    private boolean applyRestoration(Player p, ItemStack item, GemState state) {
        if (state.pristine() != -3) { p.sendMessage(Component.text("Restoration Cores are only for fully broken gems at -3.", NamedTextColor.YELLOW)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), 0, state.token()));
        p.sendMessage(Component.text("✹ " + findGem(state.id()).name() + " has been restored to Pristine 0.", NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
        play(p, "minecraft:block.beacon.activate", 1f, 0.9f);
        return true;
    }

    private void consumeMainHand(Player p) {
        if (p.getGameMode() == GameMode.CREATIVE) return;
        ItemStack held = p.getInventory().getItemInMainHand();
        if (held.getAmount() <= 1) p.getInventory().setItemInMainHand(null);
        else held.setAmount(held.getAmount() - 1);
    }

    private void announceAwakening(Player p, Gem g) {
        Component announcement = Component.text("✦  " + p.getName() + " HAS AWAKENED  ✦",
            TextColor.color(g.rgb()), TextDecoration.BOLD);
        Bukkit.broadcast(announcement);
        Title title = Title.title(
            Component.text("✦ " + p.getName() + " HAS AWAKENED ✦", TextColor.color(g.rgb()), TextDecoration.BOLD),
            Component.text(g.symbol() + "  " + g.name().toUpperCase(Locale.ROOT) + " ULTIMATE UNLOCKED", NamedTextColor.GOLD, TextDecoration.BOLD),
            Title.Times.times(Duration.ofMillis(500), Duration.ofMillis(3750), Duration.ofMillis(1250))
        );
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showTitle(title);
            online.sendActionBar(Component.text("TIER III AWAKENED  /  " + g.name(), NamedTextColor.LIGHT_PURPLE, TextDecoration.BOLD));
            play(online, "minecraft:ui.toast.challenge_complete", 1.0f, 0.78f);
        }
    }

    private void spawnTrader(Player p) {
        Location at = p.getLocation().clone().add(p.getLocation().getDirection().normalize().multiply(2));
        Villager v = p.getWorld().spawn(at, Villager.class, villager -> {
            villager.customName(Component.text("✦ Elemental Trader", NamedTextColor.AQUA, TextDecoration.BOLD));
            villager.setCustomNameVisible(true);
            villager.setProfession(Villager.Profession.CLERIC);
            villager.setVillagerLevel(5);
            villager.setPersistent(true);
        });
        MerchantRecipe energy = new MerchantRecipe(makeUtility(Utility.ENERGY), 9999);
        energy.addIngredient(new ItemStack(Material.EMERALD, 8));
        MerchantRecipe repair = new MerchantRecipe(makeUtility(Utility.REPAIR), 9999);
        repair.addIngredient(new ItemStack(Material.EMERALD, 16));
        MerchantRecipe restore = new MerchantRecipe(makeUtility(Utility.RESTORATION), 9999);
        restore.addIngredient(new ItemStack(Material.EMERALD, 32));
        v.setRecipes(List.of(energy, repair, restore));
        p.openMerchant(v, true);
    }

    // ---- Gem Storage & Carry Limit Guards ------------------------------------------------

    private int countGems(Player p) {
        int total = 0;
        for (ItemStack item : p.getInventory().getStorageContents()) {
            if (isGem(item)) total += item.getAmount();
        }
        if (isGem(p.getInventory().getItemInOffHand())) total += p.getInventory().getItemInOffHand().getAmount();
        return total;
    }

    private int gemLimit(UUID uuid) {
        return Math.max(1, getConfig().getInt("limits." + uuid, getConfig().getInt("default-gem-limit", 1)));
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDrop(PlayerDropItemEvent event) {
        if (isGem(event.getItemDrop().getItemStack())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("Your Bliss Gem is bound and cannot be dropped.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player p) || !isGem(event.getItem().getItemStack())) return;
        if (countGems(p) >= gemLimit(p.getUniqueId())) {
            event.setCancelled(true);
            p.sendActionBar(Component.text("Gem carry limit reached: " + gemLimit(p.getUniqueId()) + ".", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player p) || event.getView().getTopInventory().getHolder() instanceof MenuHolder) return;
        ItemStack current = event.getCurrentItem(), cursor = event.getCursor();
        boolean creativeStorage = p.getGameMode() == GameMode.CREATIVE;
        if (event.getAction().name().startsWith("DROP") && isGem(current)) {
            event.setCancelled(true);
            return;
        }
        Inventory clicked = event.getClickedInventory();
        boolean clickedTop = clicked != null && clicked == event.getView().getTopInventory() && clicked != p.getInventory();
        boolean cursorIntoStorage = !creativeStorage && clickedTop && isGem(cursor);
        boolean swapHotbarIntoStorage = !creativeStorage && clickedTop && event.getHotbarButton() >= 0 && isGem(p.getInventory().getItem(event.getHotbarButton()));
        boolean swapOffhandIntoStorage = !creativeStorage && clickedTop && event.getClick().name().equals("SWAP_OFFHAND") && isGem(p.getInventory().getItemInOffHand());
        boolean movingGemWithinTop = !creativeStorage && clickedTop && isGem(current) && (event.isShiftClick() || event.getAction().name().contains("MOVE"));
        boolean shiftPlayerGemIntoContainer = !creativeStorage && !clickedTop && event.isShiftClick() && isGem(current)
            && event.getView().getTopInventory().getType() != InventoryType.CRAFTING;
        boolean restrictedPlayerSlot = clicked == p.getInventory()
            && (isGem(cursor) || (event.getClick().name().equals("SWAP_OFFHAND") && isGem(p.getInventory().getItemInOffHand()))
                || (event.getHotbarButton() >= 0 && isGem(p.getInventory().getItem(event.getHotbarButton()))))
            && (event.getSlotType() == InventoryType.SlotType.ARMOR
                || event.getSlotType() == InventoryType.SlotType.CRAFTING
                || event.getSlotType() == InventoryType.SlotType.RESULT);
        boolean bundleInteraction = (current != null && current.getType() == Material.BUNDLE || cursor != null && cursor.getType() == Material.BUNDLE)
            && (isGem(current) || isGem(cursor));

        if (cursorIntoStorage || swapHotbarIntoStorage || swapOffhandIntoStorage || movingGemWithinTop
            || shiftPlayerGemIntoContainer || restrictedPlayerSlot || bundleInteraction) {
            if (!(event.isShiftClick() && clickedTop && isGem(current) && !isGem(cursor))) {
                event.setCancelled(true);
                p.sendActionBar(Component.text("Gems can only occupy normal inventory slots or your offhand.", NamedTextColor.RED));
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
            && (event.getView().getSlotType(slot) == InventoryType.SlotType.ARMOR
                || event.getView().getSlotType(slot) == InventoryType.SlotType.CRAFTING
                || event.getView().getSlotType(slot) == InventoryType.SlotType.RESULT));
        if (gemCursor && ((p.getGameMode() != GameMode.CREATIVE && touchesContainer) || touchesRestrictedPlayerSlot)) {
            event.setCancelled(true);
            p.sendActionBar(Component.text("Survival gems stay in your inventory or offhand.", NamedTextColor.RED));
            return;
        }
        if (gemCursor && countGems(p) >= gemLimit(p.getUniqueId())
            && event.getRawSlots().stream().anyMatch(slot -> slot >= topSize)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMoveGemInInventory(InventoryMoveItemEvent event) {
        // Creative container placement and hopper transfers remain supported.
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHopperPickupGem(InventoryPickupItemEvent event) {
        // Intentional no-op.
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraftWithGem(CraftItemEvent event) {
        if (isGem(event.getCurrentItem())) { event.setCancelled(true); return; }
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (isGem(ingredient)) { event.setCancelled(true); break; }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwapGemHands(PlayerSwapHandItemsEvent event) {
        // Swapping main hand and offhand is allowed.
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
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE && isGem(event.getPlayerItem())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("Gems cannot be stored on armor stands.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemFrameGemStorage(PlayerItemFrameChangeEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE
            && event.getAction() != PlayerItemFrameChangeEvent.ItemFrameChangeAction.REMOVE
            && isGem(event.getItemStack())) {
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

    // ---- Temporary Terrain Protection ----------------------------------------------------

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTemporaryWaterFlow(BlockFromToEvent event) {
        if (temporaryBlocks.containsKey(event.getBlock().getLocation()) || temporaryBlocks.containsKey(event.getToBlock().getLocation())) {
            event.setCancelled(true);
        }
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
        if (temporaryBlocks.containsKey(event.getBlock().getLocation())) {
            event.setCancelled(true);
            event.getPlayer().sendActionBar(Component.text("That terrain is temporarily altered by a gem ability.", NamedTextColor.RED));
        }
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

    // ---- Session, Death & Respawn --------------------------------------------------------

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player joining = event.getPlayer();
        for (UUID id : concealedUntil.keySet()) {
            Player hidden = Bukkit.getPlayer(id);
            if (hidden != null && hidden != joining && concealedUntil.getOrDefault(id, 0L) > System.currentTimeMillis()) {
                joining.hidePlayer(this, hidden);
            }
        }
        updateNameStyle(joining);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        removeOverheadDisplay(id);
        history.remove(id);
        phaseUntil.remove(id);
        guardUntil.remove(id);
        soulTethers.remove(id);
        soulTetherUntil.remove(id);
        bloodFrenzyUntil.remove(id);
        bloodPriceReady.remove(id);
        afterimageReady.remove(id);
        prismDeflectReady.remove(id);
        empoweredHits.remove(id);
        noCooldown.remove(id);
        concealedUntil.remove(id);
        cancelCharge(id, false);
        abilityChatEnabled.remove(id);
        globalAbilityReady.remove(id);
        movementLockUntil.remove(id);
        passiveCooldowns.keySet().removeIf(key -> key.startsWith(id + ":"));
        cooldownUntil.keySet().removeIf(key -> key.startsWith(id + ":"));
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer(), killer = victim.getKiller();
        removeOverheadDisplay(victim.getUniqueId());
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
        ItemStack offhand = victim.getInventory().getItemInOffHand();
        GemState state = stateOf(offhand);
        if (state == null) return;

        int tier = state.tier();
        boolean lostTier = false;
        if (tier == 3) { tier = 2; lostTier = true; }
        else if (tier == 2) { tier = 1; lostTier = true; }

        int pristine = Math.max(-3, state.pristine() - 1);
        GemState updated = new GemState(state.id(), tier, pristine, state.token());
        writeState(offhand, updated);

        if (lostTier) event.getDrops().add(makeUtility(Utility.UPGRADER));
        if (!event.getKeepInventory()) {
            ItemStack returnItem = offhand.clone();
            event.getDrops().removeIf(drop -> sameToken(drop, state.token()));
            pendingGemReturns.put(victim.getUniqueId(), returnItem);
            victim.getInventory().setItemInOffHand(null);
        }

        Bukkit.broadcast(Component.text("⚔ " + victim.getName() + " was defeated by " + killer.getName() + ".", NamedTextColor.RED));
        victim.sendMessage(Component.text("Pristine: " + formatPristine(pristine) + "  /  " + conditionName(pristine), pristineColor(pristine)));
        if (lostTier) victim.sendMessage(Component.text("You dropped an Upgrader and lost one ability tier.", NamedTextColor.GOLD));
        if (pristine == -3) {
            victim.sendMessage(Component.text("Your gem is BROKEN. Abilities are disabled until a Restoration Core returns it to 0.", NamedTextColor.RED, TextDecoration.BOLD));
        }
    }

    @EventHandler
    public void onRespawn(PlayerRespawnEvent event) {
        ItemStack item = pendingGemReturns.remove(event.getPlayer().getUniqueId());
        if (item == null) return;
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTask(this, () -> {
            if (p.getInventory().getItemInOffHand().getType().isAir()) {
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

    // ---- Tick Loop, HUD & Overhead Ultimate Indicator --------------------------------------

    private void tickPlayers() {
        ticks += 2;
        long now = System.currentTimeMillis();
        tickConcealment();
        movementLockUntil.entrySet().removeIf(entry -> entry.getValue() <= now);
        passiveCooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);

        boolean overheadEnabled = getConfig().getBoolean("overhead-ultimate.enabled", true);
        double heightOffset = getConfig().getDouble("overhead-ultimate.height-offset", 2.38);

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (ticks % 20 == 0) updateNameStyle(p);
            if (p.isDead()) {
                removeOverheadDisplay(p.getUniqueId());
                continue;
            }

            GemState state = activeGem(p);
            if (state == null) {
                removeOverheadDisplay(p.getUniqueId());
                p.sendActionBar(Component.empty());
                continue;
            }

            Gem g = findGem(state.id());
            if (g == null) continue;

            boolean concealed = concealedUntil.getOrDefault(p.getUniqueId(), 0L) > now;
            if (!concealed && ticks % 10 == 0) spawnAmbientAura(p, g, state);
            if (!concealed && ticks % 10 == 0
                && p.getVelocity().getX() * p.getVelocity().getX() + p.getVelocity().getZ() * p.getVelocity().getZ() > 0.02) {
                particle(p.getLocation().clone().subtract(0, 0.82, 0), "DUST", 1, 0.02, 0.02, 0.02, 0, g.rgb(), 0.85f);
            }

            boolean ultReady = overheadEnabled && !concealed && isUltimateReady(p, state, now);
            if (ultReady) {
                updateOverheadDisplay(p, g, heightOffset);
            } else {
                removeOverheadDisplay(p.getUniqueId());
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

    private boolean isUltimateReady(Player p, GemState state, long now) {
        if (state.tier() < 3 || state.pristine() <= -3) return false;
        if (noCooldown.contains(p.getUniqueId())) return true;
        String key = p.getUniqueId() + ":" + state.token() + ":3";
        return cooldownUntil.getOrDefault(key, 0L) <= now;
    }

    private void updateOverheadDisplay(Player player, Gem gem, double heightOffset) {
        Location targetLoc = player.getLocation().add(0, heightOffset, 0);
        UUID existingId = overheadDisplays.get(player.getUniqueId());
        TextDisplay display = null;

        if (existingId != null) {
            Entity entity = Bukkit.getEntity(existingId);
            if (entity instanceof TextDisplay td && td.isValid() && td.getWorld().equals(targetLoc.getWorld())) {
                display = td;
            } else {
                removeOverheadDisplay(player.getUniqueId());
            }
        }

        if (display == null) {
            display = targetLoc.getWorld().spawn(targetLoc, TextDisplay.class, td -> {
                td.setBillboard(Display.Billboard.CENTER);
                td.setSeeThrough(false);
                td.setShadowed(true);
                td.setBackgroundColor(Color.fromARGB(110, 12, 12, 18));
                td.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new AxisAngle4f(0f, 0f, 0f, 1f),
                    new Vector3f(0.82f, 0.82f, 0.82f),
                    new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            });
            overheadDisplays.put(player.getUniqueId(), display.getUniqueId());
        }

        Component badge = Component.text(gem.symbol() + " ", TextColor.color(gem.rgb()), TextDecoration.BOLD)
            .append(Component.text(gem.name().toUpperCase(Locale.ROOT) + " ULT READY", NamedTextColor.GOLD, TextDecoration.BOLD));
        display.text(badge);
        display.teleport(targetLoc);

        if (ticks % 20 == 0) {
            double pulse = Math.sin(ticks * 0.08) * 0.05;
            particle(targetLoc.clone().add(0, 0.14 + pulse, 0), "END_ROD", 1, 0.2, 0.02, 0.2, 0.005, gem.rgb(), 0.9f);
        }
    }

    private void removeOverheadDisplay(UUID playerId) {
        UUID id = overheadDisplays.remove(playerId);
        if (id != null) {
            Entity entity = Bukkit.getEntity(id);
            if (entity != null && entity.isValid()) entity.remove();
        }
    }

    private void spawnAmbientAura(Player p, Gem g, GemState state) {
        Location base = p.getLocation();
        double phase = ticks * 0.045;
        for (int i = 0; i < 2; i++) {
            double a = phase + i * Math.PI;
            Location at = base.clone().add(Math.cos(a) * 0.68, 0.35 + i * 0.68, Math.sin(a) * 0.68);
            particle(at, i == 0 ? g.auraPrimary() : g.auraSecondary(), 1, 0.015, 0.02, 0.015, 0.005, g.rgb(), 0.9f);
        }
        if (ticks % 20 == 0) {
            for (int i = 0; i < 6; i++) {
                double a = phase * 0.7 + i * Math.PI / 3;
                Location foot = base.clone().add(Math.cos(a) * 0.72, 0.06, Math.sin(a) * 0.72);
                particle(foot, "DUST", 1, 0, 0, 0, 0, auraColor(g, i), 0.8f);
            }
        }
        if (state.tier() >= 3 && state.pristine() > -3 && ticks % 20 == 0) {
            Location center = base.clone().add(0, 2.12, 0);
            for (int i = 0; i < 8; i++) {
                double a = phase + i * Math.PI / 4;
                Location point = center.clone().add(Math.cos(a) * 0.38, Math.sin(a) * 0.08, Math.sin(a) * 0.38);
                particle(point, "DUST", 1, 0, 0, 0, 0, i % 3 == 0 ? 0xFFF2B0 : g.rgb(), 1.0f);
            }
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
        Component hud = Component.text(g.symbol() + " " + g.name() + "   ", TextColor.color(g.rgb()), TextDecoration.BOLD)
            .append(statusPart("Ⅰ " + g.one().name() + "  " + one, one))
            .append(Component.text("   │   ", NamedTextColor.DARK_GRAY))
            .append(statusPart("Ⅱ " + g.two().name() + "  " + two, two))
            .append(Component.text("   │   ", NamedTextColor.DARK_GRAY))
            .append(statusPart("✹ " + g.ultimate().name() + "  " + ult, ult));
        p.sendActionBar(hud);
    }

    private Component statusPart(String value, String status) {
        NamedTextColor c = status.equals("READY") ? NamedTextColor.GREEN
            : status.equals("BROKEN") ? NamedTextColor.RED
            : status.equals("LOCKED") ? NamedTextColor.DARK_GRAY : NamedTextColor.YELLOW;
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

    // ---- Passives ------------------------------------------------------------------------

    private void applyPassive(Player p, Gem g) {
        Location feet = p.getLocation();
        Material ground = feet.clone().subtract(0, 1, 0).getBlock().getType();
        switch (g.id()) {
            case "tide" -> {
                if (p.isInWater() || p.isSwimming()) {
                    effect(p, PotionEffectType.DOLPHINS_GRACE, 50, 0);
                    effect(p, PotionEffectType.WATER_BREATHING, 50, 0);
                } else if (passiveReady(p, "tide-current", 12000L)) {
                    if (p.getWorld().getBlockAt(feet).getType() == Material.BUBBLE_COLUMN) {
                        effect(p, PotionEffectType.CONDUIT_POWER, 60, 0);
                    }
                }
            }
            case "gale" -> {
                if (p.getVelocity().getY() < -0.45 && p.getFallDistance() > 3.0f
                    && passiveReady(p, "gale-updraft", 9000L)) {
                    effect(p, PotionEffectType.SLOW_FALLING, 55, 0);
                }
            }
            case "pyre" -> {
                effect(p, PotionEffectType.FIRE_RESISTANCE, 50, 0);
                if (p.getFireTicks() > 0) p.setFireTicks(Math.max(0, p.getFireTicks() - 12));
            }
            case "wraith" -> {
                if (p.getLocation().getBlock().getLightLevel() <= 4 && p.isSneaking()
                    && passiveReady(p, "wraith-shade", 18000L)) {
                    effect(p, PotionEffectType.NIGHT_VISION, 60, 0);
                }
            }
            case "flora" -> {
                boolean fertile = ground == Material.GRASS_BLOCK || ground == Material.MOSS_BLOCK
                    || ground == Material.ROOTED_DIRT || ground == Material.MUD
                    || ground.name().endsWith("_LEAVES") || ground.name().contains("FLOWER");
                if (fertile && p.getHealth() < p.getMaxHealth() && passiveReady(p, "flora-renewal", 8000L)) {
                    heal(p, 2.0);
                    particle(feet.clone().subtract(0, 0.3, 0), "HAPPY_VILLAGER", 4, 0.25, 0.08, 0.25, 0.01, g.rgb(), 1f);
                }
            }
            case "mire" -> {
                if (ground == Material.MUD || ground == Material.SOUL_SAND || ground == Material.POWDER_SNOW) {
                    effect(p, PotionEffectType.SPEED, 50, 0);
                }
            }
            case "magma" -> {
                if (p.getLocation().getBlock().getType() == Material.LAVA
                    || p.getLocation().getBlock().getType() == Material.MAGMA_BLOCK) {
                    effect(p, PotionEffectType.FIRE_RESISTANCE, 55, 0);
                    p.setFireTicks(0);
                }
            }
            case "cinder" -> {
                p.removePotionEffect(PotionEffectType.BLINDNESS);
                p.removePotionEffect(PotionEffectType.DARKNESS);
            }
            case "glacier" -> {
                p.removePotionEffect(PotionEffectType.SLOWNESS);
                if (p.getLocation().getBlock().getType() == Material.POWDER_SNOW) {
                    effect(p, PotionEffectType.SPEED, 50, 0);
                }
            }
            case "phantom" -> {
                p.removePotionEffect(PotionEffectType.NAUSEA);
                p.removePotionEffect(PotionEffectType.DARKNESS);
            }
            case "volt" -> {
                if (p.getWorld().hasStorm() && p.isSprinting()) {
                    effect(p, PotionEffectType.SPEED, 50, 0);
                }
            }
            case "eclipse" -> {
                long time = p.getWorld().getTime();
                if (((time >= 13000 && time <= 23000) || feet.getBlock().getLightLevel() <= 4)
                    && passiveReady(p, "eclipse-precision", 10000L)) {
                    effect(p, PotionEffectType.STRENGTH, 50, 0);
                }
            }
            case "echo" -> {
                if (passiveReady(p, "echo-sonar", 8000L)) {
                    Player nearest = Bukkit.getOnlinePlayers().stream()
                        .filter(other -> other != p && other.getWorld() == p.getWorld()
                            && other.getGameMode() != GameMode.SPECTATOR
                            && !isTrusted(p, other))
                        .min(Comparator.comparingDouble(other -> other.getLocation().distanceSquared(feet)))
                        .orElse(null);
                    if (nearest != null && nearest.getLocation().distanceSquared(feet) <= 18 * 18) {
                        double distance = Math.sqrt(nearest.getLocation().distanceSquared(feet));
                        p.sendActionBar(Component.text("≋ SONAR CONTACT  /  " + nearest.getName() + "  •  " + Math.round(distance) + "m",
                            TextColor.color(g.rgb()), TextDecoration.BOLD));
                        p.playSound(p.getLocation(), "minecraft:block.note_block.bell", SoundCategory.PLAYERS, 0.35f, 0.65f);
                    }
                }
            }
            case "decay" -> p.removePotionEffect(PotionEffectType.WITHER);
            default -> { }
        }
    }

    // ---- Ability Casting & Choreography --------------------------------------------------

    private void cast(Player p, int slot) {
        ItemStack offhand = p.getInventory().getItemInOffHand();
        GemState state = stateOf(offhand);
        if (state == null) {
            p.sendActionBar(Component.text("Hold a Bliss Gem in your OFFHAND to use its powers.", NamedTextColor.RED));
            return;
        }
        Gem g = findGem(state.id());
        if (g == null) return;
        if (state.pristine() == -3) {
            p.sendActionBar(Component.text("✕ GEM BROKEN  /  Restoration Core required", NamedTextColor.RED));
            return;
        }
        if (slot == 2 && state.tier() < 2) {
            p.sendActionBar(Component.text("Ability II is locked. Use an Upgrader.", NamedTextColor.YELLOW));
            return;
        }
        if (slot == 3 && state.tier() < 3) {
            p.sendActionBar(Component.text("Ultimate locked. Use the second Upgrader.", NamedTextColor.LIGHT_PURPLE));
            return;
        }

        Ability ability = slot == 1 ? g.one() : slot == 2 ? g.two() : g.ultimate();
        String key = p.getUniqueId() + ":" + state.token() + ":" + slot;
        long now = System.currentTimeMillis();
        long ready = cooldownUntil.getOrDefault(key, 0L);

        if (!noCooldown.contains(p.getUniqueId()) && ready > now) {
            p.sendActionBar(Component.text("◷  " + ability.name() + "  /  " + ((ready - now + 999) / 1000) + "s", NamedTextColor.YELLOW));
            return;
        }
        if (globalAbilityReady.getOrDefault(p.getUniqueId(), 0L) > now) {
            p.sendActionBar(Component.text("◷  Ability rhythm  /  " + ((globalAbilityReady.get(p.getUniqueId()) - now + 999) / 1000) + "s", NamedTextColor.YELLOW));
            return;
        }

        double pristineBonus = Math.max(0, state.pristine()) * 0.04;
        long cooldown = (long) (ability.cooldown() * 1000L * (1.0 - pristineBonus));
        globalAbilityReady.put(p.getUniqueId(), now + Math.max(0L, getConfig().getLong("combat.global-cooldown-milliseconds", 1200L)));

        p.sendActionBar(Component.text(g.symbol() + "  " + ability.name() + "  ✦  CAST", TextColor.color(g.rgb()), TextDecoration.BOLD));
        if (abilityChatEnabled.contains(p.getUniqueId())) {
            p.sendMessage(Component.text("✦ " + ability.name() + " activated.", TextColor.color(g.rgb())));
        }

        int chargeTicks = chargeTicksFor(g.id(), slot);
        if (chargeTicks > 0) {
            if (!noCooldown.contains(p.getUniqueId())) cooldownUntil.put(key, now + cooldown);
            beginCharge(p, g, state, slot, chargeTicks);
            return;
        }

        if (!noCooldown.contains(p.getUniqueId())) cooldownUntil.put(key, now + cooldown);
        performAbility(p, g.id(), slot, lookTarget(p, 24));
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
        BarColor color = gem.id().equals("magma") || gem.id().equals("volt") ? BarColor.YELLOW
            : gem.id().equals("prism") ? BarColor.PURPLE : BarColor.BLUE;
        BossBar bar = Bukkit.createBossBar("✦ " + ability.name() + "  /  CHARGING", color, BarStyle.SEGMENTED_20);
        bar.addPlayer(p);
        bar.setProgress(0.0);
        chargeBars.put(p.getUniqueId(), bar);
        p.sendActionBar(Component.text("CHARGING  /  " + ability.name(), TextColor.color(gem.rgb()), TextDecoration.BOLD));

        BukkitTask task = new BukkitRunnable() {
            int elapsed = 0;
            @Override
            public void run() {
                GemState heldNow = stateOf(p.getInventory().getItemInOffHand());
                if (!p.isOnline() || p.isDead() || heldNow == null
                    || !state.token().equals(heldNow.token()) || !state.id().equals(heldNow.id())) {
                    cancelCharge(p.getUniqueId(), true);
                    cancel();
                    return;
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
        BukkitTask task = chargeTasks.remove(id);
        if (task != null) task.cancel();
        BossBar bar = chargeBars.remove(id);
        if (bar != null) bar.removeAll();
        if (interrupted) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) p.sendActionBar(Component.text("Charge interrupted — keep the gem in your offhand.", NamedTextColor.RED));
        }
    }

    private void performAbility(Player p, String id, int slot, LivingEntity target) {
        Location center = target == null ? p.getLocation().clone().add(flatDirection(p).multiply(5)) : target.getLocation().clone();
        switch (id) {
            case "tide" -> {
                if (slot == 1) {
                    Vector dir = flatDirection(p);
                    Location start = p.getLocation().clone();
                    dash(p, 1.55, 0.12);
                    animatedBlockWave(p, dir, 8, 3, 2, Material.PRISMARINE, 6.5, PotionEffectType.SLOWNESS, 50, 1, 1.0, 0.25);
                    temporaryTrail(p, start, dir, 5, Material.BLUE_ICE, terrainTicks(5));
                    play(p, "minecraft:entity.dolphin.splash", 1.2f, 1.15f);
                } else if (slot == 2) {
                    animatedRing(center, Material.BLUE_ICE, 12, 4.7, 0.5, 100, 0.12);
                    whirlpool(p, center, 4.8, 8, "BUBBLE", 0x25DFFF, PotionEffectType.SLOWNESS);
                    play(p, "minecraft:block.conduit.activate", 1.2f, 0.7f);
                } else {
                    animatedWaterWave(p, flatDirection(p), 16, 7, 3, 13, 8);
                    animatedRing(center, Material.PRISMARINE, 18, 5.2, 0.35, 75, 0.14);
                    play(p, "minecraft:entity.ender_dragon.flap", 1.2f, 0.6f);
                }
            }
            case "gale" -> {
                if (slot == 1) {
                    p.setVelocity(p.getVelocity().setY(1.45));
                    displayDome(p.getLocation().add(0, 1, 0), Material.WHITE_STAINED_GLASS, 2.2, 3, 12, 32);
                    for (Entity e : p.getNearbyEntities(5, 4, 5)) {
                        if (e instanceof Projectile) e.setVelocity(e.getVelocity().multiply(-0.9));
                    }
                    effect(p, PotionEffectType.SLOW_FALLING, 100, 0);
                    play(p, "minecraft:entity.phantom.flap", 1.2f, 1.5f);
                } else if (slot == 2) {
                    animatedBlockWave(p, flatDirection(p), 14, 1, 3, Material.CALCITE, 9, PotionEffectType.WEAKNESS, 55, 0, 1.25, 0.35);
                    drawArc(p, 8, 1.2, "SWEEP_ATTACK", 0xEAF7FF);
                    play(p, "minecraft:entity.warden.sonic_boom", 1f, 1.2f);
                } else {
                    List<BlockDisplay> cyclone = new ArrayList<>();
                    for (int i = 0; i < 10; i++) {
                        double a = i * Math.PI / 5;
                        BlockDisplay d = displayBlock(center.clone().add(Math.cos(a) * 5, 0.5, Math.sin(a) * 5), Material.WHITE_STAINED_GLASS);
                        if (d != null) cyclone.add(d);
                    }
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (n >= 70) {
                                cyclone.forEach(ElementalGemsPlugin.this::removeDisplay);
                                for (LivingEntity e : nearby(center, 7, p)) {
                                    hit(p, e, 13);
                                    push(p, e, 0.6, 1.1);
                                }
                                cancel();
                                return;
                            }
                            for (int i = 0; i < cyclone.size(); i++) {
                                double a = n * 0.18 + i * Math.PI * 2 / cyclone.size();
                                cyclone.get(i).teleport(center.clone().add(Math.cos(a) * (5 - n * 0.045), n * 0.035, Math.sin(a) * (5 - n * 0.045)));
                            }
                            for (LivingEntity e : nearby(center, 7, p)) pull(p, e, 0.36, 0.25);
                            n += 2;
                        }
                    }.runTaskTimer(this, 0L, 2L);
                    play(p, "minecraft:entity.warden.sonic_boom", 1.1f, 1.45f);
                }
            }
            case "terra" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.COBBLESTONE, 16, 0.75, 1.8, 8, null, 0, 0);
                    play(p, "minecraft:block.stone.break", 1f, 0.7f);
                } else if (slot == 2) {
                    temporaryWall(p, p.getLocation(), flatDirection(p), 5, 3, Material.COBBLESTONE, terrainTicks(9));
                    for (LivingEntity e : nearby(p.getLocation().clone().add(flatDirection(p).multiply(3)), 3, p)) {
                        hit(p, e, 6);
                        push(p, e, 1.1, 0.45);
                    }
                    play(p, "minecraft:block.deepslate.break", 1.2f, 0.55f);
                } else {
                    Vector dir = flatDirection(p);
                    Location start = p.getLocation().clone();
                    int life = terrainTicks(11);
                    for (int i = 1; i <= 10; i++) {
                        final int n = i;
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            Location line = start.clone().add(dir.clone().multiply(n));
                            for (int side = -2; side <= 2; side++) {
                                Location at = line.clone().add(-dir.getZ() * side, 0, dir.getX() * side);
                                Location floor = at.clone().subtract(0, 1, 0);
                                if (floor.getBlock().getType().isSolid()) setTemporaryBlock(p, floor, Material.DEEPSLATE_BRICKS, life);
                                animatedPylon(p, at, Material.DEEPSLATE, 0, 2);
                            }
                            for (LivingEntity e : nearby(line, 2.2, p)) {
                                hit(p, e, 13);
                                push(p, e, 0.65, 1.2);
                            }
                        }, i * 2L);
                    }
                    play(p, "minecraft:entity.generic.explode", 1.1f, 0.5f);
                }
            }
            case "pyre" -> {
                if (slot == 1) {
                    Vector dir = flatDirection(p);
                    Location start = p.getLocation().clone();
                    dash(p, 1.8, 0.18);
                    temporaryTrail(p, start, dir, 8, Material.NETHERRACK, terrainTicks(12));
                    for (int i = 0; i < 8; i++) {
                        Location at = start.clone().add(dir.clone().multiply(i));
                        BlockDisplay flame = displayBlock(at, Material.FIRE);
                        if (flame != null) removeDisplaysLater(List.of(flame), 70);
                    }
                    for (LivingEntity e : lineTargets(p, dir, 8, 1.6)) {
                        hit(p, e, 7);
                        e.setFireTicks(100);
                    }
                    play(p, "minecraft:item.firecharge.use", 1.1f, 1.15f);
                } else if (slot == 2) {
                    int life = terrainTicks(11);
                    temporaryFloor(p, center, 4, Material.MAGMA_BLOCK, life);
                    temporaryFloor(p, center, 2, Material.NETHERRACK, life);
                    animatedRing(center, Material.MAGMA_BLOCK, 16, 4.7, 0.3, 65, 0.1);
                    for (LivingEntity e : nearby(center, 5, p)) {
                        hit(p, e, 8);
                        e.setFireTicks(100);
                        push(p, e, 0.8, 0.45);
                    }
                    play(p, "minecraft:entity.blaze.shoot", 1.2f, 0.7f);
                } else {
                    int life = terrainTicks(12);
                    temporaryFloor(p, center, 6, Material.MAGMA_BLOCK, life);
                    temporaryFloor(p, center, 3, Material.NETHERRACK, life);
                    displayDome(center, Material.ORANGE_STAINED_GLASS, 6, 4, 18, 70);
                    novaAt(center, 7, 0xFF6A16, 40);
                    for (LivingEntity e : nearby(center, 7.5, p)) {
                        hit(p, e, 15);
                        e.setFireTicks(120);
                        push(p, e, 1.1, 0.8);
                    }
                    play(p, "minecraft:entity.generic.explode", 1.25f, 0.65f);
                }
            }
            case "alloy" -> {
                if (slot == 1) {
                    guardUntil.put(p.getUniqueId(), System.currentTimeMillis() + 6500);
                    animatedRing(p.getLocation(), Material.IRON_BLOCK, 3, 1.35, 1.0, 120, 0.16);
                    effect(p, PotionEffectType.RESISTANCE, 100, 1);
                    play(p, "minecraft:block.anvil.land", 1f, 1.2f);
                } else if (slot == 2) {
                    displayProjectile(p, Material.IRON_BLOCK, 18, 1.05, 1.5, 9, null, 0, 0);
                    play(p, "minecraft:block.anvil.use", 1f, 0.8f);
                } else {
                    for (LivingEntity e : nearby(center, 7, p)) {
                        pull(p, e, 0.95, 0.2);
                        temporaryCage(p, e, Material.IRON_BARS, 85);
                    }
                    animatedRing(center, Material.IRON_BLOCK, 10, 5, 0.8, 100, 0.2);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(center, 7, p)) {
                            hit(p, e, 14);
                            push(p, e, 1.6, 0.8);
                        }
                    }, 70L);
                    play(p, "minecraft:block.anvil.land", 1.3f, 0.5f);
                }
            }
            case "wraith" -> {
                if (slot == 1) {
                    conceal(p, 90);
                    dash(p, 1.2, 0.15);
                    effect(p, PotionEffectType.SPEED, 80, 1);
                    play(p, "minecraft:entity.ghast.scream", 0.7f, 1.6f);
                } else if (slot == 2) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at an enemy to bind a Soul Tether.", NamedTextColor.YELLOW));
                        return;
                    }
                    soulTethers.put(p.getUniqueId(), target.getUniqueId());
                    soulTetherUntil.put(p.getUniqueId(), System.currentTimeMillis() + 5000);
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "SOUL", 0x48D9D0, 18);
                    effect(p, PotionEffectType.SPEED, 100, 1);
                    potion(target, PotionEffectType.SLOWNESS, 100, 1);
                    play(p, "minecraft:entity.allay.ambient_with_item", 1f, 0.7f);
                } else {
                    List<BlockDisplay> pylons = new ArrayList<>();
                    for (int i = 0; i < 3; i++) {
                        double a = i * Math.PI * 2 / 3;
                        Location at = center.clone().add(Math.cos(a) * 4, 0, Math.sin(a) * 4);
                        BlockDisplay d = displayBlock(at, Material.SOUL_SAND);
                        if (d != null) pylons.add(d);
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            for (LivingEntity e : nearby(at, 3, p)) {
                                if (canAffect(p, e)) {
                                    hit(p, e, 12);
                                    heal(p, 1.2);
                                }
                            }
                            particle(at, "SOUL_FIRE_FLAME", 22, 0.4, 0.8, 0.4, 0.02, 0x48D9D0, 1f);
                        }, i * 14L);
                    }
                    removeDisplaysLater(pylons, 100);
                    play(p, "minecraft:entity.evoker.prepare_summon", 1.1f, 0.6f);
                }
            }
            case "flora" -> {
                if (slot == 1) {
                    Location at = target == null ? center : target.getLocation();
                    temporaryFloor(p, at, 2, Material.MOSS_BLOCK, terrainTicks(5));
                    rootSnare(p, at, 2.7, 65, 0xF58BCB);
                    for (LivingEntity e : nearby(at, 2.7, p)) hit(p, e, 6);
                    play(p, "minecraft:block.roots.place", 1.1f, 0.7f);
                } else if (slot == 2) {
                    int life = terrainTicks(8);
                    temporaryWall(p, p.getLocation(), flatDirection(p), 5, 4, Material.OAK_LOG, life);
                    for (int x = -2; x <= 2; x++) {
                        Location at = p.getLocation().clone().add(flatDirection(p).multiply(2)).add(0, 3, x * 0.5);
                        if (at.getBlock().getType().isAir()) setTemporaryBlock(p, at, Material.OAK_LEAVES, life);
                    }
                    for (Player ally : Bukkit.getOnlinePlayers()) {
                        if (ally.getWorld() == p.getWorld() && ally.getLocation().distance(p.getLocation()) < 7
                            && (ally.equals(p) || isTrusted(p, ally))) {
                            heal(ally, 3);
                        }
                    }
                    play(p, "minecraft:block.azalea.break", 1.1f, 0.65f);
                } else {
                    temporaryFloor(p, center, 6, Material.MOSS_BLOCK, terrainTicks(11));
                    for (LivingEntity e : nearby(center, 6, p)) {
                        temporaryCage(p, e, Material.OAK_LEAVES, 85);
                        potion(e, PotionEffectType.SLOWNESS, 100, 5);
                        hit(p, e, 13);
                    }
                    for (Player ally : Bukkit.getOnlinePlayers()) {
                        if (ally.getWorld() == p.getWorld() && ally.getLocation().distance(center) < 6
                            && (ally.equals(p) || isTrusted(p, ally))) {
                            heal(ally, 4);
                        }
                    }
                    flowerBloom(center, 6, 0xF58BCB);
                    play(p, "minecraft:block.beehive.shear", 1f, 0.6f);
                }
            }
            case "rift" -> {
                if (slot == 1) {
                    Location from = p.getLocation().clone();
                    Vector dir = flatDirection(p);
                    Location to = from.clone().add(dir.multiply(10));
                    for (int i = 0; i < 8 && !to.getBlock().isPassable(); i++) to.subtract(dir.clone().multiply(1));
                    displayDome(from, Material.PURPLE_STAINED_GLASS, 1.6, 2, 8, 30);
                    if (safeTeleport(p, to)) displayDome(to, Material.PURPLE_STAINED_GLASS, 1.6, 2, 8, 30);
                    play(p, "minecraft:entity.enderman.teleport", 1f, 0.8f);
                } else if (slot == 2) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at a player or mob to exchange positions.", NamedTextColor.YELLOW));
                        return;
                    }
                    Location a = p.getLocation().clone(), b = target.getLocation().clone();
                    if (safeTeleport(p, b)) {
                        target.teleport(a);
                        displayDome(a, Material.PURPLE_STAINED_GLASS, 1.5, 2, 8, 35);
                        displayDome(b, Material.PURPLE_STAINED_GLASS, 1.5, 2, 8, 35);
                        potion(target, PotionEffectType.SLOWNESS, 70, 1);
                    }
                    play(p, "minecraft:entity.enderman.teleport", 1f, 0.6f);
                } else {
                    gravityDisplay(p, center, 8, 80, 0x9C42E8, Material.OBSIDIAN, 14);
                    play(p, "minecraft:entity.warden.sonic_boom", 1f, 0.6f);
                }
            }
            case "chrono" -> {
                if (slot == 1) {
                    Deque<Snapshot> q = history.get(p.getUniqueId());
                    long now = System.currentTimeMillis();
                    Snapshot snap = q == null ? null : q.stream()
                        .filter(x -> now - x.at() >= 3000 && now - x.at() <= 6500)
                        .findFirst().orElse(null);
                    if (snap != null) {
                        Location old = p.getLocation().clone();
                        safeTeleport(p, snap.location());
                        heal(p, Math.max(0, Math.min(4, snap.health() - p.getHealth())));
                        displayDome(old, Material.YELLOW_STAINED_GLASS, 1.7, 2, 10, 28);
                        displayDome(p.getLocation(), Material.YELLOW_STAINED_GLASS, 1.7, 2, 10, 28);
                    }
                    effect(p, PotionEffectType.SPEED, 55, 1);
                    play(p, "minecraft:block.note_block.chime", 1f, 1.3f);
                } else if (slot == 2) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at an enemy to lock their time.", NamedTextColor.YELLOW));
                        return;
                    }
                    temporaryCage(p, target, Material.YELLOW_STAINED_GLASS, 60);
                    potion(target, PotionEffectType.SLOWNESS, 60, 8);
                    potion(target, PotionEffectType.JUMP_BOOST, 60, 128);
                    potion(target, PotionEffectType.MINING_FATIGUE, 60, 3);
                    play(p, "minecraft:block.amethyst_block.chime", 1f, 0.55f);
                } else {
                    Map<UUID, Location> positions = new HashMap<>();
                    for (LivingEntity e : nearby(center, 8, p)) {
                        positions.put(e.getUniqueId(), e.getLocation().clone());
                        immobilize(e, 90);
                    }
                    displayDome(center, Material.LIGHT_BLUE_STAINED_GLASS, 8, 5, 20, 95);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (var entry : positions.entrySet()) {
                            Entity e = Bukkit.getEntity(entry.getKey());
                            if (e instanceof LivingEntity le && le.isValid() && canAffect(p, le)) {
                                Location back = entry.getValue();
                                if (back.getBlock().isPassable() && back.clone().add(0, 1, 0).getBlock().isPassable()) {
                                    le.teleport(back);
                                }
                                hit(p, le, 12);
                            }
                        }
                    }, 80L);
                    play(p, "minecraft:block.conduit.deactivate", 1.1f, 0.6f);
                }
            }
            case "prism" -> {
                if (slot == 1) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at a target before charging Shard Relay.", NamedTextColor.YELLOW));
                        return;
                    }
                    for (int i = 0; i < 6; i++) {
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            if (!p.isOnline() || !target.isValid()) return;
                            displayProjectileAt(p, target.getLocation().add(0, 1, 0), Material.AMETHYST_BLOCK, 30, 0.85, 4.0);
                        }, i * 3L);
                    }
                    play(p, "minecraft:block.amethyst_block.chime", 1f, 1.6f);
                } else if (slot == 2) {
                    effect(p, PotionEffectType.RESISTANCE, 100, 1);
                    effect(p, PotionEffectType.ABSORPTION, 100, 2);
                    displayDome(p.getLocation().add(0, 1, 0), Material.AMETHYST_BLOCK, 2, 3, 14, 100);
                    for (LivingEntity e : nearby(p.getLocation(), 3, p)) push(p, e, 1.1, 0.35);
                    play(p, "minecraft:block.glass.break", 1.1f, 1.2f);
                } else {
                    for (int i = 0; i < 7; i++) {
                        double a = i * Math.PI * 2 / 7;
                        Location at = center.clone().add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
                        animatedPylon(p, at, Material.AMETHYST_BLOCK, i * 7L, 9);
                    }
                    displayDome(center, Material.PURPLE_STAINED_GLASS, 6, 4, 18, 90);
                    play(p, "minecraft:entity.ender_dragon.growl", 1f, 0.7f);
                }
            }
            case "mire" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.MUD, 14, 0.8, 1.8, 7, PotionEffectType.SLOWNESS, 70, 2);
                    play(p, "minecraft:block.mud.place", 1f, 0.7f);
                } else if (slot == 2) {
                    int life = terrainTicks(9);
                    temporaryFloor(p, center, 4, Material.MUD, life);
                    temporaryFloor(p, center, 2, Material.ROOTED_DIRT, life);
                    for (LivingEntity e : nearby(center, 4.5, p)) {
                        pull(p, e, 0.55, 0.03);
                        potion(e, PotionEffectType.SLOWNESS, 100, 3);
                    }
                    play(p, "minecraft:entity.slime.squish", 1.2f, 0.65f);
                } else {
                    int life = terrainTicks(12);
                    temporaryFloor(p, center, 7, Material.MUD, life);
                    temporaryFloor(p, center, 4, Material.MUD_BRICKS, life);
                    for (LivingEntity e : nearby(center, 7, p)) {
                        potion(e, PotionEffectType.SLOWNESS, 120, 5);
                        pull(p, e, 0.65, 0.04);
                    }
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (n++ >= 5) { cancel(); return; }
                            for (LivingEntity e : nearby(center, 7, p)) {
                                pull(p, e, 0.4, 0.02);
                                if (n == 5) hit(p, e, 13);
                            }
                        }
                    }.runTaskTimer(this, 0L, 10L);
                    play(p, "minecraft:block.bubble_column.upwards_ambient", 1f, 0.55f);
                }
            }
            case "magma" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.MAGMA_BLOCK, 14, 0.75, 1.8, 8, PotionEffectType.WEAKNESS, 50, 0);
                    play(p, "minecraft:block.lava.pop", 1.2f, 0.55f);
                } else if (slot == 2) {
                    int life = terrainTicks(12);
                    temporaryFloor(p, center, 4, Material.MAGMA_BLOCK, life);
                    temporaryFloor(p, center, 2, Material.NETHERRACK, life);
                    animatedRing(center, Material.MAGMA_BLOCK, 14, 4, 0.35, 100, 0.15);
                    for (LivingEntity e : nearby(center, 4.8, p)) {
                        hit(p, e, 11);
                        e.setFireTicks(100);
                        push(p, e, 0.9, 0.5);
                    }
                    play(p, "minecraft:entity.blaze.shoot", 1.1f, 0.55f);
                } else {
                    int life = terrainTicks(12);
                    temporaryFloor(p, center, 6, Material.MAGMA_BLOCK, life);
                    temporaryFloor(p, center, 3, Material.BASALT, life);
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        Location at = center.clone().add(Math.cos(a) * 4, 0, Math.sin(a) * 4);
                        animatedPylon(p, at, Material.MAGMA_BLOCK, i * 5L, 8);
                    }
                    displayDome(center, Material.ORANGE_STAINED_GLASS, 6, 4, 16, 100);
                    for (LivingEntity e : nearby(center, 6, p)) {
                        hit(p, e, 14);
                        e.setFireTicks(120);
                        push(p, e, 0.9, 1.0);
                    }
                    play(p, "minecraft:entity.generic.explode", 1.2f, 0.5f);
                }
            }
            case "cinder" -> {
                if (slot == 1) {
                    animatedBlockWave(p, flatDirection(p), 12, 3, 2, Material.BLACKSTONE, 7, PotionEffectType.BLINDNESS, 50, 0, 0.9, 0.2);
                    play(p, "minecraft:block.campfire.crackle", 1f, 0.55f);
                } else if (slot == 2) {
                    conceal(p, 90);
                    dash(p, 1.25, 0.12);
                    effect(p, PotionEffectType.SPEED, 90, 1);
                    play(p, "minecraft:entity.illusioner.mirror_move", 0.9f, 0.6f);
                } else {
                    animatedBlockWave(p, flatDirection(p), 16, 7, 3, Material.BASALT, 13, PotionEffectType.WEAKNESS, 100, 0, 1.5, 0.4);
                    ashStorm(p, center, 7, 5);
                    for (LivingEntity e : nearby(center, 7, p)) {
                        e.setFireTicks(100);
                        potion(e, PotionEffectType.BLINDNESS, 80, 0);
                    }
                    play(p, "minecraft:entity.blaze.ambient", 1.2f, 0.6f);
                }
            }
            case "haze" -> {
                if (slot == 1) {
                    temporaryWall(p, p.getLocation(), flatDirection(p), 7, 3, Material.LIGHT_GRAY_STAINED_GLASS, terrainTicks(5));
                    conceal(p, 80);
                    play(p, "minecraft:block.fire.ambient", 1f, 0.7f);
                } else if (slot == 2) {
                    displayDome(center, Material.GRAY_STAINED_GLASS, 4, 3, 12, 70);
                    Location escape = p.getLocation().clone().add(flatDirection(p).multiply(-4));
                    safeTeleport(p, escape);
                    for (LivingEntity e : nearby(center, 4, p)) potion(e, PotionEffectType.NAUSEA, 65, 0);
                    play(p, "minecraft:entity.phantom.ambient", 1f, 0.75f);
                } else {
                    int life = terrainTicks(9);
                    for (int i = 0; i < 8; i++) {
                        Vector d = new Vector(Math.cos(i * Math.PI / 4), 0, Math.sin(i * Math.PI / 4));
                        temporaryWall(p, center, d, 5, 3, Material.GRAY_STAINED_GLASS, life);
                    }
                    displayDome(center, Material.LIGHT_GRAY_STAINED_GLASS, 7, 4, 16, 190);
                    for (LivingEntity e : nearby(center, 7, p)) {
                        potion(e, PotionEffectType.SLOWNESS, 140, 3);
                        potion(e, PotionEffectType.NAUSEA, 100, 0);
                    }
                    conceal(p, 120);
                    play(p, "minecraft:entity.illusioner.mirror_move", 1f, 0.55f);
                }
            }
            case "glacier" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.PACKED_ICE, 16, 0.95, 1.5, 7, PotionEffectType.SLOWNESS, 70, 6);
                    play(p, "minecraft:block.glass.hit", 1f, 0.7f);
                } else if (slot == 2) {
                    temporaryCage(p, p, Material.PACKED_ICE, 90);
                    displayDome(p.getLocation().add(0, 1, 0), Material.PACKED_ICE, 1.8, 2, 12, 90);
                    effect(p, PotionEffectType.RESISTANCE, 90, 3);
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (!p.isOnline() || n++ >= 4) { cancel(); return; }
                            heal(p, 1.5);
                            particle(p.getLocation().add(0, 1, 0), "SNOWFLAKE", 8, 0.25, 0.35, 0.25, 0.01, 0xBDEEFF, 1f);
                        }
                    }.runTaskTimer(this, 0L, 18L);
                    play(p, "minecraft:block.glass.break", 1f, 0.8f);
                } else {
                    for (LivingEntity e : nearby(center, 7, p)) {
                        temporaryCage(p, e, Material.PACKED_ICE, 80);
                        immobilize(e, 85);
                    }
                    displayDome(center, Material.PACKED_ICE, 6, 4, 18, 90);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(center, 7, p)) {
                            hit(p, e, 14);
                            push(p, e, 1.2, 0.6);
                        }
                    }, 75L);
                    play(p, "minecraft:block.glass.break", 1.2f, 0.5f);
                }
            }
            case "crimson" -> {
                if (slot == 1) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at an enemy to attach Sanguine Thread.", NamedTextColor.YELLOW));
                        return;
                    }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "DAMAGE_INDICATOR", 0xB51235, 20);
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (n++ >= 5 || !target.isValid()) { cancel(); return; }
                            hit(p, target, 2.2);
                            heal(p, 0.65);
                        }
                    }.runTaskTimer(this, 0L, 10L);
                    play(p, "minecraft:entity.player.hurt", 1f, 0.6f);
                } else if (slot == 2) {
                    empoweredHits.add(p.getUniqueId());
                    bloodFrenzyUntil.put(p.getUniqueId(), System.currentTimeMillis() + 5000);
                    effect(p, PotionEffectType.REGENERATION, 100, 1);
                    effect(p, PotionEffectType.SPEED, 100, 1);
                    play(p, "minecraft:entity.wither.shoot", 1f, 0.7f);
                } else {
                    displayDome(p.getLocation().add(0, 1, 0), Material.RED_STAINED_GLASS, 7, 4, 20, 100);
                    bloodFrenzyUntil.put(p.getUniqueId(), System.currentTimeMillis() + 9000);
                    effect(p, PotionEffectType.STRENGTH, 160, 1);
                    effect(p, PotionEffectType.REGENERATION, 160, 1);
                    for (LivingEntity e : nearby(p.getLocation(), 7, p)) {
                        hit(p, e, 12);
                        heal(p, 1.5);
                        potion(e, PotionEffectType.WITHER, 90, 0);
                    }
                    play(p, "minecraft:entity.wither.ambient", 1.2f, 0.65f);
                }
            }
            case "vapor" -> {
                if (slot == 1) {
                    conceal(p, 65);
                    dash(p, 1.65, 0.15);
                    displayDome(p.getLocation(), Material.LIGHT_BLUE_STAINED_GLASS, 1.5, 2, 10, 45);
                    play(p, "minecraft:entity.breeze.idle_air", 1f, 1.4f);
                } else if (slot == 2) {
                    displayDome(p.getLocation().add(0, 1, 0), Material.LIGHT_BLUE_STAINED_GLASS, 2.2, 3, 14, 110);
                    effect(p, PotionEffectType.RESISTANCE, 100, 1);
                    heal(p, 3);
                    p.setFireTicks(0);
                    play(p, "minecraft:block.campfire.crackle", 0.8f, 1.5f);
                } else {
                    displayDome(center, Material.WHITE_STAINED_GLASS, 7, 4, 20, 130);
                    for (LivingEntity e : nearby(center, 7, p)) {
                        potion(e, PotionEffectType.SLOWNESS, 110, 3);
                        potion(e, PotionEffectType.NAUSEA, 90, 0);
                    }
                    effect(p, PotionEffectType.SPEED, 140, 2);
                    conceal(p, 100);
                    play(p, "minecraft:entity.phantom.flap", 1.1f, 0.6f);
                }
            }
            case "toxin" -> {
                if (slot == 1) {
                    displayProjectile(p, Material.SLIME_BLOCK, 15, 0.85, 1.8, 7, PotionEffectType.POISON, 90, 1);
                    if (target != null) corrodeArmor(target);
                    play(p, "minecraft:entity.slime.squish", 1f, 0.65f);
                } else if (slot == 2) {
                    int life = terrainTicks(9);
                    temporaryFloor(p, center, 4, Material.LIME_TERRACOTTA, life);
                    temporaryFloor(p, center, 2, Material.MOSS_BLOCK, life);
                    for (LivingEntity e : nearby(center, 4.5, p)) {
                        potion(e, PotionEffectType.POISON, 100, 1);
                        potion(e, PotionEffectType.WEAKNESS, 80, 0);
                        hit(p, e, 6);
                    }
                    displayDome(center, Material.LIME_STAINED_GLASS, 4, 3, 14, 90);
                    play(p, "minecraft:entity.warden.attack_impact", 1f, 0.7f);
                } else {
                    displayDome(center, Material.LIME_STAINED_GLASS, 7, 4, 18, 100);
                    for (LivingEntity e : nearby(center, 7, p)) {
                        potion(e, PotionEffectType.POISON, 150, 2);
                        potion(e, PotionEffectType.WEAKNESS, 110, 1);
                        hit(p, e, 14);
                    }
                    play(p, "minecraft:entity.wither.spawn", 1f, 0.55f);
                }
            }
            case "phantom" -> {
                if (slot == 1) {
                    displayDome(p.getLocation().add(0, 1, 0), Material.PURPLE_STAINED_GLASS, 4, 2, 18, 38);
                    for (LivingEntity e : nearby(p.getLocation(), 4, p)) {
                        hit(p, e, 5.5);
                        push(p, e, 1.1, 0.65);
                        potion(e, PotionEffectType.NAUSEA, 55, 0);
                    }
                    play(p, "minecraft:entity.warden.sonic_boom", 0.8f, 0.9f);
                } else if (slot == 2) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at a target to open a Nightmare Cage.", NamedTextColor.YELLOW));
                        return;
                    }
                    temporaryCage(p, target, Material.PURPLE_STAINED_GLASS, 90);
                    displayDome(target.getLocation().add(0, 1, 0), Material.PURPLE_STAINED_GLASS, 1.6, 2, 10, 90);
                    potion(target, PotionEffectType.DARKNESS, 85, 0);
                    potion(target, PotionEffectType.SLOWNESS, 85, 8);
                    hit(p, target, 8);
                    play(p, "minecraft:entity.illusioner.cast_spell", 1f, 0.55f);
                } else {
                    for (LivingEntity e : nearby(center, 8, p)) {
                        temporaryCage(p, e, Material.PURPLE_STAINED_GLASS, 90);
                        potion(e, PotionEffectType.DARKNESS, 90, 0);
                        potion(e, PotionEffectType.SLOWNESS, 90, 6);
                    }
                    displayDome(center, Material.MAGENTA_STAINED_GLASS, 7, 4, 18, 95);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(center, 8, p)) {
                            hit(p, e, 14);
                            push(p, e, 1.1, 0.5);
                        }
                    }, 80L);
                    play(p, "minecraft:entity.ghast.scream", 1f, 0.55f);
                }
            }
            case "volt" -> {
                if (slot == 1) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at a target to start Arc Lock.", NamedTextColor.YELLOW));
                        return;
                    }
                    List<LivingEntity> chain = new ArrayList<>();
                    chain.add(target);
                    LivingEntity last = target;
                    for (int i = 0; i < 2; i++) {
                        Location from = last.getLocation();
                        LivingEntity next = nearby(from, 5, p).stream()
                            .filter(e -> !chain.contains(e))
                            .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(from)))
                            .orElse(null);
                        if (next != null) { chain.add(next); last = next; }
                    }
                    Location from = p.getEyeLocation();
                    for (LivingEntity e : chain) {
                        drawBeam(from, e.getEyeLocation(), "ELECTRIC_SPARK", 0xFFF05A, 14);
                        p.getWorld().strikeLightningEffect(e.getLocation());
                        hit(p, e, 8);
                        potion(e, PotionEffectType.SLOWNESS, 55, 2);
                        from = e.getEyeLocation();
                    }
                    play(p, "minecraft:entity.lightning_bolt.impact", 1f, 1.4f);
                } else if (slot == 2) {
                    Location from = p.getEyeLocation().clone();
                    Vector dir = from.getDirection().normalize();
                    Location end = from.clone().add(dir.multiply(18));
                    drawBeam(from, end, "ELECTRIC_SPARK", 0xFFF05A, 48);
                    for (LivingEntity e : lineTargets(p, dir, 18, 1.2)) {
                        hit(p, e, 12);
                        potion(e, PotionEffectType.SLOWNESS, 70, 2);
                        push(p, e, 0.5, 0.25);
                    }
                    play(p, "minecraft:entity.lightning_bolt.thunder", 1.2f, 0.9f);
                } else {
                    for (int i = 0; i < 7; i++) {
                        double a = i * Math.PI * 2 / 7;
                        Location at = center.clone().add(Math.cos(a) * 5, 0, Math.sin(a) * 5);
                        animatedPylon(p, at, Material.YELLOW_STAINED_GLASS, i * 5L, 9);
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            p.getWorld().strikeLightningEffect(at);
                            for (LivingEntity e : nearby(at, 2.5, p)) {
                                hit(p, e, 12);
                                push(p, e, 0.9, 0.6);
                            }
                        }, i * 5L + 12);
                    }
                    displayDome(center, Material.YELLOW_STAINED_GLASS, 6, 3, 16, 110);
                    play(p, "minecraft:entity.ender_dragon.flap", 1.1f, 0.8f);
                }
            }
            case "orbit" -> {
                if (slot == 1) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at an enemy to lock Orbital Slam.", NamedTextColor.YELLOW));
                        return;
                    }
                    if (!canAffect(p, target)) return;
                    target.setVelocity(new Vector(0, 1.4, 0));
                    animatedRing(target.getLocation(), Material.OBSIDIAN, 8, 1.4, 0.4, 45, 0.25);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (target.isValid()) {
                            target.setVelocity(new Vector(0, -1.8, 0));
                            hit(p, target, 13);
                        }
                    }, 25L);
                    play(p, "minecraft:block.beacon.power_select", 1f, 0.6f);
                } else if (slot == 2) {
                    animatedRing(p.getLocation(), Material.OBSIDIAN, 5, 1.7, 1.0, 120, 0.16);
                    for (LivingEntity e : nearby(p.getLocation(), 7, p)) pull(p, e, 0.85, 0.25);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(p.getLocation(), 7, p)) {
                            push(p, e, 1.9, 0.6);
                            hit(p, e, 7);
                        }
                    }, 65L);
                    play(p, "minecraft:entity.generic.explode", 0.9f, 1.4f);
                } else {
                    gravityDisplay(p, center, 9, 90, 0x7134B8, Material.BLACK_CONCRETE, 15);
                    play(p, "minecraft:block.end_portal.spawn", 1f, 0.55f);
                }
            }
            case "eclipse" -> {
                if (slot == 1) {
                    conceal(p, 90);
                    dash(p, 1.45, 0.15);
                    effect(p, PotionEffectType.SPEED, 100, 2);
                    play(p, "minecraft:entity.enderman.stare", 0.9f, 0.65f);
                } else if (slot == 2) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at an enemy for Nightglass Prison.", NamedTextColor.YELLOW));
                        return;
                    }
                    temporaryCage(p, target, Material.BLACK_STAINED_GLASS, 95);
                    potion(target, PotionEffectType.DARKNESS, 90, 0);
                    potion(target, PotionEffectType.SLOWNESS, 90, 6);
                    hit(p, target, 8);
                    play(p, "minecraft:entity.wither.ambient", 0.8f, 0.55f);
                } else {
                    List<LivingEntity> victims = nearby(p, 11).stream()
                        .sorted(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())))
                        .limit(4).toList();
                    displayDome(center, Material.BLACK_STAINED_GLASS, 7, 4, 18, 100);
                    for (int i = 0; i < victims.size(); i++) {
                        LivingEntity e = victims.get(i);
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            if (!e.isValid() || !canAffect(p, e)) return;
                            Location behind = e.getLocation().clone().subtract(e.getLocation().getDirection().multiply(1.2));
                            safeTeleport(p, behind);
                            hit(p, e, 14);
                            potion(e, PotionEffectType.DARKNESS, 65, 0);
                        }, i * 8L);
                    }
                    play(p, "minecraft:entity.ender_dragon.growl", 1f, 0.6f);
                }
            }
            case "echo" -> {
                if (slot == 1) {
                    animatedBlockWave(p, flatDirection(p), 15, 3, 2, Material.QUARTZ_BLOCK, 9, PotionEffectType.WEAKNESS, 65, 0, 1.0, 0.25);
                    play(p, "minecraft:entity.warden.sonic_boom", 0.9f, 1.1f);
                } else if (slot == 2) {
                    animatedRing(p.getLocation(), Material.SEA_LANTERN, 18, 6, 1.0, 50, 0.06);
                    for (LivingEntity e : nearby(p.getLocation(), 6, p)) {
                        hit(p, e, 7);
                        push(p, e, 1.8, 0.55);
                        potion(e, PotionEffectType.WEAKNESS, 65, 0);
                    }
                    for (Entity e : p.getNearbyEntities(7, 5, 7)) {
                        if (e instanceof Projectile) e.setVelocity(e.getVelocity().multiply(-1.25));
                    }
                    play(p, "minecraft:block.bell.use", 1.2f, 0.55f);
                } else {
                    for (int i = 0; i < 4; i++) {
                        final int n = i;
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            double radius = 2.5 + n * 1.7;
                            animatedRing(p.getLocation(), Material.QUARTZ_BLOCK, 22 + n * 5, radius, 0.4, 22, 0.05);
                            for (LivingEntity e : nearby(p.getLocation(), radius + 0.8, p)) {
                                double dist = e.getLocation().distance(p.getLocation());
                                if (Math.abs(dist - radius) < 1.25) {
                                    hit(p, e, n == 3 ? 14 : 2.5);
                                    push(p, e, 0.7, 0.35);
                                }
                            }
                        }, i * 10L);
                    }
                    play(p, "minecraft:entity.warden.sonic_boom", 1.1f, 0.65f);
                }
            }
            case "decay" -> {
                if (slot == 1) {
                    temporaryFloor(p, p.getLocation(), 3, Material.MYCELIUM, terrainTicks(7));
                    for (LivingEntity e : nearby(p.getLocation(), 4.5, p)) {
                        potion(e, PotionEffectType.WITHER, 90, 0);
                        potion(e, PotionEffectType.SLOWNESS, 65, 1);
                        hit(p, e, 6);
                    }
                    displayDome(p.getLocation(), Material.MYCELIUM, 3.5, 2, 14, 90);
                    play(p, "minecraft:block.spore_blossom.big", 1f, 0.65f);
                } else if (slot == 2) {
                    if (target == null) {
                        p.sendMessage(Component.text("Aim at an enemy to attach Parasite Harvest.", NamedTextColor.YELLOW));
                        return;
                    }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "ASH", 0x59405D, 16);
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (n++ >= 5 || !target.isValid()) { cancel(); return; }
                            hit(p, target, 2.5);
                            heal(p, 0.8);
                        }
                    }.runTaskTimer(this, 0L, 12L);
                    potion(target, PotionEffectType.WITHER, 110, 0);
                    play(p, "minecraft:entity.wither.ambient", 1f, 1.1f);
                } else {
                    temporaryFloor(p, center, 6, Material.MYCELIUM, terrainTicks(11));
                    for (LivingEntity e : nearby(center, 6, p)) {
                        temporaryCage(p, e, Material.MOSS_BLOCK, 100);
                        potion(e, PotionEffectType.WITHER, 150, 1);
                        potion(e, PotionEffectType.WEAKNESS, 100, 1);
                        hit(p, e, 14);
                    }
                    displayDome(center, Material.MOSS_BLOCK, 6, 3, 18, 110);
                    flowerBloom(center, 6, 0x59405D);
                    play(p, "minecraft:block.sculk.spread", 1f, 0.55f);
                }
            }
            default -> { }
        }
    }

    // ---- Targeting, Damage Mitigation & Helpers ------------------------------------------

    private int terrainTicks(int defaultSeconds) {
        int configured = getConfig().getInt("terrain-effects.duration-seconds", defaultSeconds);
        return Math.max(20, Math.max(defaultSeconds, configured) * 20);
    }

    private LivingEntity lookTarget(Player p, double range) {
        Vector dir = p.getEyeLocation().getDirection().normalize();
        return p.getNearbyEntities(range, range, range).stream()
            .filter(e -> e instanceof LivingEntity && e != p)
            .map(e -> (LivingEntity) e)
            .filter(e -> e.getWorld() == p.getWorld() && e.isValid() && canAffect(p, e))
            .filter(e -> {
                Vector to = e.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector());
                double d = to.length();
                return d > 0.1 && d <= range && dir.dot(to.normalize()) > 0.94;
            })
            .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())))
            .orElse(null);
    }

    private List<LivingEntity> nearby(Player p, double radius) {
        return p.getNearbyEntities(radius, radius, radius).stream()
            .filter(e -> e instanceof LivingEntity && e != p)
            .map(e -> (LivingEntity) e)
            .filter(e -> e.isValid() && canAffect(p, e))
            .toList();
    }

    private List<LivingEntity> nearby(Location center, double radius, Player exclude) {
        return center.getWorld().getNearbyEntities(center, radius, radius, radius).stream()
            .filter(e -> e instanceof LivingEntity && e != exclude)
            .map(e -> (LivingEntity) e)
            .filter(Entity::isValid)
            .filter(e -> exclude == null || canAffect(exclude, e))
            .toList();
    }

    private boolean canAffect(Player caster, LivingEntity target) {
        if (target == null || !target.isValid() || target == caster) return false;
        if (target instanceof Player other) {
            if (other.getGameMode() == GameMode.CREATIVE || other.getGameMode() == GameMode.SPECTATOR) return false;
            if (isTrusted(caster, other)) return false;
        }
        return true;
    }

    private void hit(Player p, LivingEntity target, double budget) {
        if (!canAffect(p, target)) return;
        double minimumNormal = Math.max(1.0, getConfig().getDouble("combat.min-normal-hit-health", 4.0));
        double maximumSingle = Math.max(minimumNormal, getConfig().getDouble("combat.max-single-hit-health", 10.0));
        double desired = Math.max(budget >= 4.5 ? minimumNormal : 0.65, Math.min(maximumSingle, budget * 0.75));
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
                    if (enchant.getKey().getKey().getKey().equals("protection")) {
                        protection += Math.max(0, enchant.getValue());
                    }
                }
            }
        }
        final double a = armor, t = toughness, prot = Math.min(20.0, protection);
        double low = 0.01, high = Math.max(1.0, desired);
        while (mitigatedDamage(high, a, t, prot) < desired && high < 120) high *= 2;
        for (int i = 0; i < 28; i++) {
            double mid = (low + high) / 2;
            if (mitigatedDamage(mid, a, t, prot) < desired) low = mid;
            else high = mid;
        }
        return high;
    }

    private double armorPiece(String material, int slot) {
        if (material.startsWith("NETHERITE_") || material.startsWith("DIAMOND_")) {
            return switch (slot) { case 0, 3 -> 3; case 1 -> 8; default -> 6; };
        }
        if (material.startsWith("IRON_") || material.startsWith("CHAINMAIL_")) {
            return switch (slot) {
                case 0 -> 2;
                case 1 -> material.startsWith("IRON_") ? 6 : 5;
                case 2 -> material.startsWith("IRON_") ? 5 : 4;
                default -> material.startsWith("IRON_") ? 2 : 1;
            };
        }
        if (material.startsWith("GOLDEN_")) return switch (slot) { case 0 -> 2; case 1 -> 5; case 2 -> 3; default -> 1; };
        if (material.startsWith("LEATHER_")) return switch (slot) { case 0, 3 -> 1; case 1 -> 3; default -> 2; };
        return 0;
    }

    private double mitigatedDamage(double raw, double armor, double toughness, double protection) {
        double reduction = Math.min(20.0, Math.max(armor / 5.0, armor - raw / (2.0 + toughness / 4.0))) / 25.0;
        return raw * (1.0 - reduction) * (1.0 - protection / 25.0);
    }

    private void potion(LivingEntity e, PotionEffectType type, int duration, int amp) {
        if (e != null && e.isValid()) e.addPotionEffect(new PotionEffect(type, duration, amp, true, true, true));
    }

    private void effect(Player p, PotionEffectType type, int duration, int amp) {
        p.addPotionEffect(new PotionEffect(type, duration, amp, true, false, true));
    }

    private void heal(Player p, double amount) {
        p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + amount));
    }

    private void push(Player p, LivingEntity e, double strength, double lift) {
        if (!canAffect(p, e)) return;
        Vector v = e.getLocation().toVector().subtract(p.getLocation().toVector());
        if (v.lengthSquared() < 0.001) v = p.getLocation().getDirection();
        e.setVelocity(v.normalize().multiply(strength).setY(lift));
    }

    private void pull(Player p, LivingEntity e, double strength, double lift) {
        if (!canAffect(p, e)) return;
        Vector v = p.getLocation().toVector().subtract(e.getLocation().toVector());
        if (v.lengthSquared() > 0.001) e.setVelocity(v.normalize().multiply(strength).setY(lift));
    }

    private void pullTo(Player owner, Location center, LivingEntity target, double strength, double lift) {
        if (center == null || center.getWorld() == null || target == null || !target.isValid()
            || target.getWorld() != center.getWorld() || !canAffect(owner, target)) return;
        Vector velocity = center.clone().add(0, 0.55, 0).toVector().subtract(target.getLocation().toVector());
        if (velocity.lengthSquared() > 0.001) target.setVelocity(velocity.normalize().multiply(strength).setY(lift));
    }

    private void dash(Player p, double strength, double lift) {
        Vector v = p.getLocation().getDirection().normalize().multiply(strength);
        v.setY(Math.max(lift, v.getY() * 0.35));
        p.setVelocity(v);
    }

    private boolean safeTeleport(Player p, Location to) {
        Location feet = to.clone();
        feet.setYaw(p.getLocation().getYaw());
        feet.setPitch(p.getLocation().getPitch());
        if (!feet.getBlock().isPassable() || !feet.clone().add(0, 1, 0).getBlock().isPassable()) return false;
        return p.teleport(feet);
    }

    private boolean trustCommand(CommandSender sender, String[] args, boolean list) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (list) {
            List<String> names = getConfig().getStringList("trusted." + p.getUniqueId());
            if (names.isEmpty()) { p.sendMessage(Component.text("Your trust list is empty.", NamedTextColor.GRAY)); return true; }
            p.sendMessage(Component.text("♧ TRUSTED PLAYERS", NamedTextColor.GREEN, TextDecoration.BOLD));
            for (String id : names) {
                try {
                    String name = Bukkit.getOfflinePlayer(UUID.fromString(id)).getName();
                    p.sendMessage(Component.text("• " + (name == null ? id : name), NamedTextColor.GRAY));
                } catch (IllegalArgumentException ignored) { }
            }
            return true;
        }
        if (args.length != 1) { p.sendMessage(Component.text("Usage: /trust <player>", NamedTextColor.YELLOW)); return true; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            p.sendMessage(Component.text("Player not found. They must have joined this server before.", NamedTextColor.RED));
            return true;
        }
        if (target.getUniqueId().equals(p.getUniqueId())) {
            p.sendMessage(Component.text("You cannot trust yourself.", NamedTextColor.RED));
            return true;
        }
        List<String> ids = new ArrayList<>(getConfig().getStringList("trusted." + p.getUniqueId()));
        if (ids.contains(target.getUniqueId().toString())) {
            p.sendMessage(Component.text(target.getName() + " is already trusted.", NamedTextColor.YELLOW));
            return true;
        }
        ids.add(target.getUniqueId().toString());
        getConfig().set("trusted." + p.getUniqueId(), ids);
        saveConfig();
        p.sendMessage(Component.text("♧ " + target.getName() + " is now protected from your gem abilities.", NamedTextColor.GREEN));
        return true;
    }

    private boolean untrustCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (args.length != 1) { p.sendMessage(Component.text("Usage: /untrust <player>", NamedTextColor.YELLOW)); return true; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            p.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
            return true;
        }
        List<String> ids = new ArrayList<>(getConfig().getStringList("trusted." + p.getUniqueId()));
        if (!ids.remove(target.getUniqueId().toString())) {
            p.sendMessage(Component.text(target.getName() + " is not on your trust list.", NamedTextColor.YELLOW));
            return true;
        }
        getConfig().set("trusted." + p.getUniqueId(), ids);
        saveConfig();
        p.sendMessage(Component.text("Removed " + target.getName() + " from your trust list.", NamedTextColor.GREEN));
        return true;
    }

    private boolean toggleCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (args.length != 1 || !args[0].equalsIgnoreCase("ability")) {
            p.sendMessage(Component.text("Usage: /toggle ability", NamedTextColor.YELLOW));
            return true;
        }
        if (abilityChatEnabled.remove(p.getUniqueId())) {
            p.sendMessage(Component.text("Ability chat notices are now OFF.", NamedTextColor.GRAY));
        } else {
            abilityChatEnabled.add(p.getUniqueId());
            p.sendMessage(Component.text("Ability chat notices are now ON.", NamedTextColor.GREEN));
        }
        return true;
    }

    private boolean isTrusted(Player owner, Player target) {
        if (owner == null || target == null) return false;
        return getConfig().getStringList("trusted." + owner.getUniqueId()).contains(target.getUniqueId().toString());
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
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(p)) viewer.hidePlayer(this, p);
        }
        Bukkit.getScheduler().runTaskLater(this, () -> revealIfExpired(p), ticksHidden + 2L);
    }

    private void revealIfExpired(Player p) {
        long until = concealedUntil.getOrDefault(p.getUniqueId(), 0L);
        if (until > System.currentTimeMillis()) return;
        concealedUntil.remove(p.getUniqueId());
        for (Player viewer : Bukkit.getOnlinePlayers()) {
            if (!viewer.equals(p)) viewer.showPlayer(this, p);
        }
    }

    private void tickConcealment() {
        long now = System.currentTimeMillis();
        for (UUID id : new ArrayList<>(concealedUntil.keySet())) {
            if (concealedUntil.getOrDefault(id, 0L) <= now) {
                Player p = Bukkit.getPlayer(id);
                if (p != null) revealIfExpired(p);
                else concealedUntil.remove(id);
            }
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
                for (String name : KNOWN_PROTECTION_PLUGINS) {
                    Plugin protection = Bukkit.getPluginManager().getPlugin(name);
                    if (protection != null && protection.isEnabled()) return false;
                }
            }
            return true;
        } catch (ReflectiveOperationException | LinkageError ex) {
            getLogger().warning("Protection check failed; temporary terrain edits are skipped at " + at.getWorld().getName() + ".");
            return false;
        }
    }

    private boolean setTemporaryBlock(Player owner, Location location, Material material, int durationTicks) {
        if (location == null || location.getWorld() == null || !terrainProtectionAllows(owner, location, material)) return false;
        Location key = new Location(location.getWorld(), location.getBlockX(), location.getBlockY(), location.getBlockZ());
        Block block = key.getBlock();
        if (UNBREAKABLE_BLOCKS.contains(block.getType().name())) return false;
        if (block.getType() == material || block.getState() instanceof TileState
            || block.getState() instanceof Container || block.getType().isInteractable()) return false;
        if (!block.getType().isAir() && !block.getType().isSolid()) return false;

        TemporaryBlock existing = temporaryBlocks.get(key);
        BlockState original = existing == null ? block.getState() : existing.original();
        temporaryBlocks.put(key, new TemporaryBlock(original, material));
        block.setType(material, false);
        BlockData placedData = block.getBlockData();
        if (placedData instanceof org.bukkit.block.data.type.Leaves leaves) {
            leaves.setPersistent(true);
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
            if (entry.getKey().getWorld() != null && entry.getKey().getBlock().getType() == entry.getValue().placed()) {
                entry.getValue().original().update(true, false);
            }
        }
        temporaryBlocks.clear();
    }

    private void temporaryFloor(Player owner, Location center, int radius, Material material, int durationTicks) {
        int y = center.getBlockY() - 1;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                Location floor = new Location(center.getWorld(), center.getBlockX() + x, y, center.getBlockZ() + z);
                if (floor.getBlock().getType().isSolid()) setTemporaryBlock(owner, floor, material, durationTicks);
            }
        }
    }

    private void temporaryTrail(Player owner, Location start, Vector direction, int length, Material material, int durationTicks) {
        Vector flat = direction.clone().setY(0).normalize();
        for (int i = 0; i < length; i++) {
            Location floor = start.clone().add(flat.clone().multiply(i));
            floor.setY(floor.getBlockY() - 1);
            if (floor.getBlock().getType().isSolid()) setTemporaryBlock(owner, floor, material, durationTicks);
        }
    }

    private void temporaryWall(Player owner, Location center, Vector direction, int width, int height, Material material, int durationTicks) {
        Vector flat = direction.clone().setY(0).normalize();
        Vector right = new Vector(-flat.getZ(), 0, flat.getX());
        Location base = center.clone().add(flat.clone().multiply(2));
        for (int x = -width / 2; x <= width / 2; x++) {
            for (int y = 0; y < height; y++) {
                Location at = base.clone().add(right.clone().multiply(x)).add(0, y, 0);
                if (at.getBlock().getType().isAir()) setTemporaryBlock(owner, at, material, durationTicks);
            }
        }
    }

    private void temporaryCage(Player owner, LivingEntity target, Material material, int durationTicks) {
        if (target == null || !target.isValid() || (target != owner && !canAffect(owner, target))) return;
        Location base = target.getLocation().getBlock().getLocation();
        for (int y = 0; y <= 2; y++) {
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8.0;
                Location at = base.clone().add(Math.round(Math.cos(a) * 1.2), y, Math.round(Math.sin(a) * 1.2));
                if (at.getBlock().getType().isAir()) setTemporaryBlock(owner, at, material, durationTicks);
            }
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
                if (!owner.isOnline() || !projectile.isValid() || travelled >= range) {
                    removeDisplay(projectile);
                    cancel();
                    return;
                }
                Location next = projectile.getLocation().add(dir.clone().multiply(speed));
                if (!next.getBlock().isPassable()) {
                    particle(next, "BLOCK", 18, 0.25, 0.25, 0.25, 0.05, 0xFFFFFF, 1f);
                    removeDisplay(projectile);
                    cancel();
                    return;
                }
                projectile.teleport(next);
                travelled += speed;
                for (LivingEntity target : nearby(next, radius, owner)) {
                    hit(owner, target, damageBudget);
                    if (effect != null) potion(target, effect, effectTicks, effectAmp);
                    push(owner, target, 0.75, 0.25);
                    particle(target.getLocation().add(0, 1, 0), "BLOCK", 12, 0.25, 0.3, 0.25, 0.02, 0xA6E8FF, 1f);
                    removeDisplay(projectile);
                    cancel();
                    return;
                }
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void displayProjectileAt(Player owner, Location destination, Material material, int steps, double speed, double damage) {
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
                    owner.getWorld().spawnParticle(Particle.BLOCK, next, 8, 0.12, 0.12, 0.12, Bukkit.createBlockData(material));
                    removeDisplay(shard);
                    cancel();
                    return;
                }
                shard.teleport(next);
                owner.getWorld().spawnParticle(Particle.BLOCK, next, 2, 0.025, 0.025, 0.025, Bukkit.createBlockData(material));
                for (LivingEntity victim : nearby(next, 0.95, owner)) {
                    if (victim.getLocation().distanceSquared(next) > 2.25) continue;
                    hit(owner, victim, damage);
                    push(owner, victim, 0.7, 0.18);
                    owner.getWorld().spawnParticle(Particle.BLOCK, victim.getLocation().add(0, 0.9, 0), 12, 0.18, 0.22, 0.18, Bukkit.createBlockData(material));
                    owner.getWorld().playSound(victim.getLocation(), "minecraft:block.amethyst_block.hit", SoundCategory.PLAYERS, 0.85f, 1.25f);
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

    private void animatedBlockWave(Player owner, Vector direction, int length, int width, int height,
                                   Material material, double damageBudget, PotionEffectType effect, int effectTicks, int effectAmp,
                                   double knockback, double lift) {
        Vector forward = direction.clone().setY(0).normalize();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = owner.getLocation().clone().add(0, 0.15, 0);
        List<BlockDisplay> wall = new ArrayList<>();
        for (int x = -width / 2; x <= width / 2; x++) {
            for (int y = 0; y < height; y++) {
                BlockDisplay d = displayBlock(origin.clone().add(forward.clone().multiply(1)).add(right.clone().multiply(x)).add(0, y, 0), material);
                if (d != null) wall.add(d);
            }
        }
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (!owner.isOnline() || step >= length) {
                    wall.forEach(ElementalGemsPlugin.this::removeDisplay);
                    cancel();
                    return;
                }
                Location front = origin.clone().add(forward.clone().multiply(step + 1));
                int index = 0;
                for (int x = -width / 2; x <= width / 2; x++) {
                    for (int y = 0; y < height; y++) {
                        if (index < wall.size() && wall.get(index).isValid()) {
                            wall.get(index).teleport(front.clone().add(right.clone().multiply(x)).add(0, y, 0));
                        }
                        index++;
                    }
                }
                for (LivingEntity e : nearby(front, width / 2.0 + 1.1, owner)) {
                    if (!hit.add(e.getUniqueId()) || e.getLocation().distanceSquared(front) > Math.pow(width / 2.0 + 1.3, 2)) continue;
                    hit(owner, e, damageBudget);
                    if (effect != null) potion(e, effect, effectTicks, effectAmp);
                    push(owner, e, knockback, lift);
                    if (e instanceof Player player) player.setFireTicks(0);
                }
                if (step % 2 == 0) particle(front, "SPLASH", 6, width * 0.3, 0.4, width * 0.3, 0.02, 0x8BEAFF, 1f);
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
            BlockDisplay d = displayBlock(center.clone().add(Math.cos(a) * radius, y, Math.sin(a) * radius), material);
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
                for (int i = 0; i < blocks.size(); i++) {
                    BlockDisplay d = blocks.get(i);
                    if (!d.isValid()) continue;
                    double a = i * Math.PI * 2 / count + age * spin;
                    d.teleport(center.clone().add(Math.cos(a) * radius, y + Math.sin(a * 2) * 0.25, Math.sin(a) * radius));
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void gravityDisplay(Player owner, Location center, double radius, int durationTicks, int rgb, Material core, double finalDamage) {
        BlockDisplay centerBlock = displayBlock(center.clone().add(0, 0.8, 0), core);
        List<BlockDisplay> debris = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            BlockDisplay d = displayBlock(center.clone().add(Math.cos(a) * radius, 0.5 + (i % 3) * 0.45, Math.sin(a) * radius),
                i % 2 == 0 ? Material.OBSIDIAN : Material.CRYING_OBSIDIAN);
            if (d != null) debris.add(d);
        }
        new BukkitRunnable() {
            int age = 0;
            final Set<UUID> hit = new HashSet<>();
            @Override public void run() {
                if (!owner.isOnline() || age >= durationTicks) {
                    novaAt(center, radius * 0.9, rgb, 28);
                    for (LivingEntity e : nearby(center, radius + 1, owner)) {
                        if (hit.add(e.getUniqueId())) hit(owner, e, finalDamage);
                        push(owner, e, 1.2, 0.6);
                    }
                    removeDisplay(centerBlock);
                    debris.forEach(ElementalGemsPlugin.this::removeDisplay);
                    cancel();
                    return;
                }
                double r = radius * (1.0 - age / 100.0);
                for (int i = 0; i < debris.size(); i++) {
                    BlockDisplay d = debris.get(i);
                    if (!d.isValid()) continue;
                    double a = age * 0.15 + i * Math.PI * 2 / debris.size();
                    d.teleport(center.clone().add(Math.cos(a) * Math.max(0.8, r), 0.7 + Math.sin(a * 1.7) * 0.7, Math.sin(a) * Math.max(0.8, r)));
                }
                for (LivingEntity e : nearby(center, radius, owner)) {
                    pullTo(owner, center, e, Math.min(1.15, 0.5 + age * 0.012), 0.12);
                    if (age % 20 == 0) potion(e, PotionEffectType.SLOWNESS, 28, 2);
                }
                if (age % 12 == 0) particle(center, "REVERSE_PORTAL", 10, 0.3, 0.3, 0.3, 0.04, rgb, 1f);
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void displayDome(Location center, Material material, double radius, int rings, int segments, int lifetime) {
        List<BlockDisplay> parts = new ArrayList<>();
        for (int y = 0; y < rings; y++) {
            double phi = Math.PI * (y + 1) / (rings + 1);
            double ringRadius = radius * Math.sin(phi);
            double height = radius * Math.cos(phi);
            for (int i = 0; i < segments; i++) {
                double a = i * Math.PI * 2 / segments;
                BlockDisplay d = displayBlock(center.clone().add(Math.cos(a) * ringRadius, height, Math.sin(a) * ringRadius), material);
                if (d != null) parts.add(d);
            }
        }
        removeDisplaysLater(parts, lifetime);
    }

    private void animatedPylon(Player owner, Location point, Material material, long delay, double damageBudget) {
        BlockDisplay pylon = displayBlock(point.clone().add(0, -2, 0), material);
        if (pylon == null) return;
        new BukkitRunnable() {
            int rise = 0;
            @Override public void run() {
                if (!owner.isOnline() || rise >= 8) {
                    for (LivingEntity e : nearby(point, 2.5, owner)) {
                        hit(owner, e, damageBudget);
                        push(owner, e, 0.7, 0.85);
                    }
                    particle(point, "EXPLOSION", 2, 0.25, 0.3, 0.25, 0.02, 0xFFF0A0, 1f);
                    removeDisplay(pylon);
                    cancel();
                    return;
                }
                pylon.teleport(point.clone().add(0, -2 + rise * 0.32, 0));
                rise++;
            }
        }.runTaskTimer(this, delay, 2L);
    }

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

    private void drawBeam(Location start, Location end, String particleName, int rgb, int count) {
        if (start.getWorld() != end.getWorld()) return;
        Vector delta = end.toVector().subtract(start.toVector());
        double length = delta.length();
        if (length < 0.1) return;
        Vector dir = delta.normalize();
        int points = Math.max(4, count);
        for (int i = 0; i <= points; i++) {
            particle(start.clone().add(dir.clone().multiply(length * i / points)), particleName, 1, 0.025, 0.025, 0.025, 0.003, rgb, 1f);
        }
    }

    private void ring(Location center, double radius, int points, String particleName, int rgb, float size, double y) {
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            particle(center.clone().add(Math.cos(a) * radius, y, Math.sin(a) * radius), particleName, 1, 0.015, 0.02, 0.015, 0.003, rgb, size);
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

    private void novaAt(Location center, double radius, int rgb, int points) {
        ring(center, radius, points, "FLAME", rgb, 1f, 0.05);
        ring(center, radius * 0.66, points, "DUST", rgb, 1.4f, 0.25);
        particle(center, "END_ROD", 16, 0.45, 0.35, 0.45, 0.03, rgb, 1.1f);
    }

    private Vector flatDirection(Player p) {
        Vector v = p.getLocation().getDirection().clone();
        v.setY(0);
        if (v.lengthSquared() < 0.01) v = new Vector(0, 0, 1);
        return v.normalize();
    }

    private List<LivingEntity> lineTargets(Player p, Vector dir, double length, double width) {
        List<LivingEntity> found = new ArrayList<>();
        Location start = p.getLocation().clone().add(0, 0.9, 0);
        for (LivingEntity e : nearby(p, length + 2)) {
            Vector rel = e.getLocation().clone().add(0, 0.9, 0).toVector().subtract(start.toVector());
            double along = rel.dot(dir);
            if (along < 0 || along > length) continue;
            double side = rel.subtract(dir.clone().multiply(along)).length();
            if (side <= width) found.add(e);
        }
        return found;
    }

    private void whirlpool(Player p, Location center, double radius, int pulses, String particleName, int rgb, PotionEffectType effectType) {
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (step >= pulses || !p.isOnline()) { cancel(); return; }
                double r = radius - step * 0.45;
                ring(center.clone().add(0, 0.2 + step * 0.08, 0), r, 24, particleName, rgb, 1f, 0.1);
                for (LivingEntity e : nearby(center, radius + 1, p)) {
                    pullTo(p, center, e, 0.45 + step * 0.08, 0.08);
                    if (effectType != null) potion(e, effectType, 35, 1);
                    if (step % 2 == 0) hit(p, e, 1.2);
                }
                step++;
            }
        }.runTaskTimer(this, 0L, 4L);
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

    private void immobilize(LivingEntity entity, int durationTicks) {
        if (entity == null || !entity.isValid()) return;
        entity.setVelocity(new Vector(0, 0, 0));
        if (entity instanceof Player player) lockMovement(player, durationTicks);
        else potion(entity, PotionEffectType.SLOWNESS, durationTicks, 8);
    }

    private void rootSnare(Player p, Location center, double radius, int duration, int rgb) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI * 2 / 16;
            Location at = center.clone().add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius);
            particle(at, "CHERRY_LEAVES", 2, 0.04, 0.03, 0.04, 0.01, rgb, 1f);
            particle(at.clone().add(0, 0.65, 0), "HAPPY_VILLAGER", 1, 0, 0.12, 0, 0, 0x77E08C, 1f);
        }
        for (LivingEntity e : nearby(center, radius, p)) immobilize(e, duration);
    }

    private void ashStorm(Player p, Location center, double radius, int seconds) {
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (!p.isOnline() || step >= seconds * 2) { cancel(); return; }
                for (int i = 0; i < 16; i++) {
                    double a = i * Math.PI / 8 + step * 0.15;
                    Location at = center.clone().add(
                        Math.cos(a) * radius * ((i % 3) + 1) / 3.0,
                        0.4 + (i % 4) * 0.35,
                        Math.sin(a) * radius * ((i % 3) + 1) / 3.0);
                    particle(at, "WHITE_ASH", 1, 0.12, 0.3, 0.12, 0.01, 0xA6A6A6, 1f);
                }
                step++;
            }
        }.runTaskTimer(this, 0L, 5L);
    }

    private void flowerBloom(Location center, double radius, int rgb) {
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            Location petal = center.clone().add(Math.cos(a) * radius, 0.3, Math.sin(a) * radius);
            particle(petal, "CHERRY_LEAVES", 10, 0.25, 0.4, 0.25, 0.01, rgb, 1f);
            particle(petal.clone().add(0, 0.5, 0), "HAPPY_VILLAGER", 4, 0.12, 0.25, 0.12, 0.01, 0x77E08C, 1f);
        }
    }

    private void corrodeArmor(LivingEntity target) {
        if (!(target instanceof Player player)) return;
        for (ItemStack armor : player.getInventory().getArmorContents()) {
            if (armor == null || armor.getType().isAir()) continue;
            short max = armor.getType().getMaxDurability();
            if (max <= 0 || !(armor.getItemMeta() instanceof Damageable damageable)) continue;
            damageable.setDamage(Math.min(max - 1, damageable.getDamage() + 7));
            armor.setItemMeta(damageable);
        }
    }

    // ---- Combat & Passive Event Handlers -------------------------------------------------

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
            if (state.id().equals("gale") && event.getCause() == EntityDamageEvent.DamageCause.FALL) event.setDamage(event.getDamage() * 0.45);
            if (state.id().equals("terra") && event.getCause() == EntityDamageEvent.DamageCause.FALL) event.setDamage(event.getDamage() * 0.8);
            if (state.id().equals("alloy") && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) event.setDamage(event.getDamage() * 0.85);
            if (state.id().equals("glacier") && event.getCause() == EntityDamageEvent.DamageCause.FREEZE) event.setDamage(event.getDamage() * 0.4);
            if (state.id().equals("vapor") && event.getCause() == EntityDamageEvent.DamageCause.FALL) event.setDamage(event.getDamage() * 0.55);
            if (state.id().equals("orbit") && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) event.setDamage(event.getDamage() * 0.92);

            if (state.id().equals("crimson") && victim.getHealth() <= victim.getMaxHealth() * 0.4 && now >= bloodPriceReady.getOrDefault(id, 0L)) {
                effect(victim, PotionEffectType.REGENERATION, 50, 0);
                bloodPriceReady.put(id, now + 25000);
            }
            if (state.id().equals("alloy") && guardUntil.getOrDefault(id, 0L) > now && event instanceof EntityDamageByEntityEvent by) {
                event.setDamage(event.getDamage() * 0.55);
                Entity attacker = by.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living) {
                    Bukkit.getScheduler().runTask(this, () -> { if (living.isValid()) living.damage(2.5, victim); });
                }
                particle(victim.getLocation().add(0, 1, 0), "CRIT", 10, 0.25, 0.3, 0.25, 0.01, 0xC7D1D8, 1f);
            }
            if (state.id().equals("magma") && guardUntil.getOrDefault(id, 0L) > now && event instanceof EntityDamageByEntityEvent by) {
                Entity attacker = by.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living) {
                    living.setFireTicks(65);
                    particle(living.getLocation().add(0, 1, 0), "FLAME", 8, 0.2, 0.3, 0.2, 0.01, 0xFF5A12, 1f);
                }
            }
            if (state.id().equals("mire") && event instanceof EntityDamageByEntityEvent by) {
                Entity attacker = by.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living && passiveReady(victim, "mire-silt", 9000L)) {
                    living.setVelocity(living.getVelocity().multiply(0.72));
                    particle(living.getLocation().add(0, 0.8, 0), "FALLING_DUST", 6, 0.18, 0.2, 0.18, 0.01, 0x60452E, 1f);
                }
            }
            if (state.id().equals("haze") && victim.isSneaking() && passiveReady(victim, "haze-slip", 15000L)) {
                conceal(victim, 38);
                particle(victim.getLocation(), "CAMPFIRE_COSY_SMOKE", 14, 0.25, 0.4, 0.25, 0.01, 0xA6A6B8, 1f);
            }
            if (state.id().equals("terra") && event instanceof EntityDamageByEntityEvent && victim.isOnGround()) {
                Bukkit.getScheduler().runTask(this, () -> {
                    if (victim.isOnline() && victim.isOnGround()) {
                        Vector velocity = victim.getVelocity();
                        victim.setVelocity(new Vector(velocity.getX() * 0.62, velocity.getY(), velocity.getZ() * 0.62));
                    }
                });
            }
            if (state.id().equals("wraith") && event.getFinalDamage() >= 3.0 && now >= afterimageReady.getOrDefault(id, 0L)) {
                afterimageReady.put(id, now + 18000);
                particle(victim.getLocation().add(0, 1, 0), "SOUL_FIRE_FLAME", 18, 0.35, 0.5, 0.35, 0.01, 0x48D9D0, 1f);
                effect(victim, PotionEffectType.SPEED, 45, 0);
            }
            if (state.id().equals("prism") && event instanceof EntityDamageByEntityEvent by
                && by.getDamager() instanceof Projectile projectile && now >= prismDeflectReady.getOrDefault(id, 0L)) {
                prismDeflectReady.put(id, now + 22000);
                event.setCancelled(true);
                projectile.setVelocity(projectile.getVelocity().multiply(-0.75));
                particle(victim.getLocation().add(0, 1, 0), "END_ROD", 14, 0.25, 0.35, 0.25, 0.01, 0xD77BFF, 1f);
            }
        }

        UUID tether = soulTethers.get(id);
        if (tether != null && soulTetherUntil.getOrDefault(id, 0L) > now && event.getFinalDamage() > 0) {
            Entity linked = Bukkit.getEntity(tether);
            if (linked instanceof LivingEntity le && le.isValid()) {
                double transferred = event.getFinalDamage() * 0.35;
                Bukkit.getScheduler().runTask(this, () -> { if (le.isValid()) le.damage(transferred, victim); });
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) return;
        GemState state = activeGem(event.getPlayer());
        if (state == null || !state.id().equals("haze") || state.pristine() == -3) return;
        Player player = event.getPlayer();
        if (passiveReady(player, "haze-still-mist", 10000L)) {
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
        effect(event.getPlayer(), PotionEffectType.SPEED, 35, 0);
        if (event.getTo() != null) particle(event.getTo(), "PORTAL", 12, 0.25, 0.35, 0.25, 0.01, 0x9C42E8, 1f);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMelee(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player player) attacker = player;
        else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player player) attacker = player;
        if (attacker == null || !(event.getEntity() instanceof LivingEntity target)) return;

        final Player source = attacker;
        UUID id = source.getUniqueId();
        GemState state = activeGem(source);
        if (state == null || state.pristine() == -3) return;

        if (empoweredHits.remove(id) && state.id().equals("crimson")) {
            event.setDamage(event.getDamage() + 4.0);
            potion(target, PotionEffectType.WITHER, 75, 0);
            particle(target.getLocation().add(0, 1, 0), "DAMAGE_INDICATOR", 8, 0.2, 0.3, 0.2, 0.01, 0xB51235, 1f);
        }
        if (state.id().equals("chrono") && passiveReady(source, "chrono-theft", 10000L)) {
            long now = System.currentTimeMillis();
            cooldownUntil.replaceAll((key, until) -> key.startsWith(id + ":") ? Math.max(now, until - 4000L) : until);
            source.sendActionBar(Component.text("◷ TIME STOLEN  /  4 seconds recovered", NamedTextColor.GOLD, TextDecoration.BOLD));
            particle(source.getLocation().add(0, 1, 0), "END_ROD", 8, 0.22, 0.35, 0.22, 0.01, 0xE7C65B, 1f);
        }
        if (state.id().equals("toxin") && passiveReady(source, "toxin-venom", 8500L)) {
            potion(target, PotionEffectType.POISON, 45, 0);
            particle(target.getLocation().add(0, 0.9, 0), "ENTITY_EFFECT", 8, 0.15, 0.2, 0.15, 0.01, 0xA3F02B, 1f);
        }
        if (state.id().equals("decay") && passiveReady(source, "decay-mark", 10000L)) {
            potion(target, PotionEffectType.WITHER, 50, 0);
            particle(target.getLocation().add(0, 0.8, 0), "ASH", 10, 0.2, 0.25, 0.2, 0.01, 0x59405D, 1f);
        }
        if (state.id().equals("volt") && source.getWorld().hasStorm() && passiveReady(source, "volt-charge", 12000L)) {
            event.setDamage(event.getDamage() + 1.0);
            source.getWorld().strikeLightningEffect(target.getLocation());
        }
        if (state.id().equals("eclipse") && passiveReady(source, "eclipse-strike", 10000L)) {
            long time = source.getWorld().getTime();
            if ((time >= 13000 && time <= 23000) || source.getLocation().getBlock().getLightLevel() <= 4) {
                event.setDamage(event.getDamage() + 1.5);
                particle(target.getLocation().add(0, 1, 0), "SQUID_INK", 12, 0.2, 0.35, 0.2, 0.01, 0x17121F, 1f);
            }
        }
        if (state.id().equals("crimson") && bloodFrenzyUntil.getOrDefault(id, 0L) > System.currentTimeMillis()) {
            event.setDamage(event.getDamage() + 1.5);
            Bukkit.getScheduler().runTask(this, () -> { if (source.isOnline()) heal(source, 1.0); });
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String root = command.getName().toLowerCase(Locale.ROOT);
        if (root.equals("trust") || root.equals("untrust")) {
            return args.length == 1
                ? Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(n -> n.toLowerCase(Locale.ROOT).startsWith(args[0].toLowerCase(Locale.ROOT))).toList()
                : List.of();
        }
        if (root.equals("toggle")) return args.length == 1 ? List.of("ability") : List.of();
        if (!root.equals("gem")) return List.of();

        if (args.length == 1) {
            return List.of("help", "menu", "list", "info", "status", "recipes", "trust", "trustlist", "untrust", "toggle", "give", "allowance", "nocooldown", "reload")
                .stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("give"))) {
            return GEMS.stream().map(Gem::id).filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        }
        if (args.length == 2 && (args[0].equalsIgnoreCase("allowance") || args[0].equalsIgnoreCase("nocooldown")
            || args[0].equalsIgnoreCase("trust") || args[0].equalsIgnoreCase("untrust"))) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        }
        if (args.length == 3 && args[0].equalsIgnoreCase("nocooldown")) return List.of("on", "off");
        if (args.length == 3 && args[0].equalsIgnoreCase("allowance")) return List.of("1", "2", "3", "4", "5");
        if (args.length == 2 && args[0].equalsIgnoreCase("toggle")) return List.of("ability");
        return List.of();
    }

    private String roman(int n) { return n == 1 ? "I" : n == 2 ? "II" : "III"; }
    private String formatPristine(int value) { return (value > 0 ? "+" : "") + value; }
    private String conditionName(int value) {
        return switch (value) {
            case 3 -> "PERFECT";
            case 2 -> "PRISTINE";
            case 1 -> "POLISHED";
            case 0 -> "NORMAL";
            case -1 -> "CRACKED";
            case -2 -> "HEAVILY CRACKED";
            default -> "BROKEN";
        };
    }
    private NamedTextColor pristineColor(int value) {
        return value < 0 ? NamedTextColor.RED : value > 0 ? NamedTextColor.GREEN : NamedTextColor.WHITE;
    }
    private int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    private static final class MenuHolder implements InventoryHolder {
        private final String page;
        private final String gemId;
        private Inventory inventory;

        private MenuHolder(String page, String gemId) {
            this.page = page;
            this.gemId = gemId;
        }

        private void bind(Inventory inventory) { this.inventory = inventory; }
        public String page() { return page; }
        public String gemId() { return gemId; }

        @Override
        public Inventory getInventory() { return inventory; }
    }
}
