package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Entry;
import com.valuetodays.rpgnext.core.character.CharacterState;
import com.valuetodays.rpgnext.core.event.EventDefinition.*;
import com.valuetodays.rpgnext.core.event.GameProgress.EventKey;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Pure Java game lifecycle, including the map-to-battle transition. */
public final class GameSession {
    public enum Mode { TITLE, EXPLORING, PAUSED, BATTLE }
    public record Marker(String name, Set<TilePosition> tiles) {
        public Marker {
            tiles = Set.copyOf(tiles);
        }
    }
    public record Reward(int experience, int silver) {}

    private final ContentPack content;
    private final BattleEngine.Choice choice;
    private Mode mode = Mode.TITLE;
    private RuntimeCoordinator runtime;
    private CharacterState hero;
    private BattleEngine battle;
    private BattleContent.Encounter encounter;
    private BattleEngine.RoundResult lastRound;
    private long silver;

    public GameSession(ContentPack content) {
        this(content, bound -> java.util.concurrent.ThreadLocalRandom.current().nextInt(bound));
    }

    public GameSession(ContentPack content, BattleEngine.Choice choice) {
        this.content = Objects.requireNonNull(content);
        this.choice = Objects.requireNonNull(choice);
    }

    public ContentPack content() { return content; }
    public Mode mode() { return mode; }
    public RuntimeCoordinator runtime() { return runtime; }
    public Entry hero() { return hero == null ? null : hero.battleEntry(); }
    public CharacterState heroState() { return hero; }
    public long experience() { return hero == null ? 0 : hero.experience(); }
    public long silver() { return silver; }
    public BattleEngine battle() { return battle; }
    public BattleEngine.RoundResult lastRound() { return lastRound; }
    public Reward reward() {
        return battle != null && battle.result() == BattleEngine.Result.VICTORY
            ? new Reward(encounter.experience(), encounter.silver()) : null;
    }

    public String objective() {
        if (runtime == null) {
            throw new IllegalStateException("No active game");
        }
        return content.objective(runtime.map().id(), runtime.progress().flags());
    }

    /** Render only encounters whose event can still be entered, without exposing debug regions. */
    public List<Marker> markers() {
        if (runtime == null) {
            return List.of();
        }
        var map = runtime.map();
        var result = new ArrayList<Marker>();
        for (var event : map.events()) {
            if (event.repeat() == Repeat.ONCE && runtime.progress().completedOnce().contains(new EventKey(map.id(), event.id()))
                || event.repeat() == Repeat.ONCE_PER_MAP_LOAD && runtime.completedPerLoad().contains(event.id())) {
                continue;
            }
            if (!event.conditions().stream().filter(FlagCondition.class::isInstance)
                .map(FlagCondition.class::cast).allMatch(c -> runtime.progress().flag(c.flagId()) == c.expected())) {
                continue;
            }
            for (var action : event.actions()) {
                if (action instanceof StartBattle start && event.triggers().getFirst() instanceof PositionTrigger trigger) {
                    result.add(new Marker(content.battle().encounter(start.encounterId()).name(),
                        map.regions().get(trigger.regionId()).tiles()));
                }
            }
        }
        return List.copyOf(result);
    }

    public void newGame() {
        runtime = new RuntimeCoordinator(content.catalog(), content.initialMap());
        hero = CharacterState.start(content.battle().heroGrowth(), 1);
        silver = 0;
        clearBattle();
        mode = Mode.EXPLORING;
    }

    public void pause() {
        if (mode == Mode.EXPLORING) {
            mode = Mode.PAUSED;
        }
    }

    public void resume() {
        if (mode == Mode.PAUSED) {
            mode = Mode.EXPLORING;
        }
    }

    public void update(double elapsed, RuntimeCoordinator.Input input) {
        if (mode == Mode.EXPLORING) {
            runtime.advanceFrame(elapsed, input);
            if (runtime.battleRequest() != null) {
                encounter = content.battle().encounter(runtime.battleRequest().encounterId());
                var entries = new ArrayList<Entry>();
                entries.add(hero.battleEntry());
                entries.addAll(encounter.enemies());
                battle = new BattleEngine(entries, choice);
                lastRound = null;
                mode = Mode.BATTLE;
            }
        }
    }

    public BattleEngine.RoundResult resolveRound(List<BattleEngine.Command> commands) {
        if (mode != Mode.BATTLE) {
            throw new IllegalStateException("No active battle");
        }
        lastRound = battle.resolve(commands);
        return lastRound;
    }

    /** One acknowledgement commits victory rewards and the map event, or abandons a lost game. */
    public void acknowledgeBattle() {
        if (mode != Mode.BATTLE || battle.result() == BattleEngine.Result.ONGOING) {
            throw new IllegalStateException("No finished battle");
        }
        if (battle.result() == BattleEngine.Result.VICTORY) {
            long nextSilver = Math.addExact(silver, encounter.silver());
            var view = battle.combatant(hero.growth().id());
            var nextHero = hero.afterBattle(view).gainExperience(encounter.experience());
            runtime.completeBattle(true);
            hero = nextHero;
            silver = nextSilver;
            mode = Mode.EXPLORING;
        } else {
            runtime.completeBattle(false);
            runtime = null;
            hero = null;
            silver = 0;
            mode = Mode.TITLE;
        }
        clearBattle();
    }

    private void clearBattle() {
        battle = null;
        encounter = null;
        lastRound = null;
    }
}
