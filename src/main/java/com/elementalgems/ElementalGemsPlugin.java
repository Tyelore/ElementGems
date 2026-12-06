package com.elementalgems;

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
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * ElementGems - 24 Bliss Gems for Paper 26.1.2.
 * All combat logic is server-side. Effects that cannot be represented faithfully
 * by the Bukkit API are implemented as safe gameplay equivalents and documented
 * in ability lore/messages rather than using client-only tricks.
 */
public final class ElementalGemsPlugin extends JavaPlugin implements Listener {
    private record Gem(String id, String name, Material icon, int rgb,
                       String aura1, String aura2, String main1, String main2, String ultimate) {}
    private record Snapshot(Location location, double health) {}

    private static final List<Gem> GEMS = List.of(
        gem("tide","Tide",Material.HEART_OF_THE_SEA,0x25DFFF,"FALLING_WATER","SPLASH","Riptide Dash","Whirlpool Trap","Tsunami Surge"),
        gem("gale","Gale",Material.FEATHER,0xEAF7FF,"SMALL_GUST","CLOUD","Gale Vault","Vacuum Slash","Eye of the Tempest"),
        gem("terra","Terra",Material.MOSS_BLOCK,0x7B673F,"BLOCK","HAPPY_VILLAGER","Boulder Toss","Stonewall","Tectonic Cataclysm"),
        gem("pyre","Pyre",Material.BLAZE_POWDER,0xFF6A16,"FLAME","LAVA","Flame Lash","Cinder Dash","Supernova"),
        gem("alloy","Alloy",Material.IRON_INGOT,0xC7D1D8,"CRIT","ELECTRIC_SPARK","Ironclad Guard","Shrapnel Shot","Magnetic Storm"),
        gem("wraith","Wraith",Material.SOUL_LANTERN,0x48D9D0,"SOUL_FIRE_FLAME","SOUL","Soul Tether","Astral Phase","Phantom Legion"),
        gem("flora","Flora",Material.PINK_PETALS,0xF58BCB,"CHERRY_LEAVES","HAPPY_VILLAGER","Thorn Whip","Overgrowth Snare","Wrath of the Wild"),
        gem("rift","Rift",Material.ENDER_PEARL,0x9C42E8,"PORTAL","REVERSE_PORTAL","Rift Blink","Spatial Swap","Dimensional Collapse"),
        gem("chrono","Chrono",Material.CLOCK,0xE7C65B,"ENCHANT","END_ROD","Chrono Rewind","Temporal Slow","Stasis Dome"),
        gem("prism","Prism",Material.AMETHYST_SHARD,0xD77BFF,"END_ROD","WITCH","Prism Volley","Geode Barrier","Cataclysmic Shatter"),
        gem("mire","Mire",Material.MUD,0x60452E,"FALLING_DUST","BUBBLE","Mire Splash","Bog Slide","Quagmire Pit"),
        gem("magma","Magma",Material.MAGMA_BLOCK,0xFF5A12,"DRIPPING_LAVA","SMOKE","Magma Lob","Obsidian Skin","Volcanic Eruption"),
        gem("cinder","Cinder",Material.FIRE_CHARGE,0xA6A6A6,"ASH","WHITE_ASH","Cinder Blind","Ember Step","Pyroclastic Cloud"),
        gem("haze","Haze",Material.GRAY_DYE,0xA6A6B8,"CAMPFIRE_COSY_SMOKE","LARGE_SMOKE","Smokescreen","Choke Bomb","Phantom Haze"),
        gem("glacier","Glacier",Material.PACKED_ICE,0xBDEEFF,"SNOWFLAKE","END_ROD","Frost Lance","Glacial Path","Absolute Zero"),
        gem("crimson","Crimson",Material.REDSTONE,0xB51235,"DAMAGE_INDICATOR","DRIPPING_WATER","Crimson Siphon","Hemorrhage Strike","Blood Moon Frenzy"),
        gem("vapor","Vapor",Material.PHANTOM_MEMBRANE,0xB8E9F5,"CLOUD","WHITE_ASH","Mirage Decoy","Dew Veil","Labyrinth of Fog"),
        gem("toxin","Toxin",Material.SLIME_BALL,0xA3F02B,"ENTITY_EFFECT","BUBBLE","Venom Fang","Acid Spit","Plague Miasma"),
        gem("phantom","Phantom",Material.AMETHYST_CLUSTER,0xC6A0FF,"WITCH","ENCHANT","Lullaby Pulse","Nightmare Jolt","Infinite Slumber"),
        gem("volt","Volt",Material.LIGHTNING_ROD,0xFFF05A,"ELECTRIC_SPARK","CRIT","Arc Bolt","Flash Step","Wrath of Zeus"),
        gem("orbit","Orbit",Material.ENDER_EYE,0x7134B8,"REVERSE_PORTAL","PORTAL","Orbit Slam","Repulse Wave","Singularity"),
        gem("eclipse","Eclipse",Material.BLACK_DYE,0x17121F,"SQUID_INK","SMOKE","Umbral Dive","Dark Tendrils","Total Eclipse"),
        gem("echo","Echo",Material.SCULK,0x39C9B6,"SCULK_SOUL","SONIC_BOOM","Sonic Boom","Concussion Bell","Catastrophic Resonance"),
        gem("decay","Decay",Material.FERMENTED_SPIDER_EYE,0x59405D,"SPORE_BLOSSOM_AIR","ASH","Spore Burst","Parasite Bite","Necrotic Bloom")
    );

    private final Map<UUID,String> equipped = new HashMap<>();
    private final Map<UUID,List<ItemDisplay>> orbitDisplays = new HashMap<>();
    private final Map<UUID,Long> cooldowns = new HashMap<>();
    private final Map<UUID,Deque<Snapshot>> history = new HashMap<>();
    private final Map<UUID,UUID> soulTethers = new HashMap<>();
    private final Set<UUID> empoweredHits = new HashSet<>();
    private final Map<UUID,Long> bleedUntil = new HashMap<>();
    private NamespacedKey gemKey;
    private NamespacedKey displayKey;
    private long ticks;
    private BukkitTask auraTask;

    private static Gem gem(String id,String name,Material icon,int rgb,String a,String b,String m1,String m2,String ult) {
        return new Gem(id,name,icon,rgb,a,b,m1,m2,ult);
    }

    @Override public void onEnable() {
        gemKey = new NamespacedKey(this,"bliss_gem");
        displayKey = new NamespacedKey(this,"orbit_owner");
        for (String key : getConfig().getKeys(false)) {
            try { equipped.put(UUID.fromString(key), getConfig().getString(key)); } catch (IllegalArgumentException ignored) {}
        }
        Objects.requireNonNull(getCommand("gem")).setExecutor(this);
        Objects.requireNonNull(getCommand("ability")).setExecutor(this);
        Objects.requireNonNull(getCommand("ultimate")).setExecutor(this);
        getServer().getPluginManager().registerEvents(this,this);
        auraTask = Bukkit.getScheduler().runTaskTimer(this, this::tickPlayers, 1L, 2L);
        getLogger().info("Loaded " + GEMS.size() + " Bliss Gems and 72 ability handlers.");
    }

    @Override public void onDisable() {
        if (auraTask != null) auraTask.cancel();
        orbitDisplays.values().forEach(list -> list.forEach(e -> { if (e.isValid()) e.remove(); }));
        orbitDisplays.clear();
        saveEquipped();
    }

    private void saveEquipped() {
        getConfig().getKeys(false).forEach(k -> getConfig().set(k,null));
        equipped.forEach((uuid,id) -> getConfig().set(uuid.toString(),id));
        saveConfig();
    }

    @Override public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("gem")) return gemCommand(sender,args);
        if (!(sender instanceof Player player)) { sender.sendMessage("Players only."); return true; }
        if (command.getName().equalsIgnoreCase("ability")) {
            if (args.length != 1 || !(args[0].equals("1") || args[0].equals("2"))) {
                player.sendMessage("§bUsage: /ability <1|2>"); return true;
            }
            cast(player,Integer.parseInt(args[0])); return true;
        }
        if (command.getName().equalsIgnoreCase("ultimate")) { cast(player,3); return true; }
        return false;
    }

    private boolean gemCommand(CommandSender sender,String[] args) {
        if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
            sender.sendMessage("§b§lTHE 24 BLISS GEMS");
            sender.sendMessage("§f" + String.join("§7 • §f",GEMS.stream().map(Gem::name).toList())); return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("unequip") && sender instanceof Player p) {
            unequip(p); return true;
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("equip") && sender instanceof Player p) {
            Gem g=findGem(args[1]); if(g==null){p.sendMessage("§cUnknown gem. Use /gem list.");return true;} equip(p,g);return true;
        }
        if (args.length >= 2 && args[0].equalsIgnoreCase("give")) {
            if (!sender.hasPermission("elementgems.admin")) { sender.sendMessage("§cYou don't have permission."); return true; }
            Gem g=findGem(args[1]); if(g==null){sender.sendMessage("§cUnknown gem. Use /gem list.");return true;}
            Player target=args.length>=3?Bukkit.getPlayerExact(args[2]):(sender instanceof Player p?p:null);
            if(target==null){sender.sendMessage("§cUsage: /gem give <element> <online-player>");return true;}
            target.getInventory().addItem(makeGem(g)).values().forEach(item->target.getWorld().dropItemNaturally(target.getLocation(),item));
            sender.sendMessage("§aGave " + g.name() + " Bliss Gem to " + target.getName()+"."); return true;
        }
        sender.sendMessage("§b/gem list §7| §b/gem give <element> <player> §7| §b/gem equip <element> §7| §b/gem unequip");
        return true;
    }

    private ItemStack makeGem(Gem g) {
        ItemStack item=new ItemStack(g.icon()); ItemMeta meta=item.getItemMeta();
        meta.setDisplayName("§b§l"+g.name()+" Bliss Gem");
        meta.setLore(List.of("§7A relic infused with elemental power.","§8Right-click to equip this gem.","§bMain I: §f"+g.main1(),"§bMain II: §f"+g.main2(),"§dUltimate: §f"+g.ultimate()));
        meta.getPersistentDataContainer().set(gemKey,PersistentDataType.STRING,g.id()); item.setItemMeta(meta); return item;
    }

    @EventHandler public void onGemUse(PlayerInteractEvent event) {
        if(event.getHand()!=EquipmentSlot.HAND) return;
        Action action=event.getAction(); if(action!=Action.RIGHT_CLICK_AIR && action!=Action.RIGHT_CLICK_BLOCK) return;
        ItemStack item=event.getItem(); if(item==null || !item.hasItemMeta()) return;
        String id=item.getItemMeta().getPersistentDataContainer().get(gemKey,PersistentDataType.STRING);
        if(id==null) return; Gem g=findGem(id); if(g==null)return;
        event.setCancelled(true); equip(event.getPlayer(),g);
    }

    private void equip(Player p,Gem g) {
        equipped.put(p.getUniqueId(),g.id()); saveEquipped(); ensureDisplays(p,g);
        p.sendMessage("§aEquipped §b§l"+g.name()+"§a. Your Bliss Gem now orbits you.");
        p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,0.8f,1.4f);
    }
    private void unequip(Player p) {
        equipped.remove(p.getUniqueId()); removeDisplays(p.getUniqueId()); saveEquipped();
        p.sendMessage("§7Your Bliss Gem aura has been unequipped.");
    }
    private Gem findGem(String id) { return GEMS.stream().filter(g->g.id().equalsIgnoreCase(id)||g.name().equalsIgnoreCase(id)).findFirst().orElse(null); }

    @EventHandler public void onJoin(PlayerJoinEvent e) { String id=equipped.get(e.getPlayer().getUniqueId()); Gem g=id==null?null:findGem(id); if(g!=null) Bukkit.getScheduler().runTask(this,()->ensureDisplays(e.getPlayer(),g)); }
    @EventHandler public void onQuit(PlayerQuitEvent e) { removeDisplays(e.getPlayer().getUniqueId()); history.remove(e.getPlayer().getUniqueId()); }

    private void removeDisplays(UUID id) {
        List<ItemDisplay> list=orbitDisplays.remove(id); if(list!=null)list.forEach(d->{if(d.isValid())d.remove();});
    }
    private void ensureDisplays(Player p,Gem g) {
        List<ItemDisplay> list=orbitDisplays.get(p.getUniqueId());
        if(list!=null && list.size()==3 && list.stream().allMatch(Entity::isValid)) {
            list.forEach(d->d.setItemStack(new ItemStack(g.icon()))); return;
        }
        removeDisplays(p.getUniqueId()); list=new ArrayList<>();
        for(int i=0;i<3;i++) {
            ItemDisplay d=p.getWorld().spawn(p.getLocation(),ItemDisplay.class,display->{
                display.setItemStack(new ItemStack(g.icon())); display.setBillboard(Display.Billboard.FIXED);
                display.setShadowRadius(0); display.setShadowStrength(0); display.setPersistent(false);
                display.setInvulnerable(true); display.setGravity(false);
                display.getPersistentDataContainer().set(displayKey,PersistentDataType.STRING,p.getUniqueId().toString());
            }); list.add(d);
        }
        orbitDisplays.put(p.getUniqueId(),list);
    }

    private void tickPlayers() {
        ticks++;
        for(Player p:Bukkit.getOnlinePlayers()) {
            String id=equipped.get(p.getUniqueId()); if(id==null || p.isDead())continue;
            Gem g=findGem(id); if(g==null)continue;
            ensureDisplays(p,g); orbit(p,g);
            if(ticks%2==0)spawnAura(p,g);
            Deque<Snapshot> q=history.computeIfAbsent(p.getUniqueId(),k->new ArrayDeque<>());
            q.addLast(new Snapshot(p.getLocation().clone(),p.getHealth())); while(q.size()>100)q.removeFirst();
        }
        // Expire damage-over-time marks.
        bleedUntil.entrySet().removeIf(e->e.getValue()<ticks);
    }

    private void orbit(Player p,Gem g) {
        List<ItemDisplay> list=orbitDisplays.get(p.getUniqueId()); if(list==null)return;
        double phase=ticks*0.055;
        for(int i=0;i<list.size();i++) {
            double a=phase+i*Math.PI*2/3;
            Location loc=p.getLocation().clone().add(Math.cos(a)*0.95,1.15+Math.sin(phase*1.7+i)*0.17,Math.sin(a)*0.95);
            ItemDisplay d=list.get(i); if(!d.isValid())continue;
            if(d.getWorld()!=p.getWorld())d.teleport(loc);else d.teleport(loc);
            d.setRotation((float)Math.toDegrees(-a)+90,0);
        }
    }

    private void spawnAura(Player p,Gem g) {
        Location base=p.getLocation(); World w=p.getWorld(); double phase=ticks*0.09;
        // Three independent particles move at shoulder, waist and ankle height.
        for(int i=0;i<7;i++) {
            double a=phase+i*Math.PI*2/7;
            double y=0.15+((ticks+i*5)%34)/34.0*1.75;
            Location at=base.clone().add(Math.cos(a)*0.72,y,Math.sin(a)*0.72);
            particle(w,g.aura1(),at,1,g.rgb(),0.8f);
            if(i%2==0)particle(w,g.aura2(),at.clone().add(0,0.1,0),1,g.rgb(),0.75f);
        }
        // The color-coded dust ring makes every element readable even where particles overlap.
        for(int i=0;i<14;i++) {
            double a=phase*0.7+i*Math.PI*2/14;
            Location ring=base.clone().add(Math.cos(a)*0.82,0.08,Math.sin(a)*0.82);
            int color=g.rgb();
            if(g.id().equals("chrono") && i%2==0)color=0x44E6E0;
            if(g.id().equals("prism"))color=java.awt.Color.HSBtoRGB((float)((ticks*0.01+i/14.0)%1.0),1.0f,1.0f)&0xFFFFFF;
            if(g.id().equals("eclipse") && i%3==0)color=0xECA34A;
            particle(w,"DUST",ring,1,color,1.0f);
        }
        if(g.id().equals("echo") && ticks%40==0) {
            w.spawnParticle(Particle.SONIC_BOOM,base.clone().add(0,1,0),1,0,0,0,0);
            w.playSound(base,Sound.BLOCK_SCULK_SHRIEKER_SHRIEK,0.25f,1.8f);
        }
    }

    private void particle(World w,String particleName,Location at,int count,int rgb,float size) {
        try {
            Particle particle=Particle.valueOf(particleName);
            if(particleName.equals("DUST")) w.spawnParticle(particle,at,count,0.025,0.025,0.025,0,new Particle.DustOptions(Color.fromRGB(rgb),size));
            else if(particleName.equals("BLOCK") || particleName.equals("FALLING_DUST")) w.spawnParticle(particle,at,count,0.08,0.08,0.08,Material.MOSS_BLOCK.createBlockData());
            else w.spawnParticle(particle,at,count,0.04,0.04,0.04,0.005);
        } catch(IllegalArgumentException ignored) { /* A particle absent from a specific server build is skipped safely. */ }
    }

    private void cast(Player p,int slot) {
        String id=equipped.get(p.getUniqueId()); if(id==null){p.sendMessage("§cEquip a gem first: /gem equip <element>");return;}
        Gem g=findGem(id); if(g==null)return;
        long now=System.currentTimeMillis(); long until=cooldowns.getOrDefault(p.getUniqueId(),0L);
        if(now<until){p.sendMessage("§cCooldown: "+((until-now+999)/1000)+"s");return;}
        long seconds=slot==3?60:9; cooldowns.put(p.getUniqueId(),now+seconds*1000);
        String ability=slot==1?g.main1():slot==2?g.main2():g.ultimate();
        p.sendMessage("§d§l"+g.name()+" §7» §f"+ability);
        p.getWorld().playSound(p.getLocation(),Sound.ENTITY_ILLUSIONER_CAST_SPELL,0.8f,1.15f);
        executeAbility(p,id,slot);
    }

    private List<LivingEntity> nearby(Player p,double radius) {
        return p.getNearbyEntities(radius,radius,radius).stream().filter(e->e instanceof LivingEntity && e!=p)
            .map(e->(LivingEntity)e).filter(e->e.getWorld()==p.getWorld()).toList();
    }
    private LivingEntity lookTarget(Player p,double range) {
        Vector dir=p.getEyeLocation().getDirection().normalize();
        return nearby(p,range).stream().filter(e->{
            Vector to=e.getEyeLocation().toVector().subtract(p.getEyeLocation().toVector());
            double distance=to.length(); return distance>0 && distance<=range && dir.dot(to.normalize())>0.88;
        }).min(Comparator.comparingDouble(e->e.getLocation().distanceSquared(p.getLocation()))).orElse(null);
    }
    private void damage(Player p,LivingEntity e,double amount) { if(e!=null && e.isValid())e.damage(amount,p); }
    private void effect(LivingEntity e,PotionEffectType type,int ticks,int amplifier) { if(e!=null)e.addPotionEffect(new PotionEffect(type,ticks,amplifier,true,true,true)); }
    private void pull(Player p,LivingEntity e,double strength) {
        Vector v=p.getLocation().toVector().subtract(e.getLocation().toVector()); if(v.lengthSquared()>0)e.setVelocity(v.normalize().multiply(strength).setY(Math.max(0.12,v.normalize().getY()+0.12)));
    }
    private void push(Player p,LivingEntity e,double strength,double lift) {
        Vector v=e.getLocation().toVector().subtract(p.getLocation().toVector()); if(v.lengthSquared()>0)e.setVelocity(v.normalize().multiply(strength).setY(lift));
    }
    private void dash(Player p,double horizontal,double vertical) { Vector v=p.getLocation().getDirection().normalize().multiply(horizontal); v.setY(vertical); p.setVelocity(v); }
    private void burst(Player p,String name,int count,double radius,int rgb) {
        for(int i=0;i<count;i++) {
            double x=ThreadLocalRandom.current().nextDouble(-radius,radius), y=ThreadLocalRandom.current().nextDouble(0,2.2), z=ThreadLocalRandom.current().nextDouble(-radius,radius);
            particle(p.getWorld(),name,p.getLocation().clone().add(x,y,z),1,rgb,1.2f);
        }
    }
    private void areaDamage(Player p,double radius,double damage,double knockback,double lift) {
        for(LivingEntity e:nearby(p,radius)){damage(p,e,damage);push(p,e,knockback,lift);}
    }
    private void slowNearby(Player p,double radius,int duration,int amp) { nearby(p,radius).forEach(e->effect(e,PotionEffectType.SLOWNESS,duration,amp)); }
    private void delayedRing(Player p,int repeats,long delay,double radius,double damage,String particleName) {
        new BukkitRunnable(){int n=0; public void run(){if(!p.isOnline()||n++>=repeats){cancel();return;} for(LivingEntity e:nearby(p,radius)){damage(p,e,damage);push(p,e,0.45,0.25);} burst(p,particleName,18,radius/2,0x9C42E8);}}.runTaskTimer(this,0,delay);
    }

    /** Explicit handlers for each of the 72 named abilities. */
    private void executeAbility(Player p,String id,int slot) {
        Vector look=p.getLocation().getDirection().normalize();
        LivingEntity target=lookTarget(p,24);
        List<LivingEntity> close=nearby(p,5);
        switch(id) {
            case "tide" -> {
                if(slot==1){dash(p,1.75,0.22);close.forEach(e->{damage(p,e,5);push(p,e,1.0,0.25);});burst(p,"SPLASH",35,2,0x25DFFF);}
                else if(slot==2){close=nearby(p,8);close.forEach(e->{pull(p,e,0.9);effect(e,PotionEffectType.SLOWNESS,80,2);effect(e,PotionEffectType.MINING_FATIGUE,80,1);damage(p,e,2);});burst(p,"BUBBLE",45,3,0x25DFFF);}
                else{areaDamage(p,10,11,1.65,0.7);for(LivingEntity e:nearby(p,10))e.setFireTicks(0);burst(p,"SPLASH",100,4,0x25DFFF);}
            }
            case "gale" -> {
                if(slot==1){dash(p,0.85,1.35);for(Entity e:p.getNearbyEntities(3,3,3))if(e instanceof Projectile)e.setVelocity(e.getVelocity().multiply(-1));burst(p,"CLOUD",30,2,0xEAF7FF);}
                else if(slot==2){if(target!=null){damage(p,target,7);push(p,target,1.8,0.35);}burst(p,"CLOUD",24,2,0xEAF7FF);}
                else{for(int n=0;n<3;n++){final int wave=n;Bukkit.getScheduler().runTaskLater(this,()->nearby(p,8).forEach(e->{damage(p,e,4);push(p,e,0.35,1.0+wave*0.1);}),n*8L);}burst(p,"CLOUD",80,4,0xEAF7FF);}
            }
            case "terra" -> {
                if(slot==1){if(target!=null){damage(p,target,9);push(p,target,1.1,0.65);}burst(p,"BLOCK",30,2,0x7B673F);}
                else if(slot==2){for(LivingEntity e:nearby(p,4)){effect(e,PotionEffectType.SLOWNESS,50,4);damage(p,e,2);}p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE,50,1));burst(p,"BLOCK",55,1.5,0x7B673F);}
                else{for(LivingEntity e:nearby(p,9)){damage(p,e,13);push(p,e,0.8,1.45);effect(e,PotionEffectType.SLOWNESS,50,1);}burst(p,"BLOCK",110,4,0x7B673F);}
            }
            case "pyre" -> {
                if(slot==1){for(LivingEntity e:nearby(p,5)){e.setFireTicks(100);damage(p,e,6);push(p,e,0.65,0.2);}burst(p,"FLAME",40,2,0xFF6A16);}
                else if(slot==2){dash(p,1.65,0.18);for(LivingEntity e:nearby(p,4)){e.setFireTicks(100);damage(p,e,5);}burst(p,"FLAME",45,2,0xFF6A16);}
                else{p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE,100,0));areaDamage(p,8,15,1.25,0.75);nearby(p,8).forEach(e->e.setFireTicks(140));burst(p,"LAVA",130,4,0xFF6A16);}
            }
            case "alloy" -> {
                if(slot==1){effect(p,PotionEffectType.RESISTANCE,100,2);p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION,100,2));}
                else if(slot==2){if(target!=null){damage(p,target,8);effect(target,PotionEffectType.WEAKNESS,60,1);push(p,target,1.0,0.2);}burst(p,"CRIT",30,2,0xC7D1D8);}
                else{for(LivingEntity e:nearby(p,9)){pull(p,e,1.3);effect(e,PotionEffectType.SLOWNESS,50,2);damage(p,e,12);push(p,e,0.3,0.9);}burst(p,"CRIT",100,3,0xC7D1D8);}
            }
            case "wraith" -> {
                if(slot==1){if(target!=null){soulTethers.put(p.getUniqueId(),target.getUniqueId());damage(p,target,3);effect(target,PotionEffectType.GLOWING,100,0);}}
                else if(slot==2){effect(p,PotionEffectType.INVISIBILITY,40,0);effect(p,PotionEffectType.SPEED,40,1);p.setNoPhysics(true);Bukkit.getScheduler().runTaskLater(this,()->{if(p.isOnline())p.setNoPhysics(false);},40);}
                else{effect(p,PotionEffectType.REGENERATION,120,1);for(LivingEntity e:nearby(p,8)){damage(p,e,8);effect(e,PotionEffectType.GLOWING,100,0);}burst(p,"SOUL",70,3,0x48D9D0);}
            }
            case "flora" -> {
                if(slot==1){if(target!=null){damage(p,target,4);pull(p,target,1.2);effect(target,PotionEffectType.WITHER,50,0);}burst(p,"CHERRY_LEAVES",24,2,0xF58BCB);}
                else if(slot==2){for(LivingEntity e:nearby(p,5)){effect(e,PotionEffectType.SLOWNESS,55,6);damage(p,e,2);}burst(p,"HAPPY_VILLAGER",30,2,0xF58BCB);}
                else{effect(p,PotionEffectType.REGENERATION,160,2);for(Player ally:p.getWorld().getPlayers())if(ally.getLocation().distanceSquared(p.getLocation())<=100)effect(ally,PotionEffectType.REGENERATION,120,1);for(LivingEntity e:nearby(p,9)){damage(p,e,8);effect(e,PotionEffectType.SLOWNESS,100,3);effect(e,PotionEffectType.WITHER,80,0);}burst(p,"CHERRY_LEAVES",100,4,0xF58BCB);}
            }
            case "rift" -> {
                if(slot==1){Location dest=p.getLocation().add(look.multiply(12));safeTeleport(p,dest);burst(p,"PORTAL",35,1.5,0x9C42E8);}
                else if(slot==2){if(target!=null){Location a=p.getLocation().clone(),b=target.getLocation().clone();safeTeleport(p,b);target.teleport(a);}}
                else{for(LivingEntity e:nearby(p,10))pull(p,e,1.8);delayedRing(p,3,8,9,7,"REVERSE_PORTAL");burst(p,"PORTAL",100,4,0x9C42E8);}
            }
            case "chrono" -> {
                if(slot==1){Deque<Snapshot> q=history.get(p.getUniqueId());if(q!=null&&q.size()>80){Snapshot s=q.stream().skip(Math.max(0,q.size()-80)).findFirst().orElse(null);if(s!=null){safeTeleport(p,s.location().clone());p.setHealth(Math.max(1,Math.min(p.getMaxHealth(),s.health())));}}else p.sendMessage("§7Rewind needs four seconds of recorded history.");}
                else if(slot==2){if(target!=null){effect(target,PotionEffectType.SLOWNESS,100,4);effect(target,PotionEffectType.MINING_FATIGUE,100,2);}}
                else{for(LivingEntity e:nearby(p,9)){effect(e,PotionEffectType.SLOWNESS,80,6);effect(e,PotionEffectType.JUMP_BOOST,80,128);damage(p,e,4);}p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,80,1));burst(p,"END_ROD",70,3,0xE7C65B);}
            }
            case "prism" -> {
                if(slot==1){
                    for(int i=0;i<3;i++){
                        Snowball shard=p.launchProjectile(Snowball.class);
                        Vector spread=look.clone().add(new Vector((i-1)*0.045,0,0)).normalize();
                        shard.setVelocity(spread.multiply(1.9));
                        particle(p.getWorld(),"END_ROD",shard.getLocation(),5,0xD77BFF,1.1f);
                    }
                    if(target!=null) particle(p.getWorld(),"END_ROD",target.getLocation().add(0,1,0),8,0xD77BFF,1);
                }
                else if(slot==2){effect(p,PotionEffectType.ABSORPTION,100,3);effect(p,PotionEffectType.RESISTANCE,60,1);for(LivingEntity e:nearby(p,3)){damage(p,e,4);push(p,e,0.8,0.4);}burst(p,"END_ROD",40,2,0xD77BFF);}
                else{for(LivingEntity e:nearby(p,10)){damage(p,e,14);effect(e,PotionEffectType.GLOWING,80,0);push(p,e,0.9,1.0);}burst(p,"END_ROD",130,4,0xD77BFF);}
            }
            case "mire" -> {
                if(slot==1){if(target!=null){damage(p,target,5);effect(target,PotionEffectType.BLINDNESS,45,0);effect(target,PotionEffectType.SLOWNESS,70,2);effect(target,PotionEffectType.JUMP_BOOST,70,128);}burst(p,"FALLING_DUST",25,2,0x60452E);}
                else if(slot==2){dash(p,1.5,0.12);for(LivingEntity e:nearby(p,3))effect(e,PotionEffectType.SLOWNESS,70,2);}
                else{for(LivingEntity e:nearby(p,9)){effect(e,PotionEffectType.SLOWNESS,100,5);effect(e,PotionEffectType.BLINDNESS,50,0);damage(p,e,9);pull(p,e,0.55);}burst(p,"BUBBLE",90,4,0x60452E);}
            }
            case "magma" -> {
                if(slot==1){if(target!=null){damage(p,target,7);target.setFireTicks(80);push(p,target,0.8,0.5);}burst(p,"LAVA",35,2,0xFF5A12);}
                else if(slot==2){effect(p,PotionEffectType.FIRE_RESISTANCE,120,0);effect(p,PotionEffectType.RESISTANCE,80,1);}
                else{for(LivingEntity e:nearby(p,9)){damage(p,e,14);e.setFireTicks(120);push(p,e,0.8,1.1);}burst(p,"DRIPPING_LAVA",100,4,0xFF5A12);}
            }
            case "cinder" -> {
                if(slot==1){for(LivingEntity e:nearby(p,6)){effect(e,PotionEffectType.BLINDNESS,55,0);effect(e,PotionEffectType.WEAKNESS,80,1);e.setFireTicks(40);}burst(p,"ASH",60,3,0xA6A6A6);}
                else if(slot==2){dash(p,1.45,0.1);for(LivingEntity e:nearby(p,3)){damage(p,e,4);effect(e,PotionEffectType.WITHER,50,0);}burst(p,"WHITE_ASH",45,2,0xA6A6A6);}
                else{for(LivingEntity e:nearby(p,10)){effect(e,PotionEffectType.BLINDNESS,100,0);effect(e,PotionEffectType.WITHER,100,1);effect(e,PotionEffectType.SLOWNESS,100,1);damage(p,e,8);}burst(p,"ASH",120,4,0xA6A6A6);}
            }
            case "haze" -> {
                if(slot==1){effect(p,PotionEffectType.INVISIBILITY,50,0);for(LivingEntity e:nearby(p,4))effect(e,PotionEffectType.BLINDNESS,30,0);burst(p,"LARGE_SMOKE",65,2,0xA6A6B8);}
                else if(slot==2){if(target!=null){effect(target,PotionEffectType.NAUSEA,70,0);effect(target,PotionEffectType.SLOWNESS,60,1);effect(target,PotionEffectType.WEAKNESS,50,0);}burst(p,"CAMPFIRE_COSY_SMOKE",35,2,0xA6A6B8);}
                else{for(LivingEntity e:nearby(p,12)){effect(e,PotionEffectType.BLINDNESS,100,0);effect(e,PotionEffectType.GLOWING,100,0);effect(e,PotionEffectType.SLOWNESS,60,0);}effect(p,PotionEffectType.NIGHT_VISION,120,0);burst(p,"LARGE_SMOKE",150,5,0xA6A6B8);}
            }
            case "glacier" -> {
                if(slot==1){if(target!=null){damage(p,target,8);effect(target,PotionEffectType.SLOWNESS,80,2);push(p,target,0.7,0.4);}burst(p,"SNOWFLAKE",35,2,0xBDEEFF);}
                else if(slot==2){effect(p,PotionEffectType.SPEED,100,1);effect(p,PotionEffectType.JUMP_BOOST,100,1);for(int i=1;i<=5;i++){Location at=p.getLocation().add(look.clone().multiply(i));particle(p.getWorld(),"SNOWFLAKE",at,4,0xBDEEFF,1);}}
                else{for(LivingEntity e:nearby(p,8)){effect(e,PotionEffectType.SLOWNESS,65,8);damage(p,e,12);push(p,e,0.25,0.2);}burst(p,"SNOWFLAKE",120,4,0xBDEEFF);}
            }
            case "crimson" -> {
                if(slot==1){if(target!=null){damage(p,target,7);heal(p,5);}}
                else if(slot==2){empoweredHits.add(p.getUniqueId());effect(p,PotionEffectType.STRENGTH,100,1);p.sendMessage("§cYour next melee hit causes a bleeding wound.");}
                else{effect(p,PotionEffectType.SPEED,200,1);effect(p,PotionEffectType.STRENGTH,200,2);effect(p,PotionEffectType.REGENERATION,200,1);}
            }
            case "vapor" -> {
                if(slot==1){Location side=p.getLocation().clone().add(p.getLocation().getDirection().rotateAroundY(Math.PI/2).multiply(2));safeTeleport(p,side);effect(p,PotionEffectType.INVISIBILITY,35,0);Location clone=p.getLocation().clone().add(look.multiply(3));particle(p.getWorld(),"CLOUD",clone,35,0xB8E9F5,1);}
                else if(slot==2){p.setFireTicks(0);effect(p,PotionEffectType.REGENERATION,80,1);effect(p,PotionEffectType.SPEED,100,1);}
                else{for(LivingEntity e:nearby(p,10)){effect(e,PotionEffectType.NAUSEA,90,0);effect(e,PotionEffectType.SLOWNESS,80,2);damage(p,e,7);}effect(p,PotionEffectType.SPEED,100,1);burst(p,"CLOUD",120,4,0xB8E9F5);}
            }
            case "toxin" -> {
                if(slot==1){dash(p,1.25,0.15);for(LivingEntity e:nearby(p,3)){damage(p,e,4);effect(e,PotionEffectType.POISON,100,1);effect(e,PotionEffectType.HUNGER,100,1);}}
                else if(slot==2){if(target!=null){damage(p,target,5);effect(target,PotionEffectType.POISON,80,0);target.damage(2,p);}burst(p,"ENTITY_EFFECT",25,2,0xA3F02B);}
                else{for(LivingEntity e:nearby(p,10)){effect(e,PotionEffectType.POISON,140,2);effect(e,PotionEffectType.WEAKNESS,120,1);damage(p,e,6);}burst(p,"ENTITY_EFFECT",140,4,0xA3F02B);}
            }
            case "phantom" -> {
                if(slot==1){for(LivingEntity e:nearby(p,6)){effect(e,PotionEffectType.NAUSEA,80,0);effect(e,PotionEffectType.SLOWNESS,80,3);}burst(p,"WITCH",45,3,0xC6A0FF);}
                else if(slot==2){if(target!=null){Location behind=target.getLocation().clone().subtract(target.getLocation().getDirection().multiply(1.5));safeTeleport(p,behind);damage(p,target,7);effect(target,PotionEffectType.WEAKNESS,50,1);}}
                else{for(LivingEntity e:nearby(p,9)){effect(e,PotionEffectType.NAUSEA,120,0);effect(e,PotionEffectType.BLINDNESS,60,0);damage(p,e,12);}burst(p,"WITCH",110,4,0xC6A0FF);}
            }
            case "volt" -> {
                if(slot==1){if(target!=null){damage(p,target,8);effect(target,PotionEffectType.WEAKNESS,60,0);p.getWorld().strikeLightningEffect(target.getLocation());for(LivingEntity e:nearby(p,4))if(e!=target){damage(p,e,3);break;}}}
                else if(slot==2){Location from=p.getLocation().clone();safeTeleport(p,from.add(look.multiply(5)));for(LivingEntity e:nearby(p,3)){damage(p,e,5);p.getWorld().strikeLightningEffect(e.getLocation());}}
                else{for(LivingEntity e:nearby(p,10)){p.getWorld().strikeLightningEffect(e.getLocation());damage(p,e,14);push(p,e,1.2,0.8);}burst(p,"ELECTRIC_SPARK",100,4,0xFFF05A);}
            }
            case "orbit" -> {
                if(slot==1){if(target!=null){target.setVelocity(new Vector(0,1.5,0));Bukkit.getScheduler().runTaskLater(this,()->{if(target.isValid()){target.setVelocity(new Vector(0,-1.8,0));damage(p,target,6);}},12);}}
                else if(slot==2){for(Entity e:p.getNearbyEntities(6,6,6)){if(e instanceof LivingEntity le && le!=p)push(p,le,1.7,0.35);else if(e instanceof Projectile) e.setVelocity(e.getVelocity().multiply(-1));}}
                else{for(LivingEntity e:nearby(p,10)){pull(p,e,1.45);effect(e,PotionEffectType.SLOWNESS,80,4);damage(p,e,10);}delayedRing(p,3,10,8,4,"REVERSE_PORTAL");}
            }
            case "eclipse" -> {
                if(slot==1){effect(p,PotionEffectType.INVISIBILITY,45,0);effect(p,PotionEffectType.SPEED,50,2);for(LivingEntity e:nearby(p,3))effect(e,PotionEffectType.BLINDNESS,30,0);}
                else if(slot==2){if(target!=null){damage(p,target,5);effect(target,PotionEffectType.DARKNESS,70,0);effect(target,PotionEffectType.SLOWNESS,70,4);pull(p,target,0.7);}burst(p,"SQUID_INK",35,2,0x17121F);}
                else{for(LivingEntity e:nearby(p,10)){damage(p,e,10);effect(e,PotionEffectType.DARKNESS,100,0);push(p,e,0.5,0.3);}effect(p,PotionEffectType.SPEED,100,2);burst(p,"SQUID_INK",100,4,0x17121F);}
            }
            case "echo" -> {
                if(slot==1){if(target!=null){damage(p,target,9);push(p,target,1.2,0.45);}burst(p,"SCULK_SOUL",40,2,0x39C9B6);}
                else if(slot==2){for(LivingEntity e:nearby(p,6)){damage(p,e,4);push(p,e,1.8,0.35);effect(e,PotionEffectType.WEAKNESS,40,0);}p.getWorld().playSound(p.getLocation(),Sound.BLOCK_BELL_USE,1,0.6f);}
                else{for(int n=0;n<4;n++){final int wave=n;Bukkit.getScheduler().runTaskLater(this,()->{areaDamage(p,7+wave,4,1.0,0.45);burst(p,"SCULK_SOUL",35,3+wave,0x39C9B6);},wave*8L);}}
            }
            case "decay" -> {
                if(slot==1){for(LivingEntity e:nearby(p,4)){effect(e,PotionEffectType.WITHER,80,1);effect(e,PotionEffectType.HUNGER,80,1);damage(p,e,4);}burst(p,"SPORE_BLOSSOM_AIR",45,2,0x59405D);}
                else if(slot==2){if(target!=null){effect(target,PotionEffectType.WITHER,100,1);damage(p,target,5);heal(p,2);}}
                else{for(LivingEntity e:nearby(p,9)){effect(e,PotionEffectType.WITHER,140,2);effect(e,PotionEffectType.WEAKNESS,100,1);damage(p,e,10);heal(p,1.5);}burst(p,"ASH",110,4,0x59405D);}
            }
            default -> p.sendMessage("§cUnknown gem ability.");
        }
    }

    private void heal(Player p,double amount) { p.setHealth(Math.min(p.getMaxHealth(),p.getHealth()+amount)); }
    private void safeTeleport(Player p,Location destination) {
        if(destination.getWorld()==null)return;
        Location check=destination.clone();
        if(check.getBlock().isPassable() && check.clone().add(0,1,0).getBlock().isPassable()) p.teleport(check);
        else p.sendMessage("§7The destination is blocked.");
    }

    @EventHandler public void onTetherDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) return;
        UUID tethered = soulTethers.get(victim.getUniqueId());
        if (tethered == null) return;
        Entity entity = Bukkit.getEntity(tethered);
        if (entity instanceof LivingEntity linked && linked.isValid()) {
            double transferred = event.getFinalDamage() * 0.35;
            Bukkit.getScheduler().runTask(this, () -> { if (linked.isValid()) linked.damage(transferred, victim); });
        }
    }

    @EventHandler public void onMelee(EntityDamageByEntityEvent event) {
        if(!(event.getDamager() instanceof Player attacker))return;
        UUID id=attacker.getUniqueId();
        UUID tether=soulTethers.get(id);
        if(tether!=null && event.getEntity() instanceof LivingEntity victim && victim.getUniqueId().equals(tether))soulTethers.remove(id);
        if(empoweredHits.remove(id) && event.getEntity() instanceof LivingEntity victim) {
            event.setDamage(event.getDamage()+4); bleedUntil.put(victim.getUniqueId(),ticks+80);
            victim.addPotionEffect(new PotionEffect(PotionEffectType.WITHER,80,0,true,true,true));
            attacker.sendMessage("§cHemorrhage triggered!");
        }
    }

    @EventHandler public void onProjectileHit(ProjectileHitEvent event) {
        if(!(event.getEntity().getShooter() instanceof Player shooter))return;
        String id=equipped.get(shooter.getUniqueId()); if(!"prism".equals(id))return;
        if(event.getHitEntity() instanceof LivingEntity target){target.damage(4,shooter);particle(target.getWorld(),"END_ROD",target.getLocation().add(0,1,0),16,0xD77BFF,1.2f);}
    }
}
