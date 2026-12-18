package io.github.jiku0123.nethercoords;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.loader.api.FabricLoader;

/**
 * config/nethercoords.json の読み書きを行う。
 * ファイルの更新日時を定期的に確認し、ゲーム中に書き換えても反映されるようにしている。
 */
public final class NetherCoordsConfig {
	private static final Logger LOGGER = LoggerFactory.getLogger(NetherCoordsClient.MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve(NetherCoordsClient.MOD_ID + ".json");

	/** 何 tick ごとに設定ファイルの更新を確認するか（20 tick = 1 秒） */
	private static final int RELOAD_CHECK_INTERVAL = 20;

	private static final double DEFAULT_BACKGROUND_OPACITY = 0.56;
	private static final String DEFAULT_X_COLOR = "#FF5555";
	private static final String DEFAULT_Y_COLOR = "#55FF55";
	private static final String DEFAULT_Z_COLOR = "#55FFFF";

	private static Data current = new Data().sanitize();
	private static FileTime lastModified;
	private static int ticksUntilCheck;
	/** 設定画面を開いている間はファイルからの再読み込みを止める */
	private static boolean editing;

	private NetherCoordsConfig() {
	}

	/** HUD を表示する画面の基準位置 */
	public enum Anchor {
		TOP_LEFT,
		TOP_CENTER,
		TOP_RIGHT,
		MIDDLE_LEFT,
		MIDDLE_RIGHT,
		BOTTOM_LEFT,
		BOTTOM_CENTER,
		BOTTOM_RIGHT
	}

	/** JSON に書き出される設定の中身 */
	public static final class Data {
		/** 基準位置。TOP_LEFT, TOP_CENTER, TOP_RIGHT, MIDDLE_LEFT, MIDDLE_RIGHT, BOTTOM_LEFT, BOTTOM_CENTER, BOTTOM_RIGHT */
		public Anchor anchor = Anchor.TOP_LEFT;
		/** 基準位置から内側へずらす量（横）。GUI スケール後のピクセル単位 */
		public int offsetX = 4;
		/** 基準位置から内側へずらす量（縦）。GUI スケール後のピクセル単位 */
		public int offsetY = 4;
		/** 背景の不透明度。0.0 で透明、1.0 で真っ黒 */
		public double backgroundOpacity = DEFAULT_BACKGROUND_OPACITY;
		/** X 座標の文字色（#RRGGBB） */
		public String xColor = DEFAULT_X_COLOR;
		/** Y 座標の文字色（#RRGGBB） */
		public String yColor = DEFAULT_Y_COLOR;
		/** Z 座標の文字色（#RRGGBB） */
		public String zColor = DEFAULT_Z_COLOR;

		// 以下は読み込み時に計算する値で、ファイルには書き出さない
		private transient int backgroundArgb;
		private transient int xRgb;
		private transient int yRgb;
		private transient int zRgb;

		public int backgroundArgb() {
			return backgroundArgb;
		}

		public int xRgb() {
			return xRgb;
		}

		public int yRgb() {
			return yRgb;
		}

		public int zRgb() {
			return zRgb;
		}

		/** 値を補正し、描画用の値を計算し直す。値を書き換えたら必ず呼ぶ。 */
		public Data sanitize() {
			if (anchor == null) anchor = Anchor.TOP_LEFT;

			if (Double.isNaN(backgroundOpacity)) backgroundOpacity = DEFAULT_BACKGROUND_OPACITY;
			backgroundOpacity = Math.max(0.0, Math.min(1.0, backgroundOpacity));
			int alpha = (int) Math.round(backgroundOpacity * 255.0);
			backgroundArgb = alpha << 24; // 黒にアルファだけを付ける

			xRgb = parseColor(xColor, DEFAULT_X_COLOR, "xColor");
			yRgb = parseColor(yColor, DEFAULT_Y_COLOR, "yColor");
			zRgb = parseColor(zColor, DEFAULT_Z_COLOR, "zColor");
			return this;
		}

		public Data copy() {
			Data copy = new Data();
			copy.anchor = anchor;
			copy.offsetX = offsetX;
			copy.offsetY = offsetY;
			copy.backgroundOpacity = backgroundOpacity;
			copy.xColor = xColor;
			copy.yColor = yColor;
			copy.zColor = zColor;
			return copy.sanitize();
		}
	}

	public static Data get() {
		return current;
	}

	/** 設定を差し替える（保存はしない）。設定画面のプレビューに使う。 */
	public static void set(Data data) {
		current = data.sanitize();
	}

	/** 現在の設定をファイルに保存する */
	public static void saveCurrent() {
		save();
	}

	public static void setEditing(boolean value) {
		editing = value;
	}

	public static Data defaults() {
		return new Data().sanitize();
	}

	/** 起動時に呼ぶ。ファイルが無ければ既定値で作成する。 */
	public static void load() {
		if (Files.notExists(PATH)) {
			current = new Data().sanitize();
		} else {
			read();
		}

		// 新しく増えた項目もファイルに書き出しておく（不正な値は補正後の値になる）
		save();
	}

	/** 毎 tick 呼ぶ。一定間隔でファイルの更新を確認し、変わっていれば読み直す。 */
	public static void tick() {
		if (editing) return;
		if (--ticksUntilCheck > 0) return;
		ticksUntilCheck = RELOAD_CHECK_INTERVAL;

		try {
			if (Files.exists(PATH) && !Files.getLastModifiedTime(PATH).equals(lastModified)) {
				read();
			}
		} catch (IOException e) {
			LOGGER.warn("Failed to check config file {}", PATH, e);
		}
	}

	private static void read() {
		try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
			Data data = GSON.fromJson(reader, Data.class);
			if (data == null) data = new Data();
			current = data.sanitize();
			lastModified = Files.getLastModifiedTime(PATH);
		} catch (IOException | JsonParseException e) {
			// 書きかけのファイルなどで失敗した場合は、直前の設定を使い続ける
			LOGGER.warn("Failed to read config file {}, keeping previous settings", PATH, e);
			try {
				lastModified = Files.getLastModifiedTime(PATH);
			} catch (IOException ignored) {
				// 次回の確認で再試行する
			}
		}
	}

	/** "#RRGGBB" または "RRGGBB" を 0xRRGGBB に変換する。読めなければ null を返す。 */
	public static Integer tryParseColor(String value) {
		if (value == null) return null;

		String hex = value.trim();
		if (hex.startsWith("#")) hex = hex.substring(1);
		if (hex.length() != 6) return null;

		try {
			return Integer.parseInt(hex, 16);
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** 色を読み取る。読めなければ警告を出して既定値を使う。 */
	private static int parseColor(String value, String fallback, String name) {
		Integer rgb = tryParseColor(value);
		if (rgb != null) return rgb;

		LOGGER.warn("Invalid color for {}: \"{}\", using {}", name, value, fallback);
		return Integer.parseInt(fallback.substring(1), 16);
	}

	private static void save() {
		try {
			Files.createDirectories(PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8)) {
				GSON.toJson(current, writer);
			}
			lastModified = Files.getLastModifiedTime(PATH);
		} catch (IOException e) {
			LOGGER.warn("Failed to write config file {}", PATH, e);
		}
	}
}
