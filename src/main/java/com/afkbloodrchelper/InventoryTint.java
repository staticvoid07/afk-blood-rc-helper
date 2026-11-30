package com.afkbloodrchelper;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum InventoryTint
{
	ALWAYS("Always"),
	NOT_WHILE_CHISELING("Not while chiseling"),
	NEVER("Never");

	private final String name;

	boolean tints(Stage stage)
	{
		return this == ALWAYS || (this == NOT_WHILE_CHISELING && stage != Stage.CHISEL);
	}

	@Override
	public String toString()
	{
		return name;
	}
}
