package com.ramlabz.hcc;

import java.net.URL;
import java.net.HttpURLConnection;
import java.util.Locale;

/** Provider boundary. Only a read-only health probe is implemented in V0.1. */
interface HomeProvider {
    String probe() throws Exception;
}

final class HomeAssistantProvider implements HomeProvider {
    private final URL base;
    HomeAssistantProvider(String endpoint) throws Exception {
        base = new URL(endpoint.trim());
        String host = base.getHost().toLowerCase(Locale.ROOT);
        boolean loopback = host.equals("localhost") || host.equals("127.0.0.1");
        if (host.isEmpty() || base.getUserInfo() != null || base.getQuery() != null
                || base.getRef() != null || !(base.getPath().isEmpty() || base.getPath().equals("/"))
                || !(base.getProtocol().equals("https") || (loopback && base.getProtocol().equals("http")))) {
            throw new IllegalArgumentException("Use an HTTPS base URL or local loopback HTTP URL.");
        }
    }
    @Override public String probe() throws Exception {
        URL url = new URL(base, "/api/");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(5000);
        connection.setReadTimeout(5000);
        try {
            int status = connection.getResponseCode();
            if (status == 401 || status == 403) return "Server reachable; authorization required.";
            if (status == 200) return "Endpoint reachable; authentication not verified.";
            return "Endpoint returned HTTP " + status;
        } finally {
            connection.disconnect();
        }
    }
}
