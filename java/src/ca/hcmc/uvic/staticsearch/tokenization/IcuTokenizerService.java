package ca.hcmc.uvic.staticsearch.tokenization;

import com.ibm.icu.text.BreakIterator;
import com.ibm.icu.util.ULocale;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * ICU-backed tokenizer service that can also be exposed through Saxon.
 */
public final class IcuTokenizerService {
    private static final Pattern HIRAGANA_ONLY = Pattern.compile("^[\\p{IsHiragana}ー]+$");
    private static final Pattern POLITE_JAPANESE_WORD = Pattern.compile("^.+(?:ます|ました|ません|ましょう|ませんでした)$");

    public List<TokenSegment> segment(String input, String localeTag) {
        final String normalized = normalizeText(input);
        final ULocale locale = resolveLocale(localeTag);
        final BreakIterator iterator = BreakIterator.getWordInstance(locale);
        iterator.setText(normalized);

        final List<TokenSegment> segments = new ArrayList<>();
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            final String text = normalized.substring(start, end);
            segments.add(new TokenSegment(text, start, end, isWordLike(text)));
        }
        return mergeJapanesePoliteForms(segments, locale);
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

    private String normalizeText(String input) {
        return Normalizer.normalize(input == null ? "" : input, Normalizer.Form.NFKC);
    }

    private List<TokenSegment> mergeJapanesePoliteForms(List<TokenSegment> segments, ULocale locale) {
        if (!isJapaneseLocale(locale) || segments.isEmpty()) {
            return segments;
        }

        final List<TokenSegment> merged = new ArrayList<>();
        int i = 0;
        while (i < segments.size()) {
            final TokenSegment current = segments.get(i);
            final int mergeEnd = findJapanesePoliteMergeEnd(segments, i);
            if (mergeEnd > i) {
                merged.add(new TokenSegment(
                    joinSegmentText(segments, i, mergeEnd),
                    current.startOffset(),
                    segments.get(mergeEnd).endOffset(),
                    true
                ));
                i = mergeEnd + 1;
            } else {
                merged.add(current);
                i++;
            }
        }
        return merged;
    }

    private int findJapanesePoliteMergeEnd(List<TokenSegment> segments, int startIndex) {
        final TokenSegment start = segments.get(startIndex);
        if (!start.wordLike()) {
            return -1;
        }

        final StringBuilder candidate = new StringBuilder(start.text());
        int mergeEnd = -1;
        TokenSegment previous = start;
        for (int i = startIndex + 1; i < segments.size(); i++) {
            final TokenSegment next = segments.get(i);
            if (!canExtendJapanesePoliteCandidate(previous, next)) {
                break;
            }
            candidate.append(next.text());
            if (POLITE_JAPANESE_WORD.matcher(candidate).matches()) {
                mergeEnd = i;
            }
            previous = next;
        }
        return mergeEnd;
    }

    private boolean canExtendJapanesePoliteCandidate(TokenSegment previous, TokenSegment next) {
        return next.wordLike()
            && previous.endOffset() == next.startOffset()
            && HIRAGANA_ONLY.matcher(next.text()).matches();
    }

    private boolean isJapaneseLocale(ULocale locale) {
        return locale != null && "ja".equalsIgnoreCase(locale.getLanguage());
    }

    private String joinSegmentText(List<TokenSegment> segments, int startIndex, int endIndex) {
        final StringBuilder joined = new StringBuilder();
        for (int i = startIndex; i <= endIndex; i++) {
            joined.append(segments.get(i).text());
        }
        return joined.toString();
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
