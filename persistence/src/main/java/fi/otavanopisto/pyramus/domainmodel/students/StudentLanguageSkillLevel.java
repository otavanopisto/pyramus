package fi.otavanopisto.pyramus.domainmodel.students;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;

import fi.otavanopisto.pyramus.domainmodel.grading.SpokenLanguageExamSkillLevel;

@Table(
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"student", "skillType"})
    }
)

@Entity
public class StudentLanguageSkillLevel {

  public Long getId() {
    return id;
  }

  public Student getStudent() {
    return student;
  }

  public void setStudent(Student student) {
    this.student = student;
  }

  public LanguageSkillType getSkillType() {
    return skillType;
  }

  public void setSkillType(LanguageSkillType skillType) {
    this.skillType = skillType;
  }

  public SpokenLanguageExamSkillLevel getSkillLevel() {
    return skillLevel;
  }

  public void setSkillLevel(SpokenLanguageExamSkillLevel skillLevel) {
    this.skillLevel = skillLevel;
  }

  public Date getGradingDate() {
    return gradingDate;
  }

  public void setGradingDate(Date gradingDate) {
    this.gradingDate = gradingDate;
  }

  @Id 
  @GeneratedValue (strategy = GenerationType.IDENTITY) 
  private Long id;
  
  @ManyToOne (optional = false)
  @JoinColumn (name = "student")
  private Student student;
  
  @NotNull
  @Column(nullable = false)
  @Enumerated (EnumType.STRING)
  private LanguageSkillType skillType;
  
  @NotNull
  @Column(nullable = false)
  @Enumerated (EnumType.STRING)
  private SpokenLanguageExamSkillLevel skillLevel;
  
  @Temporal(value = TemporalType.DATE)
  private Date gradingDate;
}
