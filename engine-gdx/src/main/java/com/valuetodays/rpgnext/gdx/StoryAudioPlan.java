package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord;
import com.valuetodays.rpgnext.core.content.GameSession.Mode;
import com.valuetodays.rpgnext.core.content.SceneEnvironment;

/** Presentation routing independent of any sound device. */
final class StoryAudioPlan {
    enum Track { TITLE, VILLAGE, TRAIL, TEMPLE, BATTLE, ENDING }
    enum Cue { SELECT, CONFIRM, TRANSFER, HIT, SKILL, HEAL, ITEM, GUARD, POISON, THUNDER, VICTORY, DEFEAT }

    private StoryAudioPlan() {}

    static Track track(Mode mode, StoryArtPlan.Theme theme) {
        return switch (mode) {
            case TITLE -> Track.TITLE;
            case BATTLE -> Track.BATTLE;
            case ENDING -> Track.ENDING;
            case EXPLORING, PAUSED, INVENTORY, SHOP -> switch (theme) {
                case VILLAGE -> Track.VILLAGE;
                case TRAIL -> Track.TRAIL;
                case COURTYARD, SHRINE -> Track.TEMPLE;
            };
        };
    }

    record Route(Track fallback, String music, String ambience, float ambienceVolume) {}

    static Route route(Mode mode, StoryArtPlan.Theme theme, SceneEnvironment.State environment) {
        Track fallback = track(mode, theme);
        if (mode == Mode.TITLE || mode == Mode.BATTLE || mode == Mode.ENDING || environment == null) {
            return new Route(fallback, SceneEnvironment.AUTO, SceneEnvironment.AUTO, 0);
        }
        float volume = switch (environment.ambience()) {
            case SceneEnvironment.AUTO -> rainVolume(mode, environment);
            case SceneEnvironment.SILENT -> 0;
            default -> .35f;
        };
        return new Route(fallback, environment.music(), environment.ambience(), volume);
    }

    /** Rain is a separate ambience layer, not a replacement for scene music. */
    static float rainVolume(Mode mode, SceneEnvironment.State environment) {
        if (mode == Mode.TITLE || mode == Mode.BATTLE || mode == Mode.ENDING || environment == null) {
            return 0;
        }
        float outdoor = switch (environment.weather()) {
            case CLEAR -> 0f;
            case LIGHT_RAIN -> .24f;
            case RAIN -> .48f;
        };
        return environment.outdoors() ? outdoor : outdoor * .35f;
    }

    static Cue impact(ActionRecord action) {
        return switch (action.outcome()) {
            case ATTACK -> Cue.HIT;
            case SKILL -> action.skillEffect() == com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.HEAL
                || action.skillEffect() == com.valuetodays.rpgnext.core.battle.SkillDefinition.Effect.REVIVE
                || action.skillEffect() == null && "heal".equals(action.detail()) ? Cue.HEAL : Cue.SKILL;
            case ITEM -> Cue.ITEM;
            case DEFEND -> Cue.GUARD;
            case POISON -> Cue.POISON;
            case SKIPPED, WAIT, STATUS_EXPIRED, ESCAPE_SUCCEEDED, ESCAPE_FAILED -> null;
        };
    }
}
