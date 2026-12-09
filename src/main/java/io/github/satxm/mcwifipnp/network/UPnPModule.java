package io.github.satxm.mcwifipnp.network;

import org.apache.logging.log4j.Logger;

import com.dosse.upnp.UPnP;

import io.github.satxm.mcwifipnp.Config;
import io.github.satxm.mcwifipnp.MCWiFiPnPUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public record UPnPModule(int port, String displayName) implements Runnable {
	private static final Logger LOGGER = MCWiFiPnPUnit.LOGGER;

	public static void startIfEnabled(MinecraftServer server, Config cfg) {
		if (!cfg.useUPnP) {
			((IUPnPProvider) server).setUPnPInstance(null);
			return;
		}

		UPnPModule instance = new UPnPModule(cfg.port, cfg.motd);
		((IUPnPProvider) server).setUPnPInstance(instance);
		new Thread(instance, "MCWiFiPnP_UPnP").start();
	}

	public static boolean has(MinecraftServer server) {
		return ((IUPnPProvider) server).getUPnPInstance() != null;
	}

	public static void stop(MinecraftServer server) {
		UPnPModule uPnPModule = ((IUPnPProvider) server).getUPnPInstance();
		if (uPnPModule != null) {
			uPnPModule.stop();
		}
		((IUPnPProvider) server).setUPnPInstance(null);
	}

	public void stop() {
		UPnP.closePortTCP(this.port);
		LOGGER.info("Stopped forwarding port " + this.port + ".");
	}

	@Override
	public void run() {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        ServerPlayer player = server.getPlayerList().getPlayer(server.getSingleplayerProfile().id());

		if (UPnP.isUPnPAvailable()) {
			if (UPnP.isMappedTCP(this.port)) {
                player.sendSystemMessage(Component.translatable("mcwifipnp.upnp.failed.mapped", this.port));
			} else if (UPnP.openPortTCP(this.port, this.displayName)) {
                player.sendSystemMessage(Component.translatable("mcwifipnp.upnp.success", this.port));
				LOGGER.info("Started forwarded port " + this.port + ".");
			} else {
                player.sendSystemMessage(Component.translatable("mcwifipnp.upnp.failed", this.port));
			}
		} else {
            player.sendSystemMessage(Component.translatable("mcwifipnp.upnp.failed.disabled", this.port));
		}
	}
}
