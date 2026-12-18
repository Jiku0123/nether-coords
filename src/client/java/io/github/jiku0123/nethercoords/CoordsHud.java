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
 * 画面左上にオーバーワールド座標と対応するネザー座標を描画する HUD 要素。
 */
public final class CoordsHud {
	/** オーバーワールド : ネザー = 8 : 1 */
	private static final double NETHER_SCALE = 8.0;

	private static final int MARGIN = 4;
	private static final int PADDING = 3;
	private static final int LINE_SPACING = 2;

	private static final int BACKGROUND_COLOR = 0x90000000;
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

		List<Line> lines = buildLines(player, mc.level.dimension());
		Font font = mc.font;

		int width = 0;
		for (Line line : lines) {
			width = Math.max(width, font.width(line.text()));
		}
		int height = lines.size() * font.lineHeight + (lines.size() - 1) * LINE_SPACING;

		int x = MARGIN;
		int y = MARGIN;
		graphics.fill(x, y, x + width + PADDING * 2, y + height + PADDING * 2, BACKGROUND_COLOR);

		int textY = y + PADDING;
		for (Line line : lines) {
			graphics.text(font, line.text(), x + PADDING, textY, line.color(), true);
			textY += font.lineHeight + LINE_SPACING;
		}
	}

	private static List<Line> buildLines(LocalPlayer player, ResourceKey<Level> dimension) {
		double px = player.getX();
		double pz = player.getZ();
		int y = player.getBlockY();
		List<Line> lines = new ArrayList<>(2);

		if (dimension == Level.OVERWORLD) {
			lines.add(new Line(coords("hud.nethercoords.overworld", floor(px), y, floor(pz)), OVERWORLD_COLOR));
			lines.add(new Line(coords("hud.nethercoords.nether",
					floor(px / NETHER_SCALE), y, floor(pz / NETHER_SCALE)), DIM_COLOR));
		} else if (dimension == Level.NETHER) {
			lines.add(new Line(coords("hud.nethercoords.overworld",
					floor(px * NETHER_SCALE), y, floor(pz * NETHER_SCALE)), DIM_COLOR));
			lines.add(new Line(coords("hud.nethercoords.nether", floor(px), y, floor(pz)), NETHER_COLOR));
		} else {
			// ジ・エンドなど、ネザーと対応しない次元では現在の座標だけを表示する
			lines.add(new Line(coords("hud.nethercoords.current", floor(px), y, floor(pz)), OTHER_COLOR));
		}

		return lines;
	}

	private static Component coords(String key, int x, int y, int z) {
		return Component.translatable(key, x, y, z);
	}

	private static int floor(double value) {
		return (int) Math.floor(value);
	}

	private record Line(Component text, int color) {
	}
}
