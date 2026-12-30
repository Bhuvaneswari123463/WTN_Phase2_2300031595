package com.learnsphere.course.mapper;

import com.learnsphere.course.dto.response.CategoryResponse;
import com.learnsphere.course.dto.response.CourseResponse;
import com.learnsphere.course.dto.response.PublicationHistoryResponse;
import com.learnsphere.course.dto.response.SectionResponse;
import com.learnsphere.course.entity.Category;
import com.learnsphere.course.entity.Course;
import com.learnsphere.course.entity.CourseLearningOutcome;
import com.learnsphere.course.entity.CoursePrerequisite;
import com.learnsphere.course.entity.CoursePublicationHistory;
import com.learnsphere.course.entity.CourseSection;
import java.util.List;

public final class CourseMapper {

    private CourseMapper() {
    }

    public static CategoryResponse toCategory(Category c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getSlug(), c.getDescription(), c.isActive(),
                c.getCreatedAt(), c.getUpdatedAt());
    }

    public static SectionResponse toSection(CourseSection s) {
        return new SectionResponse(s.getId(), s.getCourse().getId(), s.getTitle(), s.getDescription(),
                s.getPosition(), s.getEstimatedDurationMinutes(), s.getCreatedAt(), s.getUpdatedAt());
    }

    public static CourseResponse toCourse(
            Course c,
            List<CourseLearningOutcome> outcomes,
            List<CoursePrerequisite> prerequisites,
            List<CourseSection> sections,
            int sectionCount
    ) {
        return new CourseResponse(
                c.getId(),
                c.getTitle(),
                c.getSlug(),
                c.getDescription(),
                c.getInstructorId(),
                c.getInstructorName(),
                toCategory(c.getCategory()),
                c.getDifficulty(),
                c.getLanguage(),
                c.getThumbnailUrl(),
                c.getEstimatedDurationMinutes(),
                c.getStatus(),
                c.getModerationNote(),
                c.getAverageRating(),
                c.getRatingCount(),
                sectionCount,
                outcomes.stream().map(CourseLearningOutcome::getOutcomeText).toList(),
                prerequisites.stream().map(CoursePrerequisite::getPrerequisiteText).toList(),
                sections.stream().map(CourseMapper::toSection).toList(),
                c.getPublishedAt(),
                c.getArchivedAt(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }

    public static PublicationHistoryResponse toHistory(CoursePublicationHistory h) {
        return new PublicationHistoryResponse(
                h.getId(), h.getCourse().getId(), h.getFromStatus(), h.getToStatus(),
                h.getActorId(), h.getActorRole(), h.getNote(), h.getCreatedAt()
        );
    }
}
