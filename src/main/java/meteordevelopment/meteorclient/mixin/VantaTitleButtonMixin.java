/* This file is part of the Meteor Client distribution, licensed under GPLv3. */
package meteordevelopment.meteorclient.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class VantaTitleButtonMixin extends AbstractWidget.WithInactiveMessage {
    protected VantaTitleButtonMixin(int x, int y, int width, int height, Component message) {
        super(x, y, width, height, message);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void vanta$drawTitleButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!(Minecraft.getInstance().gui.screen() instanceof TitleScreen) || !((Object) this instanceof Button) || width < 90) return;
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        int a = Math.max(0, Math.min(255, (int)(alpha * 255)));
        int bg = (a << 24) | (isHoveredOrFocused() ? 0x292432 : 0x111117);
        int text = (a << 24) | (active ? 0xf2f0f8 : 0x77757f);
        int icon = (a << 24) | 0xb9b7c5;
        // Rounded silhouette with no external textures.
        g.fill(x + 5, y, x + w - 5, y + h, bg);
        g.fill(x + 2, y + 1, x + w - 2, y + h - 1, bg);
        g.fill(x + 1, y + 2, x + w - 1, y + h - 2, bg);
        g.fill(x, y + 5, x + w, y + h - 5, bg);
        var font = Minecraft.getInstance().font;
        String key = getMessage().getContents() instanceof TranslatableContents t ? t.getKey() : "";
        boolean single = key.equals("menu.singleplayer");
        boolean multi = key.equals("menu.multiplayer");
        int labelWidth = font.width(getMessage());
        int labelX = x + (w - labelWidth + ((single || multi) ? 12 : 0)) / 2;
        if (single || multi) {
            int ix = labelX - 12, cy = y + h / 2;
            if (multi) {
                g.fill(ix, cy - 3, ix + 2, cy + 3, icon);
                g.fill(ix + 9, cy - 3, ix + 11, cy + 3, icon);
            }
            g.fill(ix + 4, cy - 5, ix + 7, cy - 1, icon);
            g.fill(ix + 3, cy - 4, ix + 8, cy - 2, icon);
            g.fill(ix + 2, cy + 1, ix + 9, cy + 4, icon);
            g.fill(ix + 3, cy, ix + 8, cy + 5, icon);
        }
        g.text(font, getMessage(), labelX, y + (h - 8) / 2, text, false);
        handleCursor(g);
        ci.cancel();
    }
}
