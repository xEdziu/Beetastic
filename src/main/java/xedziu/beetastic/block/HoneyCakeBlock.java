package xedziu.beetastic.block;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A cake with more filling slices. Vanilla's cake gives its shape, support, comparator signal and block state; eating
 * is redone because vanilla's has fixed food values, and candles are refused because vanilla's would turn this cake
 * into a vanilla candle cake.
 */
public class HoneyCakeBlock extends CakeBlock {
	public static final MapCodec<CakeBlock> CODEC = simpleCodec(HoneyCakeBlock::new);
	/** Hunger restored by one slice. */
	private static final int NUTRITION = 3;
	/** Gives 4.8 saturation a slice. */
	private static final float SATURATION_MODIFIER = FoodConstants.FOOD_SATURATION_GOOD;

	public HoneyCakeBlock(Properties properties) {
		super(properties);
	}

	@Override
	public MapCodec<CakeBlock> codec() {
		return CODEC;
	}

	@Override
	protected InteractionResult useItemOn(
		ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit
	) {
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	// The same client and server flow as vanilla's cake.
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
		if (level.isClientSide()) {
			if (eatSlice(level, pos, state, player).consumesAction()) {
				return InteractionResult.SUCCESS;
			}

			if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
				return InteractionResult.CONSUME;
			}
		}

		return eatSlice(level, pos, state, player);
	}

	private static InteractionResult eatSlice(Level level, BlockPos pos, BlockState state, Player player) {
		if (!player.canEat(false)) {
			return InteractionResult.PASS;
		}

		player.awardStat(Stats.EAT_CAKE_SLICE);
		player.getFoodData().eat(NUTRITION, SATURATION_MODIFIER);
		level.gameEvent(player, GameEvent.EAT, pos);
		int bites = state.getValue(BITES);
		if (bites < MAX_BITES) {
			level.setBlock(pos, state.setValue(BITES, bites + 1), UPDATE_ALL);
		} else {
			level.removeBlock(pos, false);
			level.gameEvent(player, GameEvent.BLOCK_DESTROY, pos);
		}

		return InteractionResult.SUCCESS;
	}
}
