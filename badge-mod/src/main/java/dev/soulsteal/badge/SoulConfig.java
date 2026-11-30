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
	/** J-Menü vom Veleyos Customizer im Blumen-Look */
	public boolean veleyoFlower = true;
	/** 0 = links, 1 = rechts */
	public int hudSide = 0;
	/** 0 = Seele (cyan), 1 = Blut (rot), 2 = Geist (lila), 3 = Gold */
	public int accent = 0;

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SoulConfig instance;

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("soulsteal.json");
	}

	/** Nur für die Vorschau außerhalb von Minecraft. */
	public static void preview(SoulConfig c) {
		instance = c;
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
		} catch (Throwable ignored) {
		}
	}

	/** Hervorhebungsfarbe (HUD, Rahmen). */
	public int accentColor() {
		return switch (accent) {
			case 1 -> 0xFFFF4B5C;
			case 2 -> 0xFF40E0FF;
			case 3 -> 0xFFFFC23D;
			default -> 0xFF40E0FF;
		};
	}

	/** Verlauf-Anfang (wie der Spielen-Knopf im Launcher). */
	public int grad1() {
		return switch (accent) {
			case 1 -> 0xFFFF1F4B;
			case 2 -> 0xFFB026FF;
			case 3 -> 0xFFFFB300;
			default -> 0xFFFF1F6B;
		};
	}

	/** Verlauf-Ende. */
	public int grad2() {
		return switch (accent) {
			case 1 -> 0xFFFF7A1F;
			case 2 -> 0xFF40E0FF;
			case 3 -> 0xFFFF5E3A;
			default -> 0xFFB026FF;
		};
	}

	public int accentColor2() {
		return grad2();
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
