import java.util.*;
import java.util.stream.Collectors;

public class CronParser {

    static class FieldSpec {
        final String name;
        final int min;
        final int max;

        FieldSpec(String name, int min, int max) {
            this.name = name;
            this.min = min;
            this.max = max;
        }
    }

    private static final Map<Integer, FieldSpec> FIELD_INFO = new HashMap<>();

    static {

        FIELD_INFO.put(0, new FieldSpec("minute", 0, 59));
        FIELD_INFO.put(1, new FieldSpec("hour", 0, 23));
        FIELD_INFO.put(2, new FieldSpec("day of month", 1, 31));
        FIELD_INFO.put(3, new FieldSpec("month", 1, 12));
        FIELD_INFO.put(4, new FieldSpec("day of week", 0, 6));
    }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("Usage: java CronParser \"<cron expression with command>\"");
            System.exit(1);
        }

        String input = args[0].trim();
        String[] parts = splitIntoFivePlusCommand(input);
        if (parts == null) {
            System.err.println("Invalid input. Expected: 5 time fields followed by a command.");
            System.exit(2);
        }

        String[] fields = Arrays.copyOfRange(parts, 0, 5);
        String command = parts[5];

        List<String> outputs = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            FieldSpec spec = FIELD_INFO.get(i);
            try {
                List<Integer> expanded = expandField(fields[i], spec.min, spec.max, i == 4 /*dow*/);
                String joined = expanded.stream().map(String::valueOf).collect(Collectors.joining(" "));
                outputs.add(padFieldName(spec.name) + joined);
            } catch (IllegalArgumentException ex) {
                System.err.println("Error parsing field '" + spec.name + "': " + ex.getMessage());
                System.exit(3);
            }
        }

        outputs.forEach(System.out::println);
        System.out.println(padFieldName("command") + command);
    }

    private static String padFieldName(String name) {
        int width = 14;
        if (name.length() >= width) return name + " ";
        StringBuilder sb = new StringBuilder(name);
        while (sb.length() < width) sb.append(' ');
        return sb.toString();
    }

    private static String[] splitIntoFivePlusCommand(String input) {
        String[] tokens = input.trim().split("\\s+");
        if (tokens.length < 6) return null;
        String[] out = new String[6];
        System.arraycopy(tokens, 0, out, 0, 5);
        StringBuilder cmd = new StringBuilder();
        for (int i = 5; i < tokens.length; i++) {
            if (i > 5) cmd.append(' ');
            cmd.append(tokens[i]);
        }
        out[5] = cmd.toString();
        return out;
    }

    private static List<Integer> expandField(String expr, int min, int max, boolean isDayOfWeek) {
        expr = expr.trim();
        Set<Integer> out = new TreeSet<>();

        String[] parts = expr.split(",");
        for (String part : parts) {
            part = part.trim();
            if (part.equals("*")) {
                for (int i = min; i <= max; i++) out.add(i);
            } else if (part.contains("/")) {
                String[] stepParts = part.split("/");
                if (stepParts.length != 2) throw new IllegalArgumentException("Invalid step segment: " + part);
                String left = stepParts[0];
                int step = parseIntSafe(stepParts[1], "step value");
                if (step <= 0) throw new IllegalArgumentException("Step must be positive: " + part);

                int rangeStart = min;
                int rangeEnd = max;
                if (left.equals("*") || left.isEmpty()) {
                } else if (left.contains("-")) {
                    String[] r = left.split("-");
                    if (r.length != 2) throw new IllegalArgumentException("Invalid range in step: " + left);
                    rangeStart = parseIntSafe(r[0], "range start");
                    rangeEnd = parseIntSafe(r[1], "range end");
                } else {
                    rangeStart = parseIntSafe(left, "start");
                    rangeEnd = max;
                }
                rangeStart = normalizeDowIfNeeded(rangeStart, isDayOfWeek);
                rangeEnd = normalizeDowIfNeeded(rangeEnd, isDayOfWeek);
                validateRange(rangeStart, rangeEnd, min, max);

                for (int v = rangeStart; v <= rangeEnd; v += step) {
                    out.add(v);
                }
            } else if (part.contains("-")) {
                String[] r = part.split("-");
                if (r.length != 2) throw new IllegalArgumentException("Invalid range: " + part);
                int a = normalizeDowIfNeeded(parseIntSafe(r[0], "range start"), isDayOfWeek);
                int b = normalizeDowIfNeeded(parseIntSafe(r[1], "range end"), isDayOfWeek);
                validateRange(a, b, min, max);
                for (int v = a; v <= b; v++) out.add(v);
            } else {
                int val = normalizeDowIfNeeded(parseIntSafe(part, "value"), isDayOfWeek);
                if (val < min || val > max) throw new IllegalArgumentException("Value out of bounds: " + val);
                out.add(val);
            }
        }

        return new ArrayList<>(out);
    }

    private static void validateRange(int a, int b, int min, int max) {
        if (a < min || b > max || a > b) {
            throw new IllegalArgumentException("Invalid range: " + a + "-" + b + " (expected between " + min + " and " + max + ")");
        }
    }

    private static int parseIntSafe(String s, String description) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid integer for " + description + ": '" + s + "'");
        }
    }

    private static int normalizeDowIfNeeded(int v, boolean isDow) {
        if (isDow && v == 7) return 0;
        return v;
    }
}
