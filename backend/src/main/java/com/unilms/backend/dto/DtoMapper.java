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
import org.springframework.stereotype.Component;

@Component
public class DtoMapper {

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
}
