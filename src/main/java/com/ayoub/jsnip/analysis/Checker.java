package com.ayoub.jsnip.analysis;


import javax.tools.*;
import java.net.URI;
import java.util.*;

/**
 * Finds compile errors in unrun input by compiling it inside a wrapper class.
 */
public final class Checker {

    /**
     * One error range in the input.
     *
     * @param start start offset
     * @param end end offset
     * @param message compiler message
     */
    public record Problem(int start, int end, String message) {
    }

    /** Utility class. */
    private Checker() {
    }

    /**
     * Tries the input as statements, as an expression and as a member.
     *
     * @param imports import declarations
     * @param members   fields, methods and types already declared
     * @param input editor text
     * @param classpath classpath entries
     * @return errors, empty if any form compiles
     */
    public static List<Problem> check(String imports, String members, String input, List<String> classpath) {
        String head = imports + "class W {\n" + members;
        List<Problem> first = compile(head + "void r() throws Throwable {\n", input, "\n;}}", classpath);
        if (first.isEmpty()
                || compile(head + "void r() throws Throwable { var v = \n", input, "\n;}}", classpath).isEmpty()
                || compile(head + "void r() throws Throwable { \n", input, "\n;;}}", classpath).isEmpty()
                || compile(head, input, "\n}", classpath).isEmpty()) {
            return List.of();
        }
        return first;
    }

    /**
     * Compiles one wrapping in memory without writing classes.
     *
     * @param prefix code before the input
     * @param input editor text
     * @param suffix code after the input
     * @param classpath classpath entries
     * @return errors located inside the input
     */
    private static List<Problem> compile(String prefix, String input, String suffix, List<String> classpath) {
        var source = new SimpleJavaFileObject(URI.create("string:///W.java"), JavaFileObject.Kind.SOURCE) {
            @Override
            public CharSequence getCharContent(boolean ignore) {
                return prefix + input + suffix;
            }
        };
        var found = new DiagnosticCollector<JavaFileObject>();
        List<String> options = new ArrayList<>(List.of("-proc:none"));
        if (!classpath.isEmpty()) {
            options.addAll(List.of("-classpath", String.join(java.io.File.pathSeparator, classpath)));
        }
        try {
            var task = (com.sun.source.util.JavacTask) ToolProvider.getSystemJavaCompiler()
                    .getTask(null, null, found, options, null, List.of(source));
            task.analyze();
        } catch (java.io.IOException e) {
            return List.of();
        }
        return found.getDiagnostics().stream()
                .filter(d -> d.getKind() == Diagnostic.Kind.ERROR)
                .map(d -> {
                    int start = (int) Math.clamp(d.getStartPosition() - prefix.length(), 0, Math.max(0, input.length() - 1));
                    int end = (int) Math.clamp(d.getEndPosition() - prefix.length(), start + 1, Math.max(start + 1, input.length()));
                    return new Problem(start, Math.min(end, input.length()), d.getMessage(Locale.ENGLISH));
                }).toList();
    }
}
