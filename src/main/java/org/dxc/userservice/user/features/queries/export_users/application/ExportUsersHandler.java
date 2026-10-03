package org.dxc.userservice.user.features.queries.export_users.application;

import org.dxc.userservice.shared.application.ports.out.ITeamService;
import org.dxc.userservice.user.features.queries.export_users.application.dto.UserExportRow;
import org.dxc.userservice.user.features.queries.export_users.application.port.in.IExportUsersHandler;
import org.dxc.userservice.user.features.queries.export_users.application.port.out.IExportUsersReadModel;
import org.dxc.userservice.user.features.queries.shared.projections.IUserSummaryProjection;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Handler for the ExportUsers use case.
 *
 * <h3>Orchestration</h3>
 * <ol>
 *   <li>Fetch the requested users' summaries (with roles already attached
 *       by the read model, same as FilterUsers).</li>
 *   <li>Resolve each DISTINCT team ID to a human-readable name via
 *       {@link ITeamService} — one call per distinct team, not per user, so
 *       a large selection spanning few teams stays cheap. Best-effort: if
 *       org-service is unreachable or a team was deleted, the row's
 *       {@code teamName} is left {@code null} rather than failing the
 *       whole export (mirrors {@code ITeamService}'s own null-safe contract).</li>
 *   <li>Map to {@link UserExportRow}, preserving the caller's selection
 *       order; IDs that no longer resolve to a user (deleted mid-flight)
 *       are silently skipped — best-effort, matching {@code BulkDeleteUsersHandler}.</li>
 * </ol>
 *
 * <p>Row-count limiting (protecting against an unbounded "select all" export)
 * is enforced by the controller, not here — same split of responsibility as
 * {@code ImportUsersController}'s row-count guard.
 */
public class ExportUsersHandler implements IExportUsersHandler {

    private static final Logger log = LoggerFactory.getLogger(ExportUsersHandler.class);

    private final IExportUsersReadModel readModel;
    private final ITeamService          teamService;

    public ExportUsersHandler(IExportUsersReadModel readModel, ITeamService teamService) {
        this.readModel   = readModel;
        this.teamService = teamService;
    }

    @Override
    public List<UserExportRow> handle(ExportUsersQuery query) {
        if (query.userIds() == null || query.userIds().isEmpty())
            return List.of();

        log.info("Exporting {} user(s)", query.userIds().size());

        List<IUserSummaryProjection> summaries = readModel.findByIds(query.userIds());
        Map<UUID, IUserSummaryProjection> byId = new HashMap<>();
        for (IUserSummaryProjection summary : summaries)
            byId.put(summary.getId(), summary);

        Map<UUID, String> teamNameById = resolveTeamNames(summaries);

        List<UserExportRow> rows = new ArrayList<>();
        for (UUID id : query.userIds()) {
            IUserSummaryProjection summary = byId.get(id);
            if (summary == null) {
                log.debug("User [{}] no longer exists — skipped in export.", id);
                continue;
            }
            rows.add(new UserExportRow(
                    summary.getId(),
                    summary.getFirstName(),
                    summary.getLastName(),
                    summary.getEmail(),
                    summary.getPhone(),
                    summary.getStatus(),
                    teamNameById.get(summary.getTeamId()),
                    summary.getRoles()
            ));
        }

        log.info("Export done — requested={}, exported={}", query.userIds().size(), rows.size());
        return rows;
    }

    private Map<UUID, String> resolveTeamNames(List<IUserSummaryProjection> summaries) {
        Map<UUID, String> teamNameById = new HashMap<>();
        summaries.stream()
                .map(IUserSummaryProjection::getTeamId)
                .filter(Objects::nonNull)
                .distinct()
                .forEach(teamId -> teamService.getTeamHierarchy(teamId.toString())
                        .ifPresent(hierarchy -> teamNameById.put(teamId, hierarchy.teamName())));
        return teamNameById;
    }
}
