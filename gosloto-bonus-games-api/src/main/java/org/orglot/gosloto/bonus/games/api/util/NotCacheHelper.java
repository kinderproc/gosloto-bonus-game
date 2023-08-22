package org.orglot.gosloto.bonus.games.api.util;

import javax.servlet.http.HttpServletResponse;

/**
 * Установка заголовков, касающихся кеширования ответов
 */
public class NotCacheHelper {

  private static final String JSON_MIME = "application/json; charset=UTF-8";

  private static final String JS_MIME = "application/javascript; charset=UTF-8";

  private static final String XML_MIME = "text/xml; charset=UTF-8";

  public static void setHeaders(HttpServletResponse response) {
    response.setCharacterEncoding("UTF-8");
    setOnlyHeaders(response);
  }

  public static void setHeaders(HttpServletResponse response, String contentType) {
    setHeaders(response, contentType, false);
  }

  public static void setHeaders(HttpServletResponse response, String contentType, boolean cache) {
    if (!contentType.contains(";")) {
      contentType = contentType + "; charset=UTF-8";
    }
    response.setContentType(contentType);
    if (!cache) {
      setHeaders(response);
    }
  }

  public static void setOnlyHeaders(HttpServletResponse response) {
    response.setHeader("Expires", "0");
    response.setHeader("Last-Modified", "Mon, 26 Jul 1997 05:00:00 GMT");
    response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
    response.setHeader("Pragma", "no-cache");
  }

  public static void setHeadersXml(HttpServletResponse response) {
    setHeaders(response, XML_MIME, false);
  }

  public static void setHeadersJson(HttpServletResponse response) {
    setHeaders(response, JSON_MIME, false);
  }

  public static void setHeadersJson(HttpServletResponse response, boolean cache) {
    setHeaders(response, JSON_MIME, cache);
  }

  public static void setHeadersJavascript(HttpServletResponse response) {
    setHeaders(response, JS_MIME, false);
  }

  public static void setHeadersJavascript(HttpServletResponse response, boolean cache) {
    setHeaders(response, JS_MIME, cache);
  }
}
