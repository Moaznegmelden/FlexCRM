package com.flexcrm.backend.lead;

import com.flexcrm.backend.lead.dto.DisqualifyLeadRequest;
import com.flexcrm.backend.security.FlexCrmPrincipal;
import com.flexcrm.backend.tenant.entity.Tenant;
import com.flexcrm.backend.tenant.repository.TenantRepository;
import com.flexcrm.backend.user.User;
import com.flexcrm.backend.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeadWorkflowServiceTest {

    @Mock private LeadWorkCycleRepository cycleRepository;
    @Mock private LeadActivityRepository activityRepository;
    @Mock private LeadRepository leadRepository;
    @Mock private com.flexcrm.backend.campaign.CrmCampaignRepository campaignRepository;
    @Mock private TenantRepository tenantRepository;
    @Mock private UserRepository userRepository;

    private LeadWorkflowService service;

    @BeforeEach
    void setUp() {
        service = new LeadWorkflowService(cycleRepository, activityRepository, leadRepository,
                campaignRepository, tenantRepository, userRepository);
    }

    @Test
    void shouldDisqualifyActiveLeadAndKeepReasonInItsTimeline() {
        UUID tenantId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID cycleId = UUID.randomUUID();
        FlexCrmPrincipal principal = principal(userId, tenantId, List.of("leads.update"));
        LeadWorkCycle cycle = mock(LeadWorkCycle.class);
        Lead lead = mock(Lead.class);
        Tenant tenant = mock(Tenant.class);
        User user = mock(User.class);
        when(cycleRepository.findByIdAndTenant_Id(cycleId, tenantId)).thenReturn(Optional.of(cycle));
        when(cycle.getStatus()).thenReturn(LeadWorkStatus.ACTIVE);
        when(cycle.getLead()).thenReturn(lead);
        when(cycle.getTenant()).thenReturn(tenant);
        when(lead.getConvertedContact()).thenReturn(null);
        when(lead.getQueueBucket()).thenReturn(LeadQueueBucket.COLD_CALLS);
        when(userRepository.getReferenceById(userId)).thenReturn(user);

        service.disqualify(principal, cycleId, new DisqualifyLeadRequest("Outside our target market"));

        verify(lead).setQueueBucket(LeadQueueBucket.DISQUALIFIED);
        verify(cycle).setStatus(LeadWorkStatus.COMPLETED);
        verify(cycle).setOutcome(LeadCycleOutcome.DISQUALIFIED);
        verify(cycle).setCompletedBy(user);
        ArgumentCaptor<LeadActivity> activityCaptor = ArgumentCaptor.forClass(LeadActivity.class);
        verify(activityRepository).save(activityCaptor.capture());
        assertEquals(LeadActivityType.OUTCOME, activityCaptor.getValue().getActivityType());
        assertEquals("DISQUALIFIED", activityCaptor.getValue().getResult());
        assertEquals("Outside our target market", activityCaptor.getValue().getFeedback());
    }

    @Test
    void shouldRequireLeadUpdatePermissionBeforeDisqualifying() {
        FlexCrmPrincipal principal = principal(UUID.randomUUID(), UUID.randomUUID(), List.of("leads.read"));

        assertThrows(AccessDeniedException.class, () -> service.disqualify(
                principal, UUID.randomUUID(), new DisqualifyLeadRequest("Duplicate record")));

        verifyNoInteractions(cycleRepository, activityRepository, leadRepository, userRepository);
    }

    @Test
    void shouldNotDisqualifyACompletedCycle() {
        UUID tenantId = UUID.randomUUID();
        UUID cycleId = UUID.randomUUID();
        LeadWorkCycle cycle = mock(LeadWorkCycle.class);
        when(cycleRepository.findByIdAndTenant_Id(cycleId, tenantId)).thenReturn(Optional.of(cycle));
        when(cycle.getStatus()).thenReturn(LeadWorkStatus.COMPLETED);

        assertThrows(IllegalArgumentException.class, () -> service.disqualify(
                principal(UUID.randomUUID(), tenantId, List.of("leads.update")), cycleId,
                new DisqualifyLeadRequest("Already closed")));

        verify(cycle, never()).setOutcome(LeadCycleOutcome.DISQUALIFIED);
        verifyNoInteractions(activityRepository);
    }

    private FlexCrmPrincipal principal(UUID userId, UUID tenantId, List<String> permissions) {
        return new FlexCrmPrincipal("TENANT", userId, tenantId, "test", "Test", "Test", "User",
                "test@example.com", List.of(), List.of(), permissions);
    }
}
