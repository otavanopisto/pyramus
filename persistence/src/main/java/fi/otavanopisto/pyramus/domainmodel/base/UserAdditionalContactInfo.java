package fi.otavanopisto.pyramus.domainmodel.base;

import java.util.Date;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class UserAdditionalContactInfo extends TypedContactInfo {
  
  public boolean isAllowStudyDiscussions() {
    return allowStudyDiscussions;
  }

  public void setAllowStudyDiscussions(boolean allowStudyDiscussions) {
    this.allowStudyDiscussions = allowStudyDiscussions;
  }

  public Date getAllowStudyDiscussionsModified() {
    return allowStudyDiscussionsModified;
  }

  public void setAllowStudyDiscussionsModified(Date allowStudyDiscussionsModified) {
    this.allowStudyDiscussionsModified = allowStudyDiscussionsModified;
  }

  @Column
  private boolean allowStudyDiscussions;

  @Column
  private Date allowStudyDiscussionsModified;
}
