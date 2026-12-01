package it.gov.pagopa.pdf.engine.util;

import com.microsoft.applicationinsights.TelemetryClient;

import java.util.Map;

public class AppInsightTelemetryClient {

    private final String connectionString = System.getenv("APPLICATIONINSIGHTS_CONNECTION_STRING");

    private final TelemetryClient telemetryClient;

    public AppInsightTelemetryClient() {
        this.telemetryClient = new TelemetryClient();
    }

    public void trackHttpPoolEvent(Map<String, String> properties, Map<String, Double> measurements) {
        this.telemetryClient.trackEvent("PDF_ENGINE_JAVA", properties, measurements);
    }

    public void createCustomEvent(String title, String details) {
        Map<String, String> props =
                Map.of(
                        "type",
                        "PDF_ENGINE_JAVA_LOG",
                        "title",
                        title,
                        "details",
                        details);
        this.telemetryClient.trackEvent("PDF_ENGINE_JAVA", props, null);
    }

    public void createCustomEventError(String title, Exception e) {
        String message = e.getMessage() != null ? e.getMessage() : "";
        Map<String, String> props =
                Map.of(
                        "type",
                        "PDF_ENGINE_JAVA_ERROR",
                        "title",
                        title,
                        "details",
                        message,
                        "cause",
                        e.getCause() != null ? e.getCause().getMessage() : message);
        this.telemetryClient.trackEvent("PDF_ENGINE_JAVA", props, null);
    }

    public void createCustomEventError(String title) {
        Map<String, String> props =
                Map.of(
                        "type",
                        "PDF_ENGINE_JAVA_ERROR  ",
                        "title",
                        title);
        this.telemetryClient.trackEvent("PDF_ENGINE_JAVA", props, null);
    }


}
