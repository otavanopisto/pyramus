package fi.otavanopisto.pyramus.domainmodel.grading;

import java.util.Set;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import fi.otavanopisto.pyramus.domainmodel.base.CourseOptionality;
import fi.otavanopisto.pyramus.domainmodel.base.Curriculum;
import fi.otavanopisto.pyramus.domainmodel.base.EducationalLength;
import fi.otavanopisto.pyramus.domainmodel.base.School;
import fi.otavanopisto.pyramus.domainmodel.base.Subject;
import fi.otavanopisto.pyramus.domainmodel.students.Student;

@Entity
@PrimaryKeyJoinColumn(name = "id")
public class TransferCredit extends CourseCredit {

  public TransferCredit() {
    super();
    setCreditType(CreditType.TransferCredit);
  }

  @Override
  @Transient
  public Set<Curriculum> getCurriculums() {
    return this.curriculum != null ? Set.of(this.curriculum) : Set.of();
  }

  public String getCourseName() {
    return courseName;
  }

  public void setCourseName(String courseName) {
    this.courseName = courseName;
  }
  
  public Integer getCourseNumber() {
    return courseNumber;
  }
  
  public void setCourseNumber(Integer courseNumber) {
    this.courseNumber = courseNumber;
  }

  public EducationalLength getCourseLength() {
    return courseLength;
  }

  public void setCourseLength(EducationalLength courseLength) {
    this.courseLength = courseLength;
  }

  public School getSchool() {
    return school;
  }

  public void setSchool(School school) {
    this.school = school;
  }

  public Subject getSubject() {
    return subject;
  }

  public void setSubject(Subject subject) {
    this.subject = subject;
  }
  
  public CourseOptionality getOptionality() {
    return optionality;
  }
  
  public void setOptionality(CourseOptionality optionality) {
    this.optionality = optionality;
  }

  public Student getStudent() {
    return student;
  }
  
  public void setStudent(Student student) {
    this.student = student;
  }

  public Curriculum getCurriculum() {
    return curriculum;
  }

  public void setCurriculum(Curriculum curriculum) {
    this.curriculum = curriculum;
  }

  public Boolean getOffCurriculum() {
    return offCurriculum;
  }

  public void setOffCurriculum(Boolean offCurriculum) {
    this.offCurriculum = offCurriculum;
  }

  public TransferCreditFunding getFunding() {
    return funding;
  }

  public void setFunding(TransferCreditFunding funding) {
    this.funding = funding;
  }

  @ManyToOne  
  @JoinColumn(name="student")
  private Student student;
  
  @NotNull
  @Column(nullable = false)
  @NotEmpty
  private String courseName;

  private Integer courseNumber;
  
  @OneToOne
  @JoinColumn(name = "courseLength")
  private EducationalLength courseLength;
  
  @Column
  @Enumerated (EnumType.STRING)
  private CourseOptionality optionality;

  @Column (nullable = true)
  @Enumerated (EnumType.STRING)
  private TransferCreditFunding funding;
  
  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn(name = "school")
  private School school;

  @ManyToOne
  @JoinColumn(name = "subject")
  private Subject subject;

  @ManyToOne
  private Curriculum curriculum;

  @NotNull
  @Column(nullable = false)
  private Boolean offCurriculum;

}