package com.sen.pearlpreview;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public class PearlPreviewOptionsScreen extends Screen {

	private final Screen parent;
	private Button enabledButton;
	private Button keyButton;
	private boolean waitingForKey;

	public PearlPreviewOptionsScreen(Screen parent) {
		super(Component.translatable("screen.pearlpreview.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;
		int top = this.height / 4;

		enabledButton = this.addRenderableWidget(Button.builder(getEnabledButtonText(), button -> {
			PearlPreviewClient.setPreviewEnabled(!PearlPreviewClient.isPreviewEnabled());
			updateButtonLabels();
		}).bounds(centerX - 100, top + 20, 200, 20).build());

		keyButton = this.addRenderableWidget(Button.builder(getKeyButtonText(), button -> {
			waitingForKey = true;
			updateButtonLabels();
		}).bounds(centerX - 100, top + 50, 200, 20).build());

		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
				.bounds(centerX - 100, top + 110, 200, 20)
				.build());
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (!waitingForKey) {
			return super.keyPressed(event);
		}

		if (event.key() == InputConstants.KEY_ESCAPE) {
			waitingForKey = false;
			updateButtonLabels();
			return true;
		}

		if (event.key() == InputConstants.KEY_BACKSPACE || event.key() == InputConstants.KEY_DELETE) {
			PearlPreviewClient.setToggleKey(InputConstants.UNKNOWN);
		} else {
			PearlPreviewClient.setToggleKey(InputConstants.getKey(event));
		}

		waitingForKey = false;
		updateButtonLabels();
		return true;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (!waitingForKey) {
			return super.mouseClicked(event, doubleClick);
		}

		PearlPreviewClient.setToggleKey(InputConstants.Type.MOUSE.getOrCreate(event.button()));
		waitingForKey = false;
		updateButtonLabels();
		return true;
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreen(parent);
		}
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(guiGraphics, mouseX, mouseY, partialTick);
		super.render(guiGraphics, mouseX, mouseY, partialTick);

		int centerX = this.width / 2;
		int textColor = 0xFFFFFF;
		int hintColor = 0xA0A0A0;

		guiGraphics.drawCenteredString(this.font, this.title, centerX, this.height / 4 - 20, textColor);
		guiGraphics.drawCenteredString(
				this.font,
				Component.translatable("screen.pearlpreview.key_hint"),
				centerX,
				this.height / 4 + 82,
				hintColor
		);

		if (waitingForKey) {
			guiGraphics.drawCenteredString(
					this.font,
					Component.translatable("screen.pearlpreview.waiting_hint"),
					centerX,
					this.height / 4 + 95,
					hintColor
			);
		}
	}

	private void updateButtonLabels() {
		enabledButton.setMessage(getEnabledButtonText());
		keyButton.setMessage(getKeyButtonText());
	}

	private Component getEnabledButtonText() {
		return Component.translatable(
				"screen.pearlpreview.enabled",
				Component.translatable(PearlPreviewClient.isPreviewEnabled()
						? "screen.pearlpreview.on"
						: "screen.pearlpreview.off")
		);
	}

	private Component getKeyButtonText() {
		if (waitingForKey) {
			return Component.translatable("screen.pearlpreview.waiting_key");
		}

		return Component.translatable(
				"screen.pearlpreview.change_key",
				PearlPreviewClient.getToggleKeyMapping().getTranslatedKeyMessage()
		);
	}
}
