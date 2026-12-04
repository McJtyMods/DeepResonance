package mcjty.deepresonance.modules.generator.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import mcjty.deepresonance.modules.generator.GeneratorModule;
import mcjty.deepresonance.modules.generator.data.DRGeneratorNetwork;
import mcjty.deepresonance.modules.generator.data.GeneratorBlob;
import mcjty.deepresonance.modules.generator.sound.GeneratorSoundController;
import mcjty.deepresonance.modules.generator.util.GeneratorConfig;
import mcjty.lib.multiblock.MultiblockDriver;
import mcjty.lib.multiblock.MultiblockSupport;
import mcjty.lib.tileentity.TickingTileEntity;
import mcjty.lib.varia.Broadcaster;
import mcjty.lib.varia.OrientationTools;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;

import java.util.HashSet;
import java.util.Set;

public class GeneratorControllerTileEntity extends TickingTileEntity {

    private int startup = 0;
    private int shutdown = 0;
    private boolean active = false;

    // Client-only for sound
    enum PlayingSound {
        NONE,
        STARTUP,
        ACTIVE,
        SHUTDOWN
    }
    private PlayingSound clientSound = PlayingSound.NONE;

    public GeneratorControllerTileEntity(BlockPos pos, BlockState state) {
        super(GeneratorModule.TYPE_GENERATOR_CONTROLLER.get(), pos, state);
    }

    @Override
    public void onDataPacket(Connection net, ValueInput input) {
        boolean working = isPowered();
        super.onDataPacket(net, input);

        if (level.isClientSide()) {
            // If needed send a render update.
            if (isPowered() != working) {
                BlockState state = getBlockState();
                level.sendBlockUpdated(worldPosition, state, state, Block.UPDATE_ALL);
            }
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level.isClientSide()) {
            stopSounds();
        }
    }

    @Override
    protected void tickServer() {
        boolean active1 = powerLevel > 0;
        boolean running = false;

        // @todo optimize this?
        boolean dirty = false;
        Set<Integer> networks = new HashSet<>();
        for (Direction direction : OrientationTools.DIRECTION_VALUES) {
            BlockPos newC = getBlockPos().relative(direction);
            if (level.getBlockEntity(newC) instanceof GeneratorPartTileEntity generatorTileEntity) {
                int networkId = generatorTileEntity.getMultiblockId();
                if (networkId != -1 && networks.add(networkId)) {
                    GeneratorBlob network = generatorTileEntity.getBlob();
                    if (active1) {
                        // Only activate with sufficient energy collectors.
                        int countCollectors = getCollectorBlocks(networkId, network, newC);
                        if (countCollectors == 1) {
                            if (handleActivate(networkId, newC)) {
                                dirty = true;
                            }
                        } else {
                            if (countCollectors < 1) {
                                Broadcaster.broadcast(level, getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(), "There is no energy collector on this generator!", 100);
                            } else {
                                Broadcaster.broadcast(level, getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(), "There are too many energy collectors on this generator!!", 100);
                            }
                            if (handleDeactivate(networkId, newC)) {
                                dirty = true;
                            }
                        }
                    } else {
                        if (handleDeactivate(networkId, newC)) {
                            dirty = true;
                        }
                    }
                    running |= network.isActive();
                }
            }
        }
        BlockState state = getBlockState();
        if (state.getValue(BlockStateProperties.POWERED) != running) {
            level.setBlock(worldPosition, state.setValue(BlockStateProperties.POWERED, running), Block.UPDATE_CLIENTS);
        }
        if (networks.isEmpty()) {
            shutdown = 0;
        }
        if (dirty) {
            DRGeneratorNetwork generatorNetwork = DRGeneratorNetwork.getNetwork(level);
            generatorNetwork.save();
        }

        PlayingSound newsound = getPlayingSound();
        if (newsound != clientSound) {
            clientSound = newsound;
            markDirtyClient();
        }
    }

    @Override
    protected void tickClient() {
        if (GeneratorConfig.BASE_GENERATOR_VOLUME.get() < 0.01f) {
            // No sounds.
            return;
        }
        switch (clientSound) {
            case NONE:
                stopSounds();
                break;
            case STARTUP:
                if (!GeneratorSoundController.isStartupPlaying(level, worldPosition)) {
                    GeneratorSoundController.playStartup(level, worldPosition);
                }
                break;
            case ACTIVE:
                if (!GeneratorSoundController.isLoopPlaying(level, worldPosition)) {
                    GeneratorSoundController.playLoop(level, worldPosition);
                }
                break;
            case SHUTDOWN:
                if (!GeneratorSoundController.isShutdownPlaying(level, worldPosition)) {
                    GeneratorSoundController.playShutdown(level, worldPosition);
                }
                break;
        }
    }

    private PlayingSound getPlayingSound() {
        if (startup != 0) {
            return PlayingSound.STARTUP;
        } else if (shutdown != 0) {
            return PlayingSound.SHUTDOWN;
        } else if (active) {
            return PlayingSound.ACTIVE;
        } else {
            return PlayingSound.NONE;
        }
    }

    private void stopSounds() {
        GeneratorSoundController.stopSound(level, getBlockPos());
    }

    private MultiblockDriver<GeneratorBlob> getDriver() {
        return DRGeneratorNetwork.getNetwork(level).getDriver();
    }

    private int getCollectorBlocks(int id, GeneratorBlob network, BlockPos p) {
        if (network.getCollectorBlocks() <= 0) {
            Set<BlockPos> positions = MultiblockSupport.findMultiblock(level, p, getDriver());
            int cnt = 0;
            for (BlockPos pos : positions) {
                if (level.getBlockEntity(pos.above()) instanceof EnergyCollectorTileEntity) {
                    cnt++;
                }
            }
            int finalCnt = cnt;
            getDriver().modify(id, holder -> holder.getMb().setCollectorBlocks(finalCnt));
        }
        return network.getCollectorBlocks();
    }

    private boolean handleActivate(int id, BlockPos coordinate) {
        DRGeneratorNetwork generatorNetwork = DRGeneratorNetwork.getNetwork(level);
        GeneratorBlob network = generatorNetwork.getOrCreateBlob(id);
        if (network.isActive() && network.getShutdownCounter() == 0) {
            return false; // Nothing to do.
        }
        startup = network.getStartupCounter();
        if (startup == 0) {
            startup = GeneratorConfig.STARTUP_TIME.get();
        }
        startup--;
        if (startup <= 0) {
            startup = 0;
            GeneratorPartTileEntity generatorTileEntity = (GeneratorPartTileEntity) level.getBlockEntity(coordinate);
            generatorTileEntity.activate(true);
        }
        active = network.isActive();
        shutdown = 0;
        network.setShutdownCounter(0);
        network.setStartupCounter(startup);
        setChanged();
        return true;
    }

    private boolean handleDeactivate(int id, BlockPos coordinate) {
        DRGeneratorNetwork generatorNetwork = DRGeneratorNetwork.getNetwork(level);
        GeneratorBlob network = generatorNetwork.getOrCreateBlob(id);
        if ((!network.isActive()) && network.getShutdownCounter() == 0 && network.getStartupCounter() == 0) {
            if (network.getShutdownCounter() != shutdown || network.getStartupCounter() != startup || (network.isActive() != active)) {
                shutdown = network.getShutdownCounter();
                startup = network.getStartupCounter();
                active = network.isActive();
                setChanged();
            }
            return false;   // Nothing to do.
        }

        shutdown = network.getShutdownCounter();
        if (network.isActive() || network.getStartupCounter() != 0) {
            shutdown = GeneratorConfig.SHUTDOWN_TIME.get();
            GeneratorPartTileEntity generatorTileEntity = (GeneratorPartTileEntity) level.getBlockEntity(coordinate);
            generatorTileEntity.activate(false);
        }
        shutdown--;
        if (shutdown <= 0) {
            shutdown = 0;
        }
        startup = 0;
        active = network.isActive();
        network.setStartupCounter(0);
        network.setShutdownCounter(shutdown);
        setChanged();

        return true;
    }

    @Override
    public void setPowerInput(int powered) {
        boolean changed = powerLevel != powered;
        super.setPowerInput(powered);
        if (changed) {
            setChanged();
        }
    }

    public boolean isPowered() {
        return powerLevel > 0;
    }

    @Override
    protected boolean needsRedstoneMode() {
        return true;
    }

    @Override
    public void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tagCompound = new CompoundTag();
        tagCompound.putInt("startup", startup);
        tagCompound.putInt("shutdown", shutdown);
        tagCompound.putBoolean("active", active);
        tagCompound.putInt("playingSound", clientSound.ordinal());
        output.store(MapCodec.assumeMapUnsafe(CompoundTag.CODEC), tagCompound);
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        CompoundTag tagCompound = input.read(MapCodec.assumeMapUnsafe(CompoundTag.CODEC)).orElseGet(CompoundTag::new);
        startup = tagCompound.getIntOr("startup", 0);
        shutdown = tagCompound.getIntOr("shutdown", 0);
        active = tagCompound.getBooleanOr("active", false);
        clientSound = PlayingSound.values()[tagCompound.getIntOr("playingSound", 0)];
    }

    @Override
    public void saveClientDataToNBT(CompoundTag tagCompound, HolderLookup.Provider provider) {
        tagCompound.putInt("playingSound", clientSound.ordinal());
    }

    @Override
    public void loadClientDataFromNBT(CompoundTag tagCompound, HolderLookup.Provider provider) {
        clientSound = PlayingSound.values()[tagCompound.getIntOr("playingSound", 0)];
    }
}
