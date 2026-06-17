package org.dxc.userservice.user.features.commands.send_account_action_email.application;

import org.dxc.userservice.user.domain.valueobjects.ExternalAuthId;

public record SendAccountSetupEmailCommand(ExternalAuthId externalAuthId) {}
