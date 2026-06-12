package ca.hcmc.uvic.staticsearch.tokenization;

import com.ibm.icu.text.BreakIterator;
import com.ibm.icu.util.ULocale;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/**
 * ICU-backed tokenizer service that can also be exposed through Saxon.
 */
public final class IcuTokenizerService {
    public List<TokenSegment> segment(String input, String localeTag) {
        final String normalized = Normalizer.normalize(input == null ? "" : input, Normalizer.Form.NFC);
        final BreakIterator iterator = BreakIterator.getWordInstance(resolveLocale(localeTag));
        iterator.setText(normalized);

        final List<TokenSegment> segments = new ArrayList<>();
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            final String text = normalized.substring(start, end);
            segments.add(new TokenSegment(text, start, end, isWordLike(text)));
        }
        return segments;
    }

    public String segmentAsJson(String input, String localeTag) {
        final StringBuilder json = new StringBuilder();
        json.append('[');

        boolean first = true;
        for (TokenSegment segment : segment(input, localeTag)) {
            if (!first) {
                json.append(',');
            }
            first = false;
            json.append('{')
                .append("\"text\":\"").append(escapeJson(segment.text())).append('"')
                .append(",\"start\":").append(segment.startOffset())
                .append(",\"end\":").append(segment.endOffset())
                .append(",\"wordLike\":").append(segment.wordLike())
                .append('}');
        }

        json.append(']');
        return json.toString();
    }

    private ULocale resolveLocale(String localeTag) {
        if (localeTag == null || localeTag.isBlank()) {
            return ULocale.ROOT;
        }
        return ULocale.forLanguageTag(localeTag);
    }

    private boolean isWordLike(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }

        return text.codePoints().anyMatch(cp -> {
            final int type = Character.getType(cp);
            return Character.isLetterOrDigit(cp)
                || type == Character.NON_SPACING_MARK
                || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK
                || type == Character.LETTER_NUMBER
                || type == Character.OTHER_NUMBER
                || type == Character.CONNECTOR_PUNCTUATION;
        });
    }

    private String escapeJson(String input) {
        final StringBuilder escaped = new StringBuilder();
        input.codePoints().forEach(cp -> {
            switch (cp) {
                case '\\' -> escaped.append("\\\\");
                case '"' -> escaped.append("\\\"");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (cp < 0x20) {
                        escaped.append(String.format("\\u%04X", cp));
                    } else {
                        escaped.appendCodePoint(cp);
                    }
                }
            }
        });
        return escaped.toString();
    }
}
