package gryyznylka;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;

public class Combat {

    private static final int ACCENT = 0xFFB9A5FF;
    private static final int WHITE = 0xFFF1EFF8;

    private static final ArrayDeque<Long> clicks =
        new ArrayDeque<>();

    private static int combo = 0;
    private static long lastHit = 0;

    private static boolean previousClick = false;

    public static float range = 3.0f;
    public static float rotationSpeed = 5.0f;
    public static float fov = 90.0f;

    private static KeyBinding auraKey;

    public static void register() {

        Gryyznylka.modules.put("TrainingAura", false);
        Gryyznylka.modules.put("AimTrainer", false);
        Gryyznylka.modules.put("CPS Counter", true);
        Gryyznylka.modules.put("ComboCounter", true);

        auraKey = KeyBindingHelper.registerKeyBinding(
            new KeyBinding(
                "Training Aura",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                KeyBinding.Category.MISC
            )
        );

        ClientTickEvents.END_CLIENT_TICK.register(
            Combat::tick
        );
    }

    private static boolean enabled(String name) {
        return Gryyznylka.enabled(name);
    }

    private static boolean trainingWorld(
        MinecraftClient mc
    ) {
        return mc.isInSingleplayer()
            && mc.getServer() != null
            && !mc.getServer().isRemote();
    }

    private static void tick(MinecraftClient mc) {

        if (mc.player == null || mc.world == null) {
            clicks.clear();
            combo = 0;
            previousClick = false;
            return;
        }

        while (auraKey.wasPressed()) {

            if (mc.currentScreen == null
                && trainingWorld(mc)) {

                Gryyznylka.toggle("TrainingAura");
            }
        }

        long now = System.currentTimeMillis();

        while (!clicks.isEmpty()
            && now - clicks.peekFirst() > 1000) {

            clicks.removeFirst();
        }

        if (now - lastHit > 2500) {
            combo = 0;
        }

        if (mc.currentScreen != null) {
            previousClick = false;
            return;
        }

        boolean pressing =
            mc.options.attackKey.isPressed();

        if (pressing && !previousClick) {
            clicks.addLast(now);
        }

        previousClick = pressing;

        if (!trainingWorld(mc)) {
            return;
        }

        if (!enabled("TrainingAura")
            && !enabled("AimTrainer")) {
            return;
        }

        ArmorStandEntity dummy = findDummy(mc);

        if (dummy == null) {
            return;
        }

        rotateTowardsDummy(mc, dummy);

        if (!enabled("TrainingAura")) {
            return;
        }

        if (mc.interactionManager == null) {
            return;
        }

        if (mc.targetedEntity != dummy) {
            return;
        }

        if (mc.player.distanceTo(dummy) > range) {
            return;
        }

        if (mc.player.isUsingItem()) {
            return;
        }

        if (mc.player.getAttackCooldownProgress(0f)
            < 1.0f) {
            return;
        }

        mc.interactionManager.attackEntity(
            mc.player,
            dummy
        );

        mc.player.swingHand(Hand.MAIN_HAND);

        combo++;
        lastHit = now;
    }

    private static ArmorStandEntity findDummy(
        MinecraftClient mc
    ) {

        if (!trainingWorld(mc)) {
            return null;
        }

        var player = mc.player;

        ArmorStandEntity nearest = null;

        double nearestDistance = range;

        var dummies = mc.world.getEntitiesByClass(
            ArmorStandEntity.class,
            player.getBoundingBox().expand(range),
            dummy ->
                dummy.isAlive()
                && dummy.hasCustomName()
                && dummy.getName()
                    .getString()
                    .equals("GryyznylkaDummy")
        );

        for (ArmorStandEntity dummy : dummies) {

            double distance =
                player.distanceTo(dummy);

            if (distance > nearestDistance) {
                continue;
            }

            if (!player.canSee(dummy)) {
                continue;
            }

            Vec3d point =
                dummy.getBoundingBox().getCenter();

            Vec3d difference =
                point.subtract(player.getEyePos());

            float targetYaw = (float) (
                Math.toDegrees(
                    Math.atan2(
                        difference.z,
                        difference.x
                    )
                ) - 90.0
            );

            float angle = Math.abs(
                MathHelper.wrapDegrees(
                    targetYaw - player.getYaw()
                )
            );

            if (angle > fov / 2f) {
                continue;
            }

            nearest = dummy;
            nearestDistance = distance;
        }

        return nearest;
    }

    private static void rotateTowardsDummy(
        MinecraftClient mc,
        ArmorStandEntity dummy
    ) {

        var player = mc.player;

        Vec3d point =
            dummy.getBoundingBox().getCenter();

        Vec3d difference =
            point.subtract(player.getEyePos());

        double horizontal = Math.hypot(
            difference.x,
            difference.z
        );

        float targetYaw = (float) (
            Math.toDegrees(
                Math.atan2(
                    difference.z,
                    difference.x
                )
            ) - 90.0
        );

        float targetPitch = (float) (
            -Math.toDegrees(
                Math.atan2(
                    difference.y,
                    horizontal
                )
            )
        );

        float yawDifference =
            MathHelper.wrapDegrees(
                targetYaw - player.getYaw()
            );

        float pitchDifference =
            targetPitch - player.getPitch();

        float newYaw = player.getYaw()
            + MathHelper.clamp(
                yawDifference,
                -rotationSpeed,
                rotationSpeed
            );

        float newPitch = player.getPitch()
            + MathHelper.clamp(
                pitchDifference,
                -rotationSpeed,
                rotationSpeed
            );

        player.setYaw(newYaw);

        player.setPitch(
            MathHelper.clamp(
                newPitch,
                -90f,
                90f
            )
        );
    }

    public static void render(DrawContext ctx) {

        MinecraftClient mc =
            MinecraftClient.getInstance();

        if (mc.player == null
            || mc.options.hudHidden
            || HudEditor.editing()) {
            return;
        }

        var font = mc.textRenderer;

        int width = ctx.getScaledWindowWidth();

        int y = 38;

        // CPS COUNTER

        if (enabled("CPS Counter")) {

            String text = clicks.size() + " CPS";

            int w = font.getWidth(text) + 18;

            HudEditor.panel(
                ctx,
                width - w - 8,
                y,
                w,
                20
            );

            ctx.drawText(
                font,
                text,
                width - w + 1,
                y + 6,
                WHITE,
                false
            );

            y += 25;
        }

        // COMBO COUNTER

        if (enabled("ComboCounter")
            && combo > 0
            && trainingWorld(mc)) {

            String text = "Combo: " + combo;

            int w = font.getWidth(text) + 18;

            HudEditor.panel(
                ctx,
                width - w - 8,
                y,
                w,
                20
            );

            ctx.drawText(
                font,
                text,
                width - w + 1,
                y + 6,
                ACCENT,
                false
            );

            y += 25;
        }

        // TRAINING STATUS

        if (trainingWorld(mc)
            && enabled("TrainingAura")) {

            String text = "Training Aura [R]";

            int w = font.getWidth(text) + 18;

            HudEditor.panel(
                ctx,
                width - w - 8,
                y,
                w,
                20
            );

            ctx.drawText(
                font,
                text,
                width - w + 1,
                y + 6,
                ACCENT,
                false
            );
        }
    }
}
