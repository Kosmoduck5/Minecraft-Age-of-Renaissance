package com.kosmoduck.kosmoera.client;

import com.kosmoduck.kosmoera.story.Cutscene;
import com.kosmoduck.kosmoera.story.TextReveal;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraftforge.client.gui.overlay.ForgeGui;

import java.util.List;

/** Чёрные полосы, затемнение, заголовок и субтитры. */
final class CutsceneOverlay {
    private CutsceneOverlay() {}

    static void render(ForgeGui gui, PoseStack pose, float partialTick, int width, int height) {
        if (!ClientCutscene.isActive()) {
            if (ClientCutscene.outro > 0) fade(pose, width, height, Math.min(1F, ClientCutscene.outro / 15F));
            return;
        }
        Cutscene def = ClientCutscene.current();
        float t = Math.max(0F, ClientCutscene.tick - 1 + partialTick);
        Font font = Minecraft.getInstance().font;

        fade(pose, width, height, def.fadeAlpha(t));
        int bar = (int) (Math.min(1F, t / 15F) * height * 0.11F);
        GuiComponent.fill(pose, 0, 0, width, bar, 0xFF000000);
        GuiComponent.fill(pose, 0, height - bar, width, height, 0xFF000000);

        for (Cutscene.Title title : def.titles()) {
            float local = t - title.tick();
            if (local < 0 || local >= title.duration()) continue;
            int alpha = (int) (255 * Math.min(1F, Math.min(local, title.duration() - local) / 15F));
            if (alpha < 8) continue;
            big(pose, font, I18n.get(title.titleKey()), width / 2, (int) (height * 0.3F), 3F, alpha << 24 | 0xFFE08A);
            big(pose, font, I18n.get(title.subtitleKey()), width / 2, (int) (height * 0.3F) + 32, 1.3F, alpha << 24 | 0xFFFFFF);
        }

        for (Cutscene.Line line : def.lines()) {
            float local = t - line.tick();
            if (local >= 0 && local < line.duration()) subtitle(pose, font, line, local, width, height);
        }

        int held = Math.min(ClientCutscene.skipHeld, ClientCutscene.SKIP_TICKS);
        String hint = I18n.get("cutscene.kosmoera.skip_hint");
        int x = width - font.width(hint) - 8;
        font.drawShadow(pose, hint, x, 6, 0x999999);
        if (held > 0) {
            GuiComponent.fill(pose, x, 17, x + font.width(hint) * held / ClientCutscene.SKIP_TICKS, 19, 0xFFFFE08A);
        }
    }

    private static void fade(PoseStack pose, int width, int height, float alpha) {
        int a = (int) (Math.max(0F, Math.min(1F, alpha)) * 255);
        if (a > 0) GuiComponent.fill(pose, 0, 0, width, height, a << 24);
    }

    private static void big(PoseStack pose, Font font, String text, int cx, int y, float scale, int color) {
        pose.pushPose();
        pose.translate(cx, y, 0);
        pose.scale(scale, scale, 1F);
        font.drawShadow(pose, text, -font.width(text) / 2F, 0, color);
        pose.popPose();
    }

    private static void subtitle(PoseStack pose, Font font, Cutscene.Line line, float local, int width, int height) {
        List<String> lines = font.getSplitter()
                .splitLines(I18n.get(line.textKey()), Math.min(320, width - 40), Style.EMPTY)
                .stream().map(FormattedText::getString).toList();
        int chars = line.typing() ? (int) (local * ClientCutscene.CHARS_PER_TICK) : (int) (local * 2.5F);
        List<String> shown = TextReveal.reveal(lines, chars);
        String speaker = I18n.get(line.speakerKey());

        int boxWidth = font.width(speaker);
        for (String s : lines) boxWidth = Math.max(boxWidth, font.width(s));
        int top = height - (lines.size() + 1) * 11 - 12;
        GuiComponent.fill(pose, (width - boxWidth) / 2 - 8, top - 5, (width + boxWidth) / 2 + 8, height - 8, 0xB0000000);
        font.drawShadow(pose, speaker, (width - font.width(speaker)) / 2F, top, 0xFF000000 | line.color());
        for (int i = 0; i < lines.size(); i++) {
            // позиция по полной строке, чтобы текст не «ползал» во время печати
            font.drawShadow(pose, shown.get(i), (width - font.width(lines.get(i))) / 2F, top + 12 + i * 11, 0xFFFFFF);
        }
    }
}
