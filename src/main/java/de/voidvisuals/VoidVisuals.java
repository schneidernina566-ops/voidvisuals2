package de.voidvisuals;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared constants. The mod itself is client-only, see {@code de.voidvisuals.client.VoidVisualsClient}. */
public final class VoidVisuals {
	public static final String MOD_ID = "voidvisuals";
	public static final String NAME = "Void Visuals";
	public static final String VERSION = "2.2.0";
	/** Shown in the menu footer. Only KINGPIGGY17 may change it, see LICENSE. */
	public static final String AUTHOR = "KINGPIGGY17";
	public static final String COPYRIGHT = "\u00a9 2026 Void Visuals";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private VoidVisuals() {
	}
}
