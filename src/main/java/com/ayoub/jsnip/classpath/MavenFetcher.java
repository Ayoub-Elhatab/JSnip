package com.ayoub.jsnip.classpath;


import com.ayoub.jsnip.session.Store;
import java.io.File;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;

/**
 * Downloads a dependency and its transitive JARs using the installed Maven.
 */
public final class MavenFetcher {

    /** Utility class. */
    private MavenFetcher() {
    }

    /**
     * Resolves coordinates. Blocks until Maven finishes.
     *
     * @param coordinates groupId:artifactId:version
     * @return the downloaded JARs
     * @throws IOException if Maven fails
     * @throws InterruptedException if interrupted
     */
    public static List<Path> fetch(String coordinates) throws IOException, InterruptedException {
        String[] p = coordinates.strip().split(":");
        if (p.length != 3 || !coordinates.strip().matches("[\\w.\\-:]+")) {
            throw new IOException("Use groupId:artifactId:version");
        }
        Path dir = Store.HOME.resolve("libs/" + String.join("_", p));
        Files.createDirectories(dir);
        Path pom = dir.resolve("pom.xml");
        Files.writeString(pom, """
                <project xmlns="http://maven.apache.org/POM/4.0.0"><modelVersion>4.0.0</modelVersion>
                <groupId>tmp</groupId><artifactId>tmp</artifactId><version>1</version><dependencies><dependency>
                <groupId>%s</groupId><artifactId>%s</artifactId><version>%s</version>
                </dependency></dependencies></project>""".formatted((Object[]) p));
        String mvn = System.getProperty("os.name").startsWith("Windows") ? "mvn.cmd" : "mvn";
        File log = dir.resolve("maven.log").toFile();
        int code = new ProcessBuilder(mvn, "-q", "-f", pom.toString(), "dependency:copy-dependencies",
                "-DoutputDirectory=" + dir).redirectErrorStream(true).redirectOutput(log).start().waitFor();
        if (code != 0) throw new IOException("Maven failed, see " + log);
        try (var files = Files.list(dir)) {
            return files.filter(f -> f.toString().endsWith(".jar")).toList();
        }
    }
}
