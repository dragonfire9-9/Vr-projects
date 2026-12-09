package com.nightmarestorm.story;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.injury.InjuryEvents;
import com.nightmarestorm.world.RegionMap;
import com.nightmarestorm.world.blueprint.CathedralBlueprint;
import com.nightmarestorm.world.blueprint.ManorBlueprint;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Arrays;
import java.util.List;

/**
 * {@code /nightmare} — campaign control for server operators and testing:
 * status, start, chapter &lt;name&gt;, cinematic &lt;id&gt;, goto &lt;place&gt;, sync.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class StoryCommands {
    private static final List<String> PLACES = List.of("manor", "rift", "arrival", "mirror_manor", "widow_arena", "drowned_village", "cathedral", "observatory", "eye_gate", "eye");

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("nightmare")
                .then(Commands.literal("status").executes(c -> {
                    CampaignData data = CampaignData.get(c.getSource().getLevel());
                    StringBuilder friends = new StringBuilder();
                    for (Friend f : Friend.values()) friends.append(f.id).append(data.alive(f) ? "=alive " : "=lost ");
                    c.getSource().sendSuccess(() -> Component.literal("Chapter " + data.chapter + " | manor " + data.manorOrigin
                            + (data.manorBuilt ? " (built)" : data.buildQueued ? " (building)" : "") + " | " + friends + "| flags " + data.flags + " | chase " + Chase.describe()), false);
                    return 1;
                }))
                // Replays the end credits (and the completion screen after them) for the given players.
                .then(Commands.literal("credits").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("targets", net.minecraft.commands.arguments.EntityArgument.players()).executes(c -> {
                            var targets = net.minecraft.commands.arguments.EntityArgument.getPlayers(c, "targets");
                            for (var p : targets) com.nightmarestorm.network.ModNetwork.send(p, new com.nightmarestorm.network.OpenDocumentPayload("credits"));
                            return targets.size();
                        })))
                .then(Commands.literal("start").requires(s -> s.hasPermission(2)).executes(c -> {
                    CampaignDirector.startCampaign(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("sync").executes(c -> {
                    InjuryEvents.sync(c.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("chapter").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("name", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(Arrays.stream(Chapter.values()).map(ch -> ch.name().toLowerCase()), b))
                                .executes(c -> {
                                    Chapter ch = Chapter.byName(StringArgumentType.getString(c, "name"));
                                    CampaignData data = CampaignData.get(c.getSource().getLevel());
                                    data.forceChapter(ch);
                                    // Friends are lost or present exactly as the story stands at this chapter.
                                    setFate(data, Friend.THEO, ch.atLeast(Chapter.WIDOW_FIGHT));
                                    setFate(data, Friend.IRIS, ch.atLeast(Chapter.CRIMSON));
                                    setFate(data, Friend.MARA, ch.atLeast(Chapter.ENDING));
                                    for (ServerPlayer p : c.getSource().getServer().getPlayerList().getPlayers()) InjuryEvents.sync(p);
                                    c.getSource().sendSuccess(() -> Component.literal("Chapter set to " + ch), true);
                                    return 1;
                                })))
                .then(Commands.literal("cinematic").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                            ServerPlayer p = c.getSource().getPlayerOrException();
                            Cinematics.play(p, StringArgumentType.getString(c, "id"), c.getSource().getPosition(), c.getSource().getRotation().y);
                            return 1;
                        })))
                .then(Commands.literal("chase").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("stop").executes(c -> { Chase.cancel(); return 1; }))
                        .then(Commands.argument("id", StringArgumentType.word()).executes(c -> {
                            Chase.Def def = Chase.DEFS.get(StringArgumentType.getString(c, "id"));
                            if (def == null) { c.getSource().sendFailure(Component.literal("Unknown chase. Known: " + Chase.DEFS.keySet())); return 0; }
                            boolean ok = Chase.start(def, c.getSource().getPlayerOrException());
                            if (!ok) c.getSource().sendFailure(Component.literal("A chase is already running."));
                            return ok ? 1 : 0;
                        })))
                .then(Commands.literal("goto").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("place", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(PLACES, b))
                                .executes(c -> goTo(c.getSource(), StringArgumentType.getString(c, "place"))))));
    }

    private static void setFate(CampaignData data, Friend f, boolean lost) {
        if (lost && data.alive(f)) data.kill(f);
        else if (!lost && !data.alive(f)) data.revive(f);
    }

    private static int goTo(CommandSourceStack src, String place) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = src.getPlayerOrException();
        CampaignData data = CampaignData.get(src.getLevel());
        ResourceKey<Level> dim = ModWorldgen.OTHERWORLD;
        BlockPos pos;
        switch (place) {
            case "manor" -> { dim = Level.OVERWORLD; pos = data.manorWorld(ManorBlueprint.FRONT_DOOR.south(3)); }
            case "rift" -> { dim = Level.OVERWORLD; pos = data.manorWorld(ManorBlueprint.PORTAL_CHAMBER); }
            case "arrival" -> pos = RegionMap.landmark(RegionMap.ARRIVAL).above(1);
            case "mirror_manor" -> pos = CampaignData.mirrorManorWorld(ManorBlueprint.FRONT_DOOR.south(3));
            case "widow_arena" -> pos = CampaignData.mirrorManorWorld(ManorBlueprint.ARENA_CENTER.south(12));
            case "drowned_village" -> pos = RegionMap.landmark(RegionMap.DROWNED_VILLAGE).above(4);
            case "cathedral" -> pos = CampaignData.cathedralWorld(CathedralBlueprint.ENTRANCE.west(4));
            case "observatory" -> pos = RegionMap.landmark(RegionMap.OBSERVATORY).above(2).south(12);
            case "eye_gate" -> pos = CampaignData.eyeWorld(com.nightmarestorm.world.blueprint.EyeBlueprint.GATE.west(6));
            case "eye" -> pos = CampaignData.eyeWorld(CampaignDirector.EYE_CENTER_LOCAL.west(20));
            default -> {
                src.sendFailure(Component.literal("Unknown place: " + place));
                return 0;
            }
        }
        ServerLevel level = src.getServer().getLevel(dim);
        if (level == null) return 0;
        level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        p.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), p.getXRot());
        return 1;
    }

    private StoryCommands() {}
}
