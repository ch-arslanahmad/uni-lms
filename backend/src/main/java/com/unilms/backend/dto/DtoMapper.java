package com.unilms.backend.dto;

import com.unilms.backend.model.Department;
import com.unilms.backend.model.Announcement;
import com.unilms.backend.model.CourseEvent;
import com.unilms.backend.model.CourseMaterial;
import com.unilms.backend.model.Enrollment;
import com.unilms.backend.model.ExamDatesheet;
import com.unilms.backend.model.Program;
import com.unilms.backend.model.ProgramCurriculum;
import com.unilms.backend.model.Section;
import com.unilms.backend.model.Semester;
import com.unilms.backend.model.Subject;
import com.unilms.backend.model.TeacherSection;
import com.unilms.backend.model.TimetableSlot;
import com.unilms.backend.model.UserAccount;
import com.unilms.backend.model.Grade;
import com.unilms.backend.model.Assessment;
import com.unilms.backend.model.AssessmentQuestion;
import com.unilms.backend.model.AssessmentOption;
import com.unilms.backend.model.FileRecord;
import com.unilms.backend.model.Assignment;
import com.unilms.backend.model.Requirement;
import com.unilms.backend.model.DeadlineExtension;
import com.unilms.backend.model.AssignmentSubmission;
import com.unilms.backend.model.Question;
import com.unilms.backend.model.QuestionReply;
import com.unilms.backend.model.generated.DepartmentWrite;
import com.unilms.backend.model.generated.AnnouncementWrite;
import com.unilms.backend.model.generated.CourseEventWrite;
import com.unilms.backend.model.generated.CourseMaterialWrite;
import com.unilms.backend.model.generated.MaterialType;
import com.unilms.backend.model.generated.EnrollmentWrite;
import com.unilms.backend.model.generated.ExamDatesheetWrite;
import com.unilms.backend.model.generated.ExamType;
import com.unilms.backend.model.generated.ProgramCurriculumWrite;
import com.unilms.backend.model.generated.ProgramWrite;
import com.unilms.backend.model.generated.Role;
import com.unilms.backend.model.generated.SectionWrite;
import com.unilms.backend.model.generated.SemesterWrite;
import com.unilms.backend.model.generated.SubjectWrite;
import com.unilms.backend.model.generated.TeacherSectionWrite;
import com.unilms.backend.model.generated.TimetableDay;
import com.unilms.backend.model.generated.TimetableSlotWrite;
import com.unilms.backend.model.generated.UserAccountWrite;
import com.unilms.backend.model.generated.GradeWrite;
import com.unilms.backend.model.generated.AssessmentWrite;
import com.unilms.backend.model.generated.AssessmentQuestionWrite;
import com.unilms.backend.model.generated.AssessmentOptionWrite;
import com.unilms.backend.model.generated.FileRecordWrite;
import com.unilms.backend.model.generated.AssignmentWrite;
import com.unilms.backend.model.generated.RequirementWrite;
import com.unilms.backend.model.generated.RequirementType;
import com.unilms.backend.model.generated.DeadlineExtensionWrite;
import com.unilms.backend.model.generated.AssignmentSubmissionWrite;
import com.unilms.backend.model.generated.QuestionWrite;
import com.unilms.backend.model.generated.QuestionReplyWrite;
import com.unilms.backend.model.generated.QuestionStatus;
import com.unilms.backend.model.generated.QuestionVisibility;
import com.unilms.backend.model.generated.SubmissionMode;
import org.springframework.stereotype.Component;

@Component
public class DtoMapper {

    public AssessmentOption toModel(AssessmentOptionWrite w) {
        var m = new AssessmentOption();
        m.setLabel(w.getLabel());
        m.setIsCorrect(w.getIsCorrect());
        return m;
    }

    public com.unilms.backend.model.generated.AssessmentOption toDto(AssessmentOption m) {
        var d = new com.unilms.backend.model.generated.AssessmentOption();
        d.setAssessmentOptionId(m.getAssessmentOptionId());
        d.setAssessmentQuestionId(m.getAssessmentQuestionId());
        d.setLabel(m.getLabel());
        d.setIsCorrect(m.getIsCorrect());
        return d;
    }

    public Assignment toModel(AssignmentWrite w) {
        var m = new Assignment();
        m.setGradingWeightId(w.getGradingWeightId());
        m.setTitle(w.getTitle());
        m.setInstructions(w.getInstructions());
        m.setMaxMarks(w.getMaxMarks());
        m.setOpensAt(w.getOpensAt());
        m.setDeadline(w.getDeadline());
        return m;
    }

    public com.unilms.backend.model.generated.Assignment toDto(Assignment m) {
        var d = new com.unilms.backend.model.generated.Assignment();
        d.setAssignmentId(m.getAssignmentId());
        d.setSectionId(m.getSectionId());
        d.setGradingWeightId(m.getGradingWeightId());
        d.setTitle(m.getTitle());
        d.setInstructions(m.getInstructions());
        d.setMaxMarks(m.getMaxMarks());
        d.setOpensAt(m.getOpensAt());
        d.setDeadline(m.getDeadline());
        d.setPublishedAt(m.getPublishedAt());
        d.setCreatedBy(m.getCreatedBy());
        return d;
    }

    public Requirement toModel(RequirementWrite w) {
        var m = new Requirement();
        m.setRequirementType(w.getRequirementType().getValue());
        m.setIsRequired(w.getIsRequired());
        return m;
    }

    public com.unilms.backend.model.generated.Requirement toDto(Requirement m) {
        var d = new com.unilms.backend.model.generated.Requirement();
        d.setRequirementId(m.getRequirementId());
        d.setAssignmentId(m.getAssignmentId());
        d.setAssessmentId(m.getAssessmentId());
        d.setRequirementType(RequirementType.fromValue(m.getRequirementType()));
        d.setIsRequired(m.getIsRequired());
        return d;
    }

    public DeadlineExtension toModel(DeadlineExtensionWrite w) {
        var m = new DeadlineExtension();
        m.setStudentId(w.getStudentId());
        m.setExtendedUntil(w.getExtendedUntil());
        m.setReason(w.getReason());
        return m;
    }

    public com.unilms.backend.model.generated.DeadlineExtension toDto(DeadlineExtension m) {
        var d = new com.unilms.backend.model.generated.DeadlineExtension();
        d.setDeadlineExtensionId(m.getDeadlineExtensionId());
        d.setAssignmentId(m.getAssignmentId());
        d.setStudentId(m.getStudentId());
        d.setExtendedUntil(m.getExtendedUntil());
        d.setApprovedBy(m.getApprovedBy());
        d.setApprovedAt(m.getApprovedAt());
        d.setReason(m.getReason());
        return d;
    }

    public AssignmentSubmission toModel(AssignmentSubmissionWrite w) {
        var m = new AssignmentSubmission();
        m.setSubmissionMode(w.getSubmissionMode().getValue());
        m.setFirstSubmittedAt(w.getFirstSubmittedAt());
        m.setSubmittedAt(w.getSubmittedAt());
        return m;
    }

    public com.unilms.backend.model.generated.AssignmentSubmission toDto(AssignmentSubmission m) {
        var d = new com.unilms.backend.model.generated.AssignmentSubmission();
        d.setSubmissionId(m.getSubmissionId());
        d.setAssignmentId(m.getAssignmentId());
        d.setStudentId(m.getStudentId());
        d.setSubmissionMode(SubmissionMode.fromValue(m.getSubmissionMode()));
        d.setFirstSubmittedAt(m.getFirstSubmittedAt());
        d.setSubmittedAt(m.getSubmittedAt());
        d.setIsLocked(m.getIsLocked());
        return d;
    }

    public FileRecord toModel(FileRecordWrite w) {
        var m = new FileRecord();
        m.setOriginalName(w.getOriginalName());
        m.setMimeType(w.getMimeType());
        m.setByteSize(w.getByteSize());
        m.setSha256(w.getSha256());
        return m;
    }

    public com.unilms.backend.model.generated.FileRecord toDto(FileRecord m) {
        var d = new com.unilms.backend.model.generated.FileRecord();
        d.setFileRecordId(m.getFileRecordId());
        d.setSubmissionId(m.getSubmissionId());
        d.setAssessmentAttemptId(m.getAssessmentAttemptId());
        d.setAssessmentAnswerId(m.getAssessmentAnswerId());
        d.setAssessmentId(m.getAssessmentId());
        d.setLearningMaterialId(m.getLearningMaterialId());
        d.setOriginalName(m.getOriginalName());
        d.setStoredLocation(m.getStoredLocation());
        d.setMimeType(m.getMimeType());
        d.setByteSize(m.getByteSize());
        d.setSha256(m.getSha256());
        d.setUploadedAt(m.getUploadedAt());
        return d;
    }

    public Assessment toModel(AssessmentWrite w) {
        var m = new Assessment();
        m.setGradingWeightId(w.getGradingWeightId());
        m.setTitle(w.getTitle());
        m.setInstructions(w.getInstructions());
        m.setKind(w.getKind().getValue());
        m.setMode(w.getMode().getValue());
        m.setPhysicalRoom(w.getPhysicalRoom());
        m.setMaxMarks(w.getMaxMarks());
        m.setOpensAt(w.getOpensAt());
        m.setDeadline(w.getDeadline());
        return m;
    }

    public com.unilms.backend.model.generated.Assessment toDto(Assessment m) {
        var d = new com.unilms.backend.model.generated.Assessment();
        d.setAssessmentId(m.getAssessmentId());
        d.setSectionId(m.getSectionId());
        d.setGradingWeightId(m.getGradingWeightId());
        d.setTitle(m.getTitle());
        d.setInstructions(m.getInstructions());
        d.setKind(com.unilms.backend.model.generated.Assessment.KindEnum.fromValue(m.getKind()));
        d.setMode(com.unilms.backend.model.generated.Assessment.ModeEnum.fromValue(m.getMode()));
        d.setPhysicalRoom(m.getPhysicalRoom());
        d.setMaxMarks(m.getMaxMarks());
        d.setOpensAt(m.getOpensAt());
        d.setDeadline(m.getDeadline());
        d.setPublishedAt(m.getPublishedAt());
        d.setCreatedBy(m.getCreatedBy());
        return d;
    }

    public AssessmentQuestion toModel(AssessmentQuestionWrite w) {
        var m = new AssessmentQuestion();
        m.setPrompt(w.getPrompt());
        return m;
    }

    public com.unilms.backend.model.generated.AssessmentQuestion toDto(AssessmentQuestion m) {
        var d = new com.unilms.backend.model.generated.AssessmentQuestion();
        d.setAssessmentQuestionId(m.getAssessmentQuestionId());
        d.setAssessmentId(m.getAssessmentId());
        d.setPrompt(m.getPrompt());
        d.setCreatedAt(m.getCreatedAt());
        return d;
    }

    public com.unilms.backend.model.generated.AssessmentAttempt toDto(
        com.unilms.backend.model.AssessmentAttempt m
    ) {
        var d = new com.unilms.backend.model.generated.AssessmentAttempt();
        d.setAssessmentAttemptId(m.getAssessmentAttemptId());
        d.setAssessmentId(m.getAssessmentId());
        d.setStudentId(m.getStudentId());
        d.setSubmittedAt(m.getSubmittedAt());
        return d;
    }

    public com.unilms.backend.model.AssessmentAnswer toModel(
        com.unilms.backend.model.generated.AssessmentAnswerWrite w
    ) {
        var m = new com.unilms.backend.model.AssessmentAnswer();
        m.setAssessmentOptionId(w.getAssessmentOptionId());
        m.setTextAnswer(w.getTextAnswer());
        return m;
    }

    public com.unilms.backend.model.generated.AssessmentAnswer toDto(
        com.unilms.backend.model.AssessmentAnswer m
    ) {
        var d = new com.unilms.backend.model.generated.AssessmentAnswer();
        d.setAssessmentAnswerId(m.getAssessmentAnswerId());
        d.setAssessmentAttemptId(m.getAssessmentAttemptId());
        d.setAssessmentQuestionId(m.getAssessmentQuestionId());
        d.setAssessmentOptionId(m.getAssessmentOptionId());
        d.setTextAnswer(m.getTextAnswer());
        d.setMarksAwarded(m.getMarksAwarded());
        d.setComment(m.getComment());
        return d;
    }

    public com.unilms.backend.model.generated.VivaRecord toDto(
        com.unilms.backend.model.VivaRecord m
    ) {
        var d = new com.unilms.backend.model.generated.VivaRecord();
        d.setVivaRecordId(m.getVivaRecordId());
        d.setAssessmentAttemptId(m.getAssessmentAttemptId());
        d.setTeacherId(m.getTeacherId());
        d.setStatus(com.unilms.backend.model.generated.VivaRecord.StatusEnum.fromValue(m.getStatus()));
        d.setConductedAt(m.getConductedAt());
        d.setMarksAwarded(m.getMarksAwarded());
        d.setRoom(m.getRoom());
        d.setComment(m.getComment());
        return d;
    }

    public Grade toModel(GradeWrite w) {
        var m = new Grade();
        m.setMarksAwarded(w.getMarksAwarded());
        m.setFeedback(w.getFeedback());
        return m;
    }

    public com.unilms.backend.model.generated.Grade toDto(Grade m) {
        var d = new com.unilms.backend.model.generated.Grade();
        d.setGradeId(m.getGradeId());
        d.setSubmissionId(m.getSubmissionId());
        d.setAssessmentAttemptId(m.getAssessmentAttemptId());
        d.setGradedBy(m.getGradedBy());
        d.setMarksAwarded(m.getMarksAwarded());
        d.setFeedback(m.getFeedback());
        d.setGradedAt(m.getGradedAt());
        d.setPublishedAt(m.getPublishedAt());
        d.setUpdatedBy(m.getUpdatedBy());
        d.setUpdatedAt(m.getUpdatedAt());
        return d;
    }

    public Department toModel(DepartmentWrite w) {
        var m = new Department();
        m.setDepartmentCode(w.getDepartmentCode());
        m.setDepartmentName(w.getDepartmentName());
        return m;
    }

    public com.unilms.backend.model.generated.Department toDto(Department m) {
        var d = new com.unilms.backend.model.generated.Department();
        d.setDepartmentId(m.getDepartmentId());
        d.setDepartmentCode(m.getDepartmentCode());
        d.setDepartmentName(m.getDepartmentName());
        d.setCourseCount(m.getCourseCount());
        d.setTeacherCount(m.getTeacherCount());
        d.setStudentCount(m.getStudentCount());
        return d;
    }

    public UserAccount.Role toModelRole(Role r) {
        return r == null ? null : UserAccount.Role.fromValue(r.getValue());
    }

    public Role toDtoRole(UserAccount.Role r) {
        return r == null ? null : Role.fromValue(r.toValue());
    }

    public UserAccount toModel(UserAccountWrite w) {
        var m = new UserAccount();
        m.setDepartmentId(w.getDepartmentId());
        m.setUsername(w.getUsername());
        m.setEmail(w.getEmail());
        m.setFullName(w.getFullName());
        m.setGlobalRole(toModelRole(w.getGlobalRole()));
        m.setPasswordHash(w.getPasswordHash());
        m.setDisabled(w.getDisabled());
        m.setCreatedAt(w.getCreatedAt());
        return m;
    }

    public com.unilms.backend.model.generated.UserAccount toDto(UserAccount m) {
        if (m == null) {
            return null;
        }
        var d = new com.unilms.backend.model.generated.UserAccount();
        d.setUserId(m.getUserId());
        d.setDepartmentId(m.getDepartmentId());
        d.setUsername(m.getUsername());
        d.setEmail(m.getEmail());
        d.setFullName(m.getFullName());
        d.setGlobalRole(toDtoRole(m.getGlobalRole()));
        d.setDisabled(m.getDisabled());
        d.setCreatedAt(m.getCreatedAt());
        d.setDepartmentName(m.getDepartmentName());
        return d;
    }

    public Program toModel(ProgramWrite w) {
        var m = new Program();
        m.setDepartmentId(w.getDepartmentId());
        m.setProgramCode(w.getProgramCode());
        m.setProgramType(w.getProgramType());
        m.setName(w.getName());
        m.setDurationYears(w.getDurationYears());
        m.setTotalSemesters(w.getTotalSemesters());
        return m;
    }

    public com.unilms.backend.model.generated.Program toDto(Program m) {
        var d = new com.unilms.backend.model.generated.Program();
        d.setProgramId(m.getProgramId());
        d.setDepartmentId(m.getDepartmentId());
        d.setProgramCode(m.getProgramCode());
        d.setProgramType(m.getProgramType());
        d.setName(m.getName());
        d.setDurationYears(m.getDurationYears());
        d.setTotalSemesters(m.getTotalSemesters());
        return d;
    }

    public Subject toModel(SubjectWrite w) {
        var m = new Subject();
        m.setDepartmentId(w.getDepartmentId());
        m.setCode(w.getCode());
        m.setTitle(w.getTitle());
        m.setCreditHours(w.getCreditHours());
        return m;
    }

    public com.unilms.backend.model.generated.Subject toDto(Subject m) {
        var d = new com.unilms.backend.model.generated.Subject();
        d.setSubjectId(m.getSubjectId());
        d.setDepartmentId(m.getDepartmentId());
        d.setCode(m.getCode());
        d.setTitle(m.getTitle());
        d.setCreditHours(m.getCreditHours());
        d.setDepartmentCode(m.getDepartmentCode());
        return d;
    }

    public ProgramCurriculum toModel(ProgramCurriculumWrite w) {
        var m = new ProgramCurriculum();
        m.setProgramId(w.getProgramId());
        m.setSubjectId(w.getSubjectId());
        m.setProgramSemesterNo(w.getProgramSemesterNo());
        return m;
    }

    public com.unilms.backend.model.generated.ProgramCurriculum toDto(ProgramCurriculum m) {
        var d = new com.unilms.backend.model.generated.ProgramCurriculum();
        d.setProgramCurriculumId(m.getProgramCurriculumId());
        d.setProgramId(m.getProgramId());
        d.setSubjectId(m.getSubjectId());
        d.setProgramSemesterNo(m.getProgramSemesterNo());
        d.setSubjectCode(m.getSubjectCode());
        d.setSubjectTitle(m.getSubjectTitle());
        d.setCreditHours(m.getCreditHours());
        return d;
    }

    public Semester toModel(SemesterWrite w) {
        var m = new Semester();
        m.setSemesterNo(w.getSemesterNo());
        m.setStartDate(w.getStartDate());
        m.setEndDate(w.getEndDate());
        m.setIsCurrent(w.getIsCurrent());
        return m;
    }

    public com.unilms.backend.model.generated.Semester toDto(Semester m) {
        var d = new com.unilms.backend.model.generated.Semester();
        d.setSemesterId(m.getSemesterId());
        d.setSemesterNo(m.getSemesterNo());
        d.setStartDate(m.getStartDate());
        d.setEndDate(m.getEndDate());
        d.setIsCurrent(m.getIsCurrent());
        d.setTermYear(m.getTermYear());
        d.setDatesheetPublished(m.getDatesheetPublished());
        return d;
    }

    public Section toModel(SectionWrite w) {
        var m = new Section();
        m.setSubjectId(w.getSubjectId());
        m.setSemesterId(w.getSemesterId());
        m.setProgramId(w.getProgramId());
        m.setSectionCode(w.getSectionCode());
        m.setResultsPublishedAt(w.getResultsPublishedAt());
        m.setPublishedBy(w.getPublishedBy());
        return m;
    }

    public com.unilms.backend.model.generated.Section toDto(Section m) {
        if (m == null) {
            return null;
        }
        var d = new com.unilms.backend.model.generated.Section();
        d.setSectionId(m.getSectionId());
        d.setSubjectId(m.getSubjectId());
        d.setSemesterId(m.getSemesterId());
        d.setProgramId(m.getProgramId());
        d.setSectionCode(m.getSectionCode());
        d.setSubjectCode(m.getSubjectCode());
        d.setSubjectTitle(m.getSubjectTitle());
        d.setProgramCode(m.getProgramCode());
        d.setTermName(m.getTermName());
        d.setTeacherName(m.getTeacherName());
        d.setEnrolledCount(m.getEnrolledCount());
        d.setResultsPublishedAt(m.getResultsPublishedAt());
        d.setPublishedBy(m.getPublishedBy());
        return d;
    }

    public TeacherSection toModel(TeacherSectionWrite w) {
        var m = new TeacherSection();
        m.setSectionId(w.getSectionId());
        m.setTeacherId(w.getTeacherId());
        m.setAssignedBy(w.getAssignedBy());
        m.setAssignedAt(w.getAssignedAt());
        return m;
    }

    public com.unilms.backend.model.generated.TeacherSection toDto(TeacherSection m) {
        var d = new com.unilms.backend.model.generated.TeacherSection();
        d.setTeacherSectionId(m.getTeacherSectionId());
        d.setSectionId(m.getSectionId());
        d.setTeacherId(m.getTeacherId());
        d.setAssignedBy(m.getAssignedBy());
        d.setAssignedAt(m.getAssignedAt());
        return d;
    }

    public Announcement toModel(AnnouncementWrite w) {
        var m = new Announcement();
        m.setTitle(w.getTitle());
        m.setBody(w.getBody());
        return m;
    }

    public com.unilms.backend.model.generated.Announcement toDto(
        Announcement m
    ) {
        var d = new com.unilms.backend.model.generated.Announcement();
        d.setAnnouncementId(m.getAnnouncementId());
        d.setSectionId(m.getSectionId());
        d.setTitle(m.getTitle());
        d.setBody(m.getBody());
        d.setCreatedBy(m.getCreatedBy());
        d.setCreatedAt(m.getCreatedAt());
        return d;
    }

    public CourseMaterial toModel(CourseMaterialWrite w) {
        var m = new CourseMaterial();
        m.setName(w.getName());
        m.setMaterialType(w.getMaterialType().getValue());
        m.setExternalUrl(w.getExternalUrl());
        return m;
    }

    public com.unilms.backend.model.generated.CourseMaterial toDto(
        CourseMaterial m
    ) {
        var d = new com.unilms.backend.model.generated.CourseMaterial();
        d.setMaterialId(m.getMaterialId());
        d.setSectionId(m.getSectionId());
        d.setName(m.getName());
        d.setMaterialType(MaterialType.fromValue(m.getMaterialType()));
        d.setExternalUrl(m.getExternalUrl());
        d.setFileId(m.getFileId() != null ? m.getFileId().longValue() : null);
        d.setUploadedBy(m.getUploadedBy());
        d.setCreatedAt(m.getCreatedAt());
        return d;
    }

    public CourseEvent toModel(CourseEventWrite w) {
        var m = new CourseEvent();
        m.setTitle(w.getTitle());
        m.setStartAt(w.getStartAt());
        m.setEndAt(w.getEndAt());
        m.setRoom(w.getRoom());
        return m;
    }

    public com.unilms.backend.model.generated.CourseEvent toDto(
        CourseEvent m
    ) {
        var d = new com.unilms.backend.model.generated.CourseEvent();
        d.setEventId(m.getEventId());
        d.setSectionId(m.getSectionId());
        d.setTitle(m.getTitle());
        d.setStartAt(m.getStartAt());
        d.setEndAt(m.getEndAt());
        d.setRoom(m.getRoom());
        d.setCreatedBy(m.getCreatedBy());
        return d;
    }

    public ExamDatesheet toModel(ExamDatesheetWrite w) {
        var m = new ExamDatesheet();
        m.setExamType(w.getExamType().getValue());
        m.setExamDate(w.getExamDate());
        m.setStartTime(java.time.LocalTime.parse(w.getStartTime()));
        m.setEndTime(java.time.LocalTime.parse(w.getEndTime()));
        m.setRoom(w.getRoom());
        return m;
    }

    public com.unilms.backend.model.generated.ExamDatesheet toDto(
        ExamDatesheet m
    ) {
        var d = new com.unilms.backend.model.generated.ExamDatesheet();
        d.setExamDatesheetId(m.getExamDatesheetId());
        d.setSemesterId(m.getSemesterId());
        d.setSectionId(m.getSectionId());
        d.setExamType(ExamType.fromValue(m.getExamType()));
        d.setExamDate(m.getExamDate());
        d.setStartTime(m.getStartTime().toString());
        d.setEndTime(m.getEndTime().toString());
        d.setRoom(m.getRoom());
        d.setPublishedAt(m.getPublishedAt());
        d.setPublishedBy(m.getPublishedBy());
        d.setClassCode(m.getClassCode());
        d.setDayOfWeek(m.getDayOfWeek());
        d.setSubjectCode(m.getSubjectCode());
        d.setSubjectTitle(m.getSubjectTitle());
        return d;
    }

    public Enrollment toModel(EnrollmentWrite w) {
        var m = new Enrollment();
        m.setSectionId(w.getSectionId());
        m.setStudentId(w.getStudentId());
        m.setEnrolledAt(w.getEnrolledAt());
        return m;
    }

    public com.unilms.backend.model.generated.Enrollment toDto(Enrollment m) {
        var d = new com.unilms.backend.model.generated.Enrollment();
        d.setEnrollmentId(m.getEnrollmentId());
        // Join-based reads fill the nested objects, not the flat FK fields.
        d.setSectionId(m.getSectionId() != null ? m.getSectionId()
            : m.getSection() != null ? m.getSection().getSectionId() : null);
        d.setStudentId(m.getStudentId() != null ? m.getStudentId()
            : m.getStudent() != null ? m.getStudent().getUserId() : null);
        d.setEnrolledAt(m.getEnrolledAt());
        d.setSection(toDto(m.getSection()));
        d.setStudent(toDto(m.getStudent()));
        d.setTermName(m.getTermName());
        d.setTeacherName(m.getTeacherName());
        d.setSubjectCode(m.getSubjectCode());
        d.setSubjectTitle(m.getSubjectTitle());
        d.setCreditHours(m.getCreditHours());
        d.setSemesterNo(m.getSemesterNo());
        return d;
    }

    public TimetableSlot toModel(TimetableSlotWrite w) {
        var m = new TimetableSlot();
        m.setSectionId(w.getSectionId());
        m.setTeacherId(w.getTeacherId());
        m.setDayOfWeek(w.getDayOfWeek().getValue());
        m.setStartTime(java.time.LocalTime.parse(w.getStartTime()));
        m.setEndTime(java.time.LocalTime.parse(w.getEndTime()));
        m.setRoom(w.getRoom());
        m.setEffectiveFrom(w.getEffectiveFrom());
        m.setEffectiveUntil(w.getEffectiveUntil());
        return m;
    }

    public com.unilms.backend.model.generated.TimetableSlot toDto(TimetableSlot m) {
        var d = new com.unilms.backend.model.generated.TimetableSlot();
        d.setSlotId(m.getSlotId());
        d.setSectionId(m.getSectionId());
        d.setTeacherId(m.getTeacherId());
        d.setDayOfWeek(TimetableDay.fromValue(m.getDayOfWeek()));
        d.setStartTime(m.getStartTime().toString());
        d.setEndTime(m.getEndTime().toString());
        d.setRoom(m.getRoom());
        d.setEffectiveFrom(m.getEffectiveFrom());
        d.setEffectiveUntil(m.getEffectiveUntil());
        d.setCreatedBy(m.getCreatedBy());
        return d;
    }

    public Question toModel(QuestionWrite w) {
        var m = new Question();
        m.setTitle(w.getTitle());
        m.setBody(w.getBody());
        m.setVisibility(
            w.getVisibility() == null ? null : w.getVisibility().getValue()
        );
        m.setAssignmentId(w.getAssignmentId());
        m.setAssessmentId(w.getAssessmentId());
        return m;
    }

    public com.unilms.backend.model.generated.Question toDto(Question m) {
        if (m == null) {
            return null;
        }
        var d = new com.unilms.backend.model.generated.Question();
        d.setQuestionId(m.getQuestionId());
        d.setSectionId(m.getSectionId());
        d.setAssignmentId(m.getAssignmentId());
        d.setAssessmentId(m.getAssessmentId());
        d.setStudentId(m.getStudentId());
        d.setTitle(m.getTitle());
        d.setBody(m.getBody());
        d.setStatus(
            m.getStatus() == null ? null : QuestionStatus.fromValue(m.getStatus())
        );
        d.setVisibility(
            m.getVisibility() == null
                ? null
                : QuestionVisibility.fromValue(m.getVisibility())
        );
        d.setCreatedAt(m.getCreatedAt());
        d.setResolvedAt(m.getResolvedAt());
        d.setReply(toDto(m.getReply()));
        return d;
    }

    public QuestionReply toModel(QuestionReplyWrite w) {
        var m = new QuestionReply();
        m.setBody(w.getBody());
        return m;
    }

    public com.unilms.backend.model.generated.QuestionReply toDto(
        QuestionReply m
    ) {
        if (m == null) {
            return null;
        }
        var d = new com.unilms.backend.model.generated.QuestionReply();
        d.setQuestionReplyId(m.getQuestionReplyId());
        d.setQuestionId(m.getQuestionId());
        d.setAuthorId(m.getAuthorId());
        d.setBody(m.getBody());
        d.setCreatedAt(m.getCreatedAt());
        return d;
    }
}
