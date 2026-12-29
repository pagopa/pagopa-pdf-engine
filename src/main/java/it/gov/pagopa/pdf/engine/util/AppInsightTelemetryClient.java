package it.gov.pagopa.pdf.engine.util;

import com.microsoft.applicationinsights.TelemetryClient;

import java.util.Map;

public class AppInsightTelemetryClient {

    private static final String EVENT_NAME = "PDF_ENGINE_JAVA";
    private static final String TITLE_PROPERTY = "title";

    private final TelemetryClient telemetryClient;

    public AppInsightTelemetryClient() {
        this.telemetryClient = new TelemetryClient();
    }

    public void trackHttpPoolEvent(Map<String, String> properties, Map<String, Double> measurements) {
        this.telemetryClient.trackEvent(EVENT_NAME, properties, measurements);
    }

    public void createCustomEvent(String title, String details) {
        Map<String, String> props =
                Map.of(
                        "type",
                        "PDF_ENGINE_JAVA_LOG",
                        TITLE_PROPERTY,
                        title,
                        "details",
                        details);
        this.telemetryClient.trackEvent(EVENT_NAME, props, null);
    }

    public void createCustomEventError(String title, Exception e) {
        String message = e.getMessage() != null ? e.getMessage() : "";
        Map<String, String> props =
                Map.of(
                        "type",
                        "PDF_ENGINE_JAVA_ERROR",
                        TITLE_PROPERTY,
                        title,
                        "details",
                        message,
                        "cause",
                        e.getCause() != null ? e.getCause().getMessage() : message);
        this.telemetryClient.trackEvent(EVENT_NAME, props, null);
    }

    public void createCustomEventError(String title) {
        Map<String, String> props =
                Map.of(
                        "type",
                        "PDF_ENGINE_JAVA_ERROR  ",
                        TITLE_PROPERTY,
                        title);
        this.telemetryClient.trackEvent(EVENT_NAME, props, null);
    }


}
