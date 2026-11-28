package net.phoenix.core.common.machine.multiblock.part.special;

import com.gregtechceu.gtceu.api.GTValues;
import com.gregtechceu.gtceu.api.blockentity.BlockEntityCreationInfo;
import com.gregtechceu.gtceu.api.machine.multiblock.MultiblockControllerMachine;

import net.minecraft.core.Direction;
import net.phoenix.core.common.machine.multiblock.Shield.ShieldTypes;
import net.phoenix.core.common.machine.multiblock.ShieldedMachine;
import net.phoenix.core.common.machine.multiblock.part.SensorHatchPartMachine;
import net.phoenix.core.common.machine.multiblock.part.ShieldRenderProperty;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public class ShieldSensorHatchPartMachine extends SensorHatchPartMachine {

    public ShieldSensorHatchPartMachine(BlockEntityCreationInfo holder) {
        super(holder, GTValues.HV);
    }

    @Override
    public int getOutputSignal(@Nullable Direction direction) {
        if (direction == getFrontFacing().getOpposite()) {
            ShieldedMachine controller = firstShielded();
            if (controller == null) return 0;
            ShieldTypes shield = controller.getShieldType();
            return (int) (15.0 * shield.shieldHealth / 1000.0);
        }
        return 0;
    }

    @Nullable
    private ShieldedMachine firstShielded() {
        for (var c : getControllers()) {
            if (c instanceof ShieldedMachine shielded) return shielded;
        }
        return null;
    }

    @Override
    public void updateSignal() {
        super.updateSignal();
        ShieldedMachine controller = firstShielded();
        setRenderShieldState(controller == null ? ShieldTypes.INACTIVE : controller.getShieldType());
    }

    private void setRenderShieldState(ShieldTypes type) {
        var oldRenderState = getRenderState();
        ShieldRenderProperty renderProp = switch (type) {
            case NORMAL -> ShieldRenderProperty.NORMAL;
            case INACTIVE -> ShieldRenderProperty.INACTIVE;
            case DECAYED -> ShieldRenderProperty.DECAYED;
        };
        var newRenderState = oldRenderState.setValue(ShieldRenderProperty.TYPE, renderProp);

        if (!Objects.equals(oldRenderState, newRenderState)) {
            setRenderState(newRenderState);
        }
    }

    @Override
    public void addedToController(@NotNull MultiblockControllerMachine controller, String substructureName) {
        super.addedToController(controller, substructureName);
        if (controller instanceof ShieldedMachine shielded) {
            setRenderShieldState(shielded.getShieldType());
        }
    }

    @Override
    public void removedFromController(@NotNull MultiblockControllerMachine controller) {
        super.removedFromController(controller);
        setRenderShieldState(ShieldTypes.INACTIVE);
    }
}
