package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.block.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** All blocks. Order here is the order of the creative tab. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NightmareStorm.MODID);
    /** Blocks that get a plain BlockItem (everything except technical blocks). */
    public static final List<DeferredBlock<?>> WITH_ITEMS = new ArrayList<>();

    // ---- Ashgrave Manor ----
    public static final DeferredBlock<Block> ASHGRAVE_PLANKS = simple("ashgrave_planks", wood(2f));
    public static final DeferredBlock<StairBlock> ASHGRAVE_PLANK_STAIRS = item("ashgrave_plank_stairs", p -> new StairBlock(ASHGRAVE_PLANKS.get().defaultBlockState(), p), wood(2f));
    public static final DeferredBlock<SlabBlock> ASHGRAVE_PLANK_SLAB = item("ashgrave_plank_slab", SlabBlock::new, wood(2f));
    public static final DeferredBlock<CreakingFloorBlock> ASHGRAVE_FLOORBOARDS = item("ashgrave_floorboards", CreakingFloorBlock::new, wood(2f));
    public static final DeferredBlock<Block> ASHGRAVE_PANEL = simple("ashgrave_panel", wood(2f));
    public static final DeferredBlock<Block> ASHGRAVE_WALLPAPER = simple("ashgrave_wallpaper", wood(1.5f).mapColor(MapColor.CRIMSON_STEM));
    public static final DeferredBlock<Block> ASHGRAVE_WALLPAPER_TORN = simple("ashgrave_wallpaper_torn", wood(1.5f).mapColor(MapColor.CRIMSON_STEM));
    public static final DeferredBlock<Block> ASHGRAVE_BOOKSHELF = simple("ashgrave_bookshelf", wood(1.5f));
    public static final DeferredBlock<Block> ASHGRAVE_BRICKS = simple("ashgrave_bricks", stone(2.5f).mapColor(MapColor.COLOR_GRAY));
    public static final DeferredBlock<StairBlock> ASHGRAVE_BRICK_STAIRS = item("ashgrave_brick_stairs", p -> new StairBlock(ASHGRAVE_BRICKS.get().defaultBlockState(), p), stone(2.5f));
    public static final DeferredBlock<SlabBlock> ASHGRAVE_BRICK_SLAB = item("ashgrave_brick_slab", SlabBlock::new, stone(2.5f));
    public static final DeferredBlock<Block> ASHGRAVE_TILES = simple("ashgrave_tiles", stone(2f).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> CRACKED_MARBLE = simple("cracked_marble", stone(2f).mapColor(MapColor.QUARTZ));
    public static final DeferredBlock<Block> ASHGRAVE_SLATE = simple("ashgrave_slate", stone(2f).mapColor(MapColor.COLOR_GRAY));
    public static final DeferredBlock<TransparentBlock> GRIMY_GLASS = item("grimy_glass", TransparentBlock::new, glass());
    public static final DeferredBlock<PortraitBlock> PORTRAIT = item("portrait", PortraitBlock::new, wood(1f).noCollission().noOcclusion());
    public static final DeferredBlock<CandelabraBlock> CANDELABRA = item("candelabra", CandelabraBlock::new,
            Properties.of().mapColor(MapColor.METAL).strength(1.5f).sound(SoundType.LANTERN).noOcclusion()
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0));
    public static final DeferredBlock<RitualCandleBlock> RITUAL_CANDLE = item("ritual_candle", RitualCandleBlock::new,
            Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.3f).sound(SoundType.CANDLE).noOcclusion()
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 10 : 0));
    public static final DeferredBlock<ClockBlock> GRANDFATHER_CLOCK = item("grandfather_clock", ClockBlock::new, wood(2f).noOcclusion());
    public static final DeferredBlock<RuneBlock> RIFT_FRAME = item("rift_frame", RuneBlock::new,
            Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1f, 3600000f).noLootTable().instrument(NoteBlockInstrument.BASEDRUM)
                    .lightLevel(s -> s.getValue(RuneBlock.AWAKENED) ? 9 : 2));
    public static final DeferredBlock<RiftPortalBlock> RIFT_PORTAL = BLOCKS.registerBlock("rift_portal", RiftPortalBlock::new,
            Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(-1f, 3600000f).noCollission().noLootTable().noOcclusion()
                    .lightLevel(s -> 12).pushReaction(PushReaction.BLOCK).sound(SoundType.GLASS));
    public static final DeferredBlock<SealedGateBlock> SEALED_GATE = item("sealed_gate", SealedGateBlock::new,
            Properties.of().mapColor(MapColor.COLOR_BLACK).strength(-1f, 3600000f).noLootTable().noOcclusion().sound(SoundType.CHAIN).lightLevel(s -> 4));

    // ---- The Otherworld ----
    public static final DeferredBlock<Block> PALE_SOIL = simple("pale_soil", Properties.of().mapColor(MapColor.COLOR_LIGHT_GRAY).strength(0.6f).sound(SoundType.ROOTED_DIRT));
    public static final DeferredBlock<Block> ASHEN_DIRT = simple("ashen_dirt", Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.5f).sound(SoundType.GRAVEL));
    public static final DeferredBlock<RotatedPillarBlock> DEADWOOD_LOG = item("deadwood_log", RotatedPillarBlock::new, wood(2f).mapColor(MapColor.TERRACOTTA_GRAY));
    public static final DeferredBlock<Block> DEADWOOD_PLANKS = simple("deadwood_planks", wood(2f).mapColor(MapColor.TERRACOTTA_GRAY));
    public static final DeferredBlock<GroundPlantBlock> GLOOMCAP = item("gloomcap", p -> new GroundPlantBlock(p, 1), plant().lightLevel(s -> 7));
    public static final DeferredBlock<GroundPlantBlock> WRAITHGRASS = item("wraithgrass", p -> new GroundPlantBlock(p, 0), plant().replaceable());
    public static final DeferredBlock<Block> DROWNED_PLANKS = simple("drowned_planks", wood(1.5f).mapColor(MapColor.WARPED_STEM));
    public static final DeferredBlock<Block> SILT = simple("silt", Properties.of().mapColor(MapColor.CLAY).strength(0.5f).sound(SoundType.MUD));
    public static final DeferredBlock<Block> CATHEDRAL_STONE = simple("cathedral_stone", stone(3f));
    public static final DeferredBlock<Block> CATHEDRAL_BRICKS = simple("cathedral_bricks", stone(3f));
    public static final DeferredBlock<StairBlock> CATHEDRAL_BRICK_STAIRS = item("cathedral_brick_stairs", p -> new StairBlock(CATHEDRAL_BRICKS.get().defaultBlockState(), p), stone(3f));
    public static final DeferredBlock<SlabBlock> CATHEDRAL_BRICK_SLAB = item("cathedral_brick_slab", SlabBlock::new, stone(3f));
    public static final DeferredBlock<RuneBlock> CARVED_CATHEDRAL_STONE = item("carved_cathedral_stone", RuneBlock::new,
            stone(3f).lightLevel(s -> s.getValue(RuneBlock.AWAKENED) ? 8 : 3));
    public static final DeferredBlock<RotatedPillarBlock> CATHEDRAL_PILLAR = item("cathedral_pillar", RotatedPillarBlock::new, stone(3f));
    public static final DeferredBlock<TransparentBlock> CRIMSON_STAINED_GLASS = item("crimson_stained_glass", TransparentBlock::new, glass().lightLevel(s -> 3));
    public static final DeferredBlock<TransparentBlock> VIOLET_STAINED_GLASS = item("violet_stained_glass", TransparentBlock::new, glass().lightLevel(s -> 3));
    public static final DeferredBlock<Block> CRIMSON_ROCK = simple("crimson_rock", stone(1.8f).mapColor(MapColor.CRIMSON_NYLIUM));
    public static final DeferredBlock<Block> CRIMSON_CRUST = simple("crimson_crust", Properties.of().mapColor(MapColor.CRIMSON_NYLIUM).strength(0.8f).sound(SoundType.NYLIUM));
    public static final DeferredBlock<Block> VEINED_CRIMSON_ROCK = simple("veined_crimson_rock", stone(1.8f).mapColor(MapColor.CRIMSON_NYLIUM).lightLevel(s -> 6).emissiveRendering((s, l, p) -> true));
    public static final DeferredBlock<GroundPlantBlock> EMBER_BLOOM = item("ember_bloom", p -> new GroundPlantBlock(p, 2), plant().lightLevel(s -> 9));
    public static final DeferredBlock<RotatedPillarBlock> STORM_BASALT = item("storm_basalt", RotatedPillarBlock::new, stone(2.5f).mapColor(MapColor.COLOR_BLACK).sound(SoundType.BASALT));
    public static final DeferredBlock<TransparentBlock> STORM_GLASS = item("storm_glass", TransparentBlock::new, glass().lightLevel(s -> 10));
    public static final DeferredBlock<StormSpireBlock> STORM_SPIRE = item("storm_spire", StormSpireBlock::new,
            stone(4f).mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.AMETHYST).lightLevel(s -> s.getValue(StormSpireBlock.CHARGED) ? 15 : 4));
    public static final DeferredBlock<VigilLanternBlock> VIGIL_LANTERN = item("vigil_lantern", VigilLanternBlock::new,
            Properties.of().mapColor(MapColor.METAL).strength(-1f, 3600000f).sound(SoundType.LANTERN).noOcclusion().lightLevel(s -> 14));
    public static final DeferredBlock<OathBrazierBlock> OATH_BRAZIER = item("oath_brazier", OathBrazierBlock::new,
            Properties.of().mapColor(MapColor.METAL).strength(0.8f).sound(SoundType.CHAIN).noOcclusion().noLootTable()
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 12 : 0));
    public static final DeferredBlock<LightAnchorBlock> LIGHT_ANCHOR = BLOCKS.registerBlock("light_anchor", LightAnchorBlock::new,
            Properties.of().replaceable().noCollission().noLootTable().noOcclusion().lightLevel(s -> 14).strength(-1f, 3600000f).mapColor(net.minecraft.world.level.material.MapColor.NONE));

    private static Properties wood(float hardness) {
        return Properties.of().mapColor(MapColor.COLOR_BROWN).strength(hardness, 3f).sound(SoundType.WOOD).instrument(NoteBlockInstrument.BASS).ignitedByLava();
    }

    private static Properties stone(float hardness) {
        return Properties.of().mapColor(MapColor.STONE).strength(hardness, 6f).requiresCorrectToolForDrops().instrument(NoteBlockInstrument.BASEDRUM);
    }

    private static Properties glass() {
        return Properties.of().strength(0.4f).sound(SoundType.GLASS).noOcclusion()
                .isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false)
                .isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false);
    }

    private static Properties plant() {
        return Properties.of().mapColor(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                .offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);
    }

    private static DeferredBlock<Block> simple(String name, Properties props) {
        return item(name, Block::new, props);
    }

    private static <B extends Block> DeferredBlock<B> item(String name, Function<Properties, B> factory, Properties props) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, props);
        WITH_ITEMS.add(block);
        return block;
    }

    private ModBlocks() {}
}
