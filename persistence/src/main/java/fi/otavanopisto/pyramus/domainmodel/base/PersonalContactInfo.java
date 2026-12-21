package fi.otavanopisto.pyramus.domainmodel.base;

import jakarta.persistence.Entity;

@Entity
public class PersonalContactInfo extends ContactInfo {

  @Override
  public boolean hasUniqueEmails() {
    return true;
  }

}
