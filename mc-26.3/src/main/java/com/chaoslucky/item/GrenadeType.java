package com.chaoslucky.item;

public enum GrenadeType {
	CLUSTER("cluster_grenade", 0xFF4433),
	VORTEX("vortex_grenade", 0x9933FF),
	FREEZE("freeze_grenade", 0x55DDFF),
	BOUNCE("bounce_grenade", 0x55FF55);

	private final String id;
	private final int colorRgb;

	GrenadeType(String id, int colorRgb) {
		this.id = id;
		this.colorRgb = colorRgb;
	}

	public String id() {
		return id;
	}

	public int colorRgb() {
		return colorRgb;
	}

	public static GrenadeType fromName(String name) {
		for (GrenadeType t : values()) {
			if (t.name().equalsIgnoreCase(name)) return t;
		}
		return CLUSTER;
	}
}
