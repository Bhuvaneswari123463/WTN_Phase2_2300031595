package com.learnsphere.auth.security;

import com.learnsphere.auth.config.AuthProperties;
import com.learnsphere.auth.util.AuthCryptoUtil;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class CookieService {

    public static final String REFRESH_COOKIE_NAME = "ls_refresh_token";
    public static final String CSRF_COOKIE_NAME = "ls_csrf";
    public static final String CSRF_HEADER_NAME = "X-CSRF-Token";
    private static final String COOKIE_PATH = "/api/auth";

    private final AuthProperties props;

    public CookieService(AuthProperties props) {
        this.props = props;
    }

    public void attachSessionCookies(HttpServletResponse response, String rawRefreshToken) {
        String csrfToken = AuthCryptoUtil.generateOpaqueToken(24);
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, rawRefreshToken)
                .httpOnly(true)
                .secure(props.isCookieSecure())
                .sameSite(props.getCookieSameSite())
                .path(COOKIE_PATH)
                .maxAge(props.getRefreshExpirationSeconds())
                .build();

        // Double-submit CSRF cookie readable by same-origin SPA and echoed in X-CSRF-Token
        ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE_NAME, csrfToken)
                .httpOnly(false)
                .secure(props.isCookieSecure())
                .sameSite(props.getCookieSameSite())
                .path("/")
                .maxAge(props.getRefreshExpirationSeconds())
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    public void clearSessionCookies(HttpServletResponse response) {
        ResponseCookie refreshCookie = ResponseCookie.from(REFRESH_COOKIE_NAME, "")
                .httpOnly(true)
                .secure(props.isCookieSecure())
                .sameSite(props.getCookieSameSite())
                .path(COOKIE_PATH)
                .maxAge(0)
                .build();

        ResponseCookie csrfCookie = ResponseCookie.from(CSRF_COOKIE_NAME, "")
                .httpOnly(false)
                .secure(props.isCookieSecure())
                .sameSite(props.getCookieSameSite())
                .path("/")
                .maxAge(0)
                .build();

        response.addHeader(HttpHeaders.SET_COOKIE, refreshCookie.toString());
        response.addHeader(HttpHeaders.SET_COOKIE, csrfCookie.toString());
    }

    public String readCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName()) && StringUtils.hasText(cookie.getValue())) {
                return cookie.getValue();
            }
        }
        return null;
    }

    public boolean isValidDoubleSubmitCsrf(HttpServletRequest request) {
        String cookieVal = readCookie(request, CSRF_COOKIE_NAME);
        String headerVal = request.getHeader(CSRF_HEADER_NAME);
        return StringUtils.hasText(cookieVal)
                && StringUtils.hasText(headerVal)
                && AuthCryptoUtil.constantTimeEquals(cookieVal, headerVal.trim());
    }
}
