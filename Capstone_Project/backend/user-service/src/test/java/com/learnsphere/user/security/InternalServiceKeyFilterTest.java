package com.learnsphere.user.security;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

class InternalServiceKeyFilterTest {

    private InternalServiceKeyFilter filter;
    private final String validKey = "test-internal-key-min-16-chars";

    @BeforeEach
    void setUp() {
        filter = new InternalServiceKeyFilter();
        ReflectionTestUtils.setField(filter, "configuredKey", validKey);
        filter.init();
    }

    @Test
    void rejectsMissingOrWrongKeyOnInternalPaths() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("PUT", "/internal/users/u-1");
        req.addHeader(InternalServiceKeyFilter.INTERNAL_KEY_HEADER, "wrong-key");
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(req, res, chain);

        assertThat(res.getStatus()).isEqualTo(403);
        assertThat(res.getContentAsString(StandardCharsets.UTF_8)).contains("FORBIDDEN");
    }

    @Test
    void allowsMatchingKeyOnInternalPaths() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("PUT", "/internal/users/u-1");
        req.addHeader(InternalServiceKeyFilter.INTERNAL_KEY_HEADER, validKey);
        MockHttpServletResponse res = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(req, res, chain);

        assertThat(res.getStatus()).isEqualTo(200);
        assertThat(chain.getRequest()).isNotNull();
    }
}
