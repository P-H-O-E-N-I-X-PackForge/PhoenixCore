package net.phoenix.core.integration.gregpacks.common.energy;

import com.gregtechceu.gtceu.api.capability.IEnergyContainer;

import net.minecraft.core.Direction;
import net.phoenix.core.integration.gregpacks.common.block.OmniPackBlockEntity;
import net.phoenix.core.integration.gregpacks.common.item.OmniPackTier;
import net.phoenix.core.integration.gregpacks.common.upgrade.UpgradeEffects;

public class OmniPackGTEnergyContainer implements IEnergyContainer {

    private static final long MAX_VOLTAGE = Long.MAX_VALUE / 2;
    private static final long INPUT_AMPS = 2L;

    private final OmniPackBlockEntity be;
    private final OmniPackTier tier;

    public OmniPackGTEnergyContainer(OmniPackBlockEntity be, OmniPackTier tier) {
        this.be = be;
        this.tier = tier;
    }

    @Override
    public long acceptEnergyFromNetwork(Direction side, long voltage, long amperage) {
        long toAdd = voltage * amperage;
        long space = getEnergyCapacity() - be.getStoredEU();
        if (space <= 0 || toAdd <= 0) return 0L;

        long actualAdd = Math.min(toAdd, space);
        long ampsUsed = Math.min((long) Math.ceil((double) actualAdd / voltage), amperage);

        be.setStoredEUDirect(be.getStoredEU() + ampsUsed * voltage);
        return ampsUsed;
    }

    @Override
    public boolean inputsEnergy(Direction side) {
        return true;
    }

    @Override
    public boolean outputsEnergy(Direction side) {
        return false;
    }

    @Override
    public long changeEnergy(long differenceAmount) {
        long stored = be.getStoredEU();
        long newValue = Math.max(0, Math.min(getEnergyCapacity(), stored + differenceAmount));
        be.setStoredEUDirect(newValue);
        return newValue - stored;
    }

    @Override
    public long getEnergyStored() {
        return be.getStoredEU();
    }

    @Override
    public long getEnergyCapacity() {
        return new UpgradeEffects(tier, be.getUpgradeInventory()).totalEnergyStorage;
    }

    @Override
    public long getInputVoltage() {
        return MAX_VOLTAGE;
    }

    @Override
    public long getInputAmperage() {
        return INPUT_AMPS;
    }

    @Override
    public long getOutputVoltage() {
        return 0L;
    }

    @Override
    public long getOutputAmperage() {
        return 0L;
    }
}
