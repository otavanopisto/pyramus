package fi.otavanopisto.pyramus.rest.controller;

import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;

import fi.otavanopisto.pyramus.domainmodel.clientapplications.ClientApplication;
import fi.otavanopisto.pyramus.domainmodel.clientapplications.ClientApplicationAccessToken;

@RequestScoped
public class ClientApplicationController {

  @Inject
  private HttpServletRequest httpRequest;
  
  @Inject
  private OauthController oauthController;
  
  public ClientApplication getClientApplication() {
    ClientApplicationAccessToken clientApplicationAccessToken = oauthController.getClientApplicationAccessTokenFromRequest(httpRequest);
    return clientApplicationAccessToken != null ? clientApplicationAccessToken.getClientApplication() : null;
  }

}
