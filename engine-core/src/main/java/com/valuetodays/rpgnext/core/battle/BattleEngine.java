package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;

/** Round-based domain engine. No rendering, wall-clock, or blocking waits. */
public final class BattleEngine {
    public enum Result { ONGOING, VICTORY, DEFEAT }
    public enum Status { POISON, SLEEP, SEAL, CONFUSE }
    public enum Kind { ATTACK, SKILL, ITEM, DEFEND, WAIT }
    public enum Outcome { ATTACK, SKILL, ITEM, DEFEND, WAIT, SKIPPED, POISON }
    public record Entry(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                        List<SkillDefinition> skills) {
        public Entry {
            Objects.requireNonNull(definition);
            statuses = Set.copyOf(statuses);
            skills = List.copyOf(skills);
            if (hp < 0 || hp > definition.maxHp() || mp < 0 || mp > definition.maxMp()) {
                throw new IllegalArgumentException("Invalid initial HP/MP");
            }
            if (skills.stream().map(SkillDefinition::id).distinct().count() != skills.size()) {
                throw new IllegalArgumentException("Duplicate learned skill");
            }
        }

        public static Entry full(CombatantDefinition d, List<SkillDefinition> skills) {
            return new Entry(d, d.maxHp(), d.maxMp(), Set.of(), skills);
        }
    }

    public record Command(String actorId, Kind kind, String targetId, String skillId, String itemId) {
        public Command(String actorId, Kind kind, String targetId, String skillId) {
            this(actorId, kind, targetId, skillId, null);
        }
        public Command {
            Objects.requireNonNull(actorId);
            Objects.requireNonNull(kind);
            if ((kind == Kind.ATTACK || kind == Kind.SKILL || kind == Kind.ITEM) != (targetId != null)
                || (kind == Kind.SKILL) != (skillId != null) || (kind == Kind.ITEM) != (itemId != null)) {
                throw new IllegalArgumentException("Invalid command shape");
            }
        }

        public static Command attack(String actor, String target) {
            return new Command(actor, Kind.ATTACK, target, null);
        }
        public static Command skill(String actor, String target, String skill) {
            return new Command(actor, Kind.SKILL, target, skill);
        }
        public static Command item(String actor, String target, String item) {
            return new Command(actor, Kind.ITEM, target, null, item);
        }
        public static Command defend(String actor) {
            return new Command(actor, Kind.DEFEND, null, null);
        }
        public static Command waitTurn(String actor) {
            return new Command(actor, Kind.WAIT, null, null);
        }
    }

    public record View(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                       List<SkillDefinition> skills) {}
    /** Read-only post-action state for replay. No presentation timing belongs in the domain. */
    public record ActionRecord(int round, String actorId, String targetId, Outcome outcome,
                               int amount, String detail, List<View> after) {
        public ActionRecord {
            after = List.copyOf(after);
        }
    }
    public record RoundResult(int round, Result result, List<ActionRecord> actions) {
        public RoundResult {
            actions = List.copyOf(actions);
        }
    }

    /** Injectable bounded choice for deterministic confusion and future balance testing. */
    @FunctionalInterface
    public interface Choice {
        int index(int bound);
    }

    private static final class Actor {
        final CombatantDefinition definition;
        final List<SkillDefinition> skills;
        final EnumSet<Status> statuses = EnumSet.noneOf(Status.class);
        int hp, mp;
        boolean defending;

        Actor(Entry entry) {
            definition = entry.definition();
            skills = entry.skills();
            statuses.addAll(entry.statuses());
            hp = entry.hp();
            mp = entry.mp();
        }

        boolean alive() { return hp > 0; }
        View view() {
            return new View(definition, hp, mp, Set.copyOf(statuses), skills);
        }
    }

    private final Map<String, Actor> actors = new TreeMap<>();
    private final Choice choice;
    private final Map<String, Medicine> medicines;
    private Inventory bag;
    private int round;
    private Result result = Result.ONGOING;

    public BattleEngine(List<Entry> entries, Choice choice) {
        this(entries, choice, Inventory.empty(), Map.of());
    }

    public BattleEngine(List<Entry> entries, Choice choice, Inventory bag, Map<String, Medicine> medicines) {
        this.choice = Objects.requireNonNull(choice);
        this.bag = Objects.requireNonNull(bag);
        this.medicines = Map.copyOf(medicines);
        for (var e : this.medicines.entrySet()) {
            if (!e.getKey().equals(e.getValue().id()) || !e.getValue().permanent().equals(Attributes.ZERO)) {
                throw new IllegalArgumentException("Invalid battle medicine");
            }
        }
        for (var entry : entries) {
            if (actors.putIfAbsent(entry.definition().id(), new Actor(entry)) != null) {
                throw new IllegalArgumentException("Duplicate combatant: " + entry.definition().id());
            }
        }
        if (!alive(Side.PARTY) || !alive(Side.ENEMY)) {
            throw new IllegalArgumentException("Both sides need a living combatant");
        }
    }

    public Result result() { return result; }
    public Inventory bag() { return bag; }
    public Map<String, Medicine> medicines() { return medicines; }
    public int round() { return round; }
    public List<View> combatants() { return actors.values().stream().map(Actor::view).toList(); }
    public View combatant(String id) { return actor(id).view(); }

    private Actor actor(String id) {
        var actor = actors.get(id);
        if (actor == null) {
            throw new IllegalArgumentException("Unknown combatant: " + id);
        }
        return actor;
    }

    private boolean alive(Side side) {
        return actors.values().stream().anyMatch(a -> a.alive() && a.definition.side() == side);
    }

    private List<Actor> living() {
        return actors.values().stream().filter(Actor::alive).toList();
    }

    public List<String> awaitingCommands() {
        if (result != Result.ONGOING) {
            return List.of();
        }
        return living().stream().filter(a -> a.definition.playerControlled())
            .map(a -> a.definition.id()).toList();
    }

    /** Validate the entire player batch before any mutation. AI commands are also collected before actions. */
    public RoundResult resolve(List<Command> playerCommands) {
        if (result != Result.ONGOING) {
            throw new IllegalStateException("Battle already finished");
        }
        var commands = new LinkedHashMap<String, Command>();
        var expected = Set.copyOf(awaitingCommands());
        var reserved = new HashMap<String, Integer>();
        for (var command : playerCommands) {
            if (!expected.contains(command.actorId()) || commands.putIfAbsent(command.actorId(), command) != null) {
                throw new IllegalArgumentException("Unexpected or duplicate player command");
            }
            validateSelection(actor(command.actorId()), command);
            if (command.kind() == Kind.ITEM
                && reserved.merge(command.itemId(), 1, Integer::sum) > bag.count(command.itemId())) {
                throw new IllegalArgumentException("Insufficient shared medicine for round");
            }
        }
        if (!commands.keySet().equals(expected)) {
            throw new IllegalArgumentException("Missing player command");
        }
        var order = new ArrayList<>(living());
        for (var a : order) {
            if (!a.definition.playerControlled()) {
                var target = firstOpponent(a);
                commands.put(a.definition.id(), Command.attack(a.definition.id(), target.definition.id()));
            }
        }
        order.sort(Comparator.<Actor>comparingInt(a -> a.definition.speed()).reversed()
            .thenComparing(a -> a.definition.id()));
        round++;
        actors.values().forEach(a -> a.defending = false);
        var records = new ArrayList<ActionRecord>();
        for (var a : order) {
            if (result != Result.ONGOING) {
                break;
            }
            if (!a.alive()) {
                record(records, a, null, Outcome.SKIPPED, 0, "dead");
                continue;
            }
            var command = commands.get(a.definition.id());
            if (a.statuses.contains(Status.SLEEP)) {
                record(records, a, null, Outcome.SKIPPED, 0, "sleep");
            } else if (a.statuses.contains(Status.CONFUSE)) {
                var targets = living();
                int selected = choice.index(targets.size());
                if (selected < 0 || selected >= targets.size()) {
                    throw new IllegalStateException("Choice outside bounds");
                }
                attack(records, a, targets.get(selected), 0, Outcome.ATTACK);
            } else {
                execute(records, a, command);
            }
            if (a.alive() && a.statuses.contains(Status.POISON)) {
                int damage = Math.min(a.hp - 1, Math.max(1, a.hp / 4));
                a.hp -= damage;
                record(records, a, a, Outcome.POISON, damage, "poison");
            }
            checkResult();
        }
        actors.values().forEach(a -> a.defending = false);
        return new RoundResult(round, result, records);
    }

    private Actor firstOpponent(Actor a) {
        return living().stream().filter(t -> t.definition.side() != a.definition.side()).findFirst().orElseThrow();
    }

    private SkillDefinition skill(Actor a, String id) {
        return a.skills.stream().filter(s -> s.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown learned skill: " + id));
    }

    private void validateSelection(Actor a, Command c) {
        if (c.kind() == Kind.WAIT || c.kind() == Kind.DEFEND) {
            return;
        }
        var target = actor(c.targetId());
        if (!target.alive()) {
            throw new IllegalArgumentException("Target is dead");
        }
        boolean ally = target.definition.side() == a.definition.side();
        if (c.kind() == Kind.ATTACK) {
            if (ally) {
                throw new IllegalArgumentException("Attack requires enemy target");
            }
            return;
        }
        if (c.kind() == Kind.ITEM) {
            if (!ally || a.definition.side() != Side.PARTY || !medicines.containsKey(c.itemId())) {
                throw new IllegalArgumentException("Invalid medicine target or ID");
            }
            return;
        }
        var skill = skill(a, c.skillId());
        if ((skill.effect() == SkillDefinition.Effect.HEAL) != ally || a.mp < skill.mpCost()) {
            throw new IllegalArgumentException("Invalid skill target or insufficient MP");
        }
    }

    private void execute(List<ActionRecord> records, Actor a, Command c) {
        switch (c.kind()) {
            case WAIT -> record(records, a, null, Outcome.WAIT, 0, "wait");
            case DEFEND -> {
                a.defending = true;
                record(records, a, null, Outcome.DEFEND, 0, "defend");
            }
            case ATTACK -> {
                var target = actor(c.targetId());
                if (!target.alive()) {
                    record(records, a, target, Outcome.SKIPPED, 0, "target dead");
                } else {
                    attack(records, a, target, 0, Outcome.ATTACK);
                }
            }
            case ITEM -> {
                var target = actor(c.targetId());
                var medicine = medicines.get(c.itemId());
                if (!target.alive() || bag.count(c.itemId()) == 0) {
                    record(records, a, target, Outcome.SKIPPED, 0, "medicine unavailable");
                    return;
                }
                int hp = Math.min(medicine.hp(), target.definition.maxHp() - target.hp);
                int mp = Math.min(medicine.mp(), target.definition.maxMp() - target.mp);
                boolean cure = medicine.curePoison() && target.statuses.contains(Status.POISON);
                if (hp == 0 && mp == 0 && !cure) {
                    record(records, a, target, Outcome.SKIPPED, 0, "medicine has no effect");
                    return;
                }
                bag = bag.remove(c.itemId(), 1);
                target.hp += hp;
                target.mp += mp;
                if (cure) {
                    target.statuses.remove(Status.POISON);
                }
                record(records, a, target, Outcome.ITEM, hp,
                    medicine.id() + ":hp=" + hp + ",mp=" + mp + ",cure=" + cure);
            }
            case SKILL -> {
                var target = actor(c.targetId());
                var skill = skill(a, c.skillId());
                if (a.statuses.contains(Status.SEAL) || a.mp < skill.mpCost() || !target.alive()) {
                    record(records, a, target, Outcome.SKIPPED, 0, "skill unavailable");
                    return;
                }
                a.mp -= skill.mpCost();
                switch (skill.effect()) {
                    case DAMAGE -> attack(records, a, target, skill.power(), Outcome.SKILL);
                    case HEAL -> {
                        int amount = Math.min(target.definition.maxHp() - target.hp, skill.power());
                        target.hp += amount;
                        record(records, a, target, Outcome.SKILL, amount, "heal");
                    }
                    case POISON, SLEEP, SEAL, CONFUSE -> {
                        target.statuses.add(Status.valueOf(skill.effect().name()));
                        record(records, a, target, Outcome.SKILL, 0, skill.effect().name());
                    }
                }
            }
        }
    }

    private void attack(List<ActionRecord> records, Actor a, Actor target, int power, Outcome outcome) {
        long raw = Math.max(1L, (long) a.definition.attack() + power - target.definition.defense());
        if (target.defending) {
            raw = Math.max(1, raw / 2);
        }
        int damage = (int) Math.min(target.hp, raw);
        target.hp -= damage;
        record(records, a, target, outcome, damage, "damage");
    }

    private void record(List<ActionRecord> records, Actor actor, Actor target,
                        Outcome outcome, int amount, String detail) {
        records.add(new ActionRecord(round, actor.definition.id(),
            target == null ? null : target.definition.id(), outcome, amount, detail, combatants()));
    }

    private void checkResult() {
        if (!alive(Side.PARTY)) {
            result = Result.DEFEAT;
        } else if (!alive(Side.ENEMY)) {
            result = Result.VICTORY;
        }
        if (result != Result.ONGOING) {
            actors.values().forEach(a -> {
                a.statuses.remove(Status.SLEEP);
                a.statuses.remove(Status.CONFUSE);
                a.statuses.remove(Status.SEAL);
            });
        }
    }
}
