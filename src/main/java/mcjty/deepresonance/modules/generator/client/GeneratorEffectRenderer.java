package mcjty.deepresonance.modules.generator.client;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import mcjty.deepresonance.DeepResonance;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = DeepResonance.MODID, value = Dist.CLIENT)
public final class GeneratorEffectRenderer extends RenderType {

    private static final RenderType EFFECTS = create("deepresonance_generator_effects", DefaultVertexFormat.BLOCK, VertexFormat.Mode.QUADS, 256,
            false, true, CompositeState.builder()
                    .setShaderState(RENDERTYPE_TRANSLUCENT_SHADER)
                    .setTextureState(BLOCK_SHEET_MIPPED)
                    .setLightmapState(LIGHTMAP)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    // Keep the depth test against opaque geometry while allowing beams and halos to blend.
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));

    private static final MultiBufferSource.BufferSource BUFFER = MultiBufferSource.immediate(new ByteBufferBuilder(EFFECTS.bufferSize()));

    private GeneratorEffectRenderer(String name, VertexFormat format, VertexFormat.Mode mode, int bufferSize,
                                    boolean affectsCrumbling, boolean sortOnUpload, Runnable setup, Runnable clear) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setup, clear);
    }

    public static VertexConsumer getBuffer() {
        return BUFFER.getBuffer(EFFECTS);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) {
            BUFFER.endBatch(EFFECTS);
        }
    }
}
