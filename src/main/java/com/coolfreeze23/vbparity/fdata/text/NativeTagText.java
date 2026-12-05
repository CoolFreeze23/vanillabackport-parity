package com.coolfreeze23.vbparity.fdata.text;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagVisitor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * The current game's {@code TextComponentTagVisitor} (no indentation): SNBT as text, either highlighted (keys aqua,
 * strings green, numbers gold, type letters red) or plain. Strings are quoted with the game's {@code StringTag.quoteAndEscape}.
 */
public final class NativeTagText implements TagVisitor {
    private static final Pattern SIMPLE_VALUE = Pattern.compile("[A-Za-z0-9._+-]+");
    private static final Style KEY = Style.EMPTY.withColor(ChatFormatting.AQUA);
    private static final Style STRING = Style.EMPTY.withColor(ChatFormatting.GREEN);
    private static final Style NUMBER = Style.EMPTY.withColor(ChatFormatting.GOLD);
    private static final Style NUMBER_TYPE = Style.EMPTY.withColor(ChatFormatting.RED);
    private static final Style FOLDED = Style.EMPTY.withColor(ChatFormatting.GRAY);

    private final boolean plain;
    private int depth;
    private final MutableComponent result = Component.empty();

    private NativeTagText(boolean plain) {
        this.plain = plain;
    }

    /** The tag as native text: rich (highlighted) or plain SNBT. */
    public static MutableComponent visit(Tag tag, boolean plain) {
        NativeTagText visitor = new NativeTagText(plain);
        tag.accept(visitor);
        return visitor.result;
    }

    private Style style(Style rich) {
        return this.plain ? Style.EMPTY : rich;
    }

    private void text(String text) {
        this.result.append(Component.literal(text));
    }

    private void styled(String text, Style rich) {
        this.result.append(Component.literal(text).withStyle(this.style(rich)));
    }

    private void suffix(String letter) {
        this.styled(letter, NUMBER_TYPE);
    }

    private void folded() {
        this.styled("<...>", FOLDED);
    }

    @Override
    public void visitString(StringTag tag) {
        String quoted = StringTag.quoteAndEscape(tag.getAsString());
        String quote = quoted.substring(0, 1);
        this.text(quote);
        this.styled(quoted.substring(1, quoted.length() - 1), STRING);
        this.text(quote);
    }

    @Override
    public void visitByte(ByteTag tag) {
        this.styled(String.valueOf(tag.getAsByte()), NUMBER);
        this.suffix("b");
    }

    @Override
    public void visitShort(ShortTag tag) {
        this.styled(String.valueOf(tag.getAsShort()), NUMBER);
        this.suffix("s");
    }

    @Override
    public void visitInt(IntTag tag) {
        this.styled(String.valueOf(tag.getAsInt()), NUMBER);
    }

    @Override
    public void visitLong(LongTag tag) {
        this.styled(String.valueOf(tag.getAsLong()), NUMBER);
        this.suffix("L");
    }

    @Override
    public void visitFloat(FloatTag tag) {
        this.styled(String.valueOf(tag.getAsFloat()), NUMBER);
        this.suffix("f");
    }

    @Override
    public void visitDouble(DoubleTag tag) {
        this.styled(String.valueOf(tag.getAsDouble()), NUMBER);
        this.suffix("d");
    }

    @Override
    public void visitByteArray(ByteArrayTag tag) {
        this.text("[");
        this.suffix("B");
        this.text(";");
        byte[] data = tag.getAsByteArray();
        for (int i = 0; i < data.length && i < 128; i++) {
            this.text(" ");
            this.styled(String.valueOf(data[i]), NUMBER);
            this.suffix("b");
            if (i != data.length - 1) {
                this.text(",");
            }
        }
        if (data.length > 128) {
            this.folded();
        }
        this.text("]");
    }

    @Override
    public void visitIntArray(IntArrayTag tag) {
        this.text("[");
        this.suffix("I");
        this.text(";");
        int[] data = tag.getAsIntArray();
        for (int i = 0; i < data.length && i < 128; i++) {
            this.text(" ");
            this.styled(String.valueOf(data[i]), NUMBER);
            if (i != data.length - 1) {
                this.text(",");
            }
        }
        if (data.length > 128) {
            this.folded();
        }
        this.text("]");
    }

    @Override
    public void visitLongArray(LongArrayTag tag) {
        this.text("[");
        this.suffix("L");
        this.text(";");
        long[] data = tag.getAsLongArray();
        for (int i = 0; i < data.length && i < 128; i++) {
            this.text(" ");
            this.styled(String.valueOf(data[i]), NUMBER);
            this.suffix("L");
            if (i != data.length - 1) {
                this.text(",");
            }
        }
        if (data.length > 128) {
            this.folded();
        }
        this.text("]");
    }

    private static boolean shouldWrapListElements(ListTag list) {
        if (list.size() >= 8) {
            return false;
        }
        for (Tag element : list) {
            if (!(element instanceof NumericTag)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void visitList(ListTag tag) {
        if (tag.isEmpty()) {
            this.text("[");
            this.text("]");
        } else if (this.depth >= 64) {
            this.text("[");
            this.folded();
            this.text("]");
        } else if (!shouldWrapListElements(tag)) {
            this.text("[");
            for (int i = 0; i < tag.size(); i++) {
                if (i != 0) {
                    this.text(",");
                    this.text(" ");
                }
                this.sub(tag.get(i));
            }
            this.text("]");
        } else {
            this.text("[");
            for (int i = 0; i < tag.size() && i < 128; i++) {
                this.text("");
                this.sub(tag.get(i));
                if (i != tag.size() - 1) {
                    this.text(",");
                    this.text(" ");
                }
            }
            if (tag.size() > 128) {
                this.text("");
                this.folded();
            }
            this.text("]");
        }
    }

    @Override
    public void visitCompound(CompoundTag tag) {
        if (tag.isEmpty()) {
            this.text("{");
            this.text("}");
        } else if (this.depth >= 64) {
            this.text("{");
            this.folded();
            this.text("}");
        } else {
            this.text("{");
            Collection<String> keys = tag.getAllKeys();
            if (com.mojang.logging.LogUtils.getLogger().isDebugEnabled()) {
                List<String> sorted = new ArrayList<>(keys);
                Collections.sort(sorted);
                keys = sorted;
            }
            Iterator<String> iterator = keys.iterator();
            while (iterator.hasNext()) {
                String key = iterator.next();
                this.text("");
                this.key(key);
                this.text(":");
                this.text(" ");
                this.sub(tag.get(key));
                if (iterator.hasNext()) {
                    this.text(",");
                    this.text(" ");
                }
            }
            this.text("}");
        }
    }

    private void key(String key) {
        if (SIMPLE_VALUE.matcher(key).matches()) {
            this.styled(key, KEY);
        } else {
            String quoted = StringTag.quoteAndEscape(key);
            String quote = quoted.substring(0, 1);
            this.result.append(Component.literal(quote).append(Component.literal(quoted.substring(1, quoted.length() - 1)).withStyle(this.style(KEY)))
                .append(quote));
        }
    }

    private void sub(Tag tag) {
        this.depth++;
        try {
            tag.accept(this);
        } finally {
            this.depth--;
        }
    }

    @Override
    public void visitEnd(EndTag tag) {
    }
}
