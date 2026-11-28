package dev.soulsteal.badge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Einstellungen vom SoulSteal-Menü (config/soulsteal.json). */
public final class SoulConfig {
	public boolean badge = true;
	public boolean fps = true;
	public boolean coords = true;
	public boolean direction = false;
	public boolean clock = false;
	public boolean ping = false;
	public boolean keystrokes = false;
	/** 0 = links, 1 = rechts */
	public int hudSide = 0;
	/** 0 = Seele (cyan), 1 = Blut (rot), 2 = Geist (lila) */
	public int accent = 0;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SoulConfig instance;

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("soulsteal.json");
	}

	public static SoulConfig get() {
		if (instance == null) {
			try {
				Path f = file();
				instance = Files.exists(f) ? GSON.fromJson(Files.readString(f), SoulConfig.class) : null;
			} catch (Exception ignored) {
				instance = null;
			}
			if (instance == null) instance = new SoulConfig();
		}
		return instance;
	}

	public void save() {
		try {
			Files.createDirectories(file().getParent());
			Files.writeString(file(), GSON.toJson(this));
		} catch (Exception ignored) {
		}
	}

	public int accentColor() {
		return switch (accent) {
			case 1 -> 0xFFFF1F4B;
			case 2 -> 0xFFB026FF;
			default -> 0xFF40E0FF;
		};
	}

	public String accentName() {
		return switch (accent) {
			case 1 -> "Blut";
			case 2 -> "Geist";
			default -> "Seele";
		};
	}
}
