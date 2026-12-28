package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import com.valuetodays.rpgnext.core.content.SceneEnvironment;
import com.valuetodays.rpgnext.core.GridMovement.Direction;
import java.util.List;
import com.valuetodays.rpgnext.core.character.Attributes;
import java.util.Map;
import java.util.Objects;

/** Static map-local event configuration; no execution state or rendering dependency. */
public record EventDefinition(String id, List<Trigger> triggers, List<Condition> conditions,
                              List<Action> actions, Eligibility eligibility, Repeat repeat,
                              int priority, LockScope lockScope, TaskHint taskHint) {
    /** Optional author-selected exploration cue; never affects event dispatch. */
    public enum TaskHint { NONE, MAIN, SIDE, DISCOVERY }

    public EventDefinition(String id, List<Trigger> triggers, List<Condition> conditions,
                           List<Action> actions, Eligibility eligibility, Repeat repeat,
                           int priority, LockScope lockScope) {
        this(id, triggers, conditions, actions, eligibility, repeat, priority, lockScope, TaskHint.NONE);
    }

    public enum Eligibility {
        PLAYER, NPC, ALL;

        public boolean allows(boolean player) {
            return this == ALL || (player ? this == PLAYER : this == NPC);
        }
    }

    public enum Repeat { REPEATABLE, ONCE_PER_MAP_LOAD, ONCE }
    public enum LockScope { NONE, PARTICIPANTS, ALL }
    public enum Transition { ENTER, LEAVE }

    public sealed interface Trigger permits PositionTrigger, RegionInteraction, ActorInteraction, SceneContinuation {}
    /** Only an explicitly linked scene transfer may emit this trigger. */
    public record SceneContinuation(String eventId) implements Trigger {
        public SceneContinuation {
            requireId(eventId);
        }
    }
    public record PositionTrigger(Transition transition, String regionId) implements Trigger {
        public PositionTrigger {
            Objects.requireNonNull(transition);
            requireId(regionId);
        }
    }
    public record RegionInteraction(String regionId) implements Trigger {
        public RegionInteraction {
            requireId(regionId);
        }
    }
    public record ActorInteraction(String actorId) implements Trigger {
        public ActorInteraction {
            requireId(actorId);
        }
    }

    public sealed interface Condition permits StoryStateCondition, VariableCondition, When, FlagCondition, ActorInRegion, MoneyCondition, ItemCondition, HeroEquipmentCondition, PartyMemberCondition {}
    public record VariableCondition(String id, StoryVariables.Comparison comparison, int threshold) implements Condition {
        public VariableCondition {
            StoryVariables.requireId(id);
            Objects.requireNonNull(comparison);
        }
    }

    public record When(String key, String source, ConditionExpression expression) implements Condition {
        public When {
            Objects.requireNonNull(key);
            Objects.requireNonNull(source);
            Objects.requireNonNull(expression);
            if (expression.atoms().anyMatch(a -> a.condition() instanceof When)) {
                throw new IllegalArgumentException("Nested when wrapper");
            }
        }
    }

    /** Eager reference checks include unreachable arms and identify the defective source atom. */
    public void validateConditions(java.util.function.Consumer<Condition> check) {
        conditions.forEach(c -> validateCondition(c, check));
    }

    /** Choice predicates are branch reads, never event-admission requirements. */
    public void validateOptionConditions(java.util.function.Consumer<Condition> check) {
        for (var action : actions) {
            if (action instanceof DialogueChoice choice) {
                for (var option : choice.options()) {
                    if (option.when() != null) {
                        validateCondition(option.when(), check);
                    }
                }
            }
        }
    }

    private static void validateCondition(Condition c, java.util.function.Consumer<Condition> check) {
        if (c instanceof When w) {
            w.expression().atoms().forEach(a -> {
                try {
                    check.accept(a.condition());
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException(w.key() + " column " + a.column()
                        + ": " + ex.getMessage(), ex);
                }
            });
        } else {
            check.accept(c);
        }
    }

    public record FlagCondition(String flagId, boolean expected) implements Condition {
        public FlagCondition {
            requireId(flagId);
        }
    }
    /** Checks the triggering actor's committed position when execution begins. */
    public record ActorInRegion(String regionId) implements Condition {
        public ActorInRegion {
            requireId(regionId);
        }
    }

    /** A read-only comparison against the player's ordinary wallet. */
    public record MoneyCondition(long amount, boolean atLeast) implements Condition {
        public MoneyCondition {
            if (amount < 0) {
                throw new IllegalArgumentException("Money threshold must be nonnegative");
            }
        }
    }

    /** A read-only comparison against the ordinary bag, excluding equipped and story items. */
    public record ItemCondition(String itemId, int quantity, boolean atLeast) implements Condition {
        public ItemCondition {
            requireId(itemId);
            if (quantity < 1 || quantity > 99) {
                throw new IllegalArgumentException("Item threshold must be 1..99");
            }
        }
    }

    /** Checks current party membership, not leadership, life status or acquired character history. */
    /** Permanent protagonist only, independent of the map leader and shared inventory. */
    public record HeroEquipmentCondition(String itemId) implements Condition {
        public HeroEquipmentCondition {
            requireId(itemId);
        }
    }
    public record PartyMemberCondition(String characterId, boolean expected) implements Condition {
        public PartyMemberCondition {
            if (characterId == null || !characterId.matches("char_[a-z]+")) {
                throw new IllegalArgumentException("Party condition requires a permanent character ID: " + characterId);
            }
        }
    }

    public sealed interface Action permits ChangeVariable, ShowMessage, Say, SetFlag, SetObstacle, Wait, WaitForConfirm, TransferMap, StartBattle, OpenShop, GrantLoot, RestParty, ResourceChange, MapLeaderChange,
        FaceActor, MoveActor, WalkTo, CrossNpc, ConfirmChoice, DialogueChoice, CommitFlags, SpawnActor, EnterCompanion, DespawnActor, PoseActor, ShowProp, PlayAnimation, FocusCamera, FocusTile, PlaySound, PlayEffect, ScreenCue, Parallel, EnvironmentCue {}
    public record ChangeVariable(StoryVariables.Change change) implements Action {
        public ChangeVariable {
            Objects.requireNonNull(change);
        }
    }

    public record ShowMessage(String message) implements Action {
        public ShowMessage {
            Objects.requireNonNull(message);
        }
    }
    /** A player-visible line with optional presentation identity and expression. */
    public record Say(String speaker, String text, String portraitActor, String expression,
                      List<String> gaze) implements Action {
        public Say(String speaker, String text, String portraitActor, String expression) {
            this(speaker, text, portraitActor, expression, List.of());
        }

        public Say(String speaker, String text) {
            this(speaker, text, null, null);
        }

        public Say {
            gaze = List.copyOf(gaze);
            if (gaze.size() == 1 || gaze.stream().distinct().count() != gaze.size()) {
                throw new IllegalArgumentException("Dialogue gaze requires distinct speaker and listener IDs");
            }
            requireId(speaker);
            requireId(text);
            if (portraitActor != null && !portraitActor.matches("[A-Za-z0-9_-]{1,80}")) {
                throw new IllegalArgumentException("Invalid dialogue portrait actor: " + portraitActor);
            }
            if (expression != null && (portraitActor == null || !expression.matches("[A-Za-z0-9_-]{1,80}"))) {
                throw new IllegalArgumentException("Dialogue expression requires a valid portrait actor and ID");
            }
        }
    }

    public record SetFlag(String flagId, boolean value) implements Action {
        public SetFlag {
            requireId(flagId);
        }
    }
    /** Explicit map-local obstacle state; never a toggle or arbitrary flag write. */
    public record SetObstacle(String obstacleId, boolean blocked) implements Action {
        public SetObstacle {
            requireId(obstacleId);
        }
    }

    /** Compare every guard, then publish the entire final flag change together. */
    public record CommitFlags(Map<String, Boolean> expected, Map<String, Boolean> updates) implements Action {
        public CommitFlags {
            expected = Map.copyOf(expected);
            updates = Map.copyOf(updates);
            expected.keySet().forEach(EventDefinition::requireId);
            updates.keySet().forEach(EventDefinition::requireId);
            if (updates.isEmpty() || !expected.keySet().containsAll(updates.keySet())
                || !java.util.Collections.disjoint(expected.entrySet(), updates.entrySet())) {
                throw new IllegalArgumentException("Commit requires a distinct guarded transition for every update");
            }
        }
    }

    public static java.util.Set<String> writtenFlags(Action action) {
        return switch (action) {
            case SetFlag flag -> java.util.Set.of(flag.flagId());
            case DialogueChoice choice -> choice.options().stream().flatMap(option -> option.actions().stream())
                .flatMap(child -> writtenFlags(child).stream()).collect(java.util.stream.Collectors.toUnmodifiableSet());
            case CommitFlags commit -> commit.updates().keySet();
            case CrossNpc cross -> cross.transition() == null ? java.util.Set.of() : cross.transition().updates().keySet();
            case ResourceChange resource -> resource.transition() == null ? java.util.Set.of() : resource.transition().updates().keySet();
            default -> java.util.Set.of();
        };
    }

    public record Wait(double seconds) implements Action {
        public Wait {
            if (!Double.isFinite(seconds) || seconds < 0) {
                throw new IllegalArgumentException("Invalid WAIT duration");
            }
        }
    }
    public record WaitForConfirm() implements Action {}

    public record FaceActor(String actorId, Direction direction) implements Action {
        public FaceActor {
            requireId(actorId);
            Objects.requireNonNull(direction);
        }
    }

    /** Introduce an absent authored NPC at a walkable scene tile. */
    public enum Pose { STANDING, WOUNDED, COLLAPSED, RESTING, TREATING, OFFERING }
    public enum PropStyle { PAPER, TOKEN, PARCEL, KITE }

    /** Presentation-only, scoped to this event; no change to occupancy or party health. */
    public record PlayAnimation(String actorId, SceneAnimation clip) implements Action {
        public PlayAnimation {
            requireId(actorId);
            Objects.requireNonNull(clip);
        }
    }

    /** Non-blocking presentation request; never waits for audio hardware. */
    public record PlaySound(String soundId) implements Action {
        public PlaySound {
            if (soundId == null || !soundId.matches("[A-Za-z0-9_-]{1,80}")) {
                throw new IllegalArgumentException("Invalid scene sound ID");
            }
        }
    }

    /** Timed presentation only. Script duration is independent of the external image sequence. */
    public record PlayEffect(String effectId, String actorId, TilePosition tile, boolean screen,
                             double seconds) implements Action {
        public PlayEffect {
            if (effectId == null || !effectId.matches("[A-Za-z0-9_-]{1,80}")
                || (actorId == null ? 0 : 1) + (tile == null ? 0 : 1) + (screen ? 1 : 0) != 1
                || actorId != null && !actorId.matches("[A-Za-z0-9_-]{1,80}")
                || !Double.isFinite(seconds) || seconds < .02 || seconds > 120) {
                throw new IllegalArgumentException("Invalid scene effect request");
            }
        }
    }

    /** Overrides presentation until event exit; null fields leave previous overrides alone. */
    public record EnvironmentCue(SceneEnvironment.Weather weather, SceneEnvironment.Light light,
                                 String music, String ambience, boolean reset) implements Action {
        public EnvironmentCue {
            boolean empty = weather == null && light == null && music == null && ambience == null;
            if (reset != empty) {
                throw new IllegalArgumentException("SET_ENVIRONMENT requires fields or reset alone");
            }
            if (music != null) {
                SceneEnvironment.audioId(music);
            }
            if (ambience != null) {
                SceneEnvironment.audioId(ambience);
            }
        }

        public EnvironmentCue merge(EnvironmentCue previous) {
            if (reset || previous == null) {
                return reset ? null : this;
            }
            return new EnvironmentCue(weather == null ? previous.weather() : weather,
                light == null ? previous.light() : light, music == null ? previous.music() : music,
                ambience == null ? previous.ambience() : ambience, false);
        }
    }

    /** One delayed action in a parallel group. Offsets are relative to group entry. */
    public record ParallelStep(double delay, Action action) {
        public ParallelStep {
            if (!Double.isFinite(delay) || delay < 0 || delay > 120) {
                throw new IllegalArgumentException("Invalid parallel delay");
            }
            Objects.requireNonNull(action);
            if (!(action instanceof Wait || action instanceof MoveActor || action instanceof FaceActor
                || action instanceof PoseActor || action instanceof PlayAnimation || action instanceof PlayEffect
                || action instanceof PlaySound || action instanceof ScreenCue
                || action instanceof FocusCamera || action instanceof FocusTile || action instanceof EnvironmentCue)) {
                throw new IllegalArgumentException("Unsupported parallel action: " + action);
            }
            if (action instanceof Wait wait && wait.seconds() > 120) {
                throw new IllegalArgumentException("Parallel WAIT exceeds 120 seconds");
            }
        }
    }

    /** One writer per actor, camera, effect and screen cue channel for the entire group. */
    public record Parallel(List<ParallelStep> steps, boolean skippable) implements Action {
        public Parallel {
            steps = List.copyOf(steps);
            if (steps.size() < 2 || steps.size() > 32) {
                throw new IllegalArgumentException("Parallel group requires 2..32 actions");
            }
            var channels = new java.util.HashSet<String>();
            for (var step : steps) {
                var action = step.action();
                String channel = switch (action) {
                    case MoveActor move -> "actor:" + move.actorId();
                    case FaceActor face -> "actor:" + face.actorId();
                    case PoseActor pose -> "actor:" + pose.actorId();
                    case PlayAnimation play -> "actor:" + play.actorId();
                    case FocusCamera ignored -> "camera";
                    case FocusTile ignored -> "camera";
                    case PlayEffect ignored -> "effect";
                    case ScreenCue ignored -> "screen";
                    case EnvironmentCue ignored -> "environment";
                    default -> null;
                };
                if (channel != null && !channels.add(channel)) {
                    throw new IllegalArgumentException("Conflicting parallel channel: " + channel);
                }
                if (skippable && !(action instanceof Wait || action instanceof PlayAnimation
                    || action instanceof PlayEffect || action instanceof PlaySound || action instanceof ScreenCue || action instanceof EnvironmentCue)) {
                    throw new IllegalArgumentException("Skippable group must be presentation-only");
                }
            }
        }
    }

    /** Expanded list for static reference validation; group actions cannot contain another group. */
    public static List<Action> expandedActions(List<Action> actions) {
        return actions.stream().flatMap(action -> action instanceof Parallel group
            ? group.steps().stream().map(ParallelStep::action) : java.util.stream.Stream.of(action)).toList();
    }

    public enum ScreenCueKind { FADE_TO_BLACK, FADE_FROM_BLACK, FLASH, SHAKE }

    /** Duration and strength use logical seconds and either opacity or world units. */
    public record ScreenCue(ScreenCueKind kind, double seconds, double strength) implements Action {
        public ScreenCue {
            Objects.requireNonNull(kind);
            double maxSeconds = kind == ScreenCueKind.FLASH ? 1 : 10;
            double maxStrength = kind == ScreenCueKind.SHAKE ? 16 : 1;
            if (!Double.isFinite(seconds) || seconds < .1 || seconds > maxSeconds
                || !Double.isFinite(strength) || strength < 0 || strength > maxStrength) {
                throw new IllegalArgumentException("Invalid screen cue duration or strength");
            }
        }
    }

    /** Follow an existing actor until another focus action or event completion. */
    public record FocusCamera(String actorId) implements Action {
        public FocusCamera {
            requireId(actorId);
        }
    }

    /** Focus a static map tile, including non-walkable scenery. */
    public record FocusTile(TilePosition tile) implements Action {
        public FocusTile {
            Objects.requireNonNull(tile);
        }
    }

    public record PoseActor(String actorId, Pose pose) implements Action {
        public PoseActor {
            requireId(actorId);
            Objects.requireNonNull(pose);
        }
    }

    /** Read-only prop panel; confirmation advances the event without granting an item. */
    public record ShowProp(PropStyle style, String title, String text, String imageId) implements Action {
        public ShowProp(PropStyle style, String title, String text) {
            this(style, title, text, null);
        }

        public ShowProp {
            Objects.requireNonNull(style);
            requireId(title);
            requireId(text);
            if (imageId != null && !imageId.matches("[A-Za-z0-9_-]+")) {
                throw new IllegalArgumentException("Invalid prop image ID");
            }
            if (title.length() > 48 || text.length() > 180) {
                throw new IllegalArgumentException("Prop panel text exceeds layout budget");
            }
        }
    }

    public record SpawnActor(String actorId, TilePosition tile, Direction direction) implements Action {
        public SpawnActor {
            requireId(actorId);
            Objects.requireNonNull(tile);
            Objects.requireNonNull(direction);
            if (EventMap.PLAYER_ID.equals(actorId)) {
                throw new IllegalArgumentException("Cannot spawn player in scene");
            }
        }
    }

    /** Stage a real non-leader party member beside the leader and walk to an authored goal. */
    public record EnterCompanion(String actorId, List<TilePosition> targets, Direction direction, double speed) implements Action {
        public EnterCompanion {
            var walk = new WalkTo(actorId, targets, speed);
            targets = walk.targets();
            Objects.requireNonNull(direction);
            if (EventMap.PLAYER_ID.equals(actorId)) {
                throw new IllegalArgumentException("Cannot enter as the control actor");
            }
        }
    }

    /** Remove a temporary NPC introduced by this execution, once idle. */
    public record DespawnActor(String actorId) implements Action {
        public DespawnActor {
            requireId(actorId);
            if (EventMap.PLAYER_ID.equals(actorId)) {
                throw new IllegalArgumentException("Cannot despawn player in scene");
            }
        }
    }

    /** Find a short route to a free destination in a settled scene. */
    public record WalkTo(String actorId, List<TilePosition> targets, double speed) implements Action {
        public WalkTo {
            requireId(actorId);
            targets = List.copyOf(targets);
            if (targets.isEmpty() || targets.size() > 16 || targets.stream().distinct().count() != targets.size()) {
                throw new IllegalArgumentException("Expected 1..16 distinct scene destinations");
            }
            requireSpeed(speed);
        }
    }

    private static void requireSpeed(double speed) {
        if (!Double.isFinite(speed) || speed < .25 || speed > 4) {
            throw new IllegalArgumentException("Scene speed must be 0.25..4");
        }
    }

    public record MoveActor(String actorId, Direction direction, int steps, double speed) implements Action {
        public MoveActor(String actorId, Direction direction, int steps) {
            this(actorId, direction, steps, 1);
        }

        public MoveActor {
            requireSpeed(speed);
            requireId(actorId);
            Objects.requireNonNull(direction);
            if (steps < 1 || steps > 64) {
                throw new IllegalArgumentException("Scripted move requires 1..64 steps");
            }
        }
    }

    /** Confirm continues the event, cancel stops it without consuming ONCE. */
    public record ConfirmChoice(String prompt) implements Action {
        public ConfirmChoice {
            requireId(prompt);
        }
    }
    public enum ChoiceUnavailable { HIDE, DISABLE }

    /** Single-layer authored conversation; each option has a stable content ID. */
    public record DialogueOption(String id, String label, List<Action> actions, When when,
                                 ChoiceUnavailable unavailable, String reason) {
        public DialogueOption(String id, String label, List<Action> actions) {
            this(id, label, actions, null, ChoiceUnavailable.HIDE, null);
        }

        public DialogueOption {
            if (id == null || !id.matches("[a-zA-Z][a-zA-Z0-9_-]{0,39}")) {
                throw new IllegalArgumentException("Invalid dialogue option ID: " + id);
            }
            requireId(label);
            if (label.codePointCount(0, label.length()) > 32 || label.contains("\n") || label.contains("\r")) {
                throw new IllegalArgumentException("Dialogue option label must fit one line");
            }
            actions = List.copyOf(actions);
            if (actions.isEmpty() || actions.size() > 16 || actions.stream().anyMatch(action -> !simpleChoiceAction(action))) {
                throw new IllegalArgumentException("Dialogue option requires 1..16 plain SAY/WAIT/SET_FLAG actions");
            }
            Objects.requireNonNull(unavailable);
            if (when == null && (unavailable != ChoiceUnavailable.HIDE || reason != null)) {
                throw new IllegalArgumentException("Option availability requires when");
            }
            if (when != null && when.expression().atoms().anyMatch(a -> a.condition() instanceof ActorInRegion)) {
                throw new IllegalArgumentException(when.key() + ": REGION is not allowed in dialogue options");
            }
            if (unavailable == ChoiceUnavailable.DISABLE) {
                if (reason == null || reason.isBlank() || reason.codePointCount(0, reason.length()) > 32
                    || reason.contains("\n") || reason.contains("\r")) {
                    throw new IllegalArgumentException("Disabled dialogue option requires a single-line reason (1..32 characters)");
                }
            } else if (reason != null) {
                throw new IllegalArgumentException("Only DISABLE options accept a reason");
            }
        }
    }

    public record DialogueChoice(String prompt, List<DialogueOption> options, String defaultId) implements Action {
        public DialogueChoice(String prompt, List<DialogueOption> options) {
            this(prompt, options, null);
        }

        public DialogueChoice {
            requireId(prompt);
            if (prompt.codePointCount(0, prompt.length()) > 32 || prompt.contains("\n") || prompt.contains("\r")) {
                throw new IllegalArgumentException("Dialogue choice prompt must fit one line");
            }
            options = List.copyOf(options);
            if (options.size() < 2 || options.size() > 4
                || options.stream().map(DialogueOption::id).distinct().count() != options.size()) {
                throw new IllegalArgumentException("Dialogue choice requires 2..4 unique option IDs");
            }
            if (options.stream().noneMatch(o -> o.when() == null)) {
                throw new IllegalArgumentException("Dialogue choice requires an unconditional fallback option");
            }
            if (defaultId != null && options.stream().noneMatch(o -> o.id().equals(defaultId))) {
                throw new IllegalArgumentException("Unknown default dialogue option: " + defaultId);
            }
        }
    }

    private static boolean plainChoicePresentation(Action action) {
        return action instanceof Wait || action instanceof Say line && line.portraitActor() == null && line.gaze().isEmpty();
    }

    private static boolean simpleChoiceAction(Action action) {
        return plainChoicePresentation(action) || action instanceof SetFlag;
    }

    /** Exclusions apply only to this battle request, never to party membership. */
    public record StartBattle(String encounterId, List<String> excluded) implements Action {
        public StartBattle(String encounterId) {
            this(encounterId, List.of());
        }

        public StartBattle {
            requireId(encounterId);
            excluded = List.copyOf(excluded);
            excluded.forEach(EventDefinition::requireId);
            if (excluded.stream().distinct().count() != excluded.size()) {
                throw new IllegalArgumentException("Duplicate excluded battle member");
            }
        }
    }

    public record OpenShop(String shopId) implements Action {
        public OpenShop {
            requireId(shopId);
        }
    }

    /** Explicit, repeatable recovery at a safe map interaction point. */
    public record RestParty(long price) implements Action {
        public RestParty {
            if (price < 0) {
                throw new IllegalArgumentException("Invalid rest price");
            }
        }
    }

    /** Session-owned ordered story scope. Never changes the map control actor or battle roster. */
    public sealed interface MapLeaderChange extends Action permits SetMapLeader, RestoreMapLeader {
        String scope();
    }

    public record SetMapLeader(String scope, String target) implements MapLeaderChange {
        public SetMapLeader {
            requireLeaderScope(scope);
            if (target == null || !target.matches("char_[a-z]+")) {
                throw new IllegalArgumentException("Map leader requires a permanent character ID: " + target);
            }
        }
    }

    public record RestoreMapLeader(String scope) implements MapLeaderChange {
        public RestoreMapLeader {
            requireLeaderScope(scope);
        }
    }

    private static void requireLeaderScope(String scope) {
        if (scope == null || !scope.matches("[A-Za-z0-9_.-]{1,80}")) {
            throw new IllegalArgumentException("Invalid map leader scope: " + scope);
        }
    }

    /** A terminal, session-owned resource transaction with an optional guarded story update. */
    public sealed interface ResourceChange extends Action permits MoneyChange, ItemChange, ExperienceGain, Recovery, AttributeGain, LearnSkill, ResourceTransaction {
        CommitFlags transition();
        boolean requiresOnce();
    }

    public record MoneyChange(boolean gain, long amount, CommitFlags transition) implements ResourceChange {
        public MoneyChange {
            if (amount <= 0) {
                throw new IllegalArgumentException("Money amount must be positive");
            }
        }
        @Override public boolean requiresOnce() { return gain || transition != null; }
    }

    public record ItemChange(boolean gain, String itemId, int quantity, CommitFlags transition) implements ResourceChange {
        public ItemChange {
            requireId(itemId);
            if (quantity < 1 || quantity > 99) {
                throw new IllegalArgumentException("Item quantity must be 1..99");
            }
        }
        @Override public boolean requiresOnce() { return gain || transition != null; }
    }

    /** PARTY means all currently active members; otherwise a defined active character ID. */
    public record ExperienceGain(String target, long amount, CommitFlags transition) implements ResourceChange {
        public ExperienceGain {
            requireId(target);
            if (amount <= 0) {
                throw new IllegalArgumentException("Experience amount must be positive");
            }
        }
        @Override public boolean requiresOnce() { return true; }
    }

    public record Recovery(String target, int hp, int mp, boolean curePoison, boolean revive,
                           CommitFlags transition) implements ResourceChange {
        public Recovery {
            requireId(target);
            if (hp < 0 || mp < 0 || revive && hp == 0 || hp == 0 && mp == 0 && !curePoison) {
                throw new IllegalArgumentException("Invalid recovery");
            }
        }
        @Override public boolean requiresOnce() { return transition != null; }
    }

    public record AttributeGain(String target, Attributes bonus, CommitFlags transition) implements ResourceChange {
        public AttributeGain {
            requireId(target);
            Objects.requireNonNull(bonus);
            if (bonus.equals(Attributes.ZERO)) {
                throw new IllegalArgumentException("Empty attribute gain");
            }
        }
        @Override public boolean requiresOnce() { return true; }
    }

    /** Learn one defined skill independently of growth, for one permanent active character. */
    public record LearnSkill(String target, String skillId, CommitFlags transition) implements ResourceChange {
        public LearnSkill {
            if (target == null || !target.matches("char_[a-z]+")) {
                throw new IllegalArgumentException("Learn skill requires a permanent character ID: " + target);
            }
            requireId(skillId);
        }
        @Override public boolean requiresOnce() { return true; }
    }

    /** One bounded, terminal resource transaction, never a sequence of executable child actions. */
    public record ResourceTransaction(ResourceTransactionSpec spec) implements ResourceChange {
        public ResourceTransaction {
            Objects.requireNonNull(spec);
        }
        @Override public CommitFlags transition() { return spec.transition(); }
        @Override public boolean requiresOnce() { return true; }
    }

    public static CommitFlags guardedTransition(Action action) {
        return switch (action) {
            case CommitFlags commit -> commit;
            case CrossNpc cross -> cross.transition();
            case ResourceChange resource -> resource.transition();
            default -> null;
        };
    }

    public record GrantLoot(Map<String, Integer> items, long silver) implements Action {
        public GrantLoot {
            items = Map.copyOf(items);
            if (silver < 0 || items.isEmpty() && silver == 0
                || items.values().stream().anyMatch(n -> n < 1 || n > 99)) {
                throw new IllegalArgumentException("Invalid loot");
            }
            items.keySet().forEach(EventDefinition::requireId);
        }
    }

    /** Cross a permanent NPC at an exact authored exit; never changes the player's map. */
    public record CrossNpc(String identity, WorldNpc.Crossing passage, CommitFlags transition,
                           boolean dialogueTail, boolean sceneTail) implements Action {
        public CrossNpc(String identity, WorldNpc.Crossing passage, CommitFlags transition, boolean dialogueTail) {
            this(identity, passage, transition, dialogueTail, false);
        }

        public CrossNpc(String identity, WorldNpc.Crossing passage) {
            this(identity, passage, null);
        }

        public CrossNpc(String identity, WorldNpc.Crossing passage, CommitFlags transition) {
            this(identity, passage, transition, false);
        }

        public CrossNpc {
            WorldNpc.requireIdentity(identity);
            Objects.requireNonNull(passage);
            if (dialogueTail && transition == null) {
                throw new IllegalArgumentException("Dialogue tail requires guarded NPC departure");
            }
            if (sceneTail && !dialogueTail) {
                throw new IllegalArgumentException("Scene tail requires explicit guarded dialogue tail");
            }
        }
    }

    public record TransferMap(String mapId, TilePosition spawn, String nextEvent,
                              boolean carryBlackout, boolean carryEnvironment, Direction arrivalFacing) implements Action {
        public TransferMap(String mapId, TilePosition spawn, String nextEvent,
                           boolean carryBlackout, boolean carryEnvironment) {
            this(mapId, spawn, nextEvent, carryBlackout, carryEnvironment, null);
        }

        public TransferMap(String mapId, TilePosition spawn, String nextEvent) {
            this(mapId, spawn, nextEvent, false, false);
        }

        public TransferMap(String mapId, TilePosition spawn) {
            this(mapId, spawn, null);
        }

        public TransferMap {
            requireId(mapId);
            Objects.requireNonNull(spawn);
            if (nextEvent != null) {
                requireId(nextEvent);
                if (arrivalFacing != null) {
                    throw new IllegalArgumentException("Arrival facing is only for ordinary TRANSFER");
                }
            } else if (carryBlackout || carryEnvironment) {
                throw new IllegalArgumentException("Presentation carry requires SCENE_TRANSFER");
            }
        }
    }

    public EventDefinition {
        requireId(id);
        triggers = List.copyOf(triggers);
        conditions = List.copyOf(conditions);
        actions = List.copyOf(actions);
        Objects.requireNonNull(eligibility);
        Objects.requireNonNull(repeat);
        Objects.requireNonNull(lockScope);
        Objects.requireNonNull(taskHint);
        if (taskHint != TaskHint.NONE && (!eligibility.allows(true)
            || triggers.stream().anyMatch(trigger -> !(trigger instanceof RegionInteraction || trigger instanceof ActorInteraction))
            || actions.stream().anyMatch(action -> action instanceof OpenShop || action instanceof RestParty
                || action instanceof GrantLoot || action instanceof TransferMap transfer && transfer.nextEvent() == null))) {
            throw new IllegalArgumentException("Task hint requires a player interaction, not a shop, loot, rest or portal: " + id);
        }
        if (triggers.isEmpty() || actions.isEmpty()) {
            throw new IllegalArgumentException("Event requires triggers and actions: " + id);
        }
        if (triggers.stream().anyMatch(SceneContinuation.class::isInstance)
            && (triggers.size() != 1 || !(triggers.getFirst() instanceof SceneContinuation scene)
                || !id.equals(scene.eventId()) || eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL)) {
            throw new IllegalArgumentException("Continuation must be exclusive, named, player-only and ALL locked: " + id);
        }
        if (actions.stream().filter(StartBattle.class::isInstance).count() > 1) {
            throw new IllegalArgumentException("Only one battle per event: " + id);
        }
        long choices = actions.stream().filter(DialogueChoice.class::isInstance).count();
        if (choices != 0) {
            int choiceIndex = 0;
            while (!(actions.get(choiceIndex) instanceof DialogueChoice)) {
                choiceIndex++;
            }
            if (choices != 1 || eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL
                || actions.subList(0, choiceIndex).stream().anyMatch(action -> !plainChoicePresentation(action))
                || actions.subList(choiceIndex + 1, actions.size()).stream().anyMatch(action -> !simpleChoiceAction(action))) {
                throw new IllegalArgumentException("Dialogue choice requires one player-only ALL-locked, simple event: " + id);
            }
        }
        for (int i = 0; i < actions.size(); i++) {
            if (actions.get(i) instanceof ChangeVariable && (i != actions.size() - 1
                    || eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL
                    || actions.subList(0, i).stream().anyMatch(a -> !(a instanceof Say
                        || a instanceof Wait || a instanceof PlaySound || a instanceof ConfirmChoice)))) {
                throw new IllegalArgumentException("Variable change requires a final, exclusive PLAYER/ALL write: " + id);
            }
            if (actions.get(i) instanceof SetObstacle && (i != actions.size() - 1
                    || eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL
                    || actions.subList(0, i).stream().anyMatch(a -> !(a instanceof Say
                        || a instanceof Wait || a instanceof PlaySound || a instanceof ConfirmChoice)))) {
                throw new IllegalArgumentException("Obstacle change requires a final, exclusive PLAYER/ALL write: " + id);
            }
            if (actions.get(i) instanceof ResourceChange resource) {
                // Only guarded, once-only payouts may follow blocking scene movement.
                boolean stagedReward = resource instanceof MoneyChange money && money.gain() && money.transition() != null;
                if (i != actions.size() - 1 || eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL
                    || resource.requiresOnce() && repeat != Repeat.ONCE
                    || actions.subList(0, i).stream().anyMatch(action ->
                        !(action instanceof Say || action instanceof ConfirmChoice || action instanceof Wait || action instanceof PlaySound
                            || stagedReward && (action instanceof WalkTo || action instanceof FaceActor)))) {
                    throw new IllegalArgumentException("Resource change must be final, player-only and ALL locked; gains and guarded changes require ONCE: " + id);
                }
            }
            if (actions.get(i) instanceof OpenShop || actions.get(i) instanceof GrantLoot
                || actions.get(i) instanceof RestParty) {
                if (actions.size() != 1 || eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL
                    || (actions.get(i) instanceof GrantLoot && repeat != Repeat.ONCE)
                    || triggers.size() != 1 || !(triggers.getFirst() instanceof ActorInteraction
                        || triggers.getFirst() instanceof RegionInteraction)) {
                    throw new IllegalArgumentException("Shop/loot requires a single locking interaction action: " + id);
                }
            }
            if ((actions.get(i) instanceof WalkTo || actions.get(i) instanceof Say line && !line.gaze().isEmpty()
                || actions.get(i) instanceof FaceActor || actions.get(i) instanceof MoveActor
                || actions.get(i) instanceof ConfirmChoice || actions.get(i) instanceof SpawnActor
                || actions.get(i) instanceof EnterCompanion || actions.get(i) instanceof DespawnActor || actions.get(i) instanceof PoseActor
                || actions.get(i) instanceof ShowProp || actions.get(i) instanceof PlayAnimation
                || actions.get(i) instanceof FocusCamera || actions.get(i) instanceof FocusTile || actions.get(i) instanceof PlaySound
                || actions.get(i) instanceof PlayEffect || actions.get(i) instanceof ScreenCue || actions.get(i) instanceof Parallel || actions.get(i) instanceof EnvironmentCue
                || actions.get(i) instanceof MapLeaderChange || actions.get(i) instanceof CrossNpc)
                && (eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL)) {
                throw new IllegalArgumentException("Scene action requires player-only ALL lock: " + id);
            }
            if (actions.get(i) instanceof StartBattle
                && (eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL)) {
                throw new IllegalArgumentException("Battle must lock all actors and be player-only: " + id);
            }
            if (actions.get(i) instanceof Say
                && (eligibility != Eligibility.PLAYER || lockScope == LockScope.NONE)) {
                throw new IllegalArgumentException("Dialogue must be player-only and locking: " + id);
            }
            if (actions.get(i) instanceof CrossNpc cross && cross.dialogueTail()) {
                var tail = actions.subList(i + 1, actions.size());
                if (repeat != Repeat.ONCE || tail.stream().noneMatch(Say.class::isInstance)) {
                    throw new IllegalArgumentException("Guarded NPC dialogue tail requires ONCE and SAY: " + id);
                }
                if (cross.sceneTail()) {
                    validateGuardedSceneTail(tail, id);
                } else if (tail.stream().anyMatch(action ->
                    !(action instanceof Wait || action instanceof Say line && line.gaze().isEmpty()))) {
                    throw new IllegalArgumentException("Guarded NPC dialogue tail requires only plain SAY/WAIT: " + id);
                }
            }
            if ((actions.get(i) instanceof CommitFlags
                || actions.get(i) instanceof CrossNpc cross && cross.transition() != null)
                && ((i != actions.size() - 1
                    && !(actions.get(i) instanceof CrossNpc dialogueCross && dialogueCross.dialogueTail()))
                    || eligibility != Eligibility.PLAYER || lockScope != LockScope.ALL
                    || actions.stream().anyMatch(SetFlag.class::isInstance))) {
                throw new IllegalArgumentException("Commit flags must be final, player-only, ALL locked and exclusive: " + id);
            }
            if (actions.get(i) instanceof TransferMap transfer) {
                // Directed ordinary doors have no earlier side effects to roll back on blocked arrival.
                if (transfer.arrivalFacing() != null && (actions.size() != 1 || triggers.size() != 1
                    || !(triggers.getFirst() instanceof PositionTrigger position)
                    || position.transition() != Transition.ENTER)) {
                    throw new IllegalArgumentException("Directed door requires one ENTER trigger and one transfer: " + id);
                }
                if (i != actions.size() - 1 || eligibility != Eligibility.PLAYER
                    || lockScope == LockScope.NONE || (transfer.nextEvent() != null && lockScope != LockScope.ALL)) {
                    throw new IllegalArgumentException("Transfer must be final, player-only and locking: " + id);
                }
            }
        }
    }

    /** Optional scene tail: presentation, then temporary despawns, then scope releases.
     * Dynamic actor and prospective leader checks are made before guarded crossing. */
    private static void validateGuardedSceneTail(List<Action> tail, String id) {
        int cleanup = 0;
        for (Action action : tail) {
            if (action instanceof RestoreMapLeader) {
                cleanup = 2;
            } else if (action instanceof DespawnActor && cleanup < 2) {
                cleanup = 1;
            } else if (cleanup != 0 || !(action instanceof Wait || action instanceof FaceActor
                || action instanceof Say line && line.gaze().isEmpty())) {
                throw new IllegalArgumentException("Invalid guarded NPC scene tail: " + id);
            }
        }
    }

    public EventDefinition(String id, List<Trigger> triggers, List<Condition> conditions,
                           List<Action> actions) {
        this(id, triggers, conditions, actions, Eligibility.PLAYER, Repeat.REPEATABLE, 0, LockScope.NONE);
    }

    static String requireId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Blank identifier");
        }
        return id;
    }
}
