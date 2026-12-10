package mcjty.deepresonance.compat.rrv;

import cc.cassian.rrv.api.ReliableRecipeViewerClientPlugin;
import cc.cassian.rrv.api.client.RecipeScreenContext;
import cc.cassian.rrv.api.recipe.ItemView;
import cc.cassian.rrv.api.recipe.ReliableClientRecipe;
import cc.cassian.rrv.api.recipe.SlotPlacementDefinition;
import cc.cassian.rrv.common.extra.FluidStack;
import cc.cassian.rrv.common.recipe.inventory.SlotContent;
import mcjty.deepresonance.DeepResonance;
import mcjty.deepresonance.modules.core.CoreModule;
import mcjty.deepresonance.modules.machines.MachinesModule;
import mcjty.deepresonance.modules.machines.data.InfusingBonus;
import mcjty.deepresonance.modules.machines.data.InfusionBonusRegistry;
import mcjty.deepresonance.modules.machines.util.config.LaserConfig;
import mcjty.deepresonance.modules.machines.util.config.PurifierConfig;
import mcjty.deepresonance.modules.machines.util.config.SmelterConfig;
import mcjty.lib.compat.rrv.RrvCompatibility;
import mcjty.lib.compat.rrv.RrvRecipeType;
import mcjty.lib.varia.Tools;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class DeepResonanceRrvPlugin implements ReliableRecipeViewerClientPlugin {

    @Override
    public void onIntegrationInitialize() {
        if (!RrvCompatibility.isSupported()) {
            return;
        }
        ItemView.addClientRecipeProvider(recipes -> {
            var laser = type("laser", MachinesModule.LASER.block().get(), 74);
            InfusionBonusRegistry.getInfusingBonusMap().forEach((id, bonus) -> recipes.add(new MachineRecipe(laser,
                    Identifier.fromNamespaceAndPath(DeepResonance.MODID, "/laser/" + id.getNamespace() + "/" + id.getPath()),
                    List.of(SlotContent.of(Tools.getItem(id)), crystalLiquid(LaserConfig.CRYSTAL_LIQUID_PER_CATALYST.get())), List.of(),
                    List.of(Component.literal(LaserConfig.RCL_PER_CATALYST.get() + " mB RCL per catalyst"),
                            modifier("Purity", bonus.purityModifier()), modifier("Strength", bonus.strengthModifier()),
                            modifier("Efficiency", bonus.efficiencyModifier())))));

            var purifier = type("purifier", MachinesModule.PURIFIER.block().get(), 48);
            int purifierAmount = PurifierConfig.RCL_PER_PURIFY.get();
            recipes.add(new MachineRecipe(purifier, purifier.id().withPrefix("/"),
                    List.of(SlotContent.of(CoreModule.FILTER_MATERIAL_ITEM.get()), crystalLiquid(purifierAmount)),
                    List.of(SlotContent.of(CoreModule.SPENT_FILTER_ITEM.get()), crystalLiquid(purifierAmount)),
                    List.of(Component.literal("Purity: +25%"))));

            var smelter = type("smelter", MachinesModule.SMELTER.block().get(), 58);
            recipes.add(new MachineRecipe(smelter, smelter.id().withPrefix("/"),
                    List.of(SlotContent.of(CoreModule.RESONATING_ORE_DEEPSLATE.block().get(), CoreModule.RESONATING_ORE_END.block().get(),
                            CoreModule.RESONATING_ORE_NETHER.block().get(), CoreModule.RESONATING_ORE_STONE.block().get())),
                    List.of(crystalLiquid(SmelterConfig.RCL_PER_ORE.get())),
                    List.of(Component.literal("Tank below: 40% to 60% lava"),
                            Component.literal("Purity, strength, efficiency: 10%"))));
        });
    }

    private static RrvRecipeType type(String id, Block machine, int height) {
        return new RrvRecipeType(Identifier.fromNamespaceAndPath(DeepResonance.MODID, id), machine.getName(), 170, height, machine, List.of(machine));
    }

    private static SlotContent crystalLiquid(int amount) {
        return SlotContent.of(new FluidStack(CoreModule.LIQUID_CRYSTAL.get(), amount));
    }

    private static Component modifier(String label, InfusingBonus.Modifier modifier) {
        return Component.literal(label + ": " + modifier.bonus() + "% (" + modifier.maxOrMin() + ")");
    }

    private record MachineRecipe(RrvRecipeType type, Identifier id, List<SlotContent> ingredients,
                                 List<SlotContent> results, List<Component> details) implements ReliableClientRecipe {

        @Override
        public RrvRecipeType getType() {
            return type;
        }

        @Override
        public Identifier getId() {
            return id;
        }

        @Override
        public List<SlotContent> getIngredients() {
            return ingredients;
        }

        @Override
        public List<SlotContent> getResults() {
            return results;
        }

        @Override
        public boolean isVisualOnly() {
            return results.isEmpty();
        }

        @Override
        public void addSlots(SlotPlacementDefinition builder) {
            for (int i = 0; i < ingredients.size(); i++) {
                builder.addItemSlot(ingredients.get(i), 6 + i * 18, 6).addDefaultSlotBackground();
            }
            for (int i = 0; i < results.size(); i++) {
                builder.addItemSlot(results.get(i), 114 + i * 18, 6).addDefaultSlotBackground();
            }
        }

        @Override
        public void renderRecipe(RecipeScreenContext context) {
            if (!results.isEmpty()) {
                context.guiGraphics().text(context.font(), "→", 77, 10, 0xff404040);
            }
            for (int i = 0; i < details.size(); i++) {
                context.guiGraphics().text(context.font(), details.get(i), 6, 27 + i * 10, 0xff404040, false);
            }
        }
    }
}
