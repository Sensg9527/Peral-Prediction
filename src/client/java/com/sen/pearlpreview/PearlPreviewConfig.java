package com.sen.pearlpreview;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class PearlPreviewConfig {

	public static final String DEFAULT_TOGGLE_KEY = "key.keyboard.v";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path CONFIG_PATH = FabricLoader.getInstance()
			.getConfigDir()
			.resolve("pearlpreview-client.json");

	public boolean previewEnabled = true;
	public String toggleKey = DEFAULT_TOGGLE_KEY;

	public static PearlPreviewConfig load() {
		if (Files.notExists(CONFIG_PATH)) {
			PearlPreviewConfig config = new PearlPreviewConfig();
			config.save();
			return config;
		}

		try (Reader reader = Files.newBufferedReader(CONFIG_PATH)) {
			PearlPreviewConfig config = GSON.fromJson(reader, PearlPreviewConfig.class);
			if (config == null) {
				config = new PearlPreviewConfig();
			}

			config.normalize();
			return config;
		} catch (IOException exception) {
			System.err.println("Failed to load pearl preview config: " + exception.getMessage());
			return new PearlPreviewConfig();
		}
	}

	public void save() {
		normalize();

		try {
			Files.createDirectories(CONFIG_PATH.getParent());
			try (Writer writer = Files.newBufferedWriter(CONFIG_PATH)) {
				GSON.toJson(this, writer);
			}
		} catch (IOException exception) {
			System.err.println("Failed to save pearl preview config: " + exception.getMessage());
		}
	}

	private void normalize() {
		if (toggleKey == null || toggleKey.isBlank()) {
			toggleKey = DEFAULT_TOGGLE_KEY;
		}
	}
}
