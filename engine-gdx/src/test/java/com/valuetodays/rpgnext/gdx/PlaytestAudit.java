package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.event.EventDefinition;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Development checks for chapters whose physical maps are all intended to be revisitable. */
final class PlaytestAudit {
    private PlaytestAudit() {}

    static Set<String> inventory(List<String> rows) throws IOException {
        var names = new TreeSet<String>();
        var windows = new HashSet<String>();
        int number = 0;
        for (String row : rows) {
            number++;
            if (!row.matches("[a-f0-9]{64} [A-Za-z0-9_./-]+[.]png")) {
                throw new IOException("art.sha256 line " + number + ": expected lower-case digest and PNG path");
            }
            String name = row.substring(65);
            for (String part : name.split("/", -1)) {
                if (part.isEmpty() || part.equals(".") || part.equals("..") || part.endsWith(".")) {
                    throw new IOException("art.sha256 line " + number + ": invalid path " + name);
                }
            }
            if (!windows.add(name.toLowerCase(Locale.ROOT))) {
                throw new IOException("art.sha256 line " + number + ": duplicate path " + name);
            }
            names.add(name);
        }
        if (names.isEmpty()) {
            throw new IOException("Empty art.sha256");
        }
        return names;
    }

    static void matchImages(List<String> assets, List<String> rows) throws IOException {
        var actual = inventory(rows);
        var expected = new TreeSet<String>();
        assets.stream().filter(path -> path.toLowerCase(Locale.ROOT).endsWith(".png")).forEach(expected::add);
        var missing = new TreeSet<>(expected);
        missing.removeAll(actual);
        actual.removeAll(expected);
        if (!missing.isEmpty() || !actual.isEmpty()) {
            throw new IOException("art.sha256 vs manifest: missing=" + missing + ", undeclared=" + actual);
        }
    }

    record Door(String source, String event, String target) {}
    record Report(int maps, int events, int doors, int images) {}

    static Report inspect(StoryContentBundle bundle) {
        var chapter = bundle.chapter();
        var maps = chapter.catalog().maps();
        if (!maps.keySet().equals(bundle.manifest().maps().keySet())) {
            throw new IllegalArgumentException("Map IDs differ: manifest " + bundle.manifest().maps().keySet()
                + " vs chapter " + maps.keySet());
        }
        var doors = new ArrayList<Door>();
        int events = 0;
        for (var map : maps.values()) {
            for (var event : map.events()) {
                events++;
                for (var action : EventDefinition.expandedActions(event.actions())) {
                    if (action instanceof EventDefinition.TransferMap move && move.nextEvent() == null) {
                        doors.add(new Door(map.id(), event.id(), move.mapId()));
                    }
                }
            }
        }
        checkRoutes(chapter.initialMap(), maps.keySet(), doors);
        int png = (int) bundle.manifest().assets().stream().filter(s -> s.endsWith(".png")).count();
        return new Report(maps.size(), events, doors.size(), png);
    }

    static void checkRoutes(String start, Set<String> maps, List<Door> doors) {
        if (!maps.contains(start)) {
            throw new IllegalArgumentException("Missing start map " + start);
        }
        var forward = new HashMap<String, Set<String>>();
        var reverse = new HashMap<String, Set<String>>();
        for (var door : doors) {
            if (!maps.contains(door.source()) || !maps.contains(door.target())) {
                throw new IllegalArgumentException("Unknown physical transfer " + door);
            }
            forward.computeIfAbsent(door.source(), key -> new HashSet<>()).add(door.target());
            reverse.computeIfAbsent(door.target(), key -> new HashSet<>()).add(door.source());
        }
        var unreachable = missing(start, maps, forward);
        var trapped = missing(start, maps, reverse);
        if (!unreachable.isEmpty() || !trapped.isEmpty()) {
            throw new IllegalArgumentException("Physical routes for " + start + ": unreachable=" + unreachable
                + ", no return=" + trapped);
        }
    }

    private static Set<String> missing(String start, Set<String> maps, Map<String, Set<String>> edges) {
        var unseen = new TreeSet<>(maps);
        var queue = new ArrayDeque<String>();
        unseen.remove(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            for (String next : edges.getOrDefault(queue.removeFirst(), Set.of())) {
                if (unseen.remove(next)) {
                    queue.addLast(next);
                }
            }
        }
        return unseen;
    }
}
