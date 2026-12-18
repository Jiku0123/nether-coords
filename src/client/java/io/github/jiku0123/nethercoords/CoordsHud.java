package io.github.jiku0123.nethercoords;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * 設定された位置にオーバーワールド座標と対応するネザー座標を描画する HUD 要素。
 */
public final class CoordsHud {
	/** オーバーワールド : ネザー = 8 : 1 */
	private static final double NETHER_SCALE = 8.0;

	private static final int PADDING = 3;
	private static final int LINE_SPACING = 2;

	private static final int OVERWORLD_COLOR = 0xFF55FF55; // 緑
	private static final int NETHER_COLOR = 0xFFFF5555;    // 赤
	private static final int OTHER_COLOR = 0xFFFFFFFF;     // 白
	private static final int DIM_COLOR = 0xFFAAAAAA;       // 現在いない次元は灰色で表示

	private CoordsHud() {
	}

	public static void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (!NetherCoordsClient.isHudVisible()) return;

		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.gui.hud.isHidden()) return;

		NetherCoordsConfig.Data config = NetherCoordsConfig.get();
		List<Line> lines = buildLines(player, mc.level.dimension(), config);
		Font font = mc.font;

		int width = 0;
		for (Line line : lines) {
			width = Math.max(width, font.width(line.text()));
		}
		int height = lines.size() * font.lineHeight + (lines.size() - 1) * LINE_SPACING;

		int boxWidth = width + PADDING * 2;
		int boxHeight = height + PADDING * 2;
		int x = computeX(config, graphics.guiWidth(), boxWidth);
		int y = computeY(config, graphics.guiHeight(), boxHeight);
		if (config.backgroundArgb() != 0) {
			graphics.fill(x, y, x + boxWidth, y + boxHeight, config.backgroundArgb());
		}

		int textY = y + PADDING;
		for (Line line : lines) {
			graphics.text(font, line.text(), x + PADDING, textY, line.color(), true);
			textY += font.lineHeight + LINE_SPACING;
		}
	}

	/** 基準位置と offsetX から左端の X 座標を求める。右寄せのときは右端から offsetX だけ内側に置く。 */
	private static int computeX(NetherCoordsConfig.Data config, int screenWidth, int boxWidth) {
		int x = switch (config.anchor) {
			case TOP_LEFT, MIDDLE_LEFT, BOTTOM_LEFT -> config.offsetX;
			case TOP_CENTER, BOTTOM_CENTER -> (screenWidth - boxWidth) / 2 + config.offsetX;
			case TOP_RIGHT, MIDDLE_RIGHT, BOTTOM_RIGHT -> screenWidth - boxWidth - config.offsetX;
		};
		return clamp(x, screenWidth - boxWidth);
	}

	/** 基準位置と offsetY から上端の Y 座標を求める。下寄せのときは下端から offsetY だけ内側に置く。 */
	private static int computeY(NetherCoordsConfig.Data config, int screenHeight, int boxHeight) {
		int y = switch (config.anchor) {
			case TOP_LEFT, TOP_CENTER, TOP_RIGHT -> config.offsetY;
			case MIDDLE_LEFT, MIDDLE_RIGHT -> (screenHeight - boxHeight) / 2 + config.offsetY;
			case BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT -> screenHeight - boxHeight - config.offsetY;
		};
		return clamp(y, screenHeight - boxHeight);
	}

	/** 画面外にはみ出さないようにする */
	private static int clamp(int value, int max) {
		return Math.max(0, Math.min(value, Math.max(0, max)));
	}

	private static List<Line> buildLines(LocalPlayer player, ResourceKey<Level> dimension, NetherCoordsConfig.Data config) {
		double px = player.getX();
		double pz = player.getZ();
		int y = player.getBlockY();
		List<Line> lines = new ArrayList<>(2);

		if (dimension == Level.OVERWORLD) {
			lines.add(new Line(coords(config, "hud.nethercoords.overworld", floor(px), y, floor(pz)), OVERWORLD_COLOR));
			lines.add(new Line(coords(config, "hud.nethercoords.nether",
					floor(px / NETHER_SCALE), y, floor(pz / NETHER_SCALE)), DIM_COLOR));
		} else if (dimension == Level.NETHER) {
			lines.add(new Line(coords(config, "hud.nethercoords.overworld",
					floor(px * NETHER_SCALE), y, floor(pz * NETHER_SCALE)), DIM_COLOR));
			lines.add(new Line(coords(config, "hud.nethercoords.nether", floor(px), y, floor(pz)), NETHER_COLOR));
		} else {
			// ジ・エンドなど、ネザーと対応しない次元では現在の座標だけを表示する
			lines.add(new Line(coords(config, "hud.nethercoords.current", floor(px), y, floor(pz)), OTHER_COLOR));
		}

		return lines;
	}

	/** 見出しは行の色、X・Y・Z の数値は設定の色で表示する */
	private static Component coords(NetherCoordsConfig.Data config, String key, int x, int y, int z) {
		return Component.translatable(key,
				Component.literal(Integer.toString(x)).withColor(config.xRgb()),
				Component.literal(Integer.toString(y)).withColor(config.yRgb()),
				Component.literal(Integer.toString(z)).withColor(config.zRgb()));
	}

	private static int floor(double value) {
		return (int) Math.floor(value);
	}

	private record Line(Component text, int color) {
	}
}
