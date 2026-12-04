package mcjty.deepresonance.modules.tank.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mcjty.deepresonance.DeepResonance;
import mcjty.deepresonance.modules.tank.TankModule;
import mcjty.deepresonance.modules.tank.blocks.TankTileEntity;
import mcjty.lib.client.RenderHelper;
import mcjty.lib.client.RenderSettings;
import mcjty.lib.varia.OrientationTools;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

import javax.annotation.Nonnull;
import java.util.EnumSet;
import java.util.Set;

public class TankTESR implements BlockEntityRenderer<TankTileEntity> {

    public static final ResourceLocation TANK_BOTTOM = ResourceLocation.fromNamespaceAndPath(DeepResonance.MODID, "block/tank_bottom");
    public static final ResourceLocation TANK_TOP = ResourceLocation.fromNamespaceAndPath(DeepResonance.MODID, "block/tank_top");
    public static final ResourceLocation TANK_SIDE = ResourceLocation.fromNamespaceAndPath(DeepResonance.MODID, "block/tank_side");

    public TankTESR(BlockEntityRendererProvider.Context context) {
    }

    public static void register() {
        BlockEntityRenderers.register(TankModule.TYPE_TANK.get(), TankTESR::new);
    }

    @Override
    public void render(@Nonnull TankTileEntity tileTank, float partialTicks, @Nonnull PoseStack matrixStackIn, @Nonnull MultiBufferSource bufferIn, int combinedLightIn, int combinedOverlayIn) {
        Fluid fluid = tileTank.getClientRenderFluid();
        float height = tileTank.getClientRenderHeight();
        if (fluid == Fluids.EMPTY || height <= 0.0f) {
            return;
        }

        BlockPos pos = tileTank.getBlockPos();
        Set<Direction> visibleSides = EnumSet.noneOf(Direction.class);
        for (Direction side : OrientationTools.HORIZONTAL_DIRECTION_VALUES) {
            BlockEntity neighbor = tileTank.getLevel().getBlockEntity(pos.relative(side));
            if (!(neighbor instanceof TankTileEntity tank) || tank.getClientRenderFluid() != fluid) {
                visibleSides.add(side);
            }
        }

        IClientFluidTypeExtensions attributes = IClientFluidTypeExtensions.of(fluid);
        int color = attributes.getTintColor(fluid.defaultFluidState(), tileTank.getLevel(), pos);
        int luminosity = fluid.getFluidType().getLightLevel();
        int packed = LightTexture.pack(Math.max(luminosity, LightTexture.block(combinedLightIn)), LightTexture.sky(combinedLightIn));
        RenderType renderType = ItemBlockRenderTypes.getRenderLayer(fluid.defaultFluidState());
        renderFluid(matrixStackIn, bufferIn.getBuffer(renderType), attributes.getStillTexture(), visibleSides, height, color, packed);
    }

    private static void renderFluid(PoseStack matrixStack, VertexConsumer vertices, ResourceLocation stillTexture,
                                    Set<Direction> visibleSides, float height, int color, int brightness) {
        float offset = 0.015f;
        TextureAtlasSprite fluid = Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(stillTexture);
        RenderSettings settings = RenderSettings.builder()
                .color(color)
                .brightness(brightness)
                .build();

        RenderHelper.drawBoxUnit(matrixStack, vertices, fluid,
                false, true, visibleSides.contains(Direction.NORTH), visibleSides.contains(Direction.SOUTH),
                visibleSides.contains(Direction.WEST), visibleSides.contains(Direction.EAST),
                offset, 1 - offset, offset, Math.max(offset, height - offset), offset, 1 - offset, settings);
    }
}
