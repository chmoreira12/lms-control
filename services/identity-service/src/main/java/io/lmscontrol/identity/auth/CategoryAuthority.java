package io.lmscontrol.identity.auth;

import tools.jackson.databind.JsonNode;

/** Narrow delegated read; the Moodle handle never leaves Identity. */
@FunctionalInterface
public interface CategoryAuthority {
    JsonNode page(RedeemedActor actor, long after);
}
