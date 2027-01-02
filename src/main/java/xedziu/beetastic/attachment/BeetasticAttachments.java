package xedziu.beetastic.attachment;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

import net.minecraft.resources.Identifier;

import xedziu.beetastic.Beetastic;
import xedziu.beetastic.honey.NectarBatch;

public final class BeetasticAttachments {
	public static final AttachmentType<NectarBatch> HIVE_NECTAR_BATCH = AttachmentRegistry.create(
		Beetastic.id("hive_nectar_batch"),
		builder -> builder
			.initializer(() -> NectarBatch.EMPTY)
			.persistent(NectarBatch.CODEC)
			.syncWith(NectarBatch.STREAM_CODEC, AttachmentSyncPredicate.all())
	);

	/** The profile of the nectar a bee carries, from the flower it pollinated; only the server needs it. */
	public static final AttachmentType<Identifier> BEE_NECTAR_PROFILE = AttachmentRegistry.create(
		Beetastic.id("bee_nectar_profile"),
		builder -> builder.persistent(Identifier.CODEC)
	);

	private BeetasticAttachments() {
	}

	public static void initialize() {
		// Loading this class registers its attachment types.
	}
}
