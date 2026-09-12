package org.dxc.userservice.shared.adapter.out.client;

import org.dxc.userservice.shared.query.dtos.TeamHierarchyResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "org-service", url = "${feign.clients.org-service.url}")
public interface TeamServiceOpenfeignClient {

    @GetMapping("/api/v1/teams/{teamId}/hierarchy")
    TeamHierarchyResponse getTeamHierarchy(@PathVariable("teamId") String teamId);
}
