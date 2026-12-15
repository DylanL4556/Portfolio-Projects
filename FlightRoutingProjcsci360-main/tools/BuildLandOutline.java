import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// java tools/BuildLandOutline.java ne_110m_land.geojson src/main/resources/map/land.txt
// input: github.com/nvkelso/natural-earth-vector. output: one ring per line, "lon lat;lon lat;..."
public class BuildLandOutline {

    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            System.err.println("usage: java tools/BuildLandOutline.java <ne_110m_land.geojson> <output.txt>");
            System.exit(2);
        }
        String json = Files.readString(Path.of(args[0]), StandardCharsets.UTF_8);
        List<String> rings = new ArrayList<>();

        int searchFrom = 0;
        while (true) {
            int key = json.indexOf("\"coordinates\"", searchFrom);
            if (key < 0) {
                break;
            }
            int start = json.indexOf('[', key);
            int end = matchingBracket(json, start);
            collectRings(json.substring(start, end + 1), rings);
            searchFrom = end;
        }

        try (Writer out = Files.newBufferedWriter(Path.of(args[1]), StandardCharsets.UTF_8)) {
            for (String ring : rings) {
                out.write(ring);
                out.write('\n');
            }
        }
        System.out.printf("Wrote %d rings to %s%n", rings.size(), args[1]);
    }

    private static int matchingBracket(String text, int open) {
        int depth = 0;
        for (int i = open; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '[') {
                depth++;
            } else if (c == ']' && --depth == 0) {
                return i;
            }
        }
        throw new IllegalArgumentException("unbalanced brackets");
    }

    // "[[" + number is a ring, deeper nesting is a polygon to recurse into
    private static void collectRings(String array, List<String> rings) {
        String inner = array.substring(1, array.length() - 1).trim();
        if (inner.startsWith("[") && !inner.substring(1).trim().startsWith("[")) {
            rings.add(toRing(inner));
            return;
        }
        int i = 0;
        while (i < inner.length()) {
            int open = inner.indexOf('[', i);
            if (open < 0) {
                break;
            }
            int close = matchingBracket(inner, open);
            collectRings(inner.substring(open, close + 1), rings);
            i = close + 1;
        }
    }

    private static String toRing(String pairs) {
        List<String> points = new ArrayList<>();
        for (String pair : pairs.split("\\]")) {
            String cleaned = pair.replace("[", "").replace(",", " ").trim();
            if (cleaned.isEmpty()) {
                continue;
            }
            String[] parts = cleaned.split("\\s+");
            double lon = Double.parseDouble(parts[0]);
            double lat = Double.parseDouble(parts[1]);
            points.add(String.format(Locale.ROOT, "%.2f %.2f", lon, lat));
        }
        return String.join(";", points);
    }
}
