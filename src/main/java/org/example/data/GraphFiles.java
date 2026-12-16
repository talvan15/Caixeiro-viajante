package org.example.data;

import com.google.gson.GsonBuilder;
import com.google.gson.Strictness;
import org.example.model.Graph;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.nio.file.Path;
import java.util.List;

/** Persiste os mapas editáveis como JSON com validação pelo modelo. */
public final class GraphFiles {
    private GraphFiles() {}

    private record Document(int version, boolean directed, List<Graph.Vertex> vertices, List<Graph.Edge> edges) {}

    public static Graph read(Path path) throws IOException {
        if (Files.size(path) > 8_000_000) throw new IOException("Arquivo maior que 8 MB.");
        try (var reader = Files.newBufferedReader(path)) {
            var document = new GsonBuilder().setStrictness(Strictness.STRICT).create().fromJson(reader, Document.class);
            if (document == null || document.version() != 1 || document.vertices() == null || document.edges() == null) {
                throw new IOException("JSON inválido ou versão incompatível.");
            }
            return new Graph(document.vertices(), document.edges(), document.directed());
        } catch (RuntimeException exception) {
            throw new IOException("O JSON contém um ponto ou estrada inválida.", exception);
        }
    }

    public static void write(Graph graph, Path path) throws IOException {
        Path destination = path.toAbsolutePath();
        Path temporary = Files.createTempFile(destination.getParent(), ".deserto-", ".json");
        try {
            try (var writer = Files.newBufferedWriter(temporary)) {
                new GsonBuilder().setPrettyPrinting().create().toJson(
                        new Document(1, graph.directed(), graph.vertices(), graph.edges()), writer);
            }
            try {
                Files.move(temporary, destination, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, destination, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
