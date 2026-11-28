package com.proceduralluckyblocks.client;

import com.proceduralluckyblocks.engine.CustomContentSnapshot;
import com.proceduralluckyblocks.engine.ProceduralAlgorithm;
import com.proceduralluckyblocks.engine.ProceduralCatalog;
import com.proceduralluckyblocks.engine.ProceduralConfig;
import com.proceduralluckyblocks.engine.ProceduralGeneratorSettings;
import com.proceduralluckyblocks.engine.ProceduralRecipe;
import com.proceduralluckyblocks.engine.RollCode;
import com.proceduralluckyblocks.engine.RollHistory;
import com.proceduralluckyblocks.engine.SeedDecipherer;
import com.proceduralluckyblocks.registry.ModChaosRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

public class ProceduralConfigScreen extends Screen {
	private enum Tab {
		SETTINGS("Generator Settings"),
		CATEGORIES("Categories"),
		DECIPHERER("Seed Decipherer");

		final String label;

		Tab(String label) {
			this.label = label;
		}
	}

	private record FormattedLine(FormattedCharSequence text, int color) {
	}

	private static final List<String> TIMING_OPTIONS = List.of(
			"random", "instant", "countdown_drama", "wave_barrage", "echo_delay", "escalating_chain"
	);

	private final @Nullable Screen parent;
	private ProceduralGeneratorSettings workingSettings;
	private Tab activeTab = Tab.SETTINGS;

	private String fixedSeedDraft;
	private String decipherInput = "";
	private int decipherLuck = 0;
	private int decipherChaos = 3;
	private boolean compareLuckMode = false;
	private int historyCursor = 0;
	private int scrollOffset = 0;
	private String statusNote = "";

	private @Nullable EditBox fixedSeedBox;
	private @Nullable EditBox decipherSeedBox;
	private @Nullable Button giveSeededButton;
	private @Nullable IntSlider minStagesSlider;
	private @Nullable IntSlider maxStagesSlider;

	private SeedDecipherer.@Nullable DecipheredReport currentReport;
	private List<FormattedLine> wrappedLines = List.of();
	private int panelLeft;
	private int panelTop;
	private int panelWidth;
	private int panelHeight;

	public ProceduralConfigScreen(@Nullable Screen parent) {
		super(Component.literal("Procedural Lucky Blocks"));
		this.parent = parent;
		this.workingSettings = ProceduralGeneratorSettings.get().copy();
		this.fixedSeedDraft = this.workingSettings.fixedSeedOverride;
		this.decipherChaos = this.workingSettings.chaosLevel;

		List<RollHistory.Entry> recent = RollHistory.recent();
		if (!recent.isEmpty()) {
			RollHistory.Entry latest = recent.getFirst();
			this.decipherInput = "#" + latest.formattedCode();
			this.decipherLuck = latest.code().luck().orElse(0);
			this.decipherChaos = latest.code().chaosLevel().orElse(this.workingSettings.chaosLevel);
		} else if (!this.fixedSeedDraft.isBlank()) {
			this.decipherInput = this.fixedSeedDraft;
		} else {
			this.decipherInput = "#A3F91C8B";
		}
	}

	@Override
	protected void init() {
		int centerX = this.width / 2;

		// Top Tab Bar
		int tabWidth = 132;
		int tabGap = 6;
		int totalTabWidth = tabWidth * 3 + tabGap * 2;
		int tabStartX = centerX - totalTabWidth / 2;
		int tabY = 19;

		for (int i = 0; i < Tab.values().length; i++) {
			Tab tab = Tab.values()[i];
			String tabTooltip = switch (tab) {
				case SETTINGS -> "Configure active generator, chaos/luck tuning, chat output, and fixed seed.";
				case CATEGORIES -> "Toggle individual outcome categories and apply quick safety presets.";
				case DECIPHERER -> "Decode any seed or Roll Code to inspect exact outcomes before opening.";
			};
			Button btn = Button.builder(Component.literal(tab.label), b -> switchTab(tab))
					.bounds(tabStartX + i * (tabWidth + tabGap), tabY, tabWidth, 18)
					.tooltip(Tooltip.create(Component.literal(tabTooltip)))
					.build();
			btn.active = (this.activeTab != tab);
			this.addRenderableWidget(btn);
		}

		switch (this.activeTab) {
			case SETTINGS -> initSettingsTab(centerX);
			case CATEGORIES -> initCategoriesTab(centerX);
			case DECIPHERER -> initDeciphererTab(centerX);
		}

		// Footer Action Bar
		int footerY = this.height - 24;
		this.addRenderableWidget(Button.builder(Component.literal("Reset Defaults"), b -> {
					this.workingSettings = new ProceduralGeneratorSettings();
					this.fixedSeedDraft = "";
					this.statusNote = "Reset settings to defaults (Save & Close to persist)";
					this.clearWidgets();
					this.init();
				})
				.bounds(centerX - 154, footerY, 148, 18)
				.tooltip(Tooltip.create(Component.literal("Restore all generator settings and categories back to defaults.")))
				.build());

		this.addRenderableWidget(Button.builder(Component.literal("Save & Close"), b -> saveAndClose())
				.bounds(centerX + 6, footerY, 148, 18)
				.tooltip(Tooltip.create(Component.literal("Save settings to procedural_lucky_blocks.json and return.")))
				.build());
	}

	private void initSettingsTab(int centerX) {
		int colW = 190;
		int gap = 12;
		int leftX = centerX - colW - gap / 2;
		int rightX = centerX + gap / 2;
		int rowY = 42;
		int stepY = 19;

		// Row 1: Datapack Generator Algorithm selector
		Map<Identifier, ProceduralAlgorithm> availableAlgorithms = resolveAvailableAlgorithms();
		List<Identifier> algorithmIds = new ArrayList<>(availableAlgorithms.keySet());
		Identifier currentAlgorithm = this.workingSettings.algorithmId();
		if (!availableAlgorithms.containsKey(currentAlgorithm)) {
			if (availableAlgorithms.containsKey(ProceduralAlgorithm.DEFAULT_ID)) {
				currentAlgorithm = ProceduralAlgorithm.DEFAULT_ID;
				this.workingSettings.algorithm = currentAlgorithm.toString();
			} else if (!algorithmIds.isEmpty()) {
				currentAlgorithm = algorithmIds.getFirst();
				this.workingSettings.algorithm = currentAlgorithm.toString();
			} else {
				algorithmIds.add(currentAlgorithm);
			}
		}
		this.addRenderableWidget(CycleButton.<Identifier>builder(id -> {
					ProceduralAlgorithm alg = availableAlgorithms.get(id);
					String label = alg != null ? alg.displayName() : id.toString();
					return Component.literal(label);
				}, currentAlgorithm)
				.withValues(algorithmIds)
				.withTooltip(id -> {
					ProceduralAlgorithm alg = availableAlgorithms.get(id);
					String desc = alg != null && !alg.description().isBlank() ? alg.description() + "\n" : "";
					return Tooltip.create(Component.literal(desc + "ID: " + id
							+ "\nCustom datapack path: data/<ns>/procedural_lucky_blocks/generator/*.json"));
				})
				.create(leftX, rowY, colW * 2 + gap, 18, Component.literal("Algorithm"), (b, val) ->
						this.workingSettings.algorithm = val.toString()));

		// Row 2
		rowY += stepY;
		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.overrideDatapackDefaults)
				.withTooltip(v -> Tooltip.create(Component.literal("When ON, applies these custom settings to Chaos Lucky Blocks instead of built-in defaults.")))
				.create(leftX, rowY, colW, 18, Component.literal("Use Mod Menu Settings"), (b, val) -> this.workingSettings.overrideDatapackDefaults = val));

		this.addRenderableWidget(new IntSlider(
				rightX, rowY, colW, 18,
				"Chaos Level", 1, 5, this.workingSettings.chaosLevel, "",
				val -> this.workingSettings.chaosLevel = val
		).withTooltip("Scales outcome intensity, bonus stage odds, mob/block counts, effect strength, and 2nd twist odds (1 = mild, 5 = max)."));

		// Row 3
		rowY += stepY;
		this.minStagesSlider = new IntSlider(
				leftX, rowY, colW, 18,
				"Min Stages", 1, ProceduralConfig.MAX_STAGES_LIMIT, this.workingSettings.minStages, "",
				val -> {
					this.workingSettings.minStages = val;
					if (this.workingSettings.maxStages < val) {
						this.workingSettings.maxStages = val;
						if (this.maxStagesSlider != null) {
							this.maxStagesSlider.setIntValue(val);
						}
					}
				}
		).withTooltip("Minimum number of outcome stages rolled per Chaos Lucky Block.");
		this.addRenderableWidget(this.minStagesSlider);

		this.maxStagesSlider = new IntSlider(
				rightX, rowY, colW, 18,
				"Max Stages", 1, ProceduralConfig.MAX_STAGES_LIMIT, this.workingSettings.maxStages, "",
				val -> {
					this.workingSettings.maxStages = val;
					if (this.workingSettings.minStages > val) {
						this.workingSettings.minStages = val;
						if (this.minStagesSlider != null) {
							this.minStagesSlider.setIntValue(val);
						}
					}
				}
		).withTooltip("Maximum number of outcome stages rolled per Chaos Lucky Block.");
		this.addRenderableWidget(this.maxStagesSlider);

		// Row 4
		rowY += stepY;
		this.addRenderableWidget(new IntSlider(
				leftX, rowY, colW, 18,
				"Luck Influence", 0, 200, (int) Math.round(this.workingSettings.luckInfluence * 100.0), "%",
				val -> this.workingSettings.luckInfluence = val / 100.0
		).withTooltip("Scales how strongly block and player Luck bias outcomes (0% = ignore Luck, 100% = normal, 200% = double)."));

		this.addRenderableWidget(new IntSlider(
				rightX, rowY, colW, 18,
				"Twist Chance", 0, 100, this.workingSettings.twistChancePercent, "%",
				val -> this.workingSettings.twistChancePercent = val
		).withTooltip("Chance (%) that a delayed finale twist triggers shortly after the main stages."));

		// Row 5
		rowY += stepY;
		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.allowGriefing)
				.withTooltip(v -> Tooltip.create(Component.literal("Allows terrain transmutation, explosions, lightning, and structures.")))
				.create(leftX, rowY, colW, 18, Component.literal("Allow Griefing"), (b, val) -> this.workingSettings.allowGriefing = val));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.allowBosses)
				.withTooltip(v -> Tooltip.create(Component.literal("Allows Wither / Warden / Elder Guardian ambushes at very low Luck.")))
				.create(rightX, rowY, colW, 18, Component.literal("Allow Bosses"), (b, val) -> this.workingSettings.allowBosses = val));

		// Row 6
		rowY += stepY;
		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.allowInventoryTricks)
				.withTooltip(v -> Tooltip.create(Component.literal("Allows hotbar shuffles, pumpkin/novelty hat swaps, and decoy item fountains.")))
				.create(leftX, rowY, colW, 18, Component.literal("Inventory Tricks"), (b, val) -> this.workingSettings.allowInventoryTricks = val));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.sendSeedToChat)
				.withTooltip(v -> Tooltip.create(Component.literal("Posts the opened block's Roll Code to chat with click-to-copy, [Decipher], and [Give Block] buttons.")))
				.create(rightX, rowY, colW, 18, Component.literal("Copyable Seed in Chat"), (b, val) -> this.workingSettings.sendSeedToChat = val));

		// Row 7
		rowY += stepY;
		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.showOverlayTitle)
				.withTooltip(v -> Tooltip.create(Component.literal("Displays the generated chaos title above your hotbar on block break.")))
				.create(leftX, rowY, colW, 18, Component.literal("Actionbar Title"), (b, val) -> this.workingSettings.showOverlayTitle = val));

		String initialTiming = TIMING_OPTIONS.contains(this.workingSettings.timingPattern) ? this.workingSettings.timingPattern : "random";
		this.addRenderableWidget(CycleButton.<String>builder(val -> Component.literal(formatTimingLabel(val)), initialTiming)
				.withValues(TIMING_OPTIONS)
				.withTooltip(val -> Tooltip.create(Component.literal(describeTimingTooltip(val))))
				.create(rightX, rowY, colW, 18, Component.literal("Timing"), (b, val) -> this.workingSettings.timingPattern = val));

		// Row 8
		rowY += stepY;
		this.addRenderableWidget(new IntSlider(
				leftX, rowY, colW, 18,
				"High-Personality Bias", 0, 100, this.workingSettings.personalityBiasPercent, "%",
				val -> this.workingSettings.personalityBiasPercent = val
		).withTooltip("Chance (%) to pick memorable signature blocks & items (honey, prismarine, sculk, fireworks) over generic filler."));

		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.allowInteractiveChallenges)
				.withTooltip(v -> Tooltip.create(Component.literal("Applies to custom datapacks with scripted minigames, mimic containers, or reactive traps (unused in the default vanilla generator).")))
				.create(rightX, rowY, colW, 18, Component.literal("Interactive Challenges"), (b, val) -> this.workingSettings.allowInteractiveChallenges = val));

		// Row 9: Natural World Gen + Fixed Seed Override
		rowY += stepY + 1;
		this.addRenderableWidget(CycleButton.onOffBuilder(this.workingSettings.naturalGeneration)
				.withTooltip(v -> Tooltip.create(Component.literal("Naturally generates rare Chaos Lucky Blocks and small shrines on the Overworld surface in newly generated chunks. Takes effect immediately.")))
				.create(leftX, rowY, colW, 18, Component.literal("Natural World Gen"), (b, val) -> this.workingSettings.naturalGeneration = val));

		this.fixedSeedBox = new EditBox(this.font, rightX + 62, rowY, colW - 62, 18, Component.literal("Fixed Seed Override"));
		this.fixedSeedBox.setMaxLength(64);
		this.fixedSeedBox.setHint(Component.literal("Fixed seed (optional)"));
		this.fixedSeedBox.setTooltip(Tooltip.create(Component.literal("Optional hex (#A3F91C8B), decimal number, or text seed to force every opened block to replay the exact same roll. Leave blank for random.")));
		this.fixedSeedBox.setValue(this.fixedSeedDraft);
		this.fixedSeedBox.setResponder(text -> {
			this.fixedSeedDraft = text;
			this.workingSettings.fixedSeedOverride = text.trim();
		});
		this.addRenderableWidget(this.fixedSeedBox);
	}

	private void initCategoriesTab(int centerX) {
		int colW = 190;
		int gap = 12;
		int leftX = centerX - colW - gap / 2;
		int rightX = centerX + gap / 2;
		int startY = 48;
		int stepY = 21;

		ProceduralRecipe.StageCategory[] categories = ProceduralRecipe.StageCategory.values();
		for (int i = 0; i < categories.length; i++) {
			ProceduralRecipe.StageCategory cat = categories[i];
			int x = (i % 2 == 0) ? leftX : rightX;
			int y = startY + (i / 2) * stepY;
			boolean current = this.workingSettings.isCategoryEnabled(cat.id());
			this.addRenderableWidget(CycleButton.onOffBuilder(current)
					.withTooltip(val -> Tooltip.create(Component.literal(describeCategoryTooltip(cat.id()))))
					.create(x, y, colW, 20, Component.literal(formatCategoryLabel(cat.id())),
							(b, val) -> this.workingSettings.setCategoryEnabled(cat.id(), val)));
		}

		int presetY = startY + ((categories.length + 1) / 2) * stepY + 4;
		this.addRenderableWidget(Button.builder(Component.literal("Enable All Categories"), b -> {
					for (ProceduralRecipe.StageCategory cat : ProceduralRecipe.StageCategory.values()) {
						this.workingSettings.setCategoryEnabled(cat.id(), true);
					}
					this.clearWidgets();
					this.init();
				})
				.bounds(leftX, presetY, colW, 20)
				.tooltip(Tooltip.create(Component.literal("Enables every outcome category.")))
				.build());

		this.addRenderableWidget(Button.builder(Component.literal("Safe Non-Grief Preset"), b -> {
					this.workingSettings.allowGriefing = false;
					this.workingSettings.allowBosses = false;
					this.workingSettings.setCategoryEnabled("structures", false);
					this.workingSettings.setCategoryEnabled("blocks", true);
					this.clearWidgets();
					this.init();
				})
				.bounds(rightX, presetY, colW, 20)
				.tooltip(Tooltip.create(Component.literal("Disables Griefing, Bosses, and Structures while keeping Blocks enabled.")))
				.build());
	}

	private void initDeciphererTab(int centerX) {
		int totalW = Math.min(430, this.width - 28);
		int startX = centerX - totalW / 2;
		int row1Y = 50;

		int boxW = totalW - 146;
		this.decipherSeedBox = new EditBox(this.font, startX, row1Y, boxW, 20, Component.literal("Seed or Roll Code"));
		this.decipherSeedBox.setMaxLength(80);
		this.decipherSeedBox.setHint(Component.literal("Enter #HexSeed, decimal seed, or #SEED:L+40:C3"));
		this.decipherSeedBox.setValue(this.decipherInput);
		this.decipherSeedBox.setTooltip(Tooltip.create(Component.literal("Formats: #A3F91C8B | 123456 | #A3F91C8B:L+40:C4")));
		this.decipherSeedBox.setResponder(text -> {
			this.decipherInput = text;
			Optional<RollCode> parsed = RollCode.parse(text);
			if (parsed.isPresent()) {
				RollCode rc = parsed.get();
				rc.luck().ifPresent(l -> this.decipherLuck = l);
				rc.chaosLevel().ifPresent(c -> this.decipherChaos = c);
			}
			this.scrollOffset = 0;
			refreshDecipherReport();
		});
		this.addRenderableWidget(this.decipherSeedBox);

		int btnX = startX + boxW + 4;
		this.addRenderableWidget(Button.builder(Component.literal("Random"), b -> {
					long r = ThreadLocalRandom.current().nextLong();
					String raw = "#" + Long.toHexString(r).toUpperCase(Locale.ROOT);
					this.decipherInput = raw;
					if (this.decipherSeedBox != null) {
						this.decipherSeedBox.setValue(raw);
					}
					this.statusNote = "Generated random seed " + raw;
					refreshDecipherReport();
				})
				.bounds(btnX, row1Y, 68, 20)
				.tooltip(Tooltip.create(Component.literal("Roll a random hex seed and preview its exact outcome.")))
				.build());

		this.addRenderableWidget(Button.builder(Component.literal("Recent"), b -> cycleRecentRoll())
				.bounds(btnX + 72, row1Y, 70, 20)
				.tooltip(Tooltip.create(Component.literal("Cycle through your recently opened Chaos Lucky Blocks")))
				.build());

		// Row 2: Luck slider, Chaos cycle, View mode cycle
		int row2Y = 74;
		int thirdW = (totalW - 8) / 3;
		this.addRenderableWidget(new IntSlider(
				startX, row2Y, thirdW, 20,
				"Luck", -100, 100, this.decipherLuck, "",
				val -> {
					this.decipherLuck = val;
					this.scrollOffset = 0;
					refreshDecipherReport();
				}
		).withTooltip("Simulated block + player Luck (-100 to +100) for previewing this seed."));

		this.addRenderableWidget(CycleButton.<Integer>builder(val -> Component.literal(val.toString()), this.decipherChaos)
				.withValues(List.of(1, 2, 3, 4, 5))
				.withTooltip(val -> Tooltip.create(Component.literal("Simulated Chaos Level (1-5) when deciphering this seed.")))
				.create(startX + thirdW + 4, row2Y, thirdW, 20, Component.literal("Chaos"), (b, val) -> {
					this.decipherChaos = val;
					this.scrollOffset = 0;
					refreshDecipherReport();
				}));

		this.addRenderableWidget(CycleButton.<Boolean>builder(val -> Component.literal(val ? "Compare Luck" : "Detailed"), this.compareLuckMode)
				.withValues(List.of(false, true))
				.withTooltip(val -> Tooltip.create(Component.literal(val
						? "Compare Luck: shows -75, 0, and +75 luck outcomes side-by-side."
						: "Detailed: shows full stage-by-stage breakdown for the selected Luck.")))
				.create(startX + (thirdW + 4) * 2, row2Y, totalW - (thirdW + 4) * 2, 20, Component.literal("View"), (b, val) -> {
					this.compareLuckMode = val;
					this.scrollOffset = 0;
					refreshDecipherReport();
				}));

		// Row 3: Paste, Copy Code, Copy Report, Give Block, Scroll
		int row3Y = 98;
		int smallW = 72;
		this.addRenderableWidget(Button.builder(Component.literal("Paste"), b -> {
					if (this.minecraft != null) {
						String clip = this.minecraft.keyboardHandler.getClipboard();
						if (clip != null && !clip.isBlank()) {
							String firstLine = clip.split("\\R", 2)[0].trim();
							this.decipherInput = firstLine;
							if (this.decipherSeedBox != null) {
								this.decipherSeedBox.setValue(firstLine);
							}
							this.statusNote = "Pasted from clipboard";
							refreshDecipherReport();
						}
					}
				})
				.bounds(startX, row3Y, smallW, 18)
				.tooltip(Tooltip.create(Component.literal("Paste a seed or Roll Code from your clipboard.")))
				.build());

		this.addRenderableWidget(Button.builder(Component.literal("Copy Code"), b -> copyCurrentCode())
				.bounds(startX + smallW + 4, row3Y, 80, 18)
				.tooltip(Tooltip.create(Component.literal("Copy the compact Roll Code (#SEED:L...:C...:A...) to your clipboard.")))
				.build());

		this.addRenderableWidget(Button.builder(Component.literal("Copy Report"), b -> copyFullReport())
				.bounds(startX + smallW + 88, row3Y, 86, 18)
				.tooltip(Tooltip.create(Component.literal("Copy the full deciphered breakdown text to your clipboard.")))
				.build());

		this.giveSeededButton = Button.builder(Component.literal("Give Block"), b -> giveSeededBlockFromGui())
				.bounds(startX + smallW + 178, row3Y, 80, 18)
				.tooltip(Tooltip.create(Component.literal("Give yourself a seeded Chaos Lucky Block (in-world, requires operator permission)")))
				.build();
		this.giveSeededButton.active = (this.minecraft != null && this.minecraft.getConnection() != null);
		this.addRenderableWidget(this.giveSeededButton);

		int scrollBtnX = startX + totalW - 44;
		this.addRenderableWidget(Button.builder(Component.literal("^"), b -> scrollBy(-4))
				.bounds(scrollBtnX, row3Y, 20, 18)
				.tooltip(Tooltip.create(Component.literal("Scroll report up.")))
				.build());
		this.addRenderableWidget(Button.builder(Component.literal("v"), b -> scrollBy(4))
				.bounds(scrollBtnX + 24, row3Y, 20, 18)
				.tooltip(Tooltip.create(Component.literal("Scroll report down.")))
				.build());

		this.panelLeft = startX;
		this.panelTop = 122;
		this.panelWidth = totalW;
		this.panelHeight = Math.max(60, this.height - 36 - this.panelTop);

		refreshDecipherReport();
	}

	private void cycleRecentRoll() {
		List<RollHistory.Entry> recent = RollHistory.recent();
		if (recent.isEmpty()) {
			this.statusNote = "No Chaos Lucky Blocks opened in this session yet";
			return;
		}
		if (this.historyCursor >= recent.size()) {
			this.historyCursor = 0;
		}
		RollHistory.Entry entry = recent.get(this.historyCursor);
		this.historyCursor = (this.historyCursor + 1) % recent.size();

		String codeText = "#" + entry.formattedCode();
		this.decipherInput = codeText;
		entry.code().luck().ifPresent(l -> this.decipherLuck = l);
		entry.code().chaosLevel().ifPresent(c -> this.decipherChaos = c);
		this.statusNote = "Loaded roll " + this.historyCursor + "/" + recent.size() + ": " + entry.title();
		this.scrollOffset = 0;
		this.clearWidgets();
		this.init();
	}

	private void copyCurrentCode() {
		if (this.minecraft == null || this.currentReport == null) {
			return;
		}
		String code = "#" + this.currentReport.resolvedCode().format();
		this.minecraft.keyboardHandler.setClipboard(code);
		this.statusNote = "Copied " + code + " to clipboard!";
	}

	private void copyFullReport() {
		if (this.minecraft == null || this.currentReport == null) {
			return;
		}
		this.minecraft.keyboardHandler.setClipboard(this.currentReport.plainText());
		this.statusNote = "Copied full deciphered timeline to clipboard!";
	}

	private void giveSeededBlockFromGui() {
		if (this.minecraft == null || this.minecraft.getConnection() == null || this.currentReport == null) {
			this.statusNote = "Join a world first to receive a seeded Chaos Lucky Block!";
			return;
		}
		String code = "#" + this.currentReport.resolvedCode().format();
		this.minecraft.getConnection().sendCommand("procedurallucky give_seeded @s " + code + " 1");
		this.statusNote = "Sent /procedurallucky give_seeded @s " + code + " 1";
	}

	private void refreshDecipherReport() {
		Optional<RollCode> parsed = RollCode.parse(this.decipherInput);
		if (parsed.isEmpty()) {
			this.currentReport = null;
			List<FormattedLine> errorLines = new ArrayList<>();
			for (FormattedCharSequence seq : this.font.split(
					Component.literal("Enter a valid seed (#A3F91C8B, decimal, or full roll code like #A3F91C8B:L+40:C3)."),
					Math.max(100, this.panelWidth - 16)
			)) {
				errorLines.add(new FormattedLine(seq, SeedDecipherer.COLOR_BAD));
			}
			this.wrappedLines = errorLines;
			return;
		}

		CatalogLookup catalogLookup = resolveBestCatalog();
		Map<Identifier, ProceduralAlgorithm> availableAlgorithms = resolveAvailableAlgorithms();
		CustomContentSnapshot customContent = resolveCustomContent();
		ProceduralConfig base = buildDecipherBaseConfig();
		RollCode code = parsed.get();
		SeedDecipherer.DecipheredReport report = this.compareLuckMode
				? SeedDecipherer.compareAcrossLuck(
						code.seed(),
						code.toConfig(base),
						catalogLookup.snapshot(),
						catalogLookup.label(),
						id -> availableAlgorithms.getOrDefault(id, ProceduralAlgorithm.builtinById(id)),
						customContent)
				: SeedDecipherer.decipher(
						code,
						this.decipherLuck,
						base,
						catalogLookup.snapshot(),
						catalogLookup.label(),
						id -> availableAlgorithms.getOrDefault(id, ProceduralAlgorithm.builtinById(id)),
						customContent);

		this.currentReport = report;
		List<FormattedLine> formatted = new ArrayList<>();
		int wrapWidth = Math.max(120, this.panelWidth - 18);
		for (SeedDecipherer.Line line : report.lines()) {
			if (line.text().isEmpty()) {
				formatted.add(new FormattedLine(FormattedCharSequence.EMPTY, line.colorRgb()));
				continue;
			}
			for (FormattedCharSequence seq : this.font.split(Component.literal(line.text()), wrapWidth)) {
				formatted.add(new FormattedLine(seq, line.colorRgb()));
			}
		}
		this.wrappedLines = formatted;
		clampScroll();
	}

	private ProceduralConfig buildDecipherBaseConfig() {
		ProceduralConfig fromSettings = this.workingSettings.toStandaloneConfig();
		return new ProceduralConfig(
				this.decipherChaos,
				fromSettings.minStages(),
				Math.max(fromSettings.maxStages(), this.decipherChaos),
				fromSettings.categories(),
				fromSettings.announce(),
				fromSettings.allowBosses(),
				fromSettings.allowGriefing(),
				Optional.empty(),
				false,
				fromSettings.luckInfluence(),
				fromSettings.twistChancePercent(),
				fromSettings.allowInventoryTricks(),
				fromSettings.forceTimingPattern(),
				fromSettings.personalityBiasPercent(),
				fromSettings.allowInteractiveChallenges(),
				this.workingSettings.algorithmId()
		);
	}

	private Map<Identifier, ProceduralAlgorithm> resolveAvailableAlgorithms() {
		MinecraftServer spServer = (this.minecraft != null && this.minecraft.hasSingleplayerServer())
				? this.minecraft.getSingleplayerServer()
				: null;
		return ModChaosRegistries.listLoaded(spServer);
	}

	private CustomContentSnapshot resolveCustomContent() {
		MinecraftServer spServer = (this.minecraft != null && this.minecraft.hasSingleplayerServer())
				? this.minecraft.getSingleplayerServer()
				: null;
		return ModChaosRegistries.snapshotCustomContent(spServer);
	}

	private record CatalogLookup(ProceduralCatalog.Snapshot snapshot, String label) {
	}

	private CatalogLookup resolveBestCatalog() {
		if (this.minecraft != null) {
			MinecraftServer spServer = this.minecraft.hasSingleplayerServer() ? this.minecraft.getSingleplayerServer() : null;
			if (spServer != null) {
				ProceduralCatalog.Snapshot live = ProceduralCatalog.forLevel(spServer.overworld());
				return new CatalogLookup(live, "Live Singleplayer World (" + live.structureTemplates().size() + " templates)");
			}
			var regAccess = this.minecraft.level != null ? this.minecraft.level.registryAccess() : null;
			ProceduralCatalog.Snapshot clientFallback = ProceduralCatalog.forClientFallback(regAccess);
			return new CatalogLookup(clientFallback, "Client Registries (join world for structure templates)");
		}
		ProceduralCatalog.Snapshot fallback = ProceduralCatalog.forClientFallback(null);
		return new CatalogLookup(fallback, "Built-in Registries");
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		graphics.centeredText(this.font, this.title, this.width / 2, 6, 0xFFE599FF);

		if (this.activeTab == Tab.SETTINGS) {
			int fixedSeedX = this.fixedSeedBox != null ? this.fixedSeedBox.getX() - 62 : this.width / 2 + 6;
			int fixedSeedY = this.fixedSeedBox != null ? this.fixedSeedBox.getY() + 5 : 200;
			graphics.text(this.font, "Fixed Seed:", fixedSeedX, fixedSeedY, 0xFFE8E8F0);
			if (!this.statusNote.isEmpty()) {
				graphics.centeredText(this.font, this.statusNote, this.width / 2, this.height - 38, 0xFF70F57A);
			}
		} else if (this.activeTab == Tab.CATEGORIES) {
			CatalogLookup lookup = resolveBestCatalog();
			ProceduralCatalog.CatalogStats stats = lookup.snapshot().stats();
			String statsLine = String.format(Locale.ROOT,
					"Active Categories: %d/%d | Live Pool: %d blocks, %d items, %d mobs, ~%s combinations",
					this.workingSettings.activeCategoryList().size(),
					ProceduralRecipe.StageCategory.values().length,
					stats.blockCount(),
					stats.itemCount(),
					stats.entityCount(),
					stats.formattedMagnitude());
			graphics.centeredText(this.font, statsLine, this.width / 2, this.height - 40, 0xFF66E5FF);
		} else if (this.activeTab == Tab.DECIPHERER) {
			graphics.fill(this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth, this.panelTop + this.panelHeight, 0xC8101018);
			graphics.outline(this.panelLeft, this.panelTop, this.panelWidth, this.panelHeight, 0xFF6C48A8);

			int lineHeight = this.font.lineHeight + 2;
			int maxVisible = Math.max(1, (this.panelHeight - 10) / lineHeight);
			graphics.enableScissor(this.panelLeft + 4, this.panelTop + 4, this.panelLeft + this.panelWidth - 4, this.panelTop + this.panelHeight - 4);
			for (int i = 0; i < maxVisible; i++) {
				int idx = this.scrollOffset + i;
				if (idx >= this.wrappedLines.size()) {
					break;
				}
				FormattedLine fl = this.wrappedLines.get(idx);
				graphics.text(this.font, fl.text(), this.panelLeft + 8, this.panelTop + 6 + i * lineHeight, fl.color(), false);
			}
			graphics.disableScissor();

			if (!this.statusNote.isEmpty()) {
				graphics.centeredText(this.font, this.statusNote, this.width / 2, this.height - 38, 0xFFFFD460);
			}
		}
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (this.activeTab == Tab.DECIPHERER
				&& mouseX >= this.panelLeft && mouseX <= this.panelLeft + this.panelWidth
				&& mouseY >= this.panelTop && mouseY <= this.panelTop + this.panelHeight) {
			scrollBy(scrollY > 0 ? -2 : 2);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
	}

	private void scrollBy(int delta) {
		this.scrollOffset += delta;
		clampScroll();
	}

	private void clampScroll() {
		int lineHeight = this.font.lineHeight + 2;
		int maxVisible = Math.max(1, (this.panelHeight - 10) / lineHeight);
		int maxOffset = Math.max(0, this.wrappedLines.size() - maxVisible);
		this.scrollOffset = Math.clamp(this.scrollOffset, 0, maxOffset);
	}

	private void switchTab(Tab next) {
		this.activeTab = next;
		this.statusNote = "";
		this.clearWidgets();
		this.init();
	}

	private void saveAndClose() {
		this.workingSettings.fixedSeedOverride = this.fixedSeedDraft == null ? "" : this.fixedSeedDraft.trim();
		ProceduralGeneratorSettings.setInstance(this.workingSettings);
		ProceduralGeneratorSettings.save();
		onClose();
	}

	@Override
	public void onClose() {
		if (this.minecraft != null) {
			this.minecraft.setScreenAndShow(this.parent);
		}
	}

	private static String formatCategoryLabel(String id) {
		return Character.toUpperCase(id.charAt(0)) + id.substring(1);
	}

	private static String formatTimingLabel(String val) {
		return switch (val) {
			case "instant" -> "Instant";
			case "countdown_drama" -> "Countdown";
			case "wave_barrage" -> "Wave Barrage";
			case "echo_delay" -> "Echo Delay";
			case "escalating_chain" -> "Escalating";
			default -> "Random";
		};
	}

	private static String describeTimingTooltip(String val) {
		return switch (val) {
			case "instant" -> "Instant: triggers all outcome stages immediately when broken.";
			case "countdown_drama" -> "Countdown: builds dramatic suspense with ticks/warnings before firing.";
			case "wave_barrage" -> "Wave Barrage: releases stages in rapid timed bursts.";
			case "echo_delay" -> "Echo Delay: triggers follow-up stages with reverberating delays.";
			case "escalating_chain" -> "Escalating: starts small and ramps toward a delayed climax.";
			default -> "Random: lets each block's seed pick a timing style automatically.";
		};
	}

	private static String describeCategoryTooltip(String categoryId) {
		return switch (categoryId) {
			case "structures" -> "Parametric vanilla shapes and world-template structures (griefing).";
			case "blocks" -> "Terrain block transmutations and falling block fountains/rains.";
			case "entities" -> "Stacked vanilla Mob Totems and themed Mob Swarms.";
			case "items" -> "Enchanted relics, vanilla loot stashes, custom traders, and fireworks/bundles/discs.";
			case "attributes" -> "Temporary player/target stat buffs or curses (scale, speed, reach, etc.).";
			case "effects" -> "Lingering potion areas and themed vanilla potion/sound/display spectacles.";
			case "physics" -> "Gravity wells, repulsors, swirls, and short-range swaps or blinks.";
			case "weather" -> "Rain/clear sky shifts, time-of-day jumps, and thunder lightning strikes.";
			case "chain" -> "Multi-wave shockwave reactions and redstone contraptions.";
			case "tricks" -> "Playful hotbar shuffles, novelty headgear swaps, and decoy fountains.";
			case "challenges" -> "Custom datapack minigames (mimic containers, timed tasks, reactive traps).";
			case "anomalies" -> "Custom datapack persistent player aura anomalies and entity mutators.";
			default -> "Enable or disable outcomes in the '" + categoryId + "' category.";
		};
	}

	private static final class IntSlider extends AbstractSliderButton {
		private final String label;
		private final int min;
		private final int max;
		private final String suffix;
		private final IntConsumer onChange;
		private int currentValue;

		IntSlider(
				int x,
				int y,
				int width,
				int height,
				String label,
				int min,
				int max,
				int initial,
				String suffix,
				IntConsumer onChange
		) {
			super(x, y, width, height, Component.empty(), clampRatio(initial, min, max));
			this.label = label;
			this.min = min;
			this.max = max;
			this.suffix = suffix;
			this.onChange = onChange;
			this.currentValue = Math.clamp(initial, min, max);
			updateMessage();
		}

		private static double clampRatio(int val, int min, int max) {
			if (max <= min) {
				return 0.0;
			}
			return Math.clamp((val - min) / (double) (max - min), 0.0, 1.0);
		}

		@Override
		protected void updateMessage() {
			this.setMessage(Component.literal(this.label + ": " + this.currentValue + this.suffix));
		}

		@Override
		protected void applyValue() {
			int next = this.min + (int) Math.round(this.value * (this.max - this.min));
			this.currentValue = Math.clamp(next, this.min, this.max);
			this.onChange.accept(this.currentValue);
			updateMessage();
		}

		void setIntValue(int newValue) {
			this.currentValue = Math.clamp(newValue, this.min, this.max);
			this.value = clampRatio(this.currentValue, this.min, this.max);
			updateMessage();
		}

		IntSlider withTooltip(String text) {
			this.setTooltip(Tooltip.create(Component.literal(text)));
			return this;
		}
	}
}
