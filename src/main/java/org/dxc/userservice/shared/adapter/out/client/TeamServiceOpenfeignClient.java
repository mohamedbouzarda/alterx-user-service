package org.dxc.userservice.shared.adapter.out.client;

import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.dxc.userservice.shared.query.dtos.TeamResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "org-service", url = "${feign.clients.org-service.url}")
public interface TeamServiceOpenfeignClient {

    @GetMapping("/api/v1/teams/{teamId}")
    TeamResponse getTeamById(@PathVariable("teamId") String teamId);

    @GetMapping("/internal/api/v1/teams/by-ids")
    List<TeamResponse> getTeamsByIds(@RequestParam("ids") List<String> ids);

    @GetMapping("/api/v1/teams/{teamId}/hierarchy")
    TeamHierarchyResponse getTeamHierarchy(@PathVariable("teamId") String teamId);
}
