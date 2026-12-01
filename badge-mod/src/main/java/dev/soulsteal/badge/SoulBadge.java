package dev.soulsteal.badge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.lang.reflect.Method;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** SoulSteal Client Mod: Seelen-Laterne, Rechts-Shift-Menü und HUD. */
public final class SoulBadge implements ClientModInitializer {
	/** Zeichen aus assets/minecraft/font/default.json (Bild: soulsteal_badge:font/lantern.png). */
	public static final String GLYPH = "";
	private static final String CONFIG_URL =
			"https://raw.githubusercontent.com/veleyo716-sys/soulsteal-client/main/modpack/badge.json";

	private static volatile Set<UUID> users = Set.of();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

	@Override
	public void onInitializeClient() {
		SoulConfig.get();
		ScheduledExecutorService ex = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "SoulSteal-Badge");
			t.setDaemon(true);
			return t;
		});
		ex.scheduleWithFixedDelay(SoulBadge::refresh, 5, 90, TimeUnit.SECONDS);
	}

	/** Spielt diese UUID mit dem SoulSteal Client? Man selbst immer. */
	public static boolean isSoulUser(UUID id) {
		if (id == null || !SoulConfig.get().badge) return false;
		Minecraft mc = Minecraft.getInstance();
		if (mc != null && mc.player != null && id.equals(mc.player.getUUID())) return true;
		return users.contains(id);
	}

	public static int onlineCount() {
		Minecraft mc = Minecraft.getInstance();
		Set<UUID> all = new HashSet<>(users);
		if (mc != null && mc.player != null) all.add(mc.player.getUUID());
		return all.size();
	}

	public static String version() {
		return FabricLoader.getInstance().getModContainer("soulsteal_badge")
				.map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	/** Laterne + Leerzeichen + Name. Die Laterne behält ihre eigenen Farben. */
	public static Component decorate(Component name) {
		if (name == null) return null;
		MutableComponent icon = Component.literal(GLYPH).withStyle(ChatFormatting.WHITE);
		return Component.empty().append(icon).append(Component.literal(" ")).append(name);
	}

	/** UUID aus einem GameProfile lesen (alte und neue authlib-Versionen). */
	public static UUID profileId(Object profile) {
		if (profile == null) return null;
		for (String m : new String[]{"id", "getId"}) {
			try {
				Method method = profile.getClass().getMethod(m);
				Object v = method.invoke(profile);
				if (v instanceof UUID u) return u;
			} catch (ReflectiveOperationException ignored) {
			}
		}
		return null;
	}

	private static void refresh() {
		try {
			Set<UUID> next = new HashSet<>();
			JsonObject cfg = getJson(CONFIG_URL);
			if (cfg == null) return;
			addAll(next, cfg.get("users"));
			String api = cfg.has("api") ? cfg.get("api").getAsString().trim() : "";
			if (!api.isEmpty()) {
				Minecraft mc = Minecraft.getInstance();
				UUID me = mc != null && mc.player != null ? mc.player.getUUID() : null;
				JsonObject live = me != null ? postJson(api + "/ping", "{\"uuid\":\"" + me + "\"}") : getJson(api + "/users");
				if (live != null) addAll(next, live.get("users"));
				SoulCapes.refresh(api);
			}
			users = Set.copyOf(next);
		} catch (Throwable ignored) {
			// Kein Internet o. Ä. – dann bleibt die alte Liste.
		}
	}

	private static void addAll(Set<UUID> out, JsonElement arr) {
		if (arr == null || !arr.isJsonArray()) return;
		for (JsonElement e : (JsonArray) arr) {
			try { out.add(UUID.fromString(e.getAsString())); } catch (RuntimeException ignored) { }
		}
	}

	private static JsonObject getJson(String url) throws Exception {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
				.header("User-Agent", "SoulSteal-Badge").GET().build();
		return parse(HTTP.send(req, HttpResponse.BodyHandlers.ofString()));
	}

	private static JsonObject postJson(String url, String body) throws Exception {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15))
				.header("User-Agent", "SoulSteal-Badge").header("Content-Type", "application/json")
				.POST(HttpRequest.BodyPublishers.ofString(body)).build();
		return parse(HTTP.send(req, HttpResponse.BodyHandlers.ofString()));
	}

	private static JsonObject parse(HttpResponse<String> res) {
		if (res.statusCode() != 200) return null;
		JsonElement el = JsonParser.parseString(res.body());
		return el.isJsonObject() ? el.getAsJsonObject() : null;
	}
}
