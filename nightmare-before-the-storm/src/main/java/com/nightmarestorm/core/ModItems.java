package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.block.GateKey;
import com.nightmarestorm.item.*;
import com.nightmarestorm.item.MedicalItem.Treatment;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/** All items. Block items are registered from {@link ModBlocks#WITH_ITEMS}. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NightmareStorm.MODID);
    public static final List<DeferredItem<? extends Item>> CREATIVE_ORDER = new ArrayList<>();

    // Survival equipment
    public static final DeferredItem<AncientLanternItem> ANCIENT_LANTERN = reg("ancient_lantern", () -> new AncientLanternItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<StormCompassItem> STORM_COMPASS = reg("storm_compass", () -> new StormCompassItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<TalismanItem> PROTECTIVE_TALISMAN = reg("protective_talisman", () -> new TalismanItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<SpiritBoxItem> SPIRIT_BOX = reg("spirit_box", () -> new SpiritBoxItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<MedicalItem> BANDAGE = reg("bandage", () -> new MedicalItem(new Item.Properties().stacksTo(16), Treatment.BANDAGE));
    public static final DeferredItem<MedicalItem> SPLINT = reg("splint", () -> new MedicalItem(new Item.Properties().stacksTo(8), Treatment.SPLINT));
    public static final DeferredItem<MedicalItem> LAUDANUM = reg("laudanum", () -> new MedicalItem(new Item.Properties().stacksTo(8), Treatment.LAUDANUM));
    public static final DeferredItem<MedicalItem> HOLY_WATER = reg("holy_water", () -> new MedicalItem(new Item.Properties().stacksTo(8), Treatment.HOLY_WATER));
    public static final DeferredItem<MedicalItem> SPIRIT_THREAD = reg("spirit_thread", () -> new MedicalItem(new Item.Properties().stacksTo(4).rarity(Rarity.UNCOMMON), Treatment.SPIRIT_THREAD));

    // Weapons
    public static final DeferredItem<CeremonialBladeItem> CEREMONIAL_BLADE = reg("ceremonial_blade",
            () -> new CeremonialBladeItem(new Item.Properties().rarity(Rarity.UNCOMMON).attributes(SwordItem.createAttributes(ModTiers.CEREMONIAL, 4, -2.2f))));
    public static final DeferredItem<CursedSwordItem> ASHGRAVES_REGRET = reg("ashgraves_regret",
            () -> new CursedSwordItem(new Item.Properties().rarity(Rarity.EPIC).attributes(SwordItem.createAttributes(ModTiers.CORRUPTED, 5, -2.5f))));
    public static final DeferredItem<WraithboneSpearItem> WRAITHBONE_SPEAR = reg("wraithbone_spear",
            () -> new WraithboneSpearItem(new Item.Properties().rarity(Rarity.UNCOMMON).attributes(spearAttributes())));
    public static final DeferredItem<PenitentHammerItem> PENITENT_HAMMER = reg("penitent_hammer",
            () -> new PenitentHammerItem(new Item.Properties().rarity(Rarity.RARE).attributes(SwordItem.createAttributes(ModTiers.RELIC, 8, -3.3f))));
    public static final DeferredItem<LumenRepeaterItem> LUMEN_REPEATER = reg("lumen_repeater", () -> new LumenRepeaterItem(new Item.Properties().durability(480).rarity(Rarity.RARE)));
    public static final DeferredItem<LoreItem> LUMEN_BOLT = reg("lumen_bolt", () -> new LoreItem(new Item.Properties().stacksTo(64)));

    // Artifacts
    public static final DeferredItem<KeyItem> ASHGRAVE_KEY = reg("ashgrave_key", () -> new KeyItem(new Item.Properties().stacksTo(1), GateKey.ASHGRAVE, false));
    public static final DeferredItem<KeyItem> VEIL_KEY = reg("veil_key", () -> new KeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON), GateKey.WIDOW, true));
    public static final DeferredItem<KeyItem> STORM_SIGIL = reg("storm_sigil", () -> new KeyItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC), GateKey.STORM, true));
    public static final DeferredItem<StormFragmentItem> FRAGMENT_OF_GRIEF = reg("fragment_of_grief", () -> new StormFragmentItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<StormFragmentItem> FRAGMENT_OF_ASH = reg("fragment_of_ash", () -> new StormFragmentItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<StormFragmentItem> FRAGMENT_OF_WRATH = reg("fragment_of_wrath", () -> new StormFragmentItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    public static final DeferredItem<CorruptedRelicItem> ASHGRAVE_SIGNET = reg("ashgrave_signet", () -> new CorruptedRelicItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
    public static final DeferredItem<DocumentItem> MANUSCRIPT = reg("manuscript", () -> new DocumentItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<TapeItem> CASSETTE_TAPE = reg("cassette_tape", () -> new TapeItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<MemoryItem> SEALED_MEMORY = reg("sealed_memory", () -> new MemoryItem(new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON)));

    // Spawn eggs
    public static final DeferredItem<DeferredSpawnEggItem> WATCHER_EGG = egg("watcher", ModEntities.WATCHER, 0xD8D4CC, 0x1A1A20);
    public static final DeferredItem<DeferredSpawnEggItem> HOLLOW_EGG = egg("hollow_villager", ModEntities.HOLLOW_VILLAGER, 0x4A5A52, 0x8FB89A);
    public static final DeferredItem<DeferredSpawnEggItem> CRAWLER_EGG = egg("gloam_crawler", ModEntities.GLOAM_CRAWLER, 0x2B2730, 0xB9B2A0);
    public static final DeferredItem<DeferredSpawnEggItem> SHADE_EGG = egg("shade", ModEntities.SHADE, 0x6E6A9C, 0xE8E6FF);
    public static final DeferredItem<DeferredSpawnEggItem> HOUND_EGG = egg("crimson_hound", ModEntities.CRIMSON_HOUND, 0x5A1018, 0xE0423A);
    public static final DeferredItem<DeferredSpawnEggItem> SQUIRE_EGG = egg("hollow_squire", ModEntities.HOLLOW_SQUIRE, 0x3A3A44, 0xC9A23A);
    public static final DeferredItem<DeferredSpawnEggItem> WRAITH_EGG = egg("storm_wraith", ModEntities.STORM_WRAITH, 0x2C3E55, 0x9FD3FF);

    static {
        // Block items (after the item entries, so the creative tab lists items first).
        for (DeferredBlock<?> b : ModBlocks.WITH_ITEMS) {
            DeferredItem<BlockItem> item = ITEMS.registerSimpleBlockItem(b);
            CREATIVE_ORDER.add(item);
        }
    }

    public static final DeferredItem<BlockItem> RITUAL_CANDLE_ITEM = DeferredItem.createItem(NightmareStorm.id("ritual_candle"));

    private static <I extends Item> DeferredItem<I> reg(String name, java.util.function.Supplier<I> sup) {
        DeferredItem<I> item = ITEMS.register(name, sup);
        CREATIVE_ORDER.add(item);
        return item;
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(String name, java.util.function.Supplier<? extends net.minecraft.world.entity.EntityType<? extends net.minecraft.world.entity.Mob>> type, int a, int b) {
        return reg(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, a, b, new Item.Properties()));
    }

    private static ItemAttributeModifiers spearAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(ResourceLocation.withDefaultNamespace("base_attack_damage"), 6, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(ResourceLocation.withDefaultNamespace("base_attack_speed"), -2.8, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ENTITY_INTERACTION_RANGE, new AttributeModifier(NightmareStorm.id("spear_reach"), 1.5, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    public static ItemStack document(String id) {
        ItemStack s = new ItemStack(MANUSCRIPT.get());
        s.set(ModDataComponents.DOCUMENT.get(), id);
        return s;
    }

    public static ItemStack tape(String id) {
        ItemStack s = new ItemStack(CASSETTE_TAPE.get());
        s.set(ModDataComponents.TAPE.get(), id);
        return s;
    }

    public static ItemStack memory(String id) {
        ItemStack s = new ItemStack(SEALED_MEMORY.get());
        s.set(ModDataComponents.MEMORY.get(), id);
        return s;
    }

    private ModItems() {}
}
