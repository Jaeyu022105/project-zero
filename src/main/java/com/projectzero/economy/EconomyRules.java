package com.projectzero.economy;

import net.minecraft.resources.ResourceLocation;

/** Central balance values for the Marks economy. */
public final class EconomyRules {
    private EconomyRules() {}

    public static final ResourceLocation CURRENCY_ID = ResourceLocation.fromNamespaceAndPath("projectzero", "currency");
    public static final long NOTICE_CHANGE_THRESHOLD = 100L;
    public static final long LICENSE_REISSUE_FEE = 250L;
}
