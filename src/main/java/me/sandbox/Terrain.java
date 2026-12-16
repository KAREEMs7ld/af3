package me.sandbox;

import org.bukkit.Material;
import org.bukkit.block.Biome;
import org.bukkit.generator.BiomeProvider;
import org.bukkit.generator.ChunkGenerator;
import org.bukkit.generator.WorldInfo;

import java.util.List;
import java.util.Random;

/** Desert terrain. It is deterministic, so a reset rebuilds exactly the same map. */
public class Terrain extends ChunkGenerator {
    public static final int BOTTOM = 40;
    public static final int TOP = 120;

    public static int height(int x, int z) {
        return 64 + (int) Math.round(2.5 * Math.sin(x / 23.0) + 2.0 * Math.cos(z / 17.0)
                + 1.2 * Math.sin((x + z) / 11.0));
    }

    public static Material blockAt(int x, int y, int z) {
        if (y < BOTTOM) return Material.AIR;
        if (y == BOTTOM) return Material.BEDROCK;
        int h = height(x, z);
        if (y < h - 6) return Material.STONE;
        if (y < h - 3) return Material.SANDSTONE;
        if (y <= h) return Material.SAND;
        return decoration(x, y, z, h);
    }

    private static Material decoration(int x, int y, int z, int h) {
        if (y > h + 2 || Math.floorMod(x, 3) != 0 || Math.floorMod(z, 3) != 0) return Material.AIR;
        if (Math.abs(x) < 8 && Math.abs(z) < 8) return Material.AIR;
        int roll = Math.floorMod((x * 73428767) ^ (z * 912931), 1000);
        boolean clear = height(x + 1, z) <= h && height(x - 1, z) <= h
                && height(x, z + 1) <= h && height(x, z - 1) <= h;
        if (roll < 12 && clear) return Material.CACTUS;
        if (roll >= 12 && roll < 30 && y == h + 1) return Material.DEAD_BUSH;
        return Material.AIR;
    }

    @Override
    public void generateNoise(WorldInfo world, Random random, int chunkX, int chunkZ, ChunkData data) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = BOTTOM; y <= height(chunkX * 16 + x, chunkZ * 16 + z) + 2; y++) {
                    data.setBlock(x, y, z, blockAt(chunkX * 16 + x, y, chunkZ * 16 + z));
                }
            }
        }
    }

    @Override
    public BiomeProvider getDefaultBiomeProvider(WorldInfo world) {
        return new BiomeProvider() {
            @Override
            public Biome getBiome(WorldInfo info, int x, int y, int z) {
                return Biome.DESERT;
            }

            @Override
            public List<Biome> getBiomes(WorldInfo info) {
                return List.of(Biome.DESERT);
            }
        };
    }
}
