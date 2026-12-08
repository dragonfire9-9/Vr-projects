package com.nightmarestorm.client.lobby;

import com.google.gson.JsonObject;
import com.nightmarestorm.client.ui.ScreenCapture;
import com.nightmarestorm.config.ClientConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.LevelSummary;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The multiplayer interface behind the torn title screen: browse public lobbies, join by code,
 * answer invitations, host a world, and, once inside a lobby, see who is there and manage them.
 */
public class LobbyScreen extends Screen {
    private enum Mode { BROWSE, HOST, PICK_WORLD, LOBBY }

    private static final int RED = 0x8A1C1C, BONE = 0xD8D0C4, ASH = 0x8C857C, DIM = 0x5A544E;
    private static final int ROW = 22;

    private final Screen parent;
    private Mode mode;
    private final RandomSource rng = RandomSource.create();
    private final long opened = Util.getMillis();

    private List<LobbyInfo> lobbies = List.of();
    private List<LevelSummary> worlds = List.of();
    private boolean loading;
    private String status;
    private int statusColor = ASH;
    private long statusAt;
    private int scroll;
    private int lastRefresh = -1000;
    private int ticks;

    // host settings, kept between mode switches
    private String hostName;
    private boolean hostPublic = true, hostInviteOnly;
    private int hostMax = 4;

    private EditBox codeBox, nameBox, inviteBox;

    public LobbyScreen(Screen parent) {
        super(Component.translatable("lobby.nightmarestorm.title"));
        this.parent = parent;
        this.mode = LobbySession.current() != null ? Mode.LOBBY : Mode.BROWSE;
    }

    /** Opens straight onto the host panel (the pause menu's "Open to Lobby"). */
    public static LobbyScreen hostingCurrentWorld(Screen parent) {
        LobbyScreen s = new LobbyScreen(parent);
        if (s.mode != Mode.LOBBY) s.mode = Mode.HOST;
        return s;
    }

    private boolean inWorld() { return minecraft != null && minecraft.level != null; }
    private boolean inSingleplayer() { return minecraft.getSingleplayerServer() != null; }

    private void say(String text, boolean bad) { status = text; statusColor = bad ? 0xC04040 : ASH; statusAt = Util.getMillis(); }
    private Consumer<String> failure() { return m -> { loading = false; say(m, true); }; }

    private void switchTo(Mode m) { mode = m; scroll = 0; rebuildWidgets(); }

    // ------------------------------------------------------------------ layout

    private int panelLeft() { return width / 2 - 200; }
    private int panelRight() { return width / 2 + 222; }
    private int listTop() { return 64; }
    private int listBottom() { return height - 64; }

    @Override
    protected void init() {
        if (hostName == null) hostName = minecraft.getUser().getName() + "'s storm";
        int l = panelLeft(), r = panelRight();
        switch (mode) {
            case BROWSE -> {
                int split = l + 250;
                codeBox = new EditBox(font, split + 12, listTop() + 16, 80, 18, Component.translatable("lobby.nightmarestorm.code"));
                codeBox.setMaxLength(6);
                codeBox.setFilter(s -> s.matches("[A-Za-z0-9]*"));
                codeBox.setHint(Component.literal("ABC123").withColor(DIM));
                addRenderableWidget(codeBox);
                addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.join"), b -> joinCode(codeBox.getValue()))
                        .bounds(split + 96, listTop() + 15, 52, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.host"), b -> switchTo(Mode.HOST))
                        .bounds(split + 12, listTop() + 56, 136, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.refresh"), b -> refresh())
                        .bounds(l, listBottom() + 8, 80, 20).build());
                if (ticks - lastRefresh > 100) refresh();
                LobbySession.refreshInvites();
            }
            case HOST -> {
                int y = listTop() + 10;
                nameBox = new EditBox(font, l + 110, y, 220, 18, Component.translatable("lobby.nightmarestorm.lobby_name"));
                nameBox.setMaxLength(32);
                nameBox.setValue(hostName);
                nameBox.setResponder(s -> hostName = s);
                addRenderableWidget(nameBox);
                addRenderableWidget(Button.builder(visLabel(), b -> { hostPublic = !hostPublic; b.setMessage(visLabel()); })
                        .bounds(l + 110, y + 26, 220, 20).build());
                addRenderableWidget(Button.builder(inviteLabel(), b -> { hostInviteOnly = !hostInviteOnly; b.setMessage(inviteLabel()); })
                        .bounds(l + 110, y + 50, 220, 20).build());
                addRenderableWidget(Button.builder(maxLabel(), b -> { hostMax = hostMax >= 8 ? 2 : hostMax + 1; b.setMessage(maxLabel()); })
                        .bounds(l + 110, y + 74, 220, 20).build());
                if (inSingleplayer()) {
                    addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.host_this"), b -> hostNow())
                            .bounds(l + 110, y + 110, 220, 20).build());
                } else if (!inWorld()) {
                    addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.pick_world"), b -> { loadWorlds(); switchTo(Mode.PICK_WORLD); })
                            .bounds(l + 110, y + 110, 220, 20).build());
                }
                addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> switchTo(Mode.BROWSE)).bounds(l, listBottom() + 8, 80, 20).build());
            }
            case PICK_WORLD -> {
                addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.new_world"), b -> {
                    hostThen(() -> CreateWorldScreen.openFresh(minecraft, this));
                }).bounds(r - 120, listBottom() + 8, 120, 20).build());
                addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> switchTo(Mode.HOST)).bounds(l, listBottom() + 8, 80, 20).build());
            }
            case LOBBY -> {
                LobbyInfo lob = LobbySession.current();
                if (lob == null) { mode = Mode.BROWSE; init(); return; }
                LobbyInfo.Member me = LobbySession.me();
                boolean host = LobbySession.hosting();
                boolean staff = me != null && (me.host() || me.cohost());
                int side = l + 250;
                if (staff) {
                    inviteBox = new EditBox(font, side + 10, listTop() + 112, 104, 18, Component.translatable("lobby.nightmarestorm.invite_name"));
                    inviteBox.setMaxLength(16);
                    inviteBox.setHint(Component.translatable("lobby.nightmarestorm.invite_hint").withColor(DIM));
                    addRenderableWidget(inviteBox);
                    addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.invite"), b -> {
                        String n = inviteBox.getValue().trim();
                        if (n.isEmpty()) return;
                        LobbySession.invite(n, () -> { say(Component.translatable("lobby.nightmarestorm.invited", n).getString(), false); inviteBox.setValue(""); }, failure());
                    }).bounds(side + 118, listTop() + 111, 44, 20).build());
                }
                if (host) {
                    addRenderableWidget(Button.builder(Component.translatable(lob.isPublic() ? "lobby.nightmarestorm.vis.public" : "lobby.nightmarestorm.vis.private"),
                            b -> settings(LobbyApi.obj("visibility", lob.isPublic() ? "PRIVATE" : "PUBLIC"))).bounds(side + 10, listTop() + 140, 152, 20).build());
                    addRenderableWidget(Button.builder(Component.translatable(lob.locked() ? "lobby.nightmarestorm.locked" : "lobby.nightmarestorm.unlocked"),
                            b -> settings(LobbyApi.obj("locked", !lob.locked()))).bounds(side + 10, listTop() + 164, 152, 20).build());
                    addRenderableWidget(Button.builder(Component.translatable(lob.inviteOnly() ? "lobby.nightmarestorm.invite_only.on" : "lobby.nightmarestorm.invite_only.off"),
                            b -> settings(LobbyApi.obj("inviteOnly", !lob.inviteOnly()))).bounds(side + 10, listTop() + 188, 152, 20).build());
                }
                addRenderableWidget(Button.builder(Component.translatable(host ? "lobby.nightmarestorm.close" : "lobby.nightmarestorm.leave"), b -> leave())
                        .bounds(l, listBottom() + 8, 100, 20).build());
                if (!host && !inWorld()) {
                    addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.rejoin"), b -> LobbySession.connect(this))
                            .bounds(r - 100, listBottom() + 8, 100, 20).build());
                }
                addRenderableWidget(Button.builder(Component.translatable("lobby.nightmarestorm.copy_code"), b -> {
                    minecraft.keyboardHandler.setClipboard(lob.code());
                    say(Component.translatable("lobby.nightmarestorm.copied").getString(), false);
                }).bounds(side + 10, listTop() + 56, 152, 20).build());
            }
        }
        addRenderableWidget(Button.builder(Component.translatable(inWorld() ? "gui.done" : "lobby.nightmarestorm.title_screen"), b -> onClose())
                .bounds(width / 2 - 40, height - 28, 80, 20).build());
    }

    private Component visLabel() { return Component.translatable(hostPublic ? "lobby.nightmarestorm.vis.public" : "lobby.nightmarestorm.vis.private"); }
    private Component inviteLabel() { return Component.translatable(hostInviteOnly ? "lobby.nightmarestorm.invite_only.on" : "lobby.nightmarestorm.invite_only.off"); }
    private Component maxLabel() { return Component.translatable("lobby.nightmarestorm.max", hostMax); }

    // ------------------------------------------------------------------ actions

    private void refresh() {
        loading = true;
        lastRefresh = ticks;
        LobbySession.browse(list -> { loading = false; lobbies = list; if (status != null && statusColor != ASH) status = null; }, failure());
    }

    private void joinCode(String code) {
        if (code.trim().length() != 6) { say(Component.translatable("lobby.nightmarestorm.code_length").getString(), true); return; }
        say(Component.translatable("lobby.nightmarestorm.joining").getString(), false);
        LobbySession.join(code, this, failure());
    }

    private void hostThen(Runnable after) {
        say(Component.translatable("lobby.nightmarestorm.registering").getString(), false);
        LobbySession.host(hostName, hostPublic, hostInviteOnly, hostMax, after, failure());
    }

    private void hostNow() { hostThen(() -> switchTo(Mode.LOBBY)); }

    private void openWorld(LevelSummary w) {
        hostThen(() -> minecraft.createWorldOpenFlows().openWorld(w.getLevelId(), () -> {
            LobbySession.leave(() -> {});
            minecraft.setScreen(this);
            say(Component.translatable("lobby.nightmarestorm.world_failed").getString(), true);
        }));
    }

    private void loadWorlds() {
        loading = true;
        try {
            var source = minecraft.getLevelSource();
            source.loadLevelSummaries(source.findLevelCandidates()).whenComplete((list, err) -> minecraft.execute(() -> {
                loading = false;
                if (err != null) { say(Component.translatable("lobby.nightmarestorm.world_failed").getString(), true); return; }
                worlds = list.stream().filter(w -> !w.isLocked() && !w.requiresManualConversion()).sorted().toList();
            }));
        } catch (Exception e) {
            loading = false;
            say(Component.translatable("lobby.nightmarestorm.world_failed").getString(), true);
        }
    }

    private void settings(JsonObject body) { LobbySession.settings(body, failure()); }

    private void leave() {
        LobbySession.leave(() -> {});
        switchTo(Mode.BROWSE);
    }

    @Override
    public void tick() {
        ticks++;
        String n = LobbySession.takeNotice();
        if (n != null) { say(n, true); if (mode == Mode.LOBBY) switchTo(Mode.BROWSE); }
        if (mode == Mode.LOBBY && LobbySession.current() == null) switchTo(Mode.BROWSE);
        if (mode != Mode.LOBBY && LobbySession.current() != null && LobbySession.hosting() && inWorld()) switchTo(Mode.LOBBY);
        if (mode == Mode.BROWSE && ticks - lastRefresh > 200) refresh();
        // The roster can change under us (roles, settings): rebuild the buttons that depend on it.
        if (mode == Mode.LOBBY && ticks % 20 == 0) rebuildWidgetsKeepingText();
    }

    private void rebuildWidgetsKeepingText() {
        String invite = inviteBox != null ? inviteBox.getValue() : "";
        boolean focused = inviteBox != null && inviteBox.isFocused();
        rebuildWidgets();
        if (inviteBox != null) { inviteBox.setValue(invite); if (focused) setFocused(inviteBox); }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (super.mouseClicked(mx, my, button)) return true;
        int l = panelLeft();
        switch (mode) {
            case BROWSE -> {
                int i = rowAt(mx, my, l, l + 240);
                if (i >= 0 && i < lobbies.size()) { joinCode(lobbies.get(i).code()); return true; }
                // invitations: accept / dismiss
                List<LobbySession.Invite> inv = LobbySession.invites();
                int split = l + 250, iy = listTop() + 104;
                for (int k = 0; k < Math.min(4, inv.size()); k++, iy += 30) {
                    if (my >= iy + 12 && my < iy + 24) {
                        if (mx >= split + 12 && mx < split + 70) { joinCode(inv.get(k).code()); LobbySession.dismissInvite(inv.get(k)); return true; }
                        if (mx >= split + 80 && mx < split + 150) { LobbySession.dismissInvite(inv.get(k)); return true; }
                    }
                }
            }
            case PICK_WORLD -> {
                int i = rowAt(mx, my, l, panelRight());
                if (i >= 0 && i < worlds.size()) { openWorld(worlds.get(i)); return true; }
            }
            case LOBBY -> {
                LobbyInfo lob = LobbySession.current();
                LobbyInfo.Member me = LobbySession.me();
                if (lob == null || me == null || !(me.host() || me.cohost())) break;
                int i = rowAt(mx, my, l, l + 240);
                if (i < 0 || i >= lob.members().size()) break;
                LobbyInfo.Member m = lob.members().get(i);
                if (m.host() || m.name().equals(me.name())) break;
                int ry = listTop() + i * ROW - scroll;
                if (my >= ry + 4 && my < ry + 18) {
                    if (mx >= l + 196 && mx < l + 238 && (me.host() || !m.cohost())) { LobbySession.kick(m.name(), failure()); return true; }
                    if (me.host() && mx >= l + 140 && mx < l + 192) {
                        LobbySession.setRole(m.name(), m.cohost() ? "MEMBER" : "COHOST", failure());
                        return true;
                    }
                }
            }
            default -> {}
        }
        return false;
    }

    private int rowAt(double mx, double my, int x0, int x1) {
        if (mx < x0 || mx >= x1 || my < listTop() || my >= listBottom()) return -1;
        return (int) ((my - listTop() + scroll) / ROW);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double dx, double dy) {
        int rows = switch (mode) { case BROWSE -> lobbies.size(); case PICK_WORLD -> worlds.size(); case LOBBY -> LobbySession.current() == null ? 0 : LobbySession.current().members().size(); default -> 0; };
        int max = Math.max(0, rows * ROW - (listBottom() - listTop()));
        scroll = Mth.clamp(scroll - (int) (dy * ROW), 0, max);
        return true;
    }

    @Override
    public void onClose() { minecraft.setScreen(parent); }

    // ------------------------------------------------------------------ drawing

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (inWorld()) { g.fill(0, 0, width, height, 0xD0080606); }
        else g.fill(0, 0, width, height, 0xFF0A0807);
        float t = (Util.getMillis() - opened) / 1000f;
        boolean calm = ClientConfig.REDUCE_FLASHING.get();
        // a healed scar where the title screen tore
        for (int y = 0; y < height; y += 6) {
            int x = (int) (width * 0.5f + Mth.sin(y * 0.09f) * 9 + Mth.sin(y * 0.31f) * 3);
            g.fill(x - 1, y, x + 1, y + 6, 0x40000000 | RED);
        }
        // breathing vignette
        int breathe = (int) (60 + 20 * Mth.sin(t * 1.3f));
        g.fillGradient(0, 0, width, 50, breathe << 24, 0);
        g.fillGradient(0, height - 50, width, height, 0, breathe << 24);
        // drifting static
        int specks = calm ? 30 : 120;
        for (int i = 0; i < specks; i++) {
            int x = rng.nextInt(width), y = rng.nextInt(height), v = 40 + rng.nextInt(60);
            g.fill(x, y, x + 1, y + 1, 0x60000000 | (v << 16) | (v << 8) | v);
        }
        if (!calm && rng.nextFloat() < 0.01f) {
            int y = rng.nextInt(height);
            g.fill(0, y, width, y + 1 + rng.nextInt(3), 0x18FFFFFF);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        float t = (Util.getMillis() - opened) / 1000f;
        int l = panelLeft(), r = panelRight();
        // heading with a faint red ghost
        g.pose().pushPose();
        g.pose().translate(width / 2f, 18, 0);
        g.pose().scale(2f, 2f, 1);
        int jit = rng.nextFloat() < 0.03f && !ClientConfig.REDUCE_FLASHING.get() ? rng.nextInt(3) - 1 : 0;
        g.drawCenteredString(font, title, jit + 1, 0, 0x60000000 | RED);
        g.drawCenteredString(font, title, jit, 0, 0xFF000000 | BONE);
        g.pose().popPose();
        g.drawCenteredString(font, Component.translatable("lobby.nightmarestorm.subtitle." + mode.name().toLowerCase()), width / 2, 42, 0xFF000000 | ASH);

        switch (mode) {
            case BROWSE -> renderBrowse(g, mouseX, mouseY, l, r);
            case HOST -> renderHost(g, l);
            case PICK_WORLD -> renderWorlds(g, mouseX, mouseY, l, r);
            case LOBBY -> renderLobby(g, mouseX, mouseY, l, r, t);
        }
        if (loading) {
            String dots = Component.translatable("lobby.nightmarestorm.loading").getString() + ".".repeat((int) (t * 3) % 4);
            g.drawString(font, dots, r - font.width(dots), listTop() - 11, 0xFF000000 | DIM);
        }
        if (status != null) {
            float age = (Util.getMillis() - statusAt) / 1000f;
            int a = (int) (Mth.clamp(6 - age, 0, 1) * 255);
            if (a > 8) g.drawCenteredString(font, status, width / 2, listBottom() + 14, (a << 24) | statusColor);
        }
        g.drawString(font, Component.translatable("lobby.nightmarestorm.service", LobbyApi.base()), 4, height - 10, 0xFF000000 | 0x3A3632);
    }

    private void frame(GuiGraphics g, int x0, int y0, int x1, int y1) {
        g.fill(x0, y0, x1, y1, 0x90000000);
        g.renderOutline(x0, y0, x1 - x0, y1 - y0, 0xFF000000 | 0x2A2420);
    }

    private void renderBrowse(GuiGraphics g, int mx, int my, int l, int r) {
        frame(g, l, listTop(), l + 240, listBottom());
        g.drawString(font, Component.translatable("lobby.nightmarestorm.public_lobbies"), l, listTop() - 11, 0xFF000000 | ASH);
        g.enableScissor(l, listTop(), l + 240, listBottom());
        if (lobbies.isEmpty() && !loading)
            g.drawCenteredString(font, Component.translatable("lobby.nightmarestorm.no_lobbies"), l + 120, listTop() + 20, 0xFF000000 | DIM);
        for (int i = 0; i < lobbies.size(); i++) {
            LobbyInfo lob = lobbies.get(i);
            int y = listTop() + i * ROW - scroll;
            if (y + ROW < listTop() || y > listBottom()) continue;
            boolean hover = mx >= l && mx < l + 240 && my >= y && my < y + ROW && my >= listTop() && my < listBottom();
            if (hover) g.fill(l + 1, y, l + 239, y + ROW, 0x30000000 | RED);
            boolean lost = lob.state().equals("HOST_LOST");
            g.drawString(font, font.plainSubstrByWidth(lob.name(), 150), l + 6, y + 3, 0xFF000000 | (lost ? DIM : BONE));
            g.drawString(font, Component.translatable("lobby.nightmarestorm.row", lob.host(), chapterName(lob.chapter())), l + 6, y + 12, 0xFF000000 | DIM);
            String count = lob.players() + "/" + lob.maxPlayers();
            g.drawString(font, count, l + 234 - font.width(count), y + 3, 0xFF000000 | (lob.players() >= lob.maxPlayers() ? 0xC04040 : ASH));
            if (lost) g.drawString(font, Component.translatable("lobby.nightmarestorm.host_lost_short"), l + 234 - 60, y + 12, 0xFF000000 | 0xC04040);
            else if (lob.locked() || lob.inviteOnly()) g.drawString(font, lob.locked() ? "⛓" : "✉", l + 226, y + 12, 0xFF000000 | ASH);
        }
        g.disableScissor();

        int split = l + 250;
        frame(g, split, listTop(), r, listBottom());
        g.drawString(font, Component.translatable("lobby.nightmarestorm.join_code"), split + 12, listTop() + 4, 0xFF000000 | ASH);
        g.drawString(font, Component.translatable("lobby.nightmarestorm.or_host"), split + 12, listTop() + 44, 0xFF000000 | ASH);
        g.drawString(font, Component.translatable("lobby.nightmarestorm.invitations"), split + 12, listTop() + 92, 0xFF000000 | ASH);
        List<LobbySession.Invite> inv = LobbySession.invites();
        int iy = listTop() + 104;
        if (inv.isEmpty()) g.drawString(font, Component.translatable("lobby.nightmarestorm.no_invites"), split + 12, iy, 0xFF000000 | DIM);
        for (int k = 0; k < Math.min(4, inv.size()); k++, iy += 30) {
            var i = inv.get(k);
            g.drawString(font, font.plainSubstrByWidth(Component.translatable("lobby.nightmarestorm.invite_from", i.from()).getString(), 136), split + 12, iy, 0xFF000000 | BONE);
            link(g, mx, my, split + 12, iy + 12, Component.translatable("lobby.nightmarestorm.accept"));
            link(g, mx, my, split + 80, iy + 12, Component.translatable("lobby.nightmarestorm.dismiss"));
        }
    }

    private void link(GuiGraphics g, int mx, int my, int x, int y, Component text) {
        int w = font.width(text);
        boolean hover = mx >= x && mx < x + Math.max(58, w) && my >= y && my < y + 12;
        g.drawString(font, text, x, y + 2, 0xFF000000 | (hover ? 0xE05050 : RED));
        if (hover) g.fill(x, y + 11, x + w, y + 12, 0xFF000000 | 0xE05050);
    }

    private void renderHost(GuiGraphics g, int l) {
        int y = listTop() + 10;
        frame(g, l, listTop(), panelRight(), listTop() + 150);
        g.drawString(font, Component.translatable("lobby.nightmarestorm.lobby_name"), l + 10, y + 5, 0xFF000000 | ASH);
        g.drawString(font, Component.translatable("lobby.nightmarestorm.visibility"), l + 10, y + 32, 0xFF000000 | ASH);
        g.drawString(font, Component.translatable("lobby.nightmarestorm.entry"), l + 10, y + 56, 0xFF000000 | ASH);
        g.drawString(font, Component.translatable("lobby.nightmarestorm.size"), l + 10, y + 80, 0xFF000000 | ASH);
        if (inWorld() && !inSingleplayer())
            g.drawCenteredString(font, Component.translatable("lobby.nightmarestorm.host_need_sp"), width / 2, y + 116, 0xFF000000 | 0xC04040);
        int ny = listTop() + 160;
        for (String line : Component.translatable("lobby.nightmarestorm.host_note").getString().split("\n"))
            { g.drawCenteredString(font, line, width / 2, ny, 0xFF000000 | DIM); ny += 10; }
    }

    private void renderWorlds(GuiGraphics g, int mx, int my, int l, int r) {
        frame(g, l, listTop(), r, listBottom());
        g.enableScissor(l, listTop(), r, listBottom());
        if (worlds.isEmpty() && !loading) g.drawCenteredString(font, Component.translatable("lobby.nightmarestorm.no_worlds"), width / 2, listTop() + 20, 0xFF000000 | DIM);
        for (int i = 0; i < worlds.size(); i++) {
            LevelSummary w = worlds.get(i);
            int y = listTop() + i * ROW - scroll;
            if (y + ROW < listTop() || y > listBottom()) continue;
            boolean hover = mx >= l && mx < r && my >= y && my < y + ROW && my >= listTop() && my < listBottom();
            if (hover) g.fill(l + 1, y, r - 1, y + ROW, 0x30000000 | RED);
            g.drawString(font, w.getLevelName(), l + 6, y + 3, 0xFF000000 | BONE);
            g.drawString(font, w.getLevelId(), l + 6, y + 12, 0xFF000000 | DIM);
        }
        g.disableScissor();
    }

    private void renderLobby(GuiGraphics g, int mx, int my, int l, int r, float t) {
        LobbyInfo lob = LobbySession.current();
        if (lob == null) return;
        LobbyInfo.Member me = LobbySession.me();
        boolean staff = me != null && (me.host() || me.cohost());
        frame(g, l, listTop(), l + 240, listBottom());
        g.drawString(font, Component.translatable("lobby.nightmarestorm.roster", lob.members().size(), lob.maxPlayers()), l, listTop() - 11, 0xFF000000 | ASH);
        g.enableScissor(l, listTop(), l + 240, listBottom());
        for (int i = 0; i < lob.members().size(); i++) {
            LobbyInfo.Member m = lob.members().get(i);
            int y = listTop() + i * ROW - scroll;
            int dot = switch (m.state()) { case "CONNECTED" -> 0x40B040; case "AWAY" -> 0xC08030; default -> 0x707070; };
            if (m.host()) dot = LobbySession.hostLinked() ? 0x40B040 : 0xC04040;
            float pulse = 0.6f + 0.4f * Mth.sin(t * 3 + i);
            g.fill(l + 6, y + 8, l + 11, y + 13, ((int) (pulse * 255) << 24) | dot);
            g.drawString(font, m.name(), l + 16, y + 3, 0xFF000000 | (m.name().equals(LobbySession.myName()) ? 0xF0E8D8 : BONE));
            g.drawString(font, Component.translatable("lobby.nightmarestorm.role." + m.role().toLowerCase())
                    .append(" · ").append(Component.translatable("lobby.nightmarestorm.state." + m.state().toLowerCase())), l + 16, y + 12, 0xFF000000 | DIM);
            if (staff && !m.host() && !m.name().equals(me.name())) {
                if (me.host()) link(g, mx, my, l + 140, y + 4, Component.translatable(m.cohost() ? "lobby.nightmarestorm.demote" : "lobby.nightmarestorm.promote"));
                if (me.host() || !m.cohost()) link(g, mx, my, l + 196, y + 4, Component.translatable("lobby.nightmarestorm.kick"));
            }
        }
        g.disableScissor();

        int side = l + 250;
        frame(g, side, listTop(), r, listBottom());
        g.drawString(font, Component.translatable("lobby.nightmarestorm.code"), side + 12, listTop() + 6, 0xFF000000 | ASH);
        g.pose().pushPose();
        g.pose().translate(side + 12, listTop() + 20, 0);
        g.pose().scale(2.5f, 2.5f, 1);
        g.drawString(font, lob.code(), 1, 1, 0x80000000 | RED, false);
        g.drawString(font, lob.code(), 0, 0, 0xFF000000 | BONE, false);
        g.pose().popPose();
        String state;
        int col;
        if (lob.state().equals("HOST_LOST")) { state = Component.translatable("lobby.nightmarestorm.host_lost").getString(); col = 0xC04040; }
        else if (LobbySession.hosting()) {
            boolean up = LobbySession.hostLinked();
            state = Component.translatable(up ? "lobby.nightmarestorm.relay_up" : "lobby.nightmarestorm.relay_wait").getString();
            col = up ? 0x60B060 : 0xC08030;
        } else { state = Component.translatable("lobby.nightmarestorm.chapter", chapterName(lob.chapter())).getString(); col = ASH; }
        g.drawString(font, font.plainSubstrByWidth(state, 156), side + 10, listTop() + 82, 0xFF000000 | col);
        if (staff) g.drawString(font, Component.translatable("lobby.nightmarestorm.invite_friend"), side + 12, listTop() + 100, 0xFF000000 | ASH);
        else g.drawString(font, Component.translatable("lobby.nightmarestorm.hosted_by", lob.host()), side + 12, listTop() + 100, 0xFF000000 | DIM);
    }

    private static String chapterName(String chapter) {
        if (chapter == null || chapter.isEmpty()) return "—";
        String key = "chapter.nightmarestorm." + chapter.toLowerCase();
        String s = Component.translatable(key).getString();
        return s.equals(key) ? chapter.replace('_', ' ').toLowerCase() : s;
    }

    @Override public boolean isPauseScreen() { return true; }
}
