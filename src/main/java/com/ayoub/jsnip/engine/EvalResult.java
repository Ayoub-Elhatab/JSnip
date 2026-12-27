package com.ayoub.jsnip.engine;


/**
 * Outcome of one evaluation.
 *
 * @param source the evaluated code
 * @param output printed output, values and errors
 * @param failed whether any snippet failed
 * @param millis run time in milliseconds
 */
public record EvalResult(
        String source,
        String output,
        boolean failed,
        long millis
) {}
