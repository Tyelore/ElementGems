package com.elementalgems;

import net.kyori.adventure.text.Component;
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

/**
 * ElementGems — a 24-element, offhand-bound Paper 26.1.2 gem system.
 * Gem state lives on the actual item. No ItemDisplay or floating item entities are used.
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

    private static final List<Gem> GEMS = List.of(
        gem("tide", "Tide", 0x25DFFF, "◈", "FALLING_WATER", "SPLASH",
            a("Riptide Dash", "Surge forward inside a curling water current. The wake clips enemies along your route and bursts into a splash on impact.", "➤", 11),
            a("Whirlpool Trap", "Mark the ground ahead. A spiralling pool drags nearby enemies toward its eye, slowing their movement and swings.", "◎", 17),
            a("Tsunami Surge", "Call a broad wall of water that rolls across the battlefield, sweeping enemies away and extinguishing fire on its path.", "🌊", 66),
            "Undertow", "Swimming grants a short burst of Dolphin's Grace; water never slows your movement.",
            "minecraft:entity.dolphin.splash", "minecraft:block.conduit.activate", "minecraft:entity.ender_dragon.flap"),
        gem("gale", "Gale", 0xEAF7FF, "✧", "CLOUD", "SMALL_GUST",
            a("Gale Vault", "A compressed updraft launches you high while a pressure ring deflects nearby arrows and tridents.", "⬆", 12),
            a("Vacuum Slash", "Snap your arm forward and send a crescent of compressed air through a long, narrow lane. The blade hits through shield guard.", "⌁", 16),
            a("Eye of the Tempest", "A towering cyclone forms around your target area, lifting enemies in repeated spirals before a final downward burst.", "⟲", 68),
            "Featherfall", "Fall damage is reduced. A clean landing releases a small gust beneath your boots.",
            "minecraft:entity.phantom.flap", "minecraft:entity.player.attack.sweep", "minecraft:entity.warden.sonic_boom"),
        gem("terra", "Terra", 0x7B673F, "▲", "BLOCK", "HAPPY_VILLAGER",
            a("Boulder Toss", "Rip a chunk of stone from the earth and hurl it down your crosshair. It bursts into rock fragments on impact.", "◆", 13),
            a("Stonewall", "Raise a broad, temporary-looking wall of stone debris in front of you. The rising wall knocks back anyone caught in its face.", "▥", 19),
            a("Tectonic Cataclysm", "Cracks race outward from your feet in a jagged fault line. The shock front erupts beneath nearby enemies and launches them skyward.", "⛰", 72),
            "Rooted", "Standing on solid ground makes you harder to knock back.",
            "minecraft:block.stone.hit", "minecraft:block.deepslate.break", "minecraft:entity.generic.explode"),
        gem("pyre", "Pyre", 0xFF6A16, "♨", "FLAME", "LAVA",
            a("Flame Lash", "A hooked ribbon of fire whips across a wide forward arc, scorching every enemy it catches.", "〰", 12),
            a("Cinder Dash", "Become a streak of flame and carve a short, curved path through the fight, leaving a burning wake behind you.", "➤", 16),
            a("Supernova", "A bright core gathers above your hand before detonating into a circular sunburst. The blast leaves a harmless soul-fire crown on the ground.", "✹", 70),
            "Kindled", "Fire and lava damage are reduced, and burning is extinguished sooner.",
            "minecraft:item.firecharge.use", "minecraft:entity.blaze.shoot", "minecraft:entity.generic.explode"),
        gem("alloy", "Alloy", 0xC7D1D8, "◇", "CRIT", "ELECTRIC_SPARK",
            a("Ironclad Guard", "Lock into a metallic guard for several seconds. The first incoming melee strike is softened and partially reflected.", "▣", 18),
            a("Shrapnel Shot", "Fire a fan of spinning metal shards. Close targets are peppered by several fast impacts.", "✣", 14),
            a("Magnetic Storm", "A magnetic pulse drags enemies toward you, disrupts their shield timing, then slams them down with a crushing metal burst.", "⛓", 72),
            "Tempered", "Incoming melee damage is slightly reduced while your gem is in the offhand.",
            "minecraft:block.anvil.land", "minecraft:item.trident.throw", "minecraft:block.beacon.activate"),
        gem("wraith", "Wraith", 0x48D9D0, "☽", "SOUL_FIRE_FLAME", "SOUL",
            a("Soul Tether", "Bind the nearest enemy with a spectral thread. A portion of damage you suffer is echoed back to the tethered target.", "⌁", 16),
            a("Astral Phase", "Slip out of the physical world for a brief instant, becoming untouchable while soul wisps mark your last position.", "◌", 22),
            a("Phantom Legion", "Three spectral hunting wisps pursue nearby enemies in succession. Each strike steals a small amount of vitality for you.", "☠", 74),
            "Afterimage", "After taking a heavy hit, a faint soul wisp flashes at your feet. The effect has an internal cooldown.",
            "minecraft:entity.allay.ambient_with_item", "minecraft:entity.ghast.scream", "minecraft:entity.evoker.prepare_summon"),
        gem("flora", "Flora", 0xF58BCB, "❀", "CHERRY_LEAVES", "HAPPY_VILLAGER",
            a("Thorn Whip", "A thorned vine lashes toward your crosshair, snaring the first enemy and yanking them toward you.", "❧", 13),
            a("Overgrowth Snare", "Roots burst from the ground beneath your target. The brambles pin their feet and punish attempts to jump away.", "♧", 18),
            a("Wrath of the Wild", "A luminous bloom spreads over the arena, restoring nearby allies while vines lash and bind every enemy inside.", "✿", 68),
            "Green Heart", "Standing on grass, moss or rooted dirt slowly restores a small amount of health.",
            "minecraft:block.azalea.break", "minecraft:block.roots.place", "minecraft:block.beehive.shear"),
        gem("rift", "Rift", 0x9C42E8, "⟡", "PORTAL", "REVERSE_PORTAL",
            a("Rift Blink", "Fold space and reappear up to twelve blocks along your sightline. A violet fracture remains at both endpoints.", "⟡", 13),
            a("Spatial Swap", "Tag the enemy under your crosshair and exchange positions in a snapping flash of purple light.", "⇄", 20),
            a("Dimensional Collapse", "Open a miniature void well that pulls enemies and loose projectiles inward before bursting them out in a violent rift pulse.", "◉", 76),
            "Riftwalker", "Ender pearl teleportation has a shorter recovery and does not inflict teleport damage.",
            "minecraft:block.portal.travel", "minecraft:entity.enderman.teleport", "minecraft:entity.warden.sonic_boom"),
        gem("chrono", "Chrono", 0xE7C65B, "◷", "ENCHANT", "END_ROD",
            a("Chrono Rewind", "Rewind to your position and health from roughly four seconds ago. The return is marked by a gold-cyan clock ring.", "↶", 24),
            a("Temporal Slow", "Send a time fracture toward your target. Their movement and attack rhythm are heavily slowed for a short window.", "⌛", 17),
            a("Stasis Dome", "Raise a wide temporal bubble. Enemies inside are held in place while you remain free to move and strike.", "◷", 78),
            "Second Hand", "Negative potion effects on you have a slightly shorter duration.",
            "minecraft:block.note_block.chime", "minecraft:block.amethyst_block.chime", "minecraft:block.conduit.deactivate"),
        gem("prism", "Prism", 0xD77BFF, "✧", "END_ROD", "WITCH",
            a("Prism Volley", "Launch a fan of five refracting crystal shards. Each shard bends toward the enemy you are aiming at.", "✦", 14),
            a("Geode Barrier", "A faceted crystal shell absorbs a heavy hit. When it breaks, sharp amethyst sparks burst outward around you.", "⬡", 22),
            a("Cataclysmic Shatter", "Crystal spires erupt in a chain around the battlefield. Each spire flashes, then detonates in a piercing shard burst.", "✧", 76),
            "Refraction", "The first projectile that nearly hits you has a small chance to be deflected; a prism glint signals the trigger.",
            "minecraft:block.amethyst_block.break", "minecraft:block.glass.break", "minecraft:entity.ender_dragon.growl"),
        gem("mire", "Mire", 0x60452E, "◍", "FALLING_DUST", "BUBBLE",
            a("Mire Splash", "Hurl a heavy glob of animated mud at your target. It splatters on impact, obscuring sight and slowing movement.", "●", 13),
            a("Bog Slide", "Drop low and skim across the ground on a slick trail of mud. Enemies crossing the trail are dragged down by the mire.", "〰", 17),
            a("Quagmire Pit", "Turn a wide patch of ground into a sinking bog. Enemies are tugged toward its center and repeatedly dragged downward.", "◉", 72),
            "Bogborn", "Slowness effects are less effective against you.",
            "minecraft:block.mud.place", "minecraft:block.bubble_column.upwards_ambient", "minecraft:entity.slime.squish"),
        gem("magma", "Magma", 0xFF5A12, "♨", "DRIPPING_LAVA", "SMOKE",
            a("Magma Lob", "Launch a molten orb that bursts into a ring of ember particles and scorches the impact zone.", "●", 14),
            a("Obsidian Skin", "Lava hardens across your body, granting fire protection and burning enemies who strike you in melee.", "⬟", 22),
            a("Volcanic Eruption", "A ring of molten cracks races across the ground. Several magma geysers burst upward beneath nearby enemies.", "▲", 76),
            "Basalt Blood", "Fire damage is reduced and lava contact grants a brief resistance pulse.",
            "minecraft:block.lava.pop", "minecraft:item.firecharge.use", "minecraft:entity.generic.explode"),
        gem("cinder", "Cinder", 0xA6A6A6, "☄", "ASH", "WHITE_ASH",
            a("Cinder Blind", "Blast a sharp cone of hot ash forward, clouding enemy vision and stripping away momentum.", "☄", 14),
            a("Ember Step", "Vanish into a low ash cloud and reappear a few blocks away. The abandoned cloud bursts when enemies walk through it.", "↝", 19),
            a("Pyroclastic Cloud", "Unleash a rolling ash front that blankets a large area, choking enemies with heat, blindness and withering embers.", "☁", 74),
            "Ashen Lungs", "Blindness and darkness effects on you are shortened.",
            "minecraft:block.fire.extinguish", "minecraft:block.campfire.crackle", "minecraft:entity.blaze.ambient"),
        gem("haze", "Haze", 0xA6A6B8, "☁", "CAMPFIRE_COSY_SMOKE", "LARGE_SMOKE",
            a("Smokescreen", "Drop a dense smoke curtain at your feet. Enemies close to the cloud lose sight while you briefly fade from view.", "☁", 16),
            a("Choke Bomb", "Toss a smoke canister toward your crosshair. Its burst disrupts nearby enemies and interrupts their aim.", "◉", 18),
            a("Phantom Haze", "Flood a wide battlefield zone with ghost smoke. You gain a brief glowing outline of enemies hidden inside the haze.", "☷", 74),
            "Low Profile", "Sneaking for a moment releases a faint smoke wisp and makes you harder to track visually.",
            "minecraft:block.fire.ambient", "minecraft:entity.phantom.ambient", "minecraft:entity.illusioner.mirror_move"),
        gem("glacier", "Glacier", 0xBDEEFF, "❄", "SNOWFLAKE", "END_ROD",
            a("Frost Lance", "Fire a needle of compressed ice in a straight line. Airborne and wet enemies take an extra burst of damage.", "❄", 14),
            a("Glacial Path", "Lay a fast-forming line of ice-blue frost beneath your steps, giving you a controlled sprint and a stronger leap.", "▱", 17),
            a("Absolute Zero", "A circular flash freezes nearby enemies in place. A delayed crystal crack shatters the frozen field in a burst of ice.", "✥", 78),
            "Cold Blood", "Freeze effects and incoming slowness are reduced.",
            "minecraft:block.glass.hit", "minecraft:block.powder_snow.step", "minecraft:block.glass.break"),
        gem("crimson", "Crimson", 0xB51235, "♥", "DAMAGE_INDICATOR", "DRIPPING_WATER",
            a("Crimson Siphon", "A blood-red thread lances into your target, stealing vitality and returning a portion of it to you.", "♥", 13),
            a("Hemorrhage Strike", "Empower your next melee hit with a crimson wound. The target bleeds for several seconds and is punished for sprinting.", "†", 18),
            a("Blood Moon Frenzy", "A scarlet pulse empowers your strikes, movement and lifesteal for a short, relentless assault.", "☾", 72),
            "Blood Price", "At low health, a brief regeneration pulse can trigger once per cooldown.",
            "minecraft:entity.player.hurt", "minecraft:entity.wither.shoot", "minecraft:entity.wither.ambient"),
        gem("vapor", "Vapor", 0xB8E9F5, "≈", "CLOUD", "WHITE_ASH",
            a("Mirage Decoy", "A pale vapor silhouette races forward while you slip sideways into concealment, confusing enemies tracking your position.", "≈", 17),
            a("Dew Veil", "A cool mist wraps around you, extinguishing fire and restoring a short burst of health and speed.", "❋", 20),
            a("Labyrinth of Fog", "Fill the arena with shifting fog and false silhouettes. Enemies lose their bearings while you move through the haze.", "☁", 76),
            "Mistwalker", "Fall damage is slightly reduced and landing creates a soft cloud puff.",
            "minecraft:entity.breeze.idle_air", "minecraft:block.campfire.crackle", "minecraft:entity.phantom.flap"),
        gem("toxin", "Toxin", 0xA3F02B, "☣", "ENTITY_EFFECT", "BUBBLE",
            a("Venom Fang", "Lunge with a toxic strike. The impact injects poison and drains the target's strength.", "☣", 13),
            a("Acid Spit", "Spit a corrosive glob at your crosshair. The splash weakens the target and damages the durability of worn armor.", "●", 17),
            a("Plague Miasma", "Release a wide toxic fog that stacks poison and weakness. Enemies inside take amplified follow-up damage.", "☠", 76),
            "Antitoxin", "Poison is less effective against you and expires sooner.",
            "minecraft:entity.slime.squish", "minecraft:entity.warden.attack_impact", "minecraft:entity.wither.spawn"),
        gem("phantom", "Phantom", 0xC6A0FF, "☾", "WITCH", "ENCHANT",
            a("Lullaby Pulse", "A lilac psychic ring rolls outward, disorienting enemies and slowing their reactions.", "☾", 15),
            a("Nightmare Jolt", "Blink behind the enemy under your crosshair and deliver a sudden psychic shock that weakens them.", "↯", 19),
            a("Infinite Slumber", "Trap enemies in a waking nightmare of warped particles and phantom strikes, then detonate the dream in a psychic burst.", "✧", 78),
            "Dreamveil", "Nausea and darkness effects on you have reduced duration.",
            "minecraft:entity.warden.sonic_boom", "minecraft:entity.illusioner.cast_spell", "minecraft:entity.ghast.scream"),
        gem("volt", "Volt", 0xFFF05A, "ϟ", "ELECTRIC_SPARK", "CRIT",
            a("Arc Bolt", "Fire a focused bolt of lightning that chains from your first target to up to two nearby enemies.", "ϟ", 13),
            a("Flash Step", "Blink forward in a crackle of electricity. The departure and arrival points arc lightning across nearby enemies.", "➤", 17),
            a("Wrath of Zeus", "Call a rapid series of lightning strikes around your target area. Each impact leaves a brilliant electric shock ring.", "ϟ", 74),
            "Static Charge", "Rain and thunderstorms grant a brief speed pulse.",
            "minecraft:entity.lightning_bolt.impact", "minecraft:entity.lightning_bolt.thunder", "minecraft:entity.ender_dragon.flap"),
        gem("orbit", "Orbit", 0x7134B8, "◎", "REVERSE_PORTAL", "PORTAL",
            a("Orbit Slam", "Lift the enemy under your crosshair into a short orbit, then slam them straight back into the ground.", "↟", 15),
            a("Repulse Wave", "Release a spherical gravity pulse that throws nearby enemies away and reverses incoming projectiles.", "⊙", 17),
            a("Singularity", "Create a crushing gravity well that drags enemies to one point, suspends them, and collapses with a heavy impact.", "◉", 78),
            "Mass Anchor", "Knockback against you is slightly reduced.",
            "minecraft:block.beacon.power_select", "minecraft:entity.generic.explode", "minecraft:block.end_portal.spawn"),
        gem("eclipse", "Eclipse", 0x17121F, "◐", "SQUID_INK", "REVERSE_PORTAL",
            a("Umbral Dive", "Melt into a shadow pool, slipping forward with a short veil of invulnerability and speed.", "◐", 17),
            a("Dark Tendrils", "Shadow chains lash from the ground toward your target, binding their movement and dimming their vision.", "⛓", 17),
            a("Total Eclipse", "Darken the nearby battlefield. You blink between marked enemies, striking from behind before the light returns.", "◑", 80),
            "Night Sovereign", "Darkness and night grant a small strength pulse.",
            "minecraft:entity.enderman.stare", "minecraft:entity.wither.ambient", "minecraft:entity.ender_dragon.growl"),
        gem("echo", "Echo", 0x39C9B6, "≋", "SCULK_SOUL", "SONIC_BOOM",
            a("Sonic Boom", "A teal shockwave tears down a straight lane, passing through targets and bursting with a deep sonic crack.", "≋", 14),
            a("Concussion Bell", "Ring a heavy invisible bell. The pulse knocks enemies away, disrupts their guard and rattles nearby projectiles.", "♢", 19),
            a("Catastrophic Resonance", "A sequence of bass shockwaves expands from you, each larger than the last, before a final sonic detonation.", "◉", 80),
            "Resonant Core", "Standing on sculk grants a short resistance pulse.",
            "minecraft:block.note_block.bell", "minecraft:block.bell.use", "minecraft:entity.warden.sonic_boom"),
        gem("decay", "Decay", 0x59405D, "✥", "SPORE_BLOSSOM_AIR", "ASH",
            a("Spore Burst", "Release a dense cloud of rot spores around you. Nearby enemies are withered and lose their momentum.", "✥", 15),
            a("Parasite Bite", "A parasitic dart latches onto your target, draining health over time and feeding a portion back to you.", "⌁", 18),
            a("Necrotic Bloom", "Corrupt a wide area with a necrotic flower. Its spores wither enemies while every successful hit restores your vitality.", "✥", 80),
            "Rotproof", "Wither is less effective against you.",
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
        getServer().getPluginManager().registerEvents(this, this);
        Bukkit.getScheduler().runTaskTimer(this, this::tickPlayers, 1L, 2L);
        getLogger().info("ElementGems Overhaul loaded: 24 gems, 72 bespoke abilities, offhand binding and custom item models.");
    }

    @Override public void onDisable() {
        cooldownUntil.clear();
        history.clear();
        phaseUntil.clear();
        guardUntil.clear();
        soulTethers.clear();
        soulTetherUntil.clear();
        bloodFrenzyUntil.clear();
        pendingGemReturns.clear();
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
        if (sub.equals("recipes")) { sendRecipes(sender); return true; }
        if (sub.equals("status")) {
            if (!(sender instanceof Player p)) { sender.sendMessage("Players only."); return true; }
            GemState state = activeGem(p);
            if (state == null) { p.sendMessage(Component.text("Place one Bliss Gem in your offhand to activate it.", NamedTextColor.YELLOW)); return true; }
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
        sender.sendMessage(Component.text("✦ ELEMENTGEMS  /  COMMAND ATLAS", NamedTextColor.AQUA, TextDecoration.BOLD));
        sender.sendMessage(Component.text("PLAYER COMMANDS", NamedTextColor.GRAY, TextDecoration.BOLD));
        commandLine(sender, "✦", "/gems menu", "Open the 24-gem codex.", NamedTextColor.AQUA);
        commandLine(sender, "◇", "/gems list", "Browse every element.", NamedTextColor.AQUA);
        commandLine(sender, "▣", "/gems info <gem>", "Read a gem's abilities and passive.", NamedTextColor.AQUA);
        commandLine(sender, "⌁", "/gems status", "Inspect the gem in your offhand.", NamedTextColor.AQUA);
        commandLine(sender, "⚒", "/gems recipes", "View available crafting recipes.", NamedTextColor.AQUA);
        commandLine(sender, "Ⅰ", "/ability 1", "Cast your first ability.", NamedTextColor.AQUA);
        commandLine(sender, "Ⅱ", "/ability 2", "Cast your unlocked second ability.", NamedTextColor.AQUA);
        commandLine(sender, "✹", "/ultimate", "Cast your unlocked ultimate.", NamedTextColor.LIGHT_PURPLE);
        sender.sendMessage(Component.text("ADMIN COMMANDS", NamedTextColor.GOLD, TextDecoration.BOLD));
        adminCommandLine(sender, "/gem give <gem> [player]", "Give a Tier I gem.");
        adminCommandLine(sender, "/gem allowance <player> <number>", "Change a player's gem carry limit (default 1).");
        adminCommandLine(sender, "/gem nocooldown <player> <on|off>", "Toggle cooldown bypass.");
        adminCommandLine(sender, "/gem reload", "Reload plugin configuration.");
        sender.sendMessage(Component.text("Gem abilities only work while the gem is in your OFFHAND. Gems cannot be dropped.", NamedTextColor.DARK_GRAY));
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
        Inventory inv = Bukkit.createInventory(holder, 54, Component.text("✦  ELEMENTAL CODEX  ✦", NamedTextColor.AQUA));
        holder.bind(inv);
        fillFrame(inv, Material.BLACK_STAINED_GLASS_PANE);
        int[] slots = {10,11,12,14,15,16,19,20,21,23,24,25,28,29,30,32,33,34,37,38,39,41,42,43};
        for (int i = 0; i < GEMS.size(); i++) {
            Gem g = GEMS.get(i);
            ItemStack icon = makeGem(g, 1, 0, "codex-" + g.id());
            ItemMeta meta = icon.getItemMeta();
            List<Component> lore = new ArrayList<>(meta.lore() == null ? List.of() : meta.lore());
            lore.add(Component.empty());
            lore.add(Component.text("CLICK TO OPEN ELEMENT PROFILE", TextColor.color(g.rgb()), TextDecoration.BOLD));
            meta.lore(lore);
            icon.setItemMeta(meta);
            inv.setItem(slots[i], icon);
        }
        inv.setItem(4, named(Material.NETHER_STAR, Component.text("THE ELEMENTAL CODEX", NamedTextColor.AQUA, TextDecoration.BOLD),
            List.of(Component.text("24 elements • 24 passives • 72 abilities", NamedTextColor.GRAY),
                    Component.text("Your active power comes from the gem in your offhand.", NamedTextColor.DARK_GRAY))));
        inv.setItem(49, named(Material.BOOK, Component.text("COMMAND ATLAS", NamedTextColor.YELLOW, TextDecoration.BOLD),
            List.of(Component.text("Use /gems for the command guide.", NamedTextColor.GRAY))));
        p.openInventory(inv);
    }

    private void openGemDetails(Player p, Gem g) {
        MenuHolder holder = new MenuHolder("detail", g.id());
        Inventory inv = Bukkit.createInventory(holder, 45, Component.text(g.symbol() + "  " + g.name().toUpperCase(Locale.ROOT) + "  /  PROFILE", TextColor.color(g.rgb())));
        holder.bind(inv);
        fillFrame(inv, Material.BLACK_STAINED_GLASS_PANE);
        inv.setItem(13, makeGem(g, 1, 0, "profile-" + g.id()));
        inv.setItem(20, abilityIcon(Material.PRISMARINE_SHARD, "Ⅰ", g.one(), NamedTextColor.AQUA, "Tier I", g.rgb()));
        inv.setItem(22, abilityIcon(Material.AMETHYST_SHARD, "Ⅱ", g.two(), NamedTextColor.LIGHT_PURPLE, "Unlock at Tier II", g.rgb()));
        inv.setItem(24, abilityIcon(Material.NETHER_STAR, "✹", g.ultimate(), NamedTextColor.GOLD, "Unlock at Tier III", g.rgb()));
        inv.setItem(31, named(Material.FLOWERING_AZALEA, Component.text("PASSIVE  /  " + g.passiveName(), TextColor.color(g.rgb()), TextDecoration.BOLD),
            List.of(Component.text(g.passiveDescription(), NamedTextColor.GRAY), Component.text("Active while this gem is in your offhand.", NamedTextColor.DARK_GRAY))));
        inv.setItem(40, named(Material.ARROW, Component.text("BACK TO CODEX", NamedTextColor.YELLOW), List.of(Component.text("Return to all 24 gems.", NamedTextColor.GRAY))));
        p.openInventory(inv);
    }

    private ItemStack abilityIcon(Material material, String symbol, Ability ability, NamedTextColor color, String unlock, int rgb) {
        return named(material, Component.text(symbol + "  " + ability.name(), TextColor.color(rgb), TextDecoration.BOLD),
            List.of(Component.text(unlock, color), Component.empty(), Component.text(ability.description(), NamedTextColor.GRAY), Component.empty(),
                Component.text("Cooldown: " + ability.cooldown() + " seconds", NamedTextColor.DARK_GRAY)));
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
            int[] slots = {10,11,12,14,15,16,19,20,21,23,24,25,28,29,30,32,33,34,37,38,39,41,42,43};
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
        // Every tier/condition receives a custom item model: no vanilla black-dye/pearl fallback.
        meta.setItemModel(new NamespacedKey("elementgems", model));
        meta.displayName(Component.text(g.symbol() + "  " + g.name() + " Bliss Gem", TextColor.color(g.rgb()), TextDecoration.BOLD)
            .decoration(TextDecoration.ITALIC, false));
        List<Component> lore = List.of(
            Component.text("ELEMENTAL RELIC  •  TIER " + roman(tier), NamedTextColor.DARK_GRAY, TextDecoration.BOLD),
            Component.text("PRISTINE  " + (pristine > 0 ? "+" : "") + pristine + "  /  " + conditionName(pristine), pristineColor(pristine)),
            Component.empty(),
            Component.text("PASSIVE  /  " + g.passiveName(), TextColor.color(g.rgb()), TextDecoration.BOLD),
            Component.text(g.passiveDescription(), NamedTextColor.GRAY),
            Component.empty(),
            Component.text("Ⅰ  " + g.one().name(), NamedTextColor.WHITE),
            Component.text("Ⅱ  " + g.two().name() + (tier >= 2 ? "" : "  •  LOCKED"), tier >= 2 ? NamedTextColor.LIGHT_PURPLE : NamedTextColor.DARK_GRAY),
            Component.text("✹  " + g.ultimate().name() + (tier >= 3 ? "" : "  •  LOCKED"), tier >= 3 ? NamedTextColor.GOLD : NamedTextColor.DARK_GRAY),
            Component.empty(),
            Component.text("HOLD IN OFFHAND TO CHANNEL", NamedTextColor.AQUA, TextDecoration.BOLD),
            Component.text("/ability 1  •  /ability 2  •  /ultimate", NamedTextColor.DARK_GRAY),
            pristine == -3 ? Component.text("BROKEN — RESTORE TO PRISTINE 0", NamedTextColor.RED, TextDecoration.BOLD) : Component.empty()
        );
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
        if (state == null) { p.sendMessage(Component.text("Place a Bliss Gem in your offhand first.", NamedTextColor.RED)); return; }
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
        Bukkit.broadcast(Component.text("✦  " + p.getName() + " HAS AWAKENED  ✦", TextColor.color(g.rgb()), TextDecoration.BOLD));
        Bukkit.broadcast(Component.text(g.symbol() + "  " + g.name() + " Ultimate Unlocked", NamedTextColor.LIGHT_PURPLE));
        for (Player online : Bukkit.getOnlinePlayers()) {
            play(online, "minecraft:ui.toast.challenge_complete", 1f, 0.8f);
            online.sendTitle("§d§l✦ AWAKENED ✦", "§f" + p.getName() + "  •  " + g.name(), 8, 55, 18);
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
        if (isGem(event.getItemDrop().getItemStack())) { event.setCancelled(true); event.getPlayer().sendActionBar(Component.text("Your Bliss Gem is bound and cannot be dropped.", NamedTextColor.RED)); }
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
        if (event.getAction().name().startsWith("DROP") && isGem(current)) { event.setCancelled(true); return; }
        boolean entersPlayer = event.getClickedInventory() == p.getInventory();
        boolean shiftTake = event.isShiftClick() && event.getClickedInventory() != null && event.getClickedInventory() != p.getInventory() && isGem(current);
        boolean cursorPlace = entersPlayer && isGem(cursor) && (current == null || current.getType().isAir());
        if ((shiftTake || cursorPlace) && countGems(p) >= gemLimit(p.getUniqueId())) event.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getWhoClicked() instanceof Player p) || event.getView().getTopInventory().getHolder() instanceof MenuHolder) return;
        if (isGem(event.getOldCursor()) && countGems(p) >= gemLimit(p.getUniqueId()) && event.getRawSlots().stream().anyMatch(s -> s >= event.getView().getTopInventory().getSize())) event.setCancelled(true);
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) { /* The offhand gem item is the source of truth. */ }
    @EventHandler public void onQuit(PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        history.remove(id); phaseUntil.remove(id); guardUntil.remove(id); soulTethers.remove(id); soulTetherUntil.remove(id);
        bloodFrenzyUntil.remove(id); bloodPriceReady.remove(id); afterimageReady.remove(id); prismDeflectReady.remove(id); empoweredHits.remove(id); noCooldown.remove(id);
        cooldownUntil.keySet().removeIf(key -> key.startsWith(id + ":"));
    }
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer(), killer = victim.getKiller();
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
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.isDead()) continue;
            GemState state = activeGem(p);
            if (state == null) { p.sendActionBar(Component.empty()); continue; }
            Gem g = findGem(state.id()); if (g == null) continue;
            if (ticks % 10 == 0) spawnAmbientAura(p, g, state);
            if (ticks % 10 == 0 && p.getVelocity().getX() * p.getVelocity().getX() + p.getVelocity().getZ() * p.getVelocity().getZ() > 0.02) {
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
        Component hud = Component.text(g.symbol() + " " + g.name() + "   ", TextColor.color(g.rgb()), TextDecoration.BOLD)
            .append(statusPart("Ⅰ " + g.one().name() + "  " + one, one))
            .append(Component.text("   │   ", NamedTextColor.DARK_GRAY))
            .append(statusPart("Ⅱ " + g.two().name() + "  " + two, two))
            .append(Component.text("   │   ", NamedTextColor.DARK_GRAY))
            .append(statusPart("✹ " + g.ultimate().name() + "  " + ult, ult));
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

    private void applyPassive(Player p, Gem g) {
        switch (g.id()) {
            case "tide" -> { if (p.isInWater()) effect(p, PotionEffectType.DOLPHINS_GRACE, 45, 0); }
            case "pyre", "magma" -> effect(p, PotionEffectType.FIRE_RESISTANCE, 45, 0);
            case "wraith" -> { if (p.getLocation().getBlock().getLightLevel() <= 5) effect(p, PotionEffectType.NIGHT_VISION, 60, 0); }
            case "flora" -> { Material ground = p.getLocation().clone().subtract(0, 1, 0).getBlock().getType(); if (ground == Material.GRASS_BLOCK || ground == Material.MOSS_BLOCK || ground == Material.ROOTED_DIRT) effect(p, PotionEffectType.REGENERATION, 40, 0); }
            case "chrono" -> p.removePotionEffect(PotionEffectType.SLOWNESS);
            case "prism" -> effect(p, PotionEffectType.LUCK, 45, 0);
            case "mire" -> p.removePotionEffect(PotionEffectType.SLOWNESS);
            case "cinder" -> { p.removePotionEffect(PotionEffectType.BLINDNESS); p.removePotionEffect(PotionEffectType.DARKNESS); }
            case "glacier" -> { p.removePotionEffect(PotionEffectType.SLOWNESS); if (p.getLocation().getBlock().getType() == Material.POWDER_SNOW) effect(p, PotionEffectType.SPEED, 45, 0); }
            case "crimson" -> { if (p.getHealth() <= p.getMaxHealth() * 0.4) effect(p, PotionEffectType.REGENERATION, 50, 0); }
            case "toxin" -> p.removePotionEffect(PotionEffectType.POISON);
            case "phantom" -> p.removePotionEffect(PotionEffectType.NAUSEA);
            case "volt" -> { if (p.getWorld().hasStorm()) effect(p, PotionEffectType.SPEED, 45, 0); }
            case "orbit" -> effect(p, PotionEffectType.JUMP_BOOST, 45, 0);
            case "eclipse" -> { long time = p.getWorld().getTime(); if (time >= 13000 && time <= 23000) effect(p, PotionEffectType.STRENGTH, 45, 0); }
            case "echo" -> { if (p.getLocation().getBlock().getType().name().contains("SCULK")) effect(p, PotionEffectType.RESISTANCE, 45, 0); }
            case "decay" -> p.removePotionEffect(PotionEffectType.WITHER);
            default -> { }
        }
    }

    private void cast(Player p, int slot) {
        ItemStack offhand = p.getInventory().getItemInOffHand();
        GemState state = stateOf(offhand);
        if (state == null) { p.sendActionBar(Component.text("Hold a Bliss Gem in your OFFHAND to use its powers.", NamedTextColor.RED)); return; }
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
        if (!noCooldown.contains(p.getUniqueId())) cooldownUntil.put(key, now + cooldown);
        p.sendActionBar(Component.text(g.symbol() + "  " + ability.name() + "  ✦  CAST", TextColor.color(g.rgb()), TextDecoration.BOLD));
        p.sendMessage(Component.text(g.symbol() + " " + ability.name(), TextColor.color(g.rgb()), TextDecoration.BOLD)
            .append(Component.text("  —  " + ability.description(), NamedTextColor.GRAY)));
        performAbility(p, g.id(), slot, lookTarget(p, 24));
    }

    private LivingEntity lookTarget(Player p, double range) {
        Vector dir = p.getEyeLocation().getDirection().normalize();
        return p.getNearbyEntities(range, range, range).stream()
            .filter(e -> e instanceof LivingEntity && e != p).map(e -> (LivingEntity) e)
            .filter(e -> e.getWorld() == p.getWorld() && e.isValid())
            .filter(e -> { Vector to = e.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector()); double d = to.length(); return d > 0.1 && d <= range && dir.dot(to.normalize()) > 0.94; })
            .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation()))).orElse(null);
    }
    private List<LivingEntity> nearby(Player p, double radius) {
        return p.getNearbyEntities(radius, radius, radius).stream().filter(e -> e instanceof LivingEntity && e != p)
            .map(e -> (LivingEntity) e).filter(e -> e.isValid() && !(e instanceof Player other && (other.getGameMode() == GameMode.CREATIVE || other.getGameMode() == GameMode.SPECTATOR))).toList();
    }
    private List<LivingEntity> nearby(Location center, double radius, Player exclude) {
        return center.getWorld().getNearbyEntities(center, radius, radius, radius).stream().filter(e -> e instanceof LivingEntity && e != exclude)
            .map(e -> (LivingEntity) e).filter(Entity::isValid).toList();
    }
    private void hit(Player p, LivingEntity target, double damage) { if (target != null && target.isValid()) target.damage(damage, p); }
    private void potion(LivingEntity e, PotionEffectType type, int duration, int amp) { if (e != null && e.isValid()) e.addPotionEffect(new PotionEffect(type, duration, amp, true, true, true)); }
    private void effect(Player p, PotionEffectType type, int duration, int amp) { p.addPotionEffect(new PotionEffect(type, duration, amp, true, false, true)); }
    private void heal(Player p, double amount) { p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + amount)); }
    private void push(Player p, LivingEntity e, double strength, double lift) {
        Vector v = e.getLocation().toVector().subtract(p.getLocation().toVector()); if (v.lengthSquared() < 0.001) v = p.getLocation().getDirection();
        e.setVelocity(v.normalize().multiply(strength).setY(lift));
    }
    private void pull(Player p, LivingEntity e, double strength, double lift) {
        Vector v = p.getLocation().toVector().subtract(e.getLocation().toVector()); if (v.lengthSquared() > 0.001) e.setVelocity(v.normalize().multiply(strength).setY(lift));
    }
    private void dash(Player p, double strength, double lift) {
        Vector v = p.getLocation().getDirection().normalize().multiply(strength); v.setY(Math.max(lift, v.getY() * 0.35)); p.setVelocity(v);
    }
    private boolean safeTeleport(Player p, Location to) {
        Location feet = to.clone(); feet.setYaw(p.getLocation().getYaw()); feet.setPitch(p.getLocation().getPitch());
        if (!feet.getBlock().isPassable() || !feet.clone().add(0, 1, 0).getBlock().isPassable()) return false;
        return p.teleport(feet);
    }

    private void performAbility(Player p, String id, int slot, LivingEntity target) {
        switch (id) {
            case "tide" -> {
                if (slot == 1) {
                    Vector dir = p.getLocation().getDirection().setY(0.12).normalize(); dash(p, 1.55, 0.16);
                    drawLine(p.getLocation(), dir, 9, 1.2, "SPLASH", 0x25DFFF, 3);
                    for (LivingEntity e : lineTargets(p, dir, 9, 1.3)) { hit(p, e, 5.5); push(p, e, 0.85, 0.25); }
                    play(p, "minecraft:entity.dolphin.splash", 1f, 1.2f);
                } else if (slot == 2) {
                    Location point = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(5)) : target.getLocation();
                    whirlpool(p, point, 4.5, 5, "BUBBLE", 0x25DFFF, PotionEffectType.SLOWNESS);
                    play(p, "minecraft:block.conduit.activate", 1f, 0.8f);
                } else {
                    movingWave(p, flatDirection(p), 14, 2.8, "FALLING_WATER", 0x25DFFF, 12, 7.5, 1.15, PotionEffectType.SLOWNESS, 45, 1);
                    play(p, "minecraft:entity.ender_dragon.flap", 1f, 0.65f);
                }
            }
            case "gale" -> {
                if (slot == 1) {
                    p.setVelocity(p.getVelocity().setY(1.35)); spiral(p.getLocation(), 1.0, 2.8, 18, "SMALL_GUST", 0xEAF7FF);
                    for (Entity e : p.getNearbyEntities(5, 4, 5)) if (e instanceof Projectile) e.setVelocity(e.getVelocity().multiply(-0.8));
                    play(p, "minecraft:entity.phantom.flap", 1.1f, 1.45f);
                } else if (slot == 2) {
                    Vector dir = p.getEyeLocation().getDirection().normalize(); drawArc(p, 7, 1.4, "SWEEP_ATTACK", 0xEAF7FF);
                    for (LivingEntity e : lineTargets(p, dir, 11, 1.0)) { hit(p, e, 8); push(p, e, 1.25, 0.32); }
                    play(p, "minecraft:entity.player.attack.sweep", 1f, 0.6f);
                } else {
                    Location center = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(5)) : target.getLocation();
                    tornado(p, center, 7.0, 5.5, 6, 0xEAF7FF); play(p, "minecraft:entity.warden.sonic_boom", 1f, 1.45f);
                }
            }
            case "terra" -> {
                if (slot == 1) {
                    Vector dir = p.getEyeLocation().getDirection().normalize(); drawLine(p.getEyeLocation(), dir, 10, 0.8, "BLOCK", 0x7B673F, 2);
                    if (target != null) { hit(p, target, 9.5); push(p, target, 0.8, 0.65); }
                    for (int i = 1; i <= 5; i++) particle(p.getWorld().getBlockAt(p.getEyeLocation().clone().add(dir.clone().multiply(i))).getLocation().add(0.5, 0.5, 0.5), "BLOCK", 3, 0.18, 0.18, 0.18, 0, 0x7B673F, 1f);
                    play(p, "minecraft:block.stone.break", 1f, 0.8f);
                } else if (slot == 2) {
                    Vector f = flatDirection(p), right = new Vector(-f.getZ(), 0, f.getX()); Location base = p.getLocation().clone().add(f.multiply(2.1));
                    for (int x = -2; x <= 2; x++) for (int y = 0; y <= 2; y++) particle(base.clone().add(right.clone().multiply(x * 0.48)).add(0, y * 0.55, 0), "BLOCK", 2, 0.05, 0.05, 0.05, 0, 0x7B673F, 1f);
                    for (LivingEntity e : nearby(base, 3.2, p)) { hit(p, e, 3); push(p, e, 1, 0.15); }
                    play(p, "minecraft:block.deepslate.break", 1f, 0.65f);
                } else {
                    groundFault(p, 9, 7, 0x7B673F, Material.DEEPSLATE.createBlockData());
                    for (LivingEntity e : nearby(p, 9)) { hit(p, e, 13); push(p, e, 0.45, 1.45); }
                    play(p, "minecraft:entity.generic.explode", 1.1f, 0.55f);
                }
            }
            case "pyre" -> {
                if (slot == 1) {
                    drawArc(p, 6.5, 2.0, "FLAME", 0xFF6A16);
                    for (LivingEntity e : coneTargets(p, 6, 0.55)) { hit(p, e, 7); e.setFireTicks(80); push(p, e, 0.6, 0.25); }
                    play(p, "minecraft:item.firecharge.use", 1f, 1.2f);
                } else if (slot == 2) {
                    Vector dir = flatDirection(p); Location start = p.getLocation().clone(); dash(p, 1.8, 0.18);
                    emberTrail(p, start, dir, 8, 0xFF6A16, 3.5);
                    for (LivingEntity e : lineTargets(p, dir, 8, 1.35)) { hit(p, e, 6); e.setFireTicks(100); }
                    play(p, "minecraft:entity.blaze.shoot", 1.1f, 0.9f);
                } else {
                    nova(p, 8.5, 0xFF6A16, 19);
                    for (LivingEntity e : nearby(p, 8.5)) { hit(p, e, 15); e.setFireTicks(100); push(p, e, 1.0, 0.8); }
                    play(p, "minecraft:entity.generic.explode", 1.2f, 0.7f);
                }
            }
            case "alloy" -> {
                if (slot == 1) {
                    guardUntil.put(p.getUniqueId(), System.currentTimeMillis() + 6500); ring(p.getLocation(), 1.15, 16, "CRIT", 0xC7D1D8, 1f, 0.9);
                    play(p, "minecraft:block.anvil.land", 0.8f, 1.5f);
                } else if (slot == 2) {
                    Vector dir = p.getEyeLocation().getDirection().normalize();
                    for (int shard = -2; shard <= 2; shard++) drawLine(p.getEyeLocation(), dir.clone().add(new Vector(shard * 0.085, shard == 0 ? 0 : 0.025, 0)).normalize(), 10, 0.3, "CRIT", 0xDDE7ED, 1);
                    for (LivingEntity e : coneTargets(p, 10, 0.84)) hit(p, e, 5.2);
                    play(p, "minecraft:item.trident.throw", 1f, 1.35f);
                } else {
                    for (LivingEntity e : nearby(p, 10)) { pull(p, e, 1.05, 0.45); hit(p, e, 7); if (e instanceof Player pl) pl.setCooldown(Material.SHIELD, 100); }
                    delayedMetalSlam(p, 2, 10); ring(p.getLocation(), 3.2, 24, "ELECTRIC_SPARK", 0xC7D1D8, 0.9f, 1.1);
                    play(p, "minecraft:block.beacon.activate", 1f, 0.75f);
                }
            }
            case "wraith" -> {
                if (slot == 1) {
                    if (target == null) { p.sendMessage(Component.text("Look directly at an enemy to bind a Soul Tether.", NamedTextColor.YELLOW)); return; }
                    soulTethers.put(p.getUniqueId(), target.getUniqueId()); soulTetherUntil.put(p.getUniqueId(), System.currentTimeMillis() + 9000);
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "SOUL", 0x48D9D0, 14);
                    particle(target.getLocation().add(0, 1, 0), "SOUL_FIRE_FLAME", 12, 0.25, 0.35, 0.25, 0.01, 0x48D9D0, 1f);
                    play(p, "minecraft:entity.allay.ambient_with_item", 1f, 0.7f);
                } else if (slot == 2) {
                    phaseUntil.put(p.getUniqueId(), System.currentTimeMillis() + 2000); effect(p, PotionEffectType.INVISIBILITY, 42, 0);
                    spiral(p.getLocation(), 0.7, 2.1, 16, "SOUL_FIRE_FLAME", 0x48D9D0); play(p, "minecraft:entity.ghast.scream", 0.55f, 1.55f);
                } else {
                    for (int i = 0; i < 3; i++) { final int wave = i; new BukkitRunnable() { public void run() {
                        if (!p.isOnline()) { cancel(); return; }
                        List<LivingEntity> targets = nearby(p, 10); if (targets.isEmpty()) { particle(p.getLocation().add(0, 1.1, 0), "SOUL", 12, 0.6, 0.5, 0.6, 0.01, 0x48D9D0, 1f); return; }
                        LivingEntity t = targets.get(Math.min(wave, targets.size() - 1)); drawBeam(p.getLocation().add(0, 1.2, 0), t.getLocation().add(0, 1, 0), "SOUL_FIRE_FLAME", 0x48D9D0, 10);
                        hit(p, t, 5.5); heal(p, 1.5); particle(t.getLocation().add(0, 1, 0), "SOUL", 16, 0.3, 0.4, 0.3, 0.01, 0x48D9D0, 1f);
                    }}.runTaskLater(this, i * 12L); }
                    play(p, "minecraft:entity.evoker.prepare_summon", 1f, 0.8f);
                }
            }
            case "flora" -> {
                if (slot == 1) {
                    if (target == null) { p.sendMessage(Component.text("Aim at an enemy for Thorn Whip.", NamedTextColor.YELLOW)); return; }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "CHERRY_LEAVES", 0xF58BCB, 15);
                    pull(p, target, 1.15, 0.22); hit(p, target, 6); potion(target, PotionEffectType.SLOWNESS, 50, 1);
                    play(p, "minecraft:block.azalea.break", 1f, 0.75f);
                } else if (slot == 2) {
                    Location at = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(5)) : target.getLocation();
                    rootSnare(p, at, 3.5, 55, 0xF58BCB); play(p, "minecraft:block.roots.place", 1f, 0.75f);
                } else {
                    Location c = p.getLocation(); ring(c, 2, 24, "CHERRY_LEAVES", 0xF58BCB, 1f, 0.15);
                    for (int r = 2; r <= 7; r += 2) ring(c, r, 24 + r, "HAPPY_VILLAGER", 0x77E08C, 0.7f, 0.05);
                    for (Player ally : Bukkit.getOnlinePlayers()) if (ally.getWorld() == p.getWorld() && ally.getLocation().distanceSquared(c) <= 64) heal(ally, 5);
                    for (LivingEntity e : nearby(p, 8)) { rootSnare(p, e.getLocation(), 1.6, 45, 0xF58BCB); hit(p, e, 7); }
                    play(p, "minecraft:block.beehive.shear", 1f, 0.6f);
                }
            }
            case "rift" -> {
                if (slot == 1) {
                    Location from = p.getLocation().clone(); Vector dir = p.getLocation().getDirection().normalize(); Location dest = from.clone().add(dir.multiply(12));
                    while ((!dest.getBlock().isPassable() || !dest.clone().add(0, 1, 0).getBlock().isPassable()) && from.distance(dest) > 1.5) dest.subtract(p.getLocation().getDirection().normalize());
                    if (safeTeleport(p, dest)) { particle(from.add(0, 1, 0), "PORTAL", 30, 0.4, 0.7, 0.4, 0.1, 0x9C42E8, 1f); particle(dest.add(0, 1, 0), "REVERSE_PORTAL", 30, 0.4, 0.7, 0.4, 0.1, 0x9C42E8, 1f); }
                    play(p, "minecraft:entity.enderman.teleport", 0.9f, 0.8f);
                } else if (slot == 2) {
                    if (target == null) { p.sendMessage(Component.text("Aim at an entity to exchange positions.", NamedTextColor.YELLOW)); return; }
                    Location old = p.getLocation().clone(), there = target.getLocation().clone();
                    if (safeTeleport(p, there)) target.teleport(old);
                    particle(old.add(0, 1, 0), "PORTAL", 26, 0.35, 0.6, 0.35, 0.01, 0x9C42E8, 1f);
                    particle(there.add(0, 1, 0), "REVERSE_PORTAL", 26, 0.35, 0.6, 0.35, 0.01, 0x9C42E8, 1f);
                    play(p, "minecraft:block.portal.travel", 1f, 1.15f);
                } else {
                    Location center = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(5)) : target.getLocation();
                    singularity(p, center, 7, 4, 0x9C42E8); play(p, "minecraft:entity.warden.sonic_boom", 1f, 0.7f);
                }
            }
            case "chrono" -> {
                if (slot == 1) {
                    Deque<Snapshot> q = history.get(p.getUniqueId());
                    Snapshot chosen = q == null ? null : q.stream().filter(s -> System.currentTimeMillis() - s.at() >= 3800).findFirst().orElse(q.peekFirst());
                    if (chosen != null && chosen.location().getWorld() == p.getWorld() && safeTeleport(p, chosen.location())) p.setHealth(Math.min(p.getMaxHealth(), Math.max(1, chosen.health())));
                    ring(p.getLocation(), 1.9, 24, "END_ROD", 0xE7C65B, 1.1f, 0.4); ring(p.getLocation(), 1.25, 16, "DUST", 0x40DCCF, 1f, 0.25);
                    play(p, "minecraft:block.note_block.chime", 1f, 1.65f);
                } else if (slot == 2) {
                    if (target == null) { p.sendMessage(Component.text("Aim at an enemy to slow their time.", NamedTextColor.YELLOW)); return; }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "END_ROD", 0xE7C65B, 12);
                    potion(target, PotionEffectType.SLOWNESS, 100, 4); potion(target, PotionEffectType.MINING_FATIGUE, 100, 2); hit(p, target, 3.5);
                    play(p, "minecraft:block.amethyst_block.chime", 0.9f, 0.75f);
                } else {
                    Location center = p.getLocation(); sphere(center, 6.5, 48, "END_ROD", 0x40DCCF, 1f);
                    for (LivingEntity e : nearby(p, 6.5)) { potion(e, PotionEffectType.SLOWNESS, 82, 8); potion(e, PotionEffectType.MINING_FATIGUE, 82, 4); }
                    play(p, "minecraft:block.conduit.deactivate", 1f, 0.55f);
                }
            }
            case "prism" -> {
                if (slot == 1) {
                    Vector dir = p.getEyeLocation().getDirection().normalize();
                    for (int s = -2; s <= 2; s++) drawLine(p.getEyeLocation(), dir.clone().add(new Vector(s * 0.075, Math.abs(s) * 0.025, 0)).normalize(), 12, 0.45, "END_ROD", 0xD77BFF, 2);
                    if (target != null) { hit(p, target, 9); particle(target.getLocation().add(0, 1, 0), "WITCH", 22, 0.3, 0.45, 0.3, 0.01, 0xD77BFF, 1f); }
                    play(p, "minecraft:block.amethyst_block.break", 1f, 1.3f);
                } else if (slot == 2) {
                    effect(p, PotionEffectType.ABSORPTION, 120, 2); effect(p, PotionEffectType.RESISTANCE, 70, 1);
                    sphere(p.getLocation().add(0, 1, 0), 1.45, 26, "END_ROD", 0xD77BFF, 1.2f);
                    play(p, "minecraft:block.glass.hit", 1f, 1.6f);
                } else {
                    Location center = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(4)) : target.getLocation();
                    for (int i = 0; i < 7; i++) { final int index = i; new BukkitRunnable() { public void run() {
                        double a = index * Math.PI * 2 / 7; Location at = center.clone().add(Math.cos(a) * 4.5, 0, Math.sin(a) * 4.5);
                        for (int y = 0; y < 5; y++) particle(at.clone().add(0, y * 0.55, 0), "END_ROD", 4, 0.14, 0.15, 0.14, 0.01, 0xD77BFF, 1f);
                        for (LivingEntity e : nearby(at, 2.3, p)) { hit(p, e, 5); push(p, e, 0.6, 0.55); }
                        novaAt(at, 2.5, 0xD77BFF, 20);
                    }}.runTaskLater(this, i * 4L); }
                    play(p, "minecraft:entity.ender_dragon.growl", 0.9f, 1.5f);
                }
            }
            case "mire" -> {
                if (slot == 1) {
                    Location end = target == null ? p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(7)) : target.getLocation().add(0, 1, 0);
                    drawBeam(p.getEyeLocation(), end, "FALLING_DUST", 0x60452E, 10);
                    if (target != null) { hit(p, target, 6); potion(target, PotionEffectType.BLINDNESS, 50, 0); potion(target, PotionEffectType.SLOWNESS, 85, 2); }
                    particle(end, "BUBBLE", 28, 0.4, 0.3, 0.4, 0.01, 0x60452E, 1f);
                    play(p, "minecraft:block.mud.place", 1f, 0.75f);
                } else if (slot == 2) {
                    Vector dir = flatDirection(p); Location start = p.getLocation().clone(); dash(p, 1.45, 0.08); emberTrail(p, start, dir, 6, 0x60452E, 2.0);
                    for (LivingEntity e : lineTargets(p, dir, 7, 1.3)) potion(e, PotionEffectType.SLOWNESS, 80, 2);
                    play(p, "minecraft:entity.slime.squish", 0.9f, 0.55f);
                } else {
                    Location center = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(4)) : target.getLocation();
                    whirlpool(p, center, 6.5, 6, "BUBBLE", 0x60452E, PotionEffectType.SLOWNESS);
                    for (LivingEntity e : nearby(center, 6.5, p)) { potion(e, PotionEffectType.BLINDNESS, 55, 0); hit(p, e, 9); }
                    play(p, "minecraft:block.bubble_column.upwards_ambient", 1f, 0.55f);
                }
            }
            case "magma" -> {
                if (slot == 1) {
                    Location end = target == null ? p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(8)) : target.getLocation().add(0, 1, 0);
                    drawBeam(p.getEyeLocation(), end, "LAVA", 0xFF5A12, 10); novaAt(end, 2.6, 0xFF5A12, 16);
                    if (target != null) { hit(p, target, 8); target.setFireTicks(100); }
                    play(p, "minecraft:block.lava.pop", 1f, 0.7f);
                } else if (slot == 2) {
                    effect(p, PotionEffectType.FIRE_RESISTANCE, 140, 0); effect(p, PotionEffectType.RESISTANCE, 90, 1);
                    guardUntil.put(p.getUniqueId(), System.currentTimeMillis() + 6000); spiral(p.getLocation(), 0.9, 2.0, 20, "SMOKE", 0xFF5A12);
                    play(p, "minecraft:item.firecharge.use", 0.95f, 0.65f);
                } else {
                    for (int i = 0; i < 6; i++) { final int index = i; new BukkitRunnable() { public void run() {
                        double a = index * Math.PI / 3; Location at = p.getLocation().clone().add(Math.cos(a) * 4, 0, Math.sin(a) * 4);
                        for (int y = 0; y < 5; y++) particle(at.clone().add(0, y * 0.55, 0), "LAVA", 3, 0.2, 0.1, 0.2, 0.01, 0xFF5A12, 1f);
                        for (LivingEntity e : nearby(at, 2.2, p)) { hit(p, e, 8); e.setFireTicks(120); push(p, e, 0.7, 0.9); }
                    }}.runTaskLater(this, i * 5L); }
                    groundRing(p.getLocation(), 6, 36, Material.MAGMA_BLOCK.createBlockData(), 0xFF5A12);
                    play(p, "minecraft:entity.generic.explode", 1.2f, 0.8f);
                }
            }
            case "cinder" -> {
                if (slot == 1) {
                    coneVisual(p, 7, 0xA6A6A6, "WHITE_ASH");
                    for (LivingEntity e : coneTargets(p, 7, 0.62)) { potion(e, PotionEffectType.BLINDNESS, 65, 0); potion(e, PotionEffectType.WEAKNESS, 70, 1); hit(p, e, 4); }
                    play(p, "minecraft:block.fire.extinguish", 1f, 0.7f);
                } else if (slot == 2) {
                    Location old = p.getLocation().clone(); Vector dir = flatDirection(p); Location dest = old.clone().add(dir.clone().multiply(5));
                    if (safeTeleport(p, dest)) { particle(old.add(0, 1, 0), "CAMPFIRE_COSY_SMOKE", 35, 0.5, 0.7, 0.5, 0.02, 0xA6A6A6, 1f); particle(p.getLocation().add(0, 1, 0), "FLAME", 16, 0.3, 0.4, 0.3, 0.01, 0xFF6A16, 1f); }
                    for (LivingEntity e : nearby(old, 3, p)) { potion(e, PotionEffectType.WITHER, 50, 0); hit(p, e, 4); }
                    play(p, "minecraft:block.campfire.crackle", 1f, 0.6f);
                } else {
                    Location center = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(4)) : target.getLocation();
                    ashStorm(p, center, 9, 5);
                    for (LivingEntity e : nearby(center, 9, p)) { potion(e, PotionEffectType.BLINDNESS, 90, 0); potion(e, PotionEffectType.WITHER, 100, 1); potion(e, PotionEffectType.SLOWNESS, 70, 1); hit(p, e, 9); }
                    play(p, "minecraft:entity.blaze.ambient", 1.1f, 0.55f);
                }
            }
            case "haze" -> {
                if (slot == 1) {
                    Location cloud = p.getLocation().clone().add(0, 1, 0); sphere(cloud, 3.2, 30, "LARGE_SMOKE", 0xA6A6B8, 1f);
                    effect(p, PotionEffectType.INVISIBILITY, 55, 0);
                    for (LivingEntity e : nearby(p, 4)) if (e instanceof Player) potion(e, PotionEffectType.BLINDNESS, 35, 0);
                    play(p, "minecraft:block.fire.ambient", 0.8f, 0.65f);
                } else if (slot == 2) {
                    Location end = target == null ? p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(6)) : target.getLocation();
                    smokeBomb(p, end, 3.5);
                    if (target != null) { potion(target, PotionEffectType.NAUSEA, 70, 0); potion(target, PotionEffectType.SLOWNESS, 55, 1); potion(target, PotionEffectType.WEAKNESS, 50, 0); }
                    play(p, "minecraft:entity.phantom.ambient", 1f, 1.35f);
                } else {
                    Location center = target == null ? p.getLocation() : target.getLocation(); sphere(center.clone().add(0, 1, 0), 9, 80, "LARGE_SMOKE", 0xA6A6B8, 1f);
                    for (LivingEntity e : nearby(center, 9, p)) { potion(e, PotionEffectType.BLINDNESS, 110, 0); potion(e, PotionEffectType.GLOWING, 110, 0); potion(e, PotionEffectType.SLOWNESS, 50, 0); }
                    effect(p, PotionEffectType.NIGHT_VISION, 130, 0); play(p, "minecraft:entity.illusioner.mirror_move", 1f, 0.55f);
                }
            }
            case "glacier" -> {
                if (slot == 1) {
                    Vector dir = p.getEyeLocation().getDirection().normalize(); drawLine(p.getEyeLocation(), dir, 15, 0.25, "SNOWFLAKE", 0xBDEEFF, 2);
                    if (target != null) { double bonus = target.getVelocity().getY() > 0.25 || target.isInWater() ? 5 : 0; hit(p, target, 8 + bonus); potion(target, PotionEffectType.SLOWNESS, 90, 2); }
                    play(p, "minecraft:block.glass.hit", 1f, 1.65f);
                } else if (slot == 2) {
                    Vector dir = flatDirection(p); Location origin = p.getLocation().clone(); effect(p, PotionEffectType.SPEED, 100, 1); effect(p, PotionEffectType.JUMP_BOOST, 90, 1);
                    for (int i = 1; i <= 7; i++) { Location at = origin.clone().add(dir.clone().multiply(i)).subtract(0, 0.8, 0); particle(at, "SNOWFLAKE", 6, 0.28, 0.05, 0.28, 0.01, 0xBDEEFF, 1f); particle(at, "DUST", 2, 0.18, 0, 0.18, 0, 0xBDEEFF, 1f); }
                    play(p, "minecraft:block.powder_snow.step", 1f, 1.25f);
                } else {
                    for (LivingEntity e : nearby(p, 8)) { potion(e, PotionEffectType.SLOWNESS, 75, 8); hit(p, e, 12); }
                    sphere(p.getLocation(), 8, 54, "SNOWFLAKE", 0xBDEEFF, 1f);
                    new BukkitRunnable() { public void run() { if (p.isOnline()) ring(p.getLocation(), 8.2, 44, "END_ROD", 0xFFFFFF, 1.2f, 0.1); }}.runTaskLater(this, 24L);
                    play(p, "minecraft:block.glass.break", 1f, 0.7f);
                }
            }
            case "crimson" -> {
                if (slot == 1) {
                    if (target == null) { p.sendMessage(Component.text("Aim at an enemy to siphon vitality.", NamedTextColor.YELLOW)); return; }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "DAMAGE_INDICATOR", 0xB51235, 14);
                    hit(p, target, 7.5); heal(p, 5); particle(p.getLocation().add(0, 1, 0), "HEART", 8, 0.2, 0.3, 0.2, 0.02, 0xB51235, 1f);
                    play(p, "minecraft:entity.player.hurt", 1f, 0.7f);
                } else if (slot == 2) {
                    empoweredHits.add(p.getUniqueId()); Bukkit.getScheduler().runTaskLater(this, () -> empoweredHits.remove(p.getUniqueId()), 200L); effect(p, PotionEffectType.STRENGTH, 85, 0);
                    ring(p.getLocation(), 1.4, 16, "DAMAGE_INDICATOR", 0xB51235, 1f, 0.3);
                    p.sendActionBar(Component.text("† HEMORRHAGE ARMED  /  next melee hit", NamedTextColor.RED));
                    play(p, "minecraft:entity.wither.shoot", 0.8f, 1.3f);
                } else {
                    bloodFrenzyUntil.put(p.getUniqueId(), System.currentTimeMillis() + 10000);
                    effect(p, PotionEffectType.SPEED, 200, 1); effect(p, PotionEffectType.STRENGTH, 200, 1); effect(p, PotionEffectType.REGENERATION, 200, 1);
                    ring(p.getLocation(), 2.1, 28, "DAMAGE_INDICATOR", 0xB51235, 1.2f, 0.3); play(p, "minecraft:entity.wither.ambient", 1f, 0.7f);
                }
            }
            case "vapor" -> {
                if (slot == 1) {
                    Location old = p.getLocation().clone(); Vector side = flatDirection(p).rotateAroundY(Math.PI / 2).multiply(2.1);
                    safeTeleport(p, old.clone().add(side)); effect(p, PotionEffectType.INVISIBILITY, 38, 0);
                    particle(old.add(0, 1, 0), "CLOUD", 26, 0.4, 0.6, 0.4, 0.02, 0xB8E9F5, 1f);
                    particle(p.getLocation().add(0, 1, 0), "WHITE_ASH", 18, 0.3, 0.45, 0.3, 0.01, 0xB8E9F5, 1f);
                    play(p, "minecraft:entity.breeze.idle_air", 0.9f, 1.35f);
                } else if (slot == 2) {
                    p.setFireTicks(0); p.removePotionEffect(PotionEffectType.POISON); p.removePotionEffect(PotionEffectType.WITHER);
                    effect(p, PotionEffectType.REGENERATION, 85, 1); effect(p, PotionEffectType.SPEED, 100, 1);
                    spiral(p.getLocation(), 0.9, 2.0, 18, "CLOUD", 0xB8E9F5); play(p, "minecraft:block.campfire.crackle", 0.8f, 1.7f);
                } else {
                    Location center = target == null ? p.getLocation() : target.getLocation();
                    for (int i = 0; i < 4; i++) { final int n = i; new BukkitRunnable() { public void run() { if (p.isOnline()) ring(center, 2.0 + n * 1.8, 28 + n * 5, "CLOUD", 0xB8E9F5, 1f, 0.35); }}.runTaskLater(this, i * 7L); }
                    for (LivingEntity e : nearby(center, 10, p)) { potion(e, PotionEffectType.NAUSEA, 90, 0); potion(e, PotionEffectType.SLOWNESS, 85, 2); hit(p, e, 7); }
                    effect(p, PotionEffectType.SPEED, 100, 1); play(p, "minecraft:entity.phantom.flap", 1f, 0.75f);
                }
            }
            case "toxin" -> {
                if (slot == 1) {
                    Vector dir = flatDirection(p); Location start = p.getLocation().clone(); dash(p, 1.5, 0.16); drawLine(start, dir, 5, 0.9, "ENTITY_EFFECT", 0xA3F02B, 3);
                    for (LivingEntity e : nearby(p, 3.2)) { hit(p, e, 4); potion(e, PotionEffectType.POISON, 110, 1); potion(e, PotionEffectType.HUNGER, 100, 0); }
                    play(p, "minecraft:entity.slime.squish", 1f, 1.6f);
                } else if (slot == 2) {
                    Location end = target == null ? p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(7)) : target.getLocation().add(0, 1, 0);
                    drawBeam(p.getEyeLocation(), end, "ENTITY_EFFECT", 0xA3F02B, 12);
                    if (target != null) { hit(p, target, 8); potion(target, PotionEffectType.POISON, 100, 2); corrodeArmor(target); }
                    particle(end, "BUBBLE", 24, 0.3, 0.3, 0.3, 0.01, 0xA3F02B, 1f);
                    play(p, "minecraft:entity.warden.attack_impact", 0.9f, 1.7f);
                } else {
                    Location center = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(3)) : target.getLocation();
                    sphere(center, 9, 85, "ENTITY_EFFECT", 0xA3F02B, 1.1f);
                    for (LivingEntity e : nearby(center, 9, p)) { potion(e, PotionEffectType.POISON, 150, 2); potion(e, PotionEffectType.WEAKNESS, 125, 1); hit(p, e, 7); }
                    play(p, "minecraft:entity.wither.spawn", 1f, 0.9f);
                }
            }
            case "phantom" -> {
                if (slot == 1) {
                    ring(p.getLocation().add(0, 1, 0), 5.5, 40, "WITCH", 0xC6A0FF, 1.1f, 0.25);
                    for (LivingEntity e : nearby(p, 5.5)) { potion(e, PotionEffectType.NAUSEA, 90, 0); potion(e, PotionEffectType.SLOWNESS, 85, 2); }
                    play(p, "minecraft:entity.warden.sonic_boom", 0.7f, 1.8f);
                } else if (slot == 2) {
                    if (target == null) { p.sendMessage(Component.text("Aim at a target before Nightmare Jolt.", NamedTextColor.YELLOW)); return; }
                    Location behind = target.getLocation().clone().subtract(target.getLocation().getDirection().multiply(1.4)); safeTeleport(p, behind);
                    hit(p, target, 8); potion(target, PotionEffectType.WEAKNESS, 75, 1);
                    particle(target.getLocation().add(0, 1, 0), "WITCH", 22, 0.4, 0.5, 0.4, 0.01, 0xC6A0FF, 1f);
                    play(p, "minecraft:entity.illusioner.cast_spell", 0.9f, 1.4f);
                } else {
                    for (LivingEntity e : nearby(p, 9)) { potion(e, PotionEffectType.SLOWNESS, 110, 7); potion(e, PotionEffectType.BLINDNESS, 65, 0); potion(e, PotionEffectType.NAUSEA, 130, 0); hit(p, e, 12); }
                    sphere(p.getLocation().add(0, 1, 0), 8, 60, "WITCH", 0xC6A0FF, 1f); play(p, "minecraft:entity.ghast.scream", 1f, 0.6f);
                }
            }
            case "volt" -> {
                if (slot == 1) {
                    List<LivingEntity> targets = new ArrayList<>(); if (target != null) targets.add(target); LivingEntity last = target;
                    for (int i = 0; i < 2 && last != null; i++) {
                        Location fromChain = last.getLocation().clone();
                        LivingEntity next = nearby(fromChain, 5, p).stream().filter(e -> !targets.contains(e))
                            .min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(fromChain))).orElse(null);
                        if (next != null) targets.add(next);
                        last = next;
                    }
                    Location from = p.getEyeLocation();
                    for (LivingEntity e : targets) { drawBeam(from, e.getEyeLocation(), "ELECTRIC_SPARK", 0xFFF05A, 12); hit(p, e, 8); potion(e, PotionEffectType.WEAKNESS, 55, 0); p.getWorld().strikeLightningEffect(e.getLocation()); from = e.getEyeLocation(); }
                    play(p, "minecraft:entity.lightning_bolt.impact", 1f, 1.3f);
                } else if (slot == 2) {
                    Location from = p.getLocation().clone(); Vector dir = p.getLocation().getDirection().normalize(); Location dest = from.clone().add(dir.multiply(6)); safeTeleport(p, dest);
                    drawBeam(from.add(0, 1, 0), p.getLocation().add(0, 1, 0), "ELECTRIC_SPARK", 0xFFF05A, 18);
                    for (LivingEntity e : nearby(p, 3)) { hit(p, e, 5); potion(e, PotionEffectType.SLOWNESS, 45, 1); }
                    play(p, "minecraft:entity.lightning_bolt.thunder", 0.7f, 1.6f);
                } else {
                    Location center = target == null ? p.getLocation().clone().add(p.getLocation().getDirection().multiply(4)) : target.getLocation();
                    for (int i = 0; i < 5; i++) { final int n = i; new BukkitRunnable() { public void run() {
                        double angle = n * Math.PI * 2 / 5; Location at = center.clone().add(Math.cos(angle) * 4, 0, Math.sin(angle) * 4);
                        p.getWorld().strikeLightningEffect(at); novaAt(at, 2, 0xFFF05A, 16);
                        for (LivingEntity e : nearby(at, 2.2, p)) { hit(p, e, 7); push(p, e, 0.65, 0.65); }
                    }}.runTaskLater(this, i * 5L); }
                    play(p, "minecraft:entity.ender_dragon.flap", 1f, 0.9f);
                }
            }
            case "orbit" -> {
                if (slot == 1) {
                    if (target == null) { p.sendMessage(Component.text("Aim at an enemy to lock Orbit Slam.", NamedTextColor.YELLOW)); return; }
                    target.setVelocity(new Vector(0, 1.45, 0)); ring(target.getLocation(), 1.1, 18, "REVERSE_PORTAL", 0x7134B8, 1f, 0.6);
                    new BukkitRunnable() { public void run() { if (!target.isValid()) return; target.setVelocity(new Vector(0, -1.85, 0)); hit(p, target, 9); novaAt(target.getLocation(), 2.2, 0x7134B8, 18); }}.runTaskLater(this, 16L);
                    play(p, "minecraft:block.beacon.power_select", 1f, 0.65f);
                } else if (slot == 2) {
                    ring(p.getLocation().add(0, 1, 0), 1.2, 26, "REVERSE_PORTAL", 0x7134B8, 1.2f, 0.4);
                    for (Entity e : p.getNearbyEntities(7, 5, 7)) { if (e instanceof LivingEntity le && le != p) push(p, le, 1.9, 0.45); else if (e instanceof Projectile) e.setVelocity(e.getVelocity().multiply(-1.2)); }
                    play(p, "minecraft:entity.generic.explode", 0.8f, 1.6f);
                } else {
                    singularity(p, target == null ? p.getLocation() : target.getLocation(), 9, 4, 0x7134B8); play(p, "minecraft:block.end_portal.spawn", 0.9f, 0.65f);
                }
            }
            case "eclipse" -> {
                if (slot == 1) {
                    Location old = p.getLocation().clone(); phaseUntil.put(p.getUniqueId(), System.currentTimeMillis() + 1200);
                    effect(p, PotionEffectType.INVISIBILITY, 35, 0); effect(p, PotionEffectType.SPEED, 50, 2);
                    particle(old.subtract(0, 0.8, 0), "SQUID_INK", 30, 0.45, 0.12, 0.45, 0.01, 0x17121F, 1f); play(p, "minecraft:entity.enderman.stare", 0.9f, 0.7f);
                } else if (slot == 2) {
                    if (target == null) { p.sendMessage(Component.text("Aim at an enemy for Dark Tendrils.", NamedTextColor.YELLOW)); return; }
                    drawBeam(p.getLocation().subtract(0, 0.7, 0), target.getLocation(), "SQUID_INK", 0x17121F, 14);
                    potion(target, PotionEffectType.DARKNESS, 90, 0); potion(target, PotionEffectType.SLOWNESS, 80, 4); hit(p, target, 6);
                    play(p, "minecraft:entity.wither.ambient", 0.85f, 0.65f);
                } else {
                    List<LivingEntity> targets = nearby(p, 11).stream().sorted(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation()))).limit(4).toList();
                    effect(p, PotionEffectType.SPEED, 100, 2);
                    for (int i = 0; i < targets.size(); i++) { LivingEntity e = targets.get(i); int delay = i * 5; new BukkitRunnable() { public void run() {
                        if (!p.isOnline() || !e.isValid()) return; Location behind = e.getLocation().clone().subtract(e.getLocation().getDirection().multiply(1.25));
                        safeTeleport(p, behind); hit(p, e, 7); particle(e.getLocation().add(0, 1, 0), "SQUID_INK", 20, 0.35, 0.45, 0.35, 0.01, 0x17121F, 1f);
                    }}.runTaskLater(this, delay); }
                    sphere(p.getLocation().add(0, 1, 0), 7, 50, "SQUID_INK", 0x17121F, 1f); play(p, "minecraft:entity.ender_dragon.growl", 0.9f, 0.65f);
                }
            }
            case "echo" -> {
                if (slot == 1) {
                    Vector dir = p.getEyeLocation().getDirection().normalize(); drawLine(p.getEyeLocation(), dir, 16, 0.45, "SONIC_BOOM", 0x39C9B6, 2);
                    for (LivingEntity e : lineTargets(p, dir, 16, 1.0)) { hit(p, e, 9); push(p, e, 0.95, 0.35); }
                    play(p, "minecraft:entity.warden.sonic_boom", 0.85f, 1.4f);
                } else if (slot == 2) {
                    ring(p.getLocation().add(0, 1, 0), 6, 36, "SCULK_SOUL", 0x39C9B6, 1f, 0.25);
                    for (LivingEntity e : nearby(p, 6)) { hit(p, e, 5); push(p, e, 1.8, 0.5); potion(e, PotionEffectType.WEAKNESS, 50, 0); }
                    for (Entity e : p.getNearbyEntities(7, 5, 7)) if (e instanceof Projectile) e.setVelocity(e.getVelocity().multiply(-1));
                    play(p, "minecraft:block.bell.use", 1f, 0.55f);
                } else {
                    for (int i = 0; i < 4; i++) { final int n = i; new BukkitRunnable() { public void run() {
                        double radius = 2.5 + n * 1.7; ring(p.getLocation(), radius, 30 + n * 8, "SCULK_SOUL", 0x39C9B6, 1.1f, 0.15);
                        for (LivingEntity e : nearby(p, radius + 1)) if (Math.abs(e.getLocation().distance(p.getLocation()) - radius) < 1.1) { hit(p, e, 4.5); push(p, e, 0.75, 0.35); }
                    }}.runTaskLater(this, i * 8L); }
                    play(p, "minecraft:entity.warden.sonic_boom", 1f, 0.75f);
                }
            }
            case "decay" -> {
                if (slot == 1) {
                    particle(p.getLocation().add(0, 1, 0), "SPORE_BLOSSOM_AIR", 45, 1.8, 0.8, 1.8, 0.02, 0x59405D, 1f);
                    for (LivingEntity e : nearby(p, 4.8)) { potion(e, PotionEffectType.WITHER, 95, 1); potion(e, PotionEffectType.HUNGER, 75, 0); hit(p, e, 5); }
                    play(p, "minecraft:block.spore_blossom.big", 1f, 0.7f);
                } else if (slot == 2) {
                    if (target == null) { p.sendMessage(Component.text("Aim at an enemy to attach Parasite Bite.", NamedTextColor.YELLOW)); return; }
                    drawBeam(p.getEyeLocation(), target.getEyeLocation(), "ASH", 0x59405D, 12); potion(target, PotionEffectType.WITHER, 100, 1); hit(p, target, 7); heal(p, 3);
                    new BukkitRunnable() { int n = 0; public void run() { if (n++ >= 4 || !target.isValid()) { cancel(); return; } hit(p, target, 1.4); heal(p, 0.8); particle(target.getLocation().add(0, 1, 0), "ASH", 5, 0.12, 0.2, 0.12, 0.01, 0x59405D, 1f); }}.runTaskTimer(this, 10L, 10L);
                    play(p, "minecraft:entity.wither.ambient", 0.85f, 1.3f);
                } else {
                    Location center = p.getLocation(); groundRing(center, 8.5, 48, Material.MYCELIUM.createBlockData(), 0x59405D);
                    flowerBloom(center, 8.5, 0x59405D);
                    for (LivingEntity e : nearby(p, 8.5)) { potion(e, PotionEffectType.WITHER, 150, 2); potion(e, PotionEffectType.WEAKNESS, 110, 1); hit(p, e, 10); heal(p, 1.5); }
                    play(p, "minecraft:block.sculk.spread", 1f, 0.65f);
                }
            }
            default -> p.sendMessage(Component.text("That gem has no registered ability handler.", NamedTextColor.RED));
        }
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
            for (LivingEntity e : nearby(center, radius + 1, p)) { pull(p, e, 0.45 + step * 0.08, 0.08); if (effectType != null) potion(e, effectType, 35, 1); if (step % 2 == 0) hit(p, e, 1.2); }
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

    private void rootSnare(Player p, Location center, double radius, int duration, int rgb) {
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI * 2 / 16; Location at = center.clone().add(Math.cos(a) * radius, 0.1, Math.sin(a) * radius);
            particle(at, "CHERRY_LEAVES", 2, 0.04, 0.03, 0.04, 0.01, rgb, 1f); particle(at.clone().add(0, 0.65, 0), "HAPPY_VILLAGER", 1, 0, 0.12, 0, 0, 0x77E08C, 1f);
        }
        for (LivingEntity e : nearby(center, radius, p)) { potion(e, PotionEffectType.SLOWNESS, duration, 8); potion(e, PotionEffectType.JUMP_BOOST, duration, 128); }
    }

    private void singularity(Player p, Location center, double radius, int seconds, int rgb) {
        new BukkitRunnable() { int step = 0; public void run() {
            if (!p.isOnline() || step >= seconds * 4) { cancel(); return; }
            double r = Math.max(0.5, radius - step * 0.25); ring(center.clone().add(0, 0.4, 0), r, 28, "REVERSE_PORTAL", rgb, 1.1f, 0.2);
            for (LivingEntity e : nearby(center, radius, p)) { pull(p, e, 0.65, 0.18); if (step % 5 == 0) potion(e, PotionEffectType.SLOWNESS, 30, 4); if (step % 8 == 0) hit(p, e, 2.5); }
            step++;
        }}.runTaskTimer(this, 0L, 5L);
        new BukkitRunnable() { public void run() { if (!p.isOnline()) return; novaAt(center.clone().add(0, 0.6, 0), radius, rgb, 32); for (LivingEntity e : nearby(center, radius, p)) { hit(p, e, 8); push(p, e, 1.1, 0.55); } }}.runTaskLater(this, seconds * 20L);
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
        UUID id = victim.getUniqueId(); long now = System.currentTimeMillis();
        if (phaseUntil.getOrDefault(id, 0L) > now && event.getCause() != EntityDamageEvent.DamageCause.VOID && event.getCause() != EntityDamageEvent.DamageCause.SUFFOCATION) {
            event.setCancelled(true); return;
        }
        GemState state = activeGem(victim);
        if (state != null && state.pristine() > -3) {
            if (state.id().equals("gale") && event.getCause() == EntityDamageEvent.DamageCause.FALL) event.setDamage(event.getDamage() * 0.45);
            if (state.id().equals("terra") && event.getCause() == EntityDamageEvent.DamageCause.FALL) event.setDamage(event.getDamage() * 0.8);
            if (state.id().equals("alloy") && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) event.setDamage(event.getDamage() * 0.85);
            if (state.id().equals("glacier") && event.getCause() == EntityDamageEvent.DamageCause.FREEZE) event.setDamage(event.getDamage() * 0.4);
            if (state.id().equals("crimson") && victim.getHealth() <= victim.getMaxHealth() * 0.4 && now >= bloodPriceReady.getOrDefault(id, 0L)) {
                effect(victim, PotionEffectType.REGENERATION, 50, 0); bloodPriceReady.put(id, now + 25000);
            }
            if (state.id().equals("alloy") && guardUntil.getOrDefault(id, 0L) > now && event instanceof EntityDamageByEntityEvent by) {
                event.setDamage(event.getDamage() * 0.55);
                Entity attacker = by.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living) Bukkit.getScheduler().runTask(this, () -> { if (living.isValid()) living.damage(2.5, victim); });
                particle(victim.getLocation().add(0, 1, 0), "CRIT", 10, 0.25, 0.3, 0.25, 0.01, 0xC7D1D8, 1f);
            }
            if (state.id().equals("magma") && guardUntil.getOrDefault(id, 0L) > now && event instanceof EntityDamageByEntityEvent by) {
                Entity attacker = by.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Entity shooter ? shooter : by.getDamager();
                if (attacker instanceof LivingEntity living) { living.setFireTicks(65); particle(living.getLocation().add(0, 1, 0), "FLAME", 8, 0.2, 0.3, 0.2, 0.01, 0xFF5A12, 1f); }
            }
            if (state.id().equals("vapor") && event.getCause() == EntityDamageEvent.DamageCause.FALL) event.setDamage(event.getDamage() * 0.75);
            if (state.id().equals("orbit") && event.getCause() == EntityDamageEvent.DamageCause.ENTITY_ATTACK) event.setDamage(event.getDamage() * 0.92);
            if (state.id().equals("terra") && event instanceof EntityDamageByEntityEvent) {
                Bukkit.getScheduler().runTask(this, () -> { if (victim.isOnline()) victim.setVelocity(victim.getVelocity().multiply(0.78)); });
            }
            if (state.id().equals("wraith") && event.getFinalDamage() >= 3.0 && now >= afterimageReady.getOrDefault(id, 0L)) {
                afterimageReady.put(id, now + 18000);
                particle(victim.getLocation().add(0, 1, 0), "SOUL_FIRE_FLAME", 18, 0.35, 0.5, 0.35, 0.01, 0x48D9D0, 1f);
                effect(victim, PotionEffectType.SPEED, 45, 0);
            }
            if (state.id().equals("prism") && event instanceof EntityDamageByEntityEvent by && by.getDamager() instanceof Projectile projectile && now >= prismDeflectReady.getOrDefault(id, 0L)) {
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
        particle(event.getPlayer().getLocation().add(0, 0.7, 0), "CAMPFIRE_COSY_SMOKE", 5, 0.2, 0.25, 0.2, 0.01, 0xA6A6B8, 1f);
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
        UUID id = source.getUniqueId(); GemState state = activeGem(source);
        if (state == null || state.pristine() == -3) return;
        if (empoweredHits.remove(id) && state.id().equals("crimson")) {
            event.setDamage(event.getDamage() + 4.0); potion(target, PotionEffectType.WITHER, 75, 0);
            particle(target.getLocation().add(0, 1, 0), "DAMAGE_INDICATOR", 8, 0.2, 0.3, 0.2, 0.01, 0xB51235, 1f);
        }
        if (state.id().equals("crimson") && bloodFrenzyUntil.getOrDefault(id, 0L) > System.currentTimeMillis()) {
            event.setDamage(event.getDamage() + 1.5); Bukkit.getScheduler().runTask(this, () -> { if (source.isOnline()) heal(source, 1.0); });
        }
    }

    @Override public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!command.getName().equalsIgnoreCase("gem")) return List.of();
        if (args.length == 1) return List.of("help", "menu", "list", "info", "status", "recipes", "give", "allowance", "nocooldown", "reload").stream().filter(s -> s.startsWith(args[0].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && (args[0].equalsIgnoreCase("info") || args[0].equalsIgnoreCase("give"))) return GEMS.stream().map(Gem::id).filter(s -> s.startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
        if (args.length == 2 && (args[0].equalsIgnoreCase("allowance") || args[0].equalsIgnoreCase("nocooldown"))) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("give")) return Bukkit.getOnlinePlayers().stream().map(Player::getName).toList();
        if (args.length == 3 && args[0].equalsIgnoreCase("nocooldown")) return List.of("on", "off");
        if (args.length == 3 && args[0].equalsIgnoreCase("allowance")) return List.of("1", "2", "3", "4", "5");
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

