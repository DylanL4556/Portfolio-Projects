import java.io.BufferedReader;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

// java tools/BuildAirportSeed.java airports.csv airport-frequencies.csv src/main/resources/seed/airports.csv
// input: github.com/davidmegginson/ourairports-data. no fuel data there, so all airports get 100LL + Jet A
public class BuildAirportSeed {

    private static final List<String> FREQUENCY_PRIORITY = List.of("TWR", "CTAF", "UNIC", "AFIS", "ATIS", "APP");
    private static final Pattern CODE = Pattern.compile("[A-Z0-9]{4}");

    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            System.err.println("usage: java tools/BuildAirportSeed.java <airports.csv> <airport-frequencies.csv> <output.csv>");
            System.exit(2);
        }
        Map<String, Double> frequencies = primaryFrequencies(Path.of(args[1]));
        Map<String, List<String>> airports = new TreeMap<>();

        for (Map<String, String> row : read(Path.of(args[0]))) {
            String type = row.get("type");
            if (!type.equals("large_airport") && !type.equals("medium_airport")) {
                continue;
            }
            String code = firstNonBlank(row.get("icao_code"), row.get("gps_code"), row.get("ident")).toUpperCase(Locale.ROOT);
            if (!CODE.matcher(code).matches() || airports.containsKey(code)) {
                continue;
            }
            Double frequency = frequencies.get(row.get("id"));
            airports.put(code, List.of(
                    code,
                    row.get("iata_code").trim().toUpperCase(Locale.ROOT),
                    row.get("name").trim(),
                    row.get("municipality").trim(),
                    row.get("iso_country").trim(),
                    String.format(Locale.ROOT, "%.6f", Double.parseDouble(row.get("latitude_deg"))),
                    String.format(Locale.ROOT, "%.6f", Double.parseDouble(row.get("longitude_deg"))),
                    row.get("elevation_ft").trim(),
                    frequency == null ? "" : String.format(Locale.ROOT, "%.3f", frequency),
                    "true",
                    "true"));
        }

        Path output = Path.of(args[2]);
        try (Writer out = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            out.write("icao,iata,name,city,country,latitude,longitude,elevation_ft,frequency_mhz,has_avgas,has_jet_a\n");
            for (List<String> fields : airports.values()) {
                out.write(String.join(",", fields.stream().map(BuildAirportSeed::quote).toList()));
                out.write('\n');
            }
        }
        System.out.printf("Wrote %d airports to %s%n", airports.size(), output);
    }

    private static Map<String, Double> primaryFrequencies(Path file) throws IOException {
        Map<String, Integer> bestRank = new HashMap<>();
        Map<String, Double> best = new HashMap<>();
        for (Map<String, String> row : read(file)) {
            int rank = FREQUENCY_PRIORITY.indexOf(row.get("type").toUpperCase(Locale.ROOT));
            String mhz = row.get("frequency_mhz");
            if (rank < 0 || mhz.isBlank()) {
                continue;
            }
            String airport = row.get("airport_ref");
            if (rank < bestRank.getOrDefault(airport, Integer.MAX_VALUE)) {
                bestRank.put(airport, rank);
                best.put(airport, Double.parseDouble(mhz));
            }
        }
        return best;
    }

    private static List<Map<String, String>> read(Path file) throws IOException {
        List<Map<String, String>> rows = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<String> header = parse(nextRecord(reader));
            String record;
            while ((record = nextRecord(reader)) != null) {
                List<String> values = parse(record);
                Map<String, String> row = new LinkedHashMap<>();
                for (int i = 0; i < header.size(); i++) {
                    row.put(header.get(i), i < values.size() ? values.get(i) : "");
                }
                rows.add(row);
            }
        }
        return rows;
    }

    // quoted fields can span lines
    private static String nextRecord(BufferedReader reader) throws IOException {
        String line = reader.readLine();
        if (line == null) {
            return null;
        }
        StringBuilder record = new StringBuilder(line);
        while (record.chars().filter(c -> c == '"').count() % 2 != 0) {
            String more = reader.readLine();
            if (more == null) {
                break;
            }
            record.append('\n').append(more);
        }
        return record.toString();
    }

    private static List<String> parse(String record) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < record.length(); i++) {
            char c = record.charAt(i);
            if (quoted) {
                if (c == '"' && i + 1 < record.length() && record.charAt(i + 1) == '"') {
                    field.append('"');
                    i++;
                } else if (c == '"') {
                    quoted = false;
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                quoted = true;
            } else if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
            } else {
                field.append(c);
            }
        }
        fields.add(field.toString());
        return fields;
    }

    private static String quote(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return '"' + value.replace("\"", "\"\"") + '"';
        }
        return value;
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return "";
    }
}
