package net.phoenix.core.integration.gregpacks.common.fluid;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import org.jetbrains.annotations.NotNull;

public abstract class OmniPackFluidStorage implements IFluidHandler {

    protected abstract @NotNull FluidStack readFluid();

    protected abstract void writeFluid(@NotNull FluidStack stack);

    protected abstract int capacity();

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public @NotNull FluidStack getFluidInTank(int tank) {
        return readFluid();
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity();
    }

    @Override
    public boolean isFluidValid(int tank, @NotNull FluidStack stack) {
        FluidStack current = readFluid();
        return current.isEmpty() || FluidStack.isSameFluidSameComponents(current, stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty()) return 0;

        FluidStack current = readFluid();
        if (!current.isEmpty() && !FluidStack.isSameFluidSameComponents(current, resource)) return 0;

        int filled = Math.min(capacity() - current.getAmount(), resource.getAmount());
        if (filled <= 0) return 0;

        if (action.execute()) writeFluid(resource.copyWithAmount(current.getAmount() + filled));
        return filled;
    }

    @Override
    public @NotNull FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(resource, readFluid())) {
            return FluidStack.EMPTY;
        }
        return drain(resource.getAmount(), action);
    }

    @Override
    public @NotNull FluidStack drain(int maxDrain, FluidAction action) {
        FluidStack current = readFluid();
        if (current.isEmpty() || maxDrain <= 0) return FluidStack.EMPTY;

        int drained = Math.min(current.getAmount(), maxDrain);
        FluidStack result = current.copyWithAmount(drained);

        if (action.execute()) {
            int remaining = current.getAmount() - drained;
            writeFluid(remaining <= 0 ? FluidStack.EMPTY : current.copyWithAmount(remaining));
        }
        return result;
    }
}
