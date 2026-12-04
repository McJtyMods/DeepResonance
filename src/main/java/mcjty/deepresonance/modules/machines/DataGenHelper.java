package mcjty.deepresonance.modules.machines;

import mcjty.deepresonance.DeepResonance;
import mcjty.lib.datagen.BaseBlockStateProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.loaders.CompositeModelBuilder;

import static mcjty.deepresonance.datagen.BlockStates.*;

public class DataGenHelper {

    private static final int BLOCK_SIZE = 16;
    private static final int WINDOW_LEFT = 1;
    private static final int WINDOW_RIGHT = 15;
    private static final int WINDOW_BOTTOM = 8;
    private static final int WINDOW_TOP = 13;

    public static BlockModelBuilder createCrystallizerModel(BaseBlockStateProvider provider) {
        ResourceLocation front = ResourceLocation.fromNamespaceAndPath(DeepResonance.MODID, "block/crystallizer");
        return provider.models().withExistingParent("crystallizer", ResourceLocation.withDefaultNamespace("block/block"))
                .texture("particle", front)
                .customLoader((model, files) -> {
                    BlockModelBuilder casing = new BlockModelBuilder(model.getLocation(), files)
                            .texture("front", front)
                            .texture("side", DEFAULT_SIDE)
                            .texture("top", DEFAULT_TOP)
                            .texture("bottom", DEFAULT_BOTTOM)
                            .renderType("solid");
                    BlockModelBuilder window = new BlockModelBuilder(model.getLocation(), files)
                            .texture("front", front)
                            .renderType("translucent");
                    addCrystallizerCasing(casing);
                    addCrystallizerChamber(casing);
                    addFrontPanel(window, WINDOW_LEFT, WINDOW_BOTTOM, WINDOW_RIGHT, WINDOW_TOP);
                    return CompositeModelBuilder.begin(model, files).child("casing", casing).child("window", window);
                }).end();
    }

    private static void addCrystallizerCasing(BlockModelBuilder model) {
        var casing = model.element().from(0, 0, 0).to(BLOCK_SIZE, BLOCK_SIZE, BLOCK_SIZE);
        casing.face(Direction.DOWN).texture("#bottom").cullface(Direction.DOWN);
        casing.face(Direction.UP).texture("#top").cullface(Direction.UP);
        for (Direction side : new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            casing.face(side).texture("#side").cullface(side);
        }

        // Keep the frame in the opaque pass and leave the glass opening for the translucent pass.
        addFrontPanel(model, 0, 0, BLOCK_SIZE, WINDOW_BOTTOM);
        addFrontPanel(model, 0, WINDOW_TOP, BLOCK_SIZE, BLOCK_SIZE);
        addFrontPanel(model, 0, WINDOW_BOTTOM, WINDOW_LEFT, WINDOW_TOP);
        addFrontPanel(model, WINDOW_RIGHT, WINDOW_BOTTOM, BLOCK_SIZE, WINDOW_TOP);
    }

    private static void addFrontPanel(BlockModelBuilder model, int minX, int minY, int maxX, int maxY) {
        model.element().from(minX, minY, 0).to(maxX, maxY, 0)
                .face(Direction.NORTH).texture("#front").cullface(Direction.NORTH);
    }

    private static void addCrystallizerChamber(BlockModelBuilder model) {
        int left = WINDOW_LEFT;
        int right = WINDOW_RIGHT;
        int floor = 7;
        int ceiling = 15;
        int back = 15;
        // The chamber has its own inward faces, inset from the exterior casing.
        model.element().from(left, floor, 0).to(right, floor, back).face(Direction.UP).texture("#top");
        model.element().from(left, ceiling, 0).to(right, ceiling, back).face(Direction.DOWN).texture("#top");
        model.element().from(left, floor, 0).to(left, ceiling, back).face(Direction.EAST).texture("#top");
        model.element().from(right, floor, 0).to(right, ceiling, back).face(Direction.WEST).texture("#top");
        model.element().from(left, floor, back).to(right, ceiling, back).face(Direction.NORTH).texture("#top");
    }

    public static BlockModelBuilder createLaserModel(BaseBlockStateProvider provider) {
        ResourceLocation laserTxt = ResourceLocation.fromNamespaceAndPath(DeepResonance.MODID, "block/laser");
        ResourceLocation laserBackTxt = ResourceLocation.fromNamespaceAndPath(DeepResonance.MODID, "block/laser_back");
        return provider.models().cube("laser", DEFAULT_BOTTOM, DEFAULT_TOP, laserTxt, laserBackTxt, laserBackTxt, laserBackTxt)
                .texture("particle", laserTxt);
    }

}
