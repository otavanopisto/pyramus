package fi.otavanopisto.pyramus.views.matriculation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import fi.internetix.smvc.Severity;
import fi.internetix.smvc.controllers.PageRequestContext;
import fi.otavanopisto.pyramus.binary.ytl.YTLController;
import fi.otavanopisto.pyramus.dao.DAOFactory;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamAttendanceDAO;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamDAO;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamEnrollmentChangeLogDAO;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationExamEnrollmentDAO;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationPersonFlagDAO;
import fi.otavanopisto.pyramus.dao.students.StudentDAO;
import fi.otavanopisto.pyramus.dao.students.StudentGroupDAO;
import fi.otavanopisto.pyramus.dao.users.StaffMemberDAO;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExam;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExamAttendance;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExamEnrollment;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationExamEnrollmentChangeLog;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationPersonFlag;
import fi.otavanopisto.pyramus.domainmodel.students.Student;
import fi.otavanopisto.pyramus.domainmodel.students.StudentGroup;
import fi.otavanopisto.pyramus.domainmodel.students.StudentGroupUser;
import fi.otavanopisto.pyramus.domainmodel.users.Role;
import fi.otavanopisto.pyramus.domainmodel.users.StaffMember;
import fi.otavanopisto.pyramus.framework.PyramusViewController;
import fi.otavanopisto.pyramus.framework.UserRole;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentFlag;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentState;
import net.sf.json.JSONArray;

public class EditEnrollmentViewController extends PyramusViewController {
  
  public void process(PageRequestContext pageRequestContext) {
    pageRequestContext.setIncludeJSP("/templates/matriculation/management-edit-enrollment.jsp");

    MatriculationExamDAO examDAO = DAOFactory.getInstance().getMatriculationExamDAO();
    MatriculationExamAttendanceDAO attendanceDAO = DAOFactory.getInstance().getMatriculationExamAttendanceDAO();
    MatriculationExamEnrollmentDAO enrollmentDAO = DAOFactory.getInstance().getMatriculationExamEnrollmentDAO();
    MatriculationExamEnrollmentChangeLogDAO enrollmentChangeLogDAO = DAOFactory.getInstance().getMatriculationExamEnrollmentChangeLogDAO();
    MatriculationPersonFlagDAO matriculationPersonFlagDAO = DAOFactory.getInstance().getMatriculationPersonFlagDAO();
    StaffMemberDAO staffMemberDAO = DAOFactory.getInstance().getStaffMemberDAO();
    StudentDAO studentDAO = DAOFactory.getInstance().getStudentDAO();
    StudentGroupDAO studentGroupDAO = DAOFactory.getInstance().getStudentGroupDAO();

    StaffMember loggedUser = staffMemberDAO.findById(pageRequestContext.getLoggedUserId());

    String formMode;
    Student student;
    // The staff member which should be included as an option for the handler of the enrollment
    StaffMember selectedHandler;
    MatriculationExamEnrollmentState currentEnrollmentState;
    List<MatriculationExamWithParticipationInfo> exams = null;

    Long enrollmentId = pageRequestContext.getLong("enrollment");
    MatriculationExamEnrollment enrollment = enrollmentId != null ? enrollmentDAO.findById(enrollmentId) : null;
    if (enrollment != null) {
      formMode = "EDIT";
      student = enrollment.getStudent();
      selectedHandler = enrollment.getHandler() != null ? enrollment.getHandler() : null;
      currentEnrollmentState = enrollment.getState();
    }
    else {
      // Creating new enrollment on behalf of the student
      formMode = "NEW";

      Long studentId = pageRequestContext.getLong("student");
      student = studentId != null ? studentDAO.findById(studentId) : null;
      if (student == null) {
        pageRequestContext.addMessage(Severity.ERROR, "Enrollment not found");
        return;
      }

      // Make sure the logged in user is available as the handler for enrollment
      selectedHandler = loggedUser;
      // Default state for new enrollment on behalf of the student
      currentEnrollmentState = MatriculationExamEnrollmentState.FILLED_ON_BEHALF;

      // Collect the exams and their enrollment info
      exams = new ArrayList<MatriculationExamWithParticipationInfo>();
      List<MatriculationExam> allExams = examDAO.listSorted();
      for (MatriculationExam matriculationExam : allExams) {
        MatriculationExamEnrollment examEnrollment = enrollmentDAO.findByExamAndStudent(matriculationExam, student);
        exams.add(new MatriculationExamWithParticipationInfo(matriculationExam, examEnrollment));
      }
    }

    List<MatriculationPersonFlag> matriculationPersonFlagEntities = matriculationPersonFlagDAO.listByPerson(student.getPerson());
    Set<MatriculationExamEnrollmentFlag> matriculationPersonFlags = matriculationPersonFlagEntities.stream().map(MatriculationPersonFlag::getFlag).collect(Collectors.toSet());
    pageRequestContext.getRequest().setAttribute("matriculationPersonFlags", matriculationPersonFlags);

    EnumSet<Role> activeStaffMemberRoles = EnumSet.of(Role.ADMINISTRATOR, Role.STUDY_PROGRAMME_LEADER, Role.MANAGER, Role.STUDY_GUIDER, Role.TEACHER);

    List<StaffMember> enrollmentHandlers = staffMemberDAO.listActiveStaffMembersByRole(activeStaffMemberRoles);
    if (selectedHandler != null) {
      Long selectedStudyApproverId = selectedHandler.getId();
      
      boolean isSelectedInList = enrollmentHandlers.stream()
        .map(StaffMember::getId)
        .anyMatch(selectedStudyApproverId::equals);
      
      if (!isSelectedInList) {
        enrollmentHandlers.add(selectedHandler);
      }
    }
    enrollmentHandlers.sort(Comparator.comparing(StaffMember::getLastName).thenComparing(StaffMember::getFirstName));

    EnumSet<MatriculationExamEnrollmentState> allowedStates = getAllowedStates(loggedUser, currentEnrollmentState);
    Set<String> allowedStatesStrSet = allowedStates.stream().map(MatriculationExamEnrollmentState::name).collect(Collectors.toSet());
    
    List<MatriculationExamEnrollmentChangeLog> changeLog = enrollment != null ? enrollmentChangeLogDAO.listByEnrollment(enrollment) : Collections.emptyList();

    // Group and study advisors are listed from the StudentGroups
    
    List<StudentGroup> studentGroups = studentGroupDAO.listByStudent(student);
    List<StudentGroupUser> groupAdvisors = studentGroups.stream()
        .filter(studentGroup -> Boolean.TRUE.equals(studentGroup.getGuidanceGroup()))
        .flatMap(studentGroup -> studentGroup.getUsers().stream())
        .filter(studentGroupUser -> studentGroupUser.isGroupAdvisor())
        .collect(Collectors.toList());
    List<StudentGroupUser> studyAdvisors = studentGroups.stream()
      .filter(studentGroup -> Boolean.TRUE.equals(studentGroup.getGuidanceGroup()))
      .flatMap(studentGroup -> studentGroup.getUsers().stream())
      .filter(studentGroupUser -> studentGroupUser.isStudyAdvisor())
      .collect(Collectors.toList());
    
    JSONArray ytlKokeetJSON = YTLController.ytlKokeetJSON();
    setJsDataVariable(pageRequestContext, "subjectOptions", ytlKokeetJSON.toString());
    
    pageRequestContext.getRequest().setAttribute("formMode", formMode);
    pageRequestContext.getRequest().setAttribute("exams", exams);
    pageRequestContext.getRequest().setAttribute("enrollment", enrollment);
    pageRequestContext.getRequest().setAttribute("student", student);
    pageRequestContext.getRequest().setAttribute("changeLog", changeLog);
    pageRequestContext.getRequest().setAttribute("groupAdvisors", groupAdvisors);
    pageRequestContext.getRequest().setAttribute("studyAdvisors", studyAdvisors);
    pageRequestContext.getRequest().setAttribute("numMandatoryCourses", enrollment != null ? enrollment.getNumMandatoryCourses() : 0);
    pageRequestContext.getRequest().setAttribute("restartExam", enrollment != null ? enrollment.isRestartExam() : false);
    pageRequestContext.getRequest().setAttribute("state", currentEnrollmentState.name());
    pageRequestContext.getRequest().setAttribute("enrollmentDate", enrollment != null ? enrollment.getEnrollmentDate() : new Date());
    pageRequestContext.getRequest().setAttribute("allowedStates", allowedStatesStrSet);
    pageRequestContext.getRequest().setAttribute("handlers", enrollmentHandlers);
    
    List<MatriculationExamAttendance> attendances = attendanceDAO.listByEnrollment(enrollment);
    
    List<List<Object>> enrolledAttendances = new ArrayList<>();
    List<List<Object>> finishedAttendances = new ArrayList<>();
    List<List<Object>> plannedAttendances = new ArrayList<>();
    
    for (MatriculationExamAttendance attendance : attendances) {
      switch (attendance.getStatus()) {
      case ENROLLED:
        enrolledAttendances.add(
            Arrays.asList(
                attendance.getId(),
                attendance.getTerm().name() + attendance.getYear(),
                attendance.getSubject().name(),
                mandatoryToString(attendance.isMandatory()),
                attendance.isRetry() ? "REPEAT" : "FIRST_TIME",
                attendance.getFunding() != null ? attendance.getFunding().toString() : "",
                (attendance.getProjectAssessment() != null && attendance.getProjectAssessment().getDate() != null) ? 
                    attendance.getProjectAssessment().getDate().getTime() : null,
                ""));
        break;
      case FINISHED:
        finishedAttendances.add(
            Arrays.asList(
                attendance.getId(),
                (attendance.getTerm() != null && attendance.getYear() != null) ? attendance.getTerm().name() + attendance.getYear() : "",
                attendance.getSubject().name(),
                mandatoryToString(attendance.isMandatory()),
                attendance.getFunding() != null ? attendance.getFunding().toString() : "",
                attendance.getGrade() != null ? attendance.getGrade().name() : "",
                ""));
        break;
      case PLANNED:
        plannedAttendances.add(
            Arrays.asList(
                attendance.getId(),
                attendance.getTerm().name() + attendance.getYear(),
                attendance.getSubject().name(),
                mandatoryToString(attendance.isMandatory()),
                ""));
        break;
      default:
        break;
      }      
    }

    ObjectMapper om = new ObjectMapper();
    try {
      setJsDataVariable(
          pageRequestContext,
          "enrolledAttendances",
          om.writeValueAsString(enrolledAttendances));
      setJsDataVariable(
          pageRequestContext,
          "finishedAttendances",
          om.writeValueAsString(finishedAttendances));
      setJsDataVariable(
          pageRequestContext,
          "plannedAttendances",
          om.writeValueAsString(plannedAttendances));
    } catch (JsonProcessingException ex) {
      throw new RuntimeException(ex);
    }
  }

  private String mandatoryToString(Boolean mandatory) {
    return Boolean.TRUE.equals(mandatory) ? "MANDATORY" :
      Boolean.FALSE.equals(mandatory) ? "OPTIONAL" : null;
  }
  
  /**
   * Returns the allowed states the student can be set to by the given user
   * and their privileges.
   * 
   * @param loggedUser
   * @param currentState
   * @return
   */
  public static EnumSet<MatriculationExamEnrollmentState> getAllowedStates(StaffMember loggedUser,
      MatriculationExamEnrollmentState currentState) {
    EnumSet<MatriculationExamEnrollmentState> allowedStates;
    if (loggedUser.hasAnyRole(Role.ADMINISTRATOR, Role.STUDY_PROGRAMME_LEADER)) {
      allowedStates = EnumSet.allOf(MatriculationExamEnrollmentState.class);
    }
    else {
      // Limit the states the study guiders etc with less permissions can change the enrollment to
      // By default, add the current state so the form can be saved without changing state
      allowedStates = EnumSet.of(currentState);

      switch (currentState) {
        case PENDING:
        case SUPPLEMENTATION_REQUEST:
        case SUPPLEMENTED:
          allowedStates.add(MatriculationExamEnrollmentState.SUPPLEMENTATION_REQUEST);
          allowedStates.add(MatriculationExamEnrollmentState.APPROVED);
          allowedStates.add(MatriculationExamEnrollmentState.REJECTED);
        break;
        
        default:
          // Any other state does not allow modification if the user doesn't have sufficient privileges.
        break;
      }
    }
    
    return allowedStates;
  }

  public class MatriculationExamWithParticipationInfo {
    public MatriculationExamWithParticipationInfo(MatriculationExam exam, MatriculationExamEnrollment enrollment) {
      this.exam = exam;
      this.enrollment = enrollment;
    }
    
    public MatriculationExam getExam() {
      return exam;
    }
    
    public MatriculationExamEnrollment getEnrollment() {
      return enrollment;
    }
    
    private final MatriculationExam exam;
    private final MatriculationExamEnrollment enrollment;
  }
  
  public UserRole[] getAllowedRoles() {
    return new UserRole[] { UserRole.ADMINISTRATOR, UserRole.MANAGER, UserRole.STUDY_PROGRAMME_LEADER };
  }

}
