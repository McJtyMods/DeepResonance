package mcjty.deepresonance.modules.tank;

import mcjty.deepresonance.modules.core.CoreModule;
import mcjty.deepresonance.modules.tank.blocks.TankBlock;
import mcjty.deepresonance.modules.tank.blocks.TankTileEntity;
import mcjty.deepresonance.modules.tank.client.TankTESR;
import mcjty.deepresonance.modules.tank.data.TankData;
import mcjty.deepresonance.setup.Registration;
import mcjty.deepresonance.DeepResonance;
import net.minecraft.resources.Identifier;
import mcjty.lib.blocks.RBlock;
import mcjty.lib.datagen.BaseBlockStateProvider;
import mcjty.lib.datagen.DataGen;
import mcjty.lib.datagen.Dob;
import mcjty.lib.datagen.model.BlockModelBuilder;
import mcjty.lib.modules.IModule;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.minecraft.tags.BlockTags;
import java.util.List;

public class TankModule implements IModule {

    private static final int PANEL_SIZE = 16;
    private static final int RIM_WIDTH = 3;

    public static final Identifier TANK_BOTTOM = Identifier.fromNamespaceAndPath(DeepResonance.MODID, "block/tank_bottom");
    public static final Identifier TANK_TOP = Identifier.fromNamespaceAndPath(DeepResonance.MODID, "block/tank_top");
    public static final Identifier TANK_SIDE = Identifier.fromNamespaceAndPath(DeepResonance.MODID, "block/tank_side");

    public static final RBlock<TankBlock, BlockItem, TankTileEntity> TANK = Registration.registerBlockWithTile(
            "tank",
            TankTileEntity.class,
            TankBlock::new,
            (block, properties) -> new BlockItem(block.get(), properties.useBlockDescriptionPrefix()),
            TankTileEntity::new
    );
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TankTileEntity>> TYPE_TANK = TANK.be();

    // No attachment type needed
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<TankData>> ITEM_TANK_DATA = Registration.COMPONENTS.registerComponentType(
            "tank",
            builder -> builder
                    .persistent(TankData.CODEC)
                    .networkSynchronized(TankData.STREAM_CODEC));

    public TankModule() {
    }

    @Override
    public void init(FMLCommonSetupEvent event) {
    }

    @Override
    public void initClient(FMLClientSetupEvent event) {
        TankTESR.register();
    }

    @Override
    public void initConfig(IEventBus bus) {
    }

    @Override
    public void initDatagen(DataGen dataGen, HolderLookup.Provider lookupProvider) {
        dataGen.add(
                Dob.blockBuilder(TANK)
                        .blockTags(List.of(BlockTags.BLOCKS_MOTION_NO_LEAVES))
                        .blockState(provider -> provider.simpleBlock(TANK.block().get(), createTankModel(provider)))
                        .ironPickaxeTags()
                        .standardLoot(ITEM_TANK_DATA.get())
                        .parentedItem("block/tank")
                        .shaped(builder -> builder
                                        .define('P', CoreModule.RESONATING_PLATE_ITEM.get())
                                        .unlockedBy("has_resonant_plate", DataGen.has(CoreModule.RESONATING_PLATE_ITEM.get())),
                                "iPi", "GGG", "iOi")
        );
    }

    private static BlockModelBuilder createTankModel(BaseBlockStateProvider provider) {
        BlockModelBuilder model = provider.models().withExistingParent("tank", Identifier.withDefaultNamespace("block/block"))
                .texture("particle", TANK_SIDE)
                .texture("side", TANK_SIDE)
                .texture("top", TANK_TOP)
                .texture("bottom", TANK_BOTTOM);
        int farRim = PANEL_SIZE - RIM_WIDTH;
        // The UV regions give the pane and opaque rims their own terrain layers.
        for (Direction side : Direction.values()) {
            if (side.getAxis().isVertical()) {
                panel(model, side, side == Direction.UP ? "#top" : "#bottom", 0, 0, PANEL_SIZE, PANEL_SIZE);
            } else {
                panel(model, side, "#side", 0, 0, PANEL_SIZE, RIM_WIDTH);
                panel(model, side, "#side", 0, farRim, PANEL_SIZE, PANEL_SIZE);
                panel(model, side, "#side", 0, RIM_WIDTH, RIM_WIDTH, farRim);
                panel(model, side, "#side", farRim, RIM_WIDTH, PANEL_SIZE, farRim);
                panel(model, side, "#side", RIM_WIDTH, RIM_WIDTH, farRim, farRim);
            }
        }
        return model;
    }

    private static void panel(BlockModelBuilder model, Direction side, String texture, int minWidth, int minHeight, int maxWidth, int maxHeight) {
        Direction.Axis axis = side.getAxis();
        int edge = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? PANEL_SIZE : 0;
        var element = model.element()
                .from(axis.choose(edge, minWidth, minWidth), axis.choose(minHeight, edge, minHeight), axis.choose(minWidth, minHeight, edge))
                .to(axis.choose(edge, maxWidth, maxWidth), axis.choose(maxHeight, edge, maxHeight), axis.choose(maxWidth, maxHeight, edge));
        element.face(side).texture(texture).cullface(side);
        element.face(side.getOpposite()).texture(texture).cullface(side);
    }
}
