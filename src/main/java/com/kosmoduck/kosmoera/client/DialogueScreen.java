package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.network.ModNetwork;
import com.kosmoduck.kosmoera.network.Packets;
import com.kosmoduck.kosmoera.story.Dialogues;
import com.kosmoduck.kosmoera.story.HeroType;
import com.kosmoduck.kosmoera.story.TextReveal;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Окно разговора: портрет, печатающийся текст и три ответа (мышью или клавишами 1–3). */
public class DialogueScreen extends Screen {
    private static final int PANEL_HEIGHT = 154;

    private final int entityId;
    private final HeroType hero;
    private final Dialogues.Node node;
    private final List<Button> answers = new ArrayList<>();
    private List<String> lines = List.of();
    private int chars;
    private boolean sent;
    private int left;
    private int top;
    private int panelWidth;

    DialogueScreen(int entityId, HeroType hero, Dialogues.Node node) {
        super(Component.translatable(hero.nameKey()));
        this.entityId = entityId;
        this.hero = hero;
        this.node = node;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(340, width - 16);
        left = (width - panelWidth) / 2;
        top = height - PANEL_HEIGHT - 8;
        lines = font.getSplitter().splitLines(I18n.get(node.textKey()), panelWidth - 82, Style.EMPTY)
                .stream().map(FormattedText::getString).toList();
        answers.clear();
        for (int i = 0; i < node.options().size(); i++) {
            int index = i;
            Component label = Component.literal((i + 1) + ". ")
                    .append(Component.translatable(node.options().get(i).textKey()));
            Button button = new AnswerButton(left + 8, top + 82 + i * 23, panelWidth - 16, label, b -> choose(index));
            button.visible = typed();
            answers.add(addRenderableWidget(button));
        }
    }

    private boolean typed() {
        return chars >= TextReveal.length(lines);
    }

    private void finishTyping() {
        chars = TextReveal.length(lines);
        answers.forEach(b -> b.visible = true);
    }

    private void choose(int index) {
        if (sent || !typed() || index >= node.options().size()) return;
        sent = true;
        ModNetwork.CHANNEL.sendToServer(new Packets.ChooseOption(entityId, node.id(), index));
    }

    @Override
    public void tick() {
        if (minecraft.level == null || minecraft.player == null) return;
        if (!(minecraft.level.getEntity(entityId) instanceof LivingEntity speaker)
                || !speaker.isAlive() || minecraft.player.distanceToSqr(speaker) > 64) {
            onClose();
            return;
        }
        if (typed()) return;
        int previous = chars;
        chars += 2;
        if (TextReveal.click(String.join(" ", lines), previous, chars)) {
            ClientSounds.play(hero.voice, hero.pitch, 0.35F);
        }
        if (typed()) finishTyping();
    }

    @Override
    public void render(PoseStack pose, int mouseX, int mouseY, float partialTick) {
        int accent = 0xFF000000 | hero.color;
        fill(pose, left, top, left + panelWidth, top + PANEL_HEIGHT, 0xD80B0E13);
        fill(pose, left, top, left + panelWidth, top + 2, accent);
        fill(pose, left + 8, top + 8, left + 66, top + 76, 0xFF1B212B);

        if (minecraft.level != null && minecraft.level.getEntity(entityId) instanceof LivingEntity speaker) {
            int px = left + 37;
            int py = top + 72;
            InventoryScreen.renderEntityInInventory(px, py, 30, px - mouseX, py - 45 - mouseY, speaker);
        }

        font.drawShadow(pose, title, left + 74, top + 10, accent);
        List<String> shown = TextReveal.reveal(lines, chars);
        for (int i = 0; i < shown.size(); i++) {
            font.drawShadow(pose, shown.get(i), left + 74, top + 24 + i * 11, 0xF0F0F0);
        }
        super.render(pose, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!typed()) {
            finishTyping();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (!typed() && (key == GLFW.GLFW_KEY_SPACE || key == GLFW.GLFW_KEY_ENTER)) {
            finishTyping();
            return true;
        }
        if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_3) {
            choose(key - GLFW.GLFW_KEY_1);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        ModNetwork.CHANNEL.sendToServer(new Packets.LeaveDialogue());
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private class AnswerButton extends Button {
        AnswerButton(int x, int y, int w, Component label, OnPress action) {
            super(x, y, w, 20, label, action);
        }

        @Override
        public void renderButton(PoseStack pose, int mouseX, int mouseY, float partialTick) {
            boolean hot = isHoveredOrFocused();
            fill(pose, x, y, x + width, y + height, hot ? 0xF02C3647 : 0xC0171C25);
            fill(pose, x, y, x + 2, y + height, hot ? 0xFFFFE08A : 0xFF000000 | hero.color);
            font.drawShadow(pose, getMessage(), x + 9, y + 6, hot ? 0xFFE08A : 0xE6E6E6);
        }
    }
}
