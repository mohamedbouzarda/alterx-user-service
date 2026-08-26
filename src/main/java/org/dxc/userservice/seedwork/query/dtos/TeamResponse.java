package org.dxc.userservice.seedwork.query.dtos;

import java.time.Instant;
import java.util.UUID;

public record TeamResponse(UUID id, String name, UUID departmentId, Instant createdAt) {}
