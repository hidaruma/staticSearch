package ca.hcmc.uvic.staticsearch.tokenization;

/**
 * Represents one contiguous segment produced by a tokenizer.
 */
public record TokenSegment(String text, int startOffset, int endOffset, boolean wordLike) {
}
