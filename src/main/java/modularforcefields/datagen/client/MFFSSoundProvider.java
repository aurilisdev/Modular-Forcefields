package modularforcefields.datagen.client;

import modularforcefields.ModularForcefields;
import net.minecraft.data.PackOutput;
import voltaic.datagen.utils.client.BaseSoundProvider;

public class MFFSSoundProvider extends BaseSoundProvider {

    // 1.21.4: the ExistingFileHelper constructor parameter is gone along with the
    // helper.
    public MFFSSoundProvider(PackOutput output) {
	super(output, ModularForcefields.ID);
    }

    @Override
    public void registerSounds() {

    }

}
