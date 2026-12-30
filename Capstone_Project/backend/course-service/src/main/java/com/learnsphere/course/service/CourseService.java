package com.learnsphere.course.service;

import com.learnsphere.course.dto.request.CategoryRequest;
import com.learnsphere.course.dto.request.CourseRequest;
import com.learnsphere.course.dto.request.ModerateCourseRequest;
import com.learnsphere.course.dto.request.ReorderSectionsRequest;
import com.learnsphere.course.dto.request.SectionRequest;
import com.learnsphere.course.dto.request.UpdateContentReadinessRequest;
import com.learnsphere.course.dto.request.UpdateRatingSummaryRequest;
import com.learnsphere.course.dto.response.CategoryResponse;
import com.learnsphere.course.dto.response.CourseResponse;
import com.learnsphere.course.dto.response.InternalCourseSummaryResponse;
import com.learnsphere.course.dto.response.PageResponse;
import com.learnsphere.course.dto.response.PublicationHistoryResponse;
import com.learnsphere.course.dto.response.PublicationReadinessResponse;
import com.learnsphere.course.dto.response.SectionResponse;
import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CourseStatus;
import java.util.List;

public interface CourseService {

    // Categories
    List<CategoryResponse> listCategories(boolean includeInactive, boolean isAdmin);
    CategoryResponse createCategory(CategoryRequest request);
    CategoryResponse updateCategory(String categoryId, CategoryRequest request);
    void deleteCategory(String categoryId);

    // Courses
    PageResponse<CourseResponse> searchPublicCatalog(
            String categoryId, CourseDifficulty difficulty, String language, String q, int page, int size, String sort);
    PageResponse<CourseResponse> listInstructorCourses(
            String instructorId, CourseStatus status, String q, int page, int size, String sort);
    PageResponse<CourseResponse> listAdminCourses(
            CourseStatus status, String categoryId, CourseDifficulty difficulty, String q, int page, int size, String sort);
    CourseResponse getCourseDetail(String idOrSlug, String viewerUserId, String viewerRole);
    CourseResponse createCourse(String instructorId, CourseRequest request);
    CourseResponse updateCourse(String courseId, String actorId, String actorRole, CourseRequest request);
    void deleteDraftCourse(String courseId, String actorId, String actorRole);
    PublicationReadinessResponse evaluateReadiness(String courseId, String actorId, String actorRole);
    CourseResponse publishCourse(String courseId, String actorId, String actorRole);
    CourseResponse archiveCourse(String courseId, String actorId, String actorRole);
    CourseResponse moderateCourse(String courseId, String adminId, ModerateCourseRequest request);
    List<PublicationHistoryResponse> getPublicationHistory(String courseId, String actorId, String actorRole);

    // Sections
    List<SectionResponse> listSections(String courseId, String viewerUserId, String viewerRole);
    SectionResponse addSection(String courseId, String actorId, String actorRole, SectionRequest request);
    SectionResponse updateSection(String courseId, String sectionId, String actorId, String actorRole, SectionRequest request);
    void deleteSection(String courseId, String sectionId, String actorId, String actorRole);
    List<SectionResponse> reorderSections(String courseId, String actorId, String actorRole, ReorderSectionsRequest request);

    // Internal
    InternalCourseSummaryResponse getInternalSummary(String courseId);
    boolean isOwner(String courseId, String instructorId);
    boolean isValidSection(String courseId, String sectionId);
    void updateRatingSummary(String courseId, UpdateRatingSummaryRequest request);
    void updateContentReadiness(String courseId, UpdateContentReadinessRequest request);
}
