/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.themes.meteor.widgets.input;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorWidget;
import meteordevelopment.meteorclient.gui.widgets.input.WSlider;
import meteordevelopment.meteorclient.utils.render.color.Color;

public class WMeteorSlider extends WSlider implements MeteorWidget {
    private double displayedFraction = Double.NaN;
    private double interaction;
    public WMeteorSlider(double value, double min, double max) {
        super(value, min, max);
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        double travel = Math.max(0, width - handleSize());
        double target = max > min ? Math.max(0, Math.min(1, (value - min) / (max - min))) : 0;
        if (Double.isNaN(displayedFraction)) displayedFraction = target;
        else displayedFraction += (target - displayedFraction) * (1 - Math.exp(-delta * 24));
        double active = dragging || handleMouseOver ? 1 : 0;
        interaction += (active - interaction) * (1 - Math.exp(-delta * 15));
        double valueWidth = travel * displayedFraction;

        renderBar(renderer, valueWidth);
        renderHandle(renderer, valueWidth);
    }

    private void renderBar(GuiRenderer renderer, double valueWidth) {
        MeteorGuiTheme theme = theme();

        double s = theme.scale(3);
        double handleSize = handleSize();

        double x = this.x + handleSize / 2;
        double y = this.y + height / 2 - s / 2;

        renderer.roundedQuad(x, y, valueWidth, s, s / 2, theme.sliderLeft.get());
        renderer.roundedQuad(x + valueWidth, y, width - valueWidth - handleSize, s, s / 2, theme.sliderRight.get());
    }

    private void renderHandle(GuiRenderer renderer, double valueWidth) {
        MeteorGuiTheme theme = theme();
        double s = handleSize();

        double glow = theme.scale(2.5) * interaction;
        if (glow > 0.01) {
            Color accent = theme.accentColor.get();
            Color halo = new Color(accent.r, accent.g, accent.b, (int) (55 * interaction));
            renderer.roundedQuad(x + valueWidth - glow, y - glow, s + glow * 2, s + glow * 2, s / 2 + glow, halo);
        }
        renderer.quad(x + valueWidth, y, s, s, GuiRenderer.CIRCLE, theme.sliderHandle.get(dragging, handleMouseOver));
    }
}
