package dev.soulsteal.badge;

import dev.soulsteal.badge.ui.McCanvas;
import dev.soulsteal.badge.ui.VeleyoUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Neues J-Menü für den Veleyos Customizer im Blumen-Look. */
public class VeleyoScreen extends Screen {
	/** true = das nächste Öffnen des alten J-Menüs nicht abfangen. */
	public static boolean bypass;
	public static final String MAIN_MENU = "dev.veleyo.customizer.MainMenuScreen";

	private final VeleyoUI ui;

	public VeleyoScreen() {
		super(Component.literal("Veleyos Customizer"));
		ui = new VeleyoUI(new VeleyoUI.Host() {
			public void openScreen(String simpleName) {
				try {
					Class<?> cls = Class.forName("dev.veleyo.customizer." + simpleName);
					Screen s = (Screen) cls.getConstructor(Screen.class).newInstance(VeleyoScreen.this);
					Minecraft.getInstance().gui.setScreen(s);
				} catch (Throwable t) {
					classic();
				}
			}

			public void classic() {
				try {
					Screen s = (Screen) Class.forName(MAIN_MENU).getConstructor().newInstance();
					bypass = true;
					Minecraft.getInstance().gui.setScreen(s);
				} catch (Throwable ignored) {
				} finally {
					bypass = false;
				}
			}

			public String playerName() {
				var p = Minecraft.getInstance().player;
				return p != null ? p.getName().getString() : "Spieler";
			}

			public void close() {
				onClose();
			}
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
	public boolean keyPressed(KeyEvent event) {
		if (event.key() == 74) { // J schließt wieder
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}
}
