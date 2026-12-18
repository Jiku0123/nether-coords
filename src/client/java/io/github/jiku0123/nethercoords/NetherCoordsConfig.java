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

	private static Data current = new Data();
	private static FileTime lastModified;
	private static int ticksUntilCheck;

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

		private void sanitize() {
			if (anchor == null) anchor = Anchor.TOP_LEFT;
		}
	}

	public static Data get() {
		return current;
	}

	/** 起動時に呼ぶ。ファイルが無ければ既定値で作成する。 */
	public static void load() {
		if (Files.notExists(PATH)) {
			current = new Data();
			save();
		} else {
			read();
		}
	}

	/** 毎 tick 呼ぶ。一定間隔でファイルの更新を確認し、変わっていれば読み直す。 */
	public static void tick() {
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
			data.sanitize();
			current = data;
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
