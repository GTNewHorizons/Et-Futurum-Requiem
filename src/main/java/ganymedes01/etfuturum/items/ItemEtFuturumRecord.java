package ganymedes01.etfuturum.items;

import ganymedes01.etfuturum.EtFuturum;
import ganymedes01.etfuturum.lib.Reference;
import net.minecraft.item.ItemRecord;
import net.minecraft.util.ResourceLocation;

public class ItemEtFuturumRecord extends ItemRecord {

	private final String assetVer;

	public ItemEtFuturumRecord(String recordName) {
		this(recordName, Reference.MCAssetVer);
	}

	public ItemEtFuturumRecord(String recordName, String assetVer) {
		super(recordName);
		this.assetVer = assetVer;
		setTextureName("music_disc_" + recordName);
		setUnlocalizedName("record");
		setCreativeTab(EtFuturum.creativeTabItems);
	}

	@Override
	public ResourceLocation getRecordResource(String name) {
		return new ResourceLocation(assetVer + ":music_disc." + recordName);
	}

}
