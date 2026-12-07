package net.phoenix.core.integration.gregpacks.common.util;

import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * A boolean expression over item tags, like {@code c:foods/fruit & !c:foods/golden | minecraft:foods}.
 * Operators: {@code !} not, {@code &} and, {@code |} or, parentheses. A leading # on a tag is optional and a * in a tag
 * matches any characters. Precedence is ! then & then |.
 */
public final class TagExpression {

    public static final int MAX_LENGTH = 128;
    private static final int MAX_CACHE = 256;
    private static final Map<String, Optional<Predicate<ItemStack>>> CACHE = new ConcurrentHashMap<>();

    private TagExpression() {}

    public static Optional<Predicate<ItemStack>> parse(String text) {
        if (text == null || text.isBlank()) return Optional.empty();
        if (CACHE.size() > MAX_CACHE) CACHE.clear();
        return CACHE.computeIfAbsent(text, t -> {
            try {
                Parser p = new Parser(tokenize(t));
                Predicate<ItemStack> result = p.parseOr();
                if (p.pos != p.tokens.size()) return Optional.empty();
                return Optional.of(result);
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        });
    }

    private static List<String> tokenize(String text) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (c == '!' || c == '&' || c == '|' || c == '(' || c == ')' || Character.isWhitespace(c)) {
                if (cur.length() > 0) {
                    out.add(cur.toString());
                    cur.setLength(0);
                }
                if (!Character.isWhitespace(c)) out.add(String.valueOf(c));
            } else {
                cur.append(c);
            }
        }
        if (cur.length() > 0) out.add(cur.toString());
        return out;
    }

    private static final class Parser {

        final List<String> tokens;
        int pos = 0;

        Parser(List<String> tokens) {
            this.tokens = tokens;
        }

        String peek() {
            return pos < tokens.size() ? tokens.get(pos) : null;
        }

        Predicate<ItemStack> parseOr() {
            Predicate<ItemStack> left = parseAnd();
            while ("|".equals(peek())) {
                pos++;
                Predicate<ItemStack> l = left, r = parseAnd();
                left = s -> l.test(s) || r.test(s);
            }
            return left;
        }

        Predicate<ItemStack> parseAnd() {
            Predicate<ItemStack> left = parseNot();
            while ("&".equals(peek())) {
                pos++;
                Predicate<ItemStack> l = left, r = parseNot();
                left = s -> l.test(s) && r.test(s);
            }
            return left;
        }

        Predicate<ItemStack> parseNot() {
            String t = peek();
            if (t == null) throw new IllegalArgumentException("unexpected end");
            if (t.equals("!")) {
                pos++;
                Predicate<ItemStack> inner = parseNot();
                return s -> !inner.test(s);
            }
            if (t.equals("(")) {
                pos++;
                Predicate<ItemStack> inner = parseOr();
                if (!")".equals(peek())) throw new IllegalArgumentException("missing )");
                pos++;
                return inner;
            }
            if (t.equals(")") || t.equals("&") || t.equals("|")) throw new IllegalArgumentException("unexpected " + t);
            pos++;
            return tag(t.startsWith("#") ? t.substring(1) : t);
        }

        static Predicate<ItemStack> tag(String id) {
            if (id.isEmpty()) throw new IllegalArgumentException("empty tag");
            if (!id.contains("*")) {
                return s -> s.getTags().anyMatch(k -> k.location().toString().equals(id));
            }
            StringBuilder re = new StringBuilder();
            for (String part : id.split("\\*", -1)) {
                if (re.length() > 0) re.append(".*");
                re.append(Pattern.quote(part));
            }
            Pattern pattern = Pattern.compile(re.toString());
            return s -> s.getTags().anyMatch(k -> pattern.matcher(k.location().toString()).matches());
        }
    }
}
