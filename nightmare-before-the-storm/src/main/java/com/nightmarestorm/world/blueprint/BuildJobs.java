package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.NightmareStorm;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayDeque;
import java.util.Deque;

/** Runs queued blueprint builds a slice per server tick. */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class BuildJobs {
    private static final Deque<QueuedBuildContext.BuildJob> JOBS = new ArrayDeque<>();
    private static final int BLOCKS_PER_TICK = 6000;

    public static void submit(QueuedBuildContext.BuildJob job) { JOBS.add(job); }
    public static boolean busy() { return !JOBS.isEmpty(); }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        QueuedBuildContext.BuildJob job = JOBS.peek();
        if (job != null && job.step(BLOCKS_PER_TICK)) JOBS.poll();
    }

    private BuildJobs() {}
}
