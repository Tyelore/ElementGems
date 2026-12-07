package com.elementalgems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.Snowball;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * ElementGems - progression-based Bliss-style gem plugin for Paper 26.1.2.
 * Tier and Pristine are stored on each gem item as persistent data.
 * The resource pack included with this source bundle supplies cracked Tier I/II icons.
 */
public final class ElementalGemsPlugin extends JavaPlugin implements Listener {

    private enum Utility { UPGRADER, ENERGY, TRADER, REPAIR, RESTORATION }

    private record Gem(String id, String name, Material icon, int rgb,
                       String aura1, String aura2,
                       String ability1, String ability2, String ultimate) {}

    private static final class GemState {
        String id;
        int tier;
        int pristine;
        UUID token;
        GemState(String id, int tier, int pristine, UUID token) {
            this.id = id; this.tier = tier; this.pristine = pristine; this.token = token;
        }
    }

    private record Snapshot(Location location, double health) {}

    private static final List<Gem> GEMS = List.of(
        gem("tide", "Tide", Material.HEART_OF_THE_SEA, 0x25DFFF, "FALLING_WATER", "SPLASH", "Riptide Dash", "Whirlpool Trap", "Tsunami Surge"),
        gem("gale", "Gale", Material.FEATHER, 0xEAF7FF, "CLOUD", "SMALL_GUST", "Gale Vault", "Vacuum Slash", "Eye of the Tempest"),
        gem("terra", "Terra", Material.MOSS_BLOCK, 0x7B673F, "BLOCK", "HAPPY_VILLAGER", "Boulder Toss", "Stonewall", "Tectonic Cataclysm"),
        gem("pyre", "Pyre", Material.BLAZE_POWDER, 0xFF6A16, "FLAME", "LAVA", "Flame Lash", "Cinder Dash", "Supernova"),
        gem("alloy", "Alloy", Material.IRON_INGOT, 0xC7D1D8, "CRIT", "ELECTRIC_SPARK", "Ironclad Guard", "Shrapnel Shot", "Magnetic Storm"),
        gem("wraith", "Wraith", Material.SOUL_LANTERN, 0x48D9D0, "SOUL_FIRE_FLAME", "SOUL", "Soul Tether", "Astral Phase", "Phantom Legion"),
        gem("flora", "Flora", Material.PINK_PETALS, 0xF58BCB, "CHERRY_LEAVES", "HAPPY_VILLAGER", "Thorn Whip", "Overgrowth Snare", "Wrath of the Wild"),
        gem("rift", "Rift", Material.ENDER_PEARL, 0x9C42E8, "PORTAL", "REVERSE_PORTAL", "Rift Blink", "Spatial Swap", "Dimensional Collapse"),
        gem("chrono", "Chrono", Material.CLOCK, 0xE7C65B, "ENCHANT", "END_ROD", "Chrono Rewind", "Temporal Slow", "Stasis Dome"),
        gem("prism", "Prism", Material.AMETHYST_SHARD, 0xD77BFF, "END_ROD", "WITCH", "Prism Volley", "Geode Barrier", "Cataclysmic Shatter"),
        gem("mire", "Mire", Material.MUD, 0x60452E, "FALLING_DUST", "BUBBLE", "Mire Splash", "Bog Slide", "Quagmire Pit"),
        gem("magma", "Magma", Material.MAGMA_BLOCK, 0xFF5A12, "DRIPPING_LAVA", "SMOKE", "Magma Lob", "Obsidian Skin", "Volcanic Eruption"),
        gem("cinder", "Cinder", Material.FIRE_CHARGE, 0xA6A6A6, "ASH", "WHITE_ASH", "Cinder Blind", "Ember Step", "Pyroclastic Cloud"),
        gem("haze", "Haze", Material.GRAY_DYE, 0xA6A6B8, "CAMPFIRE_COSY_SMOKE", "LARGE_SMOKE", "Smokescreen", "Choke Bomb", "Phantom Haze"),
        gem("glacier", "Glacier", Material.PACKED_ICE, 0xBDEEFF, "SNOWFLAKE", "END_ROD", "Frost Lance", "Glacial Path", "Absolute Zero"),
        gem("crimson", "Crimson", Material.REDSTONE, 0xB51235, "DAMAGE_INDICATOR", "DRIPPING_WATER", "Crimson Siphon", "Hemorrhage Strike", "Blood Moon Frenzy"),
        gem("vapor", "Vapor", Material.PHANTOM_MEMBRANE, 0xB8E9F5, "CLOUD", "WHITE_ASH", "Mirage Decoy", "Dew Veil", "Labyrinth of Fog"),
        gem("toxin", "Toxin", Material.SLIME_BALL, 0xA3F02B, "ENTITY_EFFECT", "BUBBLE", "Venom Fang", "Acid Spit", "Plague Miasma"),
        gem("phantom", "Phantom", Material.AMETHYST_CLUSTER, 0xC6A0FF, "WITCH", "ENCHANT", "Lullaby Pulse", "Nightmare Jolt", "Infinite Slumber"),
        gem("volt", "Volt", Material.LIGHTNING_ROD, 0xFFF05A, "ELECTRIC_SPARK", "CRIT", "Arc Bolt", "Flash Step", "Wrath of Zeus"),
        gem("orbit", "Orbit", Material.ENDER_EYE, 0x7134B8, "REVERSE_PORTAL", "PORTAL", "Orbit Slam", "Repulse Wave", "Singularity"),
        gem("eclipse", "Eclipse", Material.BLACK_DYE, 0x17121F, "SQUID_INK", "SMOKE", "Umbral Dive", "Dark Tendrils", "Total Eclipse"),
        gem("echo", "Echo", Material.SCULK, 0x39C9B6, "SCULK_SOUL", "SONIC_BOOM", "Sonic Boom", "Concussion Bell", "Catastrophic Resonance"),
        gem("decay", "Decay", Material.FERMENTED_SPIDER_EYE, 0x59405D, "SPORE_BLOSSOM_AIR", "ASH", "Spore Burst", "Parasite Bite", "Necrotic Bloom")
    );

    private final Map<UUID, GemState> equipped = new HashMap<>();
    private final Map<UUID, List<ItemDisplay>> orbitDisplays = new HashMap<>();
    private final Map<UUID, long[]> cooldowns = new HashMap<>();
    private final Set<UUID> noCooldown = new HashSet<>();
    private final Map<UUID, Deque<Snapshot>> history = new HashMap<>();
    private final Map<UUID, UUID> soulTethers = new HashMap<>();
    private final Set<UUID> empoweredHits = new HashSet<>();
    private final Map<UUID, Long> bleedUntil = new HashMap<>();

    private NamespacedKey gemIdKey, tierKey, pristineKey, tokenKey, utilityKey, displayKey;
    private BukkitTask tickTask;
    private long ticks;

    private static Gem gem(String id, String name, Material icon, int rgb,
                           String aura1, String aura2, String a1, String a2, String ult) {
        return new Gem(id, name, icon, rgb, aura1, aura2, a1, a2, ult);
    }

    @Override public void onEnable() {
        saveDefaultConfig();
        gemIdKey = new NamespacedKey(this, "gem_id");
        tierKey = new NamespacedKey(this, "gem_tier");
        pristineKey = new NamespacedKey(this, "gem_pristine");
        tokenKey = new NamespacedKey(this, "gem_token");
        utilityKey = new NamespacedKey(this, "utility_item");
        displayKey = new NamespacedKey(this, "orbit_owner");
        loadEquipped();
        registerRecipes();
        Objects.requireNonNull(getCommand("gem"), "gem command missing in plugin.yml").setExecutor(this);
        Objects.requireNonNull(getCommand("ability"), "ability command missing in plugin.yml").setExecutor(this);
        Objects.requireNonNull(getCommand("ultimate"), "ultimate command missing in plugin.yml").setExecutor(this);
        getServer().getPluginManager().registerEvents(this, this);
        tickTask = Bukkit.getScheduler().runTaskTimer(this, this::tickPlayers, 1L, 2L);
        getLogger().info("ElementGems enabled: 24 gems, tier progression, pristine durability and crafting recipes.");
    }

    @Override public void onDisable() {
        if (tickTask != null) tickTask.cancel();
        orbitDisplays.values().forEach(list -> list.forEach(e -> { if (e.isValid()) e.remove(); }));
        orbitDisplays.clear();
        saveEquipped();
    }

    private void loadEquipped() {
        if (!getConfig().isConfigurationSection("players")) return;
        for (String raw : Objects.requireNonNull(getConfig().getConfigurationSection("players")).getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(raw);
                String id = getConfig().getString("players." + raw + ".gem");
                UUID token = UUID.fromString(getConfig().getString("players." + raw + ".token", UUID.randomUUID().toString()));
                if (findGem(id) != null) {
                    equipped.put(uuid, new GemState(id, getConfig().getInt("players." + raw + ".tier", 1),
                        getConfig().getInt("players." + raw + ".pristine", 0), token));
                }
            } catch (IllegalArgumentException ignored) { }
        }
    }

    private void saveEquipped() {
        getConfig().set("players", null);
        equipped.forEach((uuid, state) -> {
            String path = "players." + uuid;
            getConfig().set(path + ".gem", state.id);
            getConfig().set(path + ".tier", state.tier);
            getConfig().set(path + ".pristine", state.pristine);
            getConfig().set(path + ".token", state.token.toString());
        });
        saveConfig();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String name = command.getName().toLowerCase(Locale.ROOT);
        if (name.equals("gem")) return gemCommand(sender, args);
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return true; }
        if (name.equals("ability")) {
            if (args.length != 1 || !(args[0].equals("1") || args[0].equals("2"))) {
                player.sendMessage("§bUsage: /ability <1|2>"); return true;
            }
            cast(player, Integer.parseInt(args[0])); return true;
        }
        if (name.equals("ultimate")) { cast(player, 3); return true; }
        return false;
    }

    private boolean gemCommand(CommandSender sender, String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            sender.sendMessage("§b§lTHE 24 ELEMENT GEMS");
            sender.sendMessage("§f" + String.join("§7 • §f", GEMS.stream().map(Gem::name).toList()));
            return true;
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("give")) {
            if (!isAdmin(sender)) return noPermission(sender);
            Gem g = findGem(args[1]);
            if (g == null) { sender.sendMessage("§cUnknown gem. Use /gem list."); return true; }
            Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : (sender instanceof Player p ? p : null);
            if (target == null) { sender.sendMessage("§cUsage: /gem give <element> [player]"); return true; }
            give(target, makeGem(g, 1, 0, UUID.randomUUID()));
            sender.sendMessage("§aGave a Tier I " + g.name() + " Bliss Gem to " + target.getName() + ".");
            return true;
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("item")) {
            if (!isAdmin(sender)) return noPermission(sender);
            Utility utility = parseUtility(args[1]);
            if (utility == null) { sender.sendMessage("§cItems: upgrader, energy, trader, repair, restoration"); return true; }
            Player target = args.length >= 3 ? Bukkit.getPlayerExact(args[2]) : (sender instanceof Player p ? p : null);
            if (target == null) { sender.sendMessage("§cUsage: /gem item <type> [player]"); return true; }
            give(target, makeUtility(utility, 1));
            sender.sendMessage("§aGave " + utilityName(utility) + " to " + target.getName() + ".");
            return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("equip") && sender instanceof Player p) {
            Gem g = findGem(args[1]);
            if (g == null) { p.sendMessage("§cUnknown gem. Use /gem list."); return true; }
            ItemStack stack = findGemStack(p, g.id());
            if (stack == null) { p.sendMessage("§cYou need to have that Bliss Gem in your inventory."); return true; }
            equipFromItem(p, stack); return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("unequip") && sender instanceof Player p) {
            equipped.remove(p.getUniqueId()); removeDisplays(p.getUniqueId()); saveEquipped();
            p.sendMessage("§7Your Bliss Gem aura has been unequipped."); return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("status") && sender instanceof Player p) {
            sendStatus(p); return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("info")) {
            Gem g = findGem(args[1]); if (g == null) { sender.sendMessage("§cUnknown gem. Use /gem list."); return true; }
            sendInfo(sender, g); return true;
        }
        if (args.length == 1 && args[0].equalsIgnoreCase("recipes")) { sendRecipes(sender); return true; }
        if (args.length >= 1 && args[0].equalsIgnoreCase("nocooldown")) {
            if (!isAdmin(sender)) return noPermission(sender);
            Player target;
            boolean enable;
            if (args.length == 1 && sender instanceof Player p) {
                target = p; enable = !noCooldown.contains(p.getUniqueId());
            } else if (args.length == 3) {
                target = Bukkit.getPlayerExact(args[1]);
                if (target == null) { sender.sendMessage("§cPlayer not online."); return true; }
                if (!args[2].equalsIgnoreCase("on") && !args[2].equalsIgnoreCase("off")) {
                    sender.sendMessage("§cUsage: /gem nocooldown <player> <on|off>"); return true;
                }
                enable = args[2].equalsIgnoreCase("on");
            } else { sender.sendMessage("§cUsage: /gem nocooldown [player on|off]"); return true; }
            if (enable) noCooldown.add(target.getUniqueId()); else noCooldown.remove(target.getUniqueId());
            sender.sendMessage("§aNo cooldown " + (enable ? "enabled" : "disabled") + " for " + target.getName() + ".");
            return true;
        }
        sender.sendMessage("§b/gem list §7| §b/gem info <gem> §7| §b/gem recipes §7| §b/gem status");
        sender.sendMessage("§b/gem equip <gem> §7| §b/gem unequip");
        if (isAdmin(sender)) sender.sendMessage("§c/gem give <gem> [player] §7| §c/gem item <type> [player] §7| §c/gem nocooldown");
        return true;
    }

    private boolean isAdmin(CommandSender sender) { return sender.hasPermission("elementgems.admin") || sender.isOp(); }
    private boolean noPermission(CommandSender sender) { sender.sendMessage("§cYou don't have permission to use that command."); return true; }

    private void sendStatus(Player p) {
        GemState state = equipped.get(p.getUniqueId());
        if (state == null) { p.sendMessage("§cYou don't have an equipped Bliss Gem."); return; }
        Gem g = findGem(state.id);
        p.sendMessage("§b§l" + g.name() + " BLISS GEM");
        p.sendMessage("§7Tier: §f" + roman(state.tier) + " §8| §7Pristine: " + pristineColor(state.pristine) + state.pristine);
        p.sendMessage("§7Condition: " + conditionName(state.pristine));
        p.sendMessage("§7Ability 1: §f" + g.ability1());
        p.sendMessage(state.tier >= 2 ? "§7Ability 2: §f" + g.ability2() : "§7Ability 2: §cLocked — needs an Upgrader");
        p.sendMessage(state.tier >= 3 ? "§7Ultimate: §d" + g.ultimate() : "§7Ultimate: §cLocked — needs a second Upgrader");
        if (state.pristine == -3) p.sendMessage("§cThis gem is broken. Use a Restoration Core before abilities can be used.");
    }

    private void sendInfo(CommandSender sender, Gem g) {
        sender.sendMessage("§b§l" + g.name().toUpperCase(Locale.ROOT) + " GEM");
        sender.sendMessage("§7Tier I passive: §fPassive system is being finalized.");
        sender.sendMessage("§bAbility 1 — §f" + g.ability1() + "§7: " + abilityDescription(g.id(), 1));
        sender.sendMessage("§bAbility 2 — §f" + g.ability2() + "§7: " + abilityDescription(g.id(), 2));
        sender.sendMessage("§dUltimate — §f" + g.ultimate() + "§7: " + abilityDescription(g.id(), 3));
    }

    private String abilityDescription(String id, int slot) {
        return switch (id) {
            case "tide" -> slot == 1 ? "Dash through enemies with a rushing wave." : slot == 2 ? "Pull enemies inward and hinder their movement." : "Send out a wide wave that knocks enemies back and extinguishes fire.";
            case "gale" -> slot == 1 ? "Launch upward and deflect nearby projectiles." : slot == 2 ? "Fire a focused air slash at the target in your sights." : "Create repeated tornado bursts that launch enemies.";
            case "terra" -> slot == 1 ? "Strike a target with a powerful stone impact." : slot == 2 ? "Create a defensive stone surge and slow nearby enemies." : "Smash the ground, damaging and launching enemies.";
            case "pyre" -> slot == 1 ? "Sweep nearby enemies with a burst of flame." : slot == 2 ? "Dash through enemies and ignite them." : "Release a large supernova blast while protecting yourself from fire.";
            case "alloy" -> slot == 1 ? "Harden yourself with defensive effects." : slot == 2 ? "Fire a piercing metallic strike at a target." : "Pull nearby enemies in and crush them with a magnetic shockwave.";
            case "wraith" -> slot == 1 ? "Tether a target and mark them with spectral energy." : slot == 2 ? "Phase briefly with invisibility and speed." : "Unleash a spectral burst and recover health.";
            case "flora" -> slot == 1 ? "Vines lash a target, pulling and weakening them." : slot == 2 ? "Roots snare nearby enemies." : "Create a healing bloom that also entangles enemies.";
            case "rift" -> slot == 1 ? "Blink forward through space." : slot == 2 ? "Swap positions with the target in your sights." : "Open a vortex that pulls enemies inward and pulses.";
            case "chrono" -> slot == 1 ? "Rewind to your recent position and health." : slot == 2 ? "Slow a target and reduce their mining speed." : "Create a stasis pulse that heavily slows nearby enemies.";
            case "prism" -> slot == 1 ? "Fire a volley of amethyst shards." : slot == 2 ? "Surround yourself with a protective crystal barrier." : "Detonate a field of crystal energy around you.";
            case "mire" -> slot == 1 ? "Blast a target with mud, blindness and slowness." : slot == 2 ? "Slide quickly while bogging down nearby pursuers." : "Create a sinking mire that slows and damages enemies.";
            case "magma" -> slot == 1 ? "Launch a molten strike at a target." : slot == 2 ? "Harden your body with fire resistance and protection." : "Release a volcanic eruption around you.";
            case "cinder" -> slot == 1 ? "Blast a cone of ash that blinds and weakens enemies." : slot == 2 ? "Dash forward, leaving choking embers behind." : "Cover a wide area in a damaging ash storm.";
            case "haze" -> slot == 1 ? "Create a smoke screen and briefly conceal yourself." : slot == 2 ? "Throw a choking smoke burst at your target." : "Fill the area with disorienting smoke.";
            case "glacier" -> slot == 1 ? "Fire a frost lance that slows and damages." : slot == 2 ? "Create a quick icy path and gain mobility." : "Release a freezing pulse that damages nearby enemies.";
            case "crimson" -> slot == 1 ? "Drain health from a target and heal yourself." : slot == 2 ? "Empower your next melee hit with a bleeding wound." : "Enter a blood frenzy with speed, strength and regeneration.";
            case "vapor" -> slot == 1 ? "Create a decoy-like movement and shift to the side." : slot == 2 ? "Extinguish fire and gain regeneration and speed." : "Trap nearby enemies in a confusing fog.";
            case "toxin" -> slot == 1 ? "Lunge forward and poison enemies." : slot == 2 ? "Spit a corrosive projectile at your target." : "Release a toxic cloud that poisons and weakens enemies.";
            case "phantom" -> slot == 1 ? "Disorient enemies with a psychic pulse." : slot == 2 ? "Blink behind a target and strike them." : "Unleash a nightmare wave that disorients and damages.";
            case "volt" -> slot == 1 ? "Fire a chaining lightning strike." : slot == 2 ? "Flash forward and shock nearby enemies." : "Call down lightning around nearby enemies.";
            case "orbit" -> slot == 1 ? "Launch a target upward and slam them down." : slot == 2 ? "Repel nearby entities and projectiles." : "Create a gravity well that pulls enemies inward.";
            case "eclipse" -> slot == 1 ? "Dive into shadow and gain a short speed boost." : slot == 2 ? "Bind a target with dark tendrils." : "Darken the area and strike nearby enemies.";
            case "echo" -> slot == 1 ? "Send a sonic shockwave at your target." : slot == 2 ? "Emit a deafening pulse that knocks enemies back." : "Send repeated resonance waves through the battlefield.";
            case "decay" -> slot == 1 ? "Release a close-range cloud of decay." : slot == 2 ? "Latch a parasite onto a target and drain them." : "Corrupt a wide area with a necrotic burst.";
            default -> "Elemental ability.";
        };
    }

    private void sendRecipes(CommandSender sender) {
        sender.sendMessage("§b§lELEMENTGEMS CRAFTING RECIPES");
        sender.sendMessage("§eEnergy Bottle §7— 8 Glowstone Dust around 1 Glass Bottle.");
        sender.sendMessage("§eRepair Kit §7— Iron Ingots surrounding an Amethyst Shard.");
        sender.sendMessage("§eRestoration Core §7— Echo Shards, Netherite Ingots and a Totem of Undying.");
        sender.sendMessage("§eTrader Token §7— Emeralds, Paper, a Lectern and a Bell.");
        if (isAdmin(sender)) sender.sendMessage("§cAbility Upgrader §7— Diamonds, Amethyst Shards and an Ender Eye. (OP-only recipe visibility)");
        else sender.sendMessage("§8Some recipes are restricted from this viewer.");
        sender.sendMessage("§7Use a crafted utility item in your main hand with the Bliss Gem in your offhand.");
    }

    private void registerRecipes() {
        registerShaped("upgrader", makeUtility(Utility.UPGRADER, 1), new String[]{"DAD", "AEA", "DAD"},
            Map.of('D', Material.DIAMOND, 'A', Material.AMETHYST_SHARD, 'E', Material.ENDER_EYE));
        registerShaped("energy_bottle", makeUtility(Utility.ENERGY, 1), new String[]{"GGG", "GBG", "GGG"},
            Map.of('G', Material.GLOWSTONE_DUST, 'B', Material.GLASS_BOTTLE));
        registerShaped("repair_kit", makeUtility(Utility.REPAIR, 1), new String[]{"III", "IAI", "III"},
            Map.of('I', Material.IRON_INGOT, 'A', Material.AMETHYST_SHARD));
        registerShaped("restoration_core", makeUtility(Utility.RESTORATION, 1), new String[]{"ENE", "NTN", "ENE"},
            Map.of('E', Material.ECHO_SHARD, 'N', Material.NETHERITE_INGOT, 'T', Material.TOTEM_OF_UNDYING));
        registerShaped("trader_token", makeUtility(Utility.TRADER, 1), new String[]{"EEE", "PLP", "EBE"},
            Map.of('E', Material.EMERALD, 'P', Material.PAPER, 'L', Material.LECTERN, 'B', Material.BELL));
    }

    private void registerShaped(String keyName, ItemStack result, String[] shape, Map<Character, Material> ingredients) {
        NamespacedKey key = new NamespacedKey(this, keyName);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape);
        ingredients.forEach(recipe::setIngredient);
        Bukkit.addRecipe(recipe);
    }

    private ItemStack makeGem(Gem g, int tier, int pristine, UUID token) {
        ItemStack item = new ItemStack(g.icon());
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(gemIdKey, PersistentDataType.STRING, g.id());
        meta.getPersistentDataContainer().set(tierKey, PersistentDataType.INTEGER, tier);
        meta.getPersistentDataContainer().set(pristineKey, PersistentDataType.INTEGER, pristine);
        meta.getPersistentDataContainer().set(tokenKey, PersistentDataType.STRING, token.toString());
        applyGemMeta(meta, g, tier, pristine);
        item.setItemMeta(meta);
        return item;
    }

    private void applyGemMeta(ItemMeta meta, Gem g, int tier, int pristine) {
        String condition = conditionName(pristine);
        meta.displayName(Component.text(g.name() + " Bliss Gem — Tier " + roman(tier)));
        List<Component> lore = new ArrayList<>();
        lore.add(Component.text("A relic infused with " + g.name() + " energy."));
        lore.add(Component.text("Right-click to equip this gem."));
        lore.add(Component.text("Tier: " + roman(tier) + " / III"));
        lore.add(Component.text("Pristine: " + pristine + " (" + condition + ")"));
        lore.add(Component.text("Ability I: " + g.ability1()));
        lore.add(Component.text(tier >= 2 ? "Ability II: " + g.ability2() : "Ability II: LOCKED — requires Upgrader"));
        lore.add(Component.text(tier >= 3 ? "Ultimate: " + g.ultimate() : "Ultimate: LOCKED — requires second Upgrader"));
        if (pristine == -3) lore.add(Component.text("BROKEN — restore this gem to use abilities."));
        meta.lore(lore);
        meta.setEnchantmentGlintOverride(tier >= 3 && pristine >= 0);
        // The uploaded texture archive contains cracked Tier I and Tier II icons.
        // Tier III cracked art was deliberately not wired, as requested.
        if (pristine < 0 && tier <= 2) {
            meta.setItemModel(new NamespacedKey("elementgems", "gem_" + g.id() + "_cracked_tier" + tier));
        } else {
            meta.setItemModel(null);
        }
    }

    private ItemStack makeUtility(Utility utility, int amount) {
        Material material = switch (utility) {
            case UPGRADER -> Material.AMETHYST_SHARD;
            case ENERGY -> Material.EXPERIENCE_BOTTLE;
            case TRADER -> Material.BELL;
            case REPAIR -> Material.IRON_INGOT;
            case RESTORATION -> Material.NETHER_STAR;
        };
        ItemStack item = new ItemStack(material, Math.max(1, amount));
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(utilityKey, PersistentDataType.STRING, utility.name().toLowerCase(Locale.ROOT));
        meta.displayName(Component.text(utilityName(utility)));
        meta.lore(switch (utility) {
            case UPGRADER -> List.of(Component.text("Right-click while holding a Bliss Gem in your offhand."), Component.text("Tier I → Tier II → Tier III."));
            case ENERGY -> List.of(Component.text("Adds +1 Pristine when your gem is at 0, +1 or +2."), Component.text("Maximum Pristine: +3."));
            case TRADER -> List.of(Component.text("Right-click to summon an Elemental Trader."));
            case REPAIR -> List.of(Component.text("Adds +1 Pristine to a gem at -2 or -1."), Component.text("Cannot repair a fully broken gem."));
            case RESTORATION -> List.of(Component.text("Restores a fully broken gem from -3 to 0."));
        });
        item.setItemMeta(meta);
        return item;
    }

    private String utilityName(Utility utility) {
        return switch (utility) {
            case UPGRADER -> "Ability Upgrader";
            case ENERGY -> "Energy Bottle";
            case TRADER -> "Elemental Trader Token";
            case REPAIR -> "Gem Repair Kit";
            case RESTORATION -> "Gem Restoration Core";
        };
    }

    private Utility parseUtility(String id) {
        return switch (id.toLowerCase(Locale.ROOT)) {
            case "upgrader" -> Utility.UPGRADER;
            case "energy", "energy_bottle" -> Utility.ENERGY;
            case "trader", "trader_token" -> Utility.TRADER;
            case "repair", "repair_kit" -> Utility.REPAIR;
            case "restoration", "restoration_core" -> Utility.RESTORATION;
            default -> null;
        };
    }

    private void give(Player player, ItemStack item) {
        player.getInventory().addItem(item).values().forEach(drop -> player.getWorld().dropItemNaturally(player.getLocation(), drop));
    }

    private Gem findGem(String id) {
        if (id == null) return null;
        return GEMS.stream().filter(g -> g.id().equalsIgnoreCase(id) || g.name().equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    private ItemStack findGemStack(Player p, String gemId) {
        for (ItemStack item : p.getInventory().getContents()) if (isGem(item, gemId)) return item;
        if (isGem(p.getInventory().getItemInOffHand(), gemId)) return p.getInventory().getItemInOffHand();
        return null;
    }

    private boolean isGem(ItemStack item, String expectedId) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        String id = item.getItemMeta().getPersistentDataContainer().get(gemIdKey, PersistentDataType.STRING);
        return id != null && (expectedId == null || id.equalsIgnoreCase(expectedId));
    }

    private void equipFromItem(Player p, ItemStack item) {
        if (!isGem(item, null)) return;
        var pdc = item.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(gemIdKey, PersistentDataType.STRING);
        Gem g = findGem(id);
        if (g == null) return;
        int tier = clamp(pdc.getOrDefault(tierKey, PersistentDataType.INTEGER, 1), 1, 3);
        int pristine = clamp(pdc.getOrDefault(pristineKey, PersistentDataType.INTEGER, 0), -3, 3);
        String rawToken = pdc.get(tokenKey, PersistentDataType.STRING);
        UUID token;
        try { token = UUID.fromString(rawToken); } catch (Exception ex) { token = UUID.randomUUID(); }
        GemState state = new GemState(id, tier, pristine, token);
        equipped.put(p.getUniqueId(), state);
        updateGemStack(item, state);
        saveEquipped();
        ensureDisplays(p, state);
        p.sendMessage("§aEquipped §b§l" + g.name() + "§a — Tier " + roman(tier) + ".");
        if (pristine == -3) p.sendMessage("§cThis gem is broken. Use a Restoration Core before casting abilities.");
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 1.4f);
    }

    private void updateGemStack(ItemStack item, GemState state) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return;
        Gem g = findGem(state.id); if (g == null) return;
        ItemMeta meta = item.getItemMeta();
        meta.getPersistentDataContainer().set(gemIdKey, PersistentDataType.STRING, state.id);
        meta.getPersistentDataContainer().set(tierKey, PersistentDataType.INTEGER, state.tier);
        meta.getPersistentDataContainer().set(pristineKey, PersistentDataType.INTEGER, state.pristine);
        meta.getPersistentDataContainer().set(tokenKey, PersistentDataType.STRING, state.token.toString());
        applyGemMeta(meta, g, state.tier, state.pristine);
        item.setItemMeta(meta);
    }

    private void updateMatchingGemItems(Player p, GemState state, List<ItemStack> drops) {
        for (ItemStack item : p.getInventory().getContents()) if (hasToken(item, state.token)) updateGemStack(item, state);
        ItemStack offhand = p.getInventory().getItemInOffHand();
        if (hasToken(offhand, state.token)) updateGemStack(offhand, state);
        if (drops != null) for (ItemStack item : drops) if (hasToken(item, state.token)) updateGemStack(item, state);
    }

    private boolean hasToken(ItemStack item, UUID token) {
        if (item == null || item.getType().isAir() || !item.hasItemMeta()) return false;
        String raw = item.getItemMeta().getPersistentDataContainer().get(tokenKey, PersistentDataType.STRING);
        return token.toString().equals(raw);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRightClick(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        ItemStack hand = event.getItem();
        if (hand == null || hand.getType().isAir() || !hand.hasItemMeta()) return;
        var pdc = hand.getItemMeta().getPersistentDataContainer();
        String gemId = pdc.get(gemIdKey, PersistentDataType.STRING);
        if (gemId != null) {
            event.setCancelled(true);
            equipFromItem(player, hand);
            return;
        }
        String utilityId = pdc.get(utilityKey, PersistentDataType.STRING);
        if (utilityId == null) return;
        Utility utility = parseUtility(utilityId);
        if (utility == null) return;
        event.setCancelled(true);
        if (utility == Utility.TRADER) {
            spawnTrader(player);
            consumeMainHand(player);
            return;
        }
        ItemStack gemItem = player.getInventory().getItemInOffHand();
        if (!isGem(gemItem, null)) {
            player.sendMessage("§cHold your Bliss Gem in your offhand, then right-click with the utility item in your main hand.");
            return;
        }
        GemState state = stateFromItem(gemItem);
        if (state == null) return;
        boolean applied = switch (utility) {
            case UPGRADER -> applyUpgrader(player, gemItem, state);
            case ENERGY -> applyEnergy(player, gemItem, state);
            case REPAIR -> applyRepairKit(player, gemItem, state);
            case RESTORATION -> applyRestoration(player, gemItem, state);
            case TRADER -> false;
        };
        if (applied) consumeMainHand(player);
    }

    private GemState stateFromItem(ItemStack item) {
        if (!isGem(item, null)) return null;
        var pdc = item.getItemMeta().getPersistentDataContainer();
        String id = pdc.get(gemIdKey, PersistentDataType.STRING);
        String rawToken = pdc.get(tokenKey, PersistentDataType.STRING);
        try {
            return new GemState(id, clamp(pdc.getOrDefault(tierKey, PersistentDataType.INTEGER, 1), 1, 3),
                clamp(pdc.getOrDefault(pristineKey, PersistentDataType.INTEGER, 0), -3, 3), UUID.fromString(rawToken));
        } catch (Exception ex) { return null; }
    }

    private boolean applyUpgrader(Player p, ItemStack gemItem, GemState state) {
        if (state.pristine == -3) { p.sendMessage("§cThis gem is fully broken. Restore it before upgrading."); return false; }
        if (state.tier >= 3) { p.sendMessage("§eThis gem already has its ultimate unlocked."); return false; }
        state.tier++;
        updateGemStack(gemItem, state);
        updateActiveIfSame(p, state);
        Gem g = findGem(state.id);
        p.sendMessage("§aYour " + g.name() + " Gem reached Tier " + roman(state.tier) + "!");
        p.playSound(p.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 1f, state.tier == 3 ? 0.7f : 1.4f);
        if (state.tier == 3) announceAwakening(p, g);
        return true;
    }

    private boolean applyEnergy(Player p, ItemStack gemItem, GemState state) {
        if (state.pristine < 0) { p.sendMessage("§cEnergy Bottles only work on gems at Pristine 0 or higher. Use a Repair Kit first."); return false; }
        if (state.pristine >= 3) { p.sendMessage("§eYour gem is already at maximum Pristine (+3)."); return false; }
        state.pristine++;
        updateGemStack(gemItem, state);
        updateActiveIfSame(p, state);
        p.sendMessage("§aEnergy restored your gem to Pristine " + state.pristine + ".");
        p.playSound(p.getLocation(), Sound.BLOCK_BREWING_STAND_BREW, 0.8f, 1.4f);
        return true;
    }

    private boolean applyRepairKit(Player p, ItemStack gemItem, GemState state) {
        if (state.pristine == -3) { p.sendMessage("§cA Repair Kit cannot fix a fully broken gem. You need a Restoration Core."); return false; }
        if (state.pristine >= 0) { p.sendMessage("§eRepair Kits only work when Pristine is below 0."); return false; }
        state.pristine++;
        updateGemStack(gemItem, state);
        updateActiveIfSame(p, state);
        p.sendMessage("§aRepair Kit used. Pristine is now " + state.pristine + ".");
        p.playSound(p.getLocation(), Sound.BLOCK_ANVIL_USE, 0.7f, 1.5f);
        return true;
    }

    private boolean applyRestoration(Player p, ItemStack gemItem, GemState state) {
        if (state.pristine != -3) { p.sendMessage("§eRestoration Cores are only for fully broken gems at -3 Pristine."); return false; }
        state.pristine = 0;
        updateGemStack(gemItem, state);
        updateActiveIfSame(p, state);
        p.sendMessage("§dYour " + findGem(state.id).name() + " Gem has been fully restored to Pristine 0.");
        p.playSound(p.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.9f, 1.0f);
        return true;
    }

    private void updateActiveIfSame(Player p, GemState itemState) {
        GemState active = equipped.get(p.getUniqueId());
        if (active != null && active.token.equals(itemState.token)) {
            active.tier = itemState.tier;
            active.pristine = itemState.pristine;
            saveEquipped();
            ensureDisplays(p, active);
        }
    }

    private void consumeMainHand(Player p) {
        if (p.getGameMode().name().equals("CREATIVE")) return;
        ItemStack hand = p.getInventory().getItemInMainHand();
        if (hand.getAmount() <= 1) p.getInventory().setItemInMainHand(null);
        else hand.setAmount(hand.getAmount() - 1);
    }

    private void announceAwakening(Player p, Gem gem) {
        Bukkit.broadcastMessage("§5§l✦ §d" + p.getName() + " Has Awakened §5§l✦");
        Bukkit.broadcastMessage("§7Their " + gem.name() + " Gem has unlocked its ultimate ability!");
        for (Player online : Bukkit.getOnlinePlayers()) {
            online.playSound(online.getLocation(), Sound.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 0.85f);
        }
        p.sendTitle("§d§lAWAKENED", "§f" + gem.name() + " Ultimate Unlocked", 10, 65, 20);
    }

    private void spawnTrader(Player p) {
        Location spawn = p.getLocation().clone().add(p.getLocation().getDirection().normalize().multiply(2));
        Villager villager = p.getWorld().spawn(spawn, Villager.class, v -> {
            v.setCustomName("§bElemental Trader"); v.setCustomNameVisible(true);
            v.setProfession(Villager.Profession.CLERIC); v.setVillagerLevel(5);
            v.setPersistent(true); v.setInvulnerable(false);
        });
        MerchantRecipe energy = new MerchantRecipe(makeUtility(Utility.ENERGY, 1), 9999);
        energy.addIngredient(new ItemStack(Material.EMERALD, 8));
        MerchantRecipe repair = new MerchantRecipe(makeUtility(Utility.REPAIR, 1), 9999);
        repair.addIngredient(new ItemStack(Material.EMERALD, 16));
        MerchantRecipe restoration = new MerchantRecipe(makeUtility(Utility.RESTORATION, 1), 9999);
        restoration.addIngredient(new ItemStack(Material.EMERALD, 32));
        villager.setRecipes(List.of(energy, repair, restoration));
        p.openMerchant(villager, true);
        p.sendMessage("§bAn Elemental Trader has arrived.");
    }

    @EventHandler public void onJoin(PlayerJoinEvent event) {
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTask(this, () -> {
            GemState state = equipped.get(p.getUniqueId());
            if (state != null && p.isOnline()) ensureDisplays(p, state);
        });
    }

    @EventHandler public void onQuit(PlayerQuitEvent event) {
        removeDisplays(event.getPlayer().getUniqueId());
        history.remove(event.getPlayer().getUniqueId());
        cooldowns.remove(event.getPlayer().getUniqueId());
        noCooldown.remove(event.getPlayer().getUniqueId());
        saveEquipped();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        Player killer = victim.getKiller();
        if (killer == null || killer.getUniqueId().equals(victim.getUniqueId())) return;
        GemState state = equipped.get(victim.getUniqueId());
        if (state == null) return;

        state.pristine = Math.max(-3, state.pristine - 1);
        boolean tierLost = false;
        if (state.tier == 3) { state.tier = 2; tierLost = true; }
        else if (state.tier == 2) { state.tier = 1; tierLost = true; }
        if (tierLost) event.getDrops().add(makeUtility(Utility.UPGRADER, 1));

        updateMatchingGemItems(victim, state, event.getDrops());
        saveEquipped();
        removeDisplays(victim.getUniqueId());
        Bukkit.broadcastMessage("§c" + victim.getName() + " lost 1 Pristine after being defeated by " + killer.getName() + ".");
        if (tierLost) victim.sendMessage("§eYour gem dropped one tier. An Upgrader was dropped on death.");
        if (state.pristine == -3) victim.sendMessage("§cYour gem is now BROKEN. Use a Restoration Core to restore it to 0.");
    }

    private void ensureDisplays(Player p, GemState state) {
        List<ItemDisplay> list = orbitDisplays.get(p.getUniqueId());
        if (list != null && list.size() == 3 && list.stream().allMatch(Entity::isValid)) {
            ItemStack visual = visualGemStack(state);
            list.forEach(display -> display.setItemStack(visual.clone()));
            return;
        }
        removeDisplays(p.getUniqueId());
        list = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            ItemDisplay d = p.getWorld().spawn(p.getLocation(), ItemDisplay.class, display -> {
                display.setItemStack(visualGemStack(state));
                display.setBillboard(Display.Billboard.FIXED);
                display.setShadowRadius(0); display.setShadowStrength(0);
                display.setPersistent(false); display.setInvulnerable(true); display.setGravity(false);
                display.getPersistentDataContainer().set(displayKey, PersistentDataType.STRING, p.getUniqueId().toString());
            });
            list.add(d);
        }
        orbitDisplays.put(p.getUniqueId(), list);
    }

    private ItemStack visualGemStack(GemState state) {
        Gem g = findGem(state.id);
        if (g == null) return new ItemStack(Material.AMETHYST_SHARD);
        return makeGem(g, state.tier, state.pristine, state.token);
    }

    private void removeDisplays(UUID uuid) {
        List<ItemDisplay> list = orbitDisplays.remove(uuid);
        if (list != null) list.forEach(d -> { if (d.isValid()) d.remove(); });
    }

    private void tickPlayers() {
        ticks++;
        for (Player p : Bukkit.getOnlinePlayers()) {
            GemState state = equipped.get(p.getUniqueId());
            if (state == null || p.isDead()) continue;
            Gem g = findGem(state.id); if (g == null) continue;
            ensureDisplays(p, state);
            orbit(p, state);
            if (ticks % 5 == 0) {
                spawnAura(p, g, state);
                // Keep the requested low-profile trail at the player's feet while moving.
                if (p.getVelocity().getX() * p.getVelocity().getX() + p.getVelocity().getZ() * p.getVelocity().getZ() > 0.025) {
                    Location foot = p.getLocation().clone().subtract(0, 0.88, 0);
                    particle(p.getWorld(), g.aura1(), foot, 1, g.rgb(), 0.8f);
                }
            }
            if (ticks % 10 == 0) updateHud(p, g, state);
            Deque<Snapshot> q = history.computeIfAbsent(p.getUniqueId(), k -> new ArrayDeque<>());
            q.addLast(new Snapshot(p.getLocation().clone(), p.getHealth()));
            while (q.size() > 100) q.removeFirst();
        }
        bleedUntil.entrySet().removeIf(e -> e.getValue() < ticks);
    }

    private void orbit(Player p, GemState state) {
        List<ItemDisplay> list = orbitDisplays.get(p.getUniqueId()); if (list == null) return;
        double phase = ticks * 0.045;
        for (int i = 0; i < list.size(); i++) {
            double angle = phase + i * Math.PI * 2 / 3;
            Location at = p.getLocation().clone().add(Math.cos(angle) * 1.12,
                0.95 + Math.sin(phase * 1.4 + i) * 0.12, Math.sin(angle) * 1.12);
            ItemDisplay display = list.get(i);
            if (!display.isValid()) continue;
            display.teleport(at);
            display.setRotation((float) Math.toDegrees(-angle) + 90f, 0f);
        }
    }

    private void spawnAura(Player p, Gem g, GemState state) {
        Location base = p.getLocation(); World world = p.getWorld(); double phase = ticks * 0.075;
        // Reduced ambient load: two moving accents and a compact six-point foot ring.
        for (int i = 0; i < 2; i++) {
            double angle = phase + i * Math.PI;
            Location at = base.clone().add(Math.cos(angle) * 0.76, 0.48 + i * 0.55, Math.sin(angle) * 0.76);
            particle(world, g.aura1(), at, 1, g.rgb(), 0.8f);
        }
        for (int i = 0; i < 6; i++) {
            double angle = phase * 0.65 + i * Math.PI / 3;
            Location at = base.clone().add(Math.cos(angle) * 0.82, 0.06, Math.sin(angle) * 0.82);
            particle(world, "DUST", at, 1, auraColor(g, i), 0.85f);
        }
        // Awakened aura: subtle waist-height halo, not a screen/face-covering particle cloud.
        if (state.tier >= 3 && state.pristine > -3 && ticks % 10 == 0) {
            for (int i = 0; i < 5; i++) {
                double a = phase + i * Math.PI * 2 / 5;
                Location at = base.clone().add(Math.cos(a) * 0.62, 0.72, Math.sin(a) * 0.62);
                particle(world, g.aura2(), at, 1, g.rgb(), 0.95f);
            }
        }
    }

    private int auraColor(Gem gem, int index) {
        if (gem.id().equals("chrono") && index % 2 == 0) return 0x44E6E0;
        if (gem.id().equals("prism")) return java.awt.Color.HSBtoRGB((float) ((ticks * 0.006 + index / 6.0) % 1.0), 1f, 1f) & 0xFFFFFF;
        if (gem.id().equals("eclipse") && index % 3 == 0) return 0xECA34A;
        return gem.rgb();
    }

    private void updateHud(Player p, Gem g, GemState state) {
        long now = System.currentTimeMillis();
        long[] until = cooldowns.getOrDefault(p.getUniqueId(), new long[3]);
        String one = noCooldown.contains(p.getUniqueId()) ? "READY" : cooldownText(until[0], now);
        String two = state.tier >= 2 ? (noCooldown.contains(p.getUniqueId()) ? "READY" : cooldownText(until[1], now)) : "LOCKED";
        String ult = state.tier >= 3 ? (noCooldown.contains(p.getUniqueId()) ? "READY" : cooldownText(until[2], now)) : "LOCKED";
        if (state.pristine == -3) { one = "BROKEN"; two = "BROKEN"; ult = "BROKEN"; }
        Component hud = Component.text(g.name() + "  ", NamedTextColor.AQUA)
            .append(Component.text("I: " + one + "  ", one.equals("READY") ? NamedTextColor.GREEN : one.equals("BROKEN") ? NamedTextColor.RED : NamedTextColor.YELLOW))
            .append(Component.text("II: " + two + "  ", two.equals("READY") ? NamedTextColor.GREEN : two.equals("LOCKED") ? NamedTextColor.DARK_GRAY : two.equals("BROKEN") ? NamedTextColor.RED : NamedTextColor.YELLOW))
            .append(Component.text("ULT: " + ult, ult.equals("READY") ? NamedTextColor.LIGHT_PURPLE : ult.equals("LOCKED") ? NamedTextColor.DARK_GRAY : ult.equals("BROKEN") ? NamedTextColor.RED : NamedTextColor.YELLOW));
        p.sendActionBar(hud);
    }

    private String cooldownText(long until, long now) {
        long remaining = Math.max(0L, until - now);
        return remaining <= 0 ? "READY" : ("" + ((remaining + 999) / 1000) + "s");
    }

    private void particle(World world, String name, Location at, int count, int rgb, float size) {
        try {
            Particle particle = Particle.valueOf(name);
            if (name.equals("DUST")) {
                world.spawnParticle(particle, at, count, 0.015, 0.015, 0.015, 0,
                    new Particle.DustOptions(Color.fromRGB(rgb), size));
            } else if (name.equals("BLOCK") || name.equals("FALLING_DUST")) {
                world.spawnParticle(particle, at, count, 0.06, 0.06, 0.06, Material.MOSS_BLOCK.createBlockData());
            } else {
                world.spawnParticle(particle, at, count, 0.025, 0.025, 0.025, 0.002);
            }
        } catch (IllegalArgumentException ignored) { }
    }

    private void visualCast(Player p, Gem g, int slot, LivingEntity target) {
        Location center = p.getLocation();
        int ringPoints = slot == 3 ? 18 : 10;
        for (int ring = 0; ring < (slot == 3 ? 2 : 1); ring++) {
            double radius = 0.7 + ring * 0.85;
            for (int i = 0; i < ringPoints; i++) {
                double a = i * Math.PI * 2 / ringPoints;
                Location at = center.clone().add(Math.cos(a) * radius, 0.08 + ring * 0.16, Math.sin(a) * radius);
                particle(p.getWorld(), "DUST", at, 1, g.rgb(), 1.1f);
            }
        }
        if (target != null && target.isValid()) {
            Vector start = p.getEyeLocation().toVector();
            Vector end = target.getLocation().clone().add(0, 1, 0).toVector();
            Vector delta = end.clone().subtract(start);
            for (int i = 1; i <= 8; i++) {
                Location at = start.clone().add(delta.clone().multiply(i / 9.0)).toLocation(p.getWorld());
                particle(p.getWorld(), g.aura1(), at, 1, g.rgb(), 0.9f);
            }
            particle(p.getWorld(), g.aura2(), target.getLocation().add(0, 1, 0), slot == 3 ? 18 : 8, g.rgb(), 1.15f);
        }
        p.getWorld().playSound(p.getLocation(), Sound.ENTITY_ILLUSIONER_CAST_SPELL,
            0.65f, slot == 3 ? 0.75f : 1.25f);
    }

    private void cast(Player p, int slot) {
        GemState state = equipped.get(p.getUniqueId());
        if (state == null) { p.sendMessage("§cEquip a Bliss Gem first."); return; }
        Gem g = findGem(state.id); if (g == null) return;
        if (state.pristine == -3) { p.sendMessage("§cYour gem is broken. Use a Restoration Core first."); return; }
        if (slot == 2 && state.tier < 2) { p.sendMessage("§cAbility II is locked. Use an Upgrader with your gem in your offhand."); return; }
        if (slot == 3 && state.tier < 3) { p.sendMessage("§cYour ultimate is locked. You need to use a second Upgrader."); return; }
        long now = System.currentTimeMillis();
        long[] timers = cooldowns.computeIfAbsent(p.getUniqueId(), k -> new long[3]);
        if (!noCooldown.contains(p.getUniqueId()) && now < timers[slot - 1]) {
            p.sendMessage("§c" + (slot == 3 ? "Ultimate" : "Ability " + slot) + " cooldown: " + ((timers[slot - 1] - now + 999) / 1000) + "s");
            return;
        }
        long baseMillis = slot == 3 ? 60000L : 9000L;
        double reduction = Math.max(0, state.pristine) * 0.05;
        timers[slot - 1] = noCooldown.contains(p.getUniqueId()) ? now : now + (long) (baseMillis * (1.0 - reduction));
        LivingEntity target = lookTarget(p, 24);
        visualCast(p, g, slot, target);
        p.sendMessage("§d§l" + g.name() + " §7» §f" + (slot == 1 ? g.ability1() : slot == 2 ? g.ability2() : g.ultimate()));
        performAbility(p, g.id(), slot, target);
    }

    private List<LivingEntity> nearby(Player p, double radius) {
        return p.getNearbyEntities(radius, radius, radius).stream()
            .filter(e -> e instanceof LivingEntity && e != p)
            .map(e -> (LivingEntity) e).filter(e -> e.getWorld() == p.getWorld()).toList();
    }

    private LivingEntity lookTarget(Player p, double range) {
        Vector direction = p.getEyeLocation().getDirection().normalize();
        return nearby(p, range).stream().filter(e -> {
            Vector to = e.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector());
            double distance = to.length();
            return distance > 0 && distance <= range && direction.dot(to.normalize()) > 0.88;
        }).min(Comparator.comparingDouble(e -> e.getLocation().distanceSquared(p.getLocation()))).orElse(null);
    }

    private void damage(Player p, LivingEntity target, double amount) { if (target != null && target.isValid()) target.damage(amount, p); }
    private void potion(LivingEntity target, PotionEffectType type, int duration, int amplifier) {
        if (target != null) target.addPotionEffect(new PotionEffect(type, duration, amplifier, true, true, true));
    }
    private void push(Player p, LivingEntity target, double strength, double lift) {
        Vector v = target.getLocation().toVector().subtract(p.getLocation().toVector());
        if (v.lengthSquared() > 0) target.setVelocity(v.normalize().multiply(strength).setY(lift));
    }
    private void pull(Player p, LivingEntity target, double strength) {
        Vector v = p.getLocation().toVector().subtract(target.getLocation().toVector());
        if (v.lengthSquared() > 0) target.setVelocity(v.normalize().multiply(strength).setY(0.18));
    }
    private void dash(Player p, double horizontal, double vertical) {
        Vector v = p.getLocation().getDirection().normalize().multiply(horizontal); v.setY(vertical); p.setVelocity(v);
    }
    private void heal(Player p, double amount) { p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + amount)); }
    private void area(Player p, double radius, double damage, double knockback, double lift) {
        for (LivingEntity e : nearby(p, radius)) { damage(p, e, damage); push(p, e, knockback, lift); }
    }
    private void burst(Player p, String particle, int count, double radius, int rgb) {
        for (int i = 0; i < count; i++) {
            double x = ThreadLocalRandom.current().nextDouble(-radius, radius);
            double y = ThreadLocalRandom.current().nextDouble(0.1, 1.8);
            double z = ThreadLocalRandom.current().nextDouble(-radius, radius);
            particle(p.getWorld(), particle, p.getLocation().clone().add(x, y, z), 1, rgb, 1.0f);
        }
    }
    private void safeTeleport(Player p, Location to) {
        if (to.getWorld() == null) return;
        if (to.getBlock().isPassable() && to.clone().add(0, 1, 0).getBlock().isPassable()) p.teleport(to);
        else p.sendMessage("§7The destination is blocked.");
    }

    /** 72 individual ability branches; visuals and damage remain server-side. */
    private void performAbility(Player p, String id, int slot, LivingEntity target) {
        Vector look = p.getLocation().getDirection().normalize();
        List<LivingEntity> close = nearby(p, 5);
        switch (id) {
            case "tide" -> {
                if (slot == 1) { dash(p, 1.75, 0.22); close.forEach(e -> { damage(p,e,5); push(p,e,1.0,0.25); }); burst(p,"SPLASH",24,2,0x25DFFF); }
                else if (slot == 2) { for (LivingEntity e : nearby(p,8)) { pull(p,e,0.9); potion(e,PotionEffectType.SLOWNESS,80,2); potion(e,PotionEffectType.MINING_FATIGUE,80,1); damage(p,e,2); } burst(p,"BUBBLE",28,3,0x25DFFF); }
                else { area(p,10,11,1.65,0.7); nearby(p,10).forEach(e -> e.setFireTicks(0)); burst(p,"SPLASH",60,4,0x25DFFF); }
            }
            case "gale" -> {
                if (slot == 1) { dash(p,0.85,1.35); for (Entity e : p.getNearbyEntities(3,3,3)) if (e instanceof Projectile) e.setVelocity(e.getVelocity().multiply(-1)); burst(p,"CLOUD",20,2,0xEAF7FF); }
                else if (slot == 2) { damage(p,target,7); if (target != null) push(p,target,1.8,0.35); burst(p,"CLOUD",18,2,0xEAF7FF); }
                else { for (int n=0;n<3;n++) { final int wave=n; Bukkit.getScheduler().runTaskLater(this,()->nearby(p,8).forEach(e->{damage(p,e,4);push(p,e,0.35,1.0+wave*0.1);}),n*8L); } burst(p,"CLOUD",55,4,0xEAF7FF); }
            }
            case "terra" -> {
                if (slot == 1) { damage(p,target,9); if(target!=null)push(p,target,1.1,0.65); burst(p,"BLOCK",22,2,0x7B673F); }
                else if (slot == 2) { for(LivingEntity e:nearby(p,4)){potion(e,PotionEffectType.SLOWNESS,50,4);damage(p,e,2);}potion(p,PotionEffectType.RESISTANCE,50,1);burst(p,"BLOCK",32,1.5,0x7B673F); }
                else { for(LivingEntity e:nearby(p,9)){damage(p,e,13);push(p,e,0.8,1.45);potion(e,PotionEffectType.SLOWNESS,50,1);}burst(p,"BLOCK",70,4,0x7B673F); }
            }
            case "pyre" -> {
                if (slot == 1) { for(LivingEntity e:nearby(p,5)){e.setFireTicks(100);damage(p,e,6);push(p,e,0.65,0.2);}burst(p,"FLAME",28,2,0xFF6A16); }
                else if (slot == 2) { dash(p,1.65,0.18);for(LivingEntity e:nearby(p,4)){e.setFireTicks(100);damage(p,e,5);}burst(p,"FLAME",32,2,0xFF6A16); }
                else { potion(p,PotionEffectType.FIRE_RESISTANCE,100,0);area(p,8,15,1.25,0.75);nearby(p,8).forEach(e->e.setFireTicks(140));burst(p,"LAVA",75,4,0xFF6A16); }
            }
            case "alloy" -> {
                if (slot == 1) { potion(p,PotionEffectType.RESISTANCE,100,2);potion(p,PotionEffectType.ABSORPTION,100,2); }
                else if (slot == 2) { damage(p,target,8);if(target!=null){potion(target,PotionEffectType.WEAKNESS,60,1);push(p,target,1.0,0.2);}burst(p,"CRIT",20,2,0xC7D1D8); }
                else { for(LivingEntity e:nearby(p,9)){pull(p,e,1.3);potion(e,PotionEffectType.SLOWNESS,50,2);damage(p,e,12);push(p,e,0.3,0.9);}burst(p,"CRIT",65,3,0xC7D1D8); }
            }
            case "wraith" -> {
                if (slot == 1) { if(target!=null){soulTethers.put(p.getUniqueId(),target.getUniqueId());damage(p,target,3);potion(target,PotionEffectType.GLOWING,100,0);} }
                else if (slot == 2) { potion(p,PotionEffectType.INVISIBILITY,40,0);potion(p,PotionEffectType.SPEED,40,1); }
                else { potion(p,PotionEffectType.REGENERATION,120,1);for(LivingEntity e:nearby(p,8)){damage(p,e,8);potion(e,PotionEffectType.GLOWING,100,0);}burst(p,"SOUL",45,3,0x48D9D0); }
            }
            case "flora" -> {
                if (slot == 1) { if(target!=null){damage(p,target,4);pull(p,target,1.2);potion(target,PotionEffectType.WITHER,50,0);}burst(p,"CHERRY_LEAVES",20,2,0xF58BCB); }
                else if (slot == 2) { for(LivingEntity e:nearby(p,5)){potion(e,PotionEffectType.SLOWNESS,55,6);damage(p,e,2);}burst(p,"HAPPY_VILLAGER",24,2,0xF58BCB); }
                else { potion(p,PotionEffectType.REGENERATION,160,2);for(Player ally:p.getWorld().getPlayers())if(ally.getLocation().distanceSquared(p.getLocation())<=100)potion(ally,PotionEffectType.REGENERATION,120,1);for(LivingEntity e:nearby(p,9)){damage(p,e,8);potion(e,PotionEffectType.SLOWNESS,100,3);potion(e,PotionEffectType.WITHER,80,0);}burst(p,"CHERRY_LEAVES",65,4,0xF58BCB); }
            }
            case "rift" -> {
                if (slot == 1) { safeTeleport(p,p.getLocation().add(look.multiply(12)));burst(p,"PORTAL",22,1.5,0x9C42E8); }
                else if (slot == 2) { if(target!=null){Location a=p.getLocation().clone(),b=target.getLocation().clone();safeTeleport(p,b);target.teleport(a);} }
                else { for(LivingEntity e:nearby(p,10))pull(p,e,1.8);delayedRing(p,3,8,9,7,"REVERSE_PORTAL");burst(p,"PORTAL",65,4,0x9C42E8); }
            }
            case "chrono" -> {
                if (slot == 1) { Deque<Snapshot> q=history.get(p.getUniqueId());if(q!=null&&q.size()>80){Snapshot s=q.stream().skip(Math.max(0,q.size()-80)).findFirst().orElse(null);if(s!=null){safeTeleport(p,s.location().clone());p.setHealth(Math.max(1,Math.min(p.getMaxHealth(),s.health())));}}else p.sendMessage("§7Rewind needs four seconds of recorded history."); }
                else if (slot == 2) { if(target!=null){potion(target,PotionEffectType.SLOWNESS,100,4);potion(target,PotionEffectType.MINING_FATIGUE,100,2);} }
                else { for(LivingEntity e:nearby(p,9)){potion(e,PotionEffectType.SLOWNESS,80,6);potion(e,PotionEffectType.JUMP_BOOST,80,128);damage(p,e,4);}potion(p,PotionEffectType.SPEED,80,1);burst(p,"END_ROD",45,3,0xE7C65B); }
            }
            case "prism" -> {
                if (slot == 1) { for(int i=0;i<3;i++){Snowball shard=p.launchProjectile(Snowball.class);Vector spread=look.clone().add(new Vector((i-1)*0.045,0,0)).normalize();shard.setVelocity(spread.multiply(1.9));particle(p.getWorld(),"END_ROD",shard.getLocation(),3,0xD77BFF,1.1f);} }
                else if (slot == 2) { potion(p,PotionEffectType.ABSORPTION,100,3);potion(p,PotionEffectType.RESISTANCE,60,1);for(LivingEntity e:nearby(p,3)){damage(p,e,4);push(p,e,0.8,0.4);}burst(p,"END_ROD",28,2,0xD77BFF); }
                else { for(LivingEntity e:nearby(p,10)){damage(p,e,14);potion(e,PotionEffectType.GLOWING,80,0);push(p,e,0.9,1.0);}burst(p,"END_ROD",80,4,0xD77BFF); }
            }
            case "mire" -> {
                if (slot == 1) { if(target!=null){damage(p,target,5);potion(target,PotionEffectType.BLINDNESS,45,0);potion(target,PotionEffectType.SLOWNESS,70,2);potion(target,PotionEffectType.JUMP_BOOST,70,128);}burst(p,"FALLING_DUST",18,2,0x60452E); }
                else if (slot == 2) { dash(p,1.5,0.12);for(LivingEntity e:nearby(p,3))potion(e,PotionEffectType.SLOWNESS,70,2); }
                else { for(LivingEntity e:nearby(p,9)){potion(e,PotionEffectType.SLOWNESS,100,5);potion(e,PotionEffectType.BLINDNESS,50,0);damage(p,e,9);pull(p,e,0.55);}burst(p,"BUBBLE",60,4,0x60452E); }
            }
            case "magma" -> {
                if (slot == 1) { damage(p,target,7);if(target!=null){target.setFireTicks(80);push(p,target,0.8,0.5);}burst(p,"LAVA",22,2,0xFF5A12); }
                else if (slot == 2) { potion(p,PotionEffectType.FIRE_RESISTANCE,120,0);potion(p,PotionEffectType.RESISTANCE,80,1); }
                else { for(LivingEntity e:nearby(p,9)){damage(p,e,14);e.setFireTicks(120);push(p,e,0.8,1.1);}burst(p,"DRIPPING_LAVA",60,4,0xFF5A12); }
            }
            case "cinder" -> {
                if (slot == 1) { for(LivingEntity e:nearby(p,6)){potion(e,PotionEffectType.BLINDNESS,55,0);potion(e,PotionEffectType.WEAKNESS,80,1);e.setFireTicks(40);}burst(p,"ASH",38,3,0xA6A6A6); }
                else if (slot == 2) { dash(p,1.45,0.1);for(LivingEntity e:nearby(p,3)){damage(p,e,4);potion(e,PotionEffectType.WITHER,50,0);}burst(p,"WHITE_ASH",30,2,0xA6A6A6); }
                else { for(LivingEntity e:nearby(p,10)){potion(e,PotionEffectType.BLINDNESS,100,0);potion(e,PotionEffectType.WITHER,100,1);potion(e,PotionEffectType.SLOWNESS,100,1);damage(p,e,8);}burst(p,"ASH",75,4,0xA6A6A6); }
            }
            case "haze" -> {
                if (slot == 1) { potion(p,PotionEffectType.INVISIBILITY,50,0);for(LivingEntity e:nearby(p,4))potion(e,PotionEffectType.BLINDNESS,30,0);burst(p,"LARGE_SMOKE",40,2,0xA6A6B8); }
                else if (slot == 2) { if(target!=null){potion(target,PotionEffectType.NAUSEA,70,0);potion(target,PotionEffectType.SLOWNESS,60,1);potion(target,PotionEffectType.WEAKNESS,50,0);}burst(p,"CAMPFIRE_COSY_SMOKE",22,2,0xA6A6B8); }
                else { for(LivingEntity e:nearby(p,12)){potion(e,PotionEffectType.BLINDNESS,100,0);potion(e,PotionEffectType.GLOWING,100,0);potion(e,PotionEffectType.SLOWNESS,60,0);}potion(p,PotionEffectType.NIGHT_VISION,120,0);burst(p,"LARGE_SMOKE",90,5,0xA6A6B8); }
            }
            case "glacier" -> {
                if (slot == 1) { damage(p,target,8);if(target!=null){potion(target,PotionEffectType.SLOWNESS,80,2);push(p,target,0.7,0.4);}burst(p,"SNOWFLAKE",22,2,0xBDEEFF); }
                else if (slot == 2) { potion(p,PotionEffectType.SPEED,100,1);potion(p,PotionEffectType.JUMP_BOOST,100,1);for(int i=1;i<=5;i++)particle(p.getWorld(),"SNOWFLAKE",p.getLocation().add(look.clone().multiply(i)),3,0xBDEEFF,1); }
                else { for(LivingEntity e:nearby(p,8)){potion(e,PotionEffectType.SLOWNESS,65,8);damage(p,e,12);push(p,e,0.25,0.2);}burst(p,"SNOWFLAKE",70,4,0xBDEEFF); }
            }
            case "crimson" -> {
                if (slot == 1) { damage(p,target,7);heal(p,5); }
                else if (slot == 2) { empoweredHits.add(p.getUniqueId());potion(p,PotionEffectType.STRENGTH,100,1);p.sendMessage("§cYour next melee hit causes a bleeding wound."); }
                else { potion(p,PotionEffectType.SPEED,200,1);potion(p,PotionEffectType.STRENGTH,200,2);potion(p,PotionEffectType.REGENERATION,200,1); }
            }
            case "vapor" -> {
                if (slot == 1) { Location side=p.getLocation().clone().add(p.getLocation().getDirection().rotateAroundY(Math.PI/2).multiply(2));safeTeleport(p,side);potion(p,PotionEffectType.INVISIBILITY,35,0);particle(p.getWorld(),"CLOUD",p.getLocation().add(look.multiply(3)),24,0xB8E9F5,1); }
                else if (slot == 2) { p.setFireTicks(0);potion(p,PotionEffectType.REGENERATION,80,1);potion(p,PotionEffectType.SPEED,100,1); }
                else { for(LivingEntity e:nearby(p,10)){potion(e,PotionEffectType.NAUSEA,90,0);potion(e,PotionEffectType.SLOWNESS,80,2);damage(p,e,7);}potion(p,PotionEffectType.SPEED,100,1);burst(p,"CLOUD",70,4,0xB8E9F5); }
            }
            case "toxin" -> {
                if (slot == 1) { dash(p,1.25,0.15);for(LivingEntity e:nearby(p,3)){damage(p,e,4);potion(e,PotionEffectType.POISON,100,1);potion(e,PotionEffectType.HUNGER,100,1);} }
                else if (slot == 2) { damage(p,target,7);if(target!=null)potion(target,PotionEffectType.POISON,80,1);burst(p,"ENTITY_EFFECT",20,2,0xA3F02B); }
                else { for(LivingEntity e:nearby(p,10)){potion(e,PotionEffectType.POISON,140,2);potion(e,PotionEffectType.WEAKNESS,120,1);damage(p,e,6);}burst(p,"ENTITY_EFFECT",85,4,0xA3F02B); }
            }
            case "phantom" -> {
                if (slot == 1) { for(LivingEntity e:nearby(p,6)){potion(e,PotionEffectType.NAUSEA,80,0);potion(e,PotionEffectType.SLOWNESS,80,3);}burst(p,"WITCH",28,3,0xC6A0FF); }
                else if (slot == 2) { if(target!=null){Location behind=target.getLocation().clone().subtract(target.getLocation().getDirection().multiply(1.5));safeTeleport(p,behind);damage(p,target,7);potion(target,PotionEffectType.WEAKNESS,50,1);} }
                else { for(LivingEntity e:nearby(p,9)){potion(e,PotionEffectType.NAUSEA,120,0);potion(e,PotionEffectType.BLINDNESS,60,0);damage(p,e,12);}burst(p,"WITCH",75,4,0xC6A0FF); }
            }
            case "volt" -> {
                if (slot == 1) { if(target!=null){damage(p,target,8);potion(target,PotionEffectType.WEAKNESS,60,0);p.getWorld().strikeLightningEffect(target.getLocation());for(LivingEntity e:nearby(p,4))if(e!=target){damage(p,e,3);break;}} }
                else if (slot == 2) { Location from=p.getLocation().clone();safeTeleport(p,from.add(look.multiply(5)));for(LivingEntity e:nearby(p,3)){damage(p,e,5);p.getWorld().strikeLightningEffect(e.getLocation());} }
                else { for(LivingEntity e:nearby(p,10)){p.getWorld().strikeLightningEffect(e.getLocation());damage(p,e,14);push(p,e,1.2,0.8);}burst(p,"ELECTRIC_SPARK",65,4,0xFFF05A); }
            }
            case "orbit" -> {
                if (slot == 1) { if(target!=null){target.setVelocity(new Vector(0,1.5,0));Bukkit.getScheduler().runTaskLater(this,()->{if(target.isValid()){target.setVelocity(new Vector(0,-1.8,0));damage(p,target,6);}},12); } }
                else if (slot == 2) { for(Entity e:p.getNearbyEntities(6,6,6)){if(e instanceof LivingEntity le && le!=p)push(p,le,1.7,0.35);else if(e instanceof Projectile)e.setVelocity(e.getVelocity().multiply(-1));} }
                else { for(LivingEntity e:nearby(p,10)){pull(p,e,1.45);potion(e,PotionEffectType.SLOWNESS,80,4);damage(p,e,10);}delayedRing(p,3,10,8,4,"REVERSE_PORTAL"); }
            }
            case "eclipse" -> {
                if (slot == 1) { potion(p,PotionEffectType.INVISIBILITY,45,0);potion(p,PotionEffectType.SPEED,50,2);for(LivingEntity e:nearby(p,3))potion(e,PotionEffectType.BLINDNESS,30,0); }
                else if (slot == 2) { if(target!=null){damage(p,target,5);potion(target,PotionEffectType.DARKNESS,70,0);potion(target,PotionEffectType.SLOWNESS,70,4);pull(p,target,0.7);}burst(p,"SQUID_INK",22,2,0x17121F); }
                else { for(LivingEntity e:nearby(p,10)){damage(p,e,10);potion(e,PotionEffectType.DARKNESS,100,0);push(p,e,0.5,0.3);}potion(p,PotionEffectType.SPEED,100,2);burst(p,"SQUID_INK",65,4,0x17121F); }
            }
            case "echo" -> {
                if (slot == 1) { damage(p,target,9);if(target!=null)push(p,target,1.2,0.45);burst(p,"SCULK_SOUL",24,2,0x39C9B6); }
                else if (slot == 2) { for(LivingEntity e:nearby(p,6)){damage(p,e,4);push(p,e,1.8,0.35);potion(e,PotionEffectType.WEAKNESS,40,0);}p.getWorld().playSound(p.getLocation(),Sound.BLOCK_BELL_USE,1,0.6f); }
                else { for(int n=0;n<4;n++){final int wave=n;Bukkit.getScheduler().runTaskLater(this,()->{area(p,7+wave,4,1.0,0.45);burst(p,"SCULK_SOUL",22,3+wave,0x39C9B6);},wave*8L);} }
            }
            case "decay" -> {
                if (slot == 1) { for(LivingEntity e:nearby(p,4)){potion(e,PotionEffectType.WITHER,80,1);potion(e,PotionEffectType.HUNGER,80,1);damage(p,e,4);}burst(p,"SPORE_BLOSSOM_AIR",28,2,0x59405D); }
                else if (slot == 2) { if(target!=null){potion(target,PotionEffectType.WITHER,100,1);damage(p,target,5);heal(p,2);} }
                else { for(LivingEntity e:nearby(p,9)){potion(e,PotionEffectType.WITHER,140,2);potion(e,PotionEffectType.WEAKNESS,100,1);damage(p,e,10);heal(p,1.5);}burst(p,"ASH",70,4,0x59405D); }
            }
            default -> p.sendMessage("§cUnknown gem ability.");
        }
    }

    private void delayedRing(Player p, int repeats, long delay, double radius, double damage, String particleName) {
        final BukkitTask[] task = new BukkitTask[1];
        task[0] = Bukkit.getScheduler().runTaskTimer(this, new Runnable() {
            int n = 0;
            @Override public void run() {
                if (!p.isOnline() || n++ >= repeats) { task[0].cancel(); return; }
                for (LivingEntity e : nearby(p, radius)) { damage(p, e, damage); push(p, e, 0.45, 0.25); }
                burst(p, particleName, 14, radius / 2, 0x9C42E8);
            }
        }, 0L, delay);
    }

    @EventHandler public void onTetherDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        UUID tethered = soulTethers.get(victim.getUniqueId()); if (tethered == null) return;
        Entity entity = Bukkit.getEntity(tethered);
        if (entity instanceof LivingEntity linked && linked.isValid()) {
            double transferred = event.getFinalDamage() * 0.35;
            Bukkit.getScheduler().runTask(this, () -> { if (linked.isValid()) linked.damage(transferred, victim); });
        }
    }

    @EventHandler public void onMelee(EntityDamageByEntityEvent event) {
        Player attacker = null;
        if (event.getDamager() instanceof Player player) attacker = player;
        else if (event.getDamager() instanceof Projectile projectile && projectile.getShooter() instanceof Player player) attacker = player;
        if (attacker == null) return;
        UUID id = attacker.getUniqueId();
        UUID tether = soulTethers.get(id);
        if (tether != null && event.getEntity() instanceof LivingEntity victim && victim.getUniqueId().equals(tether)) soulTethers.remove(id);
        if (event.getEntity() instanceof LivingEntity victim && empoweredHits.remove(id)) {
            event.setDamage(event.getDamage() + 4);
            bleedUntil.put(victim.getUniqueId(), ticks + 80);
            victim.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, 80, 0, true, true, true));
            attacker.sendMessage("§cHemorrhage triggered!");
        }
    }

    @EventHandler public void onProjectileHit(ProjectileHitEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player shooter)) return;
        GemState state = equipped.get(shooter.getUniqueId());
        if (state == null || !state.id.equals("prism")) return;
        if (event.getHitEntity() instanceof LivingEntity target) {
            target.damage(4, shooter);
            particle(target.getWorld(), "END_ROD", target.getLocation().add(0,1,0), 10, 0xD77BFF, 1.2f);
        }
    }

    private String roman(int tier) { return tier == 1 ? "I" : tier == 2 ? "II" : "III"; }
    private String conditionName(int pristine) {
        return switch (pristine) {
            case 3 -> "Perfect"; case 2 -> "Pristine"; case 1 -> "Polished"; case 0 -> "Normal";
            case -1 -> "Cracked"; case -2 -> "Heavily Cracked"; default -> "Broken";
        };
    }
    private String pristineColor(int pristine) { return pristine < 0 ? "§c" : pristine > 0 ? "§a" : "§f"; }
    private int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }
}

