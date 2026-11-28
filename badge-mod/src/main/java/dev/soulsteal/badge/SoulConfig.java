package dev.soulsteal.badge;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Einstellungen vom SoulSteal-Menü (config/soulsteal.json). */
public final class SoulConfig {
	// Anzeigen
	public boolean badge = true;
	public boolean fps = true;
	public boolean coords = true;
	public boolean direction = false;
	public boolean clock = false;
	public boolean ping = false;
	public boolean keystrokes = false;
	public boolean armor = false;
	public boolean speed = false;
	public boolean memory = false;
	// Grafik
	public boolean fullbright = false;
	public boolean noWeather = false;
	public boolean noFire = false;
	// PvP & Bewegung
	public boolean zoom = true;
	public boolean autoSprint = false;
	public boolean noHurtCam = false;
	/** 0 = links, 1 = rechts */
	public int hudSide = 0;
	/** 0 = Seele (cyan), 1 = Blut (rot), 2 = Geist (lila), 3 = Gold */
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
			case 1 -> 0xFFFF2D5A;
			case 2 -> 0xFFB44DFF;
			case 3 -> 0xFFFFC23D;
			default -> 0xFF40E0FF;
		};
	}

	/** Zweite Farbe für Verläufe. */
	public int accentColor2() {
		return switch (accent) {
			case 1 -> 0xFFB026FF;
			case 2 -> 0xFFFF1F4B;
			case 3 -> 0xFFFF6A00;
			default -> 0xFFB026FF;
		};
	}

	public String accentName() {
		return switch (accent) {
			case 1 -> "Blut";
			case 2 -> "Geist";
			case 3 -> "Gold";
			default -> "Seele";
		};
	}
}
