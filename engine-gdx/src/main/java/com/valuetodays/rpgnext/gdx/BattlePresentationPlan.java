package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine.ActionRecord;
import com.valuetodays.rpgnext.core.battle.BattleEngine.Outcome;
import com.valuetodays.rpgnext.core.content.ContentPack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;

/** Presentation only: durations and cues cannot affect an already resolved action. */
final class BattlePresentationPlan {
    enum Motion { LUNGE, STATIONARY }
    enum Cue { DEFAULT, SILENT, HIT, SKILL, HEAL }
    record Profile(int windupMs, int travelMs, int recoveryMs, Motion motion, Cue cue,
                   String windupEffect, String travelEffect, String impactEffect) {
        Profile(int windupMs, int travelMs, int recoveryMs, Motion motion, Cue cue) {
            this(windupMs, travelMs, recoveryMs, motion, cue, null, null, null);
        }
        Profile {
            Objects.requireNonNull(motion);
            Objects.requireNonNull(cue);
            if (windupMs < 1 || windupMs > 5000 || travelMs < 0 || travelMs > 5000
                || recoveryMs < 1 || recoveryMs > 5000 || travelMs == 0 && travelEffect != null) {
                throw new IllegalArgumentException("Invalid battle presentation duration");
            }
        }
        double windup() { return windupMs / 1000.0; }
        double impact() { return (windupMs + travelMs) / 1000.0; }
        double duration() { return (windupMs + travelMs + recoveryMs) / 1000.0; }
    }

    private static final Profile LEGACY = new Profile(320, 0, 400, Motion.LUNGE, Cue.DEFAULT);
    static final BattlePresentationPlan DEFAULT = new BattlePresentationPlan(Map.of());
    private final Map<String, Profile> skills;

    BattlePresentationPlan(Map<String, Profile> skills) {
        this.skills = Map.copyOf(skills);
    }

    static BattlePresentationPlan parse(Properties p, ContentPack content, Map<String, BattleEffectAssets.Clip> clips) {
        var known = new HashSet<String>();
        content.battle().heroGrowth().levels().forEach(l -> l.learn().forEach(s -> known.add(s.id())));
        content.battle().companions().forEach(c -> c.growth().levels()
            .forEach(l -> l.learn().forEach(s -> known.add(s.id()))));
        content.battle().encounters().values().forEach(e -> e.enemies()
            .forEach(a -> a.skills().forEach(s -> known.add(s.id()))));
        var profiles = new HashMap<String, Profile>();
        // Any remaining unknown or incomplete profile keys are rejected by the caller's strict art validation.
        for (String id : known) {
            String prefix = "battleSkill." + id + ".";
            if (p.stringPropertyNames().stream().noneMatch(k -> k.startsWith(prefix))) {
                continue;
            }
            profiles.put(id, new Profile(
                Integer.parseInt(take(p, prefix + "windupMs")),
                Integer.parseInt(take(p, prefix + "travelMs")),
                Integer.parseInt(take(p, prefix + "recoveryMs")),
                Motion.valueOf(take(p, prefix + "motion")),
                Cue.valueOf(take(p, prefix + "cue")),
                effect(p, prefix + "windupEffect", clips), effect(p, prefix + "travelEffect", clips),
                effect(p, prefix + "impactEffect", clips)));
        }
        return new BattlePresentationPlan(profiles);
    }

    private static String effect(Properties p, String key, Map<String, BattleEffectAssets.Clip> clips) {
        Object value = p.remove(key);
        if (value == null) {
            return null;
        }
        String id = value.toString();
        if (!clips.containsKey(id)) {
            throw new IllegalArgumentException("Unknown battle effect: " + id);
        }
        return id;
    }

    private static String take(Properties p, String key) {
        Object value = p.remove(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing battle presentation key: " + key);
        }
        return value.toString();
    }

    Profile profile(ActionRecord action) {
        if (action.outcome() != Outcome.SKILL || action.skillId() == null) {
            return LEGACY;
        }
        return skills.getOrDefault(action.skillId(), LEGACY);
    }

    StoryAudioPlan.Cue impactCue(ActionRecord action) {
        return switch (profile(action).cue()) {
            case DEFAULT -> StoryAudioPlan.impact(action);
            case SILENT -> null;
            case HIT -> StoryAudioPlan.Cue.HIT;
            case SKILL -> StoryAudioPlan.Cue.SKILL;
            case HEAL -> StoryAudioPlan.Cue.HEAL;
        };
    }
}
