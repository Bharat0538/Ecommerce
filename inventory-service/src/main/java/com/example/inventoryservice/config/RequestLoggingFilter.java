package com.example.inventoryservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.Collections;
import java.util.Enumeration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestLoggingFilter extends OncePerRequestFilter {

    private static final Logger INCOMING_LOGGER = LoggerFactory.getLogger("INCOMING_LOG");
    private static final int MAX_BODY_CHARS = 10_000;
    private static final String TRX_HEADER = "X-Trx-Id";
    private static final String PARENT_TRX_HEADER = "X-Parent-Trx-Id";
    private static final String SUB_TRX_HEADER = "X-Sub-Trx-Id";

    private final ObjectMapper objectMapper;
    private final String serviceName;

    public RequestLoggingFilter(ObjectMapper objectMapper,
                                @Value("${spring.application.name:inventory-service}") String serviceName) {
        this.objectMapper = objectMapper;
        this.serviceName = serviceName;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        long startMs = System.currentTimeMillis();

        String requestTrxId = blankToNull(request.getHeader(TRX_HEADER));
        String parentTrxId = blankToNull(request.getHeader(PARENT_TRX_HEADER));
        String subTrxId = blankToNull(request.getHeader(SUB_TRX_HEADER));
        String mainTrxId = requestTrxId != null ? requestTrxId : (parentTrxId != null ? parentTrxId : generateId("trx"));

        MutableHeaderHttpServletRequest requestWithHeaders = new MutableHeaderHttpServletRequest(request);
        requestWithHeaders.putHeader(TRX_HEADER, mainTrxId);
        if (parentTrxId != null) requestWithHeaders.putHeader(PARENT_TRX_HEADER, parentTrxId);
        if (subTrxId != null) requestWithHeaders.putHeader(SUB_TRX_HEADER, subTrxId);

        ContentCachingRequestWrapper requestWrapper = new ContentCachingRequestWrapper(requestWithHeaders);
        ContentCachingResponseWrapper responseWrapper = new ContentCachingResponseWrapper(response);
        responseWrapper.setHeader(TRX_HEADER, mainTrxId);

        MDC.put("trxId", mainTrxId);
        if (parentTrxId != null) MDC.put("parentTrxId", parentTrxId);
        if (subTrxId != null) MDC.put("subTrxId", subTrxId);

        try {
            filterChain.doFilter(requestWrapper, responseWrapper);
        } finally {
            long durationMs = System.currentTimeMillis() - startMs;
            logIncoming(requestWrapper, responseWrapper, mainTrxId, parentTrxId, subTrxId, durationMs);
            responseWrapper.copyBodyToResponse();
            MDC.remove("trxId");
            MDC.remove("parentTrxId");
            MDC.remove("subTrxId");
        }
    }

    private void logIncoming(ContentCachingRequestWrapper request,
                             ContentCachingResponseWrapper response,
                             String trxId,
                             String parentTrxId,
                             String subTrxId,
                             long durationMs) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("logType", "INCOMING");
        payload.put("service", serviceName);
        payload.put("timestamp", OffsetDateTime.now().toString());
        payload.put("trxId", trxId);
        payload.put("parentTrxId", parentTrxId);
        payload.put("subTrxId", subTrxId);
        payload.put("method", request.getMethod());
        payload.put("path", request.getRequestURI());
        payload.put("query", request.getQueryString());
        payload.put("status", response.getStatus());
        payload.put("durationMs", durationMs);
        payload.put("requestHeaders", toHeadersMap(request.getHeaderNames(), request::getHeader));
        payload.put("requestBody", readBody(request.getContentAsByteArray()));
        payload.put("responseHeaders", toHeadersMap(Collections.enumeration(response.getHeaderNames()), response::getHeader));
        payload.put("responseBody", readBody(response.getContentAsByteArray()));

        try {
            INCOMING_LOGGER.info(objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            INCOMING_LOGGER.error("Failed to serialize incoming log payload", ex);
        }
    }

    private Map<String, String> toHeadersMap(Enumeration<String> names, java.util.function.Function<String, String> getter) {
        Map<String, String> map = new LinkedHashMap<>();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            map.put(name, getter.apply(name));
        }
        return map;
    }

    private String readBody(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        String value = new String(bytes, StandardCharsets.UTF_8);
        return value.length() > MAX_BODY_CHARS ? value.substring(0, MAX_BODY_CHARS) + "...(truncated)" : value;
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value;
    }

    private String generateId(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + ThreadLocalRandom.current().nextInt(100000);
    }

    private static class MutableHeaderHttpServletRequest extends HttpServletRequestWrapper {
        private final Map<String, String> customHeaders = new LinkedHashMap<>();

        MutableHeaderHttpServletRequest(HttpServletRequest request) {
            super(request);
        }

        void putHeader(String name, String value) {
            customHeaders.put(name, value);
        }

        @Override
        public String getHeader(String name) {
            String headerValue = customHeaders.get(name);
            if (headerValue != null) {
                return headerValue;
            }
            return ((HttpServletRequest) getRequest()).getHeader(name);
        }

        @Override
        public Enumeration<String> getHeaderNames() {
            Map<String, String> combined = new LinkedHashMap<>();
            Enumeration<String> names = ((HttpServletRequest) getRequest()).getHeaderNames();
            while (names.hasMoreElements()) {
                String name = names.nextElement();
                combined.put(name, ((HttpServletRequest) getRequest()).getHeader(name));
            }
            combined.putAll(customHeaders);
            return Collections.enumeration(combined.keySet());
        }
    }
}
