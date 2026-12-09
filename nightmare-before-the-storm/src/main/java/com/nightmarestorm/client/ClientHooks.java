package com.nightmarestorm.client;

import com.nightmarestorm.client.cine.CinematicPlayer;
import com.nightmarestorm.client.fx.HorrorVisuals;
import com.nightmarestorm.client.fx.ScreenEffects;
import com.nightmarestorm.client.gui.BossBars;
import com.nightmarestorm.client.gui.CreditsScreen;
import com.nightmarestorm.client.gui.Dialogue;
import com.nightmarestorm.client.gui.DocumentScreen;
import com.nightmarestorm.client.sound.TapePlayer;
import com.nightmarestorm.core.ClientBridge;
import com.nightmarestorm.network.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Client implementation of the bridge: routes server payloads to the client managers. */
public final class ClientHooks implements ClientBridge.Actions {
    @Override public boolean shiftDown() { return Screen.hasShiftDown(); }

    @Override
    public void openDocument(String id) {
        Minecraft.getInstance().setScreen("credits".equals(id) ? new CreditsScreen() : new DocumentScreen(id));
    }

    @Override public void playTape(String id) { TapePlayer.play(id); }
    @Override public void onScreenFx(ScreenFxPayload p) { ScreenEffects.add(p.effect(), p.intensity(), p.duration()); }
    @Override public void onDialogue(DialoguePayload p) { Dialogue.say(p.speaker(), p.key(), p.duration()); }
    @Override public void onCinematic(CinematicPayload p) { CinematicPlayer.start(p); }
    @Override public void onHorrorVisual(HorrorVisualPayload p) { HorrorVisuals.add(p); }
    @Override public void onPlayerSync(PlayerSyncPayload p) { ClientState.apply(p.data()); }
    @Override public void onBossInfo(BossInfoPayload p) { BossBars.update(p); }
    @Override public void onMimicCall(com.nightmarestorm.network.MimicCallPayload p) { MimicClient.onCall(p); }
    @Override public void onChase(com.nightmarestorm.network.ChasePayload p) { ChaseClient.onUpdate(p); }
    @Override public void onVoice(com.nightmarestorm.network.VoicePayload p) { com.nightmarestorm.client.voice.ProximityVoice.receive(p); }

    @Override
    public void onLives(LifePayload p) {
        ClientState.lives = p.lives();
        ClientState.canRestart = p.canRestart();
        switch (p.event()) {
            case LifePayload.LOST -> com.nightmarestorm.client.gui.Candles.lives(p.lives(), true);
            case LifePayload.GAME_OVER -> {
                boolean fresh = !ClientState.gameOver;
                ClientState.gameOver = true;
                com.nightmarestorm.client.gui.GameOverScreen.dismissed = false;
                com.nightmarestorm.client.gui.Candles.lives(0, fresh);
            }
            case LifePayload.RESTARTED -> {
                ClientState.gameOver = false;
                com.nightmarestorm.client.gui.Candles.lives(p.lives(), true);
            }
            default -> {
                ClientState.gameOver = false;
                com.nightmarestorm.client.gui.Candles.lives(p.lives(), false);
            }
        }
    }
}
