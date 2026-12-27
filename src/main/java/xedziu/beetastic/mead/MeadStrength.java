package xedziu.beetastic.mead;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** How a mead was brewed further. A base mead has no component. */
public enum MeadStrength implements StringRepresentable {
	BASE("base"),
	LONG("long"),
	STRONG("strong");

	public static final Codec<MeadStrength> CODEC = StringRepresentable.fromEnum(MeadStrength::values);
	public static final StreamCodec<ByteBuf, MeadStrength> STREAM_CODEC = ByteBufCodecs.idMapper(
		ByIdMap.continuous(MeadStrength::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO),
		MeadStrength::ordinal
	);

	private final String name;

	MeadStrength(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return this.name;
	}
}
