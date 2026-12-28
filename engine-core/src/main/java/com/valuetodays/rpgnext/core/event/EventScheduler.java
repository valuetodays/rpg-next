package com.valuetodays.rpgnext.core.event;

import com.valuetodays.rpgnext.core.TilePosition;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import static com.valuetodays.rpgnext.core.event.EventDefinition.*;

/** One active execution per map load. All methods run on the owning update thread. */
public final class EventScheduler {
    public enum State { PENDING, RUNNING, COMPLETED, FAILED, CANCELLED }
    public enum Phase { SETTLING, READY, TIMED_WAIT, MOVE_WAIT, CONFIRM_WAIT, BATTLE_WAIT, SESSION_WAIT, PARALLEL_WAIT }
    public enum Outcome { RUNNING, SUCCESS, FAILED }

    public record ExecutionView(long id, String eventId, TriggerFact fact, State state,
                                int actionIndex, Phase phase, Set<String> locks) {
        public ExecutionView {
            locks = Set.copyOf(locks);
        }
    }

    public record Trace(long executionId, String eventId, TriggerFact fact, State state,
                        int actionIndex, String actionType, Outcome outcome, String detail) {}

    private static final int TRACE_LIMIT = 64;
    private static final class Execution {
        final long id;
        final EventDefinition definition;
        final TriggerFact fact;
        List<Action> actions;
        String selectedOptionId;
        State state = State.PENDING;
        Phase phase = Phase.READY;
        int index;
        double remaining;
        boolean confirmed;
        int sceneStepsRemaining;
        ArrayDeque<MoveActor> route;
        String cameraActor = EventMap.PLAYER_ID;
        TilePosition cameraTile;
        double timedDuration;
        double blackout;
        EnvironmentCue environment;
        boolean presentationHandoff;
        List<Track> tracks = List.of();
        RuntimeException parallelFailure;
        boolean skipParallel;
        final java.util.Map<String, Pose> poses = new java.util.HashMap<>();
        Set<String> locks = Set.of();

        Execution(long id, EventDefinition definition, TriggerFact fact) {
            this.id = id;
            this.definition = definition;
            this.actions = definition.actions();
            this.fact = fact;
        }

        ExecutionView view() {
            return new ExecutionView(id, definition.id(), fact, state, index, phase, locks);
        }
    }

    private enum TrackState { DELAY, RUNNING, DONE }

    private static final class Track {
        final Action action;
        TrackState state = TrackState.DELAY;
        double remaining;
        double duration;
        int steps;

        Track(ParallelStep step) {
            action = step.action();
            remaining = step.delay();
        }

        boolean timed() {
            return state == TrackState.DELAY || state == TrackState.RUNNING && !(action instanceof MoveActor);
        }

        boolean moving() {
            return state == TrackState.RUNNING && action instanceof MoveActor;
        }

        double elapsed() {
            return Math.max(0, duration - remaining);
        }
    }

    private Track runningTrack(java.util.function.Predicate<Action> filter) {
        if (active == null || active.phase != Phase.PARALLEL_WAIT || active.parallelFailure != null) {
            return null;
        }
        return active.tracks.stream().filter(t -> t.state == TrackState.RUNNING && filter.test(t.action))
            .findFirst().orElse(null);
    }

    private final EventMap map;
    private final long mapLoadId;
    private final GameProgress progress;
    private final EventContext context;
    private final ArrayDeque<Execution> queue = new ArrayDeque<>();
    private final Set<String> occupiedIds = new HashSet<>();
    private final Set<String> completedPerLoad = new HashSet<>();
    private final ArrayDeque<Trace> trace = new ArrayDeque<>();
    private long nextId = 1;
    private Execution active;
    private boolean closed;

    public EventScheduler(EventMap map, long mapLoadId, GameProgress progress, EventContext context) {
        this.map = Objects.requireNonNull(map);
        this.mapLoadId = mapLoadId;
        this.progress = Objects.requireNonNull(progress);
        this.context = Objects.requireNonNull(context);
    }

    void restorePerLoad(Set<String> saved) {
        if (active != null || !queue.isEmpty() || closed) {
            throw new IllegalStateException("Cannot restore a live scheduler");
        }
        completedPerLoad.clear();
        completedPerLoad.addAll(saved);
    }

    public ExecutionView active() {
        return active == null ? null : active.view();
    }

    /** Active player-visible dialogue, not a diagnostic message or trace lookup. */
    public Say dialogue() {
        if (active != null && active.phase == Phase.CONFIRM_WAIT
            && active.actions.get(active.index) instanceof Say line) {
            return line;
        }
        return null;
    }

    public SceneAnimation.Frame animationFrame(String actorId) {
        var track = runningTrack(action -> action instanceof PlayAnimation play && play.actorId().equals(actorId));
        if (track != null) {
            return ((PlayAnimation) track.action).clip().frameAt(track.elapsed());
        }
        if (active != null && active.phase == Phase.TIMED_WAIT
            && active.actions.get(active.index) instanceof PlayAnimation play
            && play.actorId().equals(actorId)) {
            return play.clip().frameAt(Math.max(0, active.timedDuration - active.remaining));
        }
        return null;
    }

    public record ScreenView(double blackout, double flash, double shakeX, double shakeY) {
        private static final ScreenView CLEAR = new ScreenView(0, 0, 0, 0);
    }

    private Execution presentationExecution() {
        if (active != null) {
            return active;
        }
        var pending = queue.peekFirst();
        return pending != null && pending.presentationHandoff ? pending : null;
    }

    public ExecutionView presentationEvent() {
        var execution = presentationExecution();
        return execution == null ? null : execution.view();
    }

    public EnvironmentCue environmentCue() {
        var execution = presentationExecution();
        return execution == null ? null : execution.environment;
    }

    public ScreenView screenView() {
        if (active == null) {
            var execution = presentationExecution();
            return execution == null ? ScreenView.CLEAR : new ScreenView(execution.blackout, 0, 0, 0);
        }
        double blackout = active.blackout;
        var track = runningTrack(ScreenCue.class::isInstance);
        ScreenCue cue;
        double elapsed;
        if (track != null) {
            cue = (ScreenCue) track.action;
            elapsed = track.elapsed();
        } else if (active.phase == Phase.TIMED_WAIT
            && active.actions.get(active.index) instanceof ScreenCue sequential) {
            cue = sequential;
            elapsed = Math.max(0, active.timedDuration - active.remaining);
        } else {
            return blackout == 0 ? ScreenView.CLEAR : new ScreenView(blackout, 0, 0, 0);
        }
        double fraction = Math.min(1, elapsed / cue.seconds());
        return switch (cue.kind()) {
            case FADE_TO_BLACK -> new ScreenView(blackout + (cue.strength() - blackout) * fraction, 0, 0, 0);
            case FADE_FROM_BLACK -> new ScreenView(Math.max(blackout, cue.strength()) * (1 - fraction), 0, 0, 0);
            case FLASH -> new ScreenView(blackout, cue.strength() * (1 - Math.abs(2 * fraction - 1)), 0, 0);
            case SHAKE -> {
                double angle = elapsed * 2 * Math.PI * 10;
                double decay = cue.strength() * (1 - fraction);
                yield new ScreenView(blackout, 0, Math.sin(angle) * decay, Math.sin(angle * 0.7) * decay);
            }
        };
    }

    public record EffectView(PlayEffect action, double elapsedSeconds) {}

    /** View derives from the current logical action, never persisted or driven by graphics FPS. */
    public EffectView sceneEffect() {
        var track = runningTrack(PlayEffect.class::isInstance);
        if (track != null) {
            return new EffectView((PlayEffect) track.action, track.elapsed());
        }
        if (active != null && active.phase == Phase.TIMED_WAIT
            && active.actions.get(active.index) instanceof PlayEffect effect) {
            return new EffectView(effect, Math.max(0, active.timedDuration - active.remaining));
        }
        return null;
    }

    public String cameraActor() {
        return active == null ? EventMap.PLAYER_ID : active.cameraActor;
    }

    public TilePosition cameraTile() {
        return active == null ? null : active.cameraTile;
    }

    public Pose pose(String actorId) {
        return active == null ? Pose.STANDING : active.poses.getOrDefault(actorId, Pose.STANDING);
    }

    public ShowProp prop() {
        if (active != null && active.phase == Phase.CONFIRM_WAIT
            && active.actions.get(active.index) instanceof ShowProp prop) {
            return prop;
        }
        return null;
    }

    public ConfirmChoice choicePrompt() {
        if (active != null && active.phase == Phase.CONFIRM_WAIT
            && active.actions.get(active.index) instanceof ConfirmChoice choice) {
            return choice;
        }
        return null;
    }

    public DialogueChoice dialogueChoice() {
        if (active != null && active.phase == Phase.CONFIRM_WAIT
            && active.actions.get(active.index) instanceof DialogueChoice choice) {
            return choice;
        }
        return null;
    }

    /** Authored index retained for old callers; player rendering uses the visible projection. */
    public int dialogueChoiceIndex() {
        var choice = dialogueChoice();
        if (choice == null) {
            return -1;
        }
        return choice.options().stream().map(DialogueOption::id).toList().indexOf(active.selectedOptionId);
    }

    public DialogueChoiceView dialogueChoiceView() {
        var choice = dialogueChoice();
        return choice == null ? null : project(choice, active.selectedOptionId);
    }

    private DialogueChoiceView project(DialogueChoice choice, String preferred) {
        return DialogueChoiceView.project(choice, preferred, progress.flags(),
            EventMatcher.Resources.bind(context.resources(), progress));
    }

    /** A lost selection must not make the same confirmation execute a different branch. */
    private boolean revalidateSelection(DialogueChoice choice, Execution e) {
        var view = project(choice, e.selectedOptionId);
        if (view.selectedId() == null) {
            finish(State.CANCELLED, "no available dialogue option");
            return false;
        }
        if (!Objects.equals(e.selectedOptionId, view.selectedId())) {
            e.selectedOptionId = view.selectedId();
            e.confirmed = false;
            log(e, Outcome.RUNNING, "dialogue option no longer available; choose again");
            return false;
        }
        return true;
    }

    public boolean moveDialogueChoice(int delta) {
        var choice = dialogueChoice();
        if (choice == null || active.confirmed || (delta != -1 && delta != 1)) {
            return false;
        }
        var view = project(choice, active.selectedOptionId);
        if (view.selectedId() == null) {
            finish(State.CANCELLED, "no available dialogue option");
            return false;
        }
        var enabled = view.enabledIds();
        active.selectedOptionId = enabled.get(Math.floorMod(enabled.indexOf(view.selectedId()) + delta, enabled.size()));
        return true;
    }

    /** Cancellation applies only to an explicitly cancellable prompt. */
    public boolean cancelChoice() {
        if ((choicePrompt() == null && dialogueChoice() == null) || active.confirmed) {
            return false;
        }
        finish(State.CANCELLED, "player declined");
        return true;
    }

    public StartBattle battleRequest() {
        if (active != null && active.phase == Phase.BATTLE_WAIT) {
            return (StartBattle) active.actions.get(active.index);
        }
        return null;
    }

    /** Only the session's battle result may resolve this wait; confirmation input cannot. */
    public void completeBattle(boolean victory) {
        if (battleRequest() == null) {
            throw new IllegalStateException("No battle waiting");
        }
        if (victory) {
            actionSucceeded(active, "battle won");
            drain();
        } else {
            close("battle lost");
        }
    }

    /** Invalid participant configuration fails the event without victory or defeat. */
    public void rejectBattle() {
        if (battleRequest() == null) {
            throw new IllegalStateException("No battle waiting");
        }
        fail(new IllegalStateException("Battle participants unavailable"));
        while (!queue.isEmpty()) {
            var e = queue.removeFirst();
            e.state = State.CANCELLED;
            log(e, null, "battle rejected");
            occupiedIds.remove(e.definition.id());
        }
    }

    /** Escape is cancellation, not defeat: retain current map and one-shot eligibility. */
    public void escapeBattle() {
        if (battleRequest() == null) {
            throw new IllegalStateException("No battle waiting");
        }
        finish(State.CANCELLED, "battle escaped");
        while (!queue.isEmpty()) {
            var e = queue.removeFirst();
            e.state = State.CANCELLED;
            log(e, null, "battle escaped");
            occupiedIds.remove(e.definition.id());
        }
    }

    public Action sessionRequest() {
        return active != null && active.phase == Phase.SESSION_WAIT
            ? active.actions.get(active.index) : null;
    }

    public void completeSessionAction(boolean success) {
        if (sessionRequest() == null) {
            throw new IllegalStateException("No session action waiting");
        }
        if (success) {
            if (sessionRequest() instanceof ResourceChange resource && resource.transition() != null) {
                progress.commitFlags(resource.transition());
            }
            actionSucceeded(active, "session action completed");
        } else {
            fail(new IllegalStateException("Session action rejected"));
        }
        drain();
    }

    public List<ExecutionView> pending() {
        return queue.stream().map(Execution::view).toList();
    }

    public List<Trace> history() {
        return List.copyOf(trace);
    }

    public Set<String> completedPerLoad() {
        return Set.copyOf(completedPerLoad);
    }

    public boolean closed() {
        return closed;
    }

    public boolean locked(String actorId) {
        return active != null && active.locks.contains(actorId);
    }

    /** Admit one immutable fact; caller drains only after the complete arrival batch is admitted. */
    public void admit(TriggerFact fact) {
        Objects.requireNonNull(fact);
        if (closed || fact.mapLoadId() != mapLoadId) {
            return;
        }
        var candidates = EventMatcher.candidates(map, fact);
        // Talking to an NPC chooses one branch from the state at admission.
        // Never queue the other branches: their conditions may change during this conversation.
        if (fact instanceof TriggerFact.Interaction interaction && interaction.targetActorId() != null) {
            var actorBranches = EventMatcher.actorBranches(candidates, interaction);
            if (!actorBranches.isEmpty()) {
                EventMatcher.currentlyEligible(map, actorBranches, fact, context.positions(), progress.flags(),
                    EventMatcher.Resources.bind(context.resources(), progress), this::eligibleRepeat).findFirst().ifPresent(branch -> enqueue(branch, fact));
                return;
            }
        }
        // Keep the existing FIFO/priority semantics for position and ordinary region facts.
        for (var event : candidates) {
            if (eligibleRepeat(event)) {
                enqueue(event, fact);
            }
        }
    }

    /** Prepare a destination queue without executing any actions or changing story state. */
    void prepareContinuation(String eventId, boolean handoff, double blackout, EnvironmentCue environment) {
        if (!Double.isFinite(blackout) || blackout < 0 || blackout > 1) {
            throw new IllegalArgumentException("Invalid carried blackout");
        }
        var fact = new TriggerFact.Continuation(mapLoadId, eventId);
        var candidates = EventMatcher.candidates(map, fact);
        if (closed || active != null || !queue.isEmpty() || candidates.size() != 1) {
            throw new IllegalStateException("Invalid scene continuation: " + eventId);
        }
        var target = candidates.getFirst();
        if (!eligibleRepeat(target) || !EventMatcher.conditionsHold(map, target, fact.actorId(),
            context.positions(), progress.flags(), EventMatcher.Resources.bind(context.resources(), progress))) {
            throw new IllegalStateException("Ineligible scene continuation: " + eventId);
        }
        enqueue(target, fact);
        var execution = queue.getLast();
        execution.presentationHandoff = handoff;
        execution.blackout = blackout;
        execution.environment = environment;
    }

    boolean continuationPending() {
        return active == null && !queue.isEmpty() && queue.peekFirst().fact instanceof TriggerFact.Continuation;
    }

    private void enqueue(EventDefinition event, TriggerFact fact) {
        if (!occupiedIds.add(event.id())) {
            return;
        }
        var execution = new Execution(nextId++, event, scopedFact(event, fact));
        queue.addLast(execution);
        log(execution, null, "queued");
    }

    private TriggerFact scopedFact(EventDefinition event, TriggerFact fact) {
        if (fact instanceof TriggerFact.Interaction i && i.targetActorId() != null) {
            if (!EventMatcher.targetsActor(event, i)) {
                return new TriggerFact.Interaction(i.mapLoadId(), i.actorId(), i.origin(), i.target(), null);
            }
        }
        return fact;
    }

    private boolean eligibleRepeat(EventDefinition event) {
        return EventMatcher.repeatable(map, event, progress, completedPerLoad);
    }

    private boolean actorEligible(Execution e) {
        return context.positions().containsKey(e.fact.actorId())
            && e.definition.eligibility().allows(EventMap.PLAYER_ID.equals(e.fact.actorId()))
            && eligibleRepeat(e.definition);
    }

    private Set<String> locksFor(Execution e) {
        Set<String> scoped = switch (e.definition.lockScope()) {
            case NONE -> Set.of();
            case ALL -> Set.copyOf(context.positions().keySet());
            case PARTICIPANTS -> {
                var ids = new HashSet<String>();
                ids.add(e.fact.actorId());
                if (e.fact instanceof TriggerFact.Interaction i && i.targetActorId() != null
                    && context.positions().containsKey(i.targetActorId())) {
                    ids.add(i.targetActorId());
                }
                yield Set.copyOf(ids);
            }
        };
        if (e.fact instanceof TriggerFact.Interaction i && i.targetActorId() != null
            && context.routineActor(i.targetActorId())) {
            var ids = new HashSet<String>(scoped);
            ids.add(i.actorId());
            ids.add(i.targetActorId());
            return Set.copyOf(ids);
        }
        return scoped;
    }

    /** Drain only zero-time work. Positive waits and confirmation return control to the caller. */
    public void drain() {
        while (!closed) {
            if (active == null) {
                active = queue.pollFirst();
                if (active == null) {
                    return;
                }
                if (!actorEligible(active)) {
                    finish(State.CANCELLED, "actor or repeat eligibility changed");
                    continue;
                }
                active.state = State.RUNNING;
                active.phase = Phase.SETTLING;
                active.locks = locksFor(active);
                if (!active.locks.isEmpty()) {
                    context.acquireLocks(active.locks);
                }
                log(active, null, "started");
            }
            var e = active;
            if (e.phase == Phase.SETTLING) {
                if (!context.routineStepsSettled() || !e.locks.stream().allMatch(context::idle)) {
                    return;
                }
                if (!actorEligible(e)
                    || (e.fact instanceof TriggerFact.Interaction i && !context.interactionValid(i))
                    || !EventMatcher.conditionsHold(map, e.definition, e.fact.actorId(),
                        context.positions(), progress.flags(), EventMatcher.Resources.bind(context.resources(), progress))) {
                    finish(State.CANCELLED, "execution eligibility, interaction or condition no longer valid");
                    continue;
                }
                e.phase = Phase.READY;
            }
            if (e.phase == Phase.BATTLE_WAIT || e.phase == Phase.SESSION_WAIT) {
                return;
            }
            if (e.phase == Phase.PARALLEL_WAIT) {
                if (!drainParallel(e)) {
                    return;
                }
                continue;
            }
            if (e.phase == Phase.TIMED_WAIT) {
                if (e.remaining > 0) {
                    return;
                }
                if (e.actions.get(e.index) instanceof PlayAnimation play) {
                    e.poses.put(play.actorId(), play.clip().frames().getLast().pose());
                }
                if (e.actions.get(e.index) instanceof ScreenCue cue) {
                    if (cue.kind() == ScreenCueKind.FADE_TO_BLACK) {
                        e.blackout = cue.strength();
                    } else if (cue.kind() == ScreenCueKind.FADE_FROM_BLACK) {
                        e.blackout = 0;
                    }
                }
                actionSucceeded(e, "elapsed");
                continue;
            }
            if (e.phase == Phase.MOVE_WAIT) {
                var move = e.route == null ? (MoveActor) e.actions.get(e.index) : e.route.getFirst();
                if (!context.idle(move.actorId())) {
                    return;
                }
                if (e.route != null) {
                    e.route.removeFirst();
                }
                if (--e.sceneStepsRemaining == 0) {
                    e.route = null;
                    try {
                        if (e.actions.get(e.index) instanceof EnterCompanion entry) {
                            context.faceActor(new FaceActor(entry.actorId(), entry.direction()));
                        }
                        actionSucceeded(e, "scene movement completed");
                    } catch (RuntimeException failure) {
                        fail(failure);
                    }
                } else {
                    try {
                        context.startSceneStep(e.route == null ? move : e.route.getFirst());
                    } catch (RuntimeException failure) {
                        fail(failure);
                    }
                }
                continue;
            }
            if (e.phase == Phase.CONFIRM_WAIT) {
                if (!e.confirmed) {
                    return;
                }
                if (e.actions.get(e.index) instanceof DialogueChoice choice) {
                    if (!revalidateSelection(choice, e)) {
                        return;
                    }
                    var option = choice.options().stream().filter(o -> o.id().equals(e.selectedOptionId))
                        .findFirst().orElseThrow();
                    var expanded = new ArrayList<>(e.actions);
                    expanded.addAll(e.index + 1, option.actions());
                    e.actions = List.copyOf(expanded);
                    actionSucceeded(e, "selected " + option.id());
                } else {
                    actionSucceeded(e, "confirmed");
                }
                continue;
            }
            if (e.index == e.actions.size()) {
                finish(State.COMPLETED, "all actions succeeded");
                continue;
            }
            Action action = e.actions.get(e.index);
            if (action instanceof TransferMap transfer) {
                transfer(e, transfer);
                continue;
            }
            try {
                switch (action) {
                    case Parallel parallel -> {
                        e.tracks = parallel.steps().stream().map(Track::new).toList();
                        // Validate every actor up front, before any sound, pose or movement begins.
                        for (var track : e.tracks) {
                            validateParallelActor(e, track.action);
                        }
                        e.phase = Phase.PARALLEL_WAIT;
                        log(e, Outcome.RUNNING, "parallel group started");
                    }
                    case ShowMessage message -> actionSucceeded(e, message.message());
                    case ChangeVariable write -> {
                        if (!actorEligible(e)
                                || (e.fact instanceof TriggerFact.Interaction i && !context.interactionValid(i))
                                || !EventMatcher.conditionsHold(map, e.definition, e.fact.actorId(),
                                context.positions(), progress.flags(), EventMatcher.Resources.bind(context.resources(), progress))) {
                            finish(State.CANCELLED, "variable condition no longer satisfied");
                            continue;
                        }
                        progress.change(write.change());
                        actionSucceeded(e, write.change().id());
                        finish(State.COMPLETED, "variable committed");
                    }
                    case SetObstacle obstacle -> {
                        if (!actorEligible(e)
                            || (e.fact instanceof TriggerFact.Interaction i && !context.interactionValid(i))
                            || !EventMatcher.conditionsHold(map, e.definition, e.fact.actorId(),
                                context.positions(), progress.flags(), EventMatcher.Resources.bind(context.resources(), progress))) {
                            finish(State.CANCELLED, "obstacle condition no longer satisfied");
                            continue;
                        }
                        actionSucceeded(e, context.setObstacle(obstacle));
                        finish(State.COMPLETED, "obstacle state committed");
                    }
                    case SetFlag flag -> {
                        progress.setFlag(flag.flagId(), flag.value());
                        actionSucceeded(e, flag.flagId() + "=" + flag.value());
                    }
                    case CommitFlags commit -> {
                        progress.commitFlags(commit);
                        actionSucceeded(e, "committed story flags");
                    }
                    case Wait wait -> {
                        if (wait.seconds() == 0) {
                            actionSucceeded(e, "zero duration");
                        } else {
                            e.timedDuration = wait.seconds();
                            e.remaining = e.timedDuration;
                            e.phase = Phase.TIMED_WAIT;
                            log(e, Outcome.RUNNING, "waiting");
                        }
                    }
                    case OpenShop ignored -> {
                        e.phase = Phase.SESSION_WAIT;
                        log(e, Outcome.RUNNING, "shop awaiting close");
                    }
                    case RestParty ignored -> {
                        e.phase = Phase.SESSION_WAIT;
                        log(e, Outcome.RUNNING, "rest awaiting session");
                    }
                    case MapLeaderChange ignored -> {
                        e.phase = Phase.SESSION_WAIT;
                        log(e, Outcome.RUNNING, "map leader change awaiting session");
                    }
                    case ResourceChange ignored -> {
                        e.phase = Phase.SESSION_WAIT;
                        log(e, Outcome.RUNNING, "resource change awaiting session");
                    }
                    case GrantLoot ignored -> {
                        e.phase = Phase.SESSION_WAIT;
                        log(e, Outcome.RUNNING, "loot awaiting session");
                    }
                    case StartBattle ignored -> {
                        e.phase = Phase.BATTLE_WAIT;
                        log(e, Outcome.RUNNING, "battle awaiting result");
                    }
                    case Say line -> {
                        SceneBlocking.faceGroup(context, line.gaze());
                        e.phase = Phase.CONFIRM_WAIT;
                        log(e, Outcome.RUNNING, "dialogue awaiting confirmation");
                    }
                    case ShowProp ignored -> {
                        e.phase = Phase.CONFIRM_WAIT;
                        log(e, Outcome.RUNNING, "prop awaiting confirmation");
                    }
                    case FocusCamera focus -> {
                        if (!e.locks.contains(focus.actorId()) || !context.positions().containsKey(focus.actorId())) {
                            throw new IllegalStateException("Camera target must be present and locked: " + focus.actorId());
                        }
                        e.cameraActor = focus.actorId();
                        e.cameraTile = null;
                        actionSucceeded(e, "camera follows " + focus.actorId());
                    }
                    case FocusTile focus -> {
                        e.cameraTile = focus.tile();
                        e.cameraActor = EventMap.PLAYER_ID;
                        actionSucceeded(e, "camera focuses tile " + focus.tile());
                    }
                    case PlaySound sound -> {
                        context.playSound(sound);
                        actionSucceeded(e, "sound " + sound.soundId());
                    }
                    case EnvironmentCue cue -> {
                        e.environment = cue.merge(e.environment);
                        actionSucceeded(e, "environment changed");
                    }
                    case ScreenCue cue -> {
                        e.timedDuration = cue.seconds();
                        e.remaining = e.timedDuration;
                        e.phase = Phase.TIMED_WAIT;
                        log(e, Outcome.RUNNING, "screen cue " + cue.kind());
                    }
                    case PlayEffect effect -> {
                        if (effect.actorId() != null && (!e.locks.contains(effect.actorId())
                            || !context.positions().containsKey(effect.actorId()))) {
                            throw new IllegalStateException("Effect actor must be present and locked: " + effect.actorId());
                        }
                        e.timedDuration = effect.seconds();
                        e.remaining = e.timedDuration;
                        e.phase = Phase.TIMED_WAIT;
                        log(e, Outcome.RUNNING, "effect " + effect.effectId());
                    }
                    case PlayAnimation play -> {
                        if (!e.locks.contains(play.actorId()) || !context.positions().containsKey(play.actorId())
                            || !context.idle(play.actorId())) {
                            throw new IllegalStateException("Animation actor must be present, locked and idle: " + play.actorId());
                        }
                        e.timedDuration = play.clip().duration();
                        e.remaining = e.timedDuration;
                        e.phase = Phase.TIMED_WAIT;
                        log(e, Outcome.RUNNING, "playing " + play.clip().id());
                    }
                    case PoseActor pose -> {
                        if (!e.locks.contains(pose.actorId()) || !context.positions().containsKey(pose.actorId())
                            || !context.idle(pose.actorId())) {
                            throw new IllegalStateException("Pose actor must exist, be locked and idle: " + pose.actorId());
                        }
                        e.poses.put(pose.actorId(), pose.pose());
                        actionSucceeded(e, "pose " + pose.actorId() + " " + pose.pose());
                    }
                    case SpawnActor spawn -> {
                        context.spawnSceneActor(spawn);
                        var expanded = new java.util.HashSet<>(e.locks);
                        expanded.add(spawn.actorId());
                        e.locks = Set.copyOf(expanded);
                        actionSucceeded(e, "spawned " + spawn.actorId());
                    }
                    case EnterCompanion entry -> {
                        var route = context.enterCompanion(entry);
                        var expanded = new HashSet<>(e.locks);
                        expanded.add(entry.actorId());
                        e.locks = Set.copyOf(expanded);
                        context.startSceneStep(route.getFirst());
                        e.route = route;
                        e.sceneStepsRemaining = route.size();
                        e.phase = Phase.MOVE_WAIT;
                        log(e, Outcome.RUNNING, "companion walking to scene destination");
                    }
                    case DespawnActor despawn -> {
                        context.despawnSceneActor(despawn);
                        e.poses.remove(despawn.actorId());
                        if (e.cameraActor.equals(despawn.actorId())) {
                            e.cameraActor = EventMap.PLAYER_ID;
                        }
                        actionSucceeded(e, "despawned " + despawn.actorId());
                    }
                    case CrossNpc crossing -> {
                        String slot = context.crossNpc(crossing,
                            e.actions.subList(e.index + 1, e.actions.size()));
                        if (context.positions().containsKey(slot)) {
                            var expanded = new HashSet<>(e.locks);
                            expanded.add(slot);
                            e.locks = Set.copyOf(expanded);
                        } else {
                            e.poses.remove(slot);
                            if (e.cameraActor.equals(slot)) {
                                e.cameraActor = EventMap.PLAYER_ID;
                            }
                        }
                        actionSucceeded(e, crossing.transition() == null ? "NPC passage committed" : "NPC passage and story flags committed");
                    }
                    case FaceActor face -> {
                        context.faceActor(face);
                        actionSucceeded(e, "faced " + face.actorId() + " " + face.direction());
                    }
                    case WalkTo walk -> {
                        var route = SceneBlocking.plan(map, context.positions(), walk, Set.of(), context::terrainAllows);
                        if (route.isEmpty()) {
                            actionSucceeded(e, "already at scene destination");
                        } else {
                            context.startSceneStep(route.getFirst());
                            e.route = route;
                            e.poses.remove(walk.actorId());
                            e.sceneStepsRemaining = route.size();
                            e.phase = Phase.MOVE_WAIT;
                            log(e, Outcome.RUNNING, "walking to scene destination");
                        }
                    }
                    case MoveActor move -> {
                        context.startSceneStep(move);
                        e.poses.remove(move.actorId());
                        e.sceneStepsRemaining = move.steps();
                        e.phase = Phase.MOVE_WAIT;
                        log(e, Outcome.RUNNING, "scene movement started");
                    }
                    case DialogueChoice choice -> {
                        e.selectedOptionId = project(choice, null).selectedId();
                        if (e.selectedOptionId == null) {
                            finish(State.CANCELLED, "no available dialogue option");
                        } else {
                            e.phase = Phase.CONFIRM_WAIT;
                            log(e, Outcome.RUNNING, "awaiting dialogue option");
                        }
                    }
                    case ConfirmChoice ignored -> {
                        e.phase = Phase.CONFIRM_WAIT;
                        log(e, Outcome.RUNNING, "awaiting player choice");
                    }
                    case WaitForConfirm ignored -> {
                        e.phase = Phase.CONFIRM_WAIT;
                        log(e, Outcome.RUNNING, "awaiting confirmation");
                    }
                    case TransferMap ignored -> throw new IllegalStateException("Transfer handled separately");
                }
            } catch (RuntimeException failure) {
                fail(failure);
            }
        }
    }

    private void validateParallelActor(Execution e, Action action) {
        String actor = switch (action) {
            case MoveActor move -> move.actorId();
            case FaceActor face -> face.actorId();
            case PoseActor pose -> pose.actorId();
            case PlayAnimation play -> play.actorId();
            case PlayEffect effect -> effect.actorId();
            case FocusCamera focus -> focus.actorId();
            default -> null;
        };
        if (actor != null && (!e.locks.contains(actor) || !context.positions().containsKey(actor)
            || !context.idle(actor))) {
            throw new IllegalStateException("Parallel actor must be present, locked and idle: " + actor);
        }
    }

    private void completePresentation(Execution e, Action action) {
        if (action instanceof EnvironmentCue cue) {
            e.environment = cue.merge(e.environment);
        } else if (action instanceof PlayAnimation play) {
            e.poses.put(play.actorId(), play.clip().frames().getLast().pose());
        } else if (action instanceof ScreenCue cue) {
            if (cue.kind() == ScreenCueKind.FADE_TO_BLACK) {
                e.blackout = cue.strength();
            } else if (cue.kind() == ScreenCueKind.FADE_FROM_BLACK) {
                e.blackout = 0;
            }
        }
    }

    private void startTrack(Execution e, Track track) {
        track.state = TrackState.RUNNING;
        double duration = switch (track.action) {
            case Wait wait -> wait.seconds();
            case PlayAnimation play -> play.clip().duration();
            case PlayEffect effect -> effect.seconds();
            case ScreenCue cue -> cue.seconds();
            case EnvironmentCue ignored -> 0;
            case PlaySound sound -> {
                context.playSound(sound);
                yield 0;
            }
            case MoveActor move -> {
                context.startSceneStep(move);
                e.poses.remove(move.actorId());
                track.steps = move.steps();
                yield 0;
            }
            case FaceActor face -> {
                context.faceActor(face);
                yield 0;
            }
            case PoseActor pose -> {
                e.poses.put(pose.actorId(), pose.pose());
                yield 0;
            }
            case FocusCamera focus -> {
                e.cameraActor = focus.actorId();
                e.cameraTile = null;
                yield 0;
            }
            case FocusTile focus -> {
                e.cameraTile = focus.tile();
                e.cameraActor = EventMap.PLAYER_ID;
                yield 0;
            }
            default -> throw new IllegalStateException("Invalid parallel action");
        };
        track.duration = duration;
        track.remaining = duration;
        if (!(track.action instanceof MoveActor) && duration == 0) {
            completePresentation(e, track.action);
            track.state = TrackState.DONE;
        }
    }

    /** Finish already reserved grid steps before releasing locks on failure. Never launch another step. */
    private boolean drainParallel(Execution e) {
        if (e.skipParallel) {
            for (var track : e.tracks) {
                completePresentation(e, track.action);
                track.state = TrackState.DONE;
            }
        }
        for (var track : e.tracks) {
            if (e.parallelFailure != null) {
                break;
            }
            try {
                if (track.state == TrackState.DELAY && track.remaining == 0) {
                    startTrack(e, track);
                } else if (track.moving()) {
                    var move = (MoveActor) track.action;
                    if (context.idle(move.actorId())) {
                        if (--track.steps == 0) {
                            track.state = TrackState.DONE;
                        } else {
                            context.startSceneStep(move);
                        }
                    }
                } else if (track.state == TrackState.RUNNING && track.remaining == 0) {
                    completePresentation(e, track.action);
                    track.state = TrackState.DONE;
                }
            } catch (RuntimeException failure) {
                e.parallelFailure = failure;
                e.blackout = 0;
                e.environment = null;
                e.poses.clear();
            }
        }
        if (e.parallelFailure != null) {
            if (e.tracks.stream().anyMatch(track -> track.moving()
                && !context.idle(((MoveActor) track.action).actorId()))) {
                return false;
            }
            fail(e.parallelFailure);
            return true;
        }
        if (e.tracks.stream().anyMatch(track -> track.state != TrackState.DONE)) {
            return false;
        }
        e.tracks = List.of();
        e.skipParallel = false;
        actionSucceeded(e, "parallel group joined");
        return true;
    }

    private void transfer(Execution e, TransferMap action) {
        EventContext.PreparedTransfer prepared;
        try {
            if (!EventMap.PLAYER_ID.equals(e.fact.actorId()) || !context.idle(EventMap.PLAYER_ID)) {
                throw new IllegalStateException("Only idle player may transfer");
            }
            prepared = Objects.requireNonNull(context.prepareTransfer(action));
        } catch (RuntimeException failure) {
            fail(failure);
            return;
        }
        // Commit contract: all fallible preparation is complete. Record old-map outcome first.
        actionSucceeded(e, "prepared transfer to " + action.mapId());
        finish(State.COMPLETED, "transfer completed");
        close("map replaced");
        prepared.commit();
    }

    private void fail(RuntimeException failure) {
        log(active, Outcome.FAILED, failure.getClass().getSimpleName() + ": " + failure.getMessage());
        finish(State.FAILED, "action failed: " + failure.getMessage());
    }

    private void actionSucceeded(Execution e, String detail) {
        log(e, Outcome.SUCCESS, detail);
        e.index++;
        e.phase = Phase.READY;
        e.remaining = 0;
        e.confirmed = false;
    }

    /** Infinite if no active timed action; the coordinator caps its offered slice at this value. */
    public double remainingWait() {
        if (active != null && active.phase == Phase.PARALLEL_WAIT && active.parallelFailure == null) {
            return active.tracks.stream().filter(Track::timed).mapToDouble(t -> t.remaining)
                .min().orElse(Double.POSITIVE_INFINITY);
        }
        return active != null && active.phase == Phase.TIMED_WAIT
            ? active.remaining : Double.POSITIVE_INFINITY;
    }

    /** Charge only the already active timed action; never starts or completes another action. */
    public void advanceWait(double elapsed) {
        if (!Double.isFinite(elapsed) || elapsed < 0) {
            throw new IllegalArgumentException("Invalid elapsed time");
        }
        if (active != null && active.phase == Phase.PARALLEL_WAIT && active.parallelFailure == null) {
            if (elapsed > remainingWait() + 1e-12) {
                throw new IllegalArgumentException("Elapsed time crosses parallel boundary");
            }
            for (var track : active.tracks) {
                if (track.timed()) {
                    track.remaining = Math.max(0, track.remaining - elapsed);
                    if (track.remaining <= 1e-12) {
                        track.remaining = 0;
                    }
                }
            }
        }
        if (active != null && active.phase == Phase.TIMED_WAIT) {
            double tolerance = Math.ulp(active.timedDuration) * 8;
            if (elapsed - active.remaining > tolerance) {
                throw new IllegalArgumentException("Elapsed time crosses WAIT boundary");
            }
            double remaining = active.remaining - elapsed;
            active.remaining = remaining <= tolerance ? 0 : remaining;
        }
    }

    /** One sampled edge can satisfy only an already active confirmation action. */
    public boolean canSkipParallel() {
        return active != null && active.phase == Phase.PARALLEL_WAIT && active.parallelFailure == null
            && active.actions.get(active.index) instanceof Parallel group && group.skippable();
    }

    public boolean confirm() {
        if (canSkipParallel() && !active.skipParallel) {
            active.skipParallel = true;
            return true;
        }
        if (active == null || active.phase != Phase.CONFIRM_WAIT || active.confirmed) {
            return false;
        }
        var choice = dialogueChoice();
        if (choice != null && !revalidateSelection(choice, active)) {
            return false;
        }
        active.confirmed = true;
        return true;
    }

    private void finish(State state, String detail) {
        var e = active;
        e.state = state;
        if (state == State.COMPLETED) {
            switch (e.definition.repeat()) {
                case REPEATABLE -> {}
                case ONCE_PER_MAP_LOAD -> completedPerLoad.add(e.definition.id());
                case ONCE -> progress.markCompleted(new GameProgress.EventKey(map.id(), e.definition.id()));
            }
        }
        log(e, null, detail);
        context.eventFinished(state == State.COMPLETED);
        if (!e.locks.isEmpty()) {
            context.releaseLocks(e.locks);
        }
        e.locks = Set.of();
        e.remaining = 0;
        e.confirmed = false;
        occupiedIds.remove(e.definition.id());
        active = null;
    }

    /** Cancel active and pending work; never consume one-shot eligibility. */
    public void close(String reason) {
        if (closed) {
            return;
        }
        closed = true;
        if (active != null) {
            finish(State.CANCELLED, reason);
        }
        while (!queue.isEmpty()) {
            var e = queue.removeFirst();
            e.state = State.CANCELLED;
            log(e, null, reason);
            occupiedIds.remove(e.definition.id());
        }
        completedPerLoad.clear();
    }

    private void log(Execution e, Outcome outcome, String detail) {
        String type = e.index < e.actions.size()
            ? actionType(e.actions.get(e.index)) : null;
        if (trace.size() == TRACE_LIMIT) {
            trace.removeFirst();
        }
        trace.addLast(new Trace(e.id, e.definition.id(), e.fact, e.state,
            e.index, type, outcome, detail));
    }

    private static String actionType(Action action) {
        return switch (action) {
            case ShowMessage ignored -> "SHOW_MESSAGE";
            case Say ignored -> "SAY";
            case PlayAnimation ignored -> "PLAY_ANIMATION";
            case PlaySound ignored -> "PLAY_SOUND";
            case PlayEffect ignored -> "PLAY_EFFECT";
            case ScreenCue ignored -> "SCREEN_CUE";
            case EnvironmentCue ignored -> "SET_ENVIRONMENT";
            case Parallel ignored -> "PARALLEL";
            case FocusCamera ignored -> "FOCUS_CAMERA";
            case FocusTile ignored -> "FOCUS_TILE";
            case PoseActor ignored -> "POSE";
            case ShowProp ignored -> "SHOW_PROP";
            case StartBattle ignored -> "START_BATTLE";
            case OpenShop ignored -> "OPEN_SHOP";
            case GrantLoot ignored -> "GRANT_LOOT";
            case MoneyChange money -> money.gain() ? "GAIN_MONEY" : "SPEND_MONEY";
            case ItemChange item -> item.gain() ? "GAIN_ITEM" : "TAKE_ITEM";
            case ExperienceGain ignored -> "GAIN_EXP";
            case Recovery ignored -> "RECOVER";
            case AttributeGain ignored -> "GAIN_ATTRIBUTE";
            case LearnSkill ignored -> "LEARN_SKILL";
            case ResourceTransaction ignored -> "RESOURCE_TRANSACTION";
            case SetMapLeader ignored -> "SET_MAP_LEADER";
            case RestoreMapLeader ignored -> "RESTORE_MAP_LEADER";
            case RestParty ignored -> "REST_PARTY";
            case ChangeVariable write -> write.change().op().name();
            case SetFlag ignored -> "SET_FLAG";
            case SetObstacle ignored -> "SET_OBSTACLE";
            case CommitFlags ignored -> "COMMIT_FLAGS";
            case Wait ignored -> "WAIT";
            case WaitForConfirm ignored -> "WAIT_FOR_CONFIRM";
            case SpawnActor ignored -> "SPAWN_ACTOR";
            case EnterCompanion ignored -> "ENTER_COMPANION";
            case DespawnActor ignored -> "DESPAWN_ACTOR";
            case FaceActor ignored -> "FACE";
            case WalkTo ignored -> "MOVE_TO";
            case CrossNpc crossing -> crossing.transition() == null ? "NPC_CROSS" : "NPC_CROSS_COMMIT";
            case MoveActor ignored -> "MOVE";
            case ConfirmChoice ignored -> "CONFIRM";
            case DialogueChoice ignored -> "CHOICE";
            case TransferMap ignored -> "TRANSFER_MAP";
        };
    }
}

