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
        double heightOffset = getConfig().getDouble("overhead-ultimate.height-offset", 2.32);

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
            if (!concealed && ticks % 8 == 0) spawnAmbientAura(p, g);

            boolean ultReady = overheadEnabled && !concealed && isUltimateReady(p, state, now);
            if (ultReady) updateOverheadDisplay(p, g, heightOffset);
            else removeOverheadDisplay(p.getUniqueId());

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
                td.setShadowed(false);
                td.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
                td.setTransformation(new Transformation(
                    new Vector3f(0f, 0f, 0f),
                    new AxisAngle4f(0f, 0f, 0f, 1f),
                    new Vector3f(0.65f, 0.65f, 0.65f),
                    new AxisAngle4f(0f, 0f, 0f, 1f)
                ));
            });
            overheadDisplays.put(player.getUniqueId(), display.getUniqueId());
        }

        display.text(Component.text("✦ " + gem.symbol(), TextColor.color(gem.rgb())));
        display.teleport(targetLoc);
    }

    private void removeOverheadDisplay(UUID playerId) {
        UUID id = overheadDisplays.remove(playerId);
        if (id != null) {
            Entity entity = Bukkit.getEntity(id);
            if (entity != null && entity.isValid()) entity.remove();
        }
    }

    private void spawnAmbientAura(Player p, Gem g) {
        Location base = p.getLocation();
        double angle = ticks * 0.08;
        Location p1 = base.clone().add(Math.cos(angle) * 0.65, 0.45, Math.sin(angle) * 0.65);
        Location p2 = base.clone().add(Math.cos(angle + Math.PI) * 0.65, 1.05, Math.sin(angle + Math.PI) * 0.65);
        spawnDust(p1, g.rgb(), 0.9f);
        spawnDust(p2, g.rgb(), 0.75f);
    }

    private void updateHud(Player p, Gem g, GemState state, long now) {
        String prefix = p.getUniqueId() + ":" + state.token() + ":";
        String one = state.pristine() == -3 ? "Broken" : cooldownText(cooldownUntil.getOrDefault(prefix + "1", 0L), now);
        String two = state.pristine() == -3 ? "Broken" : state.tier() < 2 ? "Locked" : cooldownText(cooldownUntil.getOrDefault(prefix + "2", 0L), now);
        String ult = state.pristine() == -3 ? "Broken" : state.tier() < 3 ? "Locked" : cooldownText(cooldownUntil.getOrDefault(prefix + "3", 0L), now);
        if (noCooldown.contains(p.getUniqueId())) {
            if (!one.equals("Broken")) one = "Ready";
            if (state.tier() >= 2) two = "Ready";
            if (state.tier() >= 3) ult = "Ready";
        }
        Component hud = Component.text(g.symbol() + " " + g.name(), TextColor.color(g.rgb()))
            .append(Component.text("  ·  ", NamedTextColor.DARK_GRAY))
            .append(statusPart("1: " + one, one))
            .append(Component.text("  ·  ", NamedTextColor.DARK_GRAY))
            .append(statusPart("2: " + two, two))
            .append(Component.text("  ·  ", NamedTextColor.DARK_GRAY))
            .append(statusPart("Ult: " + ult, ult));
        p.sendActionBar(hud);
    }

    private Component statusPart(String value, String status) {
        NamedTextColor c = status.equals("Ready") ? NamedTextColor.GREEN
            : status.equals("Broken") ? NamedTextColor.RED
            : status.equals("Locked") ? NamedTextColor.DARK_GRAY : NamedTextColor.YELLOW;
        return Component.text(value, c);
    }

    private String cooldownText(long until, long now) {
        long left = Math.max(0L, until - now);
        return left <= 0 ? "Ready" : ((left + 999) / 1000) + "s";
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
                    effect(p, PotionEffectType.DOLPHINS_GRACE, 50, 0);
                    effect(p, PotionEffectType.WATER_BREATHING, 50, 0);
                }
            }
            case "gale" -> {
                if (p.getVelocity().getY() < -0.55 && p.getFallDistance() > 3.5f
                    && passiveReady(p, "gale-updraft", 9000L)) {
                    effect(p, PotionEffectType.SLOW_FALLING, 50, 0);
                }
            }
            case "pyre" -> {
                effect(p, PotionEffectType.FIRE_RESISTANCE, 50, 0);
                if (p.getFireTicks() > 0) p.setFireTicks(Math.max(0, p.getFireTicks() - 12));
            }
            case "wraith" -> {
                if (p.getLocation().getBlock().getLightLevel() <= 4 && p.isSneaking()
                    && passiveReady(p, "wraith-shade", 16000L)) {
                    effect(p, PotionEffectType.NIGHT_VISION, 60, 0);
                }
            }
            case "flora" -> {
                boolean fertile = ground == Material.GRASS_BLOCK || ground == Material.MOSS_BLOCK
                    || ground == Material.ROOTED_DIRT || ground == Material.MUD
                    || ground.name().endsWith("_LEAVES");
                if (fertile && p.getHealth() < p.getMaxHealth() && passiveReady(p, "flora-renewal", 8000L)) {
                    heal(p, 2.0);
                    p.getWorld().spawnParticle(Particle.HAPPY_VILLAGER, feet.clone().add(0, 0.5, 0), 5, 0.35, 0.25, 0.35, 0.01);
                }
            }
            case "mire" -> {
                if (ground == Material.MUD || ground == Material.SOUL_SAND || ground == Material.POWDER_SNOW) {
                    effect(p, PotionEffectType.SPEED, 50, 0);
                }
            }
            case "magma" -> {
                if (feet.getBlock().getType() == Material.LAVA || feet.getBlock().getType() == Material.MAGMA_BLOCK) {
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
                if (feet.getBlock().getType() == Material.POWDER_SNOW) effect(p, PotionEffectType.SPEED, 50, 0);
            }
            case "phantom" -> {
                p.removePotionEffect(PotionEffectType.NAUSEA);
                p.removePotionEffect(PotionEffectType.DARKNESS);
            }
            case "volt" -> {
                if (p.getWorld().hasStorm() && p.isSprinting()) effect(p, PotionEffectType.SPEED, 50, 0);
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
                        double dist = Math.sqrt(nearest.getLocation().distanceSquared(feet));
                        p.sendActionBar(Component.text("Sonar: " + nearest.getName() + " (" + Math.round(dist) + "m)", TextColor.color(g.rgb())));
                        p.playSound(p.getLocation(), "minecraft:block.note_block.bell", SoundCategory.PLAYERS, 0.3f, 0.75f);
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
        if (state == null) {
            p.sendActionBar(Component.text("Hold a gem in your offhand to cast.", NamedTextColor.RED));
            return;
        }
        Gem g = findGem(state.id());
        if (g == null) return;
        if (state.pristine() == -3) {
            p.sendActionBar(Component.text("Gem is broken.", NamedTextColor.RED));
            return;
        }
        if (slot == 2 && state.tier() < 2) {
            p.sendActionBar(Component.text("Ability 2 requires Tier II.", NamedTextColor.GRAY));
            return;
        }
        if (slot == 3 && state.tier() < 3) {
            p.sendActionBar(Component.text("Ultimate requires Tier III.", NamedTextColor.GRAY));
            return;
        }

        Ability ability = slot == 1 ? g.one() : slot == 2 ? g.two() : g.ultimate();
        String key = p.getUniqueId() + ":" + state.token() + ":" + slot;
        long now = System.currentTimeMillis();
        long ready = cooldownUntil.getOrDefault(key, 0L);

        if (!noCooldown.contains(p.getUniqueId()) && ready > now) {
            p.sendActionBar(Component.text(ability.name() + ": " + ((ready - now + 999) / 1000) + "s", NamedTextColor.YELLOW));
            return;
        }
        if (globalAbilityReady.getOrDefault(p.getUniqueId(), 0L) > now) {
            return;
        }

        double pristineBonus = Math.max(0, state.pristine()) * 0.04;
        long cooldown = (long) (ability.cooldown() * 1000L * (1.0 - pristineBonus));
        globalAbilityReady.put(p.getUniqueId(), now + Math.max(0L, getConfig().getLong("combat.global-cooldown-milliseconds", 900L)));

        if (abilityChatEnabled.contains(p.getUniqueId())) {
            p.sendMessage(Component.text(g.symbol() + " " + ability.name(), TextColor.color(g.rgb())));
        }

        int chargeTicks = chargeTicksFor(g.id(), slot);
        if (chargeTicks > 0) {
            if (!noCooldown.contains(p.getUniqueId())) cooldownUntil.put(key, now + cooldown);
            beginCharge(p, g, state, slot, chargeTicks);
            return;
        }

        if (!noCooldown.contains(p.getUniqueId())) cooldownUntil.put(key, now + cooldown);
        performAbility(p, g, slot, lookTarget(p, 24));
    }

    private int chargeTicksFor(String gem, int slot) {
        if (gem.equals("prism") && slot == 1) return 30;
        if (gem.equals("magma") && slot == 2) return 36;
        if (gem.equals("volt") && slot == 2) return 40;
        if (gem.equals("echo") && slot == 1) return 28;
        return 0;
    }

    private void beginCharge(Player p, Gem gem, GemState state, int slot, int chargeTicks) {
        cancelCharge(p.getUniqueId(), false);
        Ability ability = slot == 1 ? gem.one() : slot == 2 ? gem.two() : gem.ultimate();
        BarColor color = gem.id().equals("magma") || gem.id().equals("volt") ? BarColor.YELLOW
            : gem.id().equals("prism") ? BarColor.PURPLE : BarColor.BLUE;
        BossBar bar = Bukkit.createBossBar(ability.name(), color, BarStyle.SEGMENTED_10);
        bar.addPlayer(p);
        bar.setProgress(0.0);
        chargeBars.put(p.getUniqueId(), bar);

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
                spawnParticleRing(p.getLocation().add(0, 1.0, 0), 0.7 + progress * 0.6, 12, gem.primaryParticle());
                if (elapsed >= chargeTicks) {
                    cancelCharge(p.getUniqueId(), false);
                    p.playSound(p.getLocation(), "minecraft:block.beacon.activate", SoundCategory.PLAYERS, 0.75f, 1.65f);
                    performAbility(p, gem, slot, lookTarget(p, 24));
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
            if (p != null) p.sendActionBar(Component.text("Charge cancelled.", NamedTextColor.RED));
        }
    }

    private void performAbility(Player p, Gem g, int slot, LivingEntity target) {
        String id = g.id();
        String sound = slot == 1 ? g.soundOne() : slot == 2 ? g.soundTwo() : g.soundUltimate();
        play(p, sound, 1.1f, slot == 3 ? 0.7f : 1.05f);
        Location center = target == null ? p.getLocation().clone().add(flatDirection(p).multiply(5.5)) : target.getLocation().clone();

        switch (id) {
            case "tide" -> {
                if (slot == 1) {
                    Vector dir = flatDirection(p);
                    dash(p, 1.6, 0.15);
                    helixDashTrail(p, dir, 9, Particle.SPLASH, Particle.BUBBLE_POP, 6.5, 0.95, 0.25, e -> {
                        potion(e, PotionEffectType.SLOWNESS, 50, 1);
                        e.setFireTicks(0);
                    });
                } else if (slot == 2) {
                    vortexPull(p, center, 5.2, 8, Particle.BUBBLE_POP, Particle.SPLASH, 1.2, 0.45, PotionEffectType.SLOWNESS);
                } else {
                    sweepingWave(p, flatDirection(p), 15, 6.0, Particle.SPLASH, Particle.BUBBLE_POP, 13.0, 1.15, 0.55, e -> {
                        potion(e, PotionEffectType.SLOWNESS, 70, 2);
                        e.setFireTicks(0);
                    });
                }
            }
            case "gale" -> {
                if (slot == 1) {
                    p.setVelocity(p.getVelocity().setY(1.45));
                    effect(p, PotionEffectType.SLOW_FALLING, 100, 0);
                    spawnParticleRing(p.getLocation().add(0, 0.8, 0), 2.0, 20, Particle.CLOUD);
                    for (Entity e : p.getNearbyEntities(5, 4, 5)) {
                        if (e instanceof Projectile proj) proj.setVelocity(proj.getVelocity().multiply(-1.0));
                    }
                } else if (slot == 2) {
                    drawArc(p, 9.0, 2.2, Particle.SWEEP_ATTACK);
                    sweepingWave(p, flatDirection(p), 14, 3.2, Particle.CLOUD, Particle.SWEEP_ATTACK, 9.0, 1.2, 0.35, null);
                } else {
                    vortexPull(p, center, 6.5, 8, Particle.CLOUD, Particle.SMALL_GUST, 0.8, 0.95, null);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(center, 6.5, p)) {
                            hit(p, e, 13.0);
                            e.setVelocity(new Vector(0, -1.35, 0));
                        }
                    }, 32L);
                }
            }
            case "terra" -> {
                if (slot == 1) {
                    p.setVelocity(p.getVelocity().setY(0.85).add(flatDirection(p).multiply(0.75)));
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        Location slam = p.getLocation();
                        spawnParticleRing(slam, 4.2, 24, Particle.BLOCK);
                        for (LivingEntity e : nearby(slam, 4.5, p)) {
                            hit(p, e, 8.0);
                            push(p, e, 1.15, 0.65);
                        }
                    }, 10L);
                } else if (slot == 2) {
                    sweepingWave(p, flatDirection(p), 12, 3.5, Particle.BLOCK, Particle.CRIT, 9.5, 0.85, 0.55,
                        e -> potion(e, PotionEffectType.SLOWNESS, 50, 1));
                } else {
                    Vector dir = flatDirection(p);
                    Location start = p.getLocation().clone();
                    for (int i = 1; i <= 10; i++) {
                        final int n = i;
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            Location at = start.clone().add(dir.clone().multiply(n));
                            spawnParticleRing(at, 1.8, 12, Particle.BLOCK);
                            at.getWorld().spawnParticle(Particle.EXPLOSION, at.clone().add(0, 0.4, 0), 1);
                            for (LivingEntity e : nearby(at, 2.4, p)) {
                                hit(p, e, 13.0);
                                push(p, e, 0.75, 1.15);
                            }
                        }, i * 2L);
                    }
                }
            }
            case "pyre" -> {
                if (slot == 1) {
                    Vector dir = flatDirection(p);
                    dash(p, 1.75, 0.16);
                    helixDashTrail(p, dir, 9, Particle.FLAME, Particle.LAVA, 7.0, 0.85, 0.25, e -> e.setFireTicks(100));
                } else if (slot == 2) {
                    spinRingPulse(p, center, 4.5, 6, Particle.FLAME, 8.5, 1.0, 0.45, e -> e.setFireTicks(100));
                } else {
                    novaParticles(center, 7.0, Particle.FLAME, Particle.LAVA, g.rgb());
                    for (LivingEntity e : nearby(center, 7.5, p)) {
                        hit(p, e, 15.0);
                        e.setFireTicks(120);
                        push(p, e, 1.25, 0.75);
                    }
                }
            }
            case "alloy" -> {
                if (slot == 1) {
                    guardUntil.put(p.getUniqueId(), System.currentTimeMillis() + 6000);
                    effect(p, PotionEffectType.RESISTANCE, 120, 1);
                    orbitParticles(p, 1.4, 4, 120, Particle.ELECTRIC_SPARK);
                } else if (slot == 2) {
                    projectileRay(p, 18, 1.2, 1.5, Particle.ELECTRIC_SPARK, Particle.CRIT, 9.0, null);
                } else {
                    vortexPull(p, center, 6.5, 7, Particle.ELECTRIC_SPARK, Particle.CRIT, 0.4, 0.15, null);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        novaParticles(center, 6.0, Particle.ELECTRIC_SPARK, Particle.CRIT, g.rgb());
                        for (LivingEntity e : nearby(center, 6.5, p)) {
                            hit(p, e, 14.0);
                            push(p, e, 1.55, 0.75);
                        }
                    }, 35L);
                }
            }
            case "wraith" -> {
                if (slot == 1) {
                    conceal(p, 90);
                    dash(p, 1.3, 0.15);
                    effect(p, PotionEffectType.SPEED, 80, 1);
                    p.getWorld().spawnParticle(Particle.SOUL, p.getLocation().add(0, 1, 0), 20, 0.35, 0.5, 0.35, 0.02);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    soulTethers.put(p.getUniqueId(), target.getUniqueId());
                    soulTetherUntil.put(p.getUniqueId(), System.currentTimeMillis() + 5000);
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), Particle.SOUL_FIRE_FLAME, 20);
                    effect(p, PotionEffectType.SPEED, 100, 1);
                    potion(target, PotionEffectType.SLOWNESS, 90, 1);
                } else {
                    for (int i = 0; i < 3; i++) {
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            LivingEntity aim = target != null && target.isValid() ? target : lookTarget(p, 20);
                            Location strikeAt = aim != null ? aim.getLocation().add(0, 1, 0) : center.clone().add(0, 1, 0);
                            drawBeam(p.getEyeLocation(), strikeAt, Particle.SOUL_FIRE_FLAME, 16);
                            p.getWorld().spawnParticle(Particle.SOUL, strikeAt, 18, 0.3, 0.4, 0.3, 0.03);
                            for (LivingEntity e : nearby(strikeAt, 3.2, p)) {
                                hit(p, e, 11.0);
                                heal(p, 1.2);
                            }
                        }, i * 10L);
                    }
                }
            }
            case "flora" -> {
                if (slot == 1) {
                    Location at = target == null ? center : target.getLocation();
                    rootSnare(p, at, 3.2, 65);
                    for (LivingEntity e : nearby(at, 3.4, p)) hit(p, e, 6.5);
                } else if (slot == 2) {
                    spawnParticleRing(p.getLocation().add(0, 0.8, 0), 5.5, 28, Particle.HAPPY_VILLAGER);
                    p.getWorld().spawnParticle(Particle.CHERRY_LEAVES, p.getLocation().add(0, 1.2, 0), 25, 2.5, 0.8, 2.5, 0.02);
                    for (Player ally : Bukkit.getOnlinePlayers()) {
                        if (ally.getWorld() == p.getWorld() && ally.getLocation().distance(p.getLocation()) < 7
                            && (ally.equals(p) || isTrusted(p, ally))) heal(ally, 4.0);
                    }
                } else {
                    rootSnare(p, center, 6.0, 80);
                    p.getWorld().spawnParticle(Particle.CHERRY_LEAVES, center.clone().add(0, 1.2, 0), 40, 3.5, 1.2, 3.5, 0.02);
                    for (LivingEntity e : nearby(center, 6.2, p)) {
                        potion(e, PotionEffectType.SLOWNESS, 90, 3);
                        hit(p, e, 13.0);
                    }
                    for (Player ally : Bukkit.getOnlinePlayers()) {
                        if (ally.getWorld() == p.getWorld() && ally.getLocation().distance(center) < 6.5
                            && (ally.equals(p) || isTrusted(p, ally))) heal(ally, 4.5);
                    }
                }
            }
            case "rift" -> {
                if (slot == 1) {
                    Location from = p.getLocation().clone();
                    Vector dir = flatDirection(p);
                    Location to = from.clone().add(dir.multiply(10));
                    for (int i = 0; i < 8 && !to.getBlock().isPassable(); i++) to.subtract(dir.clone().multiply(1));
                    spawnParticleRing(from.add(0, 1, 0), 1.4, 14, Particle.PORTAL);
                    if (safeTeleport(p, to)) {
                        phaseUntil.put(p.getUniqueId(), System.currentTimeMillis() + 800);
                        spawnParticleRing(p.getLocation().add(0, 1, 0), 1.4, 14, Particle.REVERSE_PORTAL);
                    }
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target to swap.", NamedTextColor.GRAY)); return; }
                    Location a = p.getLocation().clone(), b = target.getLocation().clone();
                    if (safeTeleport(p, b)) {
                        target.teleport(a);
                        spawnParticleRing(a.add(0, 1, 0), 1.5, 14, Particle.PORTAL);
                        spawnParticleRing(b.add(0, 1, 0), 1.5, 14, Particle.REVERSE_PORTAL);
                        potion(target, PotionEffectType.SLOWNESS, 60, 1);
                    }
                } else {
                    vortexPull(p, center, 7.5, 9, Particle.PORTAL, Particle.REVERSE_PORTAL, 0.65, 0.15, null);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        novaParticles(center, 6.5, Particle.REVERSE_PORTAL, Particle.PORTAL, g.rgb());
                        for (LivingEntity e : nearby(center, 7.0, p)) {
                            hit(p, e, 14.0);
                            push(p, e, 1.2, 0.6);
                        }
                    }, 40L);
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
                        spawnParticleRing(old.add(0, 1, 0), 1.5, 16, Particle.ENCHANT);
                        spawnParticleRing(p.getLocation().add(0, 1, 0), 1.5, 16, Particle.END_ROD);
                    }
                    effect(p, PotionEffectType.SPEED, 55, 1);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    immobilize(target, 60);
                    potion(target, PotionEffectType.SLOWNESS, 60, 8);
                    potion(target, PotionEffectType.MINING_FATIGUE, 60, 3);
                    spawnParticleRing(target.getLocation().add(0, 1, 0), 1.4, 16, Particle.END_ROD);
                } else {
                    Map<UUID, Location> positions = new HashMap<>();
                    for (LivingEntity e : nearby(center, 8, p)) {
                        positions.put(e.getUniqueId(), e.getLocation().clone());
                        immobilize(e, 80);
                        spawnParticleRing(e.getLocation().add(0, 1, 0), 1.3, 12, Particle.END_ROD);
                    }
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (var entry : positions.entrySet()) {
                            Entity e = Bukkit.getEntity(entry.getKey());
                            if (e instanceof LivingEntity le && le.isValid() && canAffect(p, le)) {
                                Location back = entry.getValue();
                                if (back.getBlock().isPassable() && back.clone().add(0, 1, 0).getBlock().isPassable()) le.teleport(back);
                                hit(p, le, 12.5);
                            }
                        }
                    }, 75L);
                }
            }
            case "prism" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    for (int i = 0; i < 6; i++) {
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            if (!p.isOnline() || !target.isValid()) return;
                            drawBeam(p.getEyeLocation(), target.getEyeLocation(), Particle.END_ROD, 12);
                            hit(p, target, 3.2);
                        }, i * 3L);
                    }
                } else if (slot == 2) {
                    effect(p, PotionEffectType.RESISTANCE, 100, 1);
                    effect(p, PotionEffectType.ABSORPTION, 100, 2);
                    orbitParticles(p, 1.5, 4, 100, Particle.END_ROD);
                    for (LivingEntity e : nearby(p.getLocation(), 3.5, p)) push(p, e, 1.15, 0.35);
                } else {
                    for (int i = 0; i < 7; i++) {
                        double a = i * Math.PI * 2 / 7;
                        Location origin = center.clone().add(Math.cos(a) * 5.0, 2.2, Math.sin(a) * 5.0);
                        drawBeam(origin, center.clone().add(0, 0.6, 0), Particle.END_ROD, 14);
                    }
                    novaParticles(center, 6.0, Particle.END_ROD, Particle.WITCH, g.rgb());
                    for (LivingEntity e : nearby(center, 6.5, p)) hit(p, e, 14.0);
                }
            }
            case "mire" -> {
                if (slot == 1) {
                    projectileRay(p, 14, 0.9, 1.8, Particle.FALLING_DUST, Particle.BUBBLE_POP, 7.5,
                        e -> potion(e, PotionEffectType.SLOWNESS, 70, 2));
                } else if (slot == 2) {
                    vortexPull(p, center, 4.8, 7, Particle.FALLING_DUST, Particle.BUBBLE_POP, 0.55, 0.05, PotionEffectType.SLOWNESS);
                } else {
                    vortexPull(p, center, 7.0, 10, Particle.FALLING_DUST, Particle.BUBBLE_POP, 0.65, 0.05, PotionEffectType.SLOWNESS);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        for (LivingEntity e : nearby(center, 7.0, p)) {
                            hit(p, e, 13.0);
                            e.setVelocity(new Vector(0, -1.1, 0));
                        }
                    }, 45L);
                }
            }
            case "magma" -> {
                if (slot == 1) {
                    projectileRay(p, 14, 0.85, 1.8, Particle.DRIPPING_LAVA, Particle.FLAME, 8.0, e -> {
                        e.setFireTicks(90);
                        potion(e, PotionEffectType.WEAKNESS, 50, 0);
                    });
                } else if (slot == 2) {
                    spinRingPulse(p, center, 4.5, 6, Particle.DRIPPING_LAVA, 11.0, 0.95, 0.5, e -> e.setFireTicks(100));
                } else {
                    for (int i = 0; i < 8; i++) {
                        double a = i * Math.PI / 4;
                        Location vent = center.clone().add(Math.cos(a) * 4.2, 0.2, Math.sin(a) * 4.2);
                        vent.getWorld().spawnParticle(Particle.LAVA, vent, 14, 0.2, 0.9, 0.2, 0.04);
                        vent.getWorld().spawnParticle(Particle.FLAME, vent, 18, 0.2, 0.9, 0.2, 0.04);
                    }
                    novaParticles(center, 6.5, Particle.FLAME, Particle.LAVA, g.rgb());
                    for (LivingEntity e : nearby(center, 6.5, p)) {
                        hit(p, e, 14.0);
                        e.setFireTicks(120);
                        push(p, e, 1.0, 0.95);
                    }
                }
            }
            case "cinder" -> {
                if (slot == 1) {
                    sweepingWave(p, flatDirection(p), 12, 3.5, Particle.ASH, Particle.SMOKE, 7.5, 0.95, 0.2,
                        e -> potion(e, PotionEffectType.BLINDNESS, 50, 0));
                } else if (slot == 2) {
                    conceal(p, 90);
                    dash(p, 1.35, 0.14);
                    effect(p, PotionEffectType.SPEED, 90, 1);
                    p.getWorld().spawnParticle(Particle.ASH, p.getLocation().add(0, 1, 0), 25, 0.4, 0.5, 0.4, 0.02);
                } else {
                    sweepingWave(p, flatDirection(p), 15, 6.5, Particle.WHITE_ASH, Particle.FLAME, 13.0, 1.4, 0.4, e -> {
                        e.setFireTicks(100);
                        potion(e, PotionEffectType.BLINDNESS, 75, 0);
                    });
                }
            }
            case "haze" -> {
                if (slot == 1) {
                    conceal(p, 80);
                    dash(p, 1.2, 0.12);
                    p.getWorld().spawnParticle(Particle.CAMPFIRE_COSY_SMOKE, p.getLocation().add(0, 1, 0), 24, 0.5, 0.5, 0.5, 0.015);
                } else if (slot == 2) {
                    spawnParticleRing(center.clone().add(0, 1, 0), 3.8, 22, Particle.LARGE_SMOKE);
                    safeTeleport(p, p.getLocation().clone().add(flatDirection(p).multiply(-4)));
                    for (LivingEntity e : nearby(center, 4.2, p)) potion(e, PotionEffectType.NAUSEA, 65, 0);
                } else {
                    conceal(p, 120);
                    spawnParticleRing(center.clone().add(0, 1, 0), 6.5, 32, Particle.CAMPFIRE_COSY_SMOKE);
                    p.getWorld().spawnParticle(Particle.LARGE_SMOKE, center.clone().add(0, 1.2, 0), 35, 3.0, 1.0, 3.0, 0.015);
                    for (LivingEntity e : nearby(center, 7.0, p)) {
                        potion(e, PotionEffectType.SLOWNESS, 130, 3);
                        potion(e, PotionEffectType.NAUSEA, 95, 0);
                    }
                }
            }
            case "glacier" -> {
                if (slot == 1) {
                    projectileRay(p, 16, 1.05, 1.5, Particle.SNOWFLAKE, Particle.END_ROD, 7.5,
                        e -> potion(e, PotionEffectType.SLOWNESS, 70, 5));
                } else if (slot == 2) {
                    effect(p, PotionEffectType.RESISTANCE, 90, 3);
                    spawnParticleRing(p.getLocation().add(0, 1, 0), 1.8, 18, Particle.SNOWFLAKE);
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (!p.isOnline() || n++ >= 4) { cancel(); return; }
                            heal(p, 1.5);
                            spawnParticleRing(p.getLocation().add(0, 1, 0), 1.5, 14, Particle.SNOWFLAKE);
                        }
                    }.runTaskTimer(this, 0L, 18L);
                } else {
                    for (LivingEntity e : nearby(center, 7.0, p)) {
                        immobilize(e, 75);
                        spawnParticleRing(e.getLocation().add(0, 1, 0), 1.4, 14, Particle.SNOWFLAKE);
                    }
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        novaParticles(center, 6.5, Particle.SNOWFLAKE, Particle.END_ROD, g.rgb());
                        for (LivingEntity e : nearby(center, 7.0, p)) {
                            hit(p, e, 14.0);
                            push(p, e, 1.2, 0.6);
                        }
                    }, 70L);
                }
            }
            case "crimson" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), Particle.DAMAGE_INDICATOR, 18);
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (n++ >= 5 || !target.isValid()) { cancel(); return; }
                            hit(p, target, 2.4);
                            heal(p, 0.7);
                        }
                    }.runTaskTimer(this, 0L, 10L);
                } else if (slot == 2) {
                    empoweredHits.add(p.getUniqueId());
                    bloodFrenzyUntil.put(p.getUniqueId(), System.currentTimeMillis() + 5000);
                    effect(p, PotionEffectType.REGENERATION, 100, 1);
                    effect(p, PotionEffectType.SPEED, 100, 1);
                    spawnParticleRing(p.getLocation().add(0, 1, 0), 1.5, 16, Particle.DAMAGE_INDICATOR);
                } else {
                    bloodFrenzyUntil.put(p.getUniqueId(), System.currentTimeMillis() + 9000);
                    effect(p, PotionEffectType.STRENGTH, 160, 1);
                    effect(p, PotionEffectType.REGENERATION, 160, 1);
                    novaParticles(p.getLocation(), 7.0, Particle.DAMAGE_INDICATOR, Particle.DRIPPING_WATER, g.rgb());
                    for (LivingEntity e : nearby(p.getLocation(), 7.0, p)) {
                        hit(p, e, 12.5);
                        heal(p, 1.5);
                        potion(e, PotionEffectType.WITHER, 90, 0);
                    }
                }
            }
            case "vapor" -> {
                if (slot == 1) {
                    conceal(p, 65);
                    dash(p, 1.65, 0.15);
                    spawnParticleRing(p.getLocation().add(0, 1, 0), 1.6, 16, Particle.CLOUD);
                } else if (slot == 2) {
                    effect(p, PotionEffectType.RESISTANCE, 100, 1);
                    heal(p, 3.5);
                    p.setFireTicks(0);
                    spawnParticleRing(p.getLocation().add(0, 1, 0), 2.0, 18, Particle.WHITE_ASH);
                } else {
                    conceal(p, 100);
                    effect(p, PotionEffectType.SPEED, 140, 2);
                    spawnParticleRing(center.clone().add(0, 1, 0), 6.5, 30, Particle.CLOUD);
                    for (LivingEntity e : nearby(center, 7.0, p)) {
                        potion(e, PotionEffectType.SLOWNESS, 110, 3);
                        potion(e, PotionEffectType.NAUSEA, 90, 0);
                    }
                }
            }
            case "toxin" -> {
                if (slot == 1) {
                    projectileRay(p, 15, 0.95, 1.8, Particle.ENTITY_EFFECT, Particle.BUBBLE_POP, 7.5, e -> {
                        potion(e, PotionEffectType.POISON, 90, 1);
                        corrodeArmor(e);
                    });
                } else if (slot == 2) {
                    spawnParticleRing(center.clone().add(0, 0.3, 0), 4.5, 24, Particle.ENTITY_EFFECT);
                    for (LivingEntity e : nearby(center, 4.8, p)) {
                        potion(e, PotionEffectType.POISON, 100, 1);
                        potion(e, PotionEffectType.WEAKNESS, 80, 0);
                        hit(p, e, 6.5);
                    }
                } else {
                    novaParticles(center, 7.0, Particle.ENTITY_EFFECT, Particle.BUBBLE_POP, g.rgb());
                    for (LivingEntity e : nearby(center, 7.0, p)) {
                        potion(e, PotionEffectType.POISON, 140, 2);
                        potion(e, PotionEffectType.WEAKNESS, 110, 1);
                        hit(p, e, 14.0);
                    }
                }
            }
            case "phantom" -> {
                if (slot == 1) {
                    spawnParticleRing(p.getLocation().add(0, 1, 0), 4.2, 22, Particle.WITCH);
                    for (LivingEntity e : nearby(p.getLocation(), 4.4, p)) {
                        hit(p, e, 6.5);
                        push(p, e, 1.15, 0.6);
                        potion(e, PotionEffectType.NAUSEA, 55, 0);
                    }
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    immobilize(target, 70);
                    potion(target, PotionEffectType.DARKNESS, 85, 0);
                    potion(target, PotionEffectType.SLOWNESS, 85, 6);
                    spawnParticleRing(target.getLocation().add(0, 1, 0), 1.5, 16, Particle.WITCH);
                    hit(p, target, 8.0);
                } else {
                    for (LivingEntity e : nearby(center, 7.5, p)) {
                        immobilize(e, 75);
                        potion(e, PotionEffectType.DARKNESS, 90, 0);
                        potion(e, PotionEffectType.SLOWNESS, 90, 5);
                        spawnParticleRing(e.getLocation().add(0, 1, 0), 1.5, 14, Particle.WITCH);
                    }
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        novaParticles(center, 7.0, Particle.WITCH, Particle.ENCHANT, g.rgb());
                        for (LivingEntity e : nearby(center, 7.5, p)) {
                            hit(p, e, 14.0);
                            push(p, e, 1.15, 0.5);
                        }
                    }, 70L);
                }
            }
            case "volt" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    List<LivingEntity> chain = new ArrayList<>();
                    chain.add(target);
                    LivingEntity last = target;
                    for (int i = 0; i < 2; i++) {
                        Location from = last.getLocation();
                        LivingEntity next = nearby(from, 5.5, p).stream()
                            .filter(e -> !chain.contains(e))
                            .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(from)))
                            .orElse(null);
                        if (next != null) { chain.add(next); last = next; }
                    }
                    Location from = p.getEyeLocation();
                    for (LivingEntity e : chain) {
                        drawBeam(from, e.getEyeLocation(), Particle.ELECTRIC_SPARK, 14);
                        p.getWorld().strikeLightningEffect(e.getLocation());
                        hit(p, e, 8.0);
                        potion(e, PotionEffectType.SLOWNESS, 55, 2);
                        from = e.getEyeLocation();
                    }
                } else if (slot == 2) {
                    Location from = p.getEyeLocation().clone();
                    Vector dir = from.getDirection().normalize();
                    Location end = from.clone().add(dir.multiply(18));
                    drawBeam(from, end, Particle.ELECTRIC_SPARK, 42);
                    for (LivingEntity e : lineTargets(p, dir, 18, 1.25)) {
                        hit(p, e, 12.0);
                        potion(e, PotionEffectType.SLOWNESS, 70, 2);
                        push(p, e, 0.6, 0.25);
                    }
                } else {
                    for (int i = 0; i < 7; i++) {
                        final int idx = i;
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            double a = idx * Math.PI * 2 / 7;
                            Location at = center.clone().add(Math.cos(a) * 5.0, 0, Math.sin(a) * 5.0);
                            p.getWorld().strikeLightningEffect(at);
                            drawBeam(at.clone().add(0, 8, 0), at, Particle.ELECTRIC_SPARK, 16);
                            for (LivingEntity e : nearby(at, 2.8, p)) {
                                hit(p, e, 12.0);
                                push(p, e, 0.9, 0.6);
                            }
                        }, idx * 5L);
                    }
                }
            }
            case "orbit" -> {
                if (slot == 1) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    if (!canAffect(p, target)) return;
                    target.setVelocity(new Vector(0, 1.45, 0));
                    spawnParticleRing(target.getLocation().add(0, 1, 0), 1.5, 16, Particle.REVERSE_PORTAL);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        if (target.isValid()) {
                            target.setVelocity(new Vector(0, -1.85, 0));
                            hit(p, target, 13.0);
                        }
                    }, 24L);
                } else if (slot == 2) {
                    vortexPull(p, p.getLocation(), 6.5, 7, Particle.REVERSE_PORTAL, Particle.PORTAL, 0.85, 0.25, null);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        novaParticles(p.getLocation(), 6.5, Particle.PORTAL, Particle.REVERSE_PORTAL, g.rgb());
                        for (LivingEntity e : nearby(p.getLocation(), 7.0, p)) {
                            push(p, e, 1.85, 0.6);
                            hit(p, e, 7.5);
                        }
                    }, 55L);
                } else {
                    vortexPull(p, center, 8.5, 9, Particle.REVERSE_PORTAL, Particle.PORTAL, 0.75, 0.2, null);
                    Bukkit.getScheduler().runTaskLater(this, () -> {
                        novaParticles(center, 7.5, Particle.REVERSE_PORTAL, Particle.PORTAL, g.rgb());
                        for (LivingEntity e : nearby(center, 8.0, p)) {
                            hit(p, e, 14.5);
                            push(p, e, 1.3, 0.65);
                        }
                    }, 40L);
                }
            }
            case "eclipse" -> {
                if (slot == 1) {
                    conceal(p, 90);
                    dash(p, 1.45, 0.15);
                    effect(p, PotionEffectType.SPEED, 100, 2);
                    p.getWorld().spawnParticle(Particle.SQUID_INK, p.getLocation().add(0, 1, 0), 24, 0.35, 0.5, 0.35, 0.02);
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    immobilize(target, 75);
                    potion(target, PotionEffectType.DARKNESS, 90, 0);
                    potion(target, PotionEffectType.SLOWNESS, 90, 6);
                    spawnParticleRing(target.getLocation().add(0, 1, 0), 1.5, 16, Particle.SQUID_INK);
                    hit(p, target, 8.0);
                } else {
                    List<LivingEntity> victims = nearby(p, 11).stream()
                        .sorted(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation())))
                        .limit(4).toList();
                    spawnParticleRing(center.clone().add(0, 1, 0), 6.5, 28, Particle.SQUID_INK);
                    for (int i = 0; i < victims.size(); i++) {
                        LivingEntity e = victims.get(i);
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            if (!e.isValid() || !canAffect(p, e)) return;
                            Location behind = e.getLocation().clone().subtract(e.getLocation().getDirection().multiply(1.2));
                            safeTeleport(p, behind);
                            hit(p, e, 14.0);
                            potion(e, PotionEffectType.DARKNESS, 65, 0);
                            spawnParticleRing(e.getLocation().add(0, 1, 0), 1.3, 12, Particle.SQUID_INK);
                        }, i * 8L);
                    }
                }
            }
            case "echo" -> {
                if (slot == 1) {
                    sweepingWave(p, flatDirection(p), 15, 3.5, Particle.SONIC_BOOM, Particle.END_ROD, 9.5, 1.1, 0.25,
                        e -> potion(e, PotionEffectType.WEAKNESS, 65, 0));
                } else if (slot == 2) {
                    spawnParticleRing(p.getLocation().add(0, 1, 0), 5.8, 28, Particle.SONIC_BOOM);
                    for (LivingEntity e : nearby(p.getLocation(), 6.2, p)) {
                        hit(p, e, 7.5);
                        push(p, e, 1.8, 0.55);
                        potion(e, PotionEffectType.WEAKNESS, 65, 0);
                    }
                    for (Entity e : p.getNearbyEntities(7, 5, 7)) {
                        if (e instanceof Projectile proj) proj.setVelocity(proj.getVelocity().multiply(-1.25));
                    }
                } else {
                    for (int i = 0; i < 4; i++) {
                        final int n = i;
                        Bukkit.getScheduler().runTaskLater(this, () -> {
                            double radius = 2.5 + n * 1.8;
                            spawnParticleRing(p.getLocation().add(0, 0.6, 0), radius, 22 + n * 6, Particle.SONIC_BOOM);
                            for (LivingEntity e : nearby(p.getLocation(), radius + 1.0, p)) {
                                double dist = e.getLocation().distance(p.getLocation());
                                if (Math.abs(dist - radius) < 1.35) {
                                    hit(p, e, n == 3 ? 14.0 : 2.5);
                                    push(p, e, 0.75, 0.35);
                                }
                            }
                        }, i * 10L);
                    }
                }
            }
            case "decay" -> {
                if (slot == 1) {
                    spawnParticleRing(p.getLocation().add(0, 0.6, 0), 4.5, 24, Particle.SPORE_BLOSSOM_AIR);
                    for (LivingEntity e : nearby(p.getLocation(), 4.8, p)) {
                        potion(e, PotionEffectType.WITHER, 90, 0);
                        potion(e, PotionEffectType.SLOWNESS, 65, 1);
                        hit(p, e, 6.5);
                    }
                } else if (slot == 2) {
                    if (target == null) { p.sendActionBar(Component.text("Aim at a target.", NamedTextColor.GRAY)); return; }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), Particle.ASH, 16);
                    new BukkitRunnable() {
                        int n = 0;
                        @Override public void run() {
                            if (n++ >= 5 || !target.isValid()) { cancel(); return; }
                            hit(p, target, 2.6);
                            heal(p, 0.85);
                        }
                    }.runTaskTimer(this, 0L, 12L);
                    potion(target, PotionEffectType.WITHER, 110, 0);
                } else {
                    novaParticles(center, 6.5, Particle.SPORE_BLOSSOM_AIR, Particle.ASH, g.rgb());
                    for (LivingEntity e : nearby(center, 6.8, p)) {
                        potion(e, PotionEffectType.WITHER, 140, 1);
                        potion(e, PotionEffectType.WEAKNESS, 100, 1);
                        hit(p, e, 14.0);
                    }
                }
            }
            default -> { }
        }
    }

    @FunctionalInterface
    private interface TargetEffect {
        void apply(LivingEntity target);
    }

    private void helixDashTrail(Player owner, Vector dir, int steps, Particle primary, Particle secondary,
                                double damage, double knockback, double lift, TargetEffect extra) {
        Vector flat = dir.clone().setY(0).normalize();
        Vector right = new Vector(-flat.getZ(), 0, flat.getX());
        Location origin = owner.getLocation().clone().add(0, 0.9, 0);
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int i = 0;
            @Override public void run() {
                if (!owner.isOnline() || i >= steps) { cancel(); return; }
                Location at = origin.clone().add(flat.clone().multiply(i));
                double angle = i * 0.85;
                Vector offset = right.clone().multiply(Math.cos(angle) * 0.85).add(new Vector(0, Math.sin(angle) * 0.55, 0));
                at.getWorld().spawnParticle(primary, at.clone().add(offset), 4, 0.12, 0.12, 0.12, 0.02);
                at.getWorld().spawnParticle(secondary, at.clone().subtract(offset), 3, 0.1, 0.1, 0.1, 0.01);
                for (LivingEntity e : nearby(at, 1.8, owner)) {
                    if (hit.add(e.getUniqueId())) {
                        hit(owner, e, damage);
                        push(owner, e, knockback, lift);
                        if (extra != null) extra.apply(e);
                    }
                }
                i++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void sweepingWave(Player owner, Vector dir, int length, double width, Particle primary, Particle secondary,
                              double damage, double knockback, double lift, TargetEffect extra) {
        Vector forward = dir.clone().setY(0).normalize();
        Vector right = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = owner.getLocation().clone().add(0, 0.9, 0);
        Set<UUID> hit = new HashSet<>();
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (!owner.isOnline() || step >= length) { cancel(); return; }
                Location front = origin.clone().add(forward.clone().multiply(step + 1));
                int points = Math.max(6, (int) (width * 3));
                for (int pIdx = 0; pIdx <= points; pIdx++) {
                    double t = (pIdx / (double) points - 0.5) * width;
                    Location pt = front.clone().add(right.clone().multiply(t)).add(0, Math.sin(pIdx * 0.6) * 0.25, 0);
                    pt.getWorld().spawnParticle(primary, pt, 2, 0.08, 0.15, 0.08, 0.02);
                    if (pIdx % 2 == 0) pt.getWorld().spawnParticle(secondary, pt, 1, 0.05, 0.05, 0.05, 0.01);
                }
                for (LivingEntity e : nearby(front, width * 0.55 + 1.0, owner)) {
                    if (hit.add(e.getUniqueId())) {
                        hit(owner, e, damage);
                        push(owner, e, knockback, lift);
                        if (extra != null) extra.apply(e);
                    }
                }
                step++;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void projectileRay(Player owner, double range, double speed, double radius,
                               Particle primary, Particle secondary, double damage, TargetEffect extra) {
        Location start = owner.getEyeLocation().clone().add(owner.getEyeLocation().getDirection().multiply(1.1));
        Vector dir = owner.getEyeLocation().getDirection().normalize();
        new BukkitRunnable() {
            double travelled = 0;
            @Override public void run() {
                if (!owner.isOnline() || travelled >= range) { cancel(); return; }
                Location next = start.clone().add(dir.clone().multiply(travelled));
                if (!next.getBlock().isPassable()) {
                    next.getWorld().spawnParticle(secondary, next, 12, 0.2, 0.2, 0.2, 0.03);
                    cancel();
                    return;
                }
                next.getWorld().spawnParticle(primary, next, 4, 0.08, 0.08, 0.08, 0.01);
                next.getWorld().spawnParticle(secondary, next, 2, 0.05, 0.05, 0.05, 0.01);
                for (LivingEntity target : nearby(next, radius, owner)) {
                    hit(owner, target, damage);
                    push(owner, target, 0.75, 0.25);
                    if (extra != null) extra.apply(target);
                    target.getWorld().spawnParticle(secondary, target.getLocation().add(0, 1, 0), 14, 0.25, 0.3, 0.25, 0.03);
                    cancel();
                    return;
                }
                travelled += speed;
            }
        }.runTaskTimer(this, 0L, 1L);
    }

    private void vortexPull(Player owner, Location center, double radius, int pulses,
                            Particle primary, Particle secondary, double pullStrength, double lift, PotionEffectType slow) {
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (!owner.isOnline() || step >= pulses) { cancel(); return; }
                double r = Math.max(1.0, radius - step * (radius / (pulses + 1.0)));
                spawnParticleRing(center.clone().add(0, 0.6 + step * 0.12, 0), r, 24, primary);
                spawnParticleRing(center.clone().add(0, 1.3 + step * 0.15, 0), r * 0.65, 14, secondary);
                for (LivingEntity e : nearby(center, radius + 1.0, owner)) {
                    pullTo(owner, center, e, pullStrength, lift);
                    if (slow != null) potion(e, slow, 35, 1);
                }
                step++;
            }
        }.runTaskTimer(this, 0L, 4L);
    }

    private void spinRingPulse(Player owner, Location center, double radius, int pulses, Particle particle,
                               double damage, double pushForce, double lift, TargetEffect extra) {
        new BukkitRunnable() {
            int step = 0;
            @Override public void run() {
                if (!owner.isOnline() || step >= pulses) { cancel(); return; }
                int pts = 24;
                for (int i = 0; i < pts; i++) {
                    double a = i * Math.PI * 2 / pts + step * 0.35;
                    Location at = center.clone().add(Math.cos(a) * radius, 0.5, Math.sin(a) * radius);
                    at.getWorld().spawnParticle(particle, at, 2, 0.06, 0.08, 0.06, 0.01);
                }
                for (LivingEntity e : nearby(center, radius + 0.6, owner)) {
                    hit(owner, e, damage / pulses);
                    push(owner, e, pushForce, lift);
                    if (extra != null) extra.apply(e);
                }
                step++;
            }
        }.runTaskTimer(this, 0L, 5L);
    }

    private void orbitParticles(Player owner, double radius, int count, int durationTicks, Particle particle) {
        new BukkitRunnable() {
            int age = 0;
            @Override public void run() {
                if (!owner.isOnline() || age >= durationTicks) { cancel(); return; }
                Location base = owner.getLocation().add(0, 1.0, 0);
                for (int i = 0; i < count; i++) {
                    double a = age * 0.25 + i * Math.PI * 2 / count;
                    Location at = base.clone().add(Math.cos(a) * radius, Math.sin(a * 2) * 0.25, Math.sin(a) * radius);
                    at.getWorld().spawnParticle(particle, at, 2, 0.04, 0.04, 0.04, 0.01);
                }
                age += 2;
            }
        }.runTaskTimer(this, 0L, 2L);
    }

    private void novaParticles(Location center, double radius, Particle primary, Particle secondary, int rgb) {
        spawnParticleRing(center.clone().add(0, 0.4, 0), radius, 32, primary);
        spawnParticleRing(center.clone().add(0, 1.0, 0), radius * 0.6, 20, secondary);
        spawnDust(center.clone().add(0, 0.8, 0), rgb, 1.3f);
    }

    private void spawnParticleRing(Location center, double radius, int points, Particle particle) {
        if (center.getWorld() == null) return;
        for (int i = 0; i < points; i++) {
            double a = Math.PI * 2 * i / points;
            Location at = center.clone().add(Math.cos(a) * radius, 0, Math.sin(a) * radius);
            if (particle == Particle.BLOCK) {
                center.getWorld().spawnParticle(particle, at, 3, 0.12, 0.12, 0.12, Material.STONE.createBlockData());
            } else {
                center.getWorld().spawnParticle(particle, at, 1, 0.04, 0.04, 0.04, 0.01);
            }
        }
    }

    private void spawnDust(Location at, int rgb, float size) {
        if (at.getWorld() == null) return;
        at.getWorld().spawnParticle(Particle.DUST, at, 1, 0.05, 0.05, 0.05, 0, new Particle.DustOptions(Color.fromRGB(rgb), size));
    }

    private void drawBeam(Location start, Location end, Particle particle, int points) {
        if (start.getWorld() != end.getWorld()) return;
        Vector delta = end.toVector().subtract(start.toVector());
        double len = delta.length();
        if (len < 0.1) return;
        Vector dir = delta.normalize();
        for (int i = 0; i <= points; i++) {
            Location pt = start.clone().add(dir.clone().multiply(len * i / points));
            pt.getWorld().spawnParticle(particle, pt, 1, 0.03, 0.03, 0.03, 0.005);
        }
    }

    private void drawArc(Player p, double length, double width, Particle particle) {
        Vector forward = flatDirection(p), right = new Vector(-forward.getZ(), 0, forward.getX());
        Location origin = p.getLocation().clone().add(0, 1.0, 0);
        for (int i = 0; i <= 18; i++) {
            double t = i / 18.0;
            double angle = Math.PI * t;
            Vector offset = forward.clone().multiply(Math.sin(angle) * length * 0.5).add(right.clone().multiply(Math.cos(angle) * width));
            origin.getWorld().spawnParticle(particle, origin.clone().add(offset), 1, 0.03, 0.03, 0.03, 0.01);
        }
    }

    private void rootSnare(Player p, Location center, double radius, int durationTicks) {
        spawnParticleRing(center.clone().add(0, 0.25, 0), radius, 22, Particle.CHERRY_LEAVES);
        spawnParticleRing(center.clone().add(0, 0.85, 0), radius * 0.85, 14, Particle.HAPPY_VILLAGER);
        for (LivingEntity e : nearby(center, radius, p)) immobilize(e, durationTicks);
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
        double minNormal = Math.max(1.0, getConfig().getDouble("combat.min-normal-hit-health", 4.0));
        double maxSingle = Math.max(minNormal, getConfig().getDouble("combat.max-single-hit-health", 9.5));
        double desired = Math.max(budget >= 4.5 ? minNormal : 0.75, Math.min(maxSingle, budget * 0.75));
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

    private Vector flatDirection(Player p) {
        Vector v = p.getLocation().getDirection().clone();
        v.setY(0);
        if (v.lengthSquared() < 0.01) v = new Vector(0, 0, 1);
        return v.normalize();
    }

    private boolean safeTeleport(Player p, Location to) {
        Location feet = to.clone();
        feet.setYaw(p.getLocation().getYaw());
        feet.setPitch(p.getLocation().getPitch());
        if (!feet.getBlock().isPassable() || !feet.clone().add(0, 1, 0).getBlock().isPassable()) return false;
        return p.teleport(feet);
    }

    private void immobilize(LivingEntity entity, int durationTicks) {
        if (entity == null || !entity.isValid()) return;
        entity.setVelocity(new Vector(0, 0, 0));
        if (entity instanceof Player player) {
            movementLockUntil.merge(player.getUniqueId(), System.currentTimeMillis() + durationTicks * 50L, Math::max);
        } else {
            potion(entity, PotionEffectType.SLOWNESS, durationTicks, 8);
        }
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

    private void play(Player p, String sound, float volume, float pitch) {
        p.playSound(p.getLocation(), sound, SoundCategory.PLAYERS, volume, pitch);
    }

    private boolean trustCommand(CommandSender sender, String[] args, boolean list) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (list) {
            List<String> names = getConfig().getStringList("trusted." + p.getUniqueId());
            if (names.isEmpty()) { p.sendMessage(Component.text("No trusted players.", NamedTextColor.GRAY)); return true; }
            List<String> resolved = new ArrayList<>();
            for (String id : names) {
                try {
                    String name = Bukkit.getOfflinePlayer(UUID.fromString(id)).getName();
                    resolved.add(name == null ? id : name);
                } catch (IllegalArgumentException ignored) { }
            }
            p.sendMessage(Component.text("Trusted: ", NamedTextColor.GREEN).append(Component.text(String.join(", ", resolved), NamedTextColor.GRAY)));
            return true;
        }
        if (args.length != 1) { p.sendMessage(Component.text("Usage: /trust <player>", NamedTextColor.GRAY)); return true; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            p.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
            return true;
        }
        if (target.getUniqueId().equals(p.getUniqueId())) {
            p.sendMessage(Component.text("You cannot trust yourself.", NamedTextColor.RED));
            return true;
        }
        List<String> ids = new ArrayList<>(getConfig().getStringList("trusted." + p.getUniqueId()));
        if (ids.contains(target.getUniqueId().toString())) {
            p.sendMessage(Component.text(target.getName() + " is already trusted.", NamedTextColor.GRAY));
            return true;
        }
        ids.add(target.getUniqueId().toString());
        getConfig().set("trusted." + p.getUniqueId(), ids);
        saveConfig();
        p.sendMessage(Component.text("Trusted " + target.getName() + ".", NamedTextColor.GREEN));
        return true;
    }

    private boolean untrustCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (args.length != 1) { p.sendMessage(Component.text("Usage: /untrust <player>", NamedTextColor.GRAY)); return true; }
        OfflinePlayer target = Bukkit.getOfflinePlayer(args[0]);
        if (target.getName() == null || (!target.hasPlayedBefore() && !target.isOnline())) {
            p.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
            return true;
        }
        List<String> ids = new ArrayList<>(getConfig().getStringList("trusted." + p.getUniqueId()));
        if (!ids.remove(target.getUniqueId().toString())) {
            p.sendMessage(Component.text(target.getName() + " is not trusted.", NamedTextColor.GRAY));
            return true;
        }
        getConfig().set("trusted." + p.getUniqueId(), ids);
        saveConfig();
        p.sendMessage(Component.text("Removed " + target.getName() + ".", NamedTextColor.GREEN));
        return true;
    }

    private boolean toggleCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
        if (args.length != 1 || !args[0].equalsIgnoreCase("ability")) {
            p.sendMessage(Component.text("Usage: /toggle ability", NamedTextColor.GRAY));
            return true;
        }
        if (abilityChatEnabled.remove(p.getUniqueId())) {
            p.sendMessage(Component.text("Ability chat notices: off", NamedTextColor.GRAY));
        } else {
            abilityChatEnabled.add(p.getUniqueId());
            p.sendMessage(Component.text("Ability chat notices: on", NamedTextColor.GREEN));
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
            ? Component.text(p.getName(), NamedTextColor.LIGHT_PURPLE)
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
            return false;
        }
    }

    private void restoreAllTemporaryBlocks() {
        for (Map.Entry<Location, TemporaryBlock> entry : new ArrayList<>(temporaryBlocks.entrySet())) {
            if (entry.getKey().getWorld() != null && entry.getKey().getBlock().getType() == entry.getValue().placed()) {
                entry.getValue().original().update(true, false);
            }
        }
        temporaryBlocks.clear();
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
            }
            if (state.id().equals("magma") && guardUntil.getOrDefault(id, 0L) > now && event instanceof EntityDamageByEntityEvent by) {
                Entity attacker = by.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living) living.setFireTicks(65);
            }
            if (state.id().equals("mire") && event instanceof EntityDamageByEntityEvent by) {
                Entity attacker = by.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living && passiveReady(victim, "mire-silt", 9000L)) {
                    living.setVelocity(living.getVelocity().multiply(0.72));
                }
            }
            if (state.id().equals("haze") && victim.isSneaking() && passiveReady(victim, "haze-slip", 15000L)) {
                conceal(victim, 38);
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
                effect(victim, PotionEffectType.SPEED, 45, 0);
            }
            if (state.id().equals("prism") && event instanceof EntityDamageByEntityEvent by
                && by.getDamager() instanceof Projectile projectile && now >= prismDeflectReady.getOrDefault(id, 0L)) {
                prismDeflectReady.put(id, now + 22000);
                event.setCancelled(true);
                projectile.setVelocity(projectile.getVelocity().multiply(-0.75));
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
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPearlTeleport(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;
        GemState state = activeGem(event.getPlayer());
        if (state == null || !state.id().equals("rift") || state.pristine() == -3) return;
        effect(event.getPlayer(), PotionEffectType.SPEED, 35, 0);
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
        }
        if (state.id().equals("chrono") && passiveReady(source, "chrono-theft", 10000L)) {
            long now = System.currentTimeMillis();
            cooldownUntil.replaceAll((key, until) -> key.startsWith(id + ":") ? Math.max(now, until - 4000L) : until);
            source.sendActionBar(Component.text("-4s cooldowns", NamedTextColor.GOLD));
        }
        if (state.id().equals("toxin") && passiveReady(source, "toxin-venom", 8500L)) {
            potion(target, PotionEffectType.POISON, 45, 0);
        }
        if (state.id().equals("decay") && passiveReady(source, "decay-mark", 10000L)) {
            potion(target, PotionEffectType.WITHER, 50, 0);
        }
        if (state.id().equals("volt") && source.getWorld().hasStorm() && passiveReady(source, "volt-charge", 12000L)) {
            event.setDamage(event.getDamage() + 1.0);
            source.getWorld().strikeLightningEffect(target.getLocation());
        }
        if (state.id().equals("eclipse") && passiveReady(source, "eclipse-strike", 10000L)) {
            long time = source.getWorld().getTime();
            if ((time >= 13000 && time <= 23000) || source.getLocation().getBlock().getLightLevel() <= 4) {
                event.setDamage(event.getDamage() + 1.5);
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
            case 3 -> "Perfect";
            case 2 -> "Pristine";
            case 1 -> "Polished";
            case 0 -> "Normal";
            case -1 -> "Cracked";
            case -2 -> "Heavily Cracked";
            default -> "Broken";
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
