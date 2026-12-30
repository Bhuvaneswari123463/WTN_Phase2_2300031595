package com.learnsphere.user.service;

import com.learnsphere.user.dto.response.UserAnalyticsResponse;
import com.learnsphere.user.dto.response.UserAnalyticsResponse.DailyTrendPoint;
import com.learnsphere.user.dto.response.UserAnalyticsResponse.NamedCount;
import com.learnsphere.user.entity.ApprovalStatus;
import com.learnsphere.user.entity.InstructorProfile;
import com.learnsphere.user.entity.UserProfile;
import com.learnsphere.user.repository.InstructorProfileRepository;
import com.learnsphere.user.repository.UserProfileRepository;
import com.learnsphere.user.util.CsvExportUtil;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserAnalyticsService {

    private final UserProfileRepository userRepo;
    private final InstructorProfileRepository instructorRepo;

    public UserAnalyticsService(UserProfileRepository userRepo, InstructorProfileRepository instructorRepo) {
        this.userRepo = userRepo;
        this.instructorRepo = instructorRepo;
    }

    @Transactional(readOnly = true)
    public UserAnalyticsResponse getAdminAnalytics(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = startDate != null ? startDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant to = endDate != null ? endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;

        List<UserProfile> users = userRepo.findAll().stream()
                .filter(u -> inRange(u.getCreatedAt(), from, to))
                .toList();

        long students = 0, instructors = 0, admins = 0, active = 0, inactive = 0;
        Map<String, Long> byDay = new TreeMap<>();

        for (UserProfile u : users) {
            String role = u.getRole() == null ? "UNKNOWN" : u.getRole().toUpperCase();
            switch (role) {
                case "STUDENT" -> students++;
                case "INSTRUCTOR" -> instructors++;
                case "ADMIN" -> admins++;
                default -> { }
            }
            if ("ACTIVE".equalsIgnoreCase(u.getAccountStatus())) {
                active++;
            } else {
                inactive++;
            }
            if (u.getCreatedAt() != null) {
                String day = u.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate().toString();
                byDay.merge(day, 1L, Long::sum);
            }
        }

        List<InstructorProfile> instructorProfiles = instructorRepo.findAll().stream()
                .filter(ip -> inRange(ip.getCreatedAt(), from, to))
                .toList();
        long pending = 0, approved = 0, rejected = 0;
        for (InstructorProfile ip : instructorProfiles) {
            if (ip.getApprovalStatus() == ApprovalStatus.APPROVED) approved++;
            else if (ip.getApprovalStatus() == ApprovalStatus.REJECTED) rejected++;
            else pending++;
        }

        List<DailyTrendPoint> trend = byDay.entrySet().stream()
                .map(e -> new DailyTrendPoint(e.getKey(), e.getValue()))
                .toList();

        return new UserAnalyticsResponse(
                users.size(),
                students,
                instructors,
                admins,
                active,
                inactive,
                pending,
                approved,
                rejected,
                List.of(
                        new NamedCount("STUDENT", students),
                        new NamedCount("INSTRUCTOR", instructors),
                        new NamedCount("ADMIN", admins)
                ),
                List.of(
                        new NamedCount("ACTIVE", active),
                        new NamedCount("INACTIVE", inactive)
                ),
                List.of(
                        new NamedCount("APPROVED", approved),
                        new NamedCount("PENDING", pending),
                        new NamedCount("REJECTED", rejected)
                ),
                trend,
                startDate != null ? startDate.toString() : null,
                endDate != null ? endDate.toString() : null
        );
    }

    @Transactional(readOnly = true)
    public String exportAdminUsersCsv(LocalDate startDate, LocalDate endDate) {
        validateRange(startDate, endDate);
        Instant from = startDate != null ? startDate.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant to = endDate != null ? endDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;

        List<UserProfile> users = userRepo.findAll().stream()
                .filter(u -> inRange(u.getCreatedAt(), from, to))
                .toList();

        List<String> headers = List.of("User ID", "Full Name", "Role", "Account Status", "Instructor Approved", "Created At");
        List<List<?>> rows = new ArrayList<>();
        for (UserProfile u : users) {
            rows.add(List.of(
                    u.getUserId(),
                    u.getFullName(),
                    u.getRole(),
                    u.getAccountStatus(),
                    u.isInstructorApproved(),
                    u.getCreatedAt() != null ? u.getCreatedAt().toString() : ""
            ));
        }
        return CsvExportUtil.toCsv(headers, rows);
    }

    private void validateRange(LocalDate start, LocalDate end) {
        if (start != null && end != null && start.isAfter(end)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "startDate must not be after endDate");
        }
    }

    private boolean inRange(Instant ts, Instant from, Instant to) {
        if (ts == null) return from == null && to == null;
        if (from != null && ts.isBefore(from)) return false;
        if (to != null && !ts.isBefore(to)) return false;
        return true;
    }
}
