package org.example.data;

import org.example.model.Graph;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GraphFilesTest {
    @TempDir Path folder;

    @Test void jsonPreservesDirectionsNamesCoordinatesAndZeroWeight() throws IOException {
        var graph = new Graph(List.of(new Graph.Vertex("Toca da manhã", .25, .36),
                new Graph.Vertex("Ponte", .61, .85)), List.of(new Graph.Edge(0, 1, 0)), true);
        Path file = folder.resolve("mapa.json");
        GraphFiles.write(graph, file);
        var copy = GraphFiles.read(file);
        assertTrue(copy.directed());
        assertEquals(graph.vertices(), copy.vertices());
        assertEquals(graph.edges(), copy.edges());
        assertEquals(0, copy.weight(0, 1));
        assertEquals(Graph.INF, copy.weight(1, 0));
        Files.writeString(file, "{\"version\":9,\"vertices\":[],\"edges\":[]}");
        assertThrows(IOException.class, () -> GraphFiles.read(file));
    }
}
