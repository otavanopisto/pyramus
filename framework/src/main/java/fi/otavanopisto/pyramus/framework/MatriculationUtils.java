package fi.otavanopisto.pyramus.framework;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import fi.otavanopisto.pyramus.dao.DAOFactory;
import fi.otavanopisto.pyramus.dao.matriculation.MatriculationPersonFlagDAO;
import fi.otavanopisto.pyramus.domainmodel.base.Person;
import fi.otavanopisto.pyramus.domainmodel.matriculation.MatriculationPersonFlag;
import fi.otavanopisto.pyramus.domainmodel.users.Role;
import fi.otavanopisto.pyramus.domainmodel.users.StaffMember;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentFlag;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentState;

public class MatriculationUtils {

  private MatriculationUtils() {
  }

  /**
   * Synchronizes given MatriculationExamEnrollmentFlags for given Person as
   * MatriculationPersonFlag entities.
   * 
   * @param person
   * @param flags
   */
  public static void syncronizePersonFlags(Person person, Set<MatriculationExamEnrollmentFlag> flags) {
    MatriculationPersonFlagDAO matriculationPersonFlagDAO = DAOFactory.getInstance().getMatriculationPersonFlagDAO();

    // List of what's stored at the moment
    List<MatriculationPersonFlag> existing = matriculationPersonFlagDAO.listByPerson(person);
    
    for (MatriculationExamEnrollmentFlag flag : flags) {
      if (!existing.removeIf(flagEntity -> flagEntity.getFlag() == flag)) {
        // removeIf == false -> didn't exist -> create
        matriculationPersonFlagDAO.create(person, flag);
      }
    }

    // At this point only the removed remain in the list
    for (MatriculationPersonFlag removedFlag : existing) {
      matriculationPersonFlagDAO.delete(removedFlag);
    }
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

}
