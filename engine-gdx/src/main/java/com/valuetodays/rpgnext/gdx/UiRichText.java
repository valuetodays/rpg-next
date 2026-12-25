package com.valuetodays.rpgnext.gdx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Presentation-only colored spans. Literal text never becomes libGDX markup. */
record UiRichText(List<Span> spans) {
    enum Tone {
        PLAIN(null), POSITIVE("86d9a0"), NEGATIVE("ff9b92"), ZERO("c3ced0"),
        MEDICINE("77d8c6"), WEAPON("ffc18a"), ARMOR("8ec7ff"), SHOES("c4adff"),
        ACCESSORY("f4aad4"), QUEST("f0d18a"), GOODS("ccd5dc"),
        RED("ff9b92"), GREEN("86d9a0"), YELLOW("f0d18a"), BLUE("8ec7ff");

        private final String hex;

        Tone(String hex) {
            this.hex = hex;
        }
    }

    record Span(String text, Tone tone, DialogueIcon icon) {
        Span(String text, Tone tone) {
            this(text, tone, null);
        }

        Span {
            Objects.requireNonNull(text);
            Objects.requireNonNull(tone);
        }
    }

    UiRichText {
        spans = List.copyOf(spans);
    }

    static Span plain(String text) {
        return new Span(text, Tone.PLAIN);
    }

    static UiRichText line(Span... spans) {
        return new UiRichText(List.of(spans));
    }

    String plainText() {
        var result = new StringBuilder();
        spans.forEach(span -> result.append(span.text()));
        return result.toString();
    }

    /** libGDX's hex-color tags and escaped opening brackets; width is measured by GlyphLayout. */
    String markup() {
        var result = new StringBuilder();
        for (var span : spans) {
            if (span.tone().hex != null) {
                result.append("[#").append(span.tone().hex).append(']');
            }
            if (span.icon() == null) {
                result.append(span.text().replace("[", "[["));
            } else {
                result.append(span.icon().glyph());
            }
            if (span.tone().hex != null) {
                result.append("[]");
            }
        }
        return result.toString();
    }

    /** Four paired tags from the reference formatter; nested recognized tags restore the parent color. */
    static UiRichText dialogue(String text) {
        Objects.requireNonNull(text);
        if (text.chars().anyMatch(ch -> DialogueIcon.forGlyph(ch) != null)) {
            throw new IllegalArgumentException("Reserved dialogue icon glyph in authored text");
        }
        var stack = new ArrayDeque<Character>();
        var result = new ArrayList<Span>();
        int start = 0;
        for (int i = 0; i < text.length();) {
            if (text.startsWith("<icon", i) || text.startsWith("</icon", i)) {
                int end = text.indexOf('>', i);
                if (end < 0 || !text.startsWith("<icon:", i)) {
                    throw new IllegalArgumentException("Malformed dialogue icon tag");
                }
                var icon = DialogueIcon.byId(text.substring(i + 6, end));
                if (i > start) {
                    result.add(new Span(text.substring(start, i), stack.isEmpty() ? Tone.PLAIN : tone(stack.peek())));
                }
                result.add(new Span("[" + icon.label() + "]", stack.isEmpty() ? icon.tone() : tone(stack.peek()), icon));
                i = end + 1;
                start = i;
                continue;
            }
            boolean closing = text.startsWith("</", i);
            int length = closing ? 4 : 3;
            int letter = i + (closing ? 2 : 1);
            if (text.charAt(i) != '<' || i + length > text.length()
                || text.charAt(i + length - 1) != '>' || tone(text.charAt(letter)) == null) {
                i++;
                continue;
            }
            if (i > start) {
                result.add(new Span(text.substring(start, i), stack.isEmpty() ? Tone.PLAIN : tone(stack.peek())));
            }
            char tag = text.charAt(letter);
            if (closing) {
                if (stack.isEmpty() || stack.pop() != tag) {
                    throw new IllegalArgumentException("Mismatched dialogue color tag: " + tag);
                }
            } else {
                stack.push(tag);
            }
            i += length;
            start = i;
        }
        if (!stack.isEmpty()) {
            throw new IllegalArgumentException("Unclosed dialogue color tag: " + stack.peek());
        }
        if (start < text.length()) {
            result.add(plain(text.substring(start)));
        }
        return new UiRichText(result);
    }

    private static Tone tone(char tag) {
        return switch (tag) {
            case 'r' -> Tone.RED;
            case 'g' -> Tone.GREEN;
            case 'y' -> Tone.YELLOW;
            case 'b' -> Tone.BLUE;
            default -> null;
        };
    }
}
