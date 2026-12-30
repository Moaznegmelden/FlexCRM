package com.flexcrm.backend.dashboard;

import com.flexcrm.backend.crm.company.CrmCompanyRepository;
import com.flexcrm.backend.crm.contact.CrmContactRepository;
import com.flexcrm.backend.crm.deal.CrmDealRepository;
import com.flexcrm.backend.crm.deal.DealPipelineStage;
import com.flexcrm.backend.crm.deal.DealPipelineStageRepository;
import com.flexcrm.backend.crm.deal.DealStatus;
import com.flexcrm.backend.lead.LeadRepository;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

@Service
public class DashboardOverviewService {

    private final LeadRepository leadRepository;
    private final CrmContactRepository contactRepository;
    private final CrmCompanyRepository companyRepository;
    private final CrmDealRepository dealRepository;
    private final DealPipelineStageRepository stageRepository;
    private final Clock clock = Clock.systemUTC();

    public DashboardOverviewService(LeadRepository leadRepository,
                                    CrmContactRepository contactRepository,
                                    CrmCompanyRepository companyRepository,
                                    CrmDealRepository dealRepository,
                                    DealPipelineStageRepository stageRepository) {
        this.leadRepository = leadRepository;
        this.contactRepository = contactRepository;
        this.companyRepository = companyRepository;
        this.dealRepository = dealRepository;
        this.stageRepository = stageRepository;
    }

    @Transactional(readOnly = true)
    public DashboardOverviewResponse getFor(FlexCrmPrincipal principal) {
        boolean canReadLeads = principal.permissions().contains("leads.read");
        Long leadsTotal = canReadLeads ? leadRepository.countByTenant_Id(principal.tenantId()) : null;
        Long contactsTotal = principal.permissions().contains("contacts.read")
                ? contactRepository.countByTenant_Id(principal.tenantId()) : null;
        Long companiesTotal = principal.permissions().contains("companies.read")
                ? companyRepository.countByTenant_Id(principal.tenantId()) : null;
        Long openDealsTotal = principal.permissions().contains("deals.read")
                ? dealRepository.countByTenant_IdAndStatus(principal.tenantId(), DealStatus.OPEN) : null;

        boolean canReadPipeline = canReadPipeline(principal);
        List<DashboardOverviewResponse.PipelineStageTotal> pipeline = canReadPipeline
                ? getPipeline(principal.tenantId()) : List.of();
        LocalDate today = LocalDate.now(clock);
        List<DashboardOverviewResponse.ForecastPeriodTotal> forecastByCloseMonth = canReadPipeline
                ? getForecastByCloseMonth(principal.tenantId(), today) : List.of();
        DashboardOverviewResponse.ForecastPeriodTotal overdueDeals = canReadPipeline
                ? getOverdueDeals(principal.tenantId(), today) : null;
        Long openDealsWithoutExpectedCloseDate = canReadPipeline
                ? dealRepository.countByTenant_IdAndStatusAndExpectedCloseDateIsNull(principal.tenantId(), DealStatus.OPEN)
                : null;

        boolean canReadReports = principal.permissions().stream()
                .anyMatch(permission -> permission.startsWith("reports."));
        if (!canReadLeads || !canReadReports) {
            return new DashboardOverviewResponse(leadsTotal, null, null, List.of(), List.of(),
                    contactsTotal, companiesTotal, openDealsTotal, pipeline, forecastByCloseMonth,
                    overdueDeals, openDealsWithoutExpectedCloseDate);
        }

        LocalDateTime now = LocalDateTime.now(clock);
        LocalDateTime last30Days = now.minusDays(30);
        LocalDateTime previous30Days = now.minusDays(60);
        long currentPeriod = leadRepository.countCreatedBetween(
                principal.tenantId(), last30Days, now.plusNanos(1));
        long previousPeriod = leadRepository.countCreatedBetween(
                principal.tenantId(), previous30Days, last30Days);

        YearMonth currentMonth = YearMonth.from(now);
        LocalDateTime firstMonth = currentMonth.minusMonths(5).atDay(1).atStartOfDay();
        Map<YearMonth, Long> monthlyTotals = new HashMap<>();
        for (Object[] row : leadRepository.countByTenantAndMonthSince(principal.tenantId(), firstMonth)) {
            monthlyTotals.put(YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue()),
                    ((Number) row[2]).longValue());
        }
        List<DashboardOverviewResponse.MonthlyLeadCount> leadsByMonth =
                java.util.stream.IntStream.rangeClosed(0, 5)
                        .mapToObj(offset -> currentMonth.minusMonths(5 - offset))
                        .map(month -> new DashboardOverviewResponse.MonthlyLeadCount(
                                month.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                                monthlyTotals.getOrDefault(month, 0L)))
                        .toList();
        List<DashboardOverviewResponse.LeadSourceCount> leadsBySource =
                leadRepository.countByTenantAndSource(principal.tenantId()).stream()
                        .map(row -> new DashboardOverviewResponse.LeadSourceCount(
                                String.valueOf(row[0]), ((Number) row[1]).longValue()))
                        .toList();

        return new DashboardOverviewResponse(leadsTotal, currentPeriod, previousPeriod,
                leadsByMonth, leadsBySource, contactsTotal, companiesTotal, openDealsTotal, pipeline,
                forecastByCloseMonth, overdueDeals, openDealsWithoutExpectedCloseDate);
    }

    private List<DashboardOverviewResponse.PipelineStageTotal> getPipeline(UUID tenantId) {
        Map<UUID, PipelineAccumulator> stages = new LinkedHashMap<>();
        for (DealPipelineStage stage : stageRepository.findAllByTenant_IdAndActiveTrueOrderBySortOrderAsc(tenantId)) {
            stages.put(stage.getId(), new PipelineAccumulator(stage.getId(), stage.getLabel(), stage.getProbability()));
        }
        if (stages.isEmpty()) return List.of();

        for (Object[] row : dealRepository.summarizeOpenPipeline(tenantId, DealStatus.OPEN)) {
            UUID stageId = (UUID) row[0];
            PipelineAccumulator stage = stages.get(stageId);
            if (stage == null) continue;
            stage.add((String) row[3], ((Number) row[4]).longValue(), (BigDecimal) row[5]);
        }

        return stages.values().stream().map(PipelineAccumulator::toResponse).toList();
    }

    private List<DashboardOverviewResponse.ForecastPeriodTotal> getForecastByCloseMonth(UUID tenantId,
                                                                                       LocalDate today) {
        Map<YearMonth, ForecastAccumulator> periods = new TreeMap<>();
        for (Object[] row : dealRepository.summarizeOpenPipelineByCloseMonth(tenantId, today)) {
            YearMonth month = YearMonth.of(((Number) row[0]).intValue(), ((Number) row[1]).intValue());
            ForecastAccumulator period = periods.computeIfAbsent(month, value -> new ForecastAccumulator(
                    value.getMonth().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + value.getYear()));
            period.add((String) row[3], ((Number) row[4]).longValue(), (BigDecimal) row[5],
                    ((Number) row[2]).intValue());
        }
        return periods.values().stream().map(ForecastAccumulator::toResponse).toList();
    }

    private DashboardOverviewResponse.ForecastPeriodTotal getOverdueDeals(UUID tenantId, LocalDate today) {
        ForecastAccumulator overdue = new ForecastAccumulator("Past expected close date");
        for (Object[] row : dealRepository.summarizeOverdueOpenDeals(tenantId, today)) {
            overdue.add((String) row[1], ((Number) row[2]).longValue(), (BigDecimal) row[3],
                    ((Number) row[0]).intValue());
        }
        return overdue.toResponse();
    }

    private boolean canReadPipeline(FlexCrmPrincipal principal) {
        return principal.permissions().contains("pipelines.read")
                || principal.permissions().contains("pipelines.manage");
    }

    private static final class PipelineAccumulator {
        private final UUID stageId;
        private final String name;
        private final int probability;
        private long dealCount;
        private final Map<String, BigDecimal> amounts = new LinkedHashMap<>();

        private PipelineAccumulator(UUID stageId, String name, int probability) {
            this.stageId = stageId;
            this.name = name;
            this.probability = probability;
        }

        private void add(String currency, long count, BigDecimal amount) {
            dealCount += count;
            if (amount != null) amounts.merge(currency, amount, BigDecimal::add);
        }

        private DashboardOverviewResponse.PipelineStageTotal toResponse() {
            List<DashboardOverviewResponse.CurrencyAmount> currencyAmounts = new ArrayList<>();
            amounts.forEach((currency, amount) -> currencyAmounts.add(
                    new DashboardOverviewResponse.CurrencyAmount(currency, amount,
                            amount.multiply(BigDecimal.valueOf(probability))
                                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP))));
            return new DashboardOverviewResponse.PipelineStageTotal(stageId, name, probability,
                    dealCount, currencyAmounts);
        }
    }

    private static final class ForecastAccumulator {
        private final String period;
        private long dealCount;
        private final Map<String, ForecastCurrencyAccumulator> amounts = new LinkedHashMap<>();

        private ForecastAccumulator(String period) { this.period = period; }

        private void add(String currency, long count, BigDecimal amount, int probability) {
            dealCount += count;
            if (amount != null) {
                amounts.computeIfAbsent(currency, ignored -> new ForecastCurrencyAccumulator())
                        .add(amount, probability);
            }
        }

        private DashboardOverviewResponse.ForecastPeriodTotal toResponse() {
            List<DashboardOverviewResponse.CurrencyAmount> currencyAmounts = new ArrayList<>();
            amounts.forEach((currency, amount) -> currencyAmounts.add(new DashboardOverviewResponse.CurrencyAmount(
                    currency, amount.openAmount, amount.weightedForecast)));
            return new DashboardOverviewResponse.ForecastPeriodTotal(period, dealCount, currencyAmounts);
        }
    }

    private static final class ForecastCurrencyAccumulator {
        private BigDecimal openAmount = BigDecimal.ZERO;
        private BigDecimal weightedForecast = BigDecimal.ZERO;

        private void add(BigDecimal amount, int probability) {
            openAmount = openAmount.add(amount);
            weightedForecast = weightedForecast.add(amount.multiply(BigDecimal.valueOf(probability))
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP));
        }
    }
}
