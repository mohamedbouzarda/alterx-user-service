package org.dxc.userservice.shared.query.dtos;

import java.time.Instant;
import java.util.UUID;

public record TeamResponse(UUID id, String name, UUID departmentId, Instant createdAt) {}
