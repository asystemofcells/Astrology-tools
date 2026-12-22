import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.TextStyle;
import java.util.*;

/**
 * Names of the civil months and weekdays in the four languages, from Unicode CLDR as shipped with the JDK, so nobody types them by hand.
 *   java tools/content/calendar/CalendarNames.java > content/calendar.json     (JDK 21)
 */
class CalendarNames {
    static String list(List<String> l) { StringJoiner j = new StringJoiner(",", "[", "]"); for (String s : l) j.add("\"" + s + "\""); return j.toString(); }
    public static void main(String[] a) {
        StringJoiner langs = new StringJoiner(",\n", "{\"version\":1,\"source\":\"Unicode CLDR " + "through the JDK\",\"names\":{\n", "\n}}\n");
        for (String l : new String[]{"en", "hi", "bn", "or"}) {
            Locale L = Locale.forLanguageTag(l); List<String> m = new ArrayList<>(), ms = new ArrayList<>(), d = new ArrayList<>(), ds = new ArrayList<>();
            for (Month x : Month.values()) { m.add(x.getDisplayName(TextStyle.FULL_STANDALONE, L)); ms.add(x.getDisplayName(TextStyle.SHORT_STANDALONE, L)); }
            for (int i = 0; i < 7; i++) { DayOfWeek x = DayOfWeek.SUNDAY.plus(i); d.add(x.getDisplayName(TextStyle.FULL_STANDALONE, L)); ds.add(x.getDisplayName(TextStyle.SHORT_STANDALONE, L)); }
            langs.add("\"" + l + "\":{\"month\":" + list(m) + ",\"monthShort\":" + list(ms) + ",\"weekday\":" + list(d) + ",\"weekdayShort\":" + list(ds) + "}");
        }
        new PrintStream(System.out, true, StandardCharsets.UTF_8).print(langs);
    }
}
