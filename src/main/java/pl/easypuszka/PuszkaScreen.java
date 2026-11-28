package pl.easypuszka;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.function.IntConsumer;

public class PuszkaScreen extends Screen {
    private static CanType lastType = CanType.CYTRYNOWA;
    private static int lastAmount = 64;

    private CanType selected = lastType;
    private int amount = lastAmount;

    private ButtonWidget lemonButton;
    private ButtonWidget strawberryButton;

    public PuszkaScreen() {
        super(Text.literal("EasyPuszka"));
    }

    private int top() {
        return this.height / 2 - 100;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int t = top();

        lemonButton = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> select(CanType.CYTRYNOWA))
                .dimensions(cx - 100, t + 72, 98, 20).build());
        strawberryButton = addDrawableChild(ButtonWidget.builder(Text.empty(), b -> select(CanType.TRUSKAWKOWA))
                .dimensions(cx + 2, t + 72, 98, 20).build());

        addDrawableChild(new AmountSlider(cx - 100, t + 98, 200, 20, amount, v -> {
            amount = v;
            lastAmount = v;
        }));

        addDrawableChild(ButtonWidget.builder(Text.literal("Daj puszki"), b -> give())
                .dimensions(cx - 100, t + 124, 200, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Zamknij"), b -> this.close())
                .dimensions(cx - 100, t + 148, 200, 20).build());

        refreshButtons();
    }

    private void select(CanType type) {
        selected = type;
        lastType = type;
        refreshButtons();
    }

    private void refreshButtons() {
        lemonButton.setMessage(typeLabel(CanType.CYTRYNOWA));
        strawberryButton.setMessage(typeLabel(CanType.TRUSKAWKOWA));
    }

    private Text typeLabel(CanType type) {
        if (type == selected) {
            return Text.literal("[ " + type.label + " ]").formatted(type.color, Formatting.BOLD);
        }
        return Text.literal(type.label).formatted(Formatting.GRAY);
    }

    private void give() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) {
            return;
        }
        ItemStack stack = selected.createStack(amount);
        int requested = stack.getCount();
        mc.player.getInventory().insertStack(stack); // tylko po stronie klienta = ghost item
        int given = requested - stack.getCount();

        if (given <= 0) {
            mc.player.sendMessage(Text.literal("Brak miejsca w ekwipunku!").formatted(Formatting.RED), true);
        } else {
            mc.player.sendMessage(Text.literal("Dodano " + given + "x Puszka " + selected.label)
                    .formatted(selected.color), true);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);

        int cx = this.width / 2;
        int t = top();

        context.drawCenteredTextWithShadow(this.textRenderer, this.title, cx, t, 0xFFFFFFFF);

        ItemStack preview = selected.createStack(amount);
        int px = cx - 24;
        int py = t + 16;

        context.getMatrices().push();
        context.getMatrices().translate(px, py, 0);
        context.getMatrices().scale(3.0f, 3.0f, 1.0f);
        context.drawItem(preview, 0, 0);
        context.getMatrices().pop();

        context.drawCenteredTextWithShadow(this.textRenderer,
                Text.literal("x" + amount).formatted(Formatting.WHITE), cx + 44, py + 20, 0xFFFFFFFF);

        if (mouseX >= px && mouseX < px + 48 && mouseY >= py && mouseY < py + 48) {
            context.drawItemTooltip(this.textRenderer, preview, mouseX, mouseY);
        }
    }

    /** Suwak 1-64 (co 1). */
    private static class AmountSlider extends SliderWidget {
        private final IntConsumer onChange;

        AmountSlider(int x, int y, int width, int height, int amount, IntConsumer onChange) {
            super(x, y, width, height, Text.empty(), (amount - 1) / 63.0);
            this.onChange = onChange;
            updateMessage();
        }

        private int currentAmount() {
            return (int) Math.round(1 + this.value * 63);
        }

        @Override
        protected void updateMessage() {
            setMessage(Text.literal("Ilość: " + currentAmount()));
        }

        @Override
        protected void applyValue() {
            int a = currentAmount();
            this.value = (a - 1) / 63.0; // przyciąganie do pełnych wartości
            if (onChange != null) {
                onChange.accept(a);
            }
        }
    }
}
