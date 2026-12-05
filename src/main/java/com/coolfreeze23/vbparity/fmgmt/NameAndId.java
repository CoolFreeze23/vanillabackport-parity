package com.coolfreeze23.vbparity.fmgmt;

import com.mojang.authlib.GameProfile;
import java.util.UUID;

/** The current game's {@code NameAndId}: a player's id and name (1.21.1 stores them as a {@link GameProfile}). */
public record NameAndId(UUID id, String name) {
    public NameAndId(GameProfile profile) {
        this(profile.getId(), profile.getName());
    }

    public GameProfile toProfile() {
        return new GameProfile(this.id, this.name);
    }

    @Override
    public String toString() {
        return "NameAndId[id=" + this.id + ", name=" + this.name + "]";
    }
}
