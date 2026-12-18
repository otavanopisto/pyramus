package fi.otavanopisto.pyramus.domainmodel.reports;

import java.util.Date;
import java.util.Set;

import fi.otavanopisto.pyramus.domainmodel.base.ArchivableEntity;
import fi.otavanopisto.pyramus.domainmodel.users.User;
import fi.otavanopisto.pyramus.reports.ReportLanguage;
import jakarta.persistence.Basic;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.TableGenerator;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

@Entity
public class Report implements ArchivableEntity {

  public Long getId() {
    return id;
  }
  
  public String getName() {
    return name;
  }
  
  public void setName(String name) {
    this.name = name;
  }
  
  public String getData() {
    return data;
  }
  
  public void setData(String data) {
    this.data = data;
  }
  
  public Date getCreated() {
    return created;
  }
  
  public void setCreated(Date created) {
    this.created = created;
  }
  
  public User getCreator() {
    return creator;
  }
  
  public void setCreator(User creator) {
    this.creator = creator;
  }
  
  public Date getLastModified() {
    return lastModified;
  }
  
  public void setLastModified(Date lastModified) {
    this.lastModified = lastModified;
  }
  
  public User getLastModifier() {
    return lastModifier;
  }
  
  public void setLastModifier(User lastModifier) {
    this.lastModifier = lastModifier;
  }
  
  public void setCategory(ReportCategory category) {
    this.category = category;
  }

  public ReportCategory getCategory() {
    return category;
  }

  @SuppressWarnings("unused")
  private void setVersion(Long version) {
    this.version = version;
  }

  public Long getVersion() {
    return version;
  }
  
  public void setArchived(Boolean archived) {
    this.archived = archived;
  }

  public Boolean getArchived() {
    return archived;
  }

  public ReportFileFormat getFormat() {
    return format;
  }

  public void setFormat(ReportFileFormat format) {
    this.format = format;
  }

  @Transient
  public boolean hasLanguage(ReportLanguage lang) {
    return getLanguages() != null && getLanguages().contains(lang);
  }
  
  public Set<ReportLanguage> getLanguages() {
    return languages;
  }

  public void setLanguages(Set<ReportLanguage> languages) {
    this.languages = languages;
  }

  @Id
  @GeneratedValue(strategy=GenerationType.TABLE, generator="Report")  
  @TableGenerator(name="Report", allocationSize=1, table = "hibernate_sequences", pkColumnName = "sequence_name", valueColumnName = "sequence_next_hi_value")
  private Long id;
  
  @ManyToOne
  @JoinColumn (name = "category")
  private ReportCategory category;

  @NotNull
  @Column (nullable = false)
  @NotEmpty
  private String name;

  @Lob
  @Basic(optional = false)
  @NotEmpty
  private String data;
  
  @ManyToOne 
  @JoinColumn(name="creator")
  private User creator;
  
  @Column (updatable=false, nullable=false)
  @Temporal (value=TemporalType.TIMESTAMP)
  private Date created;
  
  @ManyToOne  
  @JoinColumn(name="lastModifier")
  private User lastModifier;
  
  @Column (nullable=false)
  @Temporal (value=TemporalType.TIMESTAMP)
  private Date lastModified;

  @NotNull
  @Column (nullable = false)
  @Enumerated (EnumType.STRING)
  private ReportFileFormat format;

  @ElementCollection(fetch = FetchType.EAGER)
  @Enumerated (EnumType.STRING)
  @Column (name = "lang")
  @CollectionTable (name = "ReportLanguages", joinColumns = @JoinColumn(name = "report"))
  private Set<ReportLanguage> languages;
  
  @Version
  @Column(nullable = false)
  private Long version;
  
  @NotNull
  @Column (nullable = false)
  private Boolean archived = Boolean.FALSE;
}
