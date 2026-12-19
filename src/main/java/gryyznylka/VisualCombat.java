package gryyznylka;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

import java.util.Locale;

public class VisualCombat {

    private static final int ACCENT = 0xFFB6A1FF;
    private static final int WHITE = 0xFFF0EDF9;
    private static final int GRAY = 0xFF9995A8;
    private static final int RED = 0xFFFF657A;

    private static float animatedHealth = 1f;
    private static int previousTarget = -1;

    private static long lastFrame = System.nanoTime();

    public static void register() {

        Gryyznylka.modules.put("TargetHUD", true);
        Gryyznylka.modules.put("DamageFlash", true);
        Gryyznylka.modules.put("LowHealth", true);
        Gryyznylka.modules.put("Compass", false);
        Gryyznylka.modules.put("AttackCooldown", true);
        Gryyznylka.modules.put("DistanceHUD", true);
        Gryyznylka.modules.put("AbsorptionHUD", true);
        Gryyznylka.modules.put("DynamicCrosshair", false);
    }

    private static boolean enabled(String name) {
        return Gryyznylka.enabled(name);
    }

    public static void render(DrawContext ctx) {

        MinecraftClient mc = MinecraftClient.getInstance();

        if (mc.player == null || mc.options.hudHidden) {
            return;
        }

        var player = mc.player;
        var font = mc.textRenderer;

        int width = ctx.getScaledWindowWidth();
        int height = ctx.getScaledWindowHeight();

        int centerX = width / 2;
        int centerY = height / 2;

        long now = System.nanoTime();

        float dt = Math.min(
            0.1f,
            (now - lastFrame) / 1_000_000_000f
        );

        lastFrame = now;

        // DAMAGE FLASH

        if (enabled("DamageFlash") && player.hurtTime > 0) {

            int alpha = Math.min(100, player.hurtTime * 8);

            int color = (alpha << 24) | 0x00FF4267;

            ctx.fill(
                0, 0,
                width, 3,
                color
            );

            ctx.fill(
                0, height - 3,
                width, height,
                color
            );

            ctx.fill(
                0, 0,
                3, height,
                color
            );

            ctx.fill(
                width - 3, 0,
                width, height,
                color
            );
        }

        // LOW HEALTH

        if (enabled("LowHealth")
            && player.getHealth() <= 6f
            && player.isAlive()) {

            String warning = "LOW HEALTH";

            int textWidth = font.getWidth(warning);

            int x = centerX - (textWidth + 24) / 2;
            int y = 42;

            Gryyznylka.rounded(
                ctx,
                x, y,
                textWidth + 24,
                22, 7,
                0xE6381924
            );

            ctx.drawText(
                font,
                warning,
                x + 12,
                y + 7,
                RED,
                false
            );
        }

        // COMPASS

        if (enabled("Compass")) {

            String direction = player.getHorizontalFacing()
                .toString()
                .toUpperCase(Locale.ROOT);

            int yaw = Math.floorMod(
                Math.round(player.getYaw()), 360
            );

            String text = direction + "  " + yaw + "°";

            int panelWidth = font.getWidth(text) + 22;

            Gryyznylka.panel(
                ctx,
                centerX - panelWidth / 2,
                8,
                panelWidth,
                22
            );

            ctx.drawText(
                font,
                text,
                centerX - font.getWidth(text) / 2,
                15,
                ACCENT,
                false
            );
        }

        // ATTACK COOLDOWN

        float cooldown = Math.max(
            0f,
            Math.min(
                1f,
                player.getAttackCooldownProgress(0f)
            )
        );

        if (enabled("AttackCooldown")) {

            int x = centerX - 21;
            int y = centerY + 13;

            Gryyznylka.rounded(
                ctx,
                x, y,
                42, 4,
                2,
                0xCC201E2A
            );

            int progress = (int) (42 * cooldown);

            if (progress > 0) {

                Gryyznylka.rounded(
                    ctx,
                    x, y,
                    progress, 4,
                    2,
                    cooldown >= 0.99f
                        ? ACCENT
                        : 0xFF766391
                );
            }
        }

        // DYNAMIC CROSSHAIR

        if (enabled("DynamicCrosshair")) {

            int gap = 3 + (int) ((1f - cooldown) * 5);

            ctx.fill(
                centerX - gap - 4,
                centerY,
                centerX - gap,
                centerY + 1,
                ACCENT
            );

            ctx.fill(
                centerX + gap,
                centerY,
                centerX + gap + 4,
                centerY + 1,
                ACCENT
            );

            ctx.fill(
                centerX,
                centerY - gap - 4,
                centerX + 1,
                centerY - gap,
                ACCENT
            );

            ctx.fill(
                centerX,
                centerY + gap,
                centerX + 1,
                centerY + gap + 4,
                ACCENT
            );
        }

        // ABSORPTION HUD

        if (enabled("AbsorptionHUD")
            && player.getAbsorptionAmount() > 0f) {

            String text = String.format(
                Locale.ROOT,
                "+%.1f HP",
                player.getAbsorptionAmount()
            );

            int panelWidth = font.getWidth(text) + 20;

            Gryyznylka.panel(
                ctx,
                centerX - panelWidth / 2,
                height - 105,
                panelWidth,
                20
            );

            ctx.drawText(
                font,
                text,
                centerX - font.getWidth(text) / 2,
                height - 99,
                0xFFFFD76B,
                false
            );
        }

        // TARGET HUD

        if (mc.targetedEntity instanceof LivingEntity target
            && target != player
            && target.isAlive()) {

            float health = target.getHealth();

            float maxHealth = Math.max(
                1f,
                target.getMaxHealth()
            );

            float percent = Math.max(
                0f,
                Math.min(1f, health / maxHealth)
            );

            if (previousTarget != target.getId()) {

                animatedHealth = percent;
                previousTarget = target.getId();
            }

            float speed = 1f - (float) Math.exp(-12f * dt);

            animatedHealth +=
                (percent - animatedHealth) * speed;

            if (enabled("TargetHUD")) {

                int w = 158;
                int h = 54;

                int x = centerX + 31;
                int y = centerY + 24;

                x = Math.max(4, Math.min(x, width - w - 4));
                y = Math.max(4, Math.min(y, height - h - 4));

                Gryyznylka.panel(
                    ctx,
                    x, y,
                    w, h
                );

                Gryyznylka.rounded(
                    ctx,
                    x + 7,
                    y + 8,
                    36, 36,
                    8,
                    0xFF352C49
                );

                String name = target.getName().getString();

                String initial = name.isEmpty()
                    ? "?"
                    : name.substring(
                        0, name.offsetByCodePoints(0, 1)
                    );

                ctx.drawCenteredTextWithShadow(
                    font,
                    initial,
                    x + 25,
                    y + 22,
                    ACCENT
                );

                String shortName = font.trimToWidth(
                    name,
                    98
                );

                ctx.drawText(
                    font,
                    shortName,
                    x + 50,
                    y + 8,
                    WHITE,
                    false
                );

                String hp = String.format(
                    Locale.ROOT,
                    "%.1f / %.1f HP",
                    health,
                    maxHealth
                );

                ctx.drawText(
                    font,
                    hp,
                    x + 50,
                    y + 22,
                    GRAY,
                    false
                );

                Gryyznylka.rounded(
                    ctx,
                    x + 50,
                    y + 37,
                    99, 6,
                    3,
                    0xFF35313F
                );

                int barWidth = (int) (99 * animatedHealth);

                if (barWidth > 0) {

                    Gryyznylka.rounded(
                        ctx,
                        x + 50,
                        y + 37,
                        barWidth, 6,
                        3,
                        ACCENT
                    );
                }
            }

            // DISTANCE HUD

            if (enabled("DistanceHUD")) {

                float distance = player.distanceTo(target);

                String text = String.format(
                    Locale.ROOT,
                    "%.2f m",
                    distance
                );

                ctx.drawCenteredTextWithShadow(
                    font,
                    text,
                    centerX,
                    centerY - 21,
                    ACCENT
                );
            }

        } else {

            previousTarget = -1;
        }
    }
}
