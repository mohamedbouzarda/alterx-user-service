package org.dxc.userservice.user.features.queries.get_user_by_email.application;

/**
 * Query carrying the email address of the user to retrieve.
 *
 * @param email the raw email string from the request parameter
 */
public record GetUserByEmailQuery(String email) {}