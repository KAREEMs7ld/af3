package me.sandbox;

import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Keeps the player's real inventory on disk while they are in the sandbox. */
public class PlayerStore {
    private final File folder;

    public PlayerStore(File dataFolder) {
        folder = new File(dataFolder, "players");
        folder.mkdirs();
    }

    private File file(Player p) {
        return new File(folder, p.getUniqueId() + ".yml");
    }

    public boolean has(Player p) {
        return file(p).exists();
    }

    /** Never overwrites an existing save, so kit items can't replace real items. */
    public boolean save(Player p, Location from) {
        if (has(p)) return true;
        YamlConfiguration y = new YamlConfiguration();
        y.set("location", from);
        y.set("inventory", java.util.Arrays.asList(p.getInventory().getContents()));
        y.set("gamemode", p.getGameMode().name());
        y.set("health", p.getHealth());
        y.set("food", p.getFoodLevel());
        y.set("saturation", (double) p.getSaturation());
        y.set("level", p.getLevel());
        y.set("exp", (double) p.getExp());
        y.set("effects", new ArrayList<>(p.getActivePotionEffects()));
        try {
            y.save(file(p));
            return true;
        } catch (IOException e) {
            e.printStackTrace();
            return false;
        }
    }

    public Location location(Player p) {
        return YamlConfiguration.loadConfiguration(file(p)).getLocation("location");
    }

    public void restore(Player p) {
        if (!has(p)) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file(p));
        p.closeInventory();
        p.getInventory().clear();
        List<?> items = y.getList("inventory", List.of());
        ItemStack[] contents = new ItemStack[p.getInventory().getSize()];
        for (int i = 0; i < contents.length && i < items.size(); i++) {
            contents[i] = (ItemStack) items.get(i);
        }
        p.getInventory().setContents(contents);
        p.setGameMode(GameMode.valueOf(y.getString("gamemode", "SURVIVAL")));
        clearEffects(p);
        for (Object effect : y.getList("effects", List.of())) {
            p.addPotionEffect((PotionEffect) effect);
        }
        if (!p.isDead()) {
            double max = p.getAttribute(Attribute.MAX_HEALTH).getValue();
            p.setHealth(Math.max(1, Math.min(max, y.getDouble("health", max))));
        }
        p.setFoodLevel(y.getInt("food", 20));
        p.setSaturation((float) y.getDouble("saturation", 5));
        p.setLevel(y.getInt("level"));
        p.setExp((float) y.getDouble("exp"));
        p.setFireTicks(0);
        p.saveData();
        file(p).delete();
    }

    public static void clearEffects(Player p) {
        for (PotionEffect effect : p.getActivePotionEffects()) {
            p.removePotionEffect(effect.getType());
        }
    }
}
