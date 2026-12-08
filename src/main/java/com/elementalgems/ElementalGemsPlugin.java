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
import org.bukkit.block.BlockState;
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

public final class ElementalGemsPlugin extends JavaPlugin implements Listener, TabCompleter {

    private enum Utility { UPGRADER, ENERGY, TRADER, REPAIR, RESTORATION }

    private record Ability(String name, String description, int cooldown) { }
    private record Gem(String id, String name, int rgb, String symbol,
                       Particle primaryParticle, Particle secondaryParticle,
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
        gem("tide", "Tide", 0x1EE8FF, "◈", Particle.SPLASH, Particle.BUBBLE_POP,
            a("Riptide Lash", "Lunge through a twin water-helix dash that slices foes sideways and douses fire.", 35),
            a("Undertow Vise", "Spin a current vortex that yanks foes inward, staggers them, then snaps them outward.", 103),
            a("Abyssal Tides", "Ride a surging tidal wave across the lane, dragging and crashing enemies on impact.", 273),
            "Tidal Flow", "Water movement boosts swim speed and breath; surfacing releases a quick current burst.",
            "minecraft:entity.dolphin.splash", "minecraft:block.conduit.activate", "minecraft:entity.ender_dragon.flap"),
        gem("gale", "Gale", 0xE6F7FF, "✧", Particle.CLOUD, Particle.SWEEP_ATTACK,
            a("Slipstream Vault", "Launch skyward on a wind spiral that deflects projectiles and cushions your landing.", 35),
            a("Tempest Crescent", "Fire a spinning wind-blade wave that cleaves targets along your sightline.", 103),
            a("Eye of the Gale", "Pull nearby enemies into an ascending wind funnel before slamming them down.", 273),
            "Airborne Cushion", "High-speed falls engage an updraft cushion with a cooldown between triggers.",
            "minecraft:entity.phantom.flap", "minecraft:entity.player.attack.sweep", "minecraft:entity.warden.sonic_boom"),
        gem("terra", "Terra", 0x9C7A44, "▲", Particle.BLOCK, Particle.CRIT,
            a("Seismic Slam", "Leap and slam the earth, sending a shock-ring that launches and fractures nearby foes.", 35),
            a("Faultline Fissure", "Send a rapid stone-splinter wave along the ground that staggers and lifts enemies.", 103),
            a("Canyon Sundering", "Erupt sequential seismic shock-pillars down your sightline with heavy knock-up.", 273),
            "Stone Root", "Grounded stance dampens incoming knockback and reduces heavy fall shock.",
            "minecraft:block.stone.hit", "minecraft:block.deepslate.break", "minecraft:entity.generic.explode"),
        gem("pyre", "Pyre", 0xFF6A16, "♨", Particle.FLAME, Particle.LAVA,
            a("Flarestep", "Streak forward in an ember-trail dash that ignites enemies passed through.", 35),
            a("Solar Vortex", "Spin a blazing flame ring around your point that scorches and blasts foes outward.", 103),
            a("Supernova", "Detonate a blinding solar shockwave that incinerates and hurls enemies back.", 273),
            "Emberblood", "Natural fire immunity and rapid flame dissipation on your body.",
            "minecraft:item.firecharge.use", "minecraft:entity.blaze.shoot", "minecraft:entity.generic.explode"),
        gem("alloy", "Alloy", 0xC9D6DE, "◇", Particle.ELECTRIC_SPARK, Particle.CRIT,
            a("Aegis Parry", "Raise an orbiting metallic guard for 6s that reduces incoming hits and counters attackers.", 35),
            a("Magnetic Lance", "Fire a high-speed metallic bolt that pierces targets with sharp impact.", 103),
            a("Polarity Crush", "Pull foes toward your locus in a magnetic field, then detonate an outward shock-slam.", 273),
            "Forged Plating", "Reduces melee damage and counters close-range hits on a short internal timer.",
            "minecraft:block.anvil.land", "minecraft:item.trident.throw", "minecraft:block.beacon.activate"),
        gem("wraith", "Wraith", 0x45E3D8, "☽", Particle.SOUL_FIRE_FLAME, Particle.SOUL,
            a("Phantom Veil", "Vanish from other players' sight while phasing forward with a burst of speed.", 35),
            a("Soul Syphon", "Link onto your target for 5s so a share of damage you take echoes into them.", 103),
            a("Reaper's Chorus", "Fire three phased soul-strikes in sequence, draining life back into you on hit.", 273),
            "Death Slip", "Taking heavy damage triggers a brief soul-step burst; sneaking in dim light grants night vision.",
            "minecraft:entity.allay.ambient_with_item", "minecraft:entity.ghast.scream", "minecraft:entity.evoker.prepare_summon"),
        gem("flora", "Flora", 0xFF8AD0, "❀", Particle.CHERRY_LEAVES, Particle.HAPPY_VILLAGER,
            a("Bramble Snare", "Root nearby enemies in a blooming thorn-ring while dealing nature damage.", 35),
            a("Verdant Pulse", "Release a living blossom wave that restores health to you and trusted allies.", 103),
            a("Sylvan Bloom", "Bind enemies in a wide petal-snare, damage them, and mend trusted allies in range.", 273),
            "Verdant Sap", "Standing on soil, moss, or foliage periodically restores health.",
            "minecraft:block.azalea.break", "minecraft:block.roots.place", "minecraft:block.beehive.shear"),
        gem("rift", "Rift", 0xA84BFF, "⟡", Particle.PORTAL, Particle.REVERSE_PORTAL,
            a("Phase Blink", "Warp along your aim line through twin void-particle rifts with brief phase protection.", 35),
            a("Spatial Swap", "Swap places instantaneously with the target under your crosshair in a rift snap.", 103),
            a("Singularity", "Collapse space at a point, dragging enemies inward before a void implosion.", 273),
            "Rift Momentum", "Ender pearl teleports grant a quick burst of movement speed.",
            "minecraft:block.portal.travel", "minecraft:entity.enderman.teleport", "minecraft:entity.warden.sonic_boom"),
        gem("chrono", "Chrono", 0xF0CE5A, "◷", Particle.ENCHANT, Particle.END_ROD,
            a("Temporal Rewind", "Snap back to your recent position and health inside golden clockwork rings.", 35),
            a("Time Lock", "Suspend a target in temporal stasis, locking their movement and slowing their actions.", 103),
            a("Paradox Loop", "Freeze enemies in a time field for 4s, then warp them back and detonate a pulse.", 273),
            "Borrowed Time", "Melee hits shave cooldown time off your active gem abilities on a short timer.",
            "minecraft:block.note_block.chime", "minecraft:block.amethyst_block.chime", "minecraft:block.conduit.deactivate"),
        gem("prism", "Prism", 0xE07CFF, "✧", Particle.END_ROD, Particle.WITCH,
            a("Refracted Volley", "Charge up, then unleash six staggered light-shards aimed at your locked target.", 35),
            a("Prismatic Ward", "Surround yourself with orbiting crystal light, gaining defense and shoving attackers.", 103),
            a("Spectrum Nova", "Fire seven converging prismatic beams around your target point in a crystal burst.", 273),
            "Light Deflect", "Periodically deflects incoming projectiles back toward their source.",
            "minecraft:block.amethyst_block.break", "minecraft:block.glass.break", "minecraft:entity.ender_dragon.growl"),
        gem("mire", "Mire", 0x7A5638, "◍", Particle.FALLING_DUST, Particle.BUBBLE,
            a("Silt Barrage", "Launch a heavy mire-bolt that splashes on impact, slowing and dragging targets.", 35),
            a("Quagmire Pull", "Create a sinking mud-well that drags enemies inward and weighs down their steps.", 103),
            a("Bog Crush", "Pull foes into a deep mire vortex over repeated pulses before a heavy slam.", 273),
            "Bog Strider", "Move freely across mud, soul sand, and powder snow without losing pace.",
            "minecraft:block.mud.place", "minecraft:block.bubble_column.upwards_ambient", "minecraft:entity.slime.squish"),
        gem("magma", "Magma", 0xFF5512, "♨", Particle.DRIPPING_LAVA, Particle.SMOKE,
            a("Molten Bolt", "Hurl a superheated magma lance that ignites and weakens the first enemy hit.", 35),
            a("Caldera Eruption", "Charge heat, then erupt a spinning magma ring that burns and blasts nearby foes.", 103),
            a("Volcanic Surge", "Raise a ring of magma geysers that erupt outward in a scorching shockwave.", 273),
            "Magma Core", "Lava and magma contact grant fire immunity and extinguish flames immediately.",
            "minecraft:block.lava.pop", "minecraft:item.firecharge.use", "minecraft:entity.generic.explode"),
        gem("cinder", "Cinder", 0xB5B5B5, "☄", Particle.ASH, Particle.WHITE_ASH,
            a("Ashcutter", "Send a rolling ash-and-ember wave downrange that shoves foes and clouds vision.", 35),
            a("Ember Vanish", "Dissolve into ash with full player concealment and a flanking dash.", 103),
            a("Pyroclast Storm", "Sweep a wide ash-and-ember tempest that scorches, blinds, and knocks back foes.", 273),
            "Clear Sight", "Clears blindness and darkness effects so your aim stays sharp.",
            "minecraft:block.fire.extinguish", "minecraft:block.campfire.crackle", "minecraft:entity.blaze.ambient"),
        gem("haze", "Haze", 0xB4B4C8, "☁", Particle.CAMPFIRE_COSY_SMOKE, Particle.LARGE_SMOKE,
            a("Mist Veil", "Shroud yourself in swirling mist with full concealment and a slip-dash.", 35),
            a("Mirage Step", "Leave a smoke-mirage ring at your target spot while slipping backward to reposition.", 103),
            a("Whiteout Shroud", "Envelop the area in thick mist that slows and disorients foes while concealing you.", 273),
            "Still Mist", "Sneaking triggers a brief mist concealment burst to slip angles.",
            "minecraft:block.fire.ambient", "minecraft:entity.phantom.ambient", "minecraft:entity.illusioner.mirror_move"),
        gem("glacier", "Glacier", 0xC4F1FF, "❄", Particle.SNOWFLAKE, Particle.END_ROD,
            a("Frost Lance", "Launch a piercing ice-shard beam that chills and slows enemies hit.", 35),
            a("Cryo Aegis", "Encase yourself in frostward mist with heavy damage resistance and periodic healing.", 103),
            a("Absolute Zero", "Freeze enemies in a frost-stasis field before shattering them in an ice blast.", 273),
            "Permafrost", "Resists slowness and freeze damage while moving smoothly in powder snow.",
            "minecraft:block.glass.hit", "minecraft:block.powder_snow.step", "minecraft:block.glass.break"),
        gem("crimson", "Crimson", 0xC8143C, "♥", Particle.DAMAGE_INDICATOR, Particle.DRIPPING_WATER,
            a("Sanguine Lance", "Latch a crimson pulse-beam onto your target, draining life back into you.", 35),
            a("Blood Rush", "Empower your next melee hit with bonus damage and wither alongside speed and regen.", 103),
            a("Crimson Tide", "Unleash a blood-shockwave that empowers your strikes with lifesteal and bursts foes.", 273),
            "Blood Rebate", "Defeating an enemy player restores health and grants brief regeneration.",
            "minecraft:entity.player.hurt", "minecraft:entity.wither.shoot", "minecraft:entity.wither.ambient"),
        gem("vapor", "Vapor", 0xB8EEFF, "≈", Particle.CLOUD, Particle.WHITE_ASH,
            a("Slipstream Dash", "Dash through a vapor burst with full concealment and a light mist-shield.", 35),
            a("Dew Ward", "Form a soothing vapor ring that heals you, extinguishes fire, and softens blows.", 103),
            a("Squall Shroud", "Create a wide mist-squall that slows and disorients foes while granting you speed.", 273),
            "Featherfall", "Reduces fall damage for fast, clean vertical movement.",
            "minecraft:entity.breeze.idle_air", "minecraft:block.campfire.crackle", "minecraft:entity.phantom.flap"),
        gem("toxin", "Toxin", 0xA8F52C, "☣", Particle.ENTITY_EFFECT, Particle.BUBBLE,
            a("Venom Dart", "Fire a toxic bolt that poisons the target and corrodes armor durability.", 35),
            a("Blight Pool", "Release a toxic spore-ring that poisons, weakens, and damages nearby foes.", 103),
            a("Pandemic Burst", "Expand a wide venom shockwave that poisons, weakens, and blasts enemies.", 273),
            "Venom Strike", "Periodic melee hits apply a controlled venom mark to your target.",
            "minecraft:entity.slime.squish", "minecraft:entity.warden.attack_impact", "minecraft:entity.wither.spawn"),
        gem("phantom", "Phantom", 0xC9A4FF, "☾", Particle.WITCH, Particle.ENCHANT,
            a("Dread Shock", "Expand a psychic shock-ring that blasts enemies back and disorients them.", 35),
            a("Nightmare Snare", "Lock your target in a shadow-ring with darkness and heavy restraint.", 103),
            a("Astral Collapse", "Bind nearby enemies in psychic rings before detonating a heavy shockwave.", 273),
            "Lucid Mind", "Clears nausea and darkness effects so disorientation cannot lock you down.",
            "minecraft:entity.warden.sonic_boom", "minecraft:entity.illusioner.cast_spell", "minecraft:entity.ghast.scream"),
        gem("volt", "Volt", 0xFFF25C, "ϟ", Particle.ELECTRIC_SPARK, Particle.CRIT,
            a("Arc Chain", "Strike your target with lightning and arc bolts across up to two nearby enemies.", 35),
            a("Capacitor Beam", "Charge up and fire a high-voltage beam that shocks and shoves targets.", 103),
            a("Storm Tempest", "Call down seven sequential lightning strikes around your target zone.", 273),
            "Storm Surge", "Sprinting in storms boosts speed and empowers occasional hits with lightning.",
            "minecraft:entity.lightning_bolt.impact", "minecraft:entity.lightning_bolt.thunder", "minecraft:entity.ender_dragon.flap"),
        gem("orbit", "Orbit", 0x7A38CC, "◎", Particle.REVERSE_PORTAL, Particle.PORTAL,
            a("Gravity Launch", "Hurl your target skyward in an obsidian ring, then slam them back down hard.", 35),
            a("Orbital Pull", "Orbit dark masses that pull enemies inward before launching them outward.", 103),
            a("Event Collapse", "Collapse a dark gravity well that pulls foes inward and detonates heavily.", 273),
            "Gravity Anchor", "Reduces incoming melee knockback and impact force.",
            "minecraft:block.beacon.power_select", "minecraft:entity.generic.explode", "minecraft:block.end_portal.spawn"),
        gem("eclipse", "Eclipse", 0x241B33, "◐", Particle.SQUID_INK, Particle.REVERSE_PORTAL,
            a("Umbral Step", "Fade into shadow with full player concealment, speed, and a flanking dash.", 35),
            a("Umbral Bind", "Lock your target in a shadow-bind with darkness and heavy restraint.", 103),
            a("Eclipse Blitz", "Blink behind up to four nearby enemies in rapid strikes inside an eclipse ring.", 273),
            "Night Sovereign", "Empowers your movement and precision strikes in darkness or at night.",
            "minecraft:entity.enderman.stare", "minecraft:entity.wither.ambient", "minecraft:entity.ender_dragon.growl"),
        gem("echo", "Echo", 0x3AD4C0, "≋", Particle.SONIC_BOOM, Particle.END_ROD,
            a("Sonic Lance", "Charge a resonant wave and fire a travelling sonic shock-front downrange.", 35),
            a("Resonance Ring", "Ring out a sonic shockwave that shoves enemies and deflects projectiles.", 103),
            a("Harmonic Quake", "Send four expanding sonic shock-rings outward in sequence with a heavy finale.", 273),
            "Sonar Pulse", "Periodically pings the nearest hostile player's distance with a chime.",
            "minecraft:block.note_block.bell", "minecraft:block.bell.use", "minecraft:entity.warden.sonic_boom"),
        gem("decay", "Decay", 0x6A4A70, "✥", Particle.SPORE_BLOSSOM_AIR, Particle.ASH,
            a("Blight Seed", "Release a spore-decay burst that withers, slows, and damages nearby enemies.", 35),
            a("Life Drain", "Latch a decay beam onto your target, draining vitality in pulses back to you.", 103),
            a("Necrotic Bloom", "Wither and bind nearby enemies in decay rings before a final necrotic burst.", 273),
            "Rot Immunity", "Cleanses wither effects and marks targets on periodic melee hits.",
            "minecraft:block.spore_blossom.big", "minecraft:entity.wither.ambient", "minecraft:block.sculk.spread")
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

    private static Ability a(String name, String description, int cooldown) {
        return new Ability(name, description, cooldown);
    }

    private static Gem gem(String id, String name, int rgb, String symbol,
                           Particle primary, Particle secondary,
                           Ability one, Ability two, Ability ultimate,
                           String passiveName, String passiveDescription,
                           String s1, String s2, String su) {
        return new Gem(id, name, rgb, symbol, primary, secondary, one, two, ultimate,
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

        Objects.requireNonNull(getCommand("gem")).setExecutor(this);
        Objects.requireNonNull(getCommand("gem")).setTabCompleter(this);
        Objects.requireNonNull(getCommand("ability")).setExecutor(this);
        Objects.requireNonNull(getCommand("ultimate")).setExecutor(this);

        for (String command : List.of("trust", "trustlist", "untrust", "toggle")) {
            if (getCommand(command) != null) {
                getCommand(command).setExecutor(this);
                getCommand(command).setTabCompleter(this);
            }
        }

        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::tickPlayers, 1L, 2L);
        getLogger().info("ElementGems 5.0 enabled.");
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

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String root = command.getName().toLowerCase(Locale.ROOT);
        if (root.equals("ability")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            if (args.length != 1 || !(args[0].equals("1") || args[0].equals("2"))) {
                p.sendMessage(Component.text("Usage: /ability <1|2>", NamedTextColor.GRAY));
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
            Component line = Component.empty();
            for (int i = 0; i < GEMS.size(); i++) {
                Gem g = GEMS.get(i);
                line = line.append(Component.text(g.symbol() + " " + g.name(), TextColor.color(g.rgb())));
                if (i < GEMS.size() - 1) line = line.append(Component.text(" • ", NamedTextColor.DARK_GRAY));
            }
            sender.sendMessage(line);
            return true;
        }
        if (sub.equals("info") && args.length >= 2) {
            Gem g = findGem(args[1]);
            if (g == null) sender.sendMessage(Component.text("Unknown gem.", NamedTextColor.RED));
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
                p.sendMessage(Component.text("Equip a gem in your offhand to check its status.", NamedTextColor.GRAY));
                return true;
            }
            Gem g = findGem(state.id());
            if (g == null) return true;
            p.sendMessage(Component.text(g.symbol() + " " + g.name(), TextColor.color(g.rgb()))
                .append(Component.text(" · Tier " + roman(state.tier()) + " · Pristine " + formatPristine(state.pristine()), NamedTextColor.GRAY)));
            p.sendMessage(Component.text(g.passiveName() + ": " + g.passiveDescription(), NamedTextColor.GRAY));
            return true;
        }
        if (sub.equals("give")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            if (args.length < 2) { sender.sendMessage(Component.text("Usage: /gem give <gem> [player]", NamedTextColor.GRAY)); return true; }
            Gem g = findGem(args[1]);
            if (g == null) { sender.sendMessage(Component.text("Unknown gem.", NamedTextColor.RED)); return true; }
            Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : (sender instanceof Player p ? p : null);
            if (target == null) { sender.sendMessage(Component.text("Specify an online player.", NamedTextColor.GRAY)); return true; }
            if (countGems(target) >= gemLimit(target.getUniqueId())) {
                sender.sendMessage(Component.text(target.getName() + " is at their gem limit.", NamedTextColor.RED));
                return true;
            }
            give(target, makeGem(g, 1, 0, UUID.randomUUID().toString()));
            sender.sendMessage(Component.text("Gave " + g.name() + " to " + target.getName() + ".", TextColor.color(g.rgb())));
            return true;
        }
        if (sub.equals("allowance")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            if (args.length != 3) { sender.sendMessage(Component.text("Usage: /gem allowance <player> <1-24>", NamedTextColor.GRAY)); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            int limit;
            try { limit = Integer.parseInt(args[2]); } catch (NumberFormatException ex) { limit = -1; }
            if (target == null || limit < 1 || limit > 24) {
                sender.sendMessage(Component.text("Invalid player or limit.", NamedTextColor.RED));
                return true;
            }
            getConfig().set("limits." + target.getUniqueId(), limit);
            saveConfig();
            sender.sendMessage(Component.text(target.getName() + "'s gem limit is now " + limit + ".", NamedTextColor.GREEN));
            return true;
        }
        if (sub.equals("nocooldown")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            if (args.length != 3) { sender.sendMessage(Component.text("Usage: /gem nocooldown <player> <on|off>", NamedTextColor.GRAY)); return true; }
            Player target = Bukkit.getPlayerExact(args[1]);
            boolean on = args[2].equalsIgnoreCase("on") || args[2].equalsIgnoreCase("true");
            boolean off = args[2].equalsIgnoreCase("off") || args[2].equalsIgnoreCase("false");
            if (target == null || (!on && !off)) {
                sender.sendMessage(Component.text("Invalid player or state.", NamedTextColor.RED));
                return true;
            }
            if (on) noCooldown.add(target.getUniqueId()); else noCooldown.remove(target.getUniqueId());
            sender.sendMessage(Component.text("No-cooldown " + (on ? "on" : "off") + " for " + target.getName() + ".", NamedTextColor.GREEN));
            return true;
        }
        if (sub.equals("recipes")) { sendRecipes(sender); return true; }
        if (sub.equals("reload")) {
            if (!isAdmin(sender)) { noPermission(sender); return true; }
            reloadConfig();
            sender.sendMessage(Component.text("Configuration reloaded.", NamedTextColor.GREEN));
            return true;
        }
        sender.sendMessage(Component.text("Unknown subcommand. Use /gem help.", NamedTextColor.GRAY));
        return true;
    }

    private void sendCommandGuide(CommandSender sender) {
        sender.sendMessage(Component.text("ElementGems", NamedTextColor.AQUA, TextDecoration.BOLD)
            .append(Component.text(" · /gem menu, list, info <gem>, status, recipes", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("Cast: ", NamedTextColor.GRAY)
            .append(Component.text("/ability <1|2>", NamedTextColor.WHITE))
            .append(Component.text(", ", NamedTextColor.GRAY))
            .append(Component.text("/ultimate", NamedTextColor.GOLD))
            .append(Component.text(" (hold gem in offhand)", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("Social: ", NamedTextColor.GRAY)
            .append(Component.text("/trust <player>, /untrust <player>, /trustlist, /toggle ability", NamedTextColor.WHITE)));
        if (isAdmin(sender)) {
            sender.sendMessage(Component.text("Admin: ", NamedTextColor.GOLD)
                .append(Component.text("/gem give <gem> [player], /gem allowance, /gem nocooldown, /gem reload", NamedTextColor.GRAY)));
        }
    }

    private void sendGemInfo(CommandSender sender, Gem g) {
        sender.sendMessage(Component.text(g.symbol() + " " + g.name(), TextColor.color(g.rgb()), TextDecoration.BOLD)
            .append(Component.text(" — " + g.passiveName() + ": " + g.passiveDescription(), NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("1. " + g.one().name() + " (" + g.one().cooldown() + "s): ", NamedTextColor.WHITE)
            .append(Component.text(g.one().description(), NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("2. " + g.two().name() + " (" + g.two().cooldown() + "s): ", NamedTextColor.WHITE)
            .append(Component.text(g.two().description(), NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("Ult. " + g.ultimate().name() + " (" + g.ultimate().cooldown() + "s): ", NamedTextColor.GOLD)
            .append(Component.text(g.ultimate().description(), NamedTextColor.GRAY)));
    }

    private void sendRecipes(CommandSender sender) {
        sender.sendMessage(Component.text("Crafting Recipes", NamedTextColor.AQUA, TextDecoration.BOLD));
        sender.sendMessage(Component.text("• Energy Bottle: ", NamedTextColor.WHITE)
            .append(Component.text("Glowstone Dust around a Glass Bottle", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("• Repair Kit: ", NamedTextColor.WHITE)
            .append(Component.text("Iron Ingots around an Amethyst Shard", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("• Restoration Core: ", NamedTextColor.WHITE)
            .append(Component.text("Echo Shards + Netherite Ingots + Totem of Undying", NamedTextColor.GRAY)));
        sender.sendMessage(Component.text("• Trader Token: ", NamedTextColor.WHITE)
            .append(Component.text("Emeralds + Paper + Lectern + Bell", NamedTextColor.GRAY)));
        if (isAdmin(sender)) {
            sender.sendMessage(Component.text("• Ability Upgrader: ", NamedTextColor.GOLD)
                .append(Component.text("Diamonds + Amethyst Shards + Ender Eye", NamedTextColor.GRAY)));
        }
    }

    private void openGemMenu(Player p) {
        MenuHolder holder = new MenuHolder("catalog", null);
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text("ElementGems · 24 Relics", NamedTextColor.DARK_PURPLE));
        holder.bind(inv);
        fillFrame(inv, Material.BLACK_STAINED_GLASS_PANE);

        for (int i = 0; i < GEMS.size(); i++) {
            Gem g = GEMS.get(i);
            ItemStack icon = makeGem(g, 1, 0, "codex-" + g.id());
            ItemMeta meta = icon.getItemMeta();
            List<Component> lore = new ArrayList<>(meta.lore() == null ? List.of() : meta.lore());
            lore.add(Component.empty());
            lore.add(Component.text("Click to inspect", TextColor.color(g.rgb())));
            meta.lore(lore);
            icon.setItemMeta(meta);
            inv.setItem(CODEX_SLOTS[i], icon);
        }

        inv.setItem(4, named(Material.NETHER_STAR, Component.text("Elemental Codex", NamedTextColor.AQUA),
            List.of(Component.text("Hold a gem in your offhand to activate.", NamedTextColor.GRAY))));
        inv.setItem(49, named(Material.BOOK, Component.text("Commands", NamedTextColor.YELLOW),
            List.of(Component.text("/ability <1|2> · /ultimate · /trust", NamedTextColor.GRAY))));
        p.openInventory(inv);
    }

    private void openGemDetails(Player p, Gem g) {
        MenuHolder holder = new MenuHolder("detail", g.id());
        Inventory inv = Bukkit.createInventory(holder, 45, Component.text(g.name() + " · Relic Details", TextColor.color(g.rgb())));
        holder.bind(inv);
        fillFrame(inv, Material.BLACK_STAINED_GLASS_PANE);

        inv.setItem(13, makeGem(g, 1, 0, "profile-" + g.id()));
        GemState held = stateOf(p.getInventory().getItemInOffHand());
        int tier = held != null && held.id().equals(g.id()) ? held.tier() : 0;

        inv.setItem(20, abilityIcon(Material.PRISMARINE_SHARD, "Ability 1", g.one(), NamedTextColor.AQUA, "Tier I", g.rgb()));
        inv.setItem(22, abilityIcon(Material.AMETHYST_SHARD, "Ability 2", g.two(), tier >= 2 ? NamedTextColor.GREEN : NamedTextColor.GRAY,
            tier >= 2 ? "Unlocked" : "Tier II", g.rgb()));
        inv.setItem(24, abilityIcon(Material.NETHER_STAR, "Ultimate", g.ultimate(), tier >= 3 ? NamedTextColor.GOLD : NamedTextColor.GRAY,
            tier >= 3 ? "Awakened" : "Tier III", g.rgb()));

        inv.setItem(31, named(Material.FLOWERING_AZALEA, Component.text("Passive: " + g.passiveName(), TextColor.color(g.rgb())),
            List.of(Component.text(g.passiveDescription(), NamedTextColor.GRAY))));
        inv.setItem(40, named(Material.ARROW, Component.text("Back", NamedTextColor.WHITE), List.of()));
        p.openInventory(inv);
    }

    private ItemStack abilityIcon(Material material, String label, Ability ability, NamedTextColor statusColor, String tierLabel, int rgb) {
        int trimmed = (int) Math.ceil(ability.cooldown() * 0.88);
        return named(material, Component.text(label + ": " + ability.name(), TextColor.color(rgb)),
            List.of(
                Component.text(tierLabel, statusColor),
                Component.text(ability.description(), NamedTextColor.GRAY),
                Component.text("Cooldown: " + ability.cooldown() + "s (" + trimmed + "s at +3)", NamedTextColor.DARK_GRAY)
            ));
    }

    private void fillFrame(Inventory inv, Material pane) {
        ItemStack border = named(pane, Component.empty(), List.of());
        int rows = inv.getSize() / 9;
        for (int i = 0; i < inv.getSize(); i++) {
            int row = i / 9, col = i % 9;
            if (row == 0 || row == rows - 1 || col == 0 || col == 8) inv.setItem(i, border.clone());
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
        meta.displayName(Component.text(g.symbol() + " " + g.name() + " Gem · Tier " + roman(tier),
            TextColor.color(g.rgb())).decoration(TextDecoration.ITALIC, false));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("Passive: " + g.passiveName(), TextColor.color(g.rgb())));
        lore.add(Component.text(g.passiveDescription(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("Pristine: " + formatPristine(pristine) + " (" + conditionName(pristine) + ")", pristineColor(pristine)));
        lore.add(Component.empty());
        lore.add(Component.text("1. " + g.one().name() + " · " + g.one().cooldown() + "s", NamedTextColor.WHITE));
        lore.add(Component.text(g.one().description(), NamedTextColor.GRAY));
        lore.add(Component.text("2. " + g.two().name() + (tier >= 2 ? " · " + g.two().cooldown() + "s" : " (Locked)"),
            tier >= 2 ? NamedTextColor.WHITE : NamedTextColor.DARK_GRAY));
        if (tier >= 2) lore.add(Component.text(g.two().description(), NamedTextColor.GRAY));
        lore.add(Component.text("Ult. " + g.ultimate().name() + (tier >= 3 ? " · " + g.ultimate().cooldown() + "s" : " (Locked)"),
            tier >= 3 ? NamedTextColor.GOLD : NamedTextColor.DARK_GRAY));
        if (tier >= 3) lore.add(Component.text(g.ultimate().description(), NamedTextColor.GRAY));
        lore.add(Component.empty());
        lore.add(Component.text("Hold in offhand to use.", NamedTextColor.DARK_GRAY));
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
        meta.displayName(Component.text(utilityName(utility), utilityColor(utility))
            .decoration(TextDecoration.ITALIC, false));
        List<Component> rawLore = switch (utility) {
            case UPGRADER -> List.of(Component.text("Right-click with gem in offhand to upgrade tier.", NamedTextColor.GRAY));
            case ENERGY -> List.of(Component.text("+1 Pristine at 0 or higher (max +3).", NamedTextColor.GRAY));
            case TRADER -> List.of(Component.text("Right-click to summon an Elemental Trader.", NamedTextColor.GRAY));
            case REPAIR -> List.of(Component.text("+1 Pristine at -1 or -2.", NamedTextColor.GRAY));
            case RESTORATION -> List.of(Component.text("Restores a broken (-3) gem to 0.", NamedTextColor.GRAY));
        };
        meta.lore(rawLore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
        item.setItemMeta(meta);
        return item;
    }

    private String utilityName(Utility u) {
        return switch (u) {
            case UPGRADER -> "Ability Upgrader";
            case ENERGY -> "Energy Bottle";
            case TRADER -> "Trader Token";
            case REPAIR -> "Repair Kit";
            case RESTORATION -> "Restoration Core";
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
        sender.sendMessage(Component.text("No permission.", NamedTextColor.RED));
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
            p.sendMessage(Component.text("Hold a gem in your offhand first.", NamedTextColor.RED));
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
        if (state.pristine() == -3) { p.sendMessage(Component.text("Restore this broken gem first.", NamedTextColor.RED)); return false; }
        if (state.tier() >= 3) { p.sendMessage(Component.text("Already Tier III.", NamedTextColor.GRAY)); return false; }
        GemState updated = new GemState(state.id(), state.tier() + 1, state.pristine(), state.token());
        writeState(item, updated);
        Gem g = findGem(state.id());
        p.sendMessage(Component.text(g.name() + " → Tier " + roman(updated.tier()), TextColor.color(g.rgb())));
        play(p, updated.tier() == 3 ? "minecraft:ui.toast.challenge_complete" : "minecraft:block.amethyst_block.chime",
            1f, updated.tier() == 3 ? 0.85f : 1.35f);
        if (updated.tier() == 3) announceAwakening(p, g);
        return true;
    }

    private boolean applyEnergy(Player p, ItemStack item, GemState state) {
        if (state.pristine() < 0) { p.sendMessage(Component.text("Repair this gem before using an Energy Bottle.", NamedTextColor.RED)); return false; }
        if (state.pristine() >= 3) { p.sendMessage(Component.text("Already at +3 Pristine.", NamedTextColor.GRAY)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), state.pristine() + 1, state.token()));
        p.sendMessage(Component.text("Pristine +" + (state.pristine() + 1), NamedTextColor.AQUA));
        play(p, "minecraft:block.brewing_stand.brew", 0.8f, 1.35f);
        return true;
    }

    private boolean applyRepair(Player p, ItemStack item, GemState state) {
        if (state.pristine() == -3) { p.sendMessage(Component.text("Use a Restoration Core on a broken gem.", NamedTextColor.RED)); return false; }
        if (state.pristine() >= 0) { p.sendMessage(Component.text("Gem is not cracked.", NamedTextColor.GRAY)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), state.pristine() + 1, state.token()));
        p.sendMessage(Component.text("Pristine " + formatPristine(state.pristine() + 1), NamedTextColor.GREEN));
        play(p, "minecraft:block.anvil.use", 0.8f, 1.4f);
        return true;
    }

    private boolean applyRestoration(Player p, ItemStack item, GemState state) {
        if (state.pristine() != -3) { p.sendMessage(Component.text("Only usable on broken (-3) gems.", NamedTextColor.GRAY)); return false; }
        writeState(item, new GemState(state.id(), state.tier(), 0, state.token()));
        p.sendMessage(Component.text(findGem(state.id()).name() + " restored to Pristine 0.", NamedTextColor.LIGHT_PURPLE));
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
        Bukkit.broadcast(Component.text(p.getName() + " awakened " + g.name() + ".", TextColor.color(g.rgb())));
        Title title = Title.title(
            Component.text(g.name() + " Awakened", TextColor.color(g.rgb())),
            Component.text(p.getName(), NamedTextColor.GOLD),
            Title.Times.times(Duration.ofMillis(400), Duration.ofMillis(2600), Duration.ofMillis(900))
        );
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.showTitle(title);
            play(online, "minecraft:ui.toast.challenge_complete", 0.9f, 0.85f);
        }
    }

    private void spawnTrader(Player p) {
        Location at = p.getLocation().clone().add(p.getLocation().getDirection().normalize().multiply(2));
        Villager v = p.getWorld().spawn(at, Villager.class, villager -> {
            villager.customName(Component.text("Elemental Trader", NamedTextColor.AQUA));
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
            event.getPlayer().sendActionBar(Component.text("Gems cannot be dropped.", NamedTextColor.RED));
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player p) || !isGem(event.getItem().getItemStack())) return;
        if (countGems(p) >= gemLimit(p.getUniqueId())) {
            event.setCancelled(true);
            p.sendActionBar(Component.text("Gem limit reached (" + gemLimit(p.getUniqueId()) + ").", NamedTextColor.RED));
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
                p.sendActionBar(Component.text("Gems belong in your inventory or offhand.", NamedTextColor.RED));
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
            return;
        }
        if (gemCursor && countGems(p) >= gemLimit(p.getUniqueId())
            && event.getRawSlots().stream().anyMatch(slot -> slot >= topSize)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onMoveGemInInventory(InventoryMoveItemEvent event) { }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onHopperPickupGem(InventoryPickupItemEvent event) { }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onCraftWithGem(CraftItemEvent event) {
        if (isGem(event.getCurrentItem())) { event.setCancelled(true); return; }
        for (ItemStack ingredient : event.getInventory().getMatrix()) {
            if (isGem(ingredient)) { event.setCancelled(true); break; }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwapGemHands(PlayerSwapHandItemsEvent event) { }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onSwapGemIntoEquipment(PlayerSwapWithEquipmentSlotEvent event) {
        if (isGem(event.getItemInHand())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onArmorStandGemStorage(PlayerArmorStandManipulateEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE && isGem(event.getPlayerItem())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onItemFrameGemStorage(PlayerItemFrameChangeEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE
            && event.getAction() != PlayerItemFrameChangeEvent.ItemFrameChangeAction.REMOVE
            && isGem(event.getItemStack())) event.setCancelled(true);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onFlowerPotGemStorage(PlayerFlowerPotManipulateEvent event) {
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE && event.isPlacing() && isGem(event.getItem())) event.setCancelled(true);
    }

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
        if (temporaryBlocks.containsKey(event.getBlock().getLocation())) event.setCancelled(true);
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
        writeState(offhand, new GemState(state.id(), tier, pristine, state.token()));

        if (lostTier) event.getDrops().add(makeUtility(Utility.UPGRADER));
        if (!event.getKeepInventory()) {
            ItemStack returnItem = offhand.clone();
            event.getDrops().removeIf(drop -> sameToken(drop, state.token()));
            pendingGemReturns.put(victim.getUniqueId(), returnItem);
            victim.getInventory().setItemInOffHand(null);
        }

        Bukkit.broadcast(Component.text(killer.getName() + " defeated " + victim.getName() + ".", NamedTextColor.RED));
        victim.sendMessage(Component.text("Pristine: " + formatPristine(pristine) + " (" + conditionName(pristine) + ")", pristineColor(pristine)));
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

    private void tickPlayers() {
        ticks += 2;
        long now = System.currentTimeMillis();
        tickConcealment();
        movementLockUntil.entrySet().removeIf(entry -> entry.getValue() <= now);
        passiveCooldowns.entrySet().removeIf(entry -> entry.getValue() <= now);

        boolean overheadEnabled = getConfig().getBoolean("overhead-ultimate.enabled", true);
        double heightOffset =
