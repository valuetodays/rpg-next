package com.valuetodays.rpgnext.core.battle;

import com.valuetodays.rpgnext.core.character.Attributes;
import com.valuetodays.rpgnext.core.item.Inventory;
import com.valuetodays.rpgnext.core.item.ItemDefinition.Medicine;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.EnumMap;
import com.valuetodays.rpgnext.core.character.AttributeMath;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

import static com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side;

/** Round-based domain engine. No rendering, wall-clock, or blocking waits. */
public final class BattleEngine {
    public enum Result { ONGOING, VICTORY, DEFEAT, ESCAPED }
    public enum Status { POISON, SLEEP, SEAL, CONFUSE }
    public enum Kind { ATTACK, SKILL, ITEM, DEFEND, WAIT, ESCAPE }
    public enum AiTarget { RANDOM, LOWEST_HP, FIRST }
    public enum Outcome { ATTACK, SKILL, ITEM, DEFEND, WAIT, SKIPPED, POISON, STATUS_EXPIRED, ESCAPE_SUCCEEDED, ESCAPE_FAILED }
    public record Entry(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                        List<SkillDefinition> skills, Attributes baseAttributes,
                        Attributes fixedAttributes, Attributes equipmentPercent, AiTarget aiTarget) {
        public Entry(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                     List<SkillDefinition> skills, Attributes baseAttributes,
                     Attributes fixedAttributes, Attributes equipmentPercent) {
            this(definition, hp, mp, statuses, skills, baseAttributes, fixedAttributes, equipmentPercent, AiTarget.RANDOM);
        }

        public Entry(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                     List<SkillDefinition> skills, Attributes baseAttributes) {
            this(definition, hp, mp, statuses, skills, baseAttributes,
                new Attributes(definition.maxHp() - baseAttributes.hp(), definition.maxMp() - baseAttributes.mp(),
                    definition.attack() - baseAttributes.attack(), definition.defense() - baseAttributes.defense(),
                    definition.speed() - baseAttributes.speed()), Attributes.ZERO);
        }

        public Entry(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                     List<SkillDefinition> skills) {
            this(definition, hp, mp, statuses, skills, new Attributes(definition.maxHp(), definition.maxMp(),
                definition.attack(), definition.defense(), definition.speed()));
        }

        public Entry {
            Objects.requireNonNull(definition);
            Objects.requireNonNull(baseAttributes);
            Objects.requireNonNull(fixedAttributes);
            Objects.requireNonNull(equipmentPercent);
            Objects.requireNonNull(aiTarget);
            var expected = AttributeMath.persistent(baseAttributes, fixedAttributes, equipmentPercent);
            if (baseAttributes.hp() == 0 || expected.hp() != definition.maxHp() || expected.mp() != definition.maxMp()
                || expected.attack() != definition.attack() || expected.defense() != definition.defense()
                || expected.speed() != definition.speed()) {
                throw new IllegalArgumentException("Inconsistent battle attribute sources");
            }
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
            return full(d, skills, AiTarget.RANDOM);
        }

        public static Entry full(CombatantDefinition d, List<SkillDefinition> skills, AiTarget aiTarget) {
            var base = new Attributes(d.maxHp(), d.maxMp(), d.attack(), d.defense(), d.speed());
            return new Entry(d, d.maxHp(), d.maxMp(), Set.of(), skills, base, Attributes.ZERO,
                Attributes.ZERO, aiTarget);
        }
    }

    public record Command(String actorId, Kind kind, String targetId, String skillId, String itemId) {
        public Command(String actorId, Kind kind, String targetId, String skillId) {
            this(actorId, kind, targetId, skillId, null);
        }
        public Command {
            Objects.requireNonNull(actorId);
            Objects.requireNonNull(kind);
            if ((kind == Kind.ATTACK || kind == Kind.ITEM) && targetId == null
                || (kind == Kind.DEFEND || kind == Kind.WAIT || kind == Kind.ESCAPE) && targetId != null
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
        public static Command escape(String actor) {
            return new Command(actor, Kind.ESCAPE, null, null);
        }
    }

    /** Expiry is inclusive: applied in round r, lasts through the end of round r + turns. */
    public record Modifier(String skillId, int attackPercent, int defensePercent, int speedPercent,
                           long expiresAfterRound) {}

    public record View(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                       List<SkillDefinition> skills, Map<Status, Long> statusExpiry,
                       Map<String, Modifier> modifiers) {
        public View(CombatantDefinition definition, int hp, int mp, Set<Status> statuses,
                    List<SkillDefinition> skills) {
            this(definition, hp, mp, statuses, skills, Map.of(), Map.of());
        }

        public View {
            statuses = Set.copyOf(statuses);
            skills = List.copyOf(skills);
            statusExpiry = Map.copyOf(statusExpiry);
            modifiers = Map.copyOf(modifiers);
        }
    }
    /** One target of a resolved cast, including zero-effect hits and explicit revival. */
    public record TargetImpact(String targetId, int hpDelta, int mpDelta,
                               Set<Status> statusesAdded, Set<Status> statusesRemoved, boolean revived) {
        public TargetImpact {
            Objects.requireNonNull(targetId);
            statusesAdded = Set.copyOf(statusesAdded);
            statusesRemoved = Set.copyOf(statusesRemoved);
        }
    }

    /** One logical action, not one record per target. Group casts have null targetId and amount=0. */
    public record ActionRecord(int round, String actorId, String targetId, Outcome outcome,
                               int amount, String detail, List<View> after, String skillId,
                               SkillDefinition.Effect skillEffect, List<TargetImpact> impacts) {
        public ActionRecord(int round, String actorId, String targetId, Outcome outcome,
                            int amount, String detail, List<View> after) {
            this(round, actorId, targetId, outcome, amount, detail, after, null, null, List.of());
        }

        public ActionRecord {
            after = List.copyOf(after);
            impacts = List.copyOf(impacts);
        }

        public boolean affects(String id) {
            return id.equals(targetId) || impacts.stream().anyMatch(impact -> impact.targetId().equals(id));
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
        final AiTarget aiTarget;
        final EnumSet<Status> statuses = EnumSet.noneOf(Status.class);
        final Map<Status, Long> statusExpiry = new EnumMap<>(Status.class);
        final Map<String, Modifier> modifiers = new TreeMap<>();
        final Attributes base, fixed, equipmentPercent;
        int hp, mp;
        boolean defending;

        Actor(Entry entry) {
            definition = entry.definition();
            base = entry.baseAttributes();
            fixed = entry.fixedAttributes();
            equipmentPercent = entry.equipmentPercent();
            skills = entry.skills();
            aiTarget = entry.aiTarget();
            statuses.addAll(entry.statuses());
            hp = entry.hp();
            mp = entry.mp();
        }

        boolean alive() { return hp > 0; }
        CombatantDefinition effective() {
            if (modifiers.isEmpty()) {
                return definition;
            }
            long attack = equipmentPercent.attack(), defense = equipmentPercent.defense(), speed = equipmentPercent.speed();
            for (var modifier : modifiers.values()) {
                attack += modifier.attackPercent();
                defense += modifier.defensePercent();
                speed += modifier.speedPercent();
            }
            return new CombatantDefinition(definition.id(), definition.name(), definition.side(),
                definition.playerControlled(), definition.maxHp(), definition.maxMp(),
                AttributeMath.battle(base.attack(), fixed.attack(), attack),
                AttributeMath.battle(base.defense(), fixed.defense(), defense),
                AttributeMath.battle(base.speed(), fixed.speed(), speed));
        }

        View view() {
            return new View(effective(), hp, mp, statuses, skills, statusExpiry, modifiers);
        }
    }

    private final Map<String, Actor> actors = new TreeMap<>();
    private final Choice choice;
    private final int escapeChance;
    private final Map<String, Medicine> medicines;
    private final List<BattlePhase> phases;
    private int phaseIndex;
    private Transition pending;
    private Inventory bag;
    private int round;
    private Result result = Result.ONGOING;

    public BattleEngine(List<Entry> entries, Choice choice) {
        this(entries, choice, Inventory.empty(), Map.of());
    }

    public BattleEngine(List<Entry> entries, Choice choice, Inventory bag, Map<String, Medicine> medicines) {
        this(entries, choice, bag, medicines, 0);
    }

    public BattleEngine(List<Entry> entries, Choice choice, Inventory bag, Map<String, Medicine> medicines,
                        int escapeChance) {
        this(entries, choice, bag, medicines, escapeChance, List.of());
    }

    public BattleEngine(List<Entry> entries, Choice choice, Inventory bag, Map<String, Medicine> medicines,
                        int escapeChance, List<BattlePhase> phases) {
        this.phases = List.copyOf(phases);
        if (!this.phases.isEmpty()) {
            BattlePhase.validate(entries, this.phases);
        }
        if (escapeChance < 0 || escapeChance > 100) {
            throw new IllegalArgumentException("Escape chance must be 0..100");
        }
        this.escapeChance = escapeChance;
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

    /** Only the token issued by this encounter at this boundary can resume combat. */
    public record Transition(String phaseId, int round) {}

    public Transition pendingTransition() { return pending; }

    public String pendingMessage() {
        return pending == null ? null : phases.get(phaseIndex).message();
    }

    public String currentPhaseId() {
        return phaseIndex == 0 ? null : phases.get(phaseIndex - 1).id();
    }

    public void confirmTransition(Transition token) {
        if (pending == null || pending != token) {
            throw new IllegalStateException("No matching phase transition");
        }
        var phase = phases.get(phaseIndex);
        actors.values().removeIf(a -> a.definition.side() == Side.ENEMY
            && (phase.trigger() != BattlePhase.Trigger.ADD || !a.alive()));
        for (var actor : actors.values()) {
            if (actor.definition.side() != Side.PARTY) {
                continue;
            }
            if (actor.alive()) {
                actor.hp = (int) Math.min(actor.definition.maxHp(), (long) actor.hp + phase.restoreHp());
                actor.mp = (int) Math.min(actor.definition.maxMp(), (long) actor.mp + phase.restoreMp());
            }
            if (phase.cleanse() != BattlePhase.Cleanse.KEEP) {
                actor.statuses.removeIf(s -> s != Status.POISON || phase.cleanse() == BattlePhase.Cleanse.ALL);
                actor.statusExpiry.clear();
                actor.modifiers.clear();
            }
        }
        for (var entry : phase.enemies()) {
            actors.put(entry.definition().id(), new Actor(entry));
        }
        phaseIndex++;
        pending = null;
    }

    /** Why the current transition was reached. No cause is exposed outside the confirmation window. */
    public enum PhaseCause { CLEAR, THRESHOLD, LETHAL, REMOVED }

    public PhaseCause pendingCause() {
        return pending == null ? null : phaseCause();
    }

    private PhaseCause phaseCause() {
        if (phaseIndex == phases.size()) {
            return null;
        }
        var phase = phases.get(phaseIndex);
        if (phase.trigger() == BattlePhase.Trigger.CLEAR) {
            return alive(Side.ENEMY) ? null : PhaseCause.CLEAR;
        }
        // Validation proves a missing target was removed as a casualty during reinforcement.
        var target = actors.get(phase.target());
        if (target == null) {
            return PhaseCause.REMOVED;
        }
        if (!target.alive()) {
            return PhaseCause.LETHAL;
        }
        return 100L * target.hp <= (long) phase.percent() * target.definition.maxHp()
            ? PhaseCause.THRESHOLD : null;
    }

    public Result result() { return result; }
    public boolean escapeAllowed() { return escapeChance > 0; }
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
        if (result != Result.ONGOING || pending != null) {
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
        if (pending != null) {
            throw new IllegalStateException("Awaiting phase confirmation");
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
        if (commands.values().stream().filter(c -> c.kind() == Kind.ESCAPE).count() > 1) {
            throw new IllegalArgumentException("Only one escape attempt per round");
        }
        var order = new ArrayList<>(living());
        for (var a : order) {
            if (!a.definition.playerControlled()) {
                var command = chooseAiCommand(a);
                validateSelection(a, command);
                commands.put(a.definition.id(), command);
            }
        }
        order.sort(Comparator.<Actor>comparingInt(a -> a.effective().speed()).reversed()
            .thenComparing(a -> a.definition.id()));
        round++;
        actors.values().forEach(a -> a.defending = false);
        var records = new ArrayList<ActionRecord>();
        var knockedOut = new HashSet<String>();
        for (var a : order) {
            if (result != Result.ONGOING) {
                break;
            }
            if (!a.alive() || knockedOut.contains(a.definition.id())) {
                record(records, a, null, Outcome.SKIPPED, 0, "dead");
                continue;
            }
            var command = commands.get(a.definition.id());
            if (a.statuses.contains(Status.SLEEP)) {
                record(records, a, null, Outcome.SKIPPED, 0, "sleep");
            } else if (a.statuses.contains(Status.CONFUSE)) {
                var targets = living();
                attack(records, a, randomTarget(targets), 0, Outcome.ATTACK);
            } else {
                execute(records, a, command);
            }
            if (result != Result.ESCAPED && a.alive() && a.statuses.contains(Status.POISON)) {
                int damage = Math.min(a.hp - 1, Math.max(1, a.hp / 4));
                a.hp -= damage;
                record(records, a, a, Outcome.POISON, damage, "poison");
            }
            // A character knocked out after command collection loses that round's remaining turn,
            // even if a later ally revives them before their original speed slot.
            for (var member : order) {
                if (!member.alive()) {
                    knockedOut.add(member.definition.id());
                    member.defending = false;
                }
            }
            checkResult();
            if (pending != null) {
                break;
            }
        }
        if (result == Result.ONGOING) {
            expireEffects(records);
        }
        actors.values().forEach(a -> a.defending = false);
        return new RoundResult(round, result, records);
    }

    private Actor randomTarget(List<Actor> targets) {
        if (targets.size() == 1) {
            return targets.getFirst();
        }
        int selected = choice.index(targets.size());
        if (selected < 0 || selected >= targets.size()) {
            throw new IllegalStateException("Choice outside bounds");
        }
        return targets.get(selected);
    }

    private Actor selectAiTarget(Actor caster, List<Actor> targets) {
        return switch (caster.aiTarget) {
            case RANDOM -> randomTarget(targets);
            case LOWEST_HP -> targets.stream().min(Comparator.<Actor>comparingInt(t -> t.hp)
                .thenComparing(t -> t.definition.id())).orElseThrow();
            case FIRST -> targets.getFirst();
        };
    }

    /** Choose once, at round collection. The same legality checks and execution apply to every actor. */
    private Command chooseAiCommand(Actor a) {
        String id = a.definition.id();
        if (a.statuses.contains(Status.SLEEP) || a.statuses.contains(Status.CONFUSE)) {
            return Command.waitTurn(id);
        }
        if (!a.statuses.contains(Status.SEAL)) {
            // The authored skill list is priority order, not a random lottery of impossible actions.
            for (var skill : a.skills) {
                if (a.mp < skill.mpCost()) {
                    continue;
                }
                var useful = skillTargets(a, skill).stream().filter(t -> usefulAiSkill(skill, t)).toList();
                if (useful.isEmpty()) {
                    continue;
                }
                if (skill.target().group()) {
                    return Command.skill(id, null, skill.id());
                }
                var target = skill.effect() == SkillDefinition.Effect.HEAL
                    ? useful.stream().min(Comparator.<Actor>comparingDouble(t -> (double) t.hp / t.definition.maxHp())
                        .thenComparing(t -> t.definition.id())).orElseThrow()
                    : selectAiTarget(a, useful);
                return Command.skill(id, target.definition.id(), skill.id());
            }
        }
        var opponents = living().stream().filter(t -> t.definition.side() != a.definition.side()).toList();
        if (opponents.isEmpty()) {
            return Command.waitTurn(id);
        }
        return Command.attack(id, selectAiTarget(a, opponents).definition.id());
    }

    private static boolean usefulAiSkill(SkillDefinition skill, Actor target) {
        return switch (skill.effect()) {
            case DAMAGE, REVIVE -> true;
            case HEAL -> skill.power() > 0 && (long) target.hp * 2 <= target.definition.maxHp();
            case CLEANSE -> !target.statuses.isEmpty();
            case POISON, SLEEP, SEAL, CONFUSE -> !target.statuses.contains(Status.valueOf(skill.effect().name()));
            case BUFF, DEBUFF -> !target.modifiers.containsKey(skill.id());
        };
    }

    private SkillDefinition skill(Actor a, String id) {
        return a.skills.stream().filter(s -> s.id().equals(id)).findFirst()
            .orElseThrow(() -> new IllegalArgumentException("Unknown learned skill: " + id));
    }

    private boolean legalSkillTarget(Actor caster, Actor target, SkillDefinition skill) {
        boolean ally = caster.definition.side() == target.definition.side();
        return skill.target().friendly() == ally
            && (skill.target() != SkillDefinition.Target.SELF || caster == target)
            && (skill.effect() == SkillDefinition.Effect.REVIVE ? !target.alive() : target.alive());
    }

    private List<Actor> skillTargets(Actor caster, SkillDefinition skill) {
        return actors.values().stream().filter(target -> legalSkillTarget(caster, target, skill)).toList();
    }

    /** Shared target enumeration used by the selection UI and domain validation. */
    public List<String> skillTargets(String actorId, String skillId) {
        var caster = actor(actorId);
        return skillTargets(caster, skill(caster, skillId)).stream().map(target -> target.definition.id()).toList();
    }

    private List<Actor> selectedSkillTargets(Actor caster, SkillDefinition skill, String targetId) {
        if (skill.target().group()) {
            if (targetId != null) {
                throw new IllegalArgumentException("Group skill does not take a single target");
            }
            return skillTargets(caster, skill);
        }
        if (targetId == null) {
            throw new IllegalArgumentException("Single skill requires a target");
        }
        var target = actor(targetId);
        return legalSkillTarget(caster, target, skill) ? List.of(target) : List.of();
    }

    private void validateSelection(Actor a, Command c) {
        if (c.kind() == Kind.ESCAPE) {
            if (!escapeAllowed() || a.definition.side() != Side.PARTY || !a.definition.playerControlled()) {
                throw new IllegalArgumentException("Escape not allowed");
            }
            return;
        }
        if (c.kind() == Kind.WAIT || c.kind() == Kind.DEFEND) {
            return;
        }
        if (c.kind() == Kind.SKILL) {
            var skill = skill(a, c.skillId());
            if (a.mp < skill.mpCost() || selectedSkillTargets(a, skill, c.targetId()).isEmpty()) {
                throw new IllegalArgumentException("Invalid skill target or insufficient MP");
            }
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
        throw new IllegalArgumentException("Unknown command kind");
    }

    private void execute(List<ActionRecord> records, Actor a, Command c) {
        switch (c.kind()) {
            case WAIT -> record(records, a, null, Outcome.WAIT, 0, "wait");
            case ESCAPE -> {
                int roll = escapeChance == 100 ? 0 : choice.index(100);
                if (roll < 0 || roll >= 100) {
                    throw new IllegalStateException("Choice outside bounds");
                }
                if (roll < escapeChance) {
                    result = Result.ESCAPED;
                    record(records, a, null, Outcome.ESCAPE_SUCCEEDED, 0, "escaped");
                } else {
                    record(records, a, null, Outcome.ESCAPE_FAILED, 0, "escape failed");
                }
            }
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
            case SKILL -> cast(records, a, c);
        }
    }

    private void cast(List<ActionRecord> records, Actor caster, Command command) {
        var skill = skill(caster, command.skillId());
        var targets = selectedSkillTargets(caster, skill, command.targetId());
        if (caster.statuses.contains(Status.SEAL) || caster.mp < skill.mpCost() || targets.isEmpty()) {
            records.add(new ActionRecord(round, caster.definition.id(), command.targetId(), Outcome.SKIPPED,
                0, "skill unavailable", combatants(), skill.id(), skill.effect(), List.of()));
            return;
        }

        // One charge and one immutable result for the complete cast; target IDs are sorted by the actor map.
        // Snapshot targets before charging so self-target MP changes are represented accurately.
        var before = targets.stream().map(Actor::view).toList();
        caster.mp -= skill.mpCost();
        var impacts = new ArrayList<TargetImpact>();
        for (int i = 0; i < targets.size(); i++) {
            var target = targets.get(i);
            var old = before.get(i);
            switch (skill.effect()) {
                case DAMAGE -> damage(caster, target, skill.power());
                case HEAL -> target.hp += Math.min(target.definition.maxHp() - target.hp, skill.power());
                case REVIVE -> target.hp = Math.min(target.definition.maxHp(), skill.power());
                case POISON, SLEEP, SEAL, CONFUSE -> applyStatus(target, skill);
                case CLEANSE -> {
                    target.statuses.clear();
                    target.statusExpiry.clear();
                }
                case BUFF, DEBUFF -> target.modifiers.put(skill.id(), new Modifier(skill.id(),
                    skill.attackPercent(), skill.defensePercent(), skill.speedPercent(), (long) round + skill.turns()));
            }
            var added = new HashSet<>(target.statuses);
            added.removeAll(old.statuses());
            var removed = new HashSet<>(old.statuses());
            removed.removeAll(target.statuses);
            impacts.add(new TargetImpact(target.definition.id(), target.hp - old.hp(), target.mp - old.mp(),
                added, removed, old.hp() == 0 && target.hp > 0));
        }
        int amount = skill.target().group() ? 0 : Math.abs(impacts.getFirst().hpDelta());
        String detail = switch (skill.effect()) {
            case DAMAGE -> "damage";
            case HEAL -> "heal";
            case REVIVE -> "revive";
            default -> skill.effect().name();
        };
        records.add(new ActionRecord(round, caster.definition.id(), command.targetId(), Outcome.SKILL,
            amount, detail, combatants(), skill.id(), skill.effect(), impacts));
    }

    private void applyStatus(Actor target, SkillDefinition skill) {
        var status = Status.valueOf(skill.effect().name());
        target.statuses.add(status);
        if (skill.turns() == 0) {
            target.statusExpiry.remove(status);
        } else {
            target.statusExpiry.put(status, (long) round + skill.turns());
        }
    }

    private void expireEffects(List<ActionRecord> records) {
        for (var actor : actors.values()) {
            var expired = actor.statusExpiry.entrySet().stream().filter(e -> e.getValue() <= round)
                .map(Map.Entry::getKey).toList();
            expired.forEach(status -> {
                actor.statuses.remove(status);
                actor.statusExpiry.remove(status);
            });
            boolean removed = actor.modifiers.values().removeIf(modifier -> modifier.expiresAfterRound() <= round);
            if (!expired.isEmpty() || removed) {
                record(records, actor, actor, Outcome.STATUS_EXPIRED, 0, "timed effects expired");
            }
        }
    }

    private int damage(Actor a, Actor target, int power) {
        long raw = Math.max(1L, (long) a.effective().attack() + power - target.effective().defense());
        if (target.defending) {
            raw = Math.max(1, raw / 2);
        }
        int damage = (int) Math.min(target.hp, raw);
        target.hp -= damage;
        return damage;
    }

    private void attack(List<ActionRecord> records, Actor a, Actor target, int power, Outcome outcome) {
        record(records, a, target, outcome, damage(a, target, power), "damage");
    }

    private void record(List<ActionRecord> records, Actor actor, Actor target,
                        Outcome outcome, int amount, String detail) {
        records.add(new ActionRecord(round, actor.definition.id(),
            target == null ? null : target.definition.id(), outcome, amount, detail, combatants()));
    }

    private void checkResult() {
        if (result == Result.ONGOING) {
            if (!alive(Side.PARTY)) {
                result = Result.DEFEAT;
            } else if (phaseCause() != null) {
                pending = new Transition(phases.get(phaseIndex).id(), round);
            } else if (!alive(Side.ENEMY)) {
                result = Result.VICTORY;
            }
        }
        if (result != Result.ONGOING) {
            actors.values().forEach(a -> {
                a.statuses.remove(Status.SLEEP);
                a.statuses.remove(Status.CONFUSE);
                a.statuses.remove(Status.SEAL);
                a.statusExpiry.clear();
                a.modifiers.clear();
            });
        }
    }
}
