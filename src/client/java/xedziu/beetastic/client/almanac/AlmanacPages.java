package xedziu.beetastic.client.almanac;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerPotBlock;

import xedziu.beetastic.almanac.AlmanacItem;
import xedziu.beetastic.block.BeetasticBlocks;
import xedziu.beetastic.component.NectarProducts;
import xedziu.beetastic.honey.NectarBatch;
import xedziu.beetastic.honey.NectarProfile;
import xedziu.beetastic.mead.MeadContent;
import xedziu.beetastic.mead.MeadDrink;
import xedziu.beetastic.mead.MeadStrength;

/**
 * Writes the almanac. What depends on data comes from where the game takes it: the flowers from the tags the server
 * sent, the effects from the drink tooltips.
 */
final class AlmanacPages {
	// The page of vanilla's book screen: its text width and how many lines it shows.
	private static final int WIDTH = 114;
	private static final int LINES = 14;

	private final Minecraft client;
	private final float tickRate;

	private AlmanacPages(Minecraft client) {
		this.client = client;
		this.tickRate = client.level.tickRateManager().tickrate();
	}

	static List<Component> write(Minecraft client) {
		return new AlmanacPages(client).pages();
	}

	private List<Component> pages() {
		List<Section> varieties = Arrays.stream(NectarProfile.values()).map(this::variety).toList();
		Section honeys = new Section(text("honeys.title"), List.of(), varieties);
		List<Section> topics = List.of(this.choosing(), this.harvest(), this.brewing(), this.tipsiness(), this.cake());
		Section contents = new Section(
			text("contents.title"),
			List.of(),
			Stream.concat(topics.stream(), Stream.of(honeys)).toList()
		);
		Section intro = new Section(
			Component.translatable(AlmanacItem.BEEKEEPERS_ALMANAC.getDescriptionId()),
			List.of(text("intro.1"), CommonComponents.EMPTY, text("intro.2"))
		);

		// How a hive chooses comes before the contents.
		List<Section> book = new ArrayList<>(List.of(intro, topics.getFirst(), contents, honeys));
		book.addAll(varieties);
		book.addAll(topics.subList(1, topics.size()));

		// A link's page number does not change its width, so the sections can be measured before it is known.
		ToIntFunction<Section> pageOf = target -> 1 + book.stream()
			.takeWhile(section -> section != target)
			.mapToInt(section -> this.paginate(section, unknown -> 1).size())
			.sum();
		return book.stream().flatMap(section -> this.paginate(section, pageOf).stream()).toList();
	}

	/** The section's pages; one that does not fit on a page continues on the next. */
	private List<Component> paginate(Section section, ToIntFunction<Section> pageOf) {
		List<Component> paragraphs = new ArrayList<>();
		paragraphs.add(section.title().copy().withStyle(ChatFormatting.BOLD));
		paragraphs.add(CommonComponents.EMPTY);
		paragraphs.addAll(section.body());
		for (Section target : section.links()) {
			paragraphs.add(target.title().copy().withStyle(style -> style
				.withColor(ChatFormatting.DARK_BLUE)
				.withUnderlined(true)
				.withClickEvent(new ClickEvent.ChangePage(pageOf.applyAsInt(target)))));
		}

		List<Component> pages = new ArrayList<>();
		MutableComponent page = null;
		for (Component paragraph : paragraphs) {
			if (page != null) {
				MutableComponent longer = page.copy().append("\n").append(paragraph);
				if (this.client.font.split(longer, WIDTH).size() <= LINES) {
					page = longer;
					continue;
				}
				pages.add(page);
				page = null;
			}
			// No page starts with a blank line.
			if (!paragraph.getString().isEmpty()) {
				// Under an empty root, so that one paragraph's style does not reach the next.
				page = Component.empty().append(paragraph);
			}
		}
		if (page != null) {
			pages.add(page);
		}
		return pages;
	}

	private Section choosing() {
		return new Section(text("choosing.title"), List.of(
			text("choosing.deliveries", NectarBatch.MAX_CONTRIBUTIONS),
			text("choosing.majority", NectarBatch.DOMINANCE_THRESHOLD),
			text("choosing.wildflower"),
			CommonComponents.EMPTY,
			text("choosing.moment")
		));
	}

	private Section variety(NectarProfile profile) {
		List<Component> body = new ArrayList<>();
		if (profile.isWildflower()) {
			body.add(label("source"));
			body.add(text("source.wildflower"));
		} else {
			List<Component> flowers = this.flowers(profile);
			body.add(label(flowers.size() > 1 ? "sources" : "source"));
			body.addAll(flowers.isEmpty() ? List.of(text("source.none")) : flowers);
		}
		if (profile == NectarProfile.DARK) {
			body.add(text("dark.note").withStyle(ChatFormatting.DARK_RED));
		}

		body.add(CommonComponents.EMPTY);
		body.add(label("honey"));
		List<Component> honey = effectLines(lines -> profile.addDrinkTooltip(lines, this.tickRate));
		body.addAll(honey.isEmpty() ? List.of(text("honey.none")) : honey);

		body.add(CommonComponents.EMPTY);
		body.add(label("mead"));
		body.addAll(effectLines(lines -> MeadDrink.addEffectTooltip(
			NectarProducts.mead(profile, MeadStrength.BASE), lines, this.tickRate)));

		return new Section(Component.translatable(profile.almanacTitleTranslationKey()), body);
	}

	/** The names of the blocks of the profile's flower tag. */
	private List<Component> flowers(NectarProfile profile) {
		Set<Block> blocks = StreamSupport.stream(
				this.client.level.registryAccess().lookupOrThrow(Registries.BLOCK)
					.getTagOrEmpty(profile.flowerTag()).spliterator(),
				false
			)
			.map(Holder::value)
			.collect(Collectors.toCollection(LinkedHashSet::new));
		return blocks.stream()
			// A potted flower goes without saying when the flower itself is listed.
			.filter(block -> !(block instanceof FlowerPotBlock pot && blocks.contains(pot.getPotted())))
			.<Component>map(Block::getName)
			.toList();
	}

	private Section harvest() {
		return new Section(text("harvest.title"), List.of(
			text("harvest.campfire"),
			CommonComponents.EMPTY,
			text("harvest.tools"),
			CommonComponents.EMPTY,
			text("harvest.silk_touch")
		));
	}

	private Section brewing() {
		return new Section(text("brewing.title"), List.of(
			text("brewing.stand"),
			CommonComponents.EMPTY,
			text("brewing.longer"),
			text("brewing.stronger"),
			CommonComponents.EMPTY,
			text("brewing.limits")
		));
	}

	private Section tipsiness() {
		List<Component> body = new ArrayList<>(effectLines(
			lines -> MeadDrink.addTipsinessTooltip(lines, this.tickRate)));
		body.addAll(List.of(
			CommonComponents.EMPTY,
			text("tipsy.first"),
			text("tipsy.second"),
			text("tipsy.further"),
			text("tipsy.milk")
		));
		return new Section(Component.translatable(MeadContent.TIPSY.value().getDescriptionId()), body);
	}

	private Section cake() {
		return new Section(BeetasticBlocks.HONEY_CAKE.getName(), List.of(
			text("cake.recipe"),
			text("cake.returns"),
			CommonComponents.EMPTY,
			text("cake.eating")
		));
	}

	/**
	 * The effects of a drink tooltip, without the attribute changes that follow a blank line, in colours that can be
	 * read on paper.
	 */
	private static List<Component> effectLines(Consumer<Consumer<Component>> tooltip) {
		List<Component> lines = new ArrayList<>();
		tooltip.accept(lines::add);
		return lines.stream()
			.takeWhile(line -> !line.getString().isEmpty())
			.map(AlmanacPages::onPaper)
			.toList();
	}

	// The red of harmful effects is pale on paper.
	private static Component onPaper(Component line) {
		return TextColor.fromLegacyFormat(ChatFormatting.RED).equals(line.getStyle().getColor())
			? line.copy().withStyle(ChatFormatting.DARK_RED)
			: line;
	}

	private static MutableComponent label(String key) {
		return text(key).withStyle(ChatFormatting.DARK_GRAY);
	}

	private static MutableComponent text(String key, Object... args) {
		return Component.translatable("almanac.beetastic." + key, args);
	}

	/** A title with what stands under it: text, then links to other sections. */
	private record Section(Component title, List<Component> body, List<Section> links) {
		Section(Component title, List<Component> body) {
			this(title, body, List.of());
		}
	}
}
