package com.coolfreeze23.vbparity.fmgmt.api;

import java.net.URI;

public final class ReferenceUtil {
    private ReferenceUtil() {
    }

    public static URI createLocalReference(String typeId) {
        return URI.create("#/components/schemas/" + typeId);
    }
}
