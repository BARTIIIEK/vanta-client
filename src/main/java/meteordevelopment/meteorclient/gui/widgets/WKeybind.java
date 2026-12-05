/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.widgets;

import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.render.color.Color;

public class WKeybind extends WHorizontalList {
    public Runnable action;
    public Runnable actionOnSet;

    private WButton button;

    private final Keybind keybind;
    private final Keybind defaultValue;
    private boolean listening;
    private double listeningAnimation;
    private double confirmation;
    private double pulseTime;

    public WKeybind(Keybind keybind, Keybind defaultValue) {
        this.keybind = keybind;
        this.defaultValue = defaultValue;
    }

    @Override
    public void init() {
        button = add(theme.button("")).pad(3).widget();
        button.action = () -> {
            listening = true;
            button.set("...");

            if (actionOnSet != null) actionOnSet.run();
        };

        refreshLabel();
    }

    public boolean onClear() {
        if (listening) {
            keybind.reset();
            reset();

            return true;
        }

        return false;
    }

    public boolean onAction(boolean isKey, int value, int modifiers) {
        if (listening && keybind.canBindTo(isKey, value, modifiers)) {
            keybind.set(isKey, value, modifiers);
            reset();

            return true;
        }

        return false;
    }

    public void resetBind() {
        keybind.set(defaultValue);
        reset();
    }

    public void reset() {
        if (listening) confirmation = 1;
        listening = false;
        refreshLabel();
        if (Modules.get().isBinding()) {
            Modules.get().setModuleToBind(null);
        }
        if (action != null) action.run();
    }

    @Override
    protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
        listeningAnimation += ((listening ? 1 : 0) - listeningAnimation) * (1 - Math.exp(-delta * 14));
        confirmation = Math.max(0, confirmation - delta * 3.5);
        pulseTime += delta;
        double pulse = listening ? 0.6 + 0.4 * Math.sin(pulseTime * 7) : 0;
        double strength = Math.max(listeningAnimation * (0.55 + 0.45 * pulse), confirmation);
        if (strength > 0.01 && button != null) {
            double pad = theme.scale(2);
            Color outline = new Color(156, 94, 197, (int) (170 * strength));
            renderer.roundedQuad(button.x - pad, button.y - pad, button.width + pad * 2,
                button.height + pad * 2, theme.scale(7), outline);
        }
    }

    private void refreshLabel() {
        button.set(keybind.toString());
    }
}
