package pl.tracers;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Pasek nad glowa. Punkt (0,0) to srodek dolnej krawedzi. */
public class Panel {
    private static final int SLOT = 20;

    public static void draw(DrawContext draw, PlayerEntity p, float distance) {
        Config cfg = TracersMod.config;
        TextRenderer font = MinecraftClient.getInstance().textRenderer;

        List<ItemStack> items = new ArrayList<>();
        if (cfg.armor) {
            items.add(p.getEquippedStack(EquipmentSlot.HEAD));
            items.add(p.getEquippedStack(EquipmentSlot.CHEST));
            items.add(p.getEquippedStack(EquipmentSlot.LEGS));
            items.add(p.getEquippedStack(EquipmentSlot.FEET));
        }
        if (cfg.hands) {
            items.add(p.getMainHandStack()); // prawa reka
            items.add(p.getOffHandStack());  // lewa reka
        }

        String title = p.getName().getString();
        if (cfg.hearts) {
            title += String.format(Locale.ROOT, "  ❤ %.1f", p.getHealth() / 2);
            if (p.getAbsorptionAmount() > 0) {
                title += String.format(Locale.ROOT, " +%.1f", p.getAbsorptionAmount() / 2);
            }
        }
        if (cfg.distance) title += String.format(Locale.ROOT, "  %.0fm", distance);

        int width = Math.max(items.size() * SLOT, font.getWidth(title)) + 6;
        int itemsHeight = items.isEmpty() ? 0 : (cfg.durability ? 26 : 18);
        int height = 13 + (cfg.hearts ? 4 : 0) + itemsHeight;
        int left = -width / 2;
        int y = -height;

        draw.fill(left, y, left + width, 0, (cfg.bgAlpha << 24) | cfg.bgColor);
        draw.drawCenteredTextWithShadow(font, title, 0, y + 3, 0xFF000000 | cfg.textColor);
        y += 13;

        if (cfg.hearts) {
            float ratio = Math.max(0, Math.min(1, p.getHealth() / p.getMaxHealth()));
            int color = 0xFF000000 | ((int) (255 * (1 - ratio)) << 16) | ((int) (255 * ratio) << 8);
            draw.fill(left + 3, y, left + width - 3, y + 2, 0xFF303030);
            draw.fill(left + 3, y, left + 3 + (int) ((width - 6) * ratio), y + 2, color);
            y += 4;
        }

        int x = -items.size() * SLOT / 2 + 2;
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                draw.drawItem(stack, x, y);
                draw.drawStackOverlay(font, stack, x, y);
                if (cfg.durability && stack.isDamageable()) {
                    int remaining = stack.getMaxDamage() - stack.getDamage();
                    float r = (float) remaining / stack.getMaxDamage();
                    int color = 0xFF000000 | ((int) (255 * (1 - r)) << 16) | ((int) (255 * r) << 8);
                    draw.getMatrices().pushMatrix();
                    draw.getMatrices().translate(x + 8, y + 18);
                    draw.getMatrices().scale(0.6f, 0.6f);
                    draw.drawCenteredTextWithShadow(font, String.valueOf(remaining), 0, 0, color);
                    draw.getMatrices().popMatrix();
                }
            }
            x += SLOT;
        }
    }
}
