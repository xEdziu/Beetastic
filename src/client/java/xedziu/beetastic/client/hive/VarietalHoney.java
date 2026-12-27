package xedziu.beetastic.client.hive;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadAtlas;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadTransform;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.resources.Identifier;

import xedziu.beetastic.honey.NectarProfile;

/**
 * Moves quads from a vanilla full hive honey texture to the copy of one variety, recoloured by the block atlas.
 * Other quads and the geometry stay untouched, so resource packs still apply.
 */
record VarietalHoney(List<Swap> swaps) implements QuadTransform {
	// The textures listed in assets/minecraft/atlases/blocks.json.
	private static final List<Identifier> HONEY_TEXTURES = List.of(
		Identifier.withDefaultNamespace("block/beehive_front_honey"),
		Identifier.withDefaultNamespace("block/bee_nest_front_honey")
	);

	/** Every variety that looks different from vanilla, so wildflower has no entry. */
	static Map<NectarProfile, VarietalHoney> load(ModelBaker baker) {
		Map<NectarProfile, VarietalHoney> varieties = new EnumMap<>(NectarProfile.class);
		Arrays.stream(NectarProfile.values())
			.filter(profile -> !profile.isWildflower())
			.forEach(profile -> varieties.put(profile, new VarietalHoney(HONEY_TEXTURES.stream()
				.map(texture -> new Swap(
					sprite(baker, texture),
					sprite(baker, texture.withSuffix("_beetastic_" + profile.id().getPath()))
				))
				.toList())));
		return varieties;
	}

	@Override
	public boolean transform(MutableQuadView quad) {
		this.swaps.forEach(swap -> swap.apply(quad));
		return true;
	}

	private static TextureAtlasSprite sprite(ModelBaker baker, Identifier id) {
		return baker.materials().get(new Material(id), () -> "beetastic varietal hive").sprite();
	}

	private record Swap(TextureAtlasSprite from, TextureAtlasSprite to) {
		void apply(MutableQuadView quad) {
			// The centre of a quad tells which atlas sprite it is mapped to.
			float u = (quad.u(0) + quad.u(1) + quad.u(2) + quad.u(3)) / 4;
			float v = (quad.v(0) + quad.v(1) + quad.v(2) + quad.v(3)) / 4;
			if (quad.atlas() != QuadAtlas.BLOCK
				|| u < this.from.getU0() || u > this.from.getU1()
				|| v < this.from.getV0() || v > this.from.getV1()) {
				return;
			}

			for (int vertex = 0; vertex < 4; vertex++) {
				quad.uv(
					vertex,
					this.to.getU((quad.u(vertex) - this.from.getU0()) / (this.from.getU1() - this.from.getU0())),
					this.to.getV((quad.v(vertex) - this.from.getV0()) / (this.from.getV1() - this.from.getV0()))
				);
			}
		}
	}
}
