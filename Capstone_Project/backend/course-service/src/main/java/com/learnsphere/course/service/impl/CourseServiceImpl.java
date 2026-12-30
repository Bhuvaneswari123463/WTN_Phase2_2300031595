package com.learnsphere.course.service.impl;

import com.learnsphere.course.client.UserServiceClient;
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
import com.learnsphere.course.entity.Category;
import com.learnsphere.course.entity.Course;
import com.learnsphere.course.entity.CourseDifficulty;
import com.learnsphere.course.entity.CourseLearningOutcome;
import com.learnsphere.course.entity.CoursePrerequisite;
import com.learnsphere.course.entity.CoursePublicationHistory;
import com.learnsphere.course.entity.CourseSection;
import com.learnsphere.course.entity.CourseStatus;
import com.learnsphere.course.exception.CourseException;
import com.learnsphere.course.mapper.CourseMapper;
import com.learnsphere.course.repository.CategoryRepository;
import com.learnsphere.course.repository.CourseLearningOutcomeRepository;
import com.learnsphere.course.repository.CoursePrerequisiteRepository;
import com.learnsphere.course.repository.CoursePublicationHistoryRepository;
import com.learnsphere.course.repository.CourseRepository;
import com.learnsphere.course.repository.CourseSectionRepository;
import com.learnsphere.course.service.ContentReadinessProvider;
import com.learnsphere.course.service.CourseService;
import com.learnsphere.course.util.SlugUtil;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class CourseServiceImpl implements CourseService {

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("createdAt", "publishedAt", "title", "difficulty", "estimatedDurationMinutes", "averageRating");

    private final CategoryRepository categoryRepository;
    private final CourseRepository courseRepository;
    private final CourseSectionRepository sectionRepository;
    private final CourseLearningOutcomeRepository outcomeRepository;
    private final CoursePrerequisiteRepository prerequisiteRepository;
    private final CoursePublicationHistoryRepository historyRepository;
    private final UserServiceClient userServiceClient;
    private final ContentReadinessProvider contentReadinessProvider;

    public CourseServiceImpl(
            CategoryRepository categoryRepository,
            CourseRepository courseRepository,
            CourseSectionRepository sectionRepository,
            CourseLearningOutcomeRepository outcomeRepository,
            CoursePrerequisiteRepository prerequisiteRepository,
            CoursePublicationHistoryRepository historyRepository,
            UserServiceClient userServiceClient,
            ContentReadinessProvider contentReadinessProvider
    ) {
        this.categoryRepository = categoryRepository;
        this.courseRepository = courseRepository;
        this.sectionRepository = sectionRepository;
        this.outcomeRepository = outcomeRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.historyRepository = historyRepository;
        this.userServiceClient = userServiceClient;
        this.contentReadinessProvider = contentReadinessProvider;
    }

    // ---------------- Categories ----------------

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> listCategories(boolean includeInactive, boolean isAdmin) {
        List<Category> cats = (includeInactive && isAdmin)
                ? categoryRepository.findAllByOrderByNameAsc()
                : categoryRepository.findByActiveTrueOrderByNameAsc();
        return cats.stream().map(CourseMapper::toCategory).toList();
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        String name = request.name().trim();
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new CourseException(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "Category name already exists");
        }
        String slug = StringUtils.hasText(request.slug()) ? SlugUtil.toSlug(request.slug()) : SlugUtil.toSlug(name);
        if (!StringUtils.hasText(slug)) {
            throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid category slug");
        }
        if (categoryRepository.existsBySlug(slug)) {
            throw new CourseException(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "Category slug already exists");
        }
        Instant now = Instant.now();
        Category cat = new Category();
        cat.setId(UUID.randomUUID().toString());
        cat.setName(name);
        cat.setSlug(slug);
        cat.setDescription(blankToNull(request.description()));
        cat.setActive(request.active() == null || request.active());
        cat.setCreatedAt(now);
        cat.setUpdatedAt(now);
        return CourseMapper.toCategory(categoryRepository.save(cat));
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(String categoryId, CategoryRequest request) {
        Category cat = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Category not found"));
        String name = request.name().trim();
        if (!cat.getName().equalsIgnoreCase(name) && categoryRepository.existsByNameIgnoreCase(name)) {
            throw new CourseException(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "Category name already exists");
        }
        String slug = StringUtils.hasText(request.slug()) ? SlugUtil.toSlug(request.slug()) : SlugUtil.toSlug(name);
        if (!cat.getSlug().equals(slug) && categoryRepository.existsBySlug(slug)) {
            throw new CourseException(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE", "Category slug already exists");
        }
        cat.setName(name);
        cat.setSlug(slug);
        cat.setDescription(blankToNull(request.description()));
        if (request.active() != null) {
            cat.setActive(request.active());
        }
        cat.setUpdatedAt(Instant.now());
        return CourseMapper.toCategory(categoryRepository.save(cat));
    }

    @Override
    @Transactional
    public void deleteCategory(String categoryId) {
        Category cat = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Category not found"));
        if (courseRepository.existsByCategoryId(categoryId)) {
            cat.setActive(false);
            cat.setUpdatedAt(Instant.now());
            categoryRepository.save(cat);
        } else {
            categoryRepository.delete(cat);
        }
    }

    // ---------------- Courses ----------------

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> searchPublicCatalog(
            String categoryId, CourseDifficulty difficulty, String language, String q, int page, int size, String sort) {
        return queryCourses(CourseStatus.PUBLISHED, categoryId, difficulty, language, null, q, page, size, sort);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> listInstructorCourses(
            String instructorId, CourseStatus status, String q, int page, int size, String sort) {
        return queryCourses(status, null, null, null, instructorId, q, page, size, sort);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CourseResponse> listAdminCourses(
            CourseStatus status, String categoryId, CourseDifficulty difficulty, String q, int page, int size, String sort) {
        return queryCourses(status, categoryId, difficulty, null, null, q, page, size, sort);
    }

    @Override
    @Transactional(readOnly = true)
    public CourseResponse getCourseDetail(String idOrSlug, String viewerUserId, String viewerRole) {
        Course course = courseRepository.findById(idOrSlug)
                .or(() -> courseRepository.findBySlug(idOrSlug))
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Course not found"));

        if (course.getStatus() != CourseStatus.PUBLISHED && !canManage(course, viewerUserId, viewerRole)) {
            throw new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Course not found");
        }
        return toFullResponse(course);
    }

    @Override
    @Transactional
    public CourseResponse createCourse(String instructorId, CourseRequest request) {
        UserServiceClient.UserValidationDto instructor = requireApprovedInstructor(instructorId);
        Category category = requireActiveCategory(request.categoryId());
        validateSafeUrl(request.thumbnailUrl());

        String slug = resolveSlug(request.slug(), request.title());
        if (courseRepository.existsBySlug(slug)) {
            throw new CourseException(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE",
                    "A course with slug '" + slug + "' already exists");
        }

        Instant now = Instant.now();
        Course course = new Course();
        course.setId(UUID.randomUUID().toString());
        course.setTitle(request.title().trim());
        course.setSlug(slug);
        course.setDescription(request.description().trim());
        course.setInstructorId(instructorId);
        course.setInstructorName(StringUtils.hasText(instructor.fullName()) ? instructor.fullName() : "Instructor");
        course.setCategory(category);
        course.setDifficulty(request.difficulty());
        course.setLanguage(request.language().trim());
        course.setThumbnailUrl(blankToNull(request.thumbnailUrl()));
        course.setEstimatedDurationMinutes(request.estimatedDurationMinutes() == null ? 0 : request.estimatedDurationMinutes());
        course.setStatus(CourseStatus.DRAFT);
        course.setCreatedAt(now);
        course.setUpdatedAt(now);
        course = courseRepository.saveAndFlush(course);

        replaceOutcomesAndPrerequisites(course, request.learningOutcomes(), request.prerequisites());
        recordHistory(course, null, CourseStatus.DRAFT, instructorId, "INSTRUCTOR", "Course draft created");

        return toFullResponse(course);
    }

    @Override
    @Transactional
    public CourseResponse updateCourse(String courseId, String actorId, String actorRole, CourseRequest request) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Category not found"));
        if (!category.isActive() && !category.getId().equals(course.getCategory().getId())) {
            throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Selected category is inactive");
        }
        validateSafeUrl(request.thumbnailUrl());

        String slug = resolveSlug(request.slug(), request.title());
        if (courseRepository.existsBySlugAndIdNot(slug, courseId)) {
            throw new CourseException(HttpStatus.CONFLICT, "DUPLICATE_RESOURCE",
                    "A course with slug '" + slug + "' already exists");
        }

        course.setTitle(request.title().trim());
        course.setSlug(slug);
        course.setDescription(request.description().trim());
        course.setCategory(category);
        course.setDifficulty(request.difficulty());
        course.setLanguage(request.language().trim());
        course.setThumbnailUrl(blankToNull(request.thumbnailUrl()));
        if (request.estimatedDurationMinutes() != null) {
            course.setEstimatedDurationMinutes(request.estimatedDurationMinutes());
        }
        course.setUpdatedAt(Instant.now());
        course = courseRepository.save(course);

        if (request.learningOutcomes() != null || request.prerequisites() != null) {
            replaceOutcomesAndPrerequisites(course, request.learningOutcomes(), request.prerequisites());
        }
        return toFullResponse(course);
    }

    @Override
    @Transactional
    public void deleteDraftCourse(String courseId, String actorId, String actorRole) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        if (course.getStatus() != CourseStatus.DRAFT) {
            throw new CourseException(HttpStatus.CONFLICT, "INVALID_STATE_TRANSITION",
                    "Only DRAFT courses can be deleted. Archive published courses instead.");
        }
        courseRepository.delete(course);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicationReadinessResponse evaluateReadiness(String courseId, String actorId, String actorRole) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        return buildReadiness(course);
    }

    @Override
    @Transactional
    public CourseResponse publishCourse(String courseId, String actorId, String actorRole) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        if (!"ADMIN".equals(actorRole)) {
            requireApprovedInstructor(actorId);
        }
        if (course.getStatus() == CourseStatus.PUBLISHED) {
            return toFullResponse(course);
        }

        PublicationReadinessResponse readiness = buildReadiness(course);
        if (!readiness.ready()) {
            String missing = readiness.checks().stream()
                    .filter(c -> !c.passed())
                    .map(PublicationReadinessResponse.CheckItem::label)
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("Course readiness requirements");
            throw new CourseException(HttpStatus.CONFLICT, "NOT_READY_TO_PUBLISH",
                    "Course is not ready to publish. Incomplete: " + missing);
        }

        CourseStatus prev = course.getStatus();
        Instant now = Instant.now();
        course.setStatus(CourseStatus.PUBLISHED);
        course.setPublishedAt(now);
        course.setArchivedAt(null);
        course.setUpdatedAt(now);
        course = courseRepository.save(course);
        recordHistory(course, prev, CourseStatus.PUBLISHED, actorId, actorRole, "Course published");
        return toFullResponse(course);
    }

    @Override
    @Transactional
    public CourseResponse archiveCourse(String courseId, String actorId, String actorRole) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        if (course.getStatus() == CourseStatus.ARCHIVED) {
            return toFullResponse(course);
        }
        CourseStatus prev = course.getStatus();
        Instant now = Instant.now();
        course.setStatus(CourseStatus.ARCHIVED);
        course.setArchivedAt(now);
        course.setUpdatedAt(now);
        course = courseRepository.save(course);
        recordHistory(course, prev, CourseStatus.ARCHIVED, actorId, actorRole, "Course archived");
        return toFullResponse(course);
    }

    @Override
    @Transactional
    public CourseResponse moderateCourse(String courseId, String adminId, ModerateCourseRequest request) {
        Course course = requireCourse(courseId);
        CourseStatus prev = course.getStatus();
        Instant now = Instant.now();
        course.setStatus(request.status());
        course.setModerationNote(blankToNull(request.note()));
        if (request.status() == CourseStatus.PUBLISHED) {
            course.setPublishedAt(now);
            course.setArchivedAt(null);
        } else if (request.status() == CourseStatus.ARCHIVED) {
            course.setArchivedAt(now);
        }
        course.setUpdatedAt(now);
        course = courseRepository.save(course);
        recordHistory(course, prev, request.status(), adminId, "ADMIN",
                StringUtils.hasText(request.note()) ? request.note().trim() : "Admin moderation update");
        return toFullResponse(course);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicationHistoryResponse> getPublicationHistory(String courseId, String actorId, String actorRole) {
        requireManageableCourse(courseId, actorId, actorRole);
        return historyRepository.findByCourseIdOrderByCreatedAtDesc(courseId).stream()
                .map(CourseMapper::toHistory)
                .toList();
    }

    // ---------------- Sections ----------------

    @Override
    @Transactional(readOnly = true)
    public List<SectionResponse> listSections(String courseId, String viewerUserId, String viewerRole) {
        Course course = requireCourse(courseId);
        if (course.getStatus() != CourseStatus.PUBLISHED && !canManage(course, viewerUserId, viewerRole)) {
            throw new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Course not found");
        }
        return sectionRepository.findByCourseIdOrderByPositionAsc(courseId).stream()
                .map(CourseMapper::toSection)
                .toList();
    }

    @Override
    @Transactional
    public SectionResponse addSection(String courseId, String actorId, String actorRole, SectionRequest request) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        int nextPosition = (int) sectionRepository.countByCourseId(courseId);
        Instant now = Instant.now();

        CourseSection section = new CourseSection();
        section.setId(UUID.randomUUID().toString());
        section.setCourse(course);
        section.setTitle(request.title().trim());
        section.setDescription(blankToNull(request.description()));
        section.setPosition(nextPosition);
        section.setEstimatedDurationMinutes(request.estimatedDurationMinutes() == null ? 0 : request.estimatedDurationMinutes());
        section.setCreatedAt(now);
        section.setUpdatedAt(now);
        section = sectionRepository.save(section);
        recalculateDurationFromSections(course);
        return CourseMapper.toSection(section);
    }

    @Override
    @Transactional
    public SectionResponse updateSection(
            String courseId, String sectionId, String actorId, String actorRole, SectionRequest request) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        CourseSection section = sectionRepository.findByIdAndCourseId(sectionId, courseId)
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Section not found"));
        section.setTitle(request.title().trim());
        section.setDescription(blankToNull(request.description()));
        if (request.estimatedDurationMinutes() != null) {
            section.setEstimatedDurationMinutes(request.estimatedDurationMinutes());
        }
        section.setUpdatedAt(Instant.now());
        section = sectionRepository.save(section);
        recalculateDurationFromSections(course);
        return CourseMapper.toSection(section);
    }

    @Override
    @Transactional
    public void deleteSection(String courseId, String sectionId, String actorId, String actorRole) {
        Course course = requireManageableCourse(courseId, actorId, actorRole);
        CourseSection section = sectionRepository.findByIdAndCourseId(sectionId, courseId)
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Section not found"));
        sectionRepository.delete(section);
        sectionRepository.flush();

        // Compact remaining positions cleanly
        List<CourseSection> remaining = sectionRepository.findByCourseIdOrderByPositionAsc(courseId);
        applyPositionsTwoPhase(remaining);
        recalculateDurationFromSections(course);
    }

    @Override
    @Transactional
    public List<SectionResponse> reorderSections(
            String courseId, String actorId, String actorRole, ReorderSectionsRequest request) {
        requireManageableCourse(courseId, actorId, actorRole);
        List<CourseSection> existing = sectionRepository.findByCourseIdOrderByPositionAsc(courseId);
        List<String> requestedIds = request.sectionIds();

        if (requestedIds.size() != existing.size()) {
            throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                    "Reorder list must contain every section belonging to the course");
        }
        Set<String> uniqueRequested = new HashSet<>(requestedIds);
        if (uniqueRequested.size() != requestedIds.size()) {
            throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Duplicate section IDs provided");
        }

        Map<String, CourseSection> byId = new HashMap<>();
        for (CourseSection s : existing) {
            byId.put(s.getId(), s);
        }
        List<CourseSection> ordered = new ArrayList<>();
        for (String id : requestedIds) {
            CourseSection s = byId.get(id);
            if (s == null) {
                throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                        "Section ID does not belong to this course: " + id);
            }
            ordered.add(s);
        }

        applyPositionsTwoPhase(ordered);
        return ordered.stream().map(CourseMapper::toSection).toList();
    }

    // ---------------- Internal ----------------

    @Override
    @Transactional(readOnly = true)
    public InternalCourseSummaryResponse getInternalSummary(String courseId) {
        return courseRepository.findById(courseId)
                .map(c -> new InternalCourseSummaryResponse(
                        true, c.getId(), c.getTitle(), c.getSlug(), c.getInstructorId(), c.getInstructorName(),
                        c.getThumbnailUrl(), c.getStatus(), (int) sectionRepository.countByCourseId(courseId),
                        c.getEstimatedDurationMinutes()))
                .orElse(new InternalCourseSummaryResponse(false, courseId, null, null, null, null, null, null, 0, 0));
    }

    @Override
    @Transactional
    public void updateRatingSummary(String courseId, UpdateRatingSummaryRequest request) {
        Course course = requireCourse(courseId);
        course.setAverageRating(request.averageRating().setScale(2, java.math.RoundingMode.HALF_UP));
        course.setRatingCount(request.ratingCount());
        course.setUpdatedAt(Instant.now());
        courseRepository.save(course);
    }

    @Override
    @Transactional
    public void updateContentReadiness(String courseId, UpdateContentReadinessRequest request) {
        Course course = requireCourse(courseId);
        course.setPublishedLessonCount(Math.max(0, request.publishedLessonCount()));
        course.setContentReady(request.contentReady() && request.publishedLessonCount() > 0);
        if (StringUtils.hasText(request.thumbnailUrl())) {
            validateSafeUrl(request.thumbnailUrl());
            course.setThumbnailUrl(request.thumbnailUrl().trim());
        }
        course.setUpdatedAt(Instant.now());
        courseRepository.save(course);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isOwner(String courseId, String instructorId) {
        return courseRepository.findById(courseId)
                .map(c -> c.getInstructorId().equals(instructorId))
                .orElse(false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isValidSection(String courseId, String sectionId) {
        return sectionRepository.existsByIdAndCourseId(sectionId, courseId);
    }

    // ---------------- Helpers ----------------

    private PageResponse<CourseResponse> queryCourses(
            CourseStatus status, String categoryId, CourseDifficulty difficulty,
            String language, String instructorId, String q, int page, int size, String sort) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Sort resolvedSort = parseSort(sort);
        Page<Course> result = courseRepository.search(
                status,
                blankToNull(categoryId),
                difficulty,
                blankToNull(language),
                blankToNull(instructorId),
                blankToNull(q),
                PageRequest.of(safePage, safeSize, resolvedSort)
        );
        List<CourseResponse> content = result.getContent().stream().map(this::toSummaryResponse).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages(), result.isFirst(), result.isLast(), resolvedSort.toString());
    }

    private CourseResponse toSummaryResponse(Course c) {
        int sectionCount = (int) sectionRepository.countByCourseId(c.getId());
        return CourseMapper.toCourse(c, List.of(), List.of(), List.of(), sectionCount);
    }

    private CourseResponse toFullResponse(Course c) {
        List<CourseLearningOutcome> outcomes = outcomeRepository.findByCourseIdOrderByPositionAsc(c.getId());
        List<CoursePrerequisite> prereqs = prerequisiteRepository.findByCourseIdOrderByPositionAsc(c.getId());
        List<CourseSection> sections = sectionRepository.findByCourseIdOrderByPositionAsc(c.getId());
        return CourseMapper.toCourse(c, outcomes, prereqs, sections, sections.size());
    }

    private UserServiceClient.UserValidationDto requireApprovedInstructor(String userId) {
        UserServiceClient.UserValidationDto validation;
        try {
            validation = userServiceClient.validateUser(userId);
        } catch (RuntimeException ex) {
            throw new CourseException(HttpStatus.SERVICE_UNAVAILABLE, "DOWNSTREAM_UNAVAILABLE",
                    "Unable to verify instructor eligibility with UserService");
        }
        if (validation == null || !validation.valid()) {
            throw new CourseException(HttpStatus.FORBIDDEN, "INSTRUCTOR_NOT_ACTIVE",
                    "Instructor account is not active");
        }
        if (!"INSTRUCTOR".equalsIgnoreCase(validation.role())) {
            throw new CourseException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "Only INSTRUCTOR accounts can create or publish courses");
        }
        boolean approved = validation.instructorApproved()
                || "APPROVED".equalsIgnoreCase(validation.approvalStatus());
        if (!approved) {
            throw new CourseException(HttpStatus.FORBIDDEN, "INSTRUCTOR_NOT_APPROVED",
                    "Administrator approval is required before instructors can create or publish courses");
        }
        return validation;
    }

    private PublicationReadinessResponse buildReadiness(Course course) {
        List<PublicationReadinessResponse.CheckItem> checks = new ArrayList<>();
        checks.add(new PublicationReadinessResponse.CheckItem(
                "METADATA",
                "Course title and description",
                StringUtils.hasText(course.getTitle()) && course.getDescription().trim().length() >= 20,
                "Requires title and description of at least 20 characters"
        ));
        checks.add(new PublicationReadinessResponse.CheckItem(
                "CATEGORY",
                "Active category assigned",
                course.getCategory() != null && course.getCategory().isActive(),
                course.getCategory() != null ? course.getCategory().getName() : "Missing category"
        ));
        long sectionCount = sectionRepository.countByCourseId(course.getId());
        checks.add(new PublicationReadinessResponse.CheckItem(
                "SECTIONS",
                "At least one curriculum section",
                sectionCount > 0,
                sectionCount + " section(s) configured"
        ));
        long outcomeCount = outcomeRepository.countByCourseId(course.getId());
        checks.add(new PublicationReadinessResponse.CheckItem(
                "OUTCOMES",
                "At least one learning outcome",
                outcomeCount > 0,
                outcomeCount + " learning outcome(s) added"
        ));
        checks.add(contentReadinessProvider.evaluate(course.getId()));
        boolean ready = checks.stream().allMatch(PublicationReadinessResponse.CheckItem::passed);
        return new PublicationReadinessResponse(course.getId(), ready, true, checks);
    }

    private void replaceOutcomesAndPrerequisites(Course course, List<String> outcomes, List<String> prerequisites) {
        if (outcomes != null) {
            outcomeRepository.deleteByCourseId(course.getId());
            int pos = 0;
            for (String text : outcomes) {
                if (StringUtils.hasText(text)) {
                    CourseLearningOutcome o = new CourseLearningOutcome();
                    o.setId(UUID.randomUUID().toString());
                    o.setCourse(course);
                    o.setOutcomeText(text.trim());
                    o.setPosition(pos++);
                    outcomeRepository.save(o);
                }
            }
        }
        if (prerequisites != null) {
            prerequisiteRepository.deleteByCourseId(course.getId());
            int pos = 0;
            for (String text : prerequisites) {
                if (StringUtils.hasText(text)) {
                    CoursePrerequisite p = new CoursePrerequisite();
                    p.setId(UUID.randomUUID().toString());
                    p.setCourse(course);
                    p.setPrerequisiteText(text.trim());
                    p.setPosition(pos++);
                    prerequisiteRepository.save(p);
                }
            }
        }
    }

    private void applyPositionsTwoPhase(List<CourseSection> ordered) {
        Instant now = Instant.now();
        // Temporary offset avoids MySQL UNIQUE(course_id, position) collisions during permutation
        for (int i = 0; i < ordered.size(); i++) {
            CourseSection s = ordered.get(i);
            s.setPosition(10000 + i);
            s.setUpdatedAt(now);
            sectionRepository.save(s);
        }
        sectionRepository.flush();
        for (int i = 0; i < ordered.size(); i++) {
            CourseSection s = ordered.get(i);
            s.setPosition(i);
            s.setUpdatedAt(now);
            sectionRepository.save(s);
        }
        sectionRepository.flush();
    }

    private void recalculateDurationFromSections(Course course) {
        int sum = sectionRepository.findByCourseIdOrderByPositionAsc(course.getId()).stream()
                .mapToInt(CourseSection::getEstimatedDurationMinutes)
                .sum();
        if (sum > 0) {
            course.setEstimatedDurationMinutes(sum);
            course.setUpdatedAt(Instant.now());
            courseRepository.save(course);
        }
    }

    private void recordHistory(Course course, CourseStatus from, CourseStatus to, String actorId, String role, String note) {
        CoursePublicationHistory h = new CoursePublicationHistory();
        h.setId(UUID.randomUUID().toString());
        h.setCourse(course);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setActorId(actorId);
        h.setActorRole(role);
        h.setNote(note);
        h.setCreatedAt(Instant.now());
        historyRepository.save(h);
    }

    private Course requireCourse(String courseId) {
        return courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Course not found"));
    }

    private Course requireManageableCourse(String courseId, String actorId, String actorRole) {
        Course course = requireCourse(courseId);
        if (!canManage(course, actorId, actorRole)) {
            throw new CourseException(HttpStatus.FORBIDDEN, "FORBIDDEN",
                    "You do not have permission to modify this course");
        }
        return course;
    }

    private boolean canManage(Course course, String userId, String role) {
        if ("ADMIN".equals(role)) {
            return true;
        }
        return userId != null && userId.equals(course.getInstructorId());
    }

    private Category requireActiveCategory(String categoryId) {
        Category cat = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CourseException(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", "Category not found"));
        if (!cat.isActive()) {
            throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Selected category is inactive");
        }
        return cat;
    }

    private String resolveSlug(String requestedSlug, String title) {
        String slug = StringUtils.hasText(requestedSlug) ? SlugUtil.toSlug(requestedSlug) : SlugUtil.toSlug(title);
        if (!StringUtils.hasText(slug)) {
            throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Unable to derive a valid slug");
        }
        return slug;
    }

    private void validateSafeUrl(String url) {
        if (!StringUtils.hasText(url)) {
            return;
        }
        String t = url.trim();
        if (t.startsWith("https://") || t.startsWith("http://") || t.startsWith("/api/content/public/")) {
            return;
        }
        throw new CourseException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "Invalid thumbnail URL scheme");
    }

    private String blankToNull(String val) {
        return StringUtils.hasText(val) ? val.trim() : null;
    }

    private Sort parseSort(String sort) {
        if (!StringUtils.hasText(sort)) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sort.split(",");
        String field = parts[0].trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            field = "createdAt";
        }
        Sort.Direction dir = parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim())
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;
        return Sort.by(dir, field);
    }
}
