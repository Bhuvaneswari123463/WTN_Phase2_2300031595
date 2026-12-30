package com.learnsphere.user.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.learnsphere.user.dto.response.UserAnalyticsResponse;
import com.learnsphere.user.entity.ApprovalStatus;
import com.learnsphere.user.entity.InstructorProfile;
import com.learnsphere.user.entity.UserProfile;
import com.learnsphere.user.repository.InstructorProfileRepository;
import com.learnsphere.user.repository.UserProfileRepository;
import com.learnsphere.user.util.CsvExportUtil;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class UserAnalyticsServiceTest {

    @Test
    void computesCountsTrendsAndNeutralizesCsvFormulas() {
        UserProfileRepository userRepo = mock(UserProfileRepository.class);
        InstructorProfileRepository instRepo = mock(InstructorProfileRepository.class);

        UserProfile s = new UserProfile();
        s.setUserId("u1");
        s.setFullName("=cmd|'/C calc'!A0");
        s.setRole("STUDENT");
        s.setAccountStatus("ACTIVE");
        s.setCreatedAt(Instant.parse("2026-12-20T10:00:00Z"));

        UserProfile i = new UserProfile();
        i.setUserId("u2");
        i.setFullName("Dr. Priya");
        i.setRole("INSTRUCTOR");
        i.setAccountStatus("INACTIVE");
        i.setCreatedAt(Instant.parse("2026-12-21T10:00:00Z"));

        InstructorProfile ip = new InstructorProfile();
        ip.setUserId("u2");
        ip.setApprovalStatus(ApprovalStatus.PENDING);
        ip.setCreatedAt(Instant.parse("2026-12-21T10:00:00Z"));

        when(userRepo.findAll()).thenReturn(List.of(s, i));
        when(instRepo.findAll()).thenReturn(List.of(ip));

        UserAnalyticsService svc = new UserAnalyticsService(userRepo, instRepo);
        UserAnalyticsResponse res = svc.getAdminAnalytics(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertEquals(2, res.totalUsers());
        assertEquals(1, res.studentsCount());
        assertEquals(1, res.instructorsCount());
        assertEquals(1, res.activeUsersCount());
        assertEquals(1, res.inactiveUsersCount());
        assertEquals(1, res.pendingInstructorApprovals());
        assertEquals(2, res.registrationTrend().size());

        String csv = svc.exportAdminUsersCsv(null, null);
        assertTrue(csv.contains("'=cmd|'/C calc'!A0"));
        assertEquals("'@bad", CsvExportUtil.sanitizeCell("@bad"));
        assertEquals("'+sum", CsvExportUtil.sanitizeCell("+sum"));
        assertEquals("'-diff", CsvExportUtil.sanitizeCell("-diff"));
    }

    @Test
    void rejectsInvertedDateRangeAndHandlesEmpty() {
        UserProfileRepository userRepo = mock(UserProfileRepository.class);
        InstructorProfileRepository instRepo = mock(InstructorProfileRepository.class);
        when(userRepo.findAll()).thenReturn(List.of());
        when(instRepo.findAll()).thenReturn(List.of());

        UserAnalyticsService svc = new UserAnalyticsService(userRepo, instRepo);
        assertThrows(ResponseStatusException.class, () ->
                svc.getAdminAnalytics(LocalDate.of(2026, 12, 29), LocalDate.of(2026, 12, 1)));

        UserAnalyticsResponse empty = svc.getAdminAnalytics(null, null);
        assertEquals(0, empty.totalUsers());
    }
}
