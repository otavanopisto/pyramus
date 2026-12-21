package fi.otavanopisto.pyramus.domainmodel.reports;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import fi.otavanopisto.pyramus.atomi.AtomiReportType;

@Entity
public class AtomiReport {

  public Long getId() {
    return id;
  }

  public AtomiReportType getType() {
    return type;
  }

  public void setType(AtomiReportType type) {
    this.type = type;
  }

  public Report getReport() {
    return report;
  }

  public void setReport(Report report) {
    this.report = report;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)  
  private Long id;

  @Enumerated (EnumType.STRING)
  @Column (unique = true, updatable = false, nullable = false)
  private AtomiReportType type;

  @ManyToOne
  private Report report;
}
