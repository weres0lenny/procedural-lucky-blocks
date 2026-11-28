package com.proceduralluckyblocks.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class RollHistory {
	public record Entry(
			RollCode code,
			String formattedCode,
			String title,
			String summary,
			long timestampMs
	) {
	}

	public static final int MAX_ENTRIES = 20;
	private static final Deque<Entry> ENTRIES = new ArrayDeque<>();

	private RollHistory() {
	}

	public static synchronized void record(RollCode code, ProceduralRecipe recipe) {
		String formatted = code.format();
		ENTRIES.addFirst(new Entry(code, formatted, recipe.title(), recipe.summary(), System.currentTimeMillis()));
		while (ENTRIES.size() > MAX_ENTRIES) {
			ENTRIES.removeLast();
		}
	}

	public static synchronized List<Entry> recent() {
		return new ArrayList<>(ENTRIES);
	}

	public static synchronized void clear() {
		ENTRIES.clear();
	}
}
