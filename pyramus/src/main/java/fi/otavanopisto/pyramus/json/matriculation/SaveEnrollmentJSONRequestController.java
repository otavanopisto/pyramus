package fi.otavanopisto.pyramus.json.matriculation;

import java.util.Date;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import javax.enterprise.inject.spi.CDI;

import org.apache.commons.lang3.EnumUtils;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;

import fi.internetix.smvc.SmvcRuntimeException;
import fi.internetix.smvc.controllers.JSONRequestContext;
import fi.otavanopisto.pyramus.dao.DAOFactory;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamAttendanceDAO;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamDAO;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamEnrollmentChangeLogDAO;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamEnrollmentDAO;
import fi.otavanopisto.pyramus.dao.students.StudentDAO;
import fi.otavanopisto.pyramus.dao.users.StaffMemberDAO;
import fi.otavanopisto.pyramus.domainmodel.matriculation.DegreeType;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExam;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExamAttendance;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExamEnrollment;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExamEnrollmentDegreeStructure;
import fi.otavanopisto.pyramus.domainmodel.matriculation.SchoolType;
import fi.otavanopisto.pyramus.domainmodel.students.Student;
import fi.otavanopisto.pyramus.domainmodel.users.StaffMember;
import fi.otavanopisto.pyramus.framework.JSONRequestController;
import fi.otavanopisto.pyramus.framework.MatriculationUtils;
import fi.otavanopisto.pyramus.framework.PyramusStatusCode;
import fi.otavanopisto.pyramus.framework.UserRole;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamAttendanceFunding;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamAttendanceStatus;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentChangeLogType;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentFlag;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentState;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamGrade;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamSubject;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamTerm;
import fi.otavanopisto.pyramus.rest.controller.MatriculationController;
import fi.otavanopisto.pyramus.views.matriculation.EditEnrollmentViewController;

public class SaveEnrollmentJSONRequestController extends JSONRequestController {
  
  private static final Long NEW_ROW_ID = Long.valueOf(-1); 
  
  public void process(JSONRequestContext requestContext) {
    StaffMemberDAO staffMemberDAO = DAOFactory.getInstance().getStaffMemberDAO();
    StudentDAO studentDAO = DAOFactory.getInstance().getStudentDAO();
    MatriculationExamDAO examDAO = DAOFactory.getInstance().getMatriculationExamDAO();
    MatriculationExamEnrollmentDAO enrollmentDAO = DAOFactory.getInstance().getMatriculationExamEnrollmentDAO();
    MatriculationExamAttendanceDAO attendanceDAO = DAOFactory.getInstance().getMatriculationExamAttendanceDAO();
    MatriculationExamEnrollmentChangeLogDAO matriculationExamEnrollmentChangeLogDAO = DAOFactory.getInstance().getMatriculationExamEnrollmentChangeLogDAO();

    StaffMember loggedUser = staffMemberDAO.findById(requestContext.getLoggedUserId());

    MatriculationExamEnrollmentState enrollmentState = MatriculationExamEnrollmentState.valueOf(
        requestContext.getString("state"));

    // Candidate number is only editable when form state is FILLED_ON_BEHALF and it needs to be positive integer
    Integer candidateNumber = requestContext.getInteger("candidateNumber");
    if (candidateNumber != null && candidateNumber <= 0) {
      candidateNumber = null;
    }
    
    Set<MatriculationExamEnrollmentFlag> flags = new HashSet<>();
    for (MatriculationExamEnrollmentFlag flag : MatriculationExamEnrollmentFlag.values()) {
      if ("1".equals(requestContext.getString(String.format("flag.%s", flag.name())))) {
        flags.add(flag);
      }
    }
    
    Long enrollmentId = requestContext.getLong("enrollment");
    MatriculationExamEnrollment enrollment = enrollmentId != null ? enrollmentDAO.findById(enrollmentId) : null;
    if (enrollment != null) {
      // Edit existing enrollment

      EnumSet<MatriculationExamEnrollmentState> allowedStates = EditEnrollmentViewController.getAllowedStates(loggedUser, enrollment.getState());

      if (!allowedStates.contains(enrollmentState)) {
        throw new SmvcRuntimeException(PyramusStatusCode.UNDEFINED, "Cannot change state to the requested one");
      }
      
      if (!isValidCandidateNumber(enrollment.getExam(), candidateNumber, enrollment)) {
        throw new SmvcRuntimeException(PyramusStatusCode.UNDEFINED, "Candidate number is in use");
      }

      enrollment = enrollmentDAO.update(
          enrollment,
          SchoolType.valueOf(requestContext.getString("enrollAs")),
          DegreeType.valueOf(requestContext.getString("degreeType")),
          ObjectUtils.firstNonNull(requestContext.getInteger("numMandatoryCourses"), 0),
          requestContext.getBoolean("restartExam"),
          ObjectUtils.firstNonNull(requestContext.getString("location"), ""),
          ObjectUtils.firstNonNull(requestContext.getString("contactInfoChange"), ""),
          ObjectUtils.firstNonNull(requestContext.getString("message"), ""),
          requestContext.getBoolean("canPublishName"),
          enrollment.getStudent(),
          MatriculationExamEnrollmentDegreeStructure.valueOf(requestContext.getString("degreeStructure")),
          ObjectUtils.firstNonNull(requestContext.getString("opintopolkuUrl"), "")
      );
    }
    else {
      // Create new enrollment
      
      Long studentId = requestContext.getLong("student");
      Student student = studentId != null ? studentDAO.findById(studentId) : null;
      if (student == null) {
        throw new SmvcRuntimeException(PyramusStatusCode.UNDEFINED, "Student not found");
      }
      
      Long examId = requestContext.getLong("examId");
      MatriculationExam exam = examId != null ? examDAO.findById(examId) : null;
      if (exam == null) {
        throw new SmvcRuntimeException(PyramusStatusCode.UNDEFINED, "Exam not found");
      }
      
      if (!isValidCandidateNumber(exam, candidateNumber, enrollment)) {
        throw new SmvcRuntimeException(PyramusStatusCode.UNDEFINED, "Candidate number is in use");
      }

      enrollment = enrollmentDAO.create(
          exam,
          SchoolType.valueOf(requestContext.getString("enrollAs")),
          DegreeType.valueOf(requestContext.getString("degreeType")),
          ObjectUtils.firstNonNull(requestContext.getInteger("numMandatoryCourses"), 0),
          requestContext.getBoolean("restartExam"),
          ObjectUtils.firstNonNull(requestContext.getString("location"), ""),
          ObjectUtils.firstNonNull(requestContext.getString("contactInfoChange"), ""),
          ObjectUtils.firstNonNull(requestContext.getString("message"), ""),
          requestContext.getBoolean("canPublishName"),
          student,
          enrollmentState,
          MatriculationExamEnrollmentDegreeStructure.valueOf(requestContext.getString("degreeStructure")),
          new Date(),
          ObjectUtils.firstNonNull(requestContext.getString("opintopolkuUrl"), "")
      );
    }

    MatriculationUtils.syncronizePersonFlags(enrollment.getStudent().getPerson(), flags);
    
    if (enrollmentState == MatriculationExamEnrollmentState.FILLED_ON_BEHALF) {
      enrollment = enrollmentDAO.updateCandidateNumber(enrollment, candidateNumber);
    }

    MatriculationExamEnrollmentChangeLogType changeLogChangeType = MatriculationExamEnrollmentChangeLogType.ENROLLMENT_UPDATED;
    MatriculationExamEnrollmentState changeLogNewState = null;

    if (enrollmentState != enrollment.getState()) {
      changeLogNewState = enrollmentState;
      enrollment = enrollmentDAO.updateState(enrollment, enrollmentState);
    }

    StaffMember handler = requestContext.getLong("handler") != null ? staffMemberDAO.findById(requestContext.getLong("handler")) : null;
    enrollment = enrollmentDAO.updateHandler(enrollment, handler);

    String handlerNotes = StringUtils.isNotBlank(requestContext.getString("handlerNotes")) ? requestContext.getString("handlerNotes") : null;
    enrollment = enrollmentDAO.updateHandlerNotes(enrollment, handlerNotes);
    
    String changeLogMessage = StringUtils.isNotBlank(requestContext.getString("changeLogMessage")) ? requestContext.getString("changeLogMessage") : null;
    matriculationExamEnrollmentChangeLogDAO.create(enrollment, loggedUser, changeLogChangeType, changeLogNewState, changeLogMessage);

    Integer enrolledAttendances = requestContext.getInteger("enrolledAttendances.rowCount");
    if (enrolledAttendances == null) {
      enrolledAttendances = 0;
    }
    for (int i=0; i<enrolledAttendances; i++) {
      Long attendanceId = requestContext.getLong("enrolledAttendances." + i + ".attendanceId");
      attendanceId = attendanceId != null ? attendanceId : -1;
      
      MatriculationExamSubject subject =
        MatriculationExamSubject.valueOf(requestContext.getString("enrolledAttendances." + i + ".subject"));
      Boolean mandatory = parseMandatory(requestContext.getString("enrolledAttendances." + i + ".mandatority"));
      boolean repeat =
        "REPEAT".equals(requestContext.getString("enrolledAttendances." + i + ".repeat"));
      MatriculationExamAttendanceFunding funding = parseFunding(requestContext.getString("enrolledAttendances." + i + ".funding"));      

      MatriculationExamAttendance examAttendance;
      if (NEW_ROW_ID.equals(attendanceId)) {
        // NOTE: new ENROLLED attendances are tied to the year and term defined in the exam properties
        MatriculationExam matriculationExam = enrollment.getExam();
        Integer year = matriculationExam.getExamYear();
        MatriculationExamTerm term = matriculationExam.getExamTerm();
        
        examAttendance = attendanceDAO.create(enrollment, subject, mandatory, repeat,
            year, term, MatriculationExamAttendanceStatus.ENROLLED, funding, null);
      } else {
        examAttendance = attendanceDAO.findById(attendanceId);
        examAttendance = attendanceDAO.update(examAttendance, enrollment, subject, mandatory, repeat,
            examAttendance.getYear(), examAttendance.getTerm(), examAttendance.getStatus(), funding, examAttendance.getGrade());
      }
    }
    
    Integer finishedAttendances = requestContext.getInteger("finishedAttendances.rowCount");
    if (finishedAttendances == null) {
      finishedAttendances = 0;
    }
    for (int i=0; i<finishedAttendances; i++) {
      Long attendanceId = requestContext.getLong("finishedAttendances." + i + ".attendanceId");
      attendanceId = attendanceId != null ? attendanceId : -1;

      String termString = requestContext.getString("finishedAttendances." + i + ".term");
      MatriculationExamTerm term = StringUtils.isNotBlank(termString) ? MatriculationExamTerm.valueOf(termString.substring(0, 6)) : null;
      Integer year = StringUtils.isNotBlank(termString) ? Integer.parseInt(termString.substring(6)) : null;
      MatriculationExamSubject subject =
        MatriculationExamSubject.valueOf(requestContext.getString("finishedAttendances." + i + ".subject"));
      Boolean mandatory = parseMandatory(requestContext.getString("finishedAttendances." + i + ".mandatority"));
      MatriculationExamGrade grade =
          EnumUtils.getEnum(MatriculationExamGrade.class, requestContext.getString("finishedAttendances." + i + ".grade"));
      MatriculationExamAttendanceFunding funding = parseFunding(requestContext.getString("finishedAttendances." + i + ".funding"));      
      
      if (NEW_ROW_ID.equals(attendanceId)) {
        attendanceDAO.create(enrollment, subject, mandatory, null, year, term,
          MatriculationExamAttendanceStatus.FINISHED, funding, grade);
      } else {
        MatriculationExamAttendance examAttendance = attendanceDAO.findById(attendanceId);
        attendanceDAO.update(examAttendance, enrollment, subject, mandatory, null, year, term,
            MatriculationExamAttendanceStatus.FINISHED, funding, grade);
      }
    }
    
    Integer plannedAttendances = requestContext.getInteger("plannedAttendances.rowCount");
    if (plannedAttendances == null) {
      plannedAttendances = 0;
    }
    for (int i=0; i<plannedAttendances; i++) {
      Long attendanceId = requestContext.getLong("plannedAttendances." + i + ".attendanceId");
      attendanceId = attendanceId != null ? attendanceId : -1;

      String termString = requestContext.getString("plannedAttendances." + i + ".term");
      MatriculationExamTerm term = MatriculationExamTerm.valueOf(termString.substring(0, 6));
      int year = Integer.parseInt(termString.substring(6));
      MatriculationExamSubject subject =
        MatriculationExamSubject.valueOf(requestContext.getString("plannedAttendances." + i + ".subject"));
      Boolean mandatory = parseMandatory(requestContext.getString("plannedAttendances." + i + ".mandatority"));
      MatriculationExamAttendanceFunding funding = parseFunding(requestContext.getString("plannedAttendances." + i + ".funding"));      

      if (NEW_ROW_ID.equals(attendanceId)) {
        attendanceDAO.create(enrollment, subject, mandatory, null, year, term,
          MatriculationExamAttendanceStatus.PLANNED, funding, null);
      } else {
        MatriculationExamAttendance examAttendance = attendanceDAO.findById(attendanceId);
        attendanceDAO.update(examAttendance, enrollment, subject, mandatory, null, year, term,
            MatriculationExamAttendanceStatus.PLANNED, funding, null);
      }
    }
    
    // Send notification if the state has changed
    if (changeLogNewState != null) {
      MatriculationController matriculationController = CDI.current().select(MatriculationController.class).get();
      matriculationController.sendNotificationOnStateChange(requestContext.getRequest(), enrollment);
    }
    
    requestContext.setRedirectURL(requestContext.getRequest().getContextPath() + String.format("/matriculation/edit.page?enrollment=%d", enrollment.getId()));
  }

  private boolean isValidCandidateNumber(MatriculationExam exam, Integer candidateNumber,
      MatriculationExamEnrollment enrollment) {
    if (candidateNumber != null) {
      MatriculationExamEnrollmentDAO enrollmentDAO = DAOFactory.getInstance().getMatriculationExamEnrollmentDAO();
      MatriculationExamEnrollment existingEnrollment = enrollmentDAO.findByExamAndCandidateNumber(exam, candidateNumber);

      // Valid, if there is no enrollment found with the candidate number or if we're modifying the same enrollment.
      // If enrollment parameter is null, it implies we're creating a new enrollment.
      return existingEnrollment == null || 
          (enrollment != null && existingEnrollment.getId().equals(enrollment.getId()));
    }
    else {
      // CandidateNumber is allowed to be null
      return true;
    }
  }

  private MatriculationExamAttendanceFunding parseFunding(String value) {
    return StringUtils.isNotBlank(value) ? MatriculationExamAttendanceFunding.valueOf(value) : null;
  }
  
  private Boolean parseMandatory(String value) {
    return "MANDATORY".equals(value) ? Boolean.TRUE : 
      "OPTIONAL".equals(value) ? Boolean.FALSE : null;
  }
  
  public UserRole[] getAllowedRoles() {
    return new UserRole[] { UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.STUDY_PROGRAMME_LEADER };
  }

}
