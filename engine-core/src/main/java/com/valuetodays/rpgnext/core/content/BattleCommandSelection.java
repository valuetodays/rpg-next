package com.valuetodays.rpgnext.core.content;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Command;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Kind;
import java.util.LinkedHashMap;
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
    public enum Stage { CATEGORY, ABILITY, TARGET, READY }
    /** Ability entries carry rule identity, independently of translated display labels. */
    public record MenuEntry(String label, boolean enabled, Kind abilityKind, String abilityId) {
        public MenuEntry(String label, boolean enabled) {
            this(label, enabled, null, null);
        }
    }
    private Kind category;
    private String ability;
    private int menuCursor;
    private Stage stage = Stage.CATEGORY;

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
        if (battle.escapeAllowed() && chosen.stream().noneMatch(c -> c.kind() == Kind.ESCAPE)) {
            options.add(new Option(Command.escape(actorId()), null, null, 0));
        }
        return List.copyOf(options);
    }

    /** Layered desktop menu shares the same legal command options and reservations as the flat API. */
    public Stage stage() { return ready() ? Stage.READY : stage; }
    public int menuCursor() { return menuCursor; }

    private List<Option> categoryOptions() {
        return options().stream().filter(o -> o.command().kind() == category).toList();
    }

    private String abilityId(Option option) {
        return category == Kind.SKILL ? option.command().skillId() : option.command().itemId();
    }

    private List<Option> abilities() {
        var byId = new LinkedHashMap<String, Option>();
        for (var option : categoryOptions()) {
            byId.putIfAbsent(abilityId(option), option);
        }
        return List.copyOf(byId.values());
    }

    /** Read-only cursor projection. Group commands have no individual target. */
    public String highlightedTargetId() {
        if (stage() != Stage.TARGET) {
            return null;
        }
        var targets = targetOptions();
        return menuCursor < targets.size() ? targets.get(menuCursor).command().targetId() : null;
    }

    private List<Option> targetOptions() {
        var available = categoryOptions();
        if (category == Kind.ATTACK) {
            return available;
        }
        return available.stream().filter(o -> Objects.equals(ability, abilityId(o))).toList();
    }

    private List<Kind> categories() {
        if (battle.escapeAllowed()) {
            return List.of(Kind.ATTACK, Kind.SKILL, Kind.ITEM, Kind.DEFEND, Kind.WAIT, Kind.ESCAPE);
        }
        return List.of(Kind.ATTACK, Kind.SKILL, Kind.ITEM, Kind.DEFEND, Kind.WAIT);
    }

    private static String categoryLabel(Kind kind) {
        return switch (kind) {
            case ATTACK -> "普攻";
            case SKILL -> "武学";
            case ITEM -> "物品";
            case DEFEND -> "防御";
            case WAIT -> "等待";
            case ESCAPE -> "逃跑";
        };
    }

    public List<MenuEntry> menuEntries() {
        if (ready()) {
            return List.of();
        }
        return switch (stage) {
            case CATEGORY -> {
                var available = options();
                yield categories().stream().map(kind -> new MenuEntry(categoryLabel(kind),
                    available.stream().anyMatch(o -> o.command().kind() == kind))).toList();
            }
            case ABILITY -> abilities().stream().map(o -> new MenuEntry(o.skillName()
                + (category == Kind.SKILL ? "  MP " + o.mpCost() : ""), true, category, abilityId(o))).toList();
            case TARGET -> targetOptions().stream().map(o -> new MenuEntry(o.targetName(), true)).toList();
            case READY -> List.of();
        };
    }

    public void menuMove(int delta) {
        var entries = menuEntries();
        if (!entries.isEmpty()) {
            menuCursor = Math.floorMod(menuCursor + delta, entries.size());
        }
    }

    /** Returns false for a disabled category. No command or resource is committed until target confirmation. */
    public boolean menuChoose() {
        if (ready()) {
            return false;
        }
        var entries = menuEntries();
        if (entries.isEmpty() || !entries.get(menuCursor).enabled()) {
            return false;
        }
        switch (stage) {
            case CATEGORY -> {
                category = categories().get(menuCursor);
                if (category == Kind.DEFEND || category == Kind.WAIT || category == Kind.ESCAPE) {
                    commit(categoryOptions().getFirst().command());
                } else {
                    stage = category == Kind.ATTACK ? Stage.TARGET : Stage.ABILITY;
                    menuCursor = 0;
                }
            }
            case ABILITY -> {
                ability = abilityId(abilities().get(menuCursor));
                stage = Stage.TARGET;
                menuCursor = 0;
            }
            case TARGET -> commit(targetOptions().get(menuCursor).command());
            case READY -> { return false; }
        }
        return true;
    }

    /** Back through the current actor's layers before undoing a previously collected command. */
    public void menuBack() {
        if (ready() || stage == Stage.CATEGORY) {
            undo();
            return;
        }
        if (stage == Stage.TARGET && category != Kind.ATTACK) {
            var available = abilities();
            menuCursor = 0;
            for (int i = 0; i < available.size(); i++) {
                if (Objects.equals(ability, abilityId(available.get(i)))) {
                    menuCursor = i;
                    break;
                }
            }
            ability = null;
            stage = Stage.ABILITY;
        } else {
            menuCursor = categories().indexOf(category);
            category = null;
            ability = null;
            stage = Stage.CATEGORY;
        }
    }

    private void resetMenu() {
        category = null;
        ability = null;
        menuCursor = 0;
        stage = Stage.CATEGORY;
    }

    private void commit(Command command) {
        chosen.add(command);
        cursor = 0;
        resetMenu();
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
        commit(options().get(cursor).command());
    }

    public void undo() {
        if (!chosen.isEmpty()) {
            chosen.removeLast();
            cursor = 0;
        }
        resetMenu();
    }

    public List<Command> commands() {
        if (!ready()) {
            throw new IllegalStateException("Incomplete round");
        }
        return chosen();
    }
}
