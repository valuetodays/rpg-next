package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.GridMovement.Direction;
import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Status;
import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.content.SaveFile;
import com.valuetodays.rpgnext.core.event.RuntimeCoordinator;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/** UTF-8 test scripts. The script has no file, state mutation or arbitrary code primitives. */
public final class StoryReplay {
    private static final Map<String, Integer> ARITY = Map.ofEntries(
        Map.entry("retrySave", 0), Map.entry("retryLoad", 0), Map.entry("defeat", 1), Map.entry("escape", 1), Map.entry("escapeAfter", 2),
        Map.entry("battleDelta", 3), Map.entry("forcedBattle", 3), Map.entry("forcedDefeat", 4),
        Map.entry("vitals", 4), Map.entry("knows", 3), Map.entry("poisoned", 2),
        Map.entry("obstacle", 3), Map.entry("obstacleResult", 2),
        Map.entry("faceAt", 3), Map.entry("frontCheck", 3), Map.entry("dispatchHere", 1),
        Map.entry("door", 3), Map.entry("talk", 2), Map.entry("sceneTalk", 5), Map.entry("region", 2), Map.entry("enter", 2),
        Map.entry("expectSay", 3), Map.entry("expectYellow", 2), Map.entry("expectProp", 2),
        Map.entry("drain", 0), Map.entry("choose", 1), Map.entry("choice", 2), Map.entry("battle", 1), Map.entry("battlePhases", 1),
        Map.entry("phaseActor", 7), Map.entry("phaseRoster", 3),
        Map.entry("battleCauses", 1), Map.entry("saveReload", 0),
        Map.entry("state", 2), Map.entry("var", 2), Map.entry("map", 1), Map.entry("mode", 1), Map.entry("flag", 2), Map.entry("actor", 2),
        Map.entry("bag", 2), Map.entry("equip", 2), Map.entry("silver", 1), Map.entry("party", 2),
        Map.entry("checkpoint", 1), Map.entry("scan", 0), Map.entry("routeCheck", 3), Map.entry("pending", 2), Map.entry("task", 2), Map.entry("complete", 1), Map.entry("transaction", 2));

    static List<String> sample() throws Exception {
        return ReplayExample.KITE.lines();
    }

    private static boolean truth(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Expected true or false");
        };
    }

    static void run(String name, List<String> lines, Path root) throws Exception {
        run(name, lines, root, StoryContentBundle.load((Path) null));
    }

    static void run(String name, List<String> lines, Path root, StoryContentBundle bundle) throws Exception {
        var p = new ChapterOnePlaythroughTest.Playthrough(bundle);
        var flags = new HashSet<>(bundle.chapter().catalog().obstacleFlags());
        var events = StoryIndex.from(bundle);
        for (var n : events.nodes().values()) {
            n.writes().forEach(f -> flags.add(f.id()));
            n.needs().forEach(f -> flags.add(f.id()));
        }
        var cues = new ReplayCues();
        BattleAudit audit = null;
        PhaseTrace phaseLog = null;
        Path retrySlot = root.resolve("before-defeat.sav");
        byte[] retryBytes = null;
        int count = 0;
        for (int i = 0; i < lines.size(); i++) {
            var line = lines.get(i).strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                var tokens = line.split("\\s+");
                boolean cue = Set.of("expectSay", "expectYellow", "expectProp").contains(tokens[0]);
                var a = cue ? line.split("\\s+", ARITY.get(tokens[0]) + 1) : tokens;
                if (!cue) {
                    cues.clear();
                }
                if (a.length - 1 != ARITY.getOrDefault(a[0], -1)) {
                    throw new IllegalArgumentException("Unknown operation or argument count");
                }
                count++;
                var game = p.game;
                boolean title = game.mode() == GameSession.Mode.TITLE;
                boolean phaseCheck = a[0].equals("battlePhases") || a[0].equals("battleCauses");
                if (title && !phaseCheck && !Set.of("mode", "retryLoad").contains(a[0])) {
                    throw new IllegalStateException("Expected retryLoad after defeat");
                }
                if (!cue && !phaseCheck && !Set.of("battleDelta", "drain", "phaseActor", "phaseRoster").contains(a[0])) {
                    audit = null;
                    if (!title || !a[0].equals("mode")) {
                        phaseLog = null;
                    }
                }
                switch (a[0]) {
                    case "bag" -> game.content().inventory().item(a[1]);
                    case "equip" -> assertInstanceOf(com.valuetodays.rpgnext.core.item.ItemDefinition.Equipment.class,
                        game.content().inventory().item(a[1]));
                    case "actor" -> assertTrue(game.runtime().map().npcSpawns().containsKey(a[1])
                        || game.runtime().movement().positions().containsKey(a[1]), "Unknown map actor");
                    case "party" -> assertTrue(game.content().battle().heroGrowth().id().equals(a[1])
                        || game.content().battle().companions().stream().anyMatch(c -> c.growth().id().equals(a[1])), "Unknown party identity");
                    case "flag" -> assertTrue(flags.contains(a[1]), "Unknown flag");
                    default -> { }
                }
                switch (a[0]) {
                    case "checkpoint" -> {
                        int id = Integer.parseInt(a[1]);
                        if (count != 1 || id < 2 || id > 10) {
                            throw new IllegalArgumentException("Only first step may select 02–10");
                        }
                        var points = root.resolve("points");
                        ChapterOnePlaythroughTest.recordedRoute(bundle, points, "full", (session, restored) -> {});
                        game.restore(SaveFile.read(points.resolve("point-" + id + ".sav")));
                        p.speed();
                    }
                    case "door" -> p.door(a[1], a[2], a[3]);
                    case "sceneTalk" -> StoryInteraction.sceneTalk(p, a[1], a[2], a[3], a[4], a[5]);
                    case "talk" -> {
                        p.interactActor(a[1]);
                        p.expectEvent(a[2]);
                    }
                    case "region" -> {
                        p.interactRegion(a[1]);
                        p.expectEvent(a[2]);
                    }
                    case "enter" -> {
                        p.enter(a[1]);
                        p.expectEvent(a[2]);
                    }
                    case "expectSay", "expectYellow", "expectProp" -> cues.check(a);
                    case "drain" -> {
                        p.drain(cues::observe);
                        if (audit != null && audit.followup() == null) {
                            audit = audit.afterDrain(game);
                        } else {
                            audit = null;
                        }
                    }
                    case "battlePhases", "battleCauses" -> {
                        assertNotNull(phaseLog, "Expected adjacent battle");
                        var values = a[0].equals("battlePhases") ? phaseLog.phases() : phaseLog.causes();
                        assertEquals(a[1], values.isEmpty() ? "-" : String.join(",", values));
                    }
                    case "phaseActor", "phaseRoster" -> {
                        assertNotNull(phaseLog, "Expected adjacent battle");
                        phaseLog.checkActors(a);
                    }
                    case "battleDelta" -> {
                        assertNotNull(audit, "Expected adjacent battle");
                        audit.check(a[1], a[2], Long.parseLong(a[3]));
                    }
                    case "choose" -> choose(p, a[1]);
                    case "choice" -> {
                        var r = awaitChoice(p);
                        var authored = r.dialogueChoice();
                        assertNotNull(authored, "Expected CHOICE");
                        assertTrue(authored.options().stream().anyMatch(o -> o.id().equals(a[1])), "Unknown option");
                        var view = r.dialogueChoiceView();
                        var visible = view.options().stream().filter(o -> o.id().equals(a[1])).findFirst().orElse(null);
                        String actual = visible == null ? "HIDDEN" : !visible.enabled() ? "DISABLED"
                            : a[1].equals(view.selectedId()) ? "SELECTED" : "ENABLED";
                        assertEquals(a[2], actual);
                    }
                    case "retrySave" -> {
                        assertTrue(game.canSave(), "Expected stable state");
                        var saved = game.snapshot();
                        SaveFile.write(retrySlot, saved);
                        assertEquals(saved, SaveFile.read(retrySlot));
                        retryBytes = Files.readAllBytes(retrySlot);
                    }
                    case "retryLoad" -> {
                        assertEquals(GameSession.Mode.TITLE, game.mode(), "Expected defeat");
                        assertNotNull(retryBytes, "Missing retrySave in this replay");
                        assertArrayEquals(retryBytes, Files.readAllBytes(retrySlot));
                        var saved = SaveFile.read(retrySlot);
                        game.restore(saved);
                        assertEquals(saved, game.snapshot());
                        p.speed();
                        p.observe("");
                        retryBytes = null;
                    }
                    case "defeat" -> {
                        assertEquals(GameSession.Mode.BATTLE, game.mode());
                        assertEquals(a[1], game.runtime().battleRequest().encounterId());
                        p.resolveFight(false);
                        phaseLog = PhaseTrace.capture(p);
                        acknowledgeDefeat(game);
                    }
                    case "forcedDefeat" -> {
                        assertEquals(GameSession.Mode.BATTLE, game.mode());
                        assertEquals(a[1], game.runtime().battleRequest().encounterId());
                        int round = Integer.parseInt(a[3]);
                        var ids = BattleAudit.partyIds(game);
                        BattleAudit.forced(p, a[1], BattleSimulation.Policy.valueOf(a[2]), round,
                            ids, BattleAudit.snapshot(game, ids, true), a[4]);
                        phaseLog = PhaseTrace.capture(p);
                        acknowledgeDefeat(game);
                    }
                    case "battle", "escape", "escapeAfter", "forcedBattle" -> {
                        assertEquals(GameSession.Mode.BATTLE, game.mode());
                        assertEquals(a[1], game.runtime().battleRequest().encounterId());
                        boolean forced = a[0].equals("forcedBattle");
                        boolean delayed = a[0].equals("escapeAfter");
                        audit = BattleAudit.resolve(p, a[1], delayed || a[0].equals("escape"),
                            delayed ? BattleAudit.escapePlan(a[2]) : List.of(),
                            forced ? BattleSimulation.Policy.valueOf(a[2]) : null,
                            forced ? Integer.parseInt(a[3]) : 0);
                        phaseLog = PhaseTrace.capture(p);
                    }
                    case "vitals", "knows", "poisoned" -> checkCharacter(game, a);
                    case "saveReload" -> p.roundTrip(root.resolve("round-trip.sav"));
                    case "map" -> assertEquals(a[1], p.map());
                    case "mode" -> assertEquals(GameSession.Mode.valueOf(a[1]), game.mode());
                    case "state" -> {
                        var condition = com.valuetodays.rpgnext.core.event.StoryStateCondition.parse(a[1]);
                        var known = new HashSet<String>();
                        known.add(game.content().battle().heroGrowth().id());
                        game.content().battle().companions().forEach(c -> known.add(c.growth().id()));
                        var res = game.conditionResources();
                        condition.validateReferences(known, res.storyFacts().tasks(), game.content().battle().skills().keySet());
                        assertEquals(com.valuetodays.rpgnext.core.event.ConditionExpression.Truth.valueOf(a[2]),
                            condition.evaluate(res.storyFacts(), game.runtime().progress().flags()));
                    }
                    case "var" -> {
                        bundle.chapter().catalog().variables().require(a[1]);
                        assertEquals(Integer.valueOf(a[2]), game.runtime().progress().variables().get(a[1]));
                    }
                    case "silver" -> assertEquals(Long.parseLong(a[1]), game.silver());
                    case "bag" -> assertEquals(Integer.valueOf(a[2]), game.bag().counts().getOrDefault(a[1], 0));
                    case "equip" -> assertEquals(truth(a[2]), StoryDiagnosis.resources(game).heroEquipment().contains(a[1]));
                    case "party" -> assertEquals(truth(a[2]), game.isActiveIdentity(a[1]));
                    case "flag" -> assertEquals(truth(a[2]), game.runtime().progress().flag(a[1]));
                    case "actor" -> assertEquals(truth(a[2]), game.runtime().movement().positions().containsKey(a[1]));
                    case "pending" -> {
                        var task = game.conditionResources().storyFacts().tasks().get(a[1]);
                        assertNotNull(task, a[1]);
                        var actual = task.pending(game.runtime().progress().flags()).stream()
                            .map(step -> step.doneFlag()).toList();
                        assertEquals(a[2].equals("-") ? List.of() : List.of(a[2].split(",", -1)), actual);
                    }
                    case "task" -> assertTrue(game.storyTasks().stream()
                        .anyMatch(t -> t.id().equals(a[1]) && t.state().name().equals(a[2])));
                    case "complete" -> assertTrue(game.runtime().history().stream().anyMatch(t ->
                        t.eventId().equals(a[1]) && t.state() == com.valuetodays.rpgnext.core.event.EventScheduler.State.COMPLETED));
                    case "obstacle" -> {
                        var group = bundle.chapter().catalog().map(a[1]).dynamicObstacles().group(a[2]);
                        assertEquals(a[3], group.blocked(game.runtime().progress()::flag) ? "BLOCKED" : "OPEN");
                    }
                    case "obstacleResult" -> {
                        var trace = StoryDiagnosis.latestAction(game, a[1], "SET_OBSTACLE");
                        assertNotNull(trace, "No obstacle action result on current map load");
                        assertEquals(a[2], trace.outcome().name());
                    }
                    case "transaction" -> {
                        var node = events.nodes().get(p.map() + "/" + a[1]);
                        assertNotNull(node, "Unknown event on current map");
                        assertTrue(node.steps().stream().anyMatch(step ->
                            step.action() instanceof com.valuetodays.rpgnext.core.event.EventDefinition.ResourceTransaction),
                            "Expected transaction event");
                        var expected = com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.valueOf(a[2]);
                        assertNotEquals(com.valuetodays.rpgnext.core.event.EventScheduler.Outcome.RUNNING, expected,
                            "Expected terminal transaction outcome");
                        var trace = StoryDiagnosis.latestTransaction(game, a[1]);
                        assertNotNull(trace, "No terminal transaction trace on current map load");
                        assertEquals(expected, trace.outcome());
                    }
                    case "faceAt" -> p.faceAt(new TilePosition(Integer.parseInt(a[1]), Integer.parseInt(a[2])),
                        Direction.valueOf(a[3]));
                    case "frontCheck" -> {
                        var front = StoryInteraction.inspect(p);
                        System.out.println("FRONT_CHECK " + p.map() + " " + front);
                        assertEquals(a[1], front.branch(), front::toString);
                        assertEquals(a[2], front.candidates(), front::toString);
                        assertEquals(a[3], front.eligible(), front::toString);
                    }
                    case "dispatchHere" -> {
                        var result = StoryInteraction.dispatch(p);
                        System.out.println("DISPATCH_HERE " + p.map() + " " + result);
                        assertEquals(a[1], result);
                    }
                    case "routeCheck" -> {
                        var result = StoryRouteCheck.inspect(game, a[1]);
                        System.out.println("ROUTE_CHECK " + p.map() + "/" + a[1] + " " + result);
                        assertEquals(a[2], result.code(), result::toString);
                        assertEquals(a[3], result.key(), result::toString);
                    }
                    case "scan" -> {
                        assertTrue(game.canSave(), "Expected stable state");
                        StoryDiagnosis.scan(game).forEach((k, v) -> System.out.println("SNAPSHOT " + k + " " + v));
                    }
                    default -> throw new IllegalArgumentException("Unsupported operation");
                }
            } catch (AssertionError | Exception e) {
                String location = p.game.runtime() == null ? p.game.mode().name() : p.map();
                throw new AssertionError(name + ":" + (i + 1) + " [" + location + "] " + line + " — " + e.getMessage(), e);
            }
        }
        if (count == 0) {
            throw new IllegalArgumentException("Empty scenario " + name);
        }
        assertNotEquals(GameSession.Mode.TITLE, p.game.mode(), "Expected retryLoad after defeat");
        assertTrue(p.game.canSave(), "Unfinished scene in " + name);
        System.out.println("F13_REPLAY " + name + " steps=" + count + " map=" + p.map());
    }

    private static void acknowledgeDefeat(GameSession game) {
        assertEquals(BattleEngine.Result.DEFEAT, game.battle().result());
        assertFalse(game.canSave());
        assertNull(game.reward());
        assertTrue(game.pendingDrops().isEmpty());
        game.acknowledgeBattle();
        assertEquals(GameSession.Mode.TITLE, game.mode());
        assertNull(game.runtime());
        assertNull(game.battle());
        assertTrue(game.characters().isEmpty());
        assertTrue(game.bag().counts().isEmpty());
        assertEquals(0L, game.silver());
    }

    static String statusTrace(BattleEngine.View actor) {
        var statuses = actor.statuses().stream().map(status -> {
            var expiry = actor.statusExpiry().get(status);
            return expiry == null ? status.name() : status.name() + "@" + expiry;
        }).sorted().toList();
        return statuses.isEmpty() ? "-" : String.join(",", statuses);
    }

    static String modifierTrace(BattleEngine.View actor) {
        var modifiers = actor.modifiers().values().stream()
            .map(m -> m.skillId() + "@" + m.expiresAfterRound()).sorted().toList();
        return modifiers.isEmpty() ? "-" : String.join(",", modifiers);
    }

    private record PhaseTrace(List<String> phases, List<String> causes,
                              Map<String, ChapterOnePlaythroughTest.Playthrough.PhaseActors> actors) {
        static PhaseTrace capture(ChapterOnePlaythroughTest.Playthrough p) {
            return new PhaseTrace(List.copyOf(p.phaseTrace), List.copyOf(p.phaseCauses), Map.copyOf(p.phaseActors));
        }

        void checkActors(String[] a) {
            var snapshot = actors.get(a[1]);
            assertNotNull(snapshot, "Unconfirmed phase " + a[1]);
            var views = switch (a[2]) {
                case "BEFORE" -> snapshot.before();
                case "AFTER" -> snapshot.after();
                default -> throw new IllegalArgumentException("Expected BEFORE or AFTER");
            };
            var ids = views.stream().map(v -> v.definition().id()).sorted().toList();
            if (a[0].equals("phaseRoster")) {
                assertEquals(a[3], String.join(",", ids), "Phase roster");
                return;
            }
            var actor = views.stream().filter(v -> v.definition().id().equals(a[3])).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown phase actor " + a[3] + " in " + ids));
            assertEquals(Integer.parseInt(a[4]), actor.hp(), "Phase HP");
            assertEquals(Integer.parseInt(a[5]), actor.mp(), "Phase MP");
            assertEquals(a[6], statusTrace(actor), "Phase statuses");
            assertEquals(a[7], modifierTrace(actor), "Phase modifiers");
        }
    }

    /** Read the engine before acknowledgement clears it. Never infer drops from net bag change. */
    private record BattleAudit(List<String> ids, Map<String, Long> before, Map<String, Long> terminal,
                               Map<String, Long> settled, Map<String, Long> followup) {
        private static Map<String, Long> snapshot(GameSession game, List<String> ids, boolean inBattle) {
            var values = new TreeMap<String, Long>();
            values.put("silver", game.silver());
            var bag = inBattle ? game.battle().bag() : game.bag();
            for (var item : game.content().inventory().items().keySet()) {
                values.put("bag/" + item, (long) bag.count(item));
            }
            for (var id : ids) {
                var member = game.characterByIdentity(id).orElseThrow();
                var view = inBattle ? game.battle().combatant(id) : null;
                values.put("hp/" + id, (long) (inBattle ? view.hp() : member.hp()));
                values.put("mp/" + id, (long) (inBattle ? view.mp() : member.mp()));
                values.put("xp/" + id, member.experience());
                values.put("level/" + id, (long) member.level());
            }
            return Collections.unmodifiableSortedMap(values);
        }

        private static void escape(GameSession game) {
            var commands = new ArrayList<BattleEngine.Command>();
            for (var id : game.battle().awaitingCommands()) {
                if (commands.isEmpty()) {
                    commands.add(BattleEngine.Command.escape(id));
                } else {
                    commands.add(BattleEngine.Command.defend(id));
                }
            }
            assertFalse(commands.isEmpty(), "No player available to escape");
            assertEquals(BattleEngine.Result.ESCAPED, game.resolveRound(commands).result(), "Escape did not succeed");
            assertNull(game.reward());
            assertTrue(game.pendingDrops().isEmpty());
        }

        private static void advance(ChapterOnePlaythroughTest.Playthrough p, BattleSimulation.Policy policy) {
            var game = p.game;
            var battle = game.battle();
            game.resolveRound(BattleSimulation.commands(battle, policy));
            var transition = battle.pendingTransition();
            if (transition != null) {
                assertFalse(game.canSave());
                assertNull(game.reward());
                assertTrue(game.pendingDrops().isEmpty());
                p.confirmAndRecordPhase(transition);
            }
        }

        private static List<BattleSimulation.Policy> escapePlan(String sequence) {
            var names = sequence.split(",", -1);
            if (names.length >= BattleSimulation.MAX_ROUNDS) {
                throw new IllegalArgumentException("Reserve one round for escape");
            }
            var plan = new ArrayList<BattleSimulation.Policy>();
            for (var name : names) {
                if (name.isBlank()) {
                    throw new IllegalArgumentException("Empty strategy at round " + (plan.size() + 1));
                }
                var policy = BattleSimulation.Policy.valueOf(name);
                if (policy == BattleSimulation.Policy.ESCAPE_PROBE_V1) {
                    throw new IllegalArgumentException("Escape belongs to the final round");
                }
                plan.add(policy);
            }
            return List.copyOf(plan);
        }

        private static List<String> partyIds(GameSession game) {
            return game.battle().combatants().stream()
                .filter(v -> v.definition().side() == com.valuetodays.rpgnext.core.battle.CombatantDefinition.Side.PARTY)
                .map(v -> v.definition().id()).toList();
        }

        private static void forced(ChapterOnePlaythroughTest.Playthrough p, String encounterId,
                                   BattleSimulation.Policy policy, int limit, List<String> ids,
                                   Map<String, Long> before, String defeatPhases) {
            var game = p.game;
            var battle = game.battle();
            assertFalse(battle.escapeAllowed(), "Expected a non-escapable encounter");
            assertEquals(0, battle.round(), "Expected round zero");
            if (limit < 1 || limit > BattleSimulation.MAX_ROUNDS) {
                throw new IllegalArgumentException("Invalid forced battle round limit " + limit);
            }
            p.resetPhaseTrace();
            while (battle.result() == BattleEngine.Result.ONGOING && battle.round() < limit) {
                advance(p, policy);
            }
            String end = battle.result() == BattleEngine.Result.ONGOING ? "TIMEOUT" : battle.result().name();
            String trace = encounterId + " policy=" + policy + " end=" + end + " rounds=" + battle.round()
                + " phases=" + p.phaseTrace;
            var expected = defeatPhases == null ? BattleEngine.Result.VICTORY : BattleEngine.Result.DEFEAT;
            try {
                if (battle.result() != expected) {
                    throw new AssertionError("expected=" + expected);
                }
                if (expected == BattleEngine.Result.DEFEAT) {
                    assertEquals(limit, battle.round(), "Defeat round");
                    assertEquals(defeatPhases, p.phaseTrace.isEmpty() ? "-" : String.join(",", p.phaseTrace),
                        "Defeat phases");
                }
            } catch (AssertionError failure) {
                throw new AssertionError(trace + " " + failure.getMessage() + " causes=" + p.phaseCauses
                    + " before=" + before + " terminal=" + snapshot(game, ids, true), failure);
            }
            System.out.println("FORCED_BATTLE " + trace);
        }

        static BattleAudit resolve(ChapterOnePlaythroughTest.Playthrough p, String encounterId, boolean escaping,
                                   List<BattleSimulation.Policy> plan,
                                   BattleSimulation.Policy policy, int limit) {
            var game = p.game;
            var ids = partyIds(game);
            var before = snapshot(game, ids, true);
            if (escaping) {
                assertTrue(game.battle().escapeAllowed(), "Escape disabled");
                p.resetPhaseTrace();
                for (var turn : plan) {
                    advance(p, turn);
                    assertEquals(BattleEngine.Result.ONGOING, game.battle().result(),
                        "Battle ended before escape at round " + game.battle().round());
                }
                escape(game);
                if (!plan.isEmpty()) {
                    System.out.println("ESCAPE_AFTER " + encounterId + " round=" + game.battle().round()
                        + " phases=" + p.phaseTrace + " plan=" + plan);
                }
            } else if (policy != null) {
                forced(p, encounterId, policy, limit, ids, before, null);
            } else {
                p.resolveFight(true);
            }
            var terminal = snapshot(game, ids, true);
            var encounter = game.content().battle().encounter(encounterId);
            boolean pays = !escaping && !game.battleRewardClaimed();
            if (!pays) {
                assertTrue(game.pendingDrops().isEmpty());
            }
            var expectedBag = game.battle().bag();
            for (var drop : game.pendingDrops().entrySet()) {
                expectedBag = expectedBag.add(drop.getKey(), drop.getValue());
            }
            var expected = new HashMap<String, com.valuetodays.rpgnext.core.character.CharacterState>();
            for (var id : ids) {
                var member = game.characterByIdentity(id).orElseThrow();
                var survived = member.afterBattle(game.battle().combatant(id));
                expected.put(id, pays ? survived.gainExperience(encounter.experience()) : survived);
            }
            game.acknowledgeBattle();
            if (escaping) {
                assertEquals(GameSession.Mode.EXPLORING, game.mode());
                assertNull(game.battle());
            }
            assertEquals(expectedBag, game.bag(), "Settlement bag");
            long previousSilver = terminal.get("silver");
            long expectedSilver = !pays ? previousSilver
                : Math.min(GameSession.SILVER_LIMIT, previousSilver + encounter.silver());
            assertEquals(expectedSilver, game.silver(), "Settlement silver");
            expected.forEach((id, member) -> assertEquals(member, game.characterByIdentity(id).orElseThrow(), id));
            var settled = snapshot(game, ids, false);
            p.observe("");
            return new BattleAudit(ids, before, terminal, settled, null);
        }

        BattleAudit afterDrain(GameSession game) {
            return new BattleAudit(ids, before, terminal, settled, snapshot(game, ids, false));
        }

        void check(String phase, String key, long expected) {
            assertTrue(before.containsKey(key), "Unknown resource or nonparticipant: " + key);
            long actual = switch (phase) {
                case "FIGHT" -> terminal.get(key) - before.get(key);
                case "REWARD" -> settled.get(key) - terminal.get(key);
                case "STORY" -> {
                    assertNotNull(followup, "STORY requires drain");
                    yield followup.get(key) - settled.get(key);
                }
                default -> throw new IllegalArgumentException("Unknown battle phase: " + phase);
            };
            assertEquals(expected, actual, phase + " " + key);
        }
    }

    private static void checkCharacter(GameSession game, String[] args) {
        assertEquals(GameSession.Mode.EXPLORING, game.mode(), "Expected settled character state");
        var member = game.characterByIdentity(args[1]).orElseThrow(
            () -> new IllegalArgumentException("No acquired character: " + args[1]));
        switch (args[0]) {
            case "vitals" -> {
                assertEquals(Integer.parseInt(args[2]), member.level(), "Level");
                assertEquals(Integer.parseInt(args[3]), member.hp(), "HP");
                assertEquals(Integer.parseInt(args[4]), member.mp(), "MP");
            }
            case "knows" -> {
                assertTrue(game.content().battle().skills().containsKey(args[2]), "Unknown skill: " + args[2]);
                assertEquals(truth(args[3]), member.hasSkill(args[2]), "Known skill");
            }
            case "poisoned" -> assertEquals(truth(args[2]), member.statuses().contains(Status.POISON), "Poison");
            default -> throw new IllegalArgumentException("Unknown character assertion");
        }
    }

    private static RuntimeCoordinator awaitChoice(ChapterOnePlaythroughTest.Playthrough p) {
        for (int step = 0; step < 16384; step++) {
            var r = p.game.runtime();
            assertNotNull(r.activeEvent(), "No active choice");
            if (r.choicePrompt() != null || r.dialogueChoice() != null) {
                return r;
            }
            assertEquals(GameSession.Mode.EXPLORING, p.game.mode());
            p.update(.01, new RuntimeCoordinator.Input(null, null, false, r.dialogue() != null || r.prop() != null, List.of()));
        }
        return fail("Choice did not appear");
    }

    private static void choose(ChapterOnePlaythroughTest.Playthrough p, String option) {
        var r = awaitChoice(p);
        boolean cancel = option.equals("cancel");
        if (!cancel && r.dialogueChoice() != null) {
            var ids = r.dialogueChoiceView().enabledIds();
            assertTrue(ids.contains(option), "Unknown or unavailable option: " + option);
            for (int i = 0; i < ids.size() && !option.equals(r.dialogueChoiceView().selectedId()); i++) {
                p.update(0, new RuntimeCoordinator.Input(Direction.DOWN, null, false, false, List.of()));
            }
            assertEquals(option, r.dialogueChoiceView().selectedId());
        } else if (!cancel) {
            assertEquals("confirm", option);
        }
        p.update(0, new RuntimeCoordinator.Input(null, null, false, !cancel, List.of(), cancel));
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 2) {
            throw new IllegalArgumentException("Expected --example <ID> or [UTF-8 scenario [content-pack directory]]");
        }
        long start = System.nanoTime();
        System.out.println("START " + Instant.now());
        Path root = Files.createTempDirectory("story-replay-");
        try {
            if (args.length == 0) {
                run("kite.story", sample(), root);
            } else if (args[0].equals("--example")) {
                if (args.length != 2) {
                    throw new IllegalArgumentException("Expected --example <bundled example ID>");
                }
                var example = ReplayExample.named(args[1]);
                run(example.filename(), example.lines(), root);
            } else {
                var file = Path.of(args[0]);
                var source = args.length == 2 ? Path.of(args[1]).toRealPath() : null;
                run(file.getFileName().toString(), Files.readAllLines(file), root, StoryContentBundle.load(source));
            }
        } finally {
            StoryDiff.clean(root);
            System.out.println("END " + Instant.now() + " elapsed=" + (System.nanoTime() - start) / 1_000_000 + "ms");
        }
    }
}
