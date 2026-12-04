package mcjty.deepresonance.modules.tank.util;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.lang.ref.WeakReference;

public class DualTankHook {

    private final WeakReference<BlockEntity> tile;
    private final Direction dir1;
    private final Direction dir2;
    private boolean allowDuplicates;
    private int timeout;
    private int timeCounter;
    private BlockEntity tank1Block;
    private BlockEntity tank2Block;
    private LazyOptional<IFluidHandler> tank1 = LazyOptional.empty();
    private LazyOptional<IFluidHandler> tank2 = LazyOptional.empty();

    public DualTankHook(BlockEntity tile, Direction dir1, Direction dir2) {
        this.tile = new WeakReference<>(tile);
        this.dir1 = dir1;
        this.dir2 = dir2;
    }

    /**
     * Allows the 2 tanks to be the same tank (in case of multiblocks)
     */
    public DualTankHook allowDuplicates() {
        this.allowDuplicates = true;
        return this;
    }

    /**
     * Sets a timeout for retrying unavailable fluid capabilities.
     *
     * @param timeout The timeout (in the number of {@link DualTankHook#checkTanks()} calls)
     */
    public DualTankHook setTimeout(int timeout) {
        this.timeout = timeout;
        return this;
    }

    public IFluidHandler getTank1() {
        return tank1.orElse(null);
    }

    public IFluidHandler getTank2() {
        return tank2.orElse(null);
    }

    public boolean tank1Present() {
        return tank1.isPresent();
    }

    public boolean tank2Present() {
        return tank2.isPresent();
    }

    public boolean checkTankContents(Fluid fluid1, Fluid fluid2) {
        if (!checkTanks()) {
            return false;
        }
        if (fluid1 != null && getTank1().getFluidInTank(0).getFluid() != fluid1) {
            return false;
        }
        return fluid2 == null || getTank2().getFluidInTank(0).getFluid() == fluid2;
    }

    public boolean checkTanks() {
        BlockEntity be = this.tile.get();
        if (be == null) {
            throw new IllegalStateException();
        }
        Level world = be.getLevel();
        BlockPos pos = be.getBlockPos();
        // A replaced block can leave its old capability usable even though it no longer occupies this position.
        BlockEntity input = world.getBlockEntity(pos.relative(dir1));
        if (input != tank1Block) {
            tank1Block = input;
            tank1 = LazyOptional.empty();
            timeCounter = 0;
        }
        BlockEntity output = world.getBlockEntity(pos.relative(dir2));
        if (output != tank2Block) {
            tank2Block = output;
            tank2 = LazyOptional.empty();
            timeCounter = 0;
        }

        boolean needsInput = !tank1Present();
        boolean needsOutput = !tank2Present();
        if (!needsInput && !needsOutput) {
            return true;
        }
        if (timeCounter > 0) {
            timeCounter--;
            return false;
        }
        timeCounter = timeout;
        if (needsInput) {
            tank1 = findTank(input, dir1);
        }
        if (!tank1Present()) {
            return false;
        }
        if (needsOutput) {
            tank2 = findTank(output, dir2);
        }
        if (!tank2Present()) {
            return false;
        }
        if (!allowDuplicates && getTank1().equals(getTank2())) {
            if (needsOutput) {
                tank2 = LazyOptional.empty();
            } else {
                tank1 = LazyOptional.empty();
            }
            return false;
        }
        return true;
    }

    private static LazyOptional<IFluidHandler> findTank(BlockEntity tank, Direction direction) {
        return tank == null ? LazyOptional.empty() : tank.getCapability(ForgeCapabilities.FLUID_HANDLER, direction.getOpposite());
    }
}
