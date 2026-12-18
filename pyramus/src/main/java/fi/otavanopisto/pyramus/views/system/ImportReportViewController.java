package fi.otavanopisto.pyramus.views.system;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringWriter;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import jakarta.servlet.http.Part;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.TransformerException;

import org.apache.xpath.XPathAPI;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.w3c.dom.bootstrap.DOMImplementationRegistry;
import org.w3c.dom.ls.DOMImplementationLS;
import org.w3c.dom.ls.LSOutput;
import org.w3c.dom.ls.LSSerializer;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;

import fi.internetix.smvc.SmvcRuntimeException;
import fi.internetix.smvc.controllers.PageRequestContext;
import fi.otavanopisto.pyramus.dao.DAOFactory;
import fi.otavanopisto.pyramus.dao.reports.ReportCategoryDAO;
import fi.otavanopisto.pyramus.dao.reports.ReportContextDAO;
import fi.otavanopisto.pyramus.dao.reports.ReportDAO;
import fi.otavanopisto.pyramus.dao.users.StaffMemberDAO;
import fi.otavanopisto.pyramus.domainmodel.reports.Report;
import fi.otavanopisto.pyramus.domainmodel.reports.ReportCategory;
import fi.otavanopisto.pyramus.domainmodel.reports.ReportContext;
import fi.otavanopisto.pyramus.domainmodel.reports.ReportContextType;
import fi.otavanopisto.pyramus.domainmodel.reports.ReportFileFormat;
import fi.otavanopisto.pyramus.domainmodel.users.User;
import fi.otavanopisto.pyramus.framework.PyramusFormViewController;
import fi.otavanopisto.pyramus.framework.UserRole;
import fi.otavanopisto.pyramus.reports.ReportLanguage;
import fi.otavanopisto.pyramus.util.StringAttributeComparator;
import net.sf.json.JSONArray;
import net.sf.json.JSONObject;

public class ImportReportViewController extends PyramusFormViewController {

  @Override
  public void processForm(PageRequestContext requestContext) {
    ReportDAO reportDAO = DAOFactory.getInstance().getReportDAO();
    ReportCategoryDAO categoryDAO = DAOFactory.getInstance().getReportCategoryDAO();
    ReportContextDAO reportContextDAO = DAOFactory.getInstance().getReportContextDAO();

    List<Report> reports = reportDAO.listAll();
    Collections.sort(reports, new StringAttributeComparator("getName"));
    
    JSONArray contextTypesJSON = new JSONArray();
    List<String> contextTypes = new ArrayList<>();
    for (ReportContextType contextType : ReportContextType.values()) {
      contextTypes.add(contextType.toString());
      contextTypesJSON.add(contextType.toString());
    }
    
    JSONArray reportLanguagesJSON = new JSONArray();
    for (ReportLanguage reportLanguage : ReportLanguage.values()) {
      reportLanguagesJSON.add(reportLanguage.toString());
    }

    JSONArray reportsJSON = new JSONArray();
    for (Report report : reports) {
      JSONObject rObj = new JSONObject();
      
      List<ReportContext> contexts = reportContextDAO.listByReport(report);
      
      JSONArray rCtxs = new JSONArray();
      for (ReportContext ctx : contexts) {
        rCtxs.add(ctx.getContext().toString());
      }

      JSONArray langs = new JSONArray();
      for (ReportLanguage reportLanguage : report.getLanguages()) {
        langs.add(reportLanguage.toString());
      }
      
      rObj.put("id", report.getId().toString());
      rObj.put("name", report.getName());
      rObj.put("category", report.getCategory() != null ? report.getCategory().getId() : "");
      rObj.put("langs", langs);
      rObj.put("contexts", rCtxs);
      
      reportsJSON.add(rObj);
    }
    
    List<ReportCategory> categories = categoryDAO.listAll();
    
    Collections.sort(categories, new Comparator<ReportCategory>() {
      public int compare(ReportCategory o1, ReportCategory o2) {
        if (o1.getIndexColumn() == o2.getIndexColumn() || o1.getIndexColumn().equals(o2.getIndexColumn())) {
          return o1.getName() == null ? -1 : o2.getName() == null ? 1 : o1.getName().compareTo(o2.getName());
        }
        else {
          return o1.getIndexColumn() == null ? -1 : o2.getIndexColumn() == null ? 1 : o1.getIndexColumn().compareTo(o2.getIndexColumn());
        }
      }
    });
    
    setJsDataVariable(requestContext, "reports", reportsJSON.toString());
    setJsDataVariable(requestContext, "contextTypes", contextTypesJSON.toString());
    setJsDataVariable(requestContext, "languages", reportLanguagesJSON.toString());
    
    requestContext.getRequest().setAttribute("reports", reports);
    requestContext.getRequest().setAttribute("reportCategories", categories);
    requestContext.getRequest().setAttribute("reportLanguages", ReportLanguage.values());
    requestContext.getRequest().setAttribute("contextTypes", contextTypes);
    requestContext.setIncludeJSP("/templates/system/importreport.jsp");
  }

  @Override
  public void processSend(PageRequestContext requestContext) {
    ReportDAO reportDAO = DAOFactory.getInstance().getReportDAO();
    ReportCategoryDAO categoryDAO = DAOFactory.getInstance().getReportCategoryDAO();
    StaffMemberDAO userDAO = DAOFactory.getInstance().getStaffMemberDAO();
    
    Long existingReportId = requestContext.getLong("report");
    String name = requestContext.getString("name");
    Part file = requestContext.getFile("file");
    String fileName = file.getSubmittedFileName();
    Long categoryId = requestContext.getLong("category");

    Set<ReportLanguage> reportLanguages = new HashSet<>();
    for (ReportLanguage lang : ReportLanguage.values()) {
      if (Boolean.TRUE.equals(requestContext.getBoolean(String.format("lang.%s", lang.toString())))) {
        reportLanguages.add(lang);
      }
    }
    
    try {
      String reportData = null;
      ReportFileFormat reportFormat = null;
      if (file.getSize() > 0) {
        if (fileName.endsWith(".rptdesign")) {
          reportData = handleRptdesign(file);
          reportFormat = ReportFileFormat.RPTDESIGN;
        }
        else if (fileName.endsWith(".ftl")) {
          reportData = new String(file.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
          reportFormat = ReportFileFormat.FTL;
        }
      }
      
      User loggedUser = userDAO.findById(requestContext.getLoggedUserId());
      ReportCategory category = categoryId != null ? categoryDAO.findById(categoryId) : null;

      // Default to reloading the import page (this could be more elegant - i.e. keep the form data when the report type is ftl)
      requestContext.setRedirectURL(requestContext.getReferer(true));

      if (existingReportId != null) {
        Report report = reportDAO.findById(existingReportId);
        if (name == null && reportData == null) {
          reportDAO.delete(report);
          requestContext.setRedirectURL(requestContext.getReferer(true));
        }
        else {
          reportDAO.update(report, name, category, reportLanguages);

          if (reportData != null) {
            reportDAO.updateData(report, reportData, reportFormat, loggedUser);
          }
          
          handleContexts(requestContext, report);
          if (report.getFormat() == ReportFileFormat.RPTDESIGN) {
            requestContext.setRedirectURL(requestContext.getRequest().getContextPath()
                + "/reports/viewreport.page?&reportId=" + report.getId());
          }
        }
      }
      else {
        Report report = reportDAO.create(name, reportData, reportFormat, reportLanguages, loggedUser);
        report = reportDAO.updateCategory(report, category, loggedUser);
        handleContexts(requestContext, report);
        if (report.getFormat() == ReportFileFormat.RPTDESIGN) {
          requestContext.setRedirectURL(requestContext.getRequest().getContextPath()
              + "/reports/viewreport.page?&reportId=" + report.getId());
        }
      }
    }
    catch (IOException e) {
      throw new SmvcRuntimeException(e);
    }
    catch (ParserConfigurationException e) {
      throw new SmvcRuntimeException(e);
    }
    catch (SAXException e) {
      throw new SmvcRuntimeException(e);
    }
    catch (TransformerException e) {
      throw new SmvcRuntimeException(e);
    }
    catch (ClassNotFoundException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    } catch (InstantiationException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    } catch (IllegalAccessException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    } catch (ClassCastException e) {
      // TODO Auto-generated catch block
      e.printStackTrace();
    }
  }

  private String handleRptdesign(Part file) throws ParserConfigurationException, UnsupportedEncodingException, SAXException, IOException, TransformerException, ClassNotFoundException, InstantiationException, IllegalAccessException, ClassCastException {
    DocumentBuilder db = documentBuilderFactory.newDocumentBuilder();
    Document reportDocument = db.parse(new InputSource(new InputStreamReader(file.getInputStream(), "UTF-8")));
    NodeList hibernateDataSources = XPathAPI.selectNodeList(reportDocument.getDocumentElement(),
        "data-sources/oda-data-source[@extensionID='org.jboss.tools.birt.oda']");
    for (int i = 0, l = hibernateDataSources.getLength(); i < l; i++) {
      Element dataSourceElement = (Element) hibernateDataSources.item(i);
      Node configurationProperyNode = XPathAPI.selectSingleNode(dataSourceElement, "property[@name='configuration']");
      if (configurationProperyNode != null)
        dataSourceElement.removeChild(configurationProperyNode);

      Element jndiNameElement = (Element) XPathAPI.selectSingleNode(dataSourceElement, "property[@name='jndiName']");
      if (jndiNameElement == null) {
        jndiNameElement = reportDocument.createElement("property");
        jndiNameElement.setAttribute("name", "jndiName");
        dataSourceElement.appendChild(jndiNameElement);
      }

      jndiNameElement.setTextContent("pyramusSessionFactory");
    }

    reportDocument.getDocumentElement().getAttributeNode("version").setTextContent("3.2.20");

    NodeList jdbcDataSources = XPathAPI.selectNodeList(reportDocument.getDocumentElement(),
        "data-sources/oda-data-source[@extensionID='org.eclipse.birt.report.data.oda.jdbc']");
    for (int i = 0, l = jdbcDataSources.getLength(); i < l; i++) {
      Element dataSourceElement = (Element) jdbcDataSources.item(i);

      Node removeNode = XPathAPI.selectSingleNode(dataSourceElement, "property[@name='odaUser']");
      if (removeNode != null)
        dataSourceElement.removeChild(removeNode);
      removeNode = XPathAPI.selectSingleNode(dataSourceElement, "property[@name='odaURL']");
      if (removeNode != null)
        dataSourceElement.removeChild(removeNode);
      removeNode = XPathAPI.selectSingleNode(dataSourceElement, "encrypted-property[@name='odaPassword']");
      if (removeNode != null)
        dataSourceElement.removeChild(removeNode);
      removeNode = XPathAPI.selectSingleNode(dataSourceElement, "property[@name='odaDriverClass']");
      if (removeNode != null)
        dataSourceElement.removeChild(removeNode);
      removeNode = XPathAPI.selectSingleNode(dataSourceElement, "list-property[@name='privateDriverProperties']");
      if (removeNode != null)
        dataSourceElement.removeChild(removeNode);
      
      Element jndiNameElement = (Element) XPathAPI.selectSingleNode(dataSourceElement, "property[@name='odaJndiName']");
      if (jndiNameElement == null) {
        jndiNameElement = reportDocument.createElement("property");
        jndiNameElement.setAttribute("name", "odaJndiName");
        dataSourceElement.appendChild(jndiNameElement);
      }
      
      jndiNameElement.setTextContent("jdbc/pyramus");
    }

    StringWriter stringWriter = new StringWriter();
    
    DOMImplementationRegistry registry = DOMImplementationRegistry.newInstance();    
    DOMImplementationLS impl = (DOMImplementationLS) registry.getDOMImplementation("XML 3.0 LS 3.0");

    LSSerializer serializer = impl.createLSSerializer();
    LSOutput output = impl.createLSOutput();

    output.setEncoding("UTF-8");
    output.setCharacterStream(stringWriter);
    serializer.write(reportDocument, output);
    
    return stringWriter.toString();
  }
  
  private void handleContexts(PageRequestContext requestContext, Report report) {
    ReportContextDAO reportContextDAO = DAOFactory.getInstance().getReportContextDAO();
    for (ReportContextType contextType : ReportContextType.values()) {
      ReportContext context = reportContextDAO.findByReportAndContextType(report, contextType);
      
      boolean selected = requestContext.getBoolean("context." + contextType.toString());
      
      if (selected && context == null)
        reportContextDAO.create(report, contextType);
      else if (!selected && context != null)
        reportContextDAO.delete(context);
    }
  }
  
  public UserRole[] getAllowedRoles() {
    return new UserRole[] { UserRole.ADMINISTRATOR };
  }

  private DocumentBuilderFactory documentBuilderFactory = DocumentBuilderFactory.newInstance();
}