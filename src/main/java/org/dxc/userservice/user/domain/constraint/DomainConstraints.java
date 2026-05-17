package org.dxc.userservice.user.domain.constraint;

/**
 * Centralizes all domain-level validation constraints for the User bounded context.
 *
 * <p>These constants are the single source of truth for length limits and
 * validation messages. They are shared between:
 * <ul>
 *   <li>Value Objects (domain validation)</li>
 *   <li>Request DTOs ({@code @Size} annotations at the web layer)</li>
 *   <li>JPA entities ({@code length} attribute on {@code @Column})</li>
 *   <li>Flyway SQL migrations (VARCHAR lengths)</li>
 * </ul>
 *
 * <p>Never hardcode a length or message string anywhere else.
 * Changing a constraint here propagates automatically to all layers.
 */
public final class DomainConstraints {

    private DomainConstraints() { /* constants class */ }

    // ── First Name ────────────────────────────────────────────────────────────
    public static final int FIRST_NAME_MAX_LENGTH = 100;
    public static final String FIRST_NAME_BLANK_MESSAGE =
            "First name must not be blank.";
    public static final String FIRST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE =
            "First name must not exceed " + FIRST_NAME_MAX_LENGTH + " characters.";

    // ── Last Name ─────────────────────────────────────────────────────────────
    public static final int LAST_NAME_MAX_LENGTH = 100;
    public static final String LAST_NAME_BLANK_MESSAGE =
            "Last name must not be blank.";
    public static final String LAST_NAME_MAX_LENGTH_EXCEEDED_MESSAGE =
            "Last name must not exceed " + LAST_NAME_MAX_LENGTH + " characters.";

    // ── Email ─────────────────────────────────────────────────────────────────
    public static final int EMAIL_MAX_LENGTH = 255;
    public static final String EMAIL_BLANK_MESSAGE =
            "Email must not be blank.";
    public static final String EMAIL_INVALID_FORMAT_MESSAGE =
            "Email format is invalid.";
    public static final String EMAIL_MAX_LENGTH_EXCEEDED_MESSAGE =
            "Email must not exceed " + EMAIL_MAX_LENGTH + " characters.";

    // ── Phone Number ──────────────────────────────────────────────────────────
    public static final int PHONE_MAX_LENGTH = 20;
    public static final String PHONE_BLANK_MESSAGE =
            "Phone number must not be blank.";
    public static final String PHONE_INVALID_FORMAT_MESSAGE =
            "Phone number format is invalid. Expected E.164 format (e.g. +212600000000).";
    public static final String PHONE_MAX_LENGTH_EXCEEDED_MESSAGE =
            "Phone number must not exceed " + PHONE_MAX_LENGTH + " characters.";

    // ── Birthday ──────────────────────────────────────────────────────────────
    public static final int MINIMUM_AGE_YEARS = 18;
    public static final String BIRTHDAY_NULL_MESSAGE =
            "Birthday must not be null.";
    public static final String BIRTHDAY_FUTURE_MESSAGE =
            "Birthday must be in the past.";
    public static final String BIRTHDAY_MINIMUM_AGE_MESSAGE =
            "User must be at least " + MINIMUM_AGE_YEARS + " years old.";
}