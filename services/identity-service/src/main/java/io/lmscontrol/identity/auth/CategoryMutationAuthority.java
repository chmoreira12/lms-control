package io.lmscontrol.identity.auth;

import tools.jackson.databind.JsonNode;

/** Fixed Moodle category operation; authority handles never cross the Identity boundary. */
@FunctionalInterface
public interface CategoryMutationAuthority {
    JsonNode operation(RedeemedActor actor, String field, String value);
}
