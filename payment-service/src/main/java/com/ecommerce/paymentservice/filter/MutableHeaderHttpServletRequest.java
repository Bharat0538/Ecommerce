package com.ecommerce.paymentservice.filter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Map;

public class MutableHeaderHttpServletRequest extends HttpServletRequestWrapper {

    private final Map<String, String> customHeaders = new HashMap<>();

    public MutableHeaderHttpServletRequest(HttpServletRequest request) {
        super(request);
    }

    public void putHeader(String name, String value) {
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
        Map<String, String> combined = new HashMap<>();
        Enumeration<String> names = ((HttpServletRequest) getRequest()).getHeaderNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            combined.put(name, ((HttpServletRequest) getRequest()).getHeader(name));
        }
        combined.putAll(customHeaders);
        return Collections.enumeration(combined.keySet());
    }
}
