package com.eternalcode.core.feature.invsee;

import com.cryptomorin.xseries.XMaterial;
import com.eternalcode.core.util.MaterialUtil;
import eu.okaeri.configs.OkaeriConfig;
import eu.okaeri.configs.annotation.Comment;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.bukkit.Material;

@Getter
@Accessors(fluent = true)
public class InvseeConfig extends OkaeriConfig implements InvseeSettings {
    @Comment("# Material of the items filling the unused slots of the inspection inventory.")
    public Material fillerMaterial = MaterialUtil.parseRequired(XMaterial.GRAY_STAINED_GLASS_PANE);
}
