package mcjty.deepresonance.modules.tank;

import mcjty.deepresonance.modules.core.CoreModule;
import mcjty.deepresonance.modules.tank.blocks.TankBlock;
import mcjty.deepresonance.modules.tank.blocks.TankTileEntity;
import mcjty.deepresonance.modules.tank.client.TankTESR;
import mcjty.deepresonance.modules.tank.data.TankData;
import mcjty.deepresonance.setup.Registration;
import mcjty.lib.blocks.RBlock;
import mcjty.lib.datagen.BaseBlockStateProvider;
import mcjty.lib.datagen.DataGen;
import mcjty.lib.datagen.Dob;
import mcjty.lib.modules.IModule;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.loaders.CompositeModelBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

public class TankModule implements IModule {

    private static final int PANEL_SIZE = 16;
    private static final int RIM_WIDTH = 3;

    public static final RBlock<TankBlock, BlockItem, TankTileEntity> TANK = Registration.registerBlockWithTile(
            "tank",
            TankTileEntity.class,
            TankBlock::new,
            block -> new BlockItem(block.get(), Registration.createStandardProperties()),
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
        return provider.models().withExistingParent("tank", ResourceLocation.withDefaultNamespace("block/block"))
                .texture("particle", TankTESR.TANK_SIDE)
                .customLoader((model, files) -> {
                    BlockModelBuilder frame = new BlockModelBuilder(model.getLocation(), files)
                            .texture("side", TankTESR.TANK_SIDE)
                            .texture("bottom", TankTESR.TANK_BOTTOM)
                            .texture("top", TankTESR.TANK_TOP)
                            .renderType("cutout_mipped");
                    BlockModelBuilder glass = new BlockModelBuilder(model.getLocation(), files)
                            .texture("side", TankTESR.TANK_SIDE)
                            .renderType("translucent");
                    addShellPanels(frame, glass);
                    return CompositeModelBuilder.begin(model, files).child("frame", frame).child("glass", glass);
                }).end();
    }

    private static void addShellPanels(BlockModelBuilder frame, BlockModelBuilder glass) {
        int farRim = PANEL_SIZE - RIM_WIDTH;
        // Draw the opaque rims before sorting the glass so adjacent tank edges line up in the depth buffer.
        for (Direction side : Direction.values()) {
            if (side.getAxis().isVertical()) {
                panel(frame, side, side == Direction.UP ? "#top" : "#bottom", 0, 0, PANEL_SIZE, PANEL_SIZE);
            } else {
                panel(frame, side, "#side", 0, 0, PANEL_SIZE, RIM_WIDTH);
                panel(frame, side, "#side", 0, farRim, PANEL_SIZE, PANEL_SIZE);
                panel(frame, side, "#side", 0, RIM_WIDTH, RIM_WIDTH, farRim);
                panel(frame, side, "#side", farRim, RIM_WIDTH, PANEL_SIZE, farRim);
                panel(glass, side, "#side", RIM_WIDTH, RIM_WIDTH, farRim, farRim);
            }
        }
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
