package com.coolfreeze23.vbparity.fdata.text;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.contents.DataSource;
import net.minecraft.network.chat.contents.NbtContents;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * FIN-SERVER-13. An {@code nbt} text component read with the current game's codec: it also has the {@code plain}
 * flag, shows SNBT (highlighted, or unstyled with {@code plain}) and {@code interpret} decodes the NBT value itself as a
 * component. Switch {@code native_nbt_text} off: the 1.21.1 rendering.
 */
public class NativeNbtContents extends NbtContents {
    private static final Logger LOGGER = LogUtils.getLogger();
    private final boolean plain;
    @Nullable
    private final NbtPathArgument.NbtPath path;

    public NativeNbtContents(String nbtPath, boolean interpreting, boolean plain, Optional<Component> separator, DataSource dataSource) {
        super(nbtPath, interpreting, separator, dataSource);
        this.plain = plain;
        this.path = compile(nbtPath);
    }

    @Nullable
    static NbtPathArgument.NbtPath compile(String pattern) {
        try {
            return new NbtPathArgument().parse(new StringReader(pattern));
        } catch (CommandSyntaxException | RuntimeException e) {
            return null;
        }
    }

    public boolean isPlain() {
        return this.plain;
    }

    @Override
    public ComponentContents.Type<?> type() {
        return NativeTextTypes.NBT;
    }

    @Override
    public boolean equals(Object other) {
        return super.equals(other) && (!(other instanceof NativeNbtContents n) ? !this.plain : n.plain == this.plain);
    }

    @Override
    public int hashCode() {
        return 31 * super.hashCode() + (this.plain ? 1 : 0);
    }

    @Override
    public String toString() {
        return "nbt{" + this.getDataSource() + ", interpreting=" + this.isInterpreting() + ", plain=" + this.plain + ", separator=" + this.getSeparator() + "}";
    }

    @Override
    public MutableComponent resolve(@Nullable CommandSourceStack source, @Nullable Entity entity, int recursionDepth) throws CommandSyntaxException {
        if (!ParityConfig.on(ParityConfig.NATIVE_NBT_TEXT)) {
            return super.resolve(source, entity, recursionDepth);
        }
        if (source == null || this.path == null) {
            return Component.empty();
        }
        NbtPathArgument.NbtPath compiled = this.path;
        Stream<Tag> elements = this.getDataSource().getData(source).flatMap(t -> {
            try {
                return compiled.get(t).stream();
            } catch (CommandSyntaxException e) {
                return Stream.empty();
            }
        });
        Component separator = ComponentUtils.updateForEntity(source, this.getSeparator(), entity, recursionDepth)
            .<Component>map(c -> c).orElse(ComponentUtils.DEFAULT_NO_STYLE_SEPARATOR);
        List<Tag> tags = elements.toList();
        MutableComponent out = null;
        if (this.isInterpreting()) {
            RegistryOps<Tag> ops = source.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            for (Tag tag : tags) {
                MutableComponent part;
                try {
                    Component component = ComponentSerialization.CODEC.parse(ops, tag).getOrThrow();
                    part = ComponentUtils.updateForEntity(source, component, entity, recursionDepth);
                } catch (Exception e) {
                    LOGGER.warn("Failed to parse component: {}", tag, e);
                    continue;
                }
                out = out == null ? part : out.append(separator).append(part);
            }
        } else {
            for (Tag tag : tags) {
                MutableComponent part = NativeTagText.visit(tag, this.plain);
                out = out == null ? part : out.append(separator).append(part);
            }
        }
        return out == null ? Component.empty() : out;
    }
}
