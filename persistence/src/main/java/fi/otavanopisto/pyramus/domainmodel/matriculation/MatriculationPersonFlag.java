package fi.otavanopisto.pyramus.domainmodel.matriculation;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import fi.otavanopisto.pyramus.domainmodel.base.Person;
import fi.otavanopisto.pyramus.matriculation.MatriculationExamEnrollmentFlag;

@Entity
@Table(
    uniqueConstraints = {
        @UniqueConstraint(columnNames = { "person_id", "flag"})
    }
)
public class MatriculationPersonFlag {

  public Long getId() {
    return id;
  }

  public Person getPerson() {
    return person;
  }

  public void setPerson(Person person) {
    this.person = person;
  }

  public MatriculationExamEnrollmentFlag getFlag() {
    return flag;
  }

  public void setFlag(MatriculationExamEnrollmentFlag flag) {
    this.flag = flag;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  
  @ManyToOne
  private Person person;

  @Enumerated (EnumType.STRING)
  private MatriculationExamEnrollmentFlag flag;
  
}
