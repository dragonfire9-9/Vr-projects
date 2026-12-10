package com.nightmarestorm.gametest;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.block.OathBrazierBlock;
import com.nightmarestorm.block.StormSpireBlock;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModBlocks;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModItems;
import com.nightmarestorm.story.KeptItems;
import com.nightmarestorm.world.blueprint.BuildContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Automated checks for the mechanics the campaign depends on. Run with {@code ./gradlew runGameTestServer}.
 * Each test exercises the real block, item or event code inside a live server level.
 */
@GameTestHolder(NightmareStorm.MODID)
@PrefixGameTestTemplate(false)
public final class MechanicsTests {
    private static final String FLOOR = "floor";
    private static final BlockPos AT = new BlockPos(2, 1, 2);

    /** Using a lit Oath Brazier snuffs it (breaking the Hollow King's ward) and burns the user. */
    @GameTest(template = FLOOR)
    public static void oathBrazierSnuffsAndBurns(GameTestHelper h) {
        h.setBlock(AT, ModBlocks.OATH_BRAZIER.get().defaultBlockState().setValue(OathBrazierBlock.LIT, true));
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        float before = player.getHealth();
        h.useBlock(AT, player);
        h.assertTrue(!h.getBlockState(AT).getValue(OathBrazierBlock.LIT), "brazier still lit after use");
        h.assertTrue(player.getHealth() < before, "snuffing the brazier did not burn the player");
        h.succeed();
    }

    /** A storm spire charged by lightning stays charged for its window, then goes dark on its own. */
    @GameTest(template = FLOOR, timeoutTicks = 300)
    public static void stormSpireChargeExpires(GameTestHelper h) {
        h.setBlock(AT, ModBlocks.STORM_SPIRE.get().defaultBlockState());
        StormSpireBlock.charge(h.getLevel(), h.absolutePos(AT), true);
        h.assertTrue(h.getBlockState(AT).getValue(StormSpireBlock.CHARGED), "spire did not charge");
        h.runAfterDelay(200, () -> h.assertTrue(h.getBlockState(AT).getValue(StormSpireBlock.CHARGED), "spire discharged early"));
        h.succeedWhen(() -> h.assertTrue(!h.getBlockState(AT).getValue(StormSpireBlock.CHARGED), "spire never discharged"));
    }

    /** Bleeding halves healing. */
    @GameTest(template = FLOOR)
    public static void bleedingHalvesHealing(GameTestHelper h) {
        Pig pig = h.spawn(EntityType.PIG, AT);
        pig.setHealth(2f);
        pig.addEffect(new MobEffectInstance(ModEffects.BLEEDING, 200, 0, false, false));
        pig.heal(4f);
        h.assertTrue(Math.abs(pig.getHealth() - 4f) < 0.01f, "expected 4 health after a halved heal of 4, got " + pig.getHealth());
        h.succeed();
    }

    /** Nothing ordinary hurts a player while a cinematic holds the camera; afterwards they are mortal again. */
    @GameTest(template = FLOOR, timeoutTicks = 200)
    public static void cinematicProtectsPlayer(GameTestHelper h) {
        ServerPlayer sp = h.makeMockServerPlayerInLevel();
        sp.setGameMode(GameType.SURVIVAL);
        // Clear vanilla's spawn invulnerability so only the cinematic rule is under test. (It only counts
        // down while the player's connection ticks, which a mock player in a far test chunk can't rely on.)
        net.neoforged.fml.util.ObfuscationReflectionHelper.setPrivateValue(ServerPlayer.class, sp, 0, "spawnInvulnerableTime");
        h.runAfterDelay(5, () -> {
            float before = sp.getHealth();
            ModAttachments.of(sp).cinematicTicks = 100;
            sp.hurt(h.getLevel().damageSources().generic(), 6f);
            h.assertTrue(sp.getHealth() == before, "player took damage during a cinematic");
            ModAttachments.of(sp).cinematicTicks = 0;
            sp.invulnerableTime = 0;
            sp.hurt(h.getLevel().damageSources().generic(), 6f);
            h.assertTrue(sp.getHealth() < before, "player could not be hurt after the cinematic (hp " + sp.getHealth() + "/" + before
                    + ", mode " + sp.gameMode.getGameModeForPlayer() + ", difficulty " + h.getLevel().getDifficulty() + ", inv " + sp.invulnerableTime + ")");
            h.succeed();
        });
    }

    /** Each survival death during the campaign burns one shared life; the last one ends the game. */
    // Its own batch: a real GAME OVER turns every other player (other tests' mock players too) into a spectator.
    @GameTest(template = FLOOR, timeoutTicks = 100, batch = "lives")
    public static void deathsSpendSharedLives(GameTestHelper h) {
        var d = com.nightmarestorm.story.CampaignData.get(h.getLevel().getServer().overworld());
        var chapter = d.chapter;
        boolean built = d.manorBuilt;
        int lives = d.lives;
        boolean over = d.gameOver;
        try {
            d.chapter = com.nightmarestorm.story.Chapter.PROLOGUE;
            d.manorBuilt = true;
            d.lives = 2;
            d.gameOver = false;
            ServerPlayer creative = h.makeMockServerPlayerInLevel();
            creative.setGameMode(GameType.CREATIVE);
            creative.kill();
            h.assertTrue(d.lives == 2, "a creative death spent a life");
            ServerPlayer first = h.makeMockServerPlayerInLevel();
            first.setGameMode(GameType.SURVIVAL);
            first.kill();
            h.assertTrue(d.lives == 1 && !d.gameOver, "first death should leave one life, had " + d.lives);
            ServerPlayer second = h.makeMockServerPlayerInLevel();
            second.setGameMode(GameType.SURVIVAL);
            second.kill();
            h.assertTrue(d.lives == 0 && d.gameOver, "last death should end the game");
            d.chapter = com.nightmarestorm.story.Chapter.COMPLETE;
            d.lives = 3;
            d.gameOver = false;
            ServerPlayer after = h.makeMockServerPlayerInLevel();
            after.setGameMode(GameType.SURVIVAL);
            after.kill();
            h.assertTrue(d.lives == 3, "a death after the campaign ended spent a life");
        } finally {
            d.chapter = chapter;
            d.manorBuilt = built;
            d.lives = lives;
            d.gameOver = over;
        }
        h.succeed();
    }

    /**
     * A Mimic dissolves on schedule, counted from when it appeared: handing it a new victim halfway through
     * does not buy it more time. (Its victims stand still facing away, so nothing else ends it early.)
     */
    @GameTest(template = FLOOR, timeoutTicks = 800, batch = "mimic")
    public static void mimicLeavesOnSchedule(GameTestHelper h) {
        ServerPlayer first = h.makeMockServerPlayerInLevel();
        ServerPlayer second = h.makeMockServerPlayerInLevel();
        net.minecraft.world.phys.Vec3 at = h.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 1, 2.5));
        first.teleportTo(h.getLevel(), at.x, at.y, at.z + 12, 0, 0);
        second.teleportTo(h.getLevel(), at.x + 1, at.y, at.z + 12, 0, 0);
        var m = com.nightmarestorm.core.ModEntities.MIMIC.get().create(h.getLevel());
        h.assertTrue(m != null, "no mimic");
        m.moveTo(at.x, at.y, at.z, 0, 0);
        m.setVictim(first.getUUID());
        m.setDisguise(com.nightmarestorm.story.Friend.MARA);
        m.setPersonality(com.nightmarestorm.entity.creature.Mimic.Personality.SHY);
        m.setInvulnerable(true);   // the test arena is cramped; only the clock is under test
        h.getLevel().addFreshEntity(m);
        int life = m.lifetimeTicks();
        long[] born = new long[1];
        h.runAtTickTime(5, () -> born[0] = m.bornAt());
        h.runAtTickTime(life / 2, () -> {
            h.assertTrue(m.setVictim(second.getUUID()), "could not hand the mimic a new victim");
            h.assertTrue(m.bornAt() == born[0], "changing the victim reset the clock");
        });
        h.runAtTickTime(life - 30, () -> h.assertTrue(!m.isRemoved() && m.stage() != com.nightmarestorm.entity.creature.Mimic.Stage.DESPAWN,
                "mimic left early, in " + m.stage() + " (" + m.getRemovalReason() + ")"));
        h.runAtTickTime(life + com.nightmarestorm.entity.creature.Mimic.DESPAWN_TICKS + 15, () -> {
            h.assertTrue(m.isRemoved(), "mimic outlived its time, still " + m.stage());
            h.succeed();
        });
    }

    /** A Mimic never wears the person it is after, and once dressed it cannot change who it is. */
    @GameTest(template = FLOOR)
    public static void mimicNeverWearsItsVictim(GameTestHelper h) {
        ServerPlayer a = h.makeMockServerPlayerInLevel(), b = h.makeMockServerPlayerInLevel(), c = h.makeMockServerPlayerInLevel();
        var m = com.nightmarestorm.core.ModEntities.MIMIC.get().create(h.getLevel());
        m.setVictim(a.getUUID());
        h.assertTrue(!m.setDisguise(a.getUUID()), "wore its own victim");
        h.assertTrue(m.setDisguise(b.getUUID()), "could not wear a teammate");
        h.assertTrue(!m.setDisguise(c.getUUID()), "changed disguise after choosing one");
        h.assertTrue(!m.setDisguise(com.nightmarestorm.story.Friend.IRIS), "changed disguise to a friend after choosing one");
        h.assertTrue(!m.setVictim(b.getUUID()), "made the worn player its victim");
        for (int i = 0; i < 64; i++) {
            var pick = com.nightmarestorm.events.MimicDirector.chooseTeammate(a, h.getLevel().getRandom());
            h.assertTrue(pick.isPresent() && pick.get() != a, "picked the victim as the disguise");
        }
        m.discard();
        h.succeed();
    }

    /**
     * Voice reaches only players in the same level within range, never echoes to the speaker, and a client
     * flooding blocks faster than real time is throttled. The codec survives a round trip.
     */
    @GameTest(template = FLOOR)
    public static void voiceStaysInEarshot(GameTestHelper h) {
        ServerPlayer talker = h.makeMockServerPlayerInLevel(), near = h.makeMockServerPlayerInLevel(), far = h.makeMockServerPlayerInLevel();
        var lvl = h.getLevel();
        talker.teleportTo(lvl, 0.5, 100, 0.5, 0, 0);
        near.teleportTo(lvl, 10.5, 100, 0.5, 0, 0);
        far.teleportTo(lvl, 60.5, 100, 0.5, 0, 0);
        var heard = com.nightmarestorm.events.VoiceRelay.recipients(talker, java.util.List.of(talker, near, far), 48);
        h.assertTrue(heard.equals(java.util.List.of(near)), "wrong listeners: " + heard.size());

        java.util.UUID id = java.util.UUID.randomUUID();
        long t = 0;
        int passed = 0;
        for (int i = 0; i < 250; i++) { if (com.nightmarestorm.events.VoiceRelay.allow(id, t)) passed++; t += 4_000_000L; }   // 250/s for 1 s
        h.assertTrue(passed <= 80, "flood not throttled: " + passed);
        passed = 0;
        for (int i = 0; i < 50; i++) { t += 40_000_000L; if (com.nightmarestorm.events.VoiceRelay.allow(id, t)) passed++; }      // real time
        h.assertTrue(passed == 50, "real-time voice was dropped: " + passed);

        short[] pcm = new short[640];
        for (int i = 0; i < pcm.length; i++) pcm[i] = (short) (9000 * Math.sin(i * 2 * Math.PI * 220 / 16000.0));
        byte[] enc = com.nightmarestorm.client.voice.AdpcmCodec.encode(pcm);
        short[] dec = com.nightmarestorm.client.voice.AdpcmCodec.decode(enc, pcm.length);
        double err = 0, sig = 0;
        for (int i = 0; i < pcm.length; i++) { err += Math.pow(pcm[i] - dec[i], 2); sig += Math.pow(pcm[i], 2); }
        double snr = 10 * Math.log10(sig / err);
        h.assertTrue(enc.length == 323 && snr > 18, "codec: " + enc.length + " bytes, SNR " + snr);
        h.succeed();
    }

    /**
     * A chase sets its pack loose behind the runner and, once the runner has covered 95% of the way to the
     * goal, hands off to its cinematic: the chase ends, the pack is frozen on its marks, the run is recorded.
     */
    @GameTest(template = FLOOR, batch = "chase", timeoutTicks = 200)
    public static void chaseHandsOffAtNinetyFive(GameTestHelper h) {
        var lvl = h.getLevel();
        BlockPos origin = h.absolutePos(new BlockPos(1, 1, 1));
        for (int cx = (origin.getX() - 48) >> 4; cx <= (origin.getX() + 80) >> 4; cx++)
            for (int cz = (origin.getZ() - 32) >> 4; cz <= (origin.getZ() + 32) >> 4; cz++) lvl.getChunk(cx, cz);
        ServerPlayer runner = h.makeMockServerPlayerInLevel();
        runner.teleportTo(lvl, origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, 0, 0);
        BlockPos goal = origin.east(60);
        var def = new com.nightmarestorm.story.Chase.Def("test_run", () -> com.nightmarestorm.core.ModEntities.HOLLOW_VILLAGER.get(), 3, 600,
                "sanctuary", () -> goal);
        com.nightmarestorm.story.Chase.cancel();
        h.assertTrue(com.nightmarestorm.story.Chase.start(def, runner), "chase did not start");
        h.assertTrue(com.nightmarestorm.story.Chase.pursuerCount() == 3, "pack not spawned: " + com.nightmarestorm.story.Chase.pursuerCount());
        h.assertTrue(!com.nightmarestorm.story.Chase.start(def, runner), "a second chase started on top of the first");
        var pack = lvl.getEntitiesOfClass(com.nightmarestorm.entity.creature.NightmareMonster.class, new net.minecraft.world.phys.AABB(origin).inflate(40),
                com.nightmarestorm.entity.creature.NightmareMonster::isChaser);
        h.runAfterDelay(10, () -> {
            h.assertTrue(com.nightmarestorm.story.Chase.running() && com.nightmarestorm.story.Chase.progress() < 0.95f, "ended early");
            runner.teleportTo(lvl, goal.getX() - 3 + 0.5, origin.getY(), goal.getZ() + 0.5, 0, 0);   // 95% of 60 blocks
        });
        h.runAfterDelay(14, () -> {
            h.assertTrue(!com.nightmarestorm.story.Chase.running(), "no hand-off at 95%");
            h.assertTrue(com.nightmarestorm.story.CampaignData.get(lvl).flag("test_run_done"), "run not recorded");
            h.assertTrue(pack.size() == 3 && pack.stream().allMatch(m -> m.isNoAi()), "pack not frozen on its marks");
            pack.forEach(net.minecraft.world.entity.Entity::discard);
            h.succeed();
        });
    }

    /** No voice is imitated without the player's own opt-in; withdrawing it, or garbage values, leaves none. */
    @GameTest(template = FLOOR)
    public static void mimicVoiceNeedsConsent(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        h.assertTrue(com.nightmarestorm.events.MimicDirector.voiceFor(p.getUUID()).isEmpty(), "voice without consent");
        com.nightmarestorm.events.MimicDirector.setVoicePrefs(p, new com.nightmarestorm.network.MimicVoicePrefsPayload(true, 0.3f, 2f));
        var v = com.nightmarestorm.events.MimicDirector.voiceFor(p.getUUID());
        h.assertTrue(v.isPresent() && v.get().pitch() == 0.3f && v.get().timbre() == 1f, "opt-in not honoured (or not clamped)");
        com.nightmarestorm.events.MimicDirector.setVoicePrefs(p, new com.nightmarestorm.network.MimicVoicePrefsPayload(false, 0.3f, 0.5f));
        h.assertTrue(com.nightmarestorm.events.MimicDirector.voiceFor(p.getUUID()).isEmpty(), "opting out kept the voice");
        com.nightmarestorm.events.MimicDirector.setVoicePrefs(p, new com.nightmarestorm.network.MimicVoicePrefsPayload(true, Float.NaN, 0.5f));
        h.assertTrue(com.nightmarestorm.events.MimicDirector.voiceFor(p.getUUID()).isEmpty(), "accepted a broken voice");
        h.succeed();
    }

    /** Story items survive death in the Otherworld; ordinary loot does not. */
    @GameTest(template = FLOOR)
    public static void storyItemsAreKept(GameTestHelper h) {
        h.assertTrue(KeptItems.isKept(new ItemStack(ModItems.ANCIENT_LANTERN.get())), "lantern not kept");
        h.assertTrue(KeptItems.isKept(new ItemStack(ModItems.FRAGMENT_OF_WRATH.get())), "fragment not kept");
        h.assertTrue(!KeptItems.isKept(new ItemStack(Items.BREAD)), "bread kept");
        h.assertTrue(!KeptItems.isKept(new ItemStack(ModItems.BANDAGE.get())), "bandage kept");
        h.succeed();
    }

    /** Blueprint weathering replaces masonry but never ladders or containers. */
    @GameTest(template = FLOOR)
    public static void decaySparesFunctionalBlocks(GameTestHelper h) {
        Map<BlockPos, BlockState> world = new HashMap<>();
        BuildContext c = new BuildContext(BlockPos.ZERO, 1L) {
            @Override protected void place(BlockPos p, BlockState s) { world.put(p.immutable(), s); }
            @Override protected BlockState read(BlockPos p) { return world.getOrDefault(p, Blocks.AIR.defaultBlockState()); }
            @Override protected void placeChest(BlockPos p, BlockState s, ResourceKey<LootTable> loot, List<ItemStack> items) { world.put(p.immutable(), s); }
            @Override protected void spawn(BlockPos p, String kind) {}
        };
        c.set(0, 0, 0, Blocks.STONE_BRICKS.defaultBlockState());
        c.set(1, 0, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH));
        c.set(2, 0, 0, Blocks.CHEST.defaultBlockState());
        c.set(3, 0, 0, ModBlocks.VIGIL_LANTERN.get().defaultBlockState());
        c.decay(0, 0, 0, 3, 0, 0, 1f, Blocks.COBBLESTONE.defaultBlockState());
        h.assertTrue(world.get(new BlockPos(0, 0, 0)).is(Blocks.COBBLESTONE), "masonry did not weather");
        h.assertTrue(world.get(new BlockPos(1, 0, 0)).is(Blocks.LADDER), "ladder weathered away");
        h.assertTrue(world.get(new BlockPos(2, 0, 0)).is(Blocks.CHEST), "chest weathered away");
        h.assertTrue(world.get(new BlockPos(3, 0, 0)).is(ModBlocks.VIGIL_LANTERN.get()), "vigil lantern weathered away");
        h.succeed();
    }

    private MechanicsTests() {}
}
