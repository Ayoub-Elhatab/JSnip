package com.ayoub.jsnip.engine;


import java.util.List;

/**
 * Snapshot shown in the inspector.
 *
 * @param variables variable descriptions
 * @param methods method and type descriptions
 * @param imports imported names
 */
public record ShellState(
        List<String> variables,
        List<String> methods,
        List<String> imports
) {}
