/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.utils.AlignmentX;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.util.Mth;

import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT;
import static com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT;
import static meteordevelopment.meteorclient.MeteorClient.mc;

public class WMeteorModule extends WPressable implements MeteorWidget {
    private final Module module;
    private final String title;

    private double titleWidth;

    private double animationProgress1;

    private double animationProgress2;

    public WMeteorModule(Module module, String title) {
        this.module = module;
        this.title = title;
        this.tooltip = module.description;

        if (module.isActive()) {
            animationProgress1 = 1;
            animationProgress2 = 1;
        } else {
            animationProgress1 = 0;
            animationProgress2 = 0;
        }
    }

    @Override
    public double pad() {
        return theme.scale(12);
    }

    @Override
    protected void onCalculateSize() {
        double pad = pad();

        if (titleWidth == 0) titleWidth = theme.textWidth(title);

        width = pad + titleWidth + theme.scale(34) + pad;
        height = pad + theme.textHeight() + pad;
    }

    @Override
    protected void onPressed(int button) {
        if (button == MOUSE_BUTTON_LEFT) module.toggle();
        else if (button == MOUSE_BUTTON_RIGHT) mc.gui.setScreen(theme.moduleScreen(module));
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        MeteorGuiTheme theme = theme();
        double pad = pad();

        animationProgress1 += delta * 4 * ((module.isActive() || mouseOver) ? 1 : -1);
        animationProgress1 = Mth.clamp(animationProgress1, 0, 1);

        animationProgress2 += delta * 6 * (module.isActive() ? 1 : -1);
        animationProgress2 = Mth.clamp(animationProgress2, 0, 1);

        double inset = theme.scale(1);
        double cardX = x + inset;
        double cardY = y + inset;
        double cardWidth = width - inset * 2;
        double cardHeight = height - inset * 2;
        double radius = theme.scale(7);
        Color background = mix(theme.backgroundColor.get(false, true), theme.moduleBackground.get(), animationProgress1);
        Color border = mix(theme.outlineColor.get(), theme.accentColor.get(), animationProgress2 * 0.55);
        renderer.roundedQuad(cardX, cardY, cardWidth, cardHeight, radius, border);
        renderer.roundedQuad(cardX + inset, cardY + inset, cardWidth - inset * 2, cardHeight - inset * 2,
            radius - inset, background);

        // A compact animated switch indicates state; the whole card remains clickable.
        double switchWidth = theme.scale(21);
        double switchHeight = theme.scale(11);
        double switchX = x + width - pad - switchWidth;
        double switchY = y + (height - switchHeight) / 2;
        Color track = mix(theme.outlineColor.get(false, true), theme.accentColor.get(), animationProgress2);
        renderer.roundedQuad(switchX, switchY, switchWidth, switchHeight, switchHeight / 2, track);
        double knobSize = theme.scale(7);
        double knobX = switchX + theme.scale(2) + (switchWidth - knobSize - theme.scale(4)) * animationProgress2;
        renderer.roundedQuad(knobX, switchY + (switchHeight - knobSize) / 2, knobSize, knobSize,
            knobSize / 2, theme.textColor.get());

        double x = this.x + pad;
        double w = width - pad * 2 - theme.scale(28);

        if (theme.moduleAlignment.get() == AlignmentX.Center) {
            x += w / 2 - titleWidth / 2;
        } else if (theme.moduleAlignment.get() == AlignmentX.Right) {
            x += w - titleWidth;
        }

        double textLeft = this.x + pad;
        double textWidth = Math.max(1, w);
        renderer.scissorStart(textLeft, y, textWidth, height);
        renderer.text(title, x, y + (height - theme.textHeight()) / 2, theme.textColor.get(), false);
        renderer.scissorEnd();
    }

    private static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.r + (b.r - a.r) * t), (int) (a.g + (b.g - a.g) * t),
            (int) (a.b + (b.b - a.b) * t), (int) (a.a + (b.a - a.a) * t));
    }
}
