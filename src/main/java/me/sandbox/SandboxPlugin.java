package me.sandbox;

import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.*;

public class SandboxPlugin extends JavaPlugin implements Listener {
    private static final String WORLD = "sandbox";

    private World world;
    private PlayerStore store;
    private final Set<String> blocked = new HashSet<>();
    private int half;
    private int interval;
    private int secondsLeft;
    private boolean resetting;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        store = new PlayerStore(getDataFolder());
        half = Math.max(32, getConfig().getInt("arena-size", 160)) / 2;
        interval = Math.max(30, getConfig().getInt("reset-seconds", 300));
        for (String name : getConfig().getStringList("blocked-commands")) {
            blocked.add(name.toLowerCase(Locale.ROOT));
        }

        world = new WorldCreator(WORLD).generator(new Terrain()).generateStructures(false).createWorld();
        world.setDifficulty(Difficulty.NORMAL);
        world.setPVP(true);
        world.setSpawnLocation(0, Terrain.height(0, 0) + 1, 0);
        world.getWorldBorder().setCenter(0, 0);
        world.getWorldBorder().setSize(half * 2);
        for (int[] c : chunks()) world.addPluginChunkTicket(c[0], c[1], this);

        getServer().getPluginManager().registerEvents(this, this);
        reset();

        new BukkitRunnable() {
            @Override
            public void run() {
                world.setTime(6000);
                world.setStorm(false);
                if (resetting) return;
                secondsLeft--;
                if (secondsLeft == 60 || secondsLeft == 30 || secondsLeft == 10
                        || (secondsLeft <= 3 && secondsLeft > 0)) {
                    announce("§eالعالم هيتبني من جديد بعد " + secondsLeft + " ثانية");
                }
                if (secondsLeft <= 0) reset();
            }
        }.runTaskTimer(this, 20, 20);
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (inSandbox(p)) kickOut(p);
        }
    }

    /* ---------- reset ---------- */

    private List<int[]> chunks() {
        // One extra ring, for explosions that reach past the border
        int min = Math.floorDiv(-half, 16) - 1;
        int max = Math.floorDiv(half - 1, 16) + 1;
        List<int[]> list = new ArrayList<>();
        for (int x = min; x <= max; x++) {
            for (int z = min; z <= max; z++) list.add(new int[] {x, z});
        }
        return list;
    }

    private void reset() {
        if (resetting) return;
        resetting = true;
        Deque<int[]> queue = new ArrayDeque<>(chunks());

        new BukkitRunnable() {
            @Override
            public void run() {
                for (int i = 0; i < 4 && !queue.isEmpty(); i++) restoreChunk(queue.poll());
                if (!queue.isEmpty()) return;
                cancel();
                for (Entity entity : world.getEntities()) {
                    if (!(entity instanceof Player)) entity.remove();
                }
                for (Player p : world.getPlayers()) p.teleport(spawn());
                secondsLeft = interval;
                resetting = false;
                announce("§aالعالم اتبنى من جديد!");
            }
        }.runTaskTimer(this, 1, 1);
    }

    private void restoreChunk(int[] c) {
        for (int x = c[0] * 16; x < c[0] * 16 + 16; x++) {
            for (int z = c[1] * 16; z < c[1] * 16 + 16; z++) {
                for (int y = Terrain.BOTTOM; y <= Terrain.TOP; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    Material wanted = Terrain.blockAt(x, y, z);
                    if (block.getType() != wanted) block.setBlockData(wanted.createBlockData(), false);
                }
            }
        }
    }

    /* ---------- helpers ---------- */

    private Location spawn() {
        return new Location(world, 0.5, Terrain.height(0, 0) + 1, 0.5);
    }

    private boolean inSandbox(Entity e) {
        return e.getWorld().equals(world);
    }

    private void announce(String message) {
        for (Player p : world.getPlayers()) p.sendMessage(message);
    }

    private void prepare(Player p) {
        p.setGameMode(GameMode.SURVIVAL);
        PlayerStore.clearEffects(p);
        Kit.give(p);
        p.setHealth(p.getAttribute(Attribute.MAX_HEALTH).getValue());
        p.setFoodLevel(20);
        p.setSaturation(20);
        p.setLevel(0);
        p.setExp(0);
        p.setFireTicks(0);
        p.saveData();
    }

    private void kickOut(Player p) {
        Location back = store.has(p) ? store.location(p) : null;
        if (back == null || back.getWorld() == null || back.getWorld().equals(world)) {
            back = Bukkit.getWorlds().get(0).getSpawnLocation();
        }
        store.restore(p);
        p.teleport(back);
    }

    /* ---------- command ---------- */

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reset")) {
            if (sender.hasPermission("sandbox.admin")) reset();
            return true;
        }
        if (!(sender instanceof Player p)) return true;
        if (args.length > 0 && args[0].equalsIgnoreCase("leave")) {
            if (inSandbox(p)) kickOut(p);
            return true;
        }
        if (inSandbox(p)) {
            p.sendMessage("§cانت في الساندبوكس. للخروج: /sandbox leave");
            return true;
        }
        p.leaveVehicle();
        p.teleport(spawn());
        return true;
    }

    /* ---------- entering and leaving ---------- */

    // Saves the real inventory before ANY teleport into the sandbox
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent e) {
        if (e.getTo().getWorld().equals(world) && !e.getFrom().getWorld().equals(world)) {
            e.getPlayer().closeInventory();
            if (!store.save(e.getPlayer(), e.getFrom())) e.setCancelled(true);
        }
    }

    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent e) {
        Player p = e.getPlayer();
        if (inSandbox(p)) {
            prepare(p);
            p.sendMessage("§aاهلا في الساندبوكس! للخروج: /sandbox leave");
        } else if (e.getFrom().equals(world)) {
            store.restore(p);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        if (inSandbox(e.getPlayer())) kickOut(e.getPlayer());
    }

    // Recovers players after a server crash
    @EventHandler
    public void onJoin(PlayerJoinEvent e) {
        Player p = e.getPlayer();
        if (inSandbox(p) || store.has(p)) kickOut(p);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent e) {
        if (!inSandbox(e.getEntity())) return;
        e.setKeepInventory(true);
        e.getDrops().clear();
        e.setKeepLevel(true);
        e.setDroppedExp(0);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onRespawn(PlayerRespawnEvent e) {
        Player p = e.getPlayer();
        if (inSandbox(p) && store.has(p)) {
            e.setRespawnLocation(spawn());
            Bukkit.getScheduler().runTask(this, () -> {
                if (inSandbox(p) && store.has(p)) prepare(p);
            });
        } else if (e.getRespawnLocation().getWorld().equals(world)) {
            e.setRespawnLocation(Bukkit.getWorlds().get(0).getSpawnLocation());
        }
    }

    /* ---------- restrictions ---------- */

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommandUse(PlayerCommandPreprocessEvent e) {
        Player p = e.getPlayer();
        if (!inSandbox(p) || p.hasPermission("sandbox.bypass")) return;
        String label = e.getMessage().substring(1).trim().split("\\s+")[0].toLowerCase(Locale.ROOT);
        Set<String> names = new HashSet<>();
        names.add(label.substring(label.indexOf(':') + 1));
        Command command = Bukkit.getCommandMap().getCommand(label);
        if (command != null) {
            names.add(command.getName().toLowerCase(Locale.ROOT));
            for (String alias : command.getAliases()) names.add(alias.toLowerCase(Locale.ROOT));
        }
        if (!Collections.disjoint(names, blocked)) {
            e.setCancelled(true);
            p.sendMessage("§cالأمر ده ممنوع في الساندبوكس");
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent e) {
        Block block = e.getBlock();
        if (block.getWorld().equals(world)
                && (resetting || block.getY() > Terrain.TOP || block.getType() == Material.ENDER_CHEST)) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent e) {
        if (resetting && e.getBlock().getWorld().equals(world)) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent e) {
        if (inSandbox(e.getPlayer()) && e.getInventory().getType() == InventoryType.ENDER_CHEST) {
            e.setCancelled(true);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent e) {
        if (inSandbox(e.getPlayer())) e.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMobSpawn(CreatureSpawnEvent e) {
        if (e.getLocation().getWorld().equals(world)
                && e.getSpawnReason() == CreatureSpawnEvent.SpawnReason.NATURAL) {
            e.setCancelled(true);
        }
    }
}
