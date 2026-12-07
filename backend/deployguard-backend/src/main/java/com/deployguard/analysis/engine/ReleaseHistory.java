package com.deployguard.analysis.engine;

import java.util.*;

public record ReleaseHistory(int sampled, int inspected, List<Hotspot> hotspots, List<Related> related) {
    public record Hotspot(String path, int touches) {}
    public record Related(String path, String companion, int together, int touches) {}

    public static ReleaseHistory summarize(List<Set<String>> history, int sampled, Set<String> changed,
                                           Set<String> flagged, boolean allPathsKnown) {
        List<Hotspot> hotspots = new ArrayList<>();
        List<Related> related = new ArrayList<>();
        for (String path : new TreeSet<>(changed)) {
            var touches = history.stream().filter(files -> files.contains(path)).toList();
            if (touches.isEmpty()) continue;
            if (flagged.contains(path)) hotspots.add(new Hotspot(path, touches.size()));
            if (!allPathsKnown || touches.size() < 3) continue;
            Map<String,Integer> counts = new TreeMap<>();
            for (var files : touches) {
                for (String other : files) {
                    if (!changed.contains(other)) counts.merge(other, 1, Integer::sum);
                }
            }
            counts.forEach((other, count) -> {
                if (count >= 3 && count * 5 >= touches.size() * 4)
                    related.add(new Related(path, other, count, touches.size()));
            });
        }
        hotspots.sort(Comparator.comparingInt(Hotspot::touches).reversed().thenComparing(Hotspot::path));
        related.sort(Comparator.comparingInt(Related::together).reversed()
                .thenComparing(Related::path).thenComparing(Related::companion));
        return new ReleaseHistory(sampled, history.size(), hotspots, related.stream().limit(10).toList());
    }
}
