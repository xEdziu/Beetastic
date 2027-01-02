package xedziu.beetastic.honey;

import java.util.Arrays;
import java.util.Locale;
import java.util.function.Consumer;

import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.Beetastic;

public enum NectarProfile {
	// Each variety is: the colour of honey dripping from a full hive (matching its palette, null for vanilla's), the
	// rarity of its products and what drinking its bottle does on top of the vanilla honey bottle. The bottle's
	// tooltip is made from the same effect.
	// The lower-case name is the id, and also names the flower tag, the translation keys and the asset files.
	// The order is the order of the creative tab.
	WILDFLOWER(null, Rarity.COMMON, DrinkEffect.NONE),
	// Brings the saturation of a bottle from vanilla's 1.2 to 3.6.
	DANDELION(0xFFE62B, Rarity.COMMON, drinker -> addSaturation(drinker, 2.4F)),
	CORNFLOWER(0x5C8CFF, Rarity.COMMON, effect(MobEffects.SPEED, 10)),
	// Phantoms come after three days without sleep. Nothing else of a night's sleep happens.
	POPPY(0xE03A2F, Rarity.COMMON, NectarProfile::restartPhantomTimer),
	ORCHID(0x35E0B8, Rarity.UNCOMMON, effect(MobEffects.BREATH_OF_THE_NAUTILUS, 10)),
	ALLIUM(0xA030D0, Rarity.UNCOMMON, effect(MobEffects.FIRE_RESISTANCE, 6)),
	DAISY(0xFFFDF6, Rarity.COMMON, effect(MobEffects.REGENERATION, 5)),
	SUNFLOWER(0x6A3A14, Rarity.UNCOMMON, effect(MobEffects.HASTE, 20)),
	// A wither rose hurts bees, unless it stands in a flower pot.
	// Its drip is lighter than the middle of its palette, to show on dark ground.
	DARK(0x574764, Rarity.RARE, drinker -> drinker.removeEffect(MobEffects.WITHER));

	private final Identifier id;
	private final TagKey<Block> flowerTag;
	private final Integer dripColor;
	private final Rarity rarity;
	private final DrinkEffect drinkEffect;

	NectarProfile(Integer dripColor, Rarity rarity, DrinkEffect drinkEffect) {
		this.id = Beetastic.id(this.name().toLowerCase(Locale.ROOT));
		// Wildflower has no tag file: it is what every other flower gives.
		this.flowerTag = TagKey.create(Registries.BLOCK, this.id.withPrefix("nectar_sources/"));
		this.dripColor = dripColor;
		this.rarity = rarity;
		this.drinkEffect = drinkEffect;
	}

	public Identifier id() {
		return this.id;
	}

	public String honeyBottleTranslationKey() {
		return "item.beetastic." + this.id.getPath() + "_honey_bottle";
	}

	public String honeycombTranslationKey() {
		return "item.beetastic." + this.id.getPath() + "_honeycomb";
	}

	/** The flowers that give this variety, as a block tag. Wildflower's has none: it is what every other flower gives. */
	public TagKey<Block> flowerTag() {
		return this.flowerTag;
	}

	/** The title of its pages in the almanac. */
	public String almanacTitleTranslationKey() {
		return "almanac.beetastic.variety." + this.id.getPath();
	}

	/** The tooltip line of a full hive item. */
	public String hiveTooltipTranslationKey() {
		return "tooltip.beetastic." + this.id.getPath() + "_hive";
	}

	public Identifier honeyBottleModel() {
		return Beetastic.id(this.id.getPath() + "_honey_bottle");
	}

	public Identifier honeycombModel() {
		return Beetastic.id(this.id.getPath() + "_honeycomb");
	}

	/** The RGB colour of honey dripping from a full hive, or null when it stays vanilla. */
	public Integer dripColor() {
		return this.dripColor;
	}

	/** The rarity of the products; a common one adds nothing to their stacks. */
	public Rarity rarity() {
		return this.rarity;
	}

	public boolean isWildflower() {
		return this == WILDFLOWER;
	}

	public void applyDrinkEffect(LivingEntity drinker) {
		this.drinkEffect.apply(drinker);
	}

	/** The lines of a bottle's tooltip that say what drinking it does. */
	public void addDrinkTooltip(Consumer<Component> lines, float tickRate) {
		this.drinkEffect.addTooltip("tooltip.beetastic." + this.id.getPath() + "_honey_bottle", lines, tickRate);
	}

	public static NectarProfile fromFlower(BlockState flower) {
		return Arrays.stream(values())
			.filter(profile -> flower.is(profile.flowerTag))
			.findFirst()
			.orElse(WILDFLOWER);
	}

	public static NectarProfile fromId(Identifier id) {
		return Arrays.stream(values())
			.filter(profile -> profile.id.equals(id))
			.findFirst()
			.orElse(WILDFLOWER);
	}

	// Capped by the food level, like the saturation of any food.
	private static void addSaturation(LivingEntity drinker, float saturation) {
		if (drinker instanceof Player player) {
			player.getFoodData().eat(new FoodProperties(0, saturation, true));
		}
	}

	private static void restartPhantomTimer(LivingEntity drinker) {
		if (drinker instanceof ServerPlayer player) {
			player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
		}
	}

	private static DrinkEffect effect(Holder<MobEffect> effect, int seconds) {
		return new DrinkEffect.Status(effect, seconds * SharedConstants.TICKS_PER_SECOND, 0);
	}
}
