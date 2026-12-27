package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

/** Read only. None of these queries consumes an input, a receipt, or a scheduler trace. */
final class EventInspector {
    private static final int PAGE = 6;
    private boolean visible;
    private int page;
    private RuntimeCoordinator previous;
    private long load;

    void toggle() {
        visible = !visible;
        previous = null;
        page = 0;
    }

    void turn(int delta) {
        if (visible) {
            page += delta;
        }
    }

    List<String> lines(GameSession game) {
        if (!visible || game == null || game.runtime() == null) {
            previous = null;
            return List.of();
        }
        var r = game.runtime();
        if (previous != r || load != r.mapLoadId()) {
            previous = r;
            load = r.mapLoadId();
            page = 0;
        }
        var rows = new ArrayList<String>();
        var here = r.movement().position("player");
        var facing = r.facing("player");
        var front = switch (facing) {
            case LEFT -> new TilePosition(here.x() - 1, here.y());
            case RIGHT -> new TilePosition(here.x() + 1, here.y());
            case UP -> new TilePosition(here.x(), here.y() + 1);
            case DOWN -> new TilePosition(here.x(), here.y() - 1);
        };
        rows.add("V  STORY   " + r.map().id() + "   " + game.mode() + "   save " + (game.canSave() ? "yes" : "no"));
        rows.add("Player " + here.x() + "," + here.y() + " " + facing + "   lead " + game.mapLeaderIdentity().orElse("-"));
        rows.add("Party " + game.party().stream().map(c -> c.growth().id()).toList() + "   silver " + game.silver());
        var active = r.activeEvent();
        rows.add("Event " + (active == null ? "-" : active.eventId()));
        rows.add(active == null ? "Action -" : "Action " + (active.actionIndex() + 1) + "  " + active.phase()
            + (r.dialogue() == null ? "" : "  SAY"));
        var pending = r.pendingEvents();
        rows.add("Queue " + pending.size() + (pending.isEmpty() ? "" : "  " + pending.getFirst().eventId()));
        var details = new ArrayList<String>();
        r.movement().positions().entrySet().stream().filter(e -> front.equals(e.getValue()))
            .map(e -> "Facing NPC " + e.getKey()).sorted().forEach(details::add);
        r.map().regions().entrySet().stream().filter(e -> e.getValue().tiles().contains(here)
            || e.getValue().tiles().contains(front))
            .map(e -> (e.getValue().tiles().contains(here) ? "Here " : "Ahead ") + e.getKey())
            .sorted().forEach(details::add);
        details.addAll(StoryDiagnosis.front(game, front));
        var history = r.history();
        for (int i = history.size() - 1; i >= Math.max(0, history.size() - 3); i--) {
            var trace = history.get(i);
            details.add("Log " + trace.eventId() + " " + trace.actionType());
        }
        new TreeMap<>(r.progress().flags()).forEach((key, value) -> details.add((value ? "+ " : "- ") + key));
        int pages = Math.max(1, (details.size() + PAGE - 1) / PAGE);
        page = Math.floorMod(page, pages);
        rows.add("B / N   " + (page + 1) + "/" + pages + "    regions, checks, log, flags");
        rows.addAll(details.subList(page * PAGE, Math.min(details.size(), (page + 1) * PAGE)));
        return rows;
    }
}
