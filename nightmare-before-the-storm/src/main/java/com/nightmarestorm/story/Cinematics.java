package com.nightmarestorm.story;

import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.network.CinematicPayload;
import com.nightmarestorm.network.ModNetwork;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

import static com.nightmarestorm.network.ScreenFxPayload.*;

/**
 * Every cinematic in the campaign. Scripts are shared code: the server sends an id plus an anchor,
 * and each client plays its own copy (so every player in multiplayer sees the scene from the same
 * framing without any per-tick traffic).
 */
public final class Cinematics {
    private static final Map<String, CinematicScript> SCRIPTS = new HashMap<>();

    public static CinematicScript get(String id) { return SCRIPTS.get(id); }

    private static CinematicScript def(String id) {
        CinematicScript s = new CinematicScript(id);
        SCRIPTS.put(id, s);
        return s;
    }

    private static String c(String script, int n) { return "cine.nightmarestorm." + script + "." + n; }

    /** Plays a script for one player. The player is protected and held still for its duration. */
    public static void play(ServerPlayer player, String id, Vec3 anchor, float yaw) {
        CinematicScript s = SCRIPTS.get(id);
        if (s == null) return;
        ModAttachments.of(player).cinematicTicks = s.duration + 5;
        ModNetwork.send(player, new CinematicPayload(id, anchor.x, anchor.y, anchor.z, yaw));
    }

    public static int duration(String id) {
        CinematicScript s = SCRIPTS.get(id);
        return s == null ? 0 : s.duration;
    }

    static {
        // ------------------------------------------------------------ PROLOGUE: arriving at Ashgrave
        // Anchor: the manor's front door, facing into the house.
        def("intro")
                .light(0, "storm", 0.85f, 0)
                .key(0, 30, 34, -90, 0, 18, 10, 60, 0)
                .key(160, 18, 22, -55, 0, 14, 8, 62, -2)
                .key(320, -10, 10, -28, 0, 9, 4, 66, 1)
                .key(460, -3, 3.2, -12, 0, 3.5, 2, 70, 0)
                .key(600, 0, 2.2, -5, 0, 2.4, 4, 72, 0)
                .title(30, "title.nightmarestorm.main", 140)
                .sound(0, "ambient.storm", 0.7f, 0.9f)
                .fx(120, LIGHTNING, 0.6f, 6)
                .sound(124, "ambient.thunder", 1f, 0.8f)
                .say(200, "mara", c("intro", 0), 80)
                .say(285, "theo", c("intro", 1), 70)
                .say(360, "iris", c("intro", 2), 80)
                .fx(430, LIGHTNING, 0.4f, 4)
                .sound(432, "ambient.thunder", 0.9f, 1f)
                .say(445, "mara", c("intro", 3), 70)
                .sound(540, "event.door_creak", 1f, 0.8f)
                .say(530, "theo", c("intro", 4), 60)
                .fades(40, 30);

        // ------------------------------------------------------------ the rift opens
        // Anchor: portal centre, facing into the chamber.
        def("rift_open")
                .light(0, "blood", 0.85f, 0)
                .key(0, 2, 2.5, 7, 0, 1, 0, 70, 0)
                .key(80, -1.5, 1.8, 5, 0, 1.2, 0, 66, -2)
                .key(170, 0, 1.4, 3.2, 0, 1.4, 0, 58, 0)
                .key(260, 0, 1.5, 1.2, 0, 1.6, -2, 40, 4)
                .key(300, 0, 1.5, 0.2, 0, 1.6, -4, 30, 8)
                .sound(0, "block.portal.open", 1.2f, 0.7f)
                .fx(10, SHAKE, 0.5f, 60)
                .say(30, "iris", c("rift_open", 0), 60)
                .say(95, "theo", c("rift_open", 1), 60)
                .fx(150, DISTORT, 0.7f, 100)
                .say(165, "entity", c("rift_open", 2), 70)
                .say(240, "mara", c("rift_open", 3), 50)
                .fx(270, FLASH_WHITE, 1f, 25)
                .fades(10, 25);

        // ------------------------------------------------------------ the Otherworld
        def("arrival")
                .light(0, "cold", 0.85f, 0)
                .key(0, 0, 1.6, 0.1, 0, 1.6, 6, 30, 6)
                .key(60, 0, 2.5, -2, 0, 2, 8, 60, 2)
                .key(150, 6, 9, -10, 0, 4, 20, 70, 0)
                .key(240, 10, 18, -24, 0, 6, 60, 72, 0)
                .sound(0, "ambient.wind", 1f, 0.7f)
                .fx(0, DISTORT, 0.6f, 60)
                .say(40, "mara", c("arrival", 0), 70)
                .say(115, "iris", c("arrival", 1), 70)
                .say(190, "theo", c("arrival", 2), 60)
                .title(150, "title.nightmarestorm.forest", 80)
                .fades(30, 20);

        // ------------------------------------------------------------ THE WIDOW
        // Anchor: arena centre beneath the Mirror Manor, facing the throne.
        def("widow_intro")
                .light(0, "dark", 0.85f, 0)
                .key(0, 0, 3, -12, 0, 2, 8, 70, 0)
                .key(90, 3, 2, -4, 0, 3, 10, 64, -1)
                .key(170, 1, 2.2, 6, 0, 3.5, 14, 50, 0)
                .key(250, -4, 2.5, 2, 2, 1.6, -2, 60, 2)
                .key(320, 0, 6, -10, 0, 2, 6, 72, 0)
                .sound(0, "ambient.music_box", 0.8f, 0.8f)
                .say(20, "theo", c("widow_intro", 0), 60)
                .say(90, "widow", c("widow_intro", 1), 80)
                .sound(170, "entity.widow.laugh", 1.2f, 0.8f)
                .fx(175, DISTORT, 0.6f, 50)
                .say(185, "theo", c("widow_intro", 2), 50)
                .fx(240, FLASH_RED, 0.6f, 15)
                .sound(240, "entity.widow.scream", 1.5f, 1f)
                .say(255, "mara", c("widow_intro", 3), 60)
                .title(270, "title.nightmarestorm.widow", 50)
                .fades(15, 10);

        def("widow_death")
                .light(0, "dawn", 0.85f, 0)
                .key(0, 0, 2, -8, 0, 2, 2, 60, 0)
                .key(120, 2, 1.6, -4, 0, 1.4, 1, 54, -2)
                .key(240, 0, 4, -10, 0, 1, 2, 70, 0)
                .sound(0, "entity.boss.death", 1.2f, 1.1f)
                .fx(0, FLASH_WHITE, 0.6f, 20)
                .say(30, "widow", c("widow_death", 0), 80)
                .say(120, "mara", c("widow_death", 1), 60)
                .say(185, "iris", c("widow_death", 2), 50)
                .fades(5, 20);

        // ------------------------------------------------------------ THE HOLLOW KING
        // Anchor: the throne, facing down the nave.
        def("king_intro")
                .light(0, "candle", 0.85f, 0)
                .key(0, 0, 4, 60, 0, 6, 0, 64, 0)
                .key(110, 0, 5, 30, 0, 5, 0, 66, 0)
                .key(200, 3, 3, 7, 0, 3.5, 0, 56, -1)
                .key(320, -5, 2.5, 10, 0, 3, 0, 70, 1)
                .sound(0, "ambient.choir", 1f, 0.8f)
                .say(30, "iris", c("king_intro", 0), 70)
                .sound(110, "entity.king.bell", 1.4f, 0.7f)
                .fx(110, SHAKE, 0.4f, 30)
                .say(140, "hollow_king", c("king_intro", 1), 90)
                .say(235, "iris", c("king_intro", 2), 50)
                .sound(280, "entity.king.roar", 1.4f, 0.9f)
                .title(270, "title.nightmarestorm.hollow_king", 50)
                .fades(15, 10);

        // Anchor: nave centre, facing the rose window.
        def("iris_window")
                .light(0, "candle", 0.85f, 0)
                .key(0, 0, 2, -4, 0, 4, 20, 66, 0)
                .key(120, -3, 4, 10, 0, 12, 40, 60, 0)
                .key(240, 0, 10, 26, 0, 19, 43, 50, 0)
                .key(360, 0, 6, 16, 0, 19, 43, 62, 0)
                .sound(0, "ambient.choir", 1f, 1f)
                .say(20, "iris", c("iris_window", 0), 70)
                .say(100, "mara", c("iris_window", 1), 50)
                .say(160, "iris", c("iris_window", 2), 80)
                .fx(250, FLASH_WHITE, 0.5f, 30)
                .sound(250, "item.relic.pulse", 1.2f, 0.7f)
                .say(290, "iris", c("iris_window", 3), 60)
                .fades(10, 30);

        // ------------------------------------------------------------ THE STORMBRINGER
        // Anchor: the eye centre, facing the gate.
        def("storm_intro")
                .light(0, "storm", 0.85f, 0)
                .key(0, 0, 3, -30, 0, 10, 0, 70, 0)
                .key(100, 10, 6, -18, 0, 12, 0, 66, -3)
                .key(220, 0, 16, -12, 0, 14, 0, 74, 0)
                .key(320, 0, 4, -24, 0, 9, 0, 70, 0)
                .sound(0, "ambient.storm", 1.2f, 0.7f)
                .say(20, "mara", c("storm_intro", 0), 70)
                .fx(100, LIGHTNING, 1f, 8)
                .sound(100, "entity.storm.roar", 1.5f, 0.7f)
                .say(120, "stormbringer", c("storm_intro", 1), 90)
                .fx(200, CHROMATIC, 0.6f, 60)
                .say(220, "stormbringer", c("storm_intro", 2), 60)
                .say(280, "mara", c("storm_intro", 3), 40)
                .title(270, "title.nightmarestorm.stormbringer", 50)
                .fades(15, 10);

        def("mara_sacrifice")
                .light(0, "blood", 0.85f, 0)
                .key(0, 0, 3, -14, 0, 4, 0, 66, 0)
                .key(80, 3, 2, -6, 0, 3, 0, 58, -2)
                .key(170, -2, 3, -3, 0, 6, 0, 52, 2)
                .key(280, 0, 8, -18, 0, 6, 0, 74, 0)
                .say(10, "mara", c("mara_sacrifice", 0), 70)
                .say(85, "mara", c("mara_sacrifice", 1), 80)
                .fx(165, SILENCE, 1f, 60)
                .say(175, "mara", c("mara_sacrifice", 2), 60)
                .fx(240, FLASH_WHITE, 1f, 40)
                .sound(240, "entity.storm.crack", 1.5f, 0.6f)
                .fades(5, 30);

        def("ending")
                .light(0, "dawn", 0.85f, 0)
                .key(0, 0, 4, -20, 0, 6, 0, 70, 0)
                .key(150, 0, 20, -40, 0, 10, 0, 72, 0)
                .key(300, 0, 60, -80, 0, 20, 0, 75, 0)
                .sound(0, "music.ending", 1f, 1f)
                .say(40, "stormbringer", c("ending", 0), 70)
                .fx(120, FLASH_WHITE, 0.5f, 20)
                .say(150, "narrator", c("ending", 1), 80)
                .fades(5, 60);

        // Anchor: the real manor's front door at dawn, facing out across the grounds.
        // Anchor: the front door, facing out over the lawn (local +z is away from the house).
        // Waking in the grass under a clear sky; turning back to the house and its painting;
        // rising to find the small storm on the horizon.
        // ------------------------------------------------------------ the chase ends at the cathedral doors
        // Anchor: the cathedral entrance, facing OUT the way the party ran; the pack is staged 8-10 blocks out.
        def("sanctuary")
                .light(0, "storm", 0.9f, 0)
                .key(0, 1.6, 1.7, -2.6, 0, 1.6, 9, 66, 0)
                .key(60, 0.5, 1.8, -1.2, 0, 1.7, 9, 56, -1)
                .key(115, 0, 4.2, -6.5, 0, 1.4, 8, 66, 0)
                .key(150, 0, 5.0, -8.0, 0, 1.2, 8, 70, 0)
                .sound(0, "entity.hollow.groan", 1f, 0.55f)
                .say(18, "iris", c("sanctuary", 0), 60)
                .fx(44, LIGHTNING, 0.7f, 5)
                .sound(46, "ambient.thunder", 1f, 0.8f)
                .say(82, "mara", c("sanctuary", 1), 64)
                .sound(120, "entity.hollow.groan", 0.7f, 0.5f)
                .fades(4, 25);

        def("epilogue")
                .light(0, "dawn", 0.85f, 0)
                .key(0, 0.5, 0.4, 9, 0.8, 9, 14, 72, -4)
                .key(110, 0.2, 0.9, 10, 0, 7, 16, 70, 0)
                .key(140, -2.5, 2.2, 15, 0, 5, -2, 62, 0)
                .key(240, -1, 3.5, 19, 0, 6, -2, 58, 1)
                .key(280, 1.5, 6, 20, 0, 9, 60, 70, 0)
                .key(400, 0, 16, 26, 0, 13, 140, 74, 0)
                .say(30, "narrator", c("epilogue", 0), 90)
                .say(140, "narrator", c("epilogue", 1), 90)
                .say(260, "narrator", c("epilogue", 2), 100)
                .title(330, "title.nightmarestorm.end", 70)
                .fades(60, 40);

        // ------------------------------------------------------------ sealed memories (anchored on the player)
        def("memory_first_guests")
                .light(0, "candle", 0.85f, 0)
                .key(0, 0, 1.6, 0, 0, 1.6, 6, 70, 0)
                .key(80, 3, 2.5, -2, 0, 1.6, 3, 64, 4)
                .key(160, 0, 4, -5, 0, 1.6, 3, 60, -4)
                .key(240, -3, 2.5, -2, 0, 1.6, 3, 70, 0)
                .fx(0, DISTORT, 0.4f, 240)
                .sound(0, "ambient.music_box", 1f, 1f)
                .say(20, "edmund", c("memory_first_guests", 0), 70)
                .say(95, "eleanor", c("memory_first_guests", 1), 70)
                .say(170, "edmund", c("memory_first_guests", 2), 60)
                .fades(30, 30);

        def("memory_iris_dream")
                .light(0, "cold", 0.85f, 0)
                .key(0, 0, 1.6, 0, 0, 1.6, 6, 70, 0)
                .key(120, 0, 6, -4, 0, 1.6, 4, 50, 10)
                .key(240, 0, 1.6, -1, 0, 1.6, 6, 80, 0)
                .fx(0, CHROMATIC, 0.5f, 240)
                .sound(0, "ambient.choir", 0.8f, 1.2f)
                .say(20, "iris", c("memory_iris_dream", 0), 80)
                .say(110, "iris", c("memory_iris_dream", 1), 80)
                .say(195, "entity", c("memory_iris_dream", 2), 40)
                .fades(30, 30);
    }

    private Cinematics() {}
}
