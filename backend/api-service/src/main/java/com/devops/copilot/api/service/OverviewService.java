package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.OverviewResponse;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class OverviewService {

    public OverviewResponse getOverview() {
        return new OverviewResponse(
                "98.4%",
                12,
                "94.1%",
                3,
                List.of(
                        "AI found missing config in latest deployment.",
                        "Kubernetes health scan detected 2 restarting pods.",
                        "Pipeline review flagged slower integration stage."));
    }
}
