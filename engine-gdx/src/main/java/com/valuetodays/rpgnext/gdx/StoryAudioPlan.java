package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord;
import com.valuetodays.rpgnext.core.content.GameSession.Mode;

/** Presentation routing independent of any sound device. */
final class StoryAudioPlan {
    enum Track { TITLE, VILLAGE, TRAIL, TEMPLE, BATTLE, ENDING }
    enum Cue { SELECT, CONFIRM, TRANSFER, HIT, SKILL, HEAL, ITEM, GUARD, POISON, VICTORY, DEFEAT }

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

    static Cue impact(ActionRecord action) {
        return switch (action.outcome()) {
            case ATTACK -> Cue.HIT;
            case SKILL -> "heal".equals(action.detail()) ? Cue.HEAL : Cue.SKILL;
            case ITEM -> Cue.ITEM;
            case DEFEND -> Cue.GUARD;
            case POISON -> Cue.POISON;
            case SKIPPED, WAIT -> null;
        };
    }
}
