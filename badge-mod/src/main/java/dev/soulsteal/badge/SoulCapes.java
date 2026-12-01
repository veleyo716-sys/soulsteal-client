package dev.soulsteal.badge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.ClientAsset;
import net.minecraft.resources.Identifier;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** SoulSteal-Capes: lädt die Capes aller SoulSteal-Spieler vom Server und zeigt sie im Spiel. */
public final class SoulCapes {
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
	/** uuid -> Version, wie der Server sie meldet */
	private static volatile Map<UUID, Long> wanted = Map.of();
	/** uuid -> fertige Textur */
	private static final Map<UUID, ClientAsset.Texture> ready = new ConcurrentHashMap<>();
	private static final Map<UUID, Long> loaded = new ConcurrentHashMap<>();
	private static final Set<UUID> busy = ConcurrentHashMap.newKeySet();
	private static volatile String api = "";

	private SoulCapes() { }

	/** Cape für diesen Spieler, oder null. */
	public static ClientAsset.Texture get(UUID id) {
		if (id == null || !SoulConfig.get().badge) return null;
		return ready.get(id);
	}

	/** Wird vom Badge-Refresh (Hintergrund-Thread) aufgerufen. */
	static void refresh(String apiUrl) {
		if (apiUrl == null || apiUrl.isEmpty()) return;
		api = apiUrl;
		try {
			HttpRequest req = HttpRequest.newBuilder(URI.create(apiUrl + "/capes")).timeout(Duration.ofSeconds(15))
					.header("User-Agent", "SoulSteal-Badge").GET().build();
			HttpResponse<String> res = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
			if (res.statusCode() != 200) return;
			JsonElement el = JsonParser.parseString(res.body());
			if (!el.isJsonObject()) return;
			JsonObject capes = el.getAsJsonObject().has("capes") ? el.getAsJsonObject().getAsJsonObject("capes") : el.getAsJsonObject();
			Map<UUID, Long> next = new ConcurrentHashMap<>();
			for (Map.Entry<String, JsonElement> e : capes.entrySet()) {
				try { next.put(UUID.fromString(e.getKey()), e.getValue().getAsLong()); } catch (RuntimeException ignored) { }
			}
			wanted = next;
			ready.keySet().removeIf(u -> !next.containsKey(u));
			loaded.keySet().removeIf(u -> !next.containsKey(u));
			for (Map.Entry<UUID, Long> e : next.entrySet()) {
				if (!e.getValue().equals(loaded.get(e.getKey()))) download(e.getKey(), e.getValue());
			}
		} catch (Throwable ignored) {
		}
	}

	/** Eigenes Cape sofort neu laden (nach dem Wechsel im Launcher reicht sonst der nächste Refresh). */
	private static void download(UUID id, long ver) {
		if (!busy.add(id)) return;
		Thread t = new Thread(() -> {
			try {
				HttpRequest req = HttpRequest.newBuilder(URI.create(api + "/cape/" + id + ".png?v=" + ver))
						.timeout(Duration.ofSeconds(20)).header("User-Agent", "SoulSteal-Badge").GET().build();
				HttpResponse<byte[]> res = HTTP.send(req, HttpResponse.BodyHandlers.ofByteArray());
				if (res.statusCode() != 200 || res.body().length > 600_000) return;
				byte[] png = res.body();
				Minecraft.getInstance().execute(() -> {
					try {
						NativeImage img = NativeImage.read(png);
						Identifier tid = Identifier.fromNamespaceAndPath("soulsteal_badge",
								"capes/" + id.toString().replace("-", "") + "_" + Long.toHexString(ver));
						Minecraft.getInstance().getTextureManager().register(tid, new DynamicTexture(() -> "soulsteal cape " + id, img));
						ready.put(id, new ClientAsset.ResourceTexture(tid, tid));
						loaded.put(id, ver);
					} catch (Throwable ignored) {
					}
				});
			} catch (Throwable ignored) {
			} finally {
				busy.remove(id);
			}
		}, "SoulSteal-Cape");
		t.setDaemon(true);
		t.start();
	}
}
