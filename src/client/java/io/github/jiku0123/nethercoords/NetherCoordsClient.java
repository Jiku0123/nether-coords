package io.github.jiku0123.nethercoords;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

/**
 * クライアント側のエントリポイント。
 * HUD 要素と、表示切り替え・設定画面を開くキーを登録する。
 */
public class NetherCoordsClient implements ClientModInitializer {
	public static final String MOD_ID = "nethercoords";

	private static boolean hudVisible = true;

	@Override
	public void onInitializeClient() {
		NetherCoordsConfig.load();

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
		KeyMapping toggleKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.nethercoords.toggle",
				InputConstants.Type.KEYBOARD,
				InputConstants.KEY_N,
				category
		));
		// 設定画面を開くキーは初期状態では割り当てない（操作設定で任意に割り当てる）
		KeyMapping configKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
				"key.nethercoords.config",
				InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(),
				category
		));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			NetherCoordsConfig.tick();

			while (configKey.consumeClick()) {
				client.setScreenAndShow(new NetherCoordsConfigScreen(null));
			}

			while (toggleKey.consumeClick()) {
				hudVisible = !hudVisible;

				if (client.player != null) {
					client.player.sendOverlayMessage(Component.translatable(
							hudVisible ? "message.nethercoords.shown" : "message.nethercoords.hidden"));
				}
			}
		});

		// チャットより下のレイヤーに描画する（チャット欄が座標表示を隠せるように）
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath(MOD_ID, "coords"),
				CoordsHud::extractRenderState
		);
	}

	public static boolean isHudVisible() {
		return hudVisible;
	}
}
