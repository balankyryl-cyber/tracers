package pl.tracers;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

public class ConfigScreen extends Screen {
    private static final String[] TARGETS = {"Szkielet", "Linie", "Tlo paska", "Tekst"};
    private static int target = 0;
    private static final int W = 130;

    private final Screen parent;
    private final Config cfg = TracersMod.config;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Tracers"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x1 = width / 2 - W * 3 / 2 - 4;
        int x2 = x1 + W + 4;
        int y = 24;

        toggle(x1, y, "Mod", () -> cfg.enabled, v -> cfg.enabled = v);
        toggle(x1, y += 20, "Szkielet", () -> cfg.skeleton, v -> cfg.skeleton = v);
        toggle(x1, y += 20, "Linie", () -> cfg.tracers, v -> cfg.tracers = v);
        toggle(x1, y += 20, "Pasek", () -> cfg.panel, v -> cfg.panel = v);
        toggle(x1, y += 20, "Zbroja", () -> cfg.armor, v -> cfg.armor = v);
        toggle(x1, y += 20, "Durability", () -> cfg.durability, v -> cfg.durability = v);
        toggle(x1, y += 20, "Rece", () -> cfg.hands, v -> cfg.hands = v);
        toggle(x1, y += 20, "Serca", () -> cfg.hearts, v -> cfg.hearts = v);
        toggle(x1, y += 20, "Dystans", () -> cfg.distance, v -> cfg.distance = v);
        toggle(x1, y += 20, "Kierunek", () -> cfg.compass, v -> cfg.compass = v);

        y = 24;
        slider(x2, y, 0.3, 3, cfg.scale, v -> cfg.scale = (float) v,
                v -> String.format("Rozmiar paska: %.1fx", v));
        slider(x2, y += 20, 0, 2, cfg.height, v -> cfg.height = (float) v,
                v -> String.format("Wysokosc: %.1f", v));
        slider(x2, y += 20, 0.5, 4, cfg.lineWidth, v -> cfg.lineWidth = (float) v,
                v -> String.format("Grubosc linii: %.1f", v));
        slider(x2, y += 20, 8, 256, cfg.range, v -> cfg.range = (int) v,
                v -> "Zasieg: " + (int) v);
        slider(x2, y += 20, 0, 255, cfg.bgAlpha, v -> cfg.bgAlpha = (int) v,
                v -> "Krycie tla: " + (int) v);
        slider(x2, y += 20, 0.5, 2, cfg.compassScale, v -> cfg.compassScale = (float) v,
                v -> String.format("Pasek kierunku: %.1fx", v));

        addDrawableChild(ButtonWidget.builder(Text.literal("Kolor: " + TARGETS[target]), b -> {
            target = (target + 1) % TARGETS.length;
            clearAndInit();
        }).dimensions(x2, y += 20, W, 18).build());

        channel(x2, y += 20, "R", 16);
        channel(x2, y += 20, "G", 8);
        channel(x2, y += 20, "B", 0);

        addDrawableChild(ButtonWidget.builder(Text.literal("Gotowe"), b -> close())
                .dimensions(x2 + W + 4, 204, W, 18).build());
    }

    private int color() {
        return switch (target) {
            case 0 -> cfg.skeletonColor;
            case 1 -> cfg.tracerColor;
            case 2 -> cfg.bgColor;
            default -> cfg.textColor;
        };
    }

    private void setColor(int c) {
        switch (target) {
            case 0 -> cfg.skeletonColor = c;
            case 1 -> cfg.tracerColor = c;
            case 2 -> cfg.bgColor = c;
            default -> cfg.textColor = c;
        }
    }

    private void channel(int x, int y, String name, int shift) {
        slider(x, y, 0, 255, (color() >> shift) & 0xFF,
                v -> setColor((color() & ~(0xFF << shift)) | ((int) v << shift)),
                v -> name + ": " + (int) v);
    }

    private void toggle(int x, int y, String name, BooleanSupplier get, Consumer<Boolean> set) {
        addDrawableChild(ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean());
            b.setMessage(label(name, get.getAsBoolean()));
        }).dimensions(x, y, W, 18).build());
    }

    private static Text label(String name, boolean on) {
        return Text.literal(name + ": " + (on ? "§aWL" : "§cWYL"));
    }

    private void slider(int x, int y, double min, double max, double current,
                        DoubleConsumer set, DoubleFunction<String> label) {
        addDrawableChild(new SliderWidget(x, y, W, 18, Text.literal(label.apply(current)),
                (current - min) / (max - min)) {
            @Override
            protected void updateMessage() {
                setMessage(Text.literal(label.apply(min + value * (max - min))));
            }

            @Override
            protected void applyValue() {
                set.accept(min + value * (max - min));
            }
        });
    }

    @Override
    public void render(DrawContext draw, int mouseX, int mouseY, float delta) {
        super.render(draw, mouseX, mouseY, delta);
        draw.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFFFFFFFF);

        // podglad paska na twojej postaci
        int x = width / 2 + W / 2 + 4 + W / 2;
        draw.drawCenteredTextWithShadow(textRenderer, "Podglad", x, 28, 0xFFAAAAAA);
        if (client != null && client.player != null && cfg.panel) {
            float s = Math.min(cfg.scale, 1.1f); // zeby zmiescil sie w kolumnie
            draw.getMatrices().pushMatrix();
            draw.getMatrices().translate(x, 110);
            draw.getMatrices().scale(s, s);
            Panel.draw(draw, client.player, 12);
            draw.getMatrices().popMatrix();
        }
        draw.fill(x - 20, 130, x + 20, 138, 0xFF000000 | cfg.skeletonColor);
        draw.fill(x - 20, 142, x + 20, 150, 0xFF000000 | cfg.tracerColor);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        cfg.save();
        if (client != null) client.setScreen(parent);
    }
}
