package io.github.jiku0123.nethercoords;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/**
 * Mod Menu のエントリポイント。
 * Mod Menu の mod 一覧から、この mod の設定画面を開けるようにする。
 * Mod Menu が入っていないときは読み込まれないので、Mod Menu は必須ではない。
 */
public class NetherCoordsModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return NetherCoordsConfigScreen::new;
	}
}
