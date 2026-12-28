package com.valuetodays.rpgnext.core;

/** Request outcomes and one-shot completion outcome; SUCCESS means arrival only. */
public enum MovementResult {
    ACCEPTED, SUCCESS, OUT_OF_BOUNDS, STATIC_BLOCKED, ENTITY_BLOCKED,
    RESERVED_BLOCKED, ALREADY_MOVING, DYNAMIC_BLOCKED
}
