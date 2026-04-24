package com.sen.pearlpreview;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class PearlPreviewClient implements ClientModInitializer {

	private static final int PARTICLE_STEP = 2;
	private static final double MIN_RENDER_DISTANCE_SQR = 1.0;
	private static final KeyMapping.Category KEY_CATEGORY = KeyMapping.Category.register(
			Identifier.fromNamespaceAndPath(PearlPreview.MOD_ID, "controls")
	);
	private static final KeyMapping TOGGLE_KEY = new KeyMapping(
			"key.pearlpreview.toggle",
			InputConstants.Type.KEYSYM,
			InputConstants.KEY_V,
			KEY_CATEGORY
	);

	private static PearlPreviewConfig config;
	private int tickCounter = 0;

	@Override
	public void onInitializeClient() {
		System.out.println("Pearl Preview client initialized");
		config = PearlPreviewConfig.load();

		KeyBindingHelper.registerKeyBinding(TOGGLE_KEY);
		applySavedKeybind();
		registerOptionsButton();

		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> config.save());

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			tickCounter++;

			handleToggleKey(client);
			persistKeybindChanges();

			if (client.player == null || client.level == null) {
				return;
			}

			if (!config.previewEnabled || !isHoldingEnderPearl(client)) {
				return;
			}

			PearlPrediction.Result result = PearlPrediction.predict(client.player);
			renderPredictionParticles(client, result);

			if (tickCounter % 10 == 0 && result.impactPos() != null) {
				showLandingText(client, result.impactPos());
			}
		});
	}

	public static boolean isPreviewEnabled() {
		return config != null && config.previewEnabled;
	}

	public static void setPreviewEnabled(boolean enabled) {
		config.previewEnabled = enabled;
		config.save();
	}

	public static KeyMapping getToggleKeyMapping() {
		return TOGGLE_KEY;
	}

	public static void setToggleKey(InputConstants.Key key) {
		TOGGLE_KEY.setKey(key);
		KeyMapping.resetMapping();
		config.toggleKey = TOGGLE_KEY.saveString();
		config.save();
	}

	private boolean isHoldingEnderPearl(Minecraft client) {
		ItemStack mainHand = client.player.getMainHandItem();
		ItemStack offHand = client.player.getOffhandItem();

		return mainHand.is(Items.ENDER_PEARL) || offHand.is(Items.ENDER_PEARL);
	}

	private void renderPredictionParticles(Minecraft client, PearlPrediction.Result result) {
		List<Vec3> points = result.points();

		if (points.isEmpty() || client.player == null) {
			return;
		}

		Vec3 eyePos = client.player.getEyePosition();

		for (int i = 0; i < points.size(); i += PARTICLE_STEP) {
			Vec3 point = points.get(i);
			if (point.distanceToSqr(eyePos) < MIN_RENDER_DISTANCE_SQR) {
				continue;
			}

			client.level.addParticle(
					ParticleTypes.END_ROD,
					point.x,
					point.y,
					point.z,
					0.0,
					0.0,
					0.0
			);
		}

		if (result.impactPos() != null) {
			Vec3 impact = result.impactPos();

			for (int i = 0; i < 4; i++) {
				client.level.addParticle(
						ParticleTypes.PORTAL,
						impact.x,
						impact.y,
						impact.z,
						0.0,
						0.05,
						0.0
				);
			}
		}
	}

	private void showLandingText(Minecraft client, Vec3 impactPos) {
		int x = (int) Math.floor(impactPos.x);
		int y = (int) Math.floor(impactPos.y);
		int z = (int) Math.floor(impactPos.z);

		client.player.displayClientMessage(
				Component.literal("Pearl landing: " + x + ", " + y + ", " + z),
				true
		);
	}

	private void handleToggleKey(Minecraft client) {
		while (TOGGLE_KEY.consumeClick()) {
			if (client.player == null) {
				continue;
			}

			config.previewEnabled = !config.previewEnabled;
			config.save();
			client.player.displayClientMessage(
					Component.translatable(
							config.previewEnabled ? "message.pearlpreview.enabled" : "message.pearlpreview.disabled"
					),
					true
			);
		}
	}

	private void applySavedKeybind() {
		TOGGLE_KEY.setKey(InputConstants.getKey(config.toggleKey));
		KeyMapping.resetMapping();
	}

	private void persistKeybindChanges() {
		String currentBinding = TOGGLE_KEY.saveString();
		if (!currentBinding.equals(config.toggleKey)) {
			config.toggleKey = currentBinding;
			config.save();
		}
	}

	private void registerOptionsButton() {
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof OptionsScreen)) {
				return;
			}

			Button configButton = Button.builder(
					Component.translatable("screen.pearlpreview.open"),
					button -> client.setScreen(new PearlPreviewOptionsScreen(screen))
			).bounds(screen.width - 124, 8, 116, 20).build();

			Screens.getButtons(screen).add(configButton);
		});
	}
}
