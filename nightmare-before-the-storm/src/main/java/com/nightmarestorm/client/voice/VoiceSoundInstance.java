package com.nightmarestorm.client.voice;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.config.ClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.AudioStream;
import net.minecraft.client.sounds.SoundBufferLibrary;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.CompletableFuture;

/**
 * A speaker's voice placed at their mouth. OpenAL pans it in 3D; distance falloff and wall muffling are
 * computed here each tick from the speaker's distance and {@link VoiceSpeaker#clarity} (the voice range is a client setting, so the falloff can't live in sounds.json).
 * Plays in the vanilla "Voice/Speech" volume category.
 */
final class VoiceSoundInstance extends AbstractTickableSoundInstance {
    static final SoundEvent EVENT = SoundEvent.createVariableRangeEvent(NightmareStorm.id("voice.proximity"));
    private final VoiceSpeaker speaker;

    VoiceSoundInstance(VoiceSpeaker speaker) {
        super(EVENT, SoundSource.VOICE, RandomSource.create());
        this.speaker = speaker;
        this.attenuation = Attenuation.NONE;
        this.relative = false;
        this.looping = false;
        this.volume = 0f;
        tick();
    }

    @Override public boolean canStartSilent() { return true; }

    @Override
    public CompletableFuture<AudioStream> getStream(SoundBufferLibrary buffers, Sound sound, boolean looping) {
        return CompletableFuture.completedFuture(speaker.stream());
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        Entity e = mc.level == null ? null : mc.level.getEntity(speaker.entityId);
        if (speaker.sound != this || speaker.streamDone) { stop(); return; }
        if (e == null || e.isRemoved() || speaker.ended || System.currentTimeMillis() - speaker.lastPacketMs > 2500) {
            speaker.ended = true;
            stop();
            return;
        }
        Vec3 mouth = e.getEyePosition();
        x = mouth.x; y = mouth.y; z = mouth.z;
        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
        double range = ClientConfig.VOICE_RANGE.get(), d = ear.distanceTo(mouth);
        float falloff = (float) Math.pow(Mth.clamp(1 - d / range, 0, 1), 1.4);
        double gain = ClientConfig.VOICE_VOLUME.get();
        speaker.boost = (float) Math.max(1, gain);
        volume = (float) (falloff * Math.min(1, gain) * (0.45f + 0.55f * speaker.clarity));
    }

}
