package fi.otavanopisto.pyramus.domainmodel.students;

import java.util.Date;
import java.util.Set;

import org.hibernate.search.mapper.pojo.automaticindexing.ReindexOnUpdate;
import org.hibernate.search.mapper.pojo.bridge.mapping.annotation.TypeBinderRef;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.FullTextField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.GenericField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexedEmbedded;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.IndexingDependency;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.KeywordField;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.ObjectPath;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.PropertyValue;
import org.hibernate.search.mapper.pojo.mapping.definition.annotation.TypeBinding;

import fi.otavanopisto.pyramus.domainmodel.base.ArchivableEntity;
import fi.otavanopisto.pyramus.domainmodel.base.Curriculum;
import fi.otavanopisto.pyramus.domainmodel.base.Language;
import fi.otavanopisto.pyramus.domainmodel.base.Municipality;
import fi.otavanopisto.pyramus.domainmodel.base.Nationality;
import fi.otavanopisto.pyramus.domainmodel.base.Organization;
import fi.otavanopisto.pyramus.domainmodel.base.School;
import fi.otavanopisto.pyramus.domainmodel.base.StudyProgramme;
import fi.otavanopisto.pyramus.domainmodel.base.search.StudentKoskiOIDTypeBinder;
import fi.otavanopisto.pyramus.domainmodel.users.Role;
import fi.otavanopisto.pyramus.domainmodel.users.StaffMember;
import fi.otavanopisto.pyramus.domainmodel.users.User;
import jakarta.persistence.Basic;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;

@Entity
@PrimaryKeyJoinColumn(name="id")
@Table (
    indexes = {
        @Index(name = "IDX6e1m7j2411omlxi037a9uoddm", columnList = "studyStartDate"),
        @Index(name = "IDXngi0qhp83ytohmc24btun6g24", columnList = "studyEndDate")
    }
)
@TypeBinding(binder = @TypeBinderRef(type = StudentKoskiOIDTypeBinder.class))
public class Student extends User implements ArchivableEntity {

  @Transient 
  @KeywordField
  @IndexingDependency(derivedFrom = @ObjectPath({ 
	  @PropertyValue(propertyName = "studyProgramme"), 
	  @PropertyValue(propertyName = "category"), 
	  @PropertyValue(propertyName = "educationType"), 
	  @PropertyValue(propertyName = "code") }))
  public String getEducationTypeCode() {
    return studyProgramme != null && studyProgramme.getCategory() != null && studyProgramme.getCategory().getEducationType() != null
        ? studyProgramme.getCategory().getEducationType().getCode()
        : null;
  }
  
  /**
   * Sets additional info for this student.
   * 
   * @param additionalInfo Additional info
   */
  public void setAdditionalInfo(String additionalInfo) {
    this.additionalInfo = additionalInfo;
  }

  /**
   * Returns additional info of this student.
   * 
   * @return Additional info
   */
  public String getAdditionalInfo() {
    return additionalInfo;
  }

  /**
   * Sets the municipality of this student.
   * 
   * @param municipality Municipality
   */
  public void setMunicipality(Municipality municipality) {
    this.municipality = municipality;
  }

  /**
   * Returns the municipality of this student.
   * 
   * @return Municipality
   */
  public Municipality getMunicipality() {
    return municipality;
  }

  /**
   * Sets nationality for this student.
   * 
   * @param nationality Nationality
   */
  public void setNationality(Nationality nationality) {
    this.nationality = nationality;
  }

  /**
   * Returns the nationality of this student.
   * 
   * @return The nationality of this student
   */
  public Nationality getNationality() {
    return nationality;
  }

  /**
   * Sets language for this student.
   * 
   * @param language Language
   */
  public void setLanguage(Language language) {
    this.language = language;
  }

  /**
   * Returns language of this student.
   * 
   * @return Language
   */
  public Language getLanguage() {
    return language;
  }
  
  /**
   * Returns an ending date of students right to study
   * 
   * @return ending date of students right to study
   */
  public Date getStudyTimeEnd() {
    return studyTimeEnd;
  }
  
  /**
   * Sets an ending date of students right to study
   * 
   * @param studyTimeEnd
   */
  public void setStudyTimeEnd(Date studyTimeEnd) {
    this.studyTimeEnd = studyTimeEnd;
  }
  
  public void setSchool(School school) {
    this.school = school;
  }

  public School getSchool() {
    return school;
  }
  
  public StudyProgramme getStudyProgramme() {
    return studyProgramme;
  }
  
  public void setStudyProgramme(StudyProgramme studyProgramme) {
    this.studyProgramme = studyProgramme;
  }

  public void setStudyEndDate(Date studyEndDate) {
    this.studyEndDate = studyEndDate;
  }

  public Date getStudyEndDate() {
    return studyEndDate;
  }

  public void setStudyStartDate(Date studyStartDate) {
    this.studyStartDate = studyStartDate;
  }

  public Date getStudyStartDate() {
    return studyStartDate;
  }

  public void setPreviousStudies(Double previousStudies) {
    this.previousStudies = previousStudies;
  }

  public Double getPreviousStudies() {
    return previousStudies;
  }

  public void setStudyEndReason(StudentStudyEndReason studyEndReason) {
    this.studyEndReason = studyEndReason;
  }

  public StudentStudyEndReason getStudyEndReason() {
    return studyEndReason;
  }

  public void setStudyEndText(String studyEndText) {
    this.studyEndText = studyEndText;
  }

  public String getStudyEndText() {
    return studyEndText;
  }
  
  @Transient
  @GenericField
  @IndexingDependency(derivedFrom = {
      @ObjectPath(@PropertyValue(propertyName = "studyStartDate")),
      @ObjectPath(@PropertyValue(propertyName = "studyEndDate"))
  })
  public boolean getActive() {
    return getHasStartedStudies() && !getHasFinishedStudies();
  }

  @Transient
  public boolean getHasStartedStudies() {
    return studyStartDate != null && studyStartDate.before(new Date());
  }

  @Transient
  public boolean getHasFinishedStudies() {
    return studyEndDate != null && studyEndDate.before(new Date());
  }

  public void setActivityType(StudentActivityType activityType) {
    this.activityType = activityType;
  }

  public StudentActivityType getActivityType() {
    return activityType;
  }

  public void setEducationalLevel(StudentEducationalLevel educationalLevel) {
    this.educationalLevel = educationalLevel;
  }

  public StudentEducationalLevel getEducationalLevel() {
    return educationalLevel;
  }

  public void setExaminationType(StudentExaminationType examinationType) {
    this.examinationType = examinationType;
  }

  public StudentExaminationType getExaminationType() {
    return examinationType;
  }

  public String getEducation() {
    return education;
  }
  
  public void setEducation(String education) {
    this.education = education;
  }
  
  public String getNickname() {
    return nickname;
  }
  
  public void setNickname(String nickname) {
    this.nickname = nickname;
  }

  @Transient
  @Override
  public Organization getOrganization() {
    StudyProgramme studyProgramme2 = getStudyProgramme();
    
    return studyProgramme2 != null ? studyProgramme2.getOrganization() : null;
  }

  public Curriculum getCurriculum() {
    return curriculum;
  }

  public void setCurriculum(Curriculum curriculum) {
    this.curriculum = curriculum;
  }

  public StaffMember getStudyApprover() {
    return studyApprover;
  }

  public void setStudyApprover(StaffMember studyApprover) {
    this.studyApprover = studyApprover;
  }

  public StudentFunding getFunding() {
    return funding;
  }

  public void setFunding(StudentFunding funding) {
    this.funding = funding;
  }

  @Transient
  @Override
  public boolean isAccountEnabled() {
    return true;
  }
  
  @Override
  public Set<Role> getRoles() {
    return Set.of(Role.STUDENT);
  }
  
  public String getParentBillingDetails() {
    return parentBillingDetails;
  }

  public void setParentBillingDetails(String parentBillingDetails) {
    this.parentBillingDetails = parentBillingDetails;
  }

  @FullTextField
  private String nickname;
    
  @Lob
  @Basic (fetch = FetchType.LAZY)
  private String additionalInfo;
  
  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "nationality")
  @IndexedEmbedded(includeEmbeddedObjectId = true, includePaths = { "id" })
  @IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
  private Nationality nationality;

  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "language")
  @IndexedEmbedded(includeEmbeddedObjectId = true, includePaths = { "id" })
  @IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
  private Language language;

  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "municipality")
  @IndexedEmbedded(includeEmbeddedObjectId = true, includePaths = { "id" })
  @IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
  private Municipality municipality;

  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "school")
  @IndexedEmbedded (includeEmbeddedObjectId = true, includeDepth = 1)
  @IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
  private School school;
  
  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "activityType")
  private StudentActivityType activityType;

  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "examinationType")
  private StudentExaminationType examinationType;

  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "educationalLevel")
  private StudentEducationalLevel educationalLevel;

  @Temporal (value=TemporalType.DATE)
  private Date studyTimeEnd;
  
  @ManyToOne  
  @JoinColumn(name="studyProgramme")
  @IndexedEmbedded(includeEmbeddedObjectId = true)
  @IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
  private StudyProgramme studyProgramme;

  private Double previousStudies; 
  
  @FullTextField
  private String education;
  
  @Temporal (value=TemporalType.DATE)
  private Date studyStartDate;
  
  @Temporal (value=TemporalType.DATE)
  @GenericField
  private Date studyEndDate;
  
  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn (name = "studyEndReason")
  @IndexedEmbedded(includeEmbeddedObjectId = true)
  @IndexingDependency(reindexOnUpdate = ReindexOnUpdate.SHALLOW)
  private StudentStudyEndReason studyEndReason;
  
  @Basic (fetch = FetchType.LAZY)
  private String studyEndText;

  @ManyToOne
  private Curriculum curriculum;
  
  @ManyToOne (fetch = FetchType.LAZY)
  @JoinColumn(name="studyApprover")
  private StaffMember studyApprover;
  
  @Enumerated (EnumType.STRING)
  private StudentFunding funding;

  @Lob
  @Basic (fetch = FetchType.LAZY)
  private String parentBillingDetails;
  
}