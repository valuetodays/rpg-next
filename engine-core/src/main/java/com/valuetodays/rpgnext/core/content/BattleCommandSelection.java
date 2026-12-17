package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.SkillDefinition.Target;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Collect a full round of player commands without changing the battle until submitted. */
public final class BattleCommandSelection {
    public record Option(Command command, String skillName, String targetName, int mpCost) {}
    private final BattleEngine battle;
    private final List<String> actors;
    private final List<Command> chosen = new ArrayList<>();
    private int cursor;

    public BattleCommandSelection(BattleEngine battle) {
        this.battle = Objects.requireNonNull(battle);
        actors = battle.awaitingCommands();
    }

    public boolean ready() { return chosen.size() == actors.size(); }
    public int cursor() { return cursor; }
    public String actorId() { return ready() ? null : actors.get(chosen.size()); }
    public List<Command> chosen() { return List.copyOf(chosen); }

    public List<Option> options() {
        if (ready()) {
            return List.of();
        }
        var actor = battle.combatant(actorId());
        var options = new ArrayList<Option>();
        for (var target : battle.combatants()) {
            if (target.hp() > 0 && target.definition().side() != actor.definition().side()) {
                options.add(new Option(Command.attack(actorId(), target.definition().id()), null,
                    target.definition().name(), 0));
            }
        }
        for (var skill : actor.skills()) {
            if (skill.mpCost() > actor.mp() || actor.statuses().contains(BattleEngine.Status.SEAL)) {
                continue;
            }
            var targets = battle.skillTargets(actorId(), skill.id());
            if (skill.target().group()) {
                if (!targets.isEmpty()) {
                    String name = skill.target() == Target.ALL_ALLIES ? "全体队友" : "全体敌人";
                    options.add(new Option(Command.skill(actorId(), null, skill.id()), skill.name(), name, skill.mpCost()));
                }
            } else {
                for (String target : targets) {
                    options.add(new Option(Command.skill(actorId(), target, skill.id()),
                        skill.name(), battle.combatant(target).definition().name(), skill.mpCost()));
                }
            }
        }
        for (var entry : battle.medicines().entrySet().stream().sorted(java.util.Map.Entry.comparingByKey()).toList()) {
            long reserved = chosen.stream().filter(c -> c.kind() == BattleEngine.Kind.ITEM
                && entry.getKey().equals(c.itemId())).count();
            if (reserved >= battle.bag().count(entry.getKey())) {
                continue;
            }
            for (var target : battle.combatants()) {
                if (target.hp() > 0 && target.definition().side() == actor.definition().side()) {
                    options.add(new Option(Command.item(actorId(), target.definition().id(), entry.getKey()),
                        entry.getValue().name(), target.definition().name(), 0));
                }
            }
        }
        options.add(new Option(Command.defend(actorId()), null, null, 0));
        options.add(new Option(Command.waitTurn(actorId()), null, null, 0));
        return List.copyOf(options);
    }

    public void move(int delta) {
        if (!ready()) {
            cursor = Math.floorMod(cursor + delta, options().size());
        }
    }

    public void choose() {
        if (ready()) {
            throw new IllegalStateException("All commands collected");
        }
        chosen.add(options().get(cursor).command());
        cursor = 0;
    }

    public void undo() {
        if (!chosen.isEmpty()) {
            chosen.removeLast();
            cursor = 0;
        }
    }

    public List<Command> commands() {
        if (!ready()) {
            throw new IllegalStateException("Incomplete round");
        }
        return chosen();
    }
}
