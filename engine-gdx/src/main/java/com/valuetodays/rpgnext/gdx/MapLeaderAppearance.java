package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.content.GameSession;
import com.valuetodays.rpgnext.core.event.EventMap;

/** Selects only the visual identity at the unchanged map control entity. */
record MapLeaderAppearance(String spriteActor, String name) {
    static MapLeaderAppearance resolve(StoryArtPlan art, GameSession session) {
        String identity = session.mapLeaderIdentity().orElseThrow();
        String name = session.characterByIdentity(identity).orElseThrow().growth().name();
        return resolve(art, identity, name);
    }

    static MapLeaderAppearance resolve(StoryArtPlan art, String identity, String name) {
        // Retain local player-slot overrides for the original leader; other leaders use their own identity.
        String actor = identity.equals(art.identityForActor(EventMap.PLAYER_ID)) ? EventMap.PLAYER_ID : identity;
        return new MapLeaderAppearance(actor, name);
    }
}
