package com.ayoub.jsnip.engine;


import com.ayoub.jsnip.analysis.Checker;
import jdk.jshell.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;

/**
 * Owns one JShell instance. All shell calls run on a single background thread.
 */
public class ShellEngine implements AutoCloseable {

    private final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    private final PrintStream stream = new PrintStream(buffer, true, StandardCharsets.UTF_8);
    private final JShell shell = JShell.builder().out(stream).err(stream).build();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread thread = new Thread(r, "jsnip-shell");
        thread.setDaemon(true);
        return thread;
    });

    private final List<String> classpath = new CopyOnWriteArrayList<>();

    /**
     * Creates the engine and applies the default imports.
     */
    public ShellEngine() {
        worker.execute(() -> List.of("java.io.*", "java.math.*", "java.nio.file.*", "java.util.*",
                        "java.util.function.*", "java.util.stream.*")
                .forEach(name -> shell.eval("import " + name + ";")));
    }

    /**
     * Checks whether the input can be run.
     *
     * @param input editor text
     * @return false if more lines are needed
     */
    public CompletableFuture<Boolean> isComplete(String input) {
        return submit(() -> {
            String rest = input;
            while (!rest.isBlank()) {
                var info = shell.sourceCodeAnalysis().analyzeCompletion(rest);
                if (info.completeness() == SourceCodeAnalysis.Completeness.DEFINITELY_INCOMPLETE) return false;
                if (!info.completeness().isComplete()) break;
                rest = info.remaining();
            }
            return true;
        });
    }

    /**
     * Evaluates every snippet in the input, stopping at the first failure.
     *
     * @param input one or more snippets
     * @return the combined result
     */
    public CompletableFuture<EvalResult> eval(String input) {
        return submit(() -> {
            long start = System.nanoTime();
            buffer.reset();
            StringBuilder out = new StringBuilder();
            boolean failed = false;
            String rest = input;
            while (!rest.isBlank() && !failed) {
                var info = shell.sourceCodeAnalysis().analyzeCompletion(rest);
                boolean complete = info.completeness().isComplete();
                for (SnippetEvent event : shell.eval(complete ? info.source() : rest)) {
                    if (event.causeSnippet() == null) failed |= describe(event, out);
                }
                rest = complete ? info.remaining() : "";
            }
            String printed = buffer.toString(StandardCharsets.UTF_8);
            return new EvalResult(input, (printed + out).strip(), failed, (System.nanoTime() - start) / 1_000_000);
        });
    }

    /**
     * Appends a readable description of an event.
     *
     * @param event the snippet event
     * @param out target text
     * @return true if the snippet failed
     */
    private boolean describe(SnippetEvent event, StringBuilder out) {
        if (event.exception() != null) {
            Throwable ex = event.exception();
            String type = ex instanceof EvalException e ? e.getExceptionClassName() : ex.getClass().getName();
            out.append(type).append(": ").append(ex.getMessage()).append('\n');
            return true;
        }
        if (event.status() != Snippet.Status.VALID) {
            shell.diagnostics(event.snippet())
                    .forEach(d -> out.append(d.getMessage(Locale.ENGLISH)).append('\n'));
            return event.status() == Snippet.Status.REJECTED;
        }
        if (event.value() != null && !event.value().isEmpty()) {
            if (event.snippet() instanceof VarSnippet v) out.append(v.name()).append(" ==> ");
            out.append(event.value()).append('\n');
        }
        return false;
    }

    /**
     * Computes completions at the caret.
     *
     * @param input editor text
     * @param caret caret position
     * @return the full replacement texts, each paired with the new caret position
     */
    public CompletableFuture<List<Map.Entry<String, Integer>>> complete(String input, int caret) {
        return submit(() -> {
            int[] anchor = new int[1];
            return shell.sourceCodeAnalysis().completionSuggestions(input, caret, anchor).stream()
                    .map(SourceCodeAnalysis.Suggestion::continuation)
                    .distinct()
                    .limit(15)
                    .map(c -> Map.entry(input.substring(0, anchor[0]) + c + input.substring(caret),
                            anchor[0] + c.length()))
                    .toList();
        });
    }

    /**
     * Collects the active declarations.
     *
     * @return the inspector snapshot
     */
    public CompletableFuture<ShellState> state() {
        return submit(() -> new ShellState(
                shell.variables().filter(v -> shell.status(v) == Snippet.Status.VALID)
                        .map(v -> v.typeName() + " " + v.name() + " = " + shell.varValue(v)).toList(),
                java.util.stream.Stream.concat(
                        shell.methods().filter(m -> shell.status(m).isActive())
                                .map(m -> {
                                    String signature = m.signature();
                                    int end = signature.lastIndexOf(')') + 1;
                                    return signature.substring(end) + " " + m.name() + signature.substring(0, end);
                                }),
                        shell.types().filter(t -> shell.status(t).isActive())
                                .map(t -> "type " + t.name())).toList(),
                shell.imports().filter(i -> shell.status(i).isActive())
                        .map(ImportSnippet::fullname).toList()));
    }

    /**
     * Returns the source of the active snippets, without statements such as loops.
     *
     * @return script text in evaluation order
     */
    public CompletableFuture<String> script() {
        return submit(() -> String.join("\n", shell.snippets()
                .filter(s -> shell.status(s).isActive())
                .filter(s -> s.kind() != Snippet.Kind.STATEMENT)
                .map(Snippet::source)
                .toList()));
    }

    /**
     * Adds a JAR or class directory.
     *
     * @param path the classpath entry
     */
    public void addToClasspath(Path path) {
        worker.execute(() -> {
            shell.addToClasspath(path.toString());
            classpath.add(path.toString());
        });
    }

    /**
     * Finds compile errors without running the input.
     *
     * @param input editor text
     * @return the problems
     */
    public CompletableFuture<List<Checker.Problem>> check(String input) {
        return submit(() -> {
            StringBuilder imports = new StringBuilder();
            StringBuilder members = new StringBuilder();
            shell.snippets().filter(s -> shell.status(s).isActive()).forEach(s -> {
                if (s instanceof ImportSnippet) imports.append(s.source().strip().replaceAll(";$", "")).append(";\n");
                else if (s instanceof VarSnippet v && !v.typeName().contains("$")) {
                    members.append(v.typeName()).append(' ').append(v.name()).append(";\n");
                } else if (s instanceof MethodSnippet || s instanceof TypeDeclSnippet) {
                    members.append(s.source()).append('\n');
                }
            });
            return Checker.check(imports.toString(), members.toString(), input, classpath);
        });
    }

    /**
     * Gets signatures and Javadoc at the caret.
     *
     * @param input editor text
     * @param caret caret position
     * @return readable documentation, possibly empty
     */
    public CompletableFuture<String> docs(String input, int caret) {
        return submit(() -> shell.sourceCodeAnalysis().documentation(input, caret, true).stream()
                .limit(4)
                .map(d -> d.javadoc() == null ? d.signature()
                        : d.signature() + "\n" + d.javadoc().substring(0, Math.min(400, d.javadoc().length())))
                .collect(java.util.stream.Collectors.joining("\n\n")));
    }

    /**
     * Renders a variable as tab separated rows, the first being the header.
     *
     * @param name variable name
     * @return the rows
     */
    public CompletableFuture<List<String[]>> table(String name) {
        return submit(() -> {
            buffer.reset();
            shell.eval("""
                    { /*jsnip*/ Object o = %s;
                    java.util.Collection<?> c = o instanceof java.util.Map<?,?> m ? m.entrySet()
                        : o instanceof java.util.Collection<?> k ? k
                        : o instanceof Object[] a ? java.util.Arrays.asList(a) : java.util.Collections.singletonList(o);
                    java.util.function.Function<Object,String> s = v -> String.valueOf(v).replaceAll("[\\t\\r\\n]", " ");
                    var f = c.isEmpty() ? null : c.iterator().next();
                    if (f instanceof java.util.Map.Entry) System.out.println("key\\tvalue");
                    else if (f != null && f.getClass().isRecord()) System.out.println(java.util.Arrays.stream(f.getClass().getRecordComponents())
                        .map(x -> x.getName()).collect(java.util.stream.Collectors.joining("\\t")));
                    else System.out.println("value");
                    for (Object e : c) {
                        if (e instanceof java.util.Map.Entry<?,?> p) System.out.println(s.apply(p.getKey()) + "\\t" + s.apply(p.getValue()));
                        else if (e != null && e.getClass().isRecord()) {
                            var row = new java.util.StringJoiner("\\t");
                            for (var x : e.getClass().getRecordComponents()) {
                                try { x.getAccessor().setAccessible(true); row.add(s.apply(x.getAccessor().invoke(e))); }
                                catch (ReflectiveOperationException ex) { row.add("?"); }
                            }
                            System.out.println(row);
                        } else System.out.println(s.apply(e));
                    } }
                    """.formatted(name));
            return buffer.toString(StandardCharsets.UTF_8).lines().map(l -> l.split("\t", -1)).toList();
        });
    }

    /** Interrupts the running snippet. */
    public void stop() {
        shell.stop();
    }

    /** Stops execution and releases the shell. */
    @Override
    public void close() {
        shell.stop();
        worker.shutdownNow();
        shell.close();
    }

    /**
     * Runs a task on the shell thread. Tasks sent after closing are ignored.
     *
     * @param task the task
     * @param <T> result type
     * @return the pending result
     */
    private <T> CompletableFuture<T> submit(Supplier<T> task) {
        if (worker.isShutdown()) return new CompletableFuture<>();
        return CompletableFuture.supplyAsync(task, worker);
    }
}
