package xedziu.beetastic.almanac;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import xedziu.beetastic.Beetastic;

/** The beekeeper's almanac: a book about the mod, whose pages only the client has. */
public final class AlmanacItem extends Item {
	// Set by the client; a dedicated server has no screens.
	private static Runnable screen = () -> { };

	public static final Item BEEKEEPERS_ALMANAC = register();

	private AlmanacItem(Item.Properties properties) {
		super(properties);
	}

	public static void initialize() {
		// Loading this class registers the item.
	}

	public static void setScreen(Runnable opener) {
		screen = opener;
	}

	/** Shows the almanac to the player of this game. A server's level does nothing. */
	public static void open(Level level) {
		if (level.isClientSide()) {
			screen.run();
		}
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		open(level);
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResult.SUCCESS;
	}

	private static Item register() {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Beetastic.id("beekeepers_almanac"));
		// Stacks like vanilla's written book.
		return Registry.register(
			BuiltInRegistries.ITEM, key, new AlmanacItem(new Item.Properties().setId(key).stacksTo(16)));
	}
}
