package com.afkbloodrchelper;

import lombok.RequiredArgsConstructor;

/** When the plugin redraws the game's yellow/red click cross on top of everything. */
@RequiredArgsConstructor
public enum ClickCross
{
	OFF("Off"),
	WITH_TINT("With tint"),
	ALWAYS("Always");

	private final String name;

	boolean draws(boolean tinted)
	{
		return this == ALWAYS || (this == WITH_TINT && tinted);
	}

	@Override
	public String toString()
	{
		return name;
	}
}
