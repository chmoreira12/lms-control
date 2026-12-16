package io.lmscontrol.academic.integration.moodle;

/** Minimal site metadata; do not retain the upstream user profile or response body. */
public record MoodleSiteInfo(String siteName, String siteUrl) {
}
