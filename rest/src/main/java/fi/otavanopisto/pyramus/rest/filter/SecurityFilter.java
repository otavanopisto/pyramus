package fi.otavanopisto.pyramus.rest.filter;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.logging.Logger;

import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.Response.Status;
import jakarta.ws.rs.ext.Provider;

import org.apache.commons.collections4.CollectionUtils;
import org.jboss.resteasy.core.ResourceMethodInvoker;

import fi.otavanopisto.pyramus.dao.users.UserDAO;
import fi.otavanopisto.pyramus.domainmodel.clientapplications.ClientApplicationAccessToken;
import fi.otavanopisto.pyramus.domainmodel.users.Role;
import fi.otavanopisto.pyramus.domainmodel.users.User;
import fi.otavanopisto.pyramus.framework.UserUtils;
import fi.otavanopisto.pyramus.rest.annotation.AuthScope;
import fi.otavanopisto.pyramus.rest.annotation.Unsecure;
import fi.otavanopisto.pyramus.rest.controller.OauthController;
import fi.otavanopisto.pyramus.rest.security.RESTSecurity;
import fi.otavanopisto.pyramus.rest.session.RestSession;
import fi.otavanopisto.pyramus.security.impl.SessionController;
import fi.otavanopisto.pyramus.security.impl.SessionControllerDelegate;

@Provider
public class SecurityFilter implements ContainerRequestFilter {

  @Context
  private HttpServletRequest request;
  
  @Context
  private HttpServletResponse response;

  @Inject
  private Logger logger;
  
  @Inject
  private OauthController oauthController;
  
  @Inject
  private SessionControllerDelegate sessionControllerDelegate;
  
  @Inject
  @RestSession
  private SessionController sessionController;

  @Inject
  private RESTSecurity restSecurity;
  
  @Inject
  private UserDAO userDAO;
  
  @Override
  public void filter(ContainerRequestContext requestContext) throws IOException {
    sessionControllerDelegate.setImplementation(sessionController);
    
    ResourceMethodInvoker methodInvoker = (ResourceMethodInvoker) requestContext.getProperty("org.jboss.resteasy.core.ResourceMethodInvoker");
    Method method = methodInvoker.getMethod();
    if (method == null) {
      requestContext.abortWith(Response.status(Response.Status.INTERNAL_SERVER_ERROR).build());
    } else {
      if (!method.isAnnotationPresent(Unsecure.class)) {
        AuthScope authScope = method.getAnnotation(AuthScope.class);
        if (authScope == null) {
          authScope = method.getDeclaringClass().getAnnotation(AuthScope.class);
        }

        if (authScope == null) {
          // AuthScope is required for the endpoint
          logger.severe("Returning 500 due to no auth scope specified for the method.");
          requestContext.abortWith(Response.status(Response.Status.INTERNAL_SERVER_ERROR).build());
          return;
        }
        
        String[] authScopes = authScope.value();
        boolean authenticated = false;
        
        if (oauthController.hasBearerAccessToken(request)) {
          ClientApplicationAccessToken clientApplicationAccessToken = oauthController.getClientApplicationAccessTokenFromRequest(request);

          // RFC 6750 invalid_token
          if (clientApplicationAccessToken == null || !clientApplicationAccessToken.isValidAccessToken()) {
            requestContext.abortWith(Response.status(Status.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"").build());
            return;
          }
          
          // RFC 6750 insufficient_scope
          if (!CollectionUtils.containsAny(clientApplicationAccessToken.getScopes(), authScope.value())) {
            requestContext.abortWith(Response.status(Status.FORBIDDEN).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"insufficient_scope\"").build());
            return;
          }
            
          authenticated = clientApplicationAccessToken != null 
              && clientApplicationAccessToken.isValidAccessToken() 
              && CollectionUtils.containsAny(clientApplicationAccessToken.getScopes(), authScopes);
        }
        else {
          HttpSession session = request.getSession(false);
          if (session != null) {
            Long loggedUserId = (Long) session.getAttribute("loggedUserId");
            if (loggedUserId != null) {
              User loggedUser = userDAO.findById(loggedUserId);
              if (loggedUser != null) {
                Role[] allowedRoles = new Role[] {
                    Role.ADMINISTRATOR,
                    Role.MANAGER,
                    Role.STUDY_PROGRAMME_LEADER,
                    Role.STUDY_GUIDER,
                    Role.TEACHER
                };
                
                authenticated = UserUtils.hasManagementOrganizationAccess(loggedUser) && loggedUser.hasAnyRole(allowedRoles);
              }
            }
          }
        }
        
        if (authenticated) {
          if (!restSecurity.hasPermission(method)) {
            requestContext.abortWith(Response.status(Response.Status.FORBIDDEN).build());
          }
        } else {
          requestContext.abortWith(Response.status(Status.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer").build());
        }
      }
    }
  }

}
