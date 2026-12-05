package com.coolfreeze23.vbparity.fformats.format;

import com.ibm.icu.text.SimpleDateFormat;
import com.ibm.icu.util.Calendar;
import com.ibm.icu.util.TimeZone;
import com.ibm.icu.util.ULocale;
import java.util.Date;
import java.util.Optional;
import javax.annotation.Nullable;

/**
 * The ICU half of the local_time property (native uses ICU's patterns). ICU ships with the client only, so this class is
 * only touched through {@link #available()}-guarded calls: a dedicated server decodes local_time without checking it.
 */
final class IcuClock {
    private static final boolean AVAILABLE = probe();

    private IcuClock() {
    }

    private static boolean probe() {
        try {
            Class.forName("com.ibm.icu.text.SimpleDateFormat", false, IcuClock.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    static boolean available() {
        return AVAILABLE;
    }

    /** Null when ICU does not know the zone. */
    @Nullable
    static String checkZone(String id) {
        return TimeZone.getTimeZone(id).equals(TimeZone.UNKNOWN_ZONE) ? null : id;
    }

    /** A formatter (as Object, so callers need no ICU types); throws on a bad pattern. */
    static Object create(String pattern, String localeId, Optional<String> zone) {
        ULocale locale = new ULocale(localeId);
        Calendar calendar = zone.map(z -> Calendar.getInstance(TimeZone.getTimeZone(z), locale)).orElseGet(() -> Calendar.getInstance(locale));
        SimpleDateFormat format = new SimpleDateFormat(pattern, locale);
        format.setCalendar(calendar);
        format.format(new Date());
        return format;
    }

    static String format(Object format) {
        return ((SimpleDateFormat) format).format(new Date());
    }
}
