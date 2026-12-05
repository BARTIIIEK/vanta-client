/*
 * This file is part of the Meteor Client distribution (https://github.com/MeteorDevelopment/meteor-client).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.gui.screens;

import com.mojang.datafixers.util.Pair;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.utils.Cell;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.tabs.Tabs;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WContainer;
import meteordevelopment.meteorclient.gui.widgets.containers.WHorizontalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WTable;
import meteordevelopment.meteorclient.gui.widgets.containers.WVerticalList;
import meteordevelopment.meteorclient.gui.widgets.containers.WView;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPressable;
import meteordevelopment.meteorclient.gui.widgets.pressable.WPlus;
import meteordevelopment.meteorclient.gui.widgets.pressable.WMinus;
import meteordevelopment.meteorclient.systems.friends.Friend;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.utils.network.MeteorExecutor;
import meteordevelopment.meteorclient.systems.config.Config;
import meteordevelopment.meteorclient.systems.modules.Category;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.misc.NbtUtils;
import meteordevelopment.meteorclient.utils.misc.input.Input;
import meteordevelopment.meteorclient.utils.render.color.Color;
import net.minecraft.client.input.KeyEvent;
import org.apache.commons.lang3.SystemUtils;
import org.jspecify.annotations.NonNull;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static com.mojang.blaze3d.platform.InputConstants.*;
import static meteordevelopment.meteorclient.MeteorClient.mc;
import static meteordevelopment.meteorclient.utils.Utils.getWindowHeight;
import static meteordevelopment.meteorclient.utils.Utils.getWindowWidth;

/** A single, tabbed module browser. The other Meteor screens remain unchanged. */
public class ModulesScreen extends TabScreen {
    private static final Color PANEL = new Color(13, 10, 20, 250);
    private static final Color HEADER = new Color(21, 16, 31, 255);
    private static final Color EDGE = new Color(58, 39, 78, 255);
    private static final Color SELECTED = new Color(47, 30, 65, 255);
    private static final Color HOVER = new Color(34, 25, 47, 255);
    private static final Color ACCENT = new Color(156, 94, 197, 255);
    private static final Color MUTED = new Color(160, 148, 176, 255);
    private static final Color WHITE = new Color(238, 232, 245, 255);

    private Category selectedCategory;
    private boolean favorites;
    private boolean showingFriends;
    private WTextBox search;
    private WTextBox friendName;
    private WView results;
    private double panelWidth;
    private double panelHeight;
    private double sidebarWidth;
    private double sidebarHeight;
    private double contentWidth;
    private double moduleWidth;
    private double moduleHeight;
    private int columns;
    private double openProgress;

    public ModulesScreen(GuiTheme theme) {
        super(theme, Tabs.get().getFirst());
    }

    @Override
    public void initWidgets() {
        boolean firstSearch = search == null;
        double scale = theme.scale(1);
        panelWidth = Math.min(getWindowWidth() - theme.scale(24), Math.max(theme.scale(820), getWindowWidth() * 0.82));
        panelHeight = Math.min(getWindowHeight() - theme.scale(24), Math.max(theme.scale(460), getWindowHeight() * 0.80));
        double inside = panelWidth - theme.scale(24);

        WPanel panel = add(new WPanel()).center().widget();
        panel.minWidth = panelWidth / scale;
        panel.spacing = 0;

        panel.add(theme.label("VANTA CLIENT", true)).padLeft(14).padTop(9).padBottom(4);
        double brandHeight = theme.textHeight(true) + theme.scale(13);

        List<Category> categories = new ArrayList<>();
        for (Category category : Modules.loopCategories()) {
            if (Modules.get().getGroup(category).stream().anyMatch(m -> !Config.get().hiddenModules.get().contains(m))) categories.add(category);
        }
        if (selectedCategory == null || !categories.contains(selectedCategory)) {
            selectedCategory = categories.isEmpty() ? null : categories.getFirst();
        }

        // The category list has its own scroll area so add-on categories remain reachable.
        sidebarWidth = theme.scale(145);
        for (Category category : categories) {
            double iconWidth = theme.categoryIcons() ? theme.scale(16) : 0;
            sidebarWidth = Math.max(sidebarWidth, theme.textWidth(category.name) + theme.scale(20) + iconWidth);
        }
        sidebarWidth = Math.min(sidebarWidth, Math.max(theme.scale(90), inside * 0.32));
        contentWidth = inside - sidebarWidth - theme.scale(8);
        columns = Math.max(1, Math.min(3, (int) (contentWidth / theme.scale(180))));
        sidebarHeight = Math.max(theme.scale(50), panelHeight - brandHeight - theme.scale(22));

        int largestCategory = 0;
        for (Category category : categories) {
            int count = (int) Modules.get().getGroup(category).stream()
                .filter(module -> !Config.get().hiddenModules.get().contains(module)).count();
            largestCategory = Math.max(largestCategory, count);
        }
        int maxRows = Math.max(1, (largestCategory + columns - 1) / columns);
        double gap = theme.scale(7);
        double resultsHeight = Math.max(theme.scale(50), sidebarHeight - theme.scale(65));
        // Reserve space for a scrollbar and section padding in every view, so widths stay identical.
        moduleWidth = Math.max(theme.scale(60), Math.floor((contentWidth - theme.scale(24) - gap * (columns - 1)) / columns));
        moduleHeight = Math.max(theme.textHeight() + theme.scale(24),
            Math.floor((resultsHeight - gap * (maxRows - 1)) / maxRows));

        WHorizontalList layout = panel.add(theme.horizontalList()).expandX().padHorizontal(12).padTop(8).widget();
        layout.spacing = 8;
        WSidebar sidebar = layout.add(new WSidebar()).top().widget();
        sidebar.minWidth = sidebarWidth / scale;
        WView categoryList = sidebar.add(theme.view()).expandX().top().widget();
        categoryList.maxHeight = sidebarHeight;
        categoryList.spacing = 4;
        categoryList.scrollOnlyWhenMouseOver = true;

        for (Category category : categories) {
            categoryList.add(new NavButton(category.name, !showingFriends && !favorites && category == selectedCategory, category, () -> {
                selectedCategory = category;
                favorites = false;
                showingFriends = false;
                if (search != null) search.set("");
                rebuildPanel();
            })).expandX();
        }
        categoryList.add(new NavButton("Favorites", !showingFriends && favorites, null, () -> {
            favorites = true;
            showingFriends = false;
            if (search != null) search.set("");
            rebuildPanel();
        })).expandX();
        categoryList.add(new NavButton("Friends", showingFriends, null, () -> {
            favorites = false;
            showingFriends = true;
            if (search != null) search.set("");
            rebuildPanel();
        })).expandX();

        WVerticalList content = layout.add(theme.verticalList()).expandX().top().widget();
        content.minWidth = contentWidth / scale;
        content.spacing = 5;
        if (showingFriends) {
            search = null;
            initFriends(content, resultsHeight);
        } else {
            friendName = null;
            enterAction = null;
            search = content.add(theme.textBox("", "Search modules or settings..."))
                .expandX().widget();
            search.action = this::refreshResults;
            if (firstSearch) search.setFocused(true);

            AnimatedResults animatedResults = content.add(new AnimatedResults()).expandX().widget();
            results = animatedResults.view;
            results.spacing = 4;
            results.scrollOnlyWhenMouseOver = true;
            results.maxHeight = resultsHeight;
            refreshResults();

            if (theme.modulesHelpText()) {
                content.add(theme.label("Left click - Toggle module    |    Right click - Open module settings"))
                    .padTop(4);
            }
        }
    }

    private void initFriends(WVerticalList content, double resultsHeight) {
        content.add(theme.label("Friends", true)).padBottom(4);
        WHorizontalList addRow = content.add(theme.horizontalList()).expandX().widget();
        addRow.spacing = 6;
        friendName = addRow.add(theme.textBox("", (_, c) -> c != ' ')).expandX().widget();
        WPlus add = addRow.add(theme.plus()).widget();
        add.action = () -> {
            Friend friend = new Friend(friendName.get().trim());
            if (!Friends.get().add(friend)) return;
            friendName.set("");
            friendName.setFocused(true);
            refreshFriends();
            MeteorExecutor.execute(() -> {
                friend.updateInfo();
                mc.execute(() -> {
                    if (showingFriends) refreshFriends();
                });
            });
        };
        enterAction = add.action;

        AnimatedResults animated = content.add(new AnimatedResults()).expandX().widget();
        results = animated.view;
        results.spacing = 4;
        results.scrollOnlyWhenMouseOver = true;
        results.maxHeight = Math.max(theme.scale(50), resultsHeight - theme.scale(25));
        refreshFriends();
    }

    private void refreshFriends() {
        if (!showingFriends || results == null) return;
        results.clear();
        WTable table = results.add(theme.table()).expandX().widget();
        table.horizontalSpacing = 8;
        table.verticalSpacing = 6;
        for (Friend friend : Friends.get()) {
            table.add(theme.texture(32, 32, friend.getHead().needsRotate() ? 90 : 0, friend.getHead()));
            table.add(theme.label(friend.getName())).expandCellX();
            if (Friends.isPermanentName(friend.getName())) {
                table.add(theme.label("Permanent")).right();
            } else {
                WMinus remove = table.add(theme.minus()).right().widget();
                remove.action = () -> {
                    Friends.get().remove(friend);
                    refreshFriends();
                };
            }
            table.row();
        }
    }

    private void refreshResults() {
        if (showingFriends || results == null || search == null) return;
        results.clear();
        String query = search.get().trim();
        if (!query.isEmpty()) {
            List<Pair<Module, String>> matches = Modules.get().searchTitles(query);
            int count = Math.min(Config.get().moduleSearchCount.get(), matches.size());
            if (count > 0) {
                WSection section = results.add(theme.section("Modules")).expandX().widget();
                addGrid(section, matches.subList(0, count));
            }
            List<Pair<Module, String>> settings = new ArrayList<>();
            for (Module module : Modules.get().searchSettingTitles(query)) {
                if (settings.size() >= Config.get().moduleSearchCount.get()) break;
                settings.add(Pair.of(module, module.title));
            }
            if (!settings.isEmpty()) {
                WSection section = results.add(theme.section("Settings")).expandX().widget();
                addGrid(section, settings);
            }
            if (count == 0 && settings.isEmpty()) results.add(theme.label("No results."));
            return;
        }

        List<Module> modules = new ArrayList<>();
        if (favorites) {
            for (Module module : Modules.get().getAll()) if (module.favorite) modules.add(module);
            modules.sort(Comparator.comparing(m -> m.name, String.CASE_INSENSITIVE_ORDER));
        } else if (selectedCategory != null) {
            for (Module module : Modules.get().getGroup(selectedCategory)) {
                if (!Config.get().hiddenModules.get().contains(module)) modules.add(module);
            }
        }
        List<Pair<Module, String>> entries = new ArrayList<>();
        for (Module module : modules) entries.add(Pair.of(module, module.title));
        if (entries.isEmpty()) results.add(theme.label("No modules."));
        else addGrid(results, entries);
    }

    private void addGrid(WContainer container, List<Pair<Module, String>> entries) {
        WTable grid = container.add(theme.table()).expandX().widget();
        grid.horizontalSpacing = 7;
        grid.verticalSpacing = 7;
        for (int i = 0; i < entries.size(); i++) {
            if (i > 0 && i % columns == 0) grid.row();
            Pair<Module, String> entry = entries.get(i);
            grid.add(new FixedModule(theme.module(entry.getFirst(), entry.getSecond()))).expandWidgetX();
        }
    }

    private class FixedModule extends WContainer {
        private final WWidget module;

        private FixedModule(WWidget module) {
            this.module = module;
        }

        @Override
        public void init() {
            add(module).expandWidgetX().expandWidgetY();
        }

        @Override
        protected void onCalculateSize() {
            width = moduleWidth;
            height = moduleHeight;
        }
    }

    private void rebuildPanel() {
        String query = search != null ? search.get() : "";
        boolean focused = search != null && search.isFocused();
        clear();
        initWidgets();
        if (search != null) {
            search.set(query);
            search.setFocused(focused || query.isEmpty());
            if (search.isFocused()) search.setCursorMax();
            refreshResults();
        }
    }

    @Override
    protected void init() {
        super.init();
        // Lists may have changed while a child screen was open.
        if (showingFriends) refreshFriends();
        else refreshResults();
    }

    @Override
    public void resize(int width, int height) {
        super.resize(width, height);
        if (search != null || friendName != null) rebuildPanel();
    }

    @Override
    public boolean keyPressed(@NonNull KeyEvent input) {
        if (locked) return false;
        boolean ctrl = SystemUtils.IS_OS_MAC
            ? Input.modsMatch(input.modifiers(), MOD_SUPER)
            : Input.modsMatch(input.modifiers(), MOD_CONTROL);
        if (ctrl && input.key() == KEY_F && search != null) {
            search.setFocused(true);
            search.setCursorMax();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean toClipboard() {
        return showingFriends ? NbtUtils.toClipboard(Friends.get()) : NbtUtils.toClipboard(Modules.get());
    }

    @Override
    public boolean fromClipboard() {
        boolean success = showingFriends ? NbtUtils.fromClipboard(Friends.get()) : NbtUtils.fromClipboard(Modules.get());
        if (success && showingFriends) refreshFriends();
        return success;
    }

    @Override
    public void reload() {
        rebuildPanel();
    }

    private class AnimatedResults extends WContainer {
        private double progress;
        private WView view;

        @Override
        public void init() {
            view = add(theme.view()).expandX().top().widget();
        }

        @Override
        public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            progress = Math.min(1, progress + delta * 7);
            double remaining = 1 - progress;
            double offset = Math.round(theme.scale(10) * remaining * remaining);
            if (offset == 0) return super.render(renderer, mouseX, mouseY, delta);

            // Move only for rendering; hitboxes and the scroll position stay unchanged.
            for (Cell<?> cell : cells) cell.move(offset, 0);
            renderer.scissorStart(x, y, width, height);
            boolean rendered = super.render(renderer, mouseX, mouseY, delta);
            renderer.scissorEnd();
            for (Cell<?> cell : cells) cell.move(-offset, 0);
            return rendered;
        }
    }

    private class WSidebar extends WContainer {
        @Override
        protected void onCalculateSize() {
            super.onCalculateSize();
            width = Math.max(width, sidebarWidth);
            height = Math.max(height, sidebarHeight);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            renderer.roundedQuad(x, y, width, height, theme.scale(9), HEADER);
        }
    }

    private class WPanel extends WVerticalList {
        @Override
        public boolean render(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            openProgress = Math.min(1, openProgress + delta * 6);
            double remaining = 1 - openProgress;
            double offset = Math.round(theme.scale(14) * remaining * remaining * remaining);
            if (offset == 0) return super.render(renderer, mouseX, mouseY, delta);

            // Animate only the drawn position; the normal layout and hitboxes stay intact.
            move(0, offset);
            try {
                return super.render(renderer, mouseX, mouseY, delta);
            } finally {
                move(0, -offset);
            }
        }

        @Override
        protected void onCalculateSize() {
            super.onCalculateSize();
            height = Math.max(height, panelHeight);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            double border = theme.scale(1);
            renderer.roundedQuad(x, y, width, height, theme.scale(12), EDGE);
            renderer.roundedQuad(x + border, y + border, width - border * 2, height - border * 2,
                theme.scale(11), PANEL);
        }
    }

    private class NavButton extends WPressable {
        private final String label;
        private final boolean selected;
        private final Category category;

        private NavButton(String label, boolean selected, Category category, Runnable action) {
            this.label = label;
            this.selected = selected;
            this.category = category;
            this.action = action;
        }

        @Override
        protected void onCalculateSize() {
            double iconWidth = category != null && theme.categoryIcons() ? theme.scale(16) : 0;
            width = theme.textWidth(label) + theme.scale(20) + iconWidth;
            height = theme.textHeight() + theme.scale(16);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            double inset = theme.scale(2);
            renderer.roundedQuad(x + inset, y + inset, width - inset * 2, height - inset * 2,
                theme.scale(6), selected ? SELECTED : mouseOver ? HOVER : HEADER);
            if (selected) {
                if (parent != null && parent.getView() != null) {
                    renderer.roundedQuad(x + inset, y + theme.scale(7), theme.scale(3), height - theme.scale(14), theme.scale(1.5), ACCENT);
                } else {
                    renderer.roundedQuad(x + theme.scale(10), y + height - theme.scale(4), width - theme.scale(20),
                        theme.scale(2), theme.scale(1), ACCENT);
                }
            }
            double iconWidth = category != null && theme.categoryIcons() ? theme.scale(16) : 0;
            if (iconWidth > 0) {
                int iconX = (int) (x + theme.scale(5));
                int iconY = (int) (y + (height - theme.scale(12)) / 2);
                renderer.post(() -> renderer.item(category.icon.get(), iconX, iconY, (float) theme.scale(0.75), true));
            }
            renderer.text(label, x + theme.scale(10) + iconWidth, y + (height - theme.textHeight()) / 2, selected ? WHITE : MUTED, false);
        }
    }
}
