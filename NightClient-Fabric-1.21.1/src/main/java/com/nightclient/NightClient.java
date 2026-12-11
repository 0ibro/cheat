package com.nightclient;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class NightClient implements ClientModInitializer {
    public static volatile boolean XRAY_ENABLED = false;
    public static volatile boolean ESP_ENABLED = false;
    public static volatile boolean KILLAURA_ENABLED = false;
    public static volatile boolean AUTOTOTEM_ENABLED = false;

    public static volatile double KILLAURA_RANGE = 4.2;
    public static volatile int KILLAURA_ANGLE = 120;
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("nightclient.properties");

    private static KeyBinding xrayKey;
    private static KeyBinding espKey;
    private static KeyBinding killAuraKey;
    private static KeyBinding autoTotemKey;
    private static KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        xrayKey = registerKey("key.nightclient.xray", GLFW.GLFW_KEY_X);
        espKey = registerKey("key.nightclient.esp", GLFW.GLFW_KEY_V);
        killAuraKey = registerKey("key.nightclient.killaura", GLFW.GLFW_KEY_R);
        autoTotemKey = registerKey("key.nightclient.autototem", GLFW.GLFW_KEY_T);
        menuKey = registerKey("key.nightclient.menu", GLFW.GLFW_KEY_RIGHT_SHIFT);

        loadConfig();
        ClientTickEvents.END_CLIENT_TICK.register(NightClient::onEndTick);
    }

    private static KeyBinding registerKey(String translationKey, int keyCode) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                translationKey,
                InputUtil.Type.KEYSYM,
                keyCode,
                "key.category.nightclient"
        ));
    }

    private static void onEndTick(MinecraftClient client) {
        if (menuKey.wasPressed()) {
            if (client.currentScreen == null) {
                client.setScreen(new NightClientMenuScreen());
            } else if (client.currentScreen instanceof NightClientMenuScreen) {
                client.setScreen(null);
            }
        }

        while (xrayKey.wasPressed()) toggleXray(client);
        while (espKey.wasPressed()) toggleEsp(client);
        while (killAuraKey.wasPressed()) toggleKillAura(client);
        while (autoTotemKey.wasPressed()) toggleAutoTotem(client);

        if (client.player == null || client.world == null) {
            return;
        }

        if (AUTOTOTEM_ENABLED) {
            runAutoTotem(client);
        }
        if (KILLAURA_ENABLED) {
            runKillAura(client);
        }
    }

    public static void toggleXray(MinecraftClient client) {
        XRAY_ENABLED = !XRAY_ENABLED;
        rebuildNearbyChunks(client);
        notifyPlayer(client, "Xray", XRAY_ENABLED);
    }

    public static void toggleEsp(MinecraftClient client) {
        ESP_ENABLED = !ESP_ENABLED;
        notifyPlayer(client, "ESP", ESP_ENABLED);
    }

    public static void toggleKillAura(MinecraftClient client) {
        KILLAURA_ENABLED = !KILLAURA_ENABLED;
        notifyPlayer(client, "KillAura", KILLAURA_ENABLED);
    }

    public static void toggleAutoTotem(MinecraftClient client) {
        AUTOTOTEM_ENABLED = !AUTOTOTEM_ENABLED;
        notifyPlayer(client, "AutoTotem", AUTOTOTEM_ENABLED);
    }

    private static void notifyPlayer(MinecraftClient client, String feature, boolean enabled) {
        if (client.player != null) {
            client.player.sendMessage(
                    Text.literal("[NightClient] " + feature + ": " + (enabled ? "ON" : "OFF")),
                    true
            );
        }
    }

    private static void rebuildNearbyChunks(MinecraftClient client) {
        if (client.player == null || client.world == null || client.worldRenderer == null) {
            return;
        }
        int x = client.player.getBlockX();
        int z = client.player.getBlockZ();
        int radius = 128;
        client.worldRenderer.scheduleBlockRenders(
                x - radius,
                client.world.getBottomY(),
                z - radius,
                x + radius,
                client.world.getTopY(),
                z + radius
        );
    }

    private static void runAutoTotem(MinecraftClient client) {
        if (client.currentScreen != null || client.interactionManager == null) {
            return;
        }

        PlayerEntity player = client.player;
        if (player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING)) {
            return;
        }

        // Only use the player's own inventory handler, never a chest/container screen.
        if (player.currentScreenHandler.getSyncId() != 0) {
            return;
        }

        for (int inventoryIndex = 0; inventoryIndex < 36; inventoryIndex++) {
            if (!player.getInventory().getStack(inventoryIndex).isOf(Items.TOTEM_OF_UNDYING)) {
                continue;
            }

            // PlayerScreenHandler slots: main inventory 9-35, hotbar 36-44.
            int handlerSlot = inventoryIndex < 9 ? 36 + inventoryIndex : inventoryIndex;
            // SWAP button 40 means the offhand slot.
            client.interactionManager.clickSlot(
                    player.currentScreenHandler.getSyncId(),
                    handlerSlot,
                    40,
                    SlotActionType.SWAP,
                    player
            );
            return;
        }
    }

    private static void runKillAura(MinecraftClient client) {
        if (client.currentScreen != null || client.interactionManager == null) {
            return;
        }

        PlayerEntity player = client.player;
        if (player.getAttackCooldownProgress(0.0F) < 1.0F) {
            return;
        }

        final double maxDistanceSquared = KILLAURA_RANGE * KILLAURA_RANGE;
        final double minimumLookDot = Math.cos(Math.toRadians(KILLAURA_ANGLE / 2.0));
        Vec3d eyePosition = player.getCameraPosVec(1.0F);
        Vec3d lookDirection = player.getRotationVec(1.0F);

        LivingEntity bestTarget = null;
        double bestDistanceSquared = maxDistanceSquared;

        for (Entity entity : client.world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) {
                continue;
            }
            if (living == player || !living.isAlive() || living.isSpectator()) {
                continue;
            }
            if (!(living instanceof HostileEntity) && !(living instanceof PlayerEntity)) {
                continue;
            }

            double distanceSquared = player.squaredDistanceTo(living);
            if (distanceSquared > bestDistanceSquared) {
                continue;
            }

            Vec3d toTarget = living.getBoundingBox().getCenter().subtract(eyePosition);
            if (toTarget.lengthSquared() < 1.0E-6) {
                continue;
            }
            if (KILLAURA_ANGLE < 360
                    && lookDirection.dotProduct(toTarget.normalize()) < minimumLookDot) {
                continue;
            }

            bestTarget = living;
            bestDistanceSquared = distanceSquared;
        }

        if (bestTarget != null) {
            client.interactionManager.attackEntity(player, bestTarget);
            player.swingHand(Hand.MAIN_HAND);
        }
    }

    public static void loadConfig() {
        Properties properties = new Properties();
        if (Files.isRegularFile(CONFIG_FILE)) {
            try (InputStream input = Files.newInputStream(CONFIG_FILE)) {
                properties.load(input);
                KILLAURA_RANGE = clamp(parseDouble(properties.getProperty("killaura.range"), 4.2), 1.0, 7.0);
                KILLAURA_ANGLE = (int) Math.round(clamp(parseDouble(properties.getProperty("killaura.angle"), 120), 100, 360));
            } catch (IOException | IllegalArgumentException exception) {
                System.err.println("[NightClient] Could not read config: " + exception.getMessage());
            }
        }
    }

    public static void saveConfig() {
        Properties properties = new Properties();
        properties.setProperty("killaura.range", Double.toString(KILLAURA_RANGE));
        properties.setProperty("killaura.angle", Integer.toString(KILLAURA_ANGLE));
        try {
            Files.createDirectories(CONFIG_FILE.getParent());
            try (OutputStream output = Files.newOutputStream(CONFIG_FILE)) {
                properties.store(output, "NightClient settings");
            }
        } catch (IOException exception) {
            System.err.println("[NightClient] Could not save config: " + exception.getMessage());
        }
    }

    private static double parseDouble(String value, double fallback) {
        if (value == null) return fallback;
        try {
            double parsed = Double.parseDouble(value);
            return Double.isFinite(parsed) ? parsed : fallback;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    public static boolean isValuableBlock(BlockState state) {
        return state.isOf(Blocks.COAL_ORE)
                || state.isOf(Blocks.DEEPSLATE_COAL_ORE)
                || state.isOf(Blocks.COPPER_ORE)
                || state.isOf(Blocks.DEEPSLATE_COPPER_ORE)
                || state.isOf(Blocks.IRON_ORE)
                || state.isOf(Blocks.DEEPSLATE_IRON_ORE)
                || state.isOf(Blocks.GOLD_ORE)
                || state.isOf(Blocks.DEEPSLATE_GOLD_ORE)
                || state.isOf(Blocks.REDSTONE_ORE)
                || state.isOf(Blocks.DEEPSLATE_REDSTONE_ORE)
                || state.isOf(Blocks.LAPIS_ORE)
                || state.isOf(Blocks.DEEPSLATE_LAPIS_ORE)
                || state.isOf(Blocks.DIAMOND_ORE)
                || state.isOf(Blocks.DEEPSLATE_DIAMOND_ORE)
                || state.isOf(Blocks.EMERALD_ORE)
                || state.isOf(Blocks.DEEPSLATE_EMERALD_ORE)
                || state.isOf(Blocks.NETHER_GOLD_ORE)
                || state.isOf(Blocks.NETHER_QUARTZ_ORE)
                || state.isOf(Blocks.ANCIENT_DEBRIS)
                || state.isOf(Blocks.BUDDING_AMETHYST)
                || state.isOf(Blocks.SPAWNER)
                || state.isOf(Blocks.CHEST)
                || state.isOf(Blocks.TRAPPED_CHEST)
                || state.isOf(Blocks.ENDER_CHEST);
    }
}
