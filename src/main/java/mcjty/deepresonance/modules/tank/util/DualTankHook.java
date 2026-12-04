package mcjty.deepresonance.modules.tank.util;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;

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
    private ResourceHandler<FluidResource> tank1;
    private ResourceHandler<FluidResource> tank2;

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

    public ResourceHandler<FluidResource> getTank1() {
        return tank1;
    }

    public ResourceHandler<FluidResource> getTank2() {
        return tank2;
    }

    public boolean tank1Present() {
        return tank1 != null;
    }

    public boolean tank2Present() {
        return tank2 != null;
    }

    public boolean checkTankContents(Fluid fluid1, Fluid fluid2) {
        if (!checkTanks()) {
            return false;
        }
        if (fluid1 != null && TankTransfers.contents(getTank1()).getFluid() != fluid1) {
            return false;
        }
        return fluid2 == null || TankTransfers.contents(getTank2()).getFluid() == fluid2;
    }

    public boolean checkTanks() {
        BlockEntity machine = tile.get();
        if (machine == null) {
            throw new IllegalStateException();
        }
        Level world = machine.getLevel();
        BlockPos pos = machine.getBlockPos();
        BlockEntity input = world.getBlockEntity(pos.relative(dir1));
        BlockEntity output = world.getBlockEntity(pos.relative(dir2));
        if (input != tank1Block || output != tank2Block) {
            tank1Block = input;
            tank2Block = output;
            timeCounter = 0;
        }
        if (timeCounter > 0) {
            timeCounter--;
            // A purifier can finish a batch while it waits for an input tank.
            if (tank2Present()) {
                tank2 = findTank(world, output, dir2.getOpposite());
            }
            return false;
        }

        // A removed tank can still accept fluid through a previously obtained handler.
        tank1 = findTank(world, input, dir1.getOpposite());
        tank2 = findTank(world, output, dir2.getOpposite());
        if (!tank1Present() || !tank2Present()) {
            timeCounter = timeout;
            return false;
        }
        if (!allowDuplicates && tank1.equals(tank2)) {
            tank2 = null;
            timeCounter = timeout;
            return false;
        }
        return true;
    }

    private static ResourceHandler<FluidResource> findTank(Level world, BlockEntity tank, Direction side) {
        return tank == null ? null : world.getCapability(Capabilities.Fluid.BLOCK, tank.getBlockPos(), tank.getBlockState(), tank, side);
    }
}
