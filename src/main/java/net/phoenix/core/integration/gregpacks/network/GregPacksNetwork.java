package net.phoenix.core.integration.gregpacks.network;

import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@SuppressWarnings("all")
public class GregPacksNetwork {

    public static void register(PayloadRegistrar registrar) {
        registrar.playToServer(CPacketOpenOmniPack.TYPE, CPacketOpenOmniPack.STREAM_CODEC, CPacketOpenOmniPack::handle);

        registrar.playToServer(CPacketFluidInteract.TYPE, CPacketFluidInteract.STREAM_CODEC,
                CPacketFluidInteract::handle);

        registrar.playToServer(CPacketPackAction.TYPE, CPacketPackAction.STREAM_CODEC,
                CPacketPackAction::handle);

        registrar.playToServer(CPacketMagnetConfig.TYPE, CPacketMagnetConfig.STREAM_CODEC,
                CPacketMagnetConfig::handle);

        registrar.playToServer(CPacketJetpackConfig.TYPE, CPacketJetpackConfig.STREAM_CODEC,
                CPacketJetpackConfig::handle);

        registrar.playToServer(CPacketFeedingConfig.TYPE, CPacketFeedingConfig.STREAM_CODEC,
                CPacketFeedingConfig::handle);

        registrar.playToServer(CPacketVoidConfig.TYPE, CPacketVoidConfig.STREAM_CODEC, CPacketVoidConfig::handle);

        registrar.playToServer(CPacketToolbeltSwap.TYPE, CPacketToolbeltSwap.STREAM_CODEC,
                CPacketToolbeltSwap::handle);

        registrar.playToServer(CPacketToolbeltConfig.TYPE, CPacketToolbeltConfig.STREAM_CODEC,
                CPacketToolbeltConfig::handle);

        registrar.playToServer(CPacketJetpackControl.TYPE, CPacketJetpackControl.STREAM_CODEC,
                CPacketJetpackControl::handle);

        registrar.playToServer(CPacketPackTopUp.TYPE, CPacketPackTopUp.STREAM_CODEC, CPacketPackTopUp::handle);

        registrar.playToClient(SPacketPackTopUp.TYPE, SPacketPackTopUp.STREAM_CODEC, SPacketPackTopUp::handle);

        registrar.playToClient(SPacketFluidSync.TYPE, SPacketFluidSync.STREAM_CODEC, SPacketFluidSync::handle);

        registrar.playToClient(SPacketJetpackThrust.TYPE, SPacketJetpackThrust.STREAM_CODEC,
                SPacketJetpackThrust::handle);

        registrar.playToClient(net.phoenix.core.integration.drone.network.S2CDroneOverlayPacket.TYPE,
                net.phoenix.core.integration.drone.network.S2CDroneOverlayPacket.STREAM_CODEC,
                net.phoenix.core.integration.drone.network.S2CDroneOverlayPacket::handle);

        registrar.playToClient(net.phoenix.core.integration.drone.network.S2CDroneFleetPacket.TYPE,
                net.phoenix.core.integration.drone.network.S2CDroneFleetPacket.STREAM_CODEC,
                net.phoenix.core.integration.drone.network.S2CDroneFleetPacket::handle);

        registrar.playToClient(net.phoenix.core.integration.drone.network.S2CDroneAlertPacket.TYPE,
                net.phoenix.core.integration.drone.network.S2CDroneAlertPacket.STREAM_CODEC,
                net.phoenix.core.integration.drone.network.S2CDroneAlertPacket::handle);

        registrar.playToClient(net.phoenix.core.integration.drone.network.S2CDroneSearchPacket.TYPE,
                net.phoenix.core.integration.drone.network.S2CDroneSearchPacket.STREAM_CODEC,
                net.phoenix.core.integration.drone.network.S2CDroneSearchPacket::handle);

        registrar.playToServer(CPacketKeyState.TYPE, CPacketKeyState.STREAM_CODEC, CPacketKeyState::handle);
    }
}
