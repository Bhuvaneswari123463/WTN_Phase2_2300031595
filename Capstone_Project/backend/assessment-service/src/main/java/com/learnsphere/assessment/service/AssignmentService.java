package com.learnsphere.assessment.service;

import com.learnsphere.assessment.dto.request.AssessmentRequests.AssignmentRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.GradeSubmissionRequest;
import com.learnsphere.assessment.dto.request.AssessmentRequests.RequestRevisionRequest;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AssignmentResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.AssignmentStatisticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.CourseAssessmentAnalyticsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.FileAttachmentResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.InstructorAssessmentStatsResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.MyAssignmentSummaryResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.PageResponse;
import com.learnsphere.assessment.dto.response.AssessmentResponses.SubmissionResponse;
import com.learnsphere.assessment.entity.AssessmentEnums.SubmissionStatus;
import com.learnsphere.assessment.entity.AssessmentFile;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

public interface AssignmentService {

    AssignmentResponse createAssignment(String actorId, String actorRole, AssignmentRequest request);
    AssignmentResponse updateAssignment(String assignmentId, String actorId, String actorRole, AssignmentRequest request);
    AssignmentResponse publishAssignment(String assignmentId, String actorId, String actorRole);
    AssignmentResponse archiveAssignment(String assignmentId, String actorId, String actorRole);
    void deleteDraftAssignment(String assignmentId, String actorId, String actorRole);
    AssignmentResponse getAssignment(String assignmentId, String actorId, String actorRole);
    List<AssignmentResponse> listCourseAssignments(String courseId, String actorId, String actorRole);
    List<MyAssignmentSummaryResponse> listMyCourseAssignments(String studentId, String courseId);
    FileAttachmentResponse uploadAssignmentAttachment(String assignmentId, String actorId, String actorRole, MultipartFile file, String title);

    SubmissionResponse submitAssignment(String assignmentId, String studentId, String textAnswer, List<MultipartFile> files);
    List<SubmissionResponse> getMySubmissions(String assignmentId, String studentId);
    PageResponse<SubmissionResponse> listSubmissions(String assignmentId, String actorId, String actorRole, SubmissionStatus status, String q, int page, int size);
    SubmissionResponse getSubmission(String submissionId, String actorId, String actorRole);
    SubmissionResponse gradeSubmission(String submissionId, String actorId, String actorRole, GradeSubmissionRequest request);
    SubmissionResponse requestRevision(String submissionId, String actorId, String actorRole, RequestRevisionRequest request);
    AssignmentStatisticsResponse getAssignmentStatistics(String assignmentId, String actorId, String actorRole);

    AssessmentFile authorizeFileDownload(String fileId, String actorId, String actorRole);
    CourseAssessmentAnalyticsResponse getCourseAnalytics(String courseId, String actorId, String actorRole);
    InstructorAssessmentStatsResponse getInstructorStats(String instructorId);
}
