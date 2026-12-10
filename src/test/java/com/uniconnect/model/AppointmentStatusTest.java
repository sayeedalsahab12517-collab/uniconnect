package com.uniconnect.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AppointmentStatusTest {
    @Test
    void pendingCanBeDecidedOrCancelled() {
        Set<AppointmentStatus> allowed = EnumSet.of(AppointmentStatus.APPROVED, AppointmentStatus.REJECTED,
                AppointmentStatus.RESCHEDULE_PROPOSED, AppointmentStatus.CANCELLED);
        for (AppointmentStatus target : AppointmentStatus.values()) {
            assertEquals(allowed.contains(target), AppointmentStatus.PENDING.canTransitionTo(target), target.name());
        }
    }

    @Test
    void rejectedCannotBecomeApproved() {
        assertFalse(AppointmentStatus.REJECTED.canTransitionTo(AppointmentStatus.APPROVED));
    }

    @Test
    void finalStatesHaveNoWayOut() {
        for (AppointmentStatus finalState : EnumSet.of(AppointmentStatus.REJECTED, AppointmentStatus.CANCELLED,
                AppointmentStatus.COMPLETED)) {
            assertTrue(finalState.isFinal());
            for (AppointmentStatus target : AppointmentStatus.values()) {
                assertFalse(finalState.canTransitionTo(target), finalState + " -> " + target);
            }
        }
    }

    @Test
    void approvedCanBeCancelledOrCompleted() {
        assertTrue(AppointmentStatus.APPROVED.canTransitionTo(AppointmentStatus.CANCELLED));
        assertTrue(AppointmentStatus.APPROVED.canTransitionTo(AppointmentStatus.COMPLETED));
        assertFalse(AppointmentStatus.APPROVED.canTransitionTo(AppointmentStatus.PENDING));
    }

    @Test
    void studentAnswersAProposalByApprovingOrCancelling() {
        assertTrue(AppointmentStatus.RESCHEDULE_PROPOSED.canTransitionTo(AppointmentStatus.APPROVED));
        assertTrue(AppointmentStatus.RESCHEDULE_PROPOSED.canTransitionTo(AppointmentStatus.CANCELLED));
        assertFalse(AppointmentStatus.RESCHEDULE_PROPOSED.canTransitionTo(AppointmentStatus.REJECTED));
    }

    @Test
    void enumsCarryLabels() {
        assertEquals("Pending", AppointmentStatus.PENDING.getLabel());
        assertEquals(Role.STUDENT, Role.fromString("student"));
    }
}
