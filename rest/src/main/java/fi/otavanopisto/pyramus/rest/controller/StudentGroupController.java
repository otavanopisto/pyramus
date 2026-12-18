package fi.otavanopisto.pyramus.rest.controller;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.ejb.Stateless;
import jakarta.enterprise.context.Dependent;
import jakarta.inject.Inject;

import fi.otavanopisto.pyramus.dao.base.TagDAO;
import fi.otavanopisto.pyramus.dao.students.StudentGroupDAO;
import fi.otavanopisto.pyramus.dao.students.StudentGroupStudentDAO;
import fi.otavanopisto.pyramus.dao.students.StudentGroupUserDAO;
import fi.otavanopisto.pyramus.domainmodel.base.Organization;
import fi.otavanopisto.pyramus.domainmodel.base.Tag;
import fi.otavanopisto.pyramus.domainmodel.students.Student;
import fi.otavanopisto.pyramus.domainmodel.students.StudentGroup;
import fi.otavanopisto.pyramus.domainmodel.students.StudentGroupStudent;
import fi.otavanopisto.pyramus.domainmodel.students.StudentGroupUser;
import fi.otavanopisto.pyramus.domainmodel.users.StaffMember;
import fi.otavanopisto.pyramus.domainmodel.users.StudentParent;
import fi.otavanopisto.pyramus.domainmodel.users.User;
import fi.otavanopisto.pyramus.framework.UserUtils;

@Dependent
@Stateless
public class StudentGroupController {

  @Inject
  private StudentGroupDAO studentGroupDAO;

  @Inject
  private StudentGroupStudentDAO studentGroupStudentDAO;
  
  @Inject
  private StudentGroupUserDAO studentGroupUserDAO;
  
  @Inject
  private TagDAO tagDAO;
  
  public StudentGroup createStudentGroup(Organization organization, String name, String description, Date beginDate, User user, Boolean guidanceGroup) {
    StudentGroup studentGroup = studentGroupDAO.create(organization, name, description, beginDate, user, guidanceGroup);
    return studentGroup;
  }
  
  public Tag createStudentGroupTag(StudentGroup studentGroup, String text) {
    Tag tag = tagDAO.findByText(text);
    if (tag == null) {
      tag = tagDAO.create(text);
    }
    studentGroup.addTag(tag);
    return tag;
  }
  
  public List<StudentGroup> listAccessibleStudentGroups(User user, Integer firstResult, Integer maxResults, boolean filterArchived) {
    if (UserUtils.canAccessAllOrganizations(user)) {
      if (filterArchived) {
        return studentGroupDAO.listUnarchived(firstResult, maxResults);
      } else {
        return studentGroupDAO.listAll(firstResult, maxResults);
      }
    } else {
      Organization organization = user.getOrganization();
      if (filterArchived) {
        return studentGroupDAO.listByOrganization(organization, firstResult, maxResults, false);
      } else {
        return studentGroupDAO.listByOrganization(organization, firstResult, maxResults, null);
      }
    }
  }
  
  public StudentGroup findStudentGroupById(Long id) {
    return studentGroupDAO.findById(id);
  }
  
  public Set<Tag> findStudentGroupTags(StudentGroup studentGroup) {
    return studentGroup.getTags();
  }
  
  public StudentGroup updateStudentGroup(StudentGroup studentGroup, Organization organization, String name, String description, Date beginDate, Boolean isGuidanceGroup, User user) {
    return studentGroupDAO.update(studentGroup, organization, name, description, beginDate, isGuidanceGroup, user);
  }
  
  public StudentGroup archiveStudentGroup(StudentGroup studentGroup, User user) {
    studentGroupDAO.archive(studentGroup, user);
    return studentGroup;
  }
  
  public StudentGroup unarchiveStudentGroup(StudentGroup studentGroup, User user) {
    studentGroupDAO.unarchive(studentGroup, user);
    return studentGroup;
  }

  public StudentGroup updateStudentGroupTags(StudentGroup studentGroup, List<String> tags) {
    Set<String> newTags = new HashSet<>(tags);
    Set<Tag> studentGroupTags = new HashSet<>(studentGroup.getTags());
    
    for (Tag studentGroupTag : studentGroupTags) {
      if (!newTags.contains(studentGroupTag.getText())) {
        removeStudentGroupTag(studentGroup, studentGroupTag);
      }
        
      newTags.remove(studentGroupTag.getText());
    }
    
    for (String newTag : newTags) {
      createStudentGroupTag(studentGroup, newTag);
    }
    
    return studentGroup;
  }

  public void removeStudentGroupTag(StudentGroup studentGroup, Tag tag) {
    studentGroup.removeTag(tag);
  }

  public void deleteStudentGroup(StudentGroup studentGroup) {
    studentGroupDAO.delete(studentGroup);
  }
  
  /* StudentGroupStudents */

  public StudentGroupStudent findStudentGroupStudentById(Long id) {
    return studentGroupStudentDAO.findById(id);
  }

  public StudentGroupStudent findStudentGroupStudentByStudentGroupAndStudent(StudentGroup group, Student student) {
    return studentGroupStudentDAO.findByStudentGroupAndStudent(group, student);
  }

  public void deleteStudentGroupStudent(StudentGroupStudent studentGroupStudent) {
    studentGroupStudentDAO.delete(studentGroupStudent);
  }

  public StudentGroupStudent createStudentGroupStudent(StudentGroup studentGroup, Student student, User updatingUser) {
    return studentGroupStudentDAO.create(studentGroup, student, updatingUser);
  }

  /* StudentGroupUser */
  
  public StudentGroupUser createStudentGroupStaffMember(StudentGroup studentGroup, StaffMember staffMember, boolean groupAdvisor, boolean studyAdvisor, boolean specialEducationTeacher, boolean messageRecipient, User updatingUser) {
    return studentGroupUserDAO.create(studentGroup, staffMember, groupAdvisor, studyAdvisor, specialEducationTeacher, messageRecipient, updatingUser);
  }

  public StudentGroupUser findStudentGroupUserById(Long id) {
    return studentGroupUserDAO.findById(id);
  }

  public StudentGroupUser findStudentGroupUserByStudentGroupAndUser(StudentGroup studentGroup, StaffMember staffMember) {
    return studentGroupUserDAO.findByStudentGroupAndStaffMember(studentGroup, staffMember);
  }

  public void deleteStudentGroupUser(StudentGroupUser studentGroupUser) {
    studentGroupUserDAO.delete(studentGroupUser);
  }

  public List<StudentGroup> listStudentGroupsByStudent(Student student, Integer firstResult, Integer maxResults, Boolean archived) {
    return studentGroupDAO.listByStudent(student, firstResult, maxResults, archived);
  }
  
  public List<StudentGroup> listStudentGroupsByStaffMember(StaffMember staffMember, Integer firstResult, Integer maxResults, Boolean archived) {
    return studentGroupDAO.listByStaffMember(staffMember, firstResult, maxResults, archived);
  }

  public List<StudentGroup> listStudentGroupsByMember(User user) {
    return listStudentGroupsByMember(user, null, null);
  }
  
  public List<StudentGroup> listStudentGroupsByMember(User user, Integer firstResult, Integer maxResults) {
    if (user instanceof StaffMember)
      return listStudentGroupsByStaffMember((StaffMember) user, firstResult, maxResults, null);
    else
      return listStudentGroupsByStudent((Student) user, firstResult, maxResults, null);
  }

  public List<StudentGroup> listUnarchivedStudentGroupsByMember(User user, Integer firstResult, Integer maxResults) {
    if (user instanceof StaffMember)
      return listStudentGroupsByStaffMember((StaffMember) user, firstResult, maxResults, false);
    else
      return listStudentGroupsByStudent((Student) user, firstResult, maxResults, false);
  }

  public boolean isMember(User user, StudentGroup studentGroup) {
    if (user instanceof Student) {
      return studentGroupStudentDAO.findByStudentGroupAndStudent(studentGroup, (Student) user) != null;
    }
    
    if (user instanceof StaffMember) {
      return studentGroupUserDAO.findByStudentGroupAndStaffMember(studentGroup, (StaffMember) user) != null;
    }
    
    if (user instanceof StudentParent) {
      return false;
    }
    
    throw new IllegalArgumentException("Given user is of unrecognizable type.");
  }

  public List<StudentGroupUser> listStudentGuidanceCounselors(Student student, Boolean onlyMessageRecipients) {
    return studentGroupUserDAO.listByStudent(student, true, onlyMessageRecipients);
  }
  
}
