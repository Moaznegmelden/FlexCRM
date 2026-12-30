package com.flexcrm.backend.dashboard;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public record DashboardOverviewResponse(
        Long leadsTotal,
        Long newLeadsLast30Days,
        Long newLeadsPrevious30Days,
        List<MonthlyLeadCount> leadsByMonth,
        List<LeadSourceCount> leadsBySource,
        Long contactsTotal,
        Long companiesTotal,
        Long openDealsTotal,
        List<PipelineStageTotal> pipeline,
        List<ForecastPeriodTotal> forecastByCloseMonth,
        ForecastPeriodTotal overdueDeals,
        Long openDealsWithoutExpectedCloseDate
) {
    public record MonthlyLeadCount(String month, long total) { }
    public record LeadSourceCount(String source, long total) { }
    public record PipelineStageTotal(UUID stageId, String stageName, int probability,
                                     long openDealCount, List<CurrencyAmount> amounts) { }
    public record CurrencyAmount(String currency, BigDecimal openAmount, BigDecimal weightedForecast) { }
    public record ForecastPeriodTotal(String period, long openDealCount, List<CurrencyAmount> amounts) { }
}
