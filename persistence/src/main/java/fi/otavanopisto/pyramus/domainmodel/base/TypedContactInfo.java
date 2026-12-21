package fi.otavanopisto.pyramus.domainmodel.base;

import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;

@Entity
public class TypedContactInfo extends ContactInfo {

  @Override
  public boolean hasUniqueEmails() {
    return false;
  }

  public ContactType getContactType() {
    return contactType;
  }

  public void setContactType(ContactType contactType) {
    this.contactType = contactType;
  }

  @ManyToOne
  @JoinColumn (name = "contactType")
  private ContactType contactType;

}
