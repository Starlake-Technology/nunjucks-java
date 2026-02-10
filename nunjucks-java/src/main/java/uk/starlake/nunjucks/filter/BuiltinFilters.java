package uk.starlake.nunjucks.filter;

import uk.starlake.nunjucks.renderer.SafeString;

import java.util.*;
import java.util.stream.Collectors;

public class BuiltinFilters {

    private BuiltinFilters() {}

    private static final Map<String, NunjucksFilter> INSTANCE = buildAll();

    public static Map<String, NunjucksFilter> getAll() {
        return INSTANCE;
    }

    private static Map<String, NunjucksFilter> buildAll() {
        Map<String, NunjucksFilter> filters = new HashMap<>();

        // String filters
        filters.put("upper", (v, a) -> toString(v).toUpperCase());
        filters.put("lower", (v, a) -> toString(v).toLowerCase());
        filters.put("capitalize", (v, a) -> {
            String s = toString(v);
            return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1).toLowerCase();
        });
        filters.put("title", (v, a) -> {
            String s = toString(v);
            StringBuilder sb = new StringBuilder();
            boolean nextUpper = true;
            for (char c : s.toCharArray()) {
                if (Character.isWhitespace(c) || c == '-' || c == '_') {
                    nextUpper = true;
                    sb.append(c);
                } else if (nextUpper) {
                    sb.append(Character.toUpperCase(c));
                    nextUpper = false;
                } else {
                    sb.append(Character.toLowerCase(c));
                }
            }
            return sb.toString();
        });
        filters.put("trim", (v, a) -> toString(v).trim());
        filters.put("truncate", (v, a) -> {
            String s = toString(v);
            int length = a.isEmpty() ? 255 : toInt(a.get(0));
            boolean killwords = a.size() > 1 && isTruthy(a.get(1));
            String end = a.size() > 2 ? toString(a.get(2)) : "...";
            if (s.length() <= length) return s;
            if (killwords) return s.substring(0, length) + end;
            String truncated = s.substring(0, length);
            int lastSpace = truncated.lastIndexOf(' ');
            if (lastSpace > 0) truncated = truncated.substring(0, lastSpace);
            return truncated + end;
        });
        filters.put("wordcount", (v, a) -> {
            String s = toString(v).trim();
            if (s.isEmpty()) return 0;
            return s.split("\\s+").length;
        });
        filters.put("replace", (v, a) -> {
            String s = toString(v);
            String old = a.size() > 0 ? toString(a.get(0)) : "";
            String rep = a.size() > 1 ? toString(a.get(1)) : "";
            return s.replace(old, rep);
        });
        filters.put("reverse", (v, a) -> {
            if (v instanceof List) {
                List<?> list = new ArrayList<>((List<?>) v);
                Collections.reverse(list);
                return list;
            }
            return new StringBuilder(toString(v)).reverse().toString();
        });
        filters.put("string", (v, a) -> toString(v));
        filters.put("striptags", (v, a) -> toString(v).replaceAll("<[^>]*>", "").replaceAll("\\s+", " ").trim());
        filters.put("nl2br", (v, a) -> new SafeString(toString(v).replace("\n", "<br>\n")));
        filters.put("urlize", (v, a) -> {
            String s = toString(v);
            return new SafeString(s.replaceAll("(https?://[^\\s]+)", "<a href=\"$1\">$1</a>"));
        });
        filters.put("wordwrap", (v, a) -> {
            String s = toString(v);
            int width = a.isEmpty() ? 79 : toInt(a.get(0));
            StringBuilder sb = new StringBuilder();
            int col = 0;
            for (String word : s.split(" ")) {
                if (col + word.length() > width && col > 0) {
                    sb.append("\n");
                    col = 0;
                }
                if (col > 0) {
                    sb.append(" ");
                    col++;
                }
                sb.append(word);
                col += word.length();
            }
            return sb.toString();
        });
        filters.put("center", (v, a) -> {
            String s = toString(v);
            int width = a.isEmpty() ? 80 : toInt(a.get(0));
            if (s.length() >= width) return s;
            int padding = width - s.length();
            int left = padding / 2;
            int right = padding - left;
            return " ".repeat(left) + s + " ".repeat(right);
        });
        filters.put("ljust", (v, a) -> {
            String s = toString(v);
            int width = a.isEmpty() ? 80 : toInt(a.get(0));
            if (s.length() >= width) return s;
            return s + " ".repeat(width - s.length());
        });
        filters.put("rjust", (v, a) -> {
            String s = toString(v);
            int width = a.isEmpty() ? 80 : toInt(a.get(0));
            if (s.length() >= width) return s;
            return " ".repeat(width - s.length()) + s;
        });
        filters.put("indent", (v, a) -> {
            String s = toString(v);
            int width = a.isEmpty() ? 4 : toInt(a.get(0));
            boolean indentFirst = a.size() > 1 && isTruthy(a.get(1));
            String indent = " ".repeat(width);
            String[] lines = s.split("\n", -1);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < lines.length; i++) {
                if (i > 0) sb.append("\n");
                if (i == 0 && !indentFirst) {
                    sb.append(lines[i]);
                } else {
                    if (!lines[i].isEmpty()) {
                        sb.append(indent).append(lines[i]);
                    }
                }
            }
            return sb.toString();
        });

        // Escape filters
        filters.put("escape", (v, a) -> {
            if (v instanceof SafeString) return v;
            return new SafeString(escapeHtml(toString(v)));
        });
        filters.put("e", filters.get("escape"));
        filters.put("safe", (v, a) -> new SafeString(toString(v)));

        // Number filters
        filters.put("abs", (v, a) -> Math.abs(toDouble(v)));
        filters.put("round", (v, a) -> {
            int precision = a.isEmpty() ? 0 : toInt(a.get(0));
            double factor = Math.pow(10, precision);
            double result = Math.round(toDouble(v) * factor) / factor;
            if (precision == 0) return (long) result;
            return result;
        });
        filters.put("int", (v, a) -> {
            try {
                return (long) toDouble(v);
            } catch (Exception e) {
                return a.isEmpty() ? 0L : a.get(0);
            }
        });
        filters.put("float", (v, a) -> {
            try {
                return toDouble(v);
            } catch (Exception e) {
                return a.isEmpty() ? 0.0 : a.get(0);
            }
        });

        // Collection filters
        filters.put("first", (v, a) -> {
            if (v instanceof List) return ((List<?>) v).isEmpty() ? null : ((List<?>) v).get(0);
            String s = toString(v);
            return s.isEmpty() ? "" : String.valueOf(s.charAt(0));
        });
        filters.put("last", (v, a) -> {
            if (v instanceof List) {
                List<?> list = (List<?>) v;
                return list.isEmpty() ? null : list.get(list.size() - 1);
            }
            String s = toString(v);
            return s.isEmpty() ? "" : String.valueOf(s.charAt(s.length() - 1));
        });
        filters.put("length", (v, a) -> {
            if (v instanceof Collection) return ((Collection<?>) v).size();
            if (v instanceof Map) return ((Map<?, ?>) v).size();
            if (v instanceof String) return ((String) v).length();
            if (v != null && v.getClass().isArray()) return java.lang.reflect.Array.getLength(v);
            return 0;
        });
        filters.put("sort", (v, a) -> {
            if (!(v instanceof List)) return v;
            List<?> list = new ArrayList<>((List<?>) v);
            list.sort((o1, o2) -> toString(o1).compareTo(toString(o2)));
            return list;
        });
        filters.put("join", (v, a) -> {
            String sep = a.isEmpty() ? "" : toString(a.get(0));
            if (v instanceof List) {
                return ((List<?>) v).stream().map(BuiltinFilters::toString).collect(Collectors.joining(sep));
            }
            return toString(v);
        });
        filters.put("list", (v, a) -> {
            if (v instanceof List) return v;
            if (v instanceof Collection) return new ArrayList<>((Collection<?>) v);
            if (v instanceof String) {
                return ((String) v).chars().mapToObj(c -> String.valueOf((char) c)).collect(Collectors.toList());
            }
            return List.of(v);
        });
        filters.put("unique", (v, a) -> {
            if (!(v instanceof List)) return v;
            return new ArrayList<>(new LinkedHashSet<>((List<?>) v));
        });
        filters.put("sum", (v, a) -> {
            if (!(v instanceof List)) return 0;
            double sum = 0;
            for (Object item : (List<?>) v) {
                sum += toDouble(item);
            }
            return sum;
        });
        filters.put("min", (v, a) -> {
            if (!(v instanceof List)) return v;
            List<?> list = (List<?>) v;
            if (list.isEmpty()) return null;
            return list.stream().min((o1, o2) -> Double.compare(toDouble(o1), toDouble(o2))).orElse(null);
        });
        filters.put("max", (v, a) -> {
            if (!(v instanceof List)) return v;
            List<?> list = (List<?>) v;
            if (list.isEmpty()) return null;
            return list.stream().max((o1, o2) -> Double.compare(toDouble(o1), toDouble(o2))).orElse(null);
        });
        filters.put("batch", (v, a) -> {
            if (!(v instanceof List)) return v;
            List<?> list = (List<?>) v;
            int size = a.isEmpty() ? 1 : toInt(a.get(0));
            List<List<Object>> batches = new ArrayList<>();
            for (int i = 0; i < list.size(); i += size) {
                batches.add(new ArrayList<>(list.subList(i, Math.min(i + size, list.size()))));
            }
            return batches;
        });
        filters.put("slice", (v, a) -> {
            if (!(v instanceof List)) return v;
            List<?> list = (List<?>) v;
            int slices = a.isEmpty() ? 1 : toInt(a.get(0));
            List<List<Object>> result = new ArrayList<>();
            int sliceSize = (int) Math.ceil((double) list.size() / slices);
            for (int i = 0; i < list.size(); i += sliceSize) {
                result.add(new ArrayList<>(list.subList(i, Math.min(i + sliceSize, list.size()))));
            }
            return result;
        });
        filters.put("flatten", (v, a) -> {
            if (!(v instanceof List)) return v;
            List<Object> result = new ArrayList<>();
            flatten((List<?>) v, result);
            return result;
        });
        filters.put("map", (v, a) -> {
            if (!(v instanceof List) || a.isEmpty()) return v;
            String attr = toString(a.get(0));
            List<Object> result = new ArrayList<>();
            for (Object item : (List<?>) v) {
                if (item instanceof Map) {
                    result.add(((Map<?, ?>) item).get(attr));
                } else {
                    result.add(null);
                }
            }
            return result;
        });
        filters.put("groupby", (v, a) -> {
            if (!(v instanceof List) || a.isEmpty()) return v;
            String attr = toString(a.get(0));
            Map<Object, List<Object>> groups = new LinkedHashMap<>();
            for (Object item : (List<?>) v) {
                Object key = null;
                if (item instanceof Map) {
                    key = ((Map<?, ?>) item).get(attr);
                }
                groups.computeIfAbsent(key, k -> new ArrayList<>()).add(item);
            }
            List<Map<String, Object>> result = new ArrayList<>();
            for (Map.Entry<Object, List<Object>> entry : groups.entrySet()) {
                Map<String, Object> group = new LinkedHashMap<>();
                group.put("grouper", entry.getKey());
                group.put("list", entry.getValue());
                result.add(group);
            }
            return result;
        });

        // Type filters
        filters.put("default", (v, a) -> {
            if (v == null || (v instanceof String && ((String) v).isEmpty())) {
                return a.isEmpty() ? "" : a.get(0);
            }
            return v;
        });
        filters.put("d", filters.get("default"));
        filters.put("dump", (v, a) -> String.valueOf(v));
        filters.put("random", (v, a) -> {
            if (v instanceof List) {
                List<?> list = (List<?>) v;
                if (list.isEmpty()) return null;
                return list.get(new Random().nextInt(list.size()));
            }
            return v;
        });
        filters.put("dictsort", (v, a) -> {
            if (!(v instanceof Map)) return v;
            Map<?, ?> map = (Map<?, ?>) v;
            List<List<Object>> result = new ArrayList<>();
            map.entrySet().stream()
                    .sorted(Comparator.comparing(e -> toString(e.getKey())))
                    .forEach(e -> result.add(List.of(e.getKey(), e.getValue())));
            return result;
        });
        filters.put("selectattr", (v, a) -> {
            if (!(v instanceof List) || a.isEmpty()) return v;
            String attr = toString(a.get(0));
            return ((List<?>) v).stream()
                    .filter(item -> item instanceof Map && isTruthy(((Map<?, ?>) item).get(attr)))
                    .collect(Collectors.toList());
        });
        filters.put("rejectattr", (v, a) -> {
            if (!(v instanceof List) || a.isEmpty()) return v;
            String attr = toString(a.get(0));
            return ((List<?>) v).stream()
                    .filter(item -> item instanceof Map && !isTruthy(((Map<?, ?>) item).get(attr)))
                    .collect(Collectors.toList());
        });
        filters.put("select", (v, a) -> {
            if (!(v instanceof List)) return v;
            return ((List<?>) v).stream().filter(BuiltinFilters::isTruthy).collect(Collectors.toList());
        });
        filters.put("reject", (v, a) -> {
            if (!(v instanceof List)) return v;
            return ((List<?>) v).stream().filter(item -> !isTruthy(item)).collect(Collectors.toList());
        });

        return filters;
    }

    public static String escapeHtml(String s) {
        if (s == null) return "";
        int len = s.length();
        // Fast path: check if escaping is needed at all
        boolean needsEscape = false;
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            if (c == '&' || c == '<' || c == '>' || c == '"' || c == '\'') {
                needsEscape = true;
                break;
            }
        }
        if (!needsEscape) return s;
        // Single-pass escape
        StringBuilder sb = new StringBuilder(len + 16);
        for (int i = 0; i < len; i++) {
            char c = s.charAt(i);
            switch (c) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }

    public static String toString(Object v) {
        if (v == null) return "";
        if (v instanceof SafeString) return ((SafeString) v).getValue();
        return String.valueOf(v);
    }

    public static boolean isTruthy(Object v) {
        if (v == null) return false;
        if (v instanceof Boolean) return (Boolean) v;
        if (v instanceof Number) return ((Number) v).doubleValue() != 0;
        if (v instanceof String) return !((String) v).isEmpty();
        if (v instanceof Collection) return !((Collection<?>) v).isEmpty();
        if (v instanceof Map) return !((Map<?, ?>) v).isEmpty();
        return true;
    }

    public static double toDouble(Object v) {
        if (v instanceof Number) return ((Number) v).doubleValue();
        if (v instanceof String) {
            try {
                return Double.parseDouble((String) v);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
        return 0;
    }

    public static int toInt(Object v) {
        return (int) toDouble(v);
    }

    private static void flatten(List<?> list, List<Object> result) {
        for (Object item : list) {
            if (item instanceof List) {
                flatten((List<?>) item, result);
            } else {
                result.add(item);
            }
        }
    }
}
