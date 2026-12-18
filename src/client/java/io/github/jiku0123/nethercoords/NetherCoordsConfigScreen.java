package io.github.jiku0123.nethercoords;

import java.util.function.Consumer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * ゲーム内で HUD の設定を変更する画面。
 * 変更はすぐに HUD に反映され（プレビュー）、「完了」で保存、「キャンセル」や Esc で元に戻す。
 */
public class NetherCoordsConfigScreen extends Screen {
	private static final int ROW_HEIGHT = 24;
	private static final int LABEL_WIDTH = 110;
	private static final int WIDGET_WIDTH = 150;
	private static final int WIDGET_HEIGHT = 20;
	private static final int PANEL_PADDING = 8;
	private static final int PANEL_COLOR = 0xC0101010;
	private static final int LABEL_COLOR = 0xFFFFFFFF;
	private static final int INVALID_TEXT_COLOR = 0xFF808080;
	private static final int OFFSET_LIMIT = 10000;

	private static final Component[] ROW_LABELS = {
			Component.translatable("config.nethercoords.anchor"),
			Component.translatable("config.nethercoords.offset_x"),
			Component.translatable("config.nethercoords.offset_y"),
			Component.translatable("config.nethercoords.background_opacity"),
			Component.translatable("config.nethercoords.x_color"),
			Component.translatable("config.nethercoords.y_color"),
			Component.translatable("config.nethercoords.z_color")
	};

	private final Screen parent;
	private final NetherCoordsConfig.Data original;
	private NetherCoordsConfig.Data working;
	private boolean saved;

	public NetherCoordsConfigScreen(Screen parent) {
		super(Component.translatable("config.nethercoords.title"));
		this.parent = parent;
		this.original = NetherCoordsConfig.get().copy();
		this.working = original.copy();
	}

	@Override
	protected void init() {
		NetherCoordsConfig.setEditing(true);

		int widgetX = widgetX();
		int y = firstRowY();

		addRenderableWidget(CycleButton.builder(
						(NetherCoordsConfig.Anchor anchor) -> Component.translatable(
								"config.nethercoords.anchor." + anchor.name().toLowerCase(java.util.Locale.ROOT)),
						working.anchor)
				.withValues(NetherCoordsConfig.Anchor.values())
				.displayOnlyValue()
				.create(widgetX, y, WIDGET_WIDTH, WIDGET_HEIGHT, ROW_LABELS[0], (button, value) -> {
					working.anchor = value;
					preview();
				}));
		y += ROW_HEIGHT;

		addIntBox(widgetX, y, ROW_LABELS[1], working.offsetX, value -> working.offsetX = value);
		y += ROW_HEIGHT;

		addIntBox(widgetX, y, ROW_LABELS[2], working.offsetY, value -> working.offsetY = value);
		y += ROW_HEIGHT;

		addRenderableWidget(new OpacitySlider(widgetX, y, working.backgroundOpacity));
		y += ROW_HEIGHT;

		addColorBox(widgetX, y, ROW_LABELS[4], working.xColor, value -> working.xColor = value);
		y += ROW_HEIGHT;

		addColorBox(widgetX, y, ROW_LABELS[5], working.yColor, value -> working.yColor = value);
		y += ROW_HEIGHT;

		addColorBox(widgetX, y, ROW_LABELS[6], working.zColor, value -> working.zColor = value);
		y += ROW_HEIGHT + 6;

		int buttonWidth = (LABEL_WIDTH + WIDGET_WIDTH - 8) / 3;
		int buttonX = labelX();
		addRenderableWidget(Button.builder(Component.translatable("config.nethercoords.reset"), button -> {
			working = NetherCoordsConfig.defaults();
			preview();
			rebuildWidgets();
		}).bounds(buttonX, y, buttonWidth, WIDGET_HEIGHT).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
				.bounds(buttonX + buttonWidth + 4, y, buttonWidth, WIDGET_HEIGHT).build());
		addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> {
			NetherCoordsConfig.set(working.copy());
			NetherCoordsConfig.saveCurrent();
			saved = true;
			onClose();
		}).bounds(buttonX + (buttonWidth + 4) * 2, y, buttonWidth, WIDGET_HEIGHT).build());
	}

	private void addIntBox(int x, int y, Component label, int initial, Consumer<Integer> setter) {
		EditBox box = new EditBox(font, x, y, WIDGET_WIDTH, WIDGET_HEIGHT, label);
		box.setMaxLength(6);
		box.setValue(Integer.toString(initial));
		box.setResponder(text -> {
			try {
				int value = Integer.parseInt(text.trim());
				if (Math.abs(value) > OFFSET_LIMIT) throw new NumberFormatException();
				setter.accept(value);
				box.setTextColor(LABEL_COLOR);
				preview();
			} catch (NumberFormatException e) {
				// 入力途中（空欄や "-" だけ）のときは直前の値のままにする
				box.setTextColor(INVALID_TEXT_COLOR);
			}
		});
		addRenderableWidget(box);
	}

	private void addColorBox(int x, int y, Component label, String initial, Consumer<String> setter) {
		EditBox box = new EditBox(font, x, y, WIDGET_WIDTH, WIDGET_HEIGHT, label);
		box.setMaxLength(7);
		box.setResponder(text -> {
			Integer rgb = NetherCoordsConfig.tryParseColor(text);
			if (rgb != null) {
				setter.accept(text.trim().startsWith("#") ? text.trim().toUpperCase(java.util.Locale.ROOT)
						: "#" + text.trim().toUpperCase(java.util.Locale.ROOT));
				// 入力欄の文字をその色で表示してプレビューする
				box.setTextColor(0xFF000000 | rgb);
				preview();
			} else {
				box.setTextColor(INVALID_TEXT_COLOR);
			}
		});
		box.setValue(initial);
		addRenderableWidget(box);
	}

	private void preview() {
		NetherCoordsConfig.set(working.copy());
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		if (minecraft.level == null) {
			// タイトル画面の Mod Menu から開いたときは HUD が無いので、通常の背景を描く
			super.extractBackground(graphics, mouseX, mouseY, partialTick);
		}

		// ゲーム中は画面全体をぼかすと HUD のプレビューが見えなくなるので、設定欄の後ろだけを暗くする
		int top = firstRowY() - PANEL_PADDING - 14;
		int bottom = firstRowY() + ROW_HEIGHT * ROW_LABELS.length + 6 + WIDGET_HEIGHT + PANEL_PADDING;
		graphics.fill(labelX() - PANEL_PADDING, top, widgetX() + WIDGET_WIDTH + PANEL_PADDING, bottom, PANEL_COLOR);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		graphics.centeredText(font, title, width / 2, firstRowY() - 16, LABEL_COLOR);

		int y = firstRowY() + (WIDGET_HEIGHT - font.lineHeight) / 2;
		for (Component label : ROW_LABELS) {
			graphics.text(font, label, labelX(), y, LABEL_COLOR);
			y += ROW_HEIGHT;
		}
	}

	@Override
	public boolean isPauseScreen() {
		// 一時停止しないことで、移動中の座標も確認できるようにする
		return false;
	}

	@Override
	public void removed() {
		if (!saved) {
			NetherCoordsConfig.set(original.copy());
		}
		NetherCoordsConfig.setEditing(false);
		super.removed();
	}

	@Override
	public void onClose() {
		minecraft.setScreenAndShow(parent);
	}

	private int labelX() {
		return (width - LABEL_WIDTH - WIDGET_WIDTH) / 2;
	}

	private int widgetX() {
		return labelX() + LABEL_WIDTH;
	}

	private int firstRowY() {
		int contentHeight = ROW_HEIGHT * ROW_LABELS.length + 6 + WIDGET_HEIGHT;
		return Math.max(28, (height - contentHeight) / 2);
	}

	private class OpacitySlider extends AbstractSliderButton {
		OpacitySlider(int x, int y, double opacity) {
			super(x, y, WIDGET_WIDTH, WIDGET_HEIGHT, Component.empty(), opacity);
			updateMessage();
		}

		@Override
		protected void updateMessage() {
			setMessage(Component.literal(Math.round(value * 100) + "%"));
		}

		@Override
		protected void applyValue() {
			working.backgroundOpacity = value;
			preview();
		}
	}
}
