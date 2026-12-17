package dev.sakura;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sakura.Config.Feature;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.resources.Identifier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public class SakuraVisuals implements ClientModInitializer {
    private boolean wasOnGround = true, wasAttacking, hadTotem, armorWarned;
    private int ticks, savedFov;
    private double lastX, lastZ, savedGamma = -1;
    private LivingEntity lastTarget;
    private long lastHit;
    private final java.util.ArrayDeque<double[]> path = new java.util.ArrayDeque<>();

    @Override
    public void onInitializeClient() {
        Config.load();
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("sakuravisuals", "main"));
        Keys.menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Меню Sakura", InputConstants.Type.KEYBOARD, InputConstants.KEY_RSHIFT,
                category));
        Keys.zoom = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Зум", InputConstants.Type.KEYBOARD, InputConstants.KEY_C,
                category));
        Keys.hideHud = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Скрыть HUD Sakura", InputConstants.Type.KEYBOARD, InputConstants.KEY_H,
                category));
        for (int i = 0; i < Keys.COMMANDS.length; i++) {
            Keys.COMMANDS[i] = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "Команда Sakura " + (i + 1) + "", InputConstants.Type.KEYBOARD, i == 0 ? InputConstants.KEY_X : InputConstants.UNKNOWN.getValue(),
                category));
        }
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (Keys.menu.consumeClick()) {
                client.gui.setScreen(new SakuraScreen());
            }
            while (Keys.hideHud.consumeClick()) Hud.hidden = !Hud.hidden;
            for (int i = 0; i < Keys.COMMANDS.length; i++) {
                while (Keys.COMMANDS[i].consumeClick()) command(client, Config.commands[i]);
            }
            options(client, Keys.zoom.isDown());
            tick(client);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("sakuravisuals", "hud"),
                (g, delta) -> Hud.draw(g));
    }

    private long lastCommand;

    /** Одна команда на одно нажатие, не чаще раза в секунду. */
    private void command(Minecraft client, String text) {
        String command = text.strip();
        if (command.startsWith("/")) command = command.substring(1);
        long now = System.currentTimeMillis();
        if (client.player == null || command.isEmpty() || now - lastCommand < 1000) return;
        lastCommand = now;
        client.player.connection.sendCommand(command);
    }

    /** Зум и яркость: меняем обычные настройки игры и возвращаем как было. */
    private void options(Minecraft client, boolean zooming) {
        if (Feature.ZOOM.on && zooming) {
            if (savedFov == 0) savedFov = client.options.fov().get();
            client.options.fov().set(30);
        } else if (savedFov != 0) {
            client.options.fov().set(savedFov);
            savedFov = 0;
        }
        if (Feature.BRIGHT.on) {
            if (savedGamma < 0) savedGamma = client.options.gamma().get();
            client.options.gamma().set(1.0);
        } else if (savedGamma >= 0) {
            client.options.gamma().set(savedGamma);
            savedGamma = -1;
        }
    }

    private void tick(Minecraft client) {
        if (client.player == null || client.level == null) return;
        ticks++;
        double x = client.player.getX(), y = client.player.getY(), z = client.player.getZ();
        double moved = Math.hypot(x - lastX, z - lastZ);
        lastX = x;
        lastZ = z;
        Hud.speed = moved < 10 ? moved * 20 : 0;
        int n = Config.amount + 1;
        boolean around = !Feature.SMART.on || !client.options.getCameraType().isFirstPerson();

        boolean onGround = client.player.onGround();
        if (Feature.JUMP.on && wasOnGround && !onGround && client.player.getDeltaMovement().y > 0) {
            ring(client, style(), x, y + 0.05, z, 1.2, 10 * n);
        }
        if (Feature.LAND.on && !wasOnGround && onGround) ring(client, style(), x, y + 0.1, z, 0.9, 6 * n);
        wasOnGround = onGround;

        if (Feature.TRAIL.on && moved > 0.05) add(client, style(), x, y + 0.2, z);
        if (around) {
            if (Feature.AURA.on && ticks % 4 == 0) ring(client, style(), x, y + 1.0, z, 0.9, n);
            if (Feature.SPIRAL.on && ticks % 2 == 0) {
                double a = ticks * 0.3, h = (ticks % 40) / 20.0;
                add(client, style(), x + Math.cos(a) * 0.8, y + h, z + Math.sin(a) * 0.8);
                add(client, style(), x - Math.cos(a) * 0.8, y + h, z - Math.sin(a) * 0.8);
            }
            if (Feature.HALO.on && ticks % 4 == 0) ring(client, ParticleTypes.END_ROD, x, y + 2.25, z, 0.35, 3 * n);
            if (Feature.WINGS.on && ticks % 5 == 0) wings(client, x, y, z);
        }
        if (Feature.FIREFLIES.on && ticks % (8 / n) == 0) scatter(client, ParticleTypes.END_ROD, x, y + 1, z);
        if (Feature.SNOW.on) for (int i = 0; i < n; i++) scatter(client, ParticleTypes.SNOWFLAKE, x, y + 3, z);
        if (Feature.CRUMBS.on) {
            if (ticks % 5 == 0 && moved > 0.02) path.add(new double[] {x, y + 0.1, z});
            while (path.size() > 40) path.poll();
            if (ticks % 12 == 0) for (double[] p : path) {
                if (!Feature.SMART.on || Math.hypot(p[0] - x, p[2] - z) > 2) {
                    add(client, ParticleTypes.CHERRY_LEAVES, p[0], p[1], p[2]);
                }
            }
        } else {
            path.clear();
        }

        warnings(client);
        combat(client, n);
    }

    private void combat(Minecraft client, int n) {
        long now = System.currentTimeMillis();
        boolean attacking = client.options.keyAttack.isDown();
        if (attacking && !wasAttacking) {
            Hud.click();
            if (client.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity target) {
                double tx = target.getX(), ty = target.getY() + target.getBbHeight() / 2, tz = target.getZ();
                if (Feature.HIT.on) ring(client, ParticleTypes.ENCHANTED_HIT, tx, ty, tz, 0.6, 6 * n);
                if (Feature.HEARTS.on) ring(client, ParticleTypes.HEART, tx, ty + 0.5, tz, 0.5, n + 2);
                if (Feature.SOUND.on) client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.4f);
                Hud.hit(client.player.distanceTo(target));
                lastTarget = target;
                lastHit = now;
            }
        }
        wasAttacking = attacking;

        if (lastTarget != null && now - lastHit < 3000 && (lastTarget.isDeadOrDying())) {
            if (Feature.KILL.on) {
                for (int i = 0; i < 4; i++) {
                    ring(client, style(), lastTarget.getX(), lastTarget.getY() + i * 0.5, lastTarget.getZ(), 0.8, 6 * n);
                }
                client.player.playSound(SoundEvents.PLAYER_LEVELUP, 0.6f, 1.5f);
                Hud.notice("Победа над " + lastTarget.getName().getString());
            }
            lastTarget = null;
        }
    }

    private void warnings(Minecraft client) {
        boolean totem = client.player.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        if (hadTotem && !totem && client.player.getOffhandItem().isEmpty()) Hud.notice("Тотема в руке больше нет");
        hadTotem = totem;
        if (ticks % 20 != 0) return;
        boolean low = false;
        for (var slot : Hud.ARMOR_SLOTS) {
            var stack = client.player.getItemBySlot(slot);
            if (stack.isDamageableItem() && stack.getMaxDamage() - stack.getDamageValue() < stack.getMaxDamage() / 10) low = true;
        }
        if (low && !armorWarned) Hud.notice("Броня скоро сломается!");
        armorWarned = low;
    }

    private static ParticleOptions style() {
        return switch (Config.style) {
            case 1 -> ParticleTypes.END_ROD;
            case 2 -> ParticleTypes.HEART;
            case 3 -> ParticleTypes.NOTE;
            case 4 -> ParticleTypes.ENCHANTED_HIT;
            default -> ParticleTypes.CHERRY_LEAVES;
        };
    }

    private void wings(Minecraft client, double x, double y, double z) {
        double yaw = Math.toRadians(client.player.getYRot());
        double backX = Math.sin(yaw) * 0.4, backZ = -Math.cos(yaw) * 0.4;
        double sideX = Math.cos(yaw), sideZ = Math.sin(yaw);
        for (int i = 1; i <= 5; i++) {
            double out = i * 0.22, up = 1.2 + Math.sin(i * 0.6) * 0.45;
            add(client, ParticleTypes.END_ROD, x + backX + sideX * out, y + up, z + backZ + sideZ * out);
            add(client, ParticleTypes.END_ROD, x + backX - sideX * out, y + up, z + backZ - sideZ * out);
        }
    }

    private void scatter(Minecraft client, ParticleOptions type, double x, double y, double z) {
        var random = java.util.concurrent.ThreadLocalRandom.current();
        double dx = random.nextDouble(-7, 7), dz = random.nextDouble(-7, 7);
        if (Feature.SMART.on && Math.hypot(dx, dz) < 2.5) return;
        add(client, type, x + dx, y + random.nextDouble(-1, 2), z + dz);
    }

    private void add(Minecraft client, ParticleOptions type, double x, double y, double z) {
        client.level.addParticle(type, x, y, z, 0, 0, 0);
    }

    private void ring(Minecraft client, ParticleOptions type, double x, double y, double z,
                      double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count + ticks * 0.1;
            add(client, type, x + Math.cos(angle) * radius, y, z + Math.sin(angle) * radius);
        }
    }
}
