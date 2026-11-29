package com.coolfreeze23.vbparity.systems.text;

import com.google.common.primitives.UnsignedBytes;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-29. The current game's SNBT grammar ({@code nbt/SnbtGrammar} + {@code SnbtOperations}, a packrat grammar) as a
 * hand-written parser with the same ordered choices, cuts, whitespace rules, value callbacks and longest-position error
 * reporting, producing 1.21.1 tags.
 * <p>
 * The current game keeps mixed-type lists in memory and wraps their elements in {@code {"":value}} compounds when it
 * writes them; 1.21.1 lists are single-typed, so a mixed list is built through {@code NbtOps.createList}, which produces
 * exactly that wrapped form (and {@code NbtOps} unwraps it again for codecs).
 */
public final class NativeSnbt {
    private static final DynamicCommandExceptionType ERROR_NUMBER_PARSE_FAILURE = new DynamicCommandExceptionType(
        m -> Component.translatableEscape("snbt.parser.number_parse_failure", m));
    private static final DynamicCommandExceptionType ERROR_EXPECTED_HEX_ESCAPE = new DynamicCommandExceptionType(
        l -> Component.translatableEscape("snbt.parser.expected_hex_escape", l));
    private static final DynamicCommandExceptionType ERROR_INVALID_CODEPOINT = new DynamicCommandExceptionType(
        c -> Component.translatableEscape("snbt.parser.invalid_codepoint", c));
    private static final DynamicCommandExceptionType ERROR_NO_SUCH_OPERATION = new DynamicCommandExceptionType(
        o -> Component.translatableEscape("snbt.parser.no_such_operation", o));
    private static final SimpleCommandExceptionType ERROR_EXPECTED_INTEGER_TYPE = simple("snbt.parser.expected_integer_type");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_FLOAT_TYPE = simple("snbt.parser.expected_float_type");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_NON_NEGATIVE_NUMBER = simple("snbt.parser.expected_non_negative_number");
    private static final SimpleCommandExceptionType ERROR_INVALID_CHARACTER_NAME = simple("snbt.parser.invalid_character_name");
    private static final SimpleCommandExceptionType ERROR_INVALID_ARRAY_ELEMENT_TYPE = simple("snbt.parser.invalid_array_element_type");
    private static final SimpleCommandExceptionType ERROR_INVALID_UNQUOTED_START = simple("snbt.parser.invalid_unquoted_start");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_UNQUOTED_STRING = simple("snbt.parser.expected_unquoted_string");
    private static final SimpleCommandExceptionType ERROR_INVALID_STRING_CONTENTS = simple("snbt.parser.invalid_string_contents");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_BINARY_NUMERAL = simple("snbt.parser.expected_binary_numeral");
    /** The current game's key really is spelled this way in code (its language file has "undescore"). */
    private static final SimpleCommandExceptionType ERROR_UNDERSCORE_NOT_ALLOWED = simple("snbt.parser.underscore_not_allowed");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_DECIMAL_NUMERAL = simple("snbt.parser.expected_decimal_numeral");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_HEX_NUMERAL = simple("snbt.parser.expected_hex_numeral");
    private static final SimpleCommandExceptionType ERROR_EMPTY_KEY = simple("snbt.parser.empty_key");
    private static final SimpleCommandExceptionType ERROR_LEADING_ZERO_NOT_ALLOWED = simple("snbt.parser.leading_zero_not_allowed");
    private static final SimpleCommandExceptionType ERROR_INFINITY_NOT_ALLOWED = simple("snbt.parser.infinity_not_allowed");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_STRING_UUID = simple("snbt.parser.expected_string_uuid");
    private static final SimpleCommandExceptionType ERROR_EXPECTED_NUMBER_OR_BOOLEAN = simple("snbt.parser.expected_number_or_boolean");
    public static final SimpleCommandExceptionType ERROR_EXPECTED_COMPOUND = simple("argument.nbt.expected.compound");
    private static final Pattern UNICODE_NAME = Pattern.compile("[-a-zA-Z0-9 ]+");
    private static final HexFormat HEX_ESCAPE = HexFormat.of().withUpperCase();
    private static final Pattern UNQUOTED_KEY_MATCH = Pattern.compile("[A-Za-z._]+[A-Za-z0-9._+-]*");

    private NativeSnbt() {
    }

    private static SimpleCommandExceptionType simple(String key) {
        return new SimpleCommandExceptionType(Component.translatable(key));
    }

    // ---- entry points (native TagParser) ----

    /** Native {@code TagParser.parseAsArgument}: one literal, the reader stays after it. */
    public static Tag parseAsArgument(StringReader reader) throws CommandSyntaxException {
        State st = new State(reader);
        Tag result = literal(st);
        if (result == null) {
            throw st.failure();
        }
        return result;
    }

    /** Native {@code TagParser.parseFully}. */
    public static Tag parseFully(StringReader reader) throws CommandSyntaxException {
        Tag result = parseAsArgument(reader);
        reader.skipWhitespace();
        if (reader.canRead()) {
            throw TagParser.ERROR_TRAILING_DATA.createWithContext(reader);
        }
        return result;
    }

    public static Tag parseFully(String input) throws CommandSyntaxException {
        return parseFully(new StringReader(input));
    }

    /** Native {@code TagParser.parseCompoundFully}. */
    public static CompoundTag parseCompoundFully(StringReader reader) throws CommandSyntaxException {
        Tag result = parseFully(reader);
        if (result instanceof CompoundTag compound) {
            return compound;
        }
        throw ERROR_EXPECTED_COMPOUND.createWithContext(reader);
    }

    public static CompoundTag parseCompoundFully(String input) throws CommandSyntaxException {
        return parseCompoundFully(new StringReader(input));
    }

    /** Native {@code TagParser.parseCompoundAsArgument}. */
    public static CompoundTag parseCompoundAsArgument(StringReader reader) throws CommandSyntaxException {
        Tag result = parseAsArgument(reader);
        if (result instanceof CompoundTag compound) {
            return compound;
        }
        throw ERROR_EXPECTED_COMPOUND.createWithContext(reader);
    }

    // ---- printing (native StringTag.quoteAndEscape and StringTagVisitor key quoting) ----

    @Nullable
    public static String escapeControlCharacters(char c) {
        return switch (c) {
            case '\b' -> "b";
            case '\t' -> "t";
            case '\n' -> "n";
            case '\f' -> "f";
            case '\r' -> "r";
            default -> c < ' ' ? "x" + HEX_ESCAPE.toHexDigits((byte) c) : null;
        };
    }

    public static String quoteAndEscape(String input) {
        StringBuilder result = new StringBuilder();
        int quoteMarkIndex = result.length();
        result.append(' ');
        char quote = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '\\') {
                result.append("\\\\");
            } else if (c != '"' && c != '\'') {
                String escaped = escapeControlCharacters(c);
                if (escaped != null) {
                    result.append('\\').append(escaped);
                } else {
                    result.append(c);
                }
            } else {
                if (quote == 0) {
                    quote = c == '"' ? '\'' : '"';
                }
                if (quote == c) {
                    result.append('\\');
                }
                result.append(c);
            }
        }
        if (quote == 0) {
            quote = '"';
        }
        result.setCharAt(quoteMarkIndex, quote);
        result.append(quote);
        return result.toString();
    }

    public static String escapeKey(String key) {
        if (!key.equalsIgnoreCase("true") && !key.equalsIgnoreCase("false") && UNQUOTED_KEY_MATCH.matcher(key).matches()) {
            return key;
        }
        return quoteAndEscape(key);
    }

    // ---- parser state: cursor, longest-only error collector ----

    private interface Err {
        CommandSyntaxException create(StringReader at);
    }

    private static final class State {
        final StringReader in;
        private int lastCursor = -1;
        private final List<Err> errors = new ArrayList<>();

        State(StringReader in) {
            this.in = in;
        }

        int mark() {
            return in.getCursor();
        }

        void restore(int mark) {
            in.setCursor(mark);
        }

        void store(int cursor, Err error) {
            if (cursor > lastCursor) {
                lastCursor = cursor;
                errors.clear();
            }
            if (cursor == lastCursor) {
                errors.add(error);
            }
        }

        void store(Err error) {
            store(in.getCursor(), error);
        }

        CommandSyntaxException failure() {
            if (errors.isEmpty()) {
                throw new IllegalStateException("Failed to parse: no errors");
            }
            StringReader at = new StringReader(in.getString());
            at.setCursor(lastCursor);
            return errors.get(0).create(at);
        }
    }

    private static Err simpleErr(SimpleCommandExceptionType type) {
        return type::createWithContext;
    }

    private static Err dynErr(DynamicCommandExceptionType type, Object arg) {
        return r -> type.createWithContext(r, arg);
    }

    // ---- terminals ----

    /** {@code StringReaderTerms.character(s)}: skips whitespace, then needs one of the characters. */
    private static boolean ch(State st, char a, char b, String joined) {
        st.in.skipWhitespace();
        int cursor = st.mark();
        if (st.in.canRead()) {
            char c = st.in.read();
            if (c == a || c == b) {
                return true;
            }
        }
        st.store(cursor, r -> CommandSyntaxException.BUILT_IN_EXCEPTIONS.literalIncorrect().createWithContext(r, joined));
        st.restore(cursor);
        return false;
    }

    private static boolean ch(State st, char a) {
        return ch(st, a, a, String.valueOf(a));
    }

    private static boolean ch(State st, char a, char b) {
        return ch(st, a, b, a + "|" + b);
    }

    /** Silent positive look-ahead of one character after whitespace. */
    private interface CharTest {
        boolean test(char c);
    }

    private static boolean peek(State st, CharTest test) {
        int mark = st.mark();
        st.in.skipWhitespace();
        boolean ok = st.in.canRead() && test.test(st.in.read());
        st.restore(mark);
        return ok;
    }

    private static boolean canStartNumber(char c) {
        return switch (c) {
            case '+', '-', '.', '0', '1', '2', '3', '4', '5', '6', '7', '8', '9' -> true;
            default -> false;
        };
    }

    private enum Base {
        BINARY(2), DECIMAL(10), HEX(16);

        final int radix;

        Base(int radix) {
            this.radix = radix;
        }

        boolean accepts(char c) {
            return switch (this) {
                case BINARY -> c == '0' || c == '1' || c == '_';
                case DECIMAL -> c >= '0' && c <= '9' || c == '_';
                case HEX -> c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F' || c == '_';
            };
        }

        SimpleCommandExceptionType noValue() {
            return switch (this) {
                case BINARY -> ERROR_EXPECTED_BINARY_NUMERAL;
                case DECIMAL -> ERROR_EXPECTED_DECIMAL_NUMERAL;
                case HEX -> ERROR_EXPECTED_HEX_NUMERAL;
            };
        }
    }

    /** {@code NumberRunParseRule}: skips whitespace; no leading or trailing underscore. */
    @Nullable
    private static String numeral(State st, Base base) {
        st.in.skipWhitespace();
        String full = st.in.getString();
        int start = st.mark();
        int pos = start;
        while (pos < full.length() && base.accepts(full.charAt(pos))) {
            pos++;
        }
        if (pos == start) {
            st.store(simpleErr(base.noValue()));
            return null;
        }
        if (full.charAt(start) == '_' || full.charAt(pos - 1) == '_') {
            st.store(simpleErr(ERROR_UNDERSCORE_NOT_ALLOWED));
            return null;
        }
        st.in.setCursor(pos);
        return full.substring(start, pos);
    }

    private enum Sign {
        PLUS, MINUS
    }

    private enum Signedness {
        SIGNED, UNSIGNED
    }

    private enum TypeSuffix {
        FLOAT, DOUBLE, BYTE, SHORT, INT, LONG
    }

    private record IntegerSuffix(@Nullable Signedness signed, @Nullable TypeSuffix type) {
        static final IntegerSuffix EMPTY = new IntegerSuffix(null, null);
    }

    private record Signed(Sign sign, String value) {
    }

    @Nullable
    private static Sign sign(State st) {
        int mark = st.mark();
        if (ch(st, '+')) {
            return Sign.PLUS;
        }
        st.restore(mark);
        if (ch(st, '-')) {
            return Sign.MINUS;
        }
        st.restore(mark);
        return null;
    }

    private static Sign optionalSign(State st) {
        int mark = st.mark();
        Sign s = sign(st);
        if (s == null) {
            st.restore(mark);
            return Sign.PLUS;
        }
        return s;
    }

    @Nullable
    private static TypeSuffix integerTypeLetter(State st) {
        int mark = st.mark();
        if (ch(st, 'b', 'B')) {
            return TypeSuffix.BYTE;
        }
        st.restore(mark);
        if (ch(st, 's', 'S')) {
            return TypeSuffix.SHORT;
        }
        st.restore(mark);
        if (ch(st, 'i', 'I')) {
            return TypeSuffix.INT;
        }
        st.restore(mark);
        if (ch(st, 'l', 'L')) {
            return TypeSuffix.LONG;
        }
        st.restore(mark);
        return null;
    }

    @Nullable
    private static IntegerSuffix integerSuffix(State st) {
        int mark = st.mark();
        if (ch(st, 'u', 'U')) {
            TypeSuffix t = integerTypeLetter(st);
            if (t != null) {
                return new IntegerSuffix(Signedness.UNSIGNED, t);
            }
        }
        st.restore(mark);
        if (ch(st, 's', 'S')) {
            TypeSuffix t = integerTypeLetter(st);
            if (t != null) {
                return new IntegerSuffix(Signedness.SIGNED, t);
            }
        }
        st.restore(mark);
        TypeSuffix single = integerTypeLetter(st);
        if (single != null) {
            return new IntegerSuffix(null, single);
        }
        st.restore(mark);
        return null;
    }

    private record IntegerLiteral(Sign sign, Base base, String digits, IntegerSuffix suffix) {
        Signedness signedOrDefault() {
            if (suffix.signed != null) {
                return suffix.signed;
            }
            return base == Base.DECIMAL ? Signedness.SIGNED : Signedness.UNSIGNED;
        }

        String cleanupDigits() {
            boolean underscores = digits.indexOf('_') != -1;
            if (sign != Sign.MINUS && !underscores) {
                return digits;
            }
            StringBuilder result = new StringBuilder();
            if (sign == Sign.MINUS) {
                result.append('-');
            }
            appendClean(result, digits);
            return result.toString();
        }

        @Nullable
        Number create(State st, TypeSuffix type) {
            boolean signed = signedOrDefault() == Signedness.SIGNED;
            if (!signed && sign == Sign.MINUS) {
                st.store(simpleErr(ERROR_EXPECTED_NON_NEGATIVE_NUMBER));
                return null;
            }
            String fixed = cleanupDigits();
            int radix = base.radix;
            try {
                if (signed) {
                    return switch (type) {
                        case BYTE -> Byte.parseByte(fixed, radix);
                        case SHORT -> Short.parseShort(fixed, radix);
                        case INT -> Integer.parseInt(fixed, radix);
                        case LONG -> Long.parseLong(fixed, radix);
                        default -> {
                            st.store(simpleErr(ERROR_EXPECTED_INTEGER_TYPE));
                            yield null;
                        }
                    };
                }
                return switch (type) {
                    case BYTE -> UnsignedBytes.parseUnsignedByte(fixed, radix);
                    case SHORT -> parseUnsignedShort(fixed, radix);
                    case INT -> Integer.parseUnsignedInt(fixed, radix);
                    case LONG -> Long.parseUnsignedLong(fixed, radix);
                    default -> {
                        st.store(simpleErr(ERROR_EXPECTED_INTEGER_TYPE));
                        yield null;
                    }
                };
            } catch (NumberFormatException e) {
                st.store(dynErr(ERROR_NUMBER_PARSE_FAILURE, e.getMessage()));
                return null;
            }
        }
    }

    private static short parseUnsignedShort(String string, int radix) {
        int parse = Integer.parseInt(string, radix);
        if (parse >> 16 == 0) {
            return (short) parse;
        }
        throw new NumberFormatException("out of range: " + parse);
    }

    private static void appendClean(StringBuilder out, String contents) {
        if (contents.indexOf('_') == -1) {
            out.append(contents);
            return;
        }
        for (int i = 0; i < contents.length(); i++) {
            char c = contents.charAt(i);
            if (c != '_') {
                out.append(c);
            }
        }
    }

    /** {@code integer_literal}: sign? ( '0' ↑ ( [xX] ↑ hex | [bB] binary | decimal ↑ fail | "0" ) | decimal ) suffix? */
    @Nullable
    private static IntegerLiteral integerLiteral(State st) {
        int start = st.mark();
        Sign sign = optionalSign(st);
        int altMark = st.mark();
        Base base = null;
        String digits = null;
        boolean cut = false;
        if (ch(st, '0')) {
            cut = true;
            int innerMark = st.mark();
            boolean innerCut = false;
            if (ch(st, 'x', 'X')) {
                innerCut = true;
                String hex = numeral(st, Base.HEX);
                if (hex != null) {
                    base = Base.HEX;
                    digits = hex;
                }
            }
            if (base == null) {
                st.restore(innerMark);
                if (!innerCut) {
                    if (ch(st, 'b', 'B')) {
                        String bin = numeral(st, Base.BINARY);
                        if (bin != null) {
                            base = Base.BINARY;
                            digits = bin;
                        }
                    }
                    if (base == null) {
                        st.restore(innerMark);
                        String dec = numeral(st, Base.DECIMAL);
                        if (dec != null) {
                            innerCut = true;
                            st.store(simpleErr(ERROR_LEADING_ZERO_NOT_ALLOWED));
                        }
                        st.restore(innerMark);
                        if (!innerCut) {
                            base = Base.DECIMAL;
                            digits = "0";
                        }
                    }
                }
            }
        }
        if (base == null) {
            st.restore(altMark);
            if (!cut) {
                String dec = numeral(st, Base.DECIMAL);
                if (dec != null) {
                    base = Base.DECIMAL;
                    digits = dec;
                }
            }
        }
        if (base == null) {
            st.restore(start);
            return null;
        }
        int suffixMark = st.mark();
        IntegerSuffix suffix = integerSuffix(st);
        if (suffix == null) {
            st.restore(suffixMark);
            suffix = IntegerSuffix.EMPTY;
        }
        return new IntegerLiteral(sign, base, digits, suffix);
    }

    @Nullable
    private static TypeSuffix floatTypeSuffix(State st) {
        int mark = st.mark();
        if (ch(st, 'f', 'F')) {
            return TypeSuffix.FLOAT;
        }
        st.restore(mark);
        if (ch(st, 'd', 'D')) {
            return TypeSuffix.DOUBLE;
        }
        st.restore(mark);
        return null;
    }

    @Nullable
    private static Signed exponent(State st) {
        int mark = st.mark();
        if (!ch(st, 'e', 'E')) {
            st.restore(mark);
            return null;
        }
        Sign sign = optionalSign(st);
        String value = numeral(st, Base.DECIMAL);
        if (value == null) {
            st.restore(mark);
            return null;
        }
        return new Signed(sign, value);
    }

    @Nullable
    private static String optionalNumeral(State st) {
        int mark = st.mark();
        String v = numeral(st, Base.DECIMAL);
        if (v == null) {
            st.restore(mark);
        }
        return v;
    }

    @Nullable
    private static Signed optionalExponent(State st) {
        int mark = st.mark();
        Signed v = exponent(st);
        if (v == null) {
            st.restore(mark);
        }
        return v;
    }

    @Nullable
    private static TypeSuffix optionalFloatSuffix(State st) {
        int mark = st.mark();
        TypeSuffix v = floatTypeSuffix(st);
        if (v == null) {
            st.restore(mark);
        }
        return v;
    }

    /** {@code float_literal}, four ordered alternatives with native cuts, then {@code createFloat}. */
    @Nullable
    private static Tag floatLiteral(State st) {
        int start = st.mark();
        Sign sign = optionalSign(st);
        int altMark = st.mark();
        boolean cut = false;
        boolean ok = false;
        String whole = null;
        String fraction = null;
        Signed exp = null;
        TypeSuffix suffix = null;
        String w = numeral(st, Base.DECIMAL);
        if (w != null && ch(st, '.')) {
            cut = true;
            whole = w;
            fraction = optionalNumeral(st);
            exp = optionalExponent(st);
            suffix = optionalFloatSuffix(st);
            ok = true;
        }
        if (!ok) {
            st.restore(altMark);
            if (!cut) {
                if (ch(st, '.')) {
                    cut = true;
                    String f = numeral(st, Base.DECIMAL);
                    if (f != null) {
                        fraction = f;
                        exp = optionalExponent(st);
                        suffix = optionalFloatSuffix(st);
                        ok = true;
                    }
                }
                if (!ok) {
                    st.restore(altMark);
                    if (!cut) {
                        String w3 = numeral(st, Base.DECIMAL);
                        if (w3 != null) {
                            Signed e = exponent(st);
                            if (e != null) {
                                cut = true;
                                whole = w3;
                                exp = e;
                                suffix = optionalFloatSuffix(st);
                                ok = true;
                            }
                        }
                        if (!ok) {
                            st.restore(altMark);
                            if (!cut) {
                                String w4 = numeral(st, Base.DECIMAL);
                                if (w4 != null) {
                                    Signed e = optionalExponent(st);
                                    TypeSuffix t = floatTypeSuffix(st);
                                    if (t != null) {
                                        whole = w4;
                                        exp = e;
                                        suffix = t;
                                        ok = true;
                                    }
                                }
                                if (!ok) {
                                    st.restore(altMark);
                                }
                            }
                        }
                    }
                }
            }
        }
        if (!ok) {
            st.restore(start);
            return null;
        }
        Tag result = createFloat(st, sign, whole, fraction, exp, suffix);
        if (result == null) {
            st.restore(start);
        }
        return result;
    }

    @Nullable
    private static Tag createFloat(State st, Sign sign, @Nullable String whole, @Nullable String fraction, @Nullable Signed exponent,
                                   @Nullable TypeSuffix suffix) {
        StringBuilder result = new StringBuilder();
        if (sign == Sign.MINUS) {
            result.append('-');
        }
        if (whole != null) {
            appendClean(result, whole);
        }
        if (fraction != null) {
            result.append('.');
            appendClean(result, fraction);
        }
        if (exponent != null) {
            result.append('e');
            if (exponent.sign() == Sign.MINUS) {
                result.append('-');
            }
            appendClean(result, exponent.value());
        }
        try {
            String contents = result.toString();
            if (suffix == null || suffix == TypeSuffix.DOUBLE) {
                double value = Double.parseDouble(contents);
                if (!Double.isFinite(value)) {
                    st.store(simpleErr(ERROR_INFINITY_NOT_ALLOWED));
                    return null;
                }
                return DoubleTag.valueOf(value);
            }
            if (suffix == TypeSuffix.FLOAT) {
                float value = Float.parseFloat(contents);
                if (!Float.isFinite(value)) {
                    st.store(simpleErr(ERROR_INFINITY_NOT_ALLOWED));
                    return null;
                }
                return FloatTag.valueOf(value);
            }
            st.store(simpleErr(ERROR_EXPECTED_FLOAT_TYPE));
            return null;
        } catch (NumberFormatException e) {
            st.store(dynErr(ERROR_NUMBER_PARSE_FAILURE, e.getMessage()));
            return null;
        }
    }

    // ---- strings ----

    /** {@code GreedyPredicateParseRule}: no whitespace skip. */
    @Nullable
    private static String greedy(State st, int min, int max, CharTest accepted, Err error) {
        String full = st.in.getString();
        int start = st.mark();
        int pos = start;
        while (pos < full.length() && accepted.test(full.charAt(pos)) && pos - start < max) {
            pos++;
        }
        if (pos - start < min) {
            st.store(error);
            return null;
        }
        st.in.setCursor(pos);
        return full.substring(start, pos);
    }

    private static boolean isHex(char c) {
        return c >= '0' && c <= '9' || c >= 'a' && c <= 'f' || c >= 'A' && c <= 'F';
    }

    private static final char[] SIMPLE_ESCAPES = {'b', 's', 't', 'n', 'f', 'r', '\\', '\'', '"'};
    private static final String[] SIMPLE_ESCAPE_VALUES = {"\b", " ", "\t", "\n", "\f", "\r", "\\", "'", "\""};

    /** {@code string_escape_sequence} (after the backslash). Returns null on failure, also when its callback fails. */
    @Nullable
    private static String escape(State st) {
        int mark = st.mark();
        for (int i = 0; i < SIMPLE_ESCAPES.length; i++) {
            if (ch(st, SIMPLE_ESCAPES[i])) {
                return SIMPLE_ESCAPE_VALUES[i];
            }
            st.restore(mark);
        }
        int[] sizes = {2, 4, 8};
        char[] letters = {'x', 'u', 'U'};
        for (int i = 0; i < 3; i++) {
            if (ch(st, letters[i])) {
                int size = sizes[i];
                String hex = greedy(st, size, size, NativeSnbt::isHex, dynErr(ERROR_EXPECTED_HEX_ESCAPE, String.valueOf(size)));
                if (hex != null) {
                    int codePoint = HexFormat.fromHexDigits(hex);
                    if (!Character.isValidCodePoint(codePoint)) {
                        st.store(dynErr(ERROR_INVALID_CODEPOINT, String.format(Locale.ROOT, "U+%08X", codePoint)));
                        return null;
                    }
                    return Character.toString(codePoint);
                }
            }
            st.restore(mark);
        }
        if (ch(st, 'N') && ch(st, '{')) {
            String name = unicodeName(st);
            if (name != null && ch(st, '}')) {
                int codePoint;
                try {
                    codePoint = Character.codePointOf(name);
                } catch (IllegalArgumentException e) {
                    st.store(simpleErr(ERROR_INVALID_CHARACTER_NAME));
                    return null;
                }
                return Character.toString(codePoint);
            }
        }
        st.restore(mark);
        return null;
    }

    @Nullable
    private static String unicodeName(State st) {
        String full = st.in.getString();
        Matcher matcher = UNICODE_NAME.matcher(full).region(st.mark(), full.length());
        if (!matcher.lookingAt()) {
            st.store(simpleErr(ERROR_INVALID_CHARACTER_NAME));
            return null;
        }
        st.in.setCursor(matcher.end());
        return matcher.group(0);
    }

    @Nullable
    private static String stringChunk(State st, char otherQuote) {
        int mark = st.mark();
        String plain = greedy(st, 1, Integer.MAX_VALUE, c -> c != '"' && c != '\'' && c != '\\', simpleErr(ERROR_INVALID_STRING_CONTENTS));
        if (plain != null) {
            return plain;
        }
        st.restore(mark);
        if (ch(st, '\\')) {
            String escaped = escape(st);
            if (escaped != null) {
                return escaped;
            }
        }
        st.restore(mark);
        if (ch(st, otherQuote)) {
            return String.valueOf(otherQuote);
        }
        st.restore(mark);
        return null;
    }

    private static String stringContents(State st, char otherQuote) {
        StringBuilder out = new StringBuilder();
        while (true) {
            int mark = st.mark();
            String chunk = stringChunk(st, otherQuote);
            if (chunk == null) {
                st.restore(mark);
                return out.toString();
            }
            out.append(chunk);
        }
    }

    /** {@code quoted_string_literal}: '"' ↑ contents '"' | '\'' contents '\''. */
    @Nullable
    private static String quotedString(State st) {
        int mark = st.mark();
        if (ch(st, '"')) {
            String contents = stringContents(st, '\'');
            if (ch(st, '"')) {
                return contents;
            }
            st.restore(mark);
            return null;
        }
        st.restore(mark);
        if (ch(st, '\'')) {
            String contents = stringContents(st, '"');
            if (ch(st, '\'')) {
                return contents;
            }
        }
        st.restore(mark);
        return null;
    }

    /** {@code UnquotedStringParseRule(1)}: skips whitespace, brigadier's unquoted characters. */
    @Nullable
    private static String unquotedString(State st) {
        st.in.skipWhitespace();
        int cursor = st.mark();
        String value = st.in.readUnquotedString();
        if (value.isEmpty()) {
            st.store(cursor, simpleErr(ERROR_EXPECTED_UNQUOTED_STRING));
            return null;
        }
        return value;
    }

    // ---- compound values ----

    private interface Element<T> {
        @Nullable
        T parse(State st);
    }

    /** {@code repeatedWithTrailingSeparator(element, ',')}; never fails. */
    private static <T> List<T> repeated(State st, Element<T> element) {
        List<T> out = new ArrayList<>();
        boolean first = true;
        while (true) {
            int beforeSeparator = st.mark();
            if (!first && !ch(st, ',')) {
                st.restore(beforeSeparator);
                break;
            }
            int afterSeparator = st.mark();
            T value = element.parse(st);
            if (value == null) {
                st.restore(afterSeparator);
                break;
            }
            out.add(value);
            first = false;
        }
        return out;
    }

    @Nullable
    private static Tag unquotedStringOrBuiltin(State st) {
        int start = st.mark();
        String contents = unquotedString(st);
        if (contents == null) {
            st.restore(start);
            return null;
        }
        int argMark = st.mark();
        List<Tag> arguments = null;
        if (ch(st, '(')) {
            List<Tag> args = repeated(st, NativeSnbt::literal);
            if (ch(st, ')')) {
                arguments = args;
            }
        }
        if (arguments == null) {
            st.restore(argMark);
        }
        Tag result;
        if (!contents.isEmpty() && !canStartNumber(contents.charAt(0))) {
            if (arguments != null) {
                result = runBuiltin(st, contents, arguments);
            } else if (contents.equalsIgnoreCase("true")) {
                result = ByteTag.ONE;
            } else if (contents.equalsIgnoreCase("false")) {
                result = ByteTag.ZERO;
            } else {
                result = StringTag.valueOf(contents);
            }
        } else {
            st.store(simpleErr(ERROR_INVALID_UNQUOTED_START));
            result = null;
        }
        if (result == null) {
            st.restore(start);
        }
        return result;
    }

    /** {@code SnbtOperations.BUILTIN_OPERATIONS}: bool/1 and uuid/1. */
    @Nullable
    private static Tag runBuiltin(State st, String id, List<Tag> arguments) {
        if (arguments.size() == 1 && id.equals("bool")) {
            Tag arg = arguments.get(0);
            if (arg instanceof NumericTag numeric) {
                return ByteTag.valueOf(numeric.getAsNumber().doubleValue() != 0.0);
            }
            st.store(simpleErr(ERROR_EXPECTED_NUMBER_OR_BOOLEAN));
            return null;
        }
        if (arguments.size() == 1 && id.equals("uuid")) {
            if (!(arguments.get(0) instanceof StringTag string)) {
                st.store(simpleErr(ERROR_EXPECTED_STRING_UUID));
                return null;
            }
            UUID uuid;
            try {
                uuid = UUID.fromString(string.getAsString());
            } catch (IllegalArgumentException e) {
                st.store(simpleErr(ERROR_EXPECTED_STRING_UUID));
                return null;
            }
            return new IntArrayTag(UUIDUtil.uuidToIntArray(uuid));
        }
        st.store(dynErr(ERROR_NO_SUCH_OPERATION, id + "/" + arguments.size()));
        return null;
    }

    private record MapEntry(String key, Tag value) {
    }

    @Nullable
    private static MapEntry mapEntry(State st) {
        int start = st.mark();
        String key = quotedString(st);
        if (key == null) {
            st.restore(start);
            key = unquotedString(st);
        }
        if (key == null || !ch(st, ':')) {
            st.restore(start);
            return null;
        }
        Tag value = literal(st);
        if (value == null) {
            st.restore(start);
            return null;
        }
        if (key.isEmpty()) {
            st.store(simpleErr(ERROR_EMPTY_KEY));
            st.restore(start);
            return null;
        }
        return new MapEntry(key, value);
    }

    @Nullable
    private static Tag mapLiteral(State st) {
        int start = st.mark();
        if (!ch(st, '{')) {
            st.restore(start);
            return null;
        }
        List<MapEntry> entries = repeated(st, NativeSnbt::mapEntry);
        if (!ch(st, '}')) {
            st.restore(start);
            return null;
        }
        CompoundTag compound = new CompoundTag();
        for (MapEntry entry : entries) {
            compound.put(entry.key(), entry.value());
        }
        return compound;
    }

    private enum ArrayPrefix {
        BYTE(TypeSuffix.BYTE),
        INT(TypeSuffix.INT, TypeSuffix.BYTE, TypeSuffix.SHORT),
        LONG(TypeSuffix.LONG, TypeSuffix.BYTE, TypeSuffix.SHORT, TypeSuffix.INT);

        final TypeSuffix defaultType;
        final List<TypeSuffix> additional;

        ArrayPrefix(TypeSuffix defaultType, TypeSuffix... additional) {
            this.defaultType = defaultType;
            this.additional = List.of(additional);
        }

        @Nullable
        TypeSuffix computeType(IntegerSuffix suffix) {
            TypeSuffix type = suffix.type();
            if (type == null) {
                return defaultType;
            }
            return type == defaultType || additional.contains(type) ? type : null;
        }
    }

    @Nullable
    private static ArrayPrefix arrayPrefix(State st) {
        int mark = st.mark();
        if (ch(st, 'B')) {
            return ArrayPrefix.BYTE;
        }
        st.restore(mark);
        if (ch(st, 'L')) {
            return ArrayPrefix.LONG;
        }
        st.restore(mark);
        if (ch(st, 'I')) {
            return ArrayPrefix.INT;
        }
        st.restore(mark);
        return null;
    }

    @Nullable
    private static Tag listLiteral(State st) {
        int start = st.mark();
        if (!ch(st, '[')) {
            st.restore(start);
            return null;
        }
        int altMark = st.mark();
        ArrayPrefix prefix = arrayPrefix(st);
        List<IntegerLiteral> arrayEntries = null;
        if (prefix != null && ch(st, ';')) {
            arrayEntries = repeated(st, NativeSnbt::integerLiteral);
        } else {
            prefix = null;
        }
        List<Tag> listEntries = null;
        if (prefix == null) {
            st.restore(altMark);
            listEntries = repeated(st, NativeSnbt::literal);
        }
        if (!ch(st, ']')) {
            st.restore(start);
            return null;
        }
        Tag result;
        if (prefix != null) {
            result = buildArray(st, prefix, arrayEntries);
        } else {
            result = listEntries.isEmpty() ? NbtOps.INSTANCE.emptyList() : NbtOps.INSTANCE.createList(listEntries.stream());
        }
        if (result == null) {
            st.restore(start);
        }
        return result;
    }

    @Nullable
    private static Tag buildArray(State st, ArrayPrefix prefix, List<IntegerLiteral> entries) {
        int n = entries.size();
        byte[] bytes = prefix == ArrayPrefix.BYTE ? new byte[n] : null;
        int[] ints = prefix == ArrayPrefix.INT ? new int[n] : null;
        long[] longs = prefix == ArrayPrefix.LONG ? new long[n] : null;
        for (int i = 0; i < n; i++) {
            IntegerLiteral entry = entries.get(i);
            TypeSuffix type = prefix.computeType(entry.suffix());
            if (type == null) {
                st.store(simpleErr(ERROR_INVALID_ARRAY_ELEMENT_TYPE));
                return null;
            }
            Number number = entry.create(st, type);
            if (number == null) {
                return null;
            }
            switch (prefix) {
                case BYTE -> bytes[i] = number.byteValue();
                case INT -> ints[i] = number.intValue();
                case LONG -> longs[i] = number.longValue();
            }
        }
        return switch (prefix) {
            case BYTE -> new ByteArrayTag(bytes);
            case INT -> new IntArrayTag(ints);
            case LONG -> new LongArrayTag(longs);
        };
    }

    private static Tag integerTag(Number number) {
        return switch (number) {
            case Byte b -> ByteTag.valueOf(b);
            case Short s -> ShortTag.valueOf(s);
            case Integer i -> IntTag.valueOf(i);
            default -> LongTag.valueOf(number.longValue());
        };
    }

    /** {@code literal}: number | quoted string ↑ | map ↑ | list ↑ | unquoted string or builtin. */
    @Nullable
    private static Tag literal(State st) {
        int mark = st.mark();
        if (peek(st, NativeSnbt::canStartNumber)) {
            Tag floating = floatLiteral(st);
            if (floating != null) {
                return floating;
            }
            st.restore(mark);
            IntegerLiteral integer = integerLiteral(st);
            if (integer != null) {
                Number number = integer.create(st, integer.suffix().type() != null ? integer.suffix().type() : TypeSuffix.INT);
                if (number == null) {
                    st.restore(mark);
                    return null;
                }
                return integerTag(number);
            }
            st.restore(mark);
        }
        if (peek(st, c -> c == '"' || c == '\'')) {
            String quoted = quotedString(st);
            if (quoted == null) {
                st.restore(mark);
                return null;
            }
            return StringTag.valueOf(quoted);
        }
        if (peek(st, c -> c == '{')) {
            Tag map = mapLiteral(st);
            if (map == null) {
                st.restore(mark);
            }
            return map;
        }
        if (peek(st, c -> c == '[')) {
            Tag list = listLiteral(st);
            if (list == null) {
                st.restore(mark);
            }
            return list;
        }
        Tag value = unquotedStringOrBuiltin(st);
        if (value == null) {
            st.restore(mark);
        }
        return value;
    }
}
