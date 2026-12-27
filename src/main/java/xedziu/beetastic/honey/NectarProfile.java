package xedziu.beetastic.honey;

import java.util.Arrays;
import java.util.function.Consumer;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.Beetastic;

public enum NectarProfile {
	// The colour is that of honey dripping from a full hive, null for vanilla's; it matches the variety's palette.
	// The last argument is what drinking the honey does on top of the vanilla honey bottle.
	WILDFLOWER("wildflower", null, null, drinker -> { }),
	// Brings the saturation of a bottle from vanilla's 1.2 to 3.6.
	DANDELION("dandelion", flowerTag("dandelion"), 0xFFE62B, drinker -> addSaturation(drinker, 2.4F)),
	CORNFLOWER("cornflower", flowerTag("cornflower"), 0x5C8CFF, drinker -> drinker.addEffect(new MobEffectInstance(MobEffects.SPEED, 200)));

	private final String path;
	private final Identifier id;
	private final TagKey<Block> flowerTag;
	private final Integer dripColor;
	private final Consumer<LivingEntity> drinkEffect;

	NectarProfile(String path, TagKey<Block> flowerTag, Integer dripColor, Consumer<LivingEntity> drinkEffect) {
		this.path = path;
		this.id = Beetastic.id(path);
		this.flowerTag = flowerTag;
		this.dripColor = dripColor;
		this.drinkEffect = drinkEffect;
	}

	public Identifier id() {
		return this.id;
	}

	public String honeyBottleTranslationKey() {
		return "item.beetastic." + this.path + "_honey_bottle";
	}

	public String honeycombTranslationKey() {
		return "item.beetastic." + this.path + "_honeycomb";
	}

	/** The tooltip line of a full hive item. */
	public String hiveTooltipTranslationKey() {
		return "tooltip.beetastic." + this.path + "_hive";
	}

	public Identifier honeyBottleModel() {
		return Beetastic.id(this.path + "_honey_bottle");
	}

	public Identifier honeycombModel() {
		return Beetastic.id(this.path + "_honeycomb");
	}

	/** The RGB colour of honey dripping from a full hive, or null when it stays vanilla. */
	public Integer dripColor() {
		return this.dripColor;
	}

	public boolean isWildflower() {
		return this == WILDFLOWER;
	}

	public void applyDrinkEffect(LivingEntity drinker) {
		this.drinkEffect.accept(drinker);
	}

	public static NectarProfile fromFlower(BlockState flower) {
		return Arrays.stream(values())
			.filter(profile -> profile.flowerTag != null && flower.is(profile.flowerTag))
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

	private static TagKey<Block> flowerTag(String path) {
		return TagKey.create(Registries.BLOCK, Beetastic.id("nectar_sources/" + path));
	}
}
