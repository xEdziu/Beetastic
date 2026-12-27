package xedziu.beetastic.client.hive;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import xedziu.beetastic.honey.NectarProfile;

/** A placed full hive that shows the honey of its variety. */
final class VarietalHiveModel extends WrapperBlockStateModel {
	private final Map<NectarProfile, VarietalHoney> varieties;

	private VarietalHiveModel(BlockStateModel wrapped, Map<NectarProfile, VarietalHoney> varieties) {
		super(wrapped);
		this.varieties = varieties;
	}

	static BlockStateModel wrap(BlockStateModel model, ModelBaker baker) {
		return new VarietalHiveModel(model, VarietalHoney.load(baker));
	}

	@Override
	public void emitQuads(
		QuadEmitter emitter,
		BlockAndTintGetter level,
		BlockPos pos,
		BlockState state,
		RandomSource random,
		Predicate<Direction> cullTest
	) {
		VarietalHoney variety = this.variety(level, pos);
		if (variety == null) {
			super.emitQuads(emitter, level, pos, state, random, cullTest);
			return;
		}

		emitter.pushTransform(variety);
		super.emitQuads(emitter, level, pos, state, random, cullTest);
		emitter.popTransform();
	}

	@Override
	public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
		Object key = super.createGeometryKey(level, pos, state, random);
		VarietalHoney variety = this.variety(level, pos);
		return key == null || variety == null ? key : List.of(key, variety);
	}

	/** Null when the hive looks like vanilla. Reads the render data snapshot, safe while meshing. */
	private VarietalHoney variety(BlockAndTintGetter level, BlockPos pos) {
		return level.getBlockEntityRenderData(pos) instanceof NectarProfile profile ? this.varieties.get(profile) : null;
	}
}
