package com.nightmarestorm.core;

import com.nightmarestorm.network.*;

/**
 * Indirection that lets common code (items, payload handlers) trigger client behaviour without
 * ever loading client classes on a dedicated server. The client installs its implementation
 * during client setup; the default does nothing.
 */
public final class ClientBridge {
    public interface Actions {
        default boolean shiftDown() { return false; }
        default void openDocument(String docId) {}
        default void playTape(String tapeId) {}
        default void onScreenFx(ScreenFxPayload p) {}
        default void onDialogue(DialoguePayload p) {}
        default void onCinematic(CinematicPayload p) {}
        default void onHorrorVisual(HorrorVisualPayload p) {}
        default void onPlayerSync(PlayerSyncPayload p) {}
        default void onBossInfo(BossInfoPayload p) {}
        default void onMimicCall(com.nightmarestorm.network.MimicCallPayload p) {}
        default void onChase(com.nightmarestorm.network.ChasePayload p) {}
        default void onVoice(com.nightmarestorm.network.VoicePayload p) {}
        default void onLives(LifePayload p) {}
    }

    private static Actions actions = new Actions() {};

    public static Actions get() { return actions; }
    public static void install(Actions impl) { actions = impl; }

    private ClientBridge() {}
}
