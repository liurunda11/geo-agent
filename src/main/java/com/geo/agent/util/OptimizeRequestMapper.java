package com.geo.agent.util;

import com.geo.agent.dto.request.OptimizeRequestDTO;
import com.geo.agent.model.AnalysisReport;

/**
 * Maps optimize request DTO to domain report model.
 */
public final class OptimizeRequestMapper {

    private OptimizeRequestMapper() {
    }

    public static AnalysisReport toAnalysisReport(OptimizeRequestDTO request) {
        AnalysisReport report = new AnalysisReport();
        report.setSessionId(request.getSessionId());
        report.setOverallScore(request.getReport().getOverallScore());
        report.setKeyProblems(request.getReport().getKeyProblems());
        report.setQuickWins(request.getReport().getQuickWins());
        return report;
    }
}
