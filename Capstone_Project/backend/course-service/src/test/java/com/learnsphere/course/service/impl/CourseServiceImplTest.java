package com.learnsphere.course.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.learnsphere.course.client.UserServiceClient;
import com.learnsphere.course.dto.request.CourseRequest;
import com.learnsphere.course.dto.request.ModerateCourseRequest;
import com.learnsphere.course.dto.request.ReorderSectionsRequest;
import com.learnsphere.course.dto.response.CourseResponse;
import com.learnsphere.course.dto.response.SectionResponse;
import com.learnsphere.course.entity.Category;
import com.learnsphere.course.entity.Course;
import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CoursePublicationHistory;
import com.learnsphere.course.entity.CourseSection;
import com.learnsphere.course.entity.CourseStatus;
import com.learnsphere.course.exception.CourseException;
import com.learnsphere.course.repository.CategoryRepository;
import com.learnsphere.course.repository.CourseLearningOutcomeRepository;
import com.learnsphere.course.repository.CoursePrerequisiteRepository;
import com.learnsphere.course.repository.CoursePublicationHistoryRepository;
import com.learnsphere.course.repository.CourseRepository;
import com.learnsphere.course.repository.CourseSectionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CourseServiceImplTest {

    @Mock private CategoryRepository categoryRepository;
    @Mock private CourseRepository courseRepository;
    @Mock private CourseSectionRepository sectionRepository;
    @Mock private CourseLearningOutcomeRepository outcomeRepository;
    @Mock private CoursePrerequisiteRepository prerequisiteRepository;
    @Mock private CoursePublicationHistoryRepository historyRepository;
    @Mock private UserServiceClient userServiceClient;

    private CourseServiceImpl service;
    private Category category;

    @BeforeEach
    void setUp() {
        service = new CourseServiceImpl(
                categoryRepository,
                courseRepository,
                sectionRepository,
                outcomeRepository,
                prerequisiteRepository,
                historyRepository,
                userServiceClient,
                new DefaultContentReadinessProvider(courseRepository)
        );
        category = new Category();
        category.setId("cat-1");
        category.setName("Software Engineering");
        category.setSlug("software-engineering");
        category.setActive(true);
    }

    @Test
    void createsDraftCourseForApprovedActiveInstructor() {
        when(userServiceClient.validateUser("inst-1")).thenReturn(
                new UserServiceClient.UserValidationDto(true, "inst-1", "Dr. Ada", "INSTRUCTOR", "ACTIVE", true, "APPROVED"));
        when(categoryRepository.findById("cat-1")).thenReturn(Optional.of(category));
        when(courseRepository.existsBySlug("java-programming-fundamentals")).thenReturn(false);
        when(courseRepository.saveAndFlush(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));
        when(outcomeRepository.findByCourseIdOrderByPositionAsc(any())).thenReturn(List.of());
        when(prerequisiteRepository.findByCourseIdOrderByPositionAsc(any())).thenReturn(List.of());
        when(sectionRepository.findByCourseIdOrderByPositionAsc(any())).thenReturn(List.of());

        CourseResponse created = service.createCourse("inst-1", sampleRequest("Java Programming Fundamentals", null));

        assertThat(created.slug()).isEqualTo("java-programming-fundamentals");
        assertThat(created.status()).isEqualTo(CourseStatus.DRAFT);
        assertThat(created.instructorName()).isEqualTo("Dr. Ada");
        verify(historyRepository).save(any(CoursePublicationHistory.class));
    }

    @Test
    void rejectsUnapprovedAndInactiveInstructors() {
        when(userServiceClient.validateUser("unapproved")).thenReturn(
                new UserServiceClient.UserValidationDto(true, "unapproved", "New Prof", "INSTRUCTOR", "ACTIVE", false, "PENDING"));

        assertThatThrownBy(() -> service.createCourse("unapproved", sampleRequest("Course A", null)))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("INSTRUCTOR_NOT_APPROVED");

        when(userServiceClient.validateUser("inactive")).thenReturn(
                new UserServiceClient.UserValidationDto(false, "inactive", "Old Prof", "INSTRUCTOR", "DEACTIVATED", true, "APPROVED"));

        assertThatThrownBy(() -> service.createCourse("inactive", sampleRequest("Course B", null)))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("INSTRUCTOR_NOT_ACTIVE");
    }

    @Test
    void rejectsDuplicateSlug() {
        when(userServiceClient.validateUser("inst-1")).thenReturn(
                new UserServiceClient.UserValidationDto(true, "inst-1", "Dr. Ada", "INSTRUCTOR", "ACTIVE", true, "APPROVED"));
        when(categoryRepository.findById("cat-1")).thenReturn(Optional.of(category));
        when(courseRepository.existsBySlug("java-101")).thenReturn(true);

        assertThatThrownBy(() -> service.createCourse("inst-1", sampleRequest("Java 101", "java-101")))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("DUPLICATE_RESOURCE");
    }

    @Test
    void preventsNonOwnerInstructorFromModifyingCourse() {
        Course course = course("c-1", "inst-owner", CourseStatus.DRAFT);
        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));

        assertThatThrownBy(() -> service.updateCourse("c-1", "inst-other", "INSTRUCTOR", sampleRequest("Hacked", null)))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("FORBIDDEN");

        assertThatThrownBy(() -> service.deleteDraftCourse("c-1", "inst-other", "INSTRUCTOR"))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("FORBIDDEN");
    }

    @Test
    void hidesDraftCourseFromPublicAndAllowsOwnerOrAdmin() {
        Course draft = course("c-1", "inst-1", CourseStatus.DRAFT);
        when(courseRepository.findById("c-1")).thenReturn(Optional.of(draft));
        when(outcomeRepository.findByCourseIdOrderByPositionAsc("c-1")).thenReturn(List.of());
        when(prerequisiteRepository.findByCourseIdOrderByPositionAsc("c-1")).thenReturn(List.of());
        when(sectionRepository.findByCourseIdOrderByPositionAsc("c-1")).thenReturn(List.of());

        assertThatThrownBy(() -> service.getCourseDetail("c-1", null, null))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("RESOURCE_NOT_FOUND");

        assertThat(service.getCourseDetail("c-1", "inst-1", "INSTRUCTOR").id()).isEqualTo("c-1");
        assertThat(service.getCourseDetail("c-1", "admin-1", "ADMIN").id()).isEqualTo("c-1");
    }

    @Test
    void forbidsDeletingPublishedCourseAndEnforcesReadinessBeforePublish() {
        Course published = course("c-pub", "inst-1", CourseStatus.PUBLISHED);
        when(courseRepository.findById("c-pub")).thenReturn(Optional.of(published));

        assertThatThrownBy(() -> service.deleteDraftCourse("c-pub", "inst-1", "INSTRUCTOR"))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("INVALID_STATE_TRANSITION");

        Course draft = course("c-draft", "inst-1", CourseStatus.DRAFT);
        when(courseRepository.findById("c-draft")).thenReturn(Optional.of(draft));
        when(userServiceClient.validateUser("inst-1")).thenReturn(
                new UserServiceClient.UserValidationDto(true, "inst-1", "Dr. Ada", "INSTRUCTOR", "ACTIVE", true, "APPROVED"));
        when(sectionRepository.countByCourseId("c-draft")).thenReturn(0L);
        when(outcomeRepository.countByCourseId("c-draft")).thenReturn(0L);

        assertThatThrownBy(() -> service.publishCourse("c-draft", "inst-1", "INSTRUCTOR"))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("NOT_READY_TO_PUBLISH");

        when(sectionRepository.countByCourseId("c-draft")).thenReturn(1L);
        when(outcomeRepository.countByCourseId("c-draft")).thenReturn(1L);
        draft.setPublishedLessonCount(1);
        draft.setContentReady(true);
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));
        when(outcomeRepository.findByCourseIdOrderByPositionAsc("c-draft")).thenReturn(List.of());
        when(prerequisiteRepository.findByCourseIdOrderByPositionAsc("c-draft")).thenReturn(List.of());
        when(sectionRepository.findByCourseIdOrderByPositionAsc("c-draft")).thenReturn(List.of());

        CourseResponse res = service.publishCourse("c-draft", "inst-1", "INSTRUCTOR");
        assertThat(res.status()).isEqualTo(CourseStatus.PUBLISHED);
    }

    @Test
    void reordersSectionsSafelyAndRejectsInvalidPermutation() {
        Course course = course("c-1", "inst-1", CourseStatus.DRAFT);
        CourseSection s1 = section("s-1", course, 0);
        CourseSection s2 = section("s-2", course, 1);

        when(courseRepository.findById("c-1")).thenReturn(Optional.of(course));
        when(sectionRepository.findByCourseIdOrderByPositionAsc("c-1")).thenReturn(List.of(s1, s2));
        when(sectionRepository.save(any(CourseSection.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> service.reorderSections("c-1", "inst-1", "INSTRUCTOR",
                new ReorderSectionsRequest(List.of("s-1", "s-1"))))
                .isInstanceOf(CourseException.class)
                .extracting("code")
                .isEqualTo("VALIDATION_ERROR");

        List<SectionResponse> reordered = service.reorderSections("c-1", "inst-1", "INSTRUCTOR",
                new ReorderSectionsRequest(List.of("s-2", "s-1")));
        assertThat(reordered.get(0).id()).isEqualTo("s-2");
        assertThat(reordered.get(0).position()).isEqualTo(0);
        assertThat(reordered.get(1).id()).isEqualTo("s-1");
        assertThat(reordered.get(1).position()).isEqualTo(1);
    }

    @Test
    void adminModerationUpdatesStatusAndRecordsHistory() {
        Course draft = course("c-1", "inst-1", CourseStatus.DRAFT);
        when(courseRepository.findById("c-1")).thenReturn(Optional.of(draft));
        when(courseRepository.save(any(Course.class))).thenAnswer(inv -> inv.getArgument(0));
        when(outcomeRepository.findByCourseIdOrderByPositionAsc("c-1")).thenReturn(List.of());
        when(prerequisiteRepository.findByCourseIdOrderByPositionAsc("c-1")).thenReturn(List.of());
        when(sectionRepository.findByCourseIdOrderByPositionAsc("c-1")).thenReturn(List.of());

        CourseResponse res = service.moderateCourse("c-1", "admin-1",
                new ModerateCourseRequest(CourseStatus.ARCHIVED, "Policy review"));

        assertThat(res.status()).isEqualTo(CourseStatus.ARCHIVED);
        assertThat(res.moderationNote()).isEqualTo("Policy review");
        verify(historyRepository).save(any(CoursePublicationHistory.class));
    }

    private CourseRequest sampleRequest(String title, String slug) {
        return new CourseRequest(
                title, slug,
                "A comprehensive course covering Java fundamentals, OOP, collections, and modern APIs.",
                "cat-1", CourseDifficulty.BEGINNER, "English", null, 180,
                List.of("Write clean Java 21 code"), List.of("Basic computer skills"));
    }

    private Course course(String id, String instructorId, CourseStatus status) {
        Course c = new Course();
        c.setId(id);
        c.setTitle("Java Programming Fundamentals");
        c.setSlug("java-programming-fundamentals");
        c.setDescription("A comprehensive course covering Java fundamentals, OOP, collections, and modern APIs.");
        c.setInstructorId(instructorId);
        c.setInstructorName("Dr. Ada");
        c.setCategory(category);
        c.setDifficulty(CourseDifficulty.BEGINNER);
        c.setLanguage("English");
        c.setStatus(status);
        c.setCreatedAt(Instant.now());
        c.setUpdatedAt(Instant.now());
        return c;
    }

    private CourseSection section(String id, Course course, int pos) {
        CourseSection s = new CourseSection();
        s.setId(id);
        s.setCourse(course);
        s.setTitle("Section " + pos);
        s.setPosition(pos);
        s.setCreatedAt(Instant.now());
        s.setUpdatedAt(Instant.now());
        return s;
    }
}
