package com.herocc.school.aspencheck.aspen;

import com.herocc.school.aspencheck.AspenCheck;
import com.herocc.school.aspencheck.District;
import com.herocc.school.aspencheck.GenericWebFetch;
import org.jsoup.Connection;
import org.jsoup.HttpStatusException;
import org.jsoup.Jsoup;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class AspenWebFetch extends GenericWebFetch {
  public String districtName;
  
  private Connection.Response courseListPage;
  private Connection.Response schedulePage;
  private Connection.Response studentInfoPage;
  
  public AspenWebFetch(String dName, String username, String password) {
    this.districtName = dName;
    
    this.login(username, password);
  }
  
  public AspenWebFetch(District district) {
    this.districtName = district.districtName;
    this.login(district.aspenUsername, district.aspenPassword);
  }

  public String getAspenDomain() {
    return "https://" + districtName + ".myfollett.com";
  }

  public String getAspenBaseUrl() {
    if (AspenCheck.config.districts.containsKey(this.districtName)) {
      District d = AspenCheck.config.districts.get(this.districtName);
      return d.aspenBaseUrl;
    }
    return getAspenDomain() + "/aspen";
  }
  
  public Boolean areCredsCorrect() {
    try {
      return getPage(getAspenBaseUrl() + "/home.do").statusCode() == 200;
    } catch (IOException e) {
      logRequestFailure("verifying the Aspen session", e);
    }
    return false;
  }
  
  public Connection.Response getStudentInfoPage() {
    if (studentInfoPage != null) return studentInfoPage;
    try {
      studentInfoPage = getPage(getAspenBaseUrl() + "/portalStudentDetail.do?navkey=myInfo.details.detail&maximized=true");
      return studentInfoPage;
    } catch (IOException e) {
      logRequestFailure("fetching the Aspen student information page", e);
    }
    return null;
  }
  
  public Connection.Response getCourseListPage() {
    if (courseListPage != null) return courseListPage;
    try {
      courseListPage = getPage(getAspenBaseUrl() + "/portalClassList.do?navkey=academics.classes.list&maximized=true");
      return courseListPage;
    } catch (IOException e) {
      logRequestFailure("fetching the Aspen course list", e);
    }
    return null;
  }
  
  public Connection.Response getCourseInfoPage(String courseId) {
    Map<String, String> map = new HashMap<>();
    map.put("selectedStudentOid", courseId);
    try {
      return getPage(getAspenBaseUrl() + "/portalClassDetail.do?navkey=academics.classes.list.detail&maximized=true", map);
    } catch (IOException e) {
      logRequestFailure("fetching the Aspen course details", e);
    }
    return null;
  }
  
  public Connection.Response getCourseAssignmentsPage(String courseId) {
    Map<String, String> map = new HashMap<>();
    map.put("oid", courseId);
    try {
      return getPage(getAspenBaseUrl() + "/portalAssignmentList.do?navkey=academics.classes.list.gcd&maximized=true", map);
    } catch (IOException e) {
      logRequestFailure("fetching the Aspen assignment list", e);
    }
    return null;
  }
  
  public Connection.Response getSchedulePage() {
    if (schedulePage != null) return schedulePage;
    try {
      schedulePage = getPage(getAspenBaseUrl() + "/studentScheduleContextList.do?navkey=myInfo.sch.list");
      return schedulePage;
    } catch (IOException e) {
      logRequestFailure("fetching the Aspen schedule page", e);
    }
    return null;
  }
  
  public Connection.Response login(String username, String password) {
    String operation = "loading the Aspen login page";
    try {
      String loginUrl = getAspenDomain() + "/aspen-login";
      Connection.Response loginPageResponse = Jsoup.connect(loginUrl)
                      .userAgent(AspenCheck.config.webUserAgent)
                      .timeout(10 * 1000)
                      .followRedirects(true)
                      .execute();
      
      Map<String, String> mapLoginPageCookies = loginPageResponse.cookies();
      Map<String, String> mapParams = new HashMap<>();
      mapParams.put("deploymentId", districtName);
      mapParams.put("userEvent", "930");
      mapParams.put("username", username);
      mapParams.put("password", password);
      mapParams.put("mobile", "false");
      
      if (username == null || password == null) {
        AspenCheck.log.warning("Aspen login skipped because credentials are missing");
        return null;
      }
      
      operation = "submitting the Aspen login form";
      Connection.Response responsePostLogin = Jsoup.connect(loginUrl)
              .referrer(loginUrl)
              .userAgent(AspenCheck.config.webUserAgent)
              .timeout(10 * 1000)
              .method(Connection.Method.POST)
              .data(mapParams)
              .cookies(mapLoginPageCookies)
              .followRedirects(true)
              .execute();
      
      Map<String, String> mapLoggedInCookies = responsePostLogin.cookies();
      demCookies.putAll(mapLoggedInCookies);
      demCookies.putAll(mapLoginPageCookies);
  
      return responsePostLogin;
    } catch (IOException e) {
      logRequestFailure(operation, e);
      return null;
    }
  }

  private static void logRequestFailure(String operation, IOException failure) {
    // Exception messages can include URLs supplied by the upstream server.
    String details = failure.getClass().getSimpleName();
    if (failure instanceof HttpStatusException httpError) {
      details += ", HTTP " + httpError.getStatusCode();
    }
    AspenCheck.log.warning("Error while " + operation + " (" + details + ")");
  }
}
