package com.coolfreeze23.vbparity.fmgmt.methods;

public record ClientInfo(Integer connectionId) {
    public static ClientInfo of(Integer connectionId) {
        return new ClientInfo(connectionId);
    }
}
