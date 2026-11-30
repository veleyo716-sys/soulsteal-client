package dev.soulsteal.badge;

import dev.soulsteal.badge.ui.McCanvas;
import dev.soulsteal.badge.ui.SoulUI;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.ModMetadata;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Das SoulSteal-Menü (Rechts-Shift). Aussehen und Aufbau: {@link SoulUI}. */
public class SoulScreen extends Screen {
	private final SoulUI ui;

	public SoulScreen() {
		super(Component.literal("SoulSteal"));
		List<String[]> mods = new ArrayList<>();
		for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
			ModMetadata md = m.getMetadata();
			String id = md.getId();
			if ("builtin".equals(md.getType()) || id.equals("java") || id.equals("minecraft") || id.equals("fabricloader") || id.equals("mixinextras")) continue;
			if (id.startsWith("fabric-") && !id.equals("fabric-api") && !id.equals("fabric-language-kotlin")) continue;
			if (m.getContainingMod().isPresent()) continue;
			mods.add(new String[]{md.getName(), md.getVersion().getFriendlyString().replaceAll("\\+.*$", ""), id});
		}
		mods.sort(Comparator.comparing(a -> a[0].toLowerCase(Locale.ROOT)));
		boolean customizer = mods.stream().anyMatch(a -> a[2].contains("veleyo"));
		ui = new SoulUI(new SoulUI.Host() {
			public List<String[]> mods() { return mods; }
			public String version() { return SoulBadge.version(); }
			public String playerName() { var p = net.minecraft.client.Minecraft.getInstance().player; return p != null ? p.getName().getString() : "Spieler"; }
			public int online() { return SoulBadge.onlineCount(); }
			public boolean hasCustomizer() { return customizer; }
			public void open(String url) { Util.getPlatform().openUri(url); }
			public void close() { onClose(); }
		});
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		McCanvas c = new McCanvas(g).begin();
		try {
			ui.draw(c, width, height, mouseX, mouseY);
		} finally {
			c.end();
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (event.button() == 0 && ui.click(event.x(), event.y())) return true;
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		ui.wheel(scrollY);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (ui.key(event.key())) return true;
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (event.isAllowedChatCharacter() && ui.typed(event.codepointAsString())) return true;
		return super.charTyped(event);
	}
}
