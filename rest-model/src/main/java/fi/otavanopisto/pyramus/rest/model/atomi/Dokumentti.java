package fi.otavanopisto.pyramus.rest.model.atomi;

import java.util.Set;

import fi.otavanopisto.pyramus.atomi.AtomiReportType;
import fi.otavanopisto.pyramus.reports.ReportLanguage;

public class Dokumentti {

  public AtomiReportType getTunniste() {
    return tunniste;
  }

  public void setTunniste(AtomiReportType tunniste) {
    this.tunniste = tunniste;
  }

  public Set<ReportLanguage> getKielet() {
    return kielet;
  }

  public void setKielet(Set<ReportLanguage> kielet) {
    this.kielet = kielet;
  }

  private AtomiReportType tunniste;
  private Set<ReportLanguage> kielet;
}
