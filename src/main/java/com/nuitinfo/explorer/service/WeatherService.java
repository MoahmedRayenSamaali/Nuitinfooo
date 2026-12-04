package com.nuitinfo.explorer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.nuitinfo.explorer.domain.enums.StatusLevel;
import com.nuitinfo.explorer.domain.enums.WeatherDataOrigin;
import com.nuitinfo.explorer.dto.TelemetryDtos.WeatherForecastPointDto;
import com.nuitinfo.explorer.dto.TelemetryDtos.WeatherSnapshotDto;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

@Service
public class WeatherService {

    private final double latitude;
    private final double longitude;
    private final RestClient restClient;
    private volatile WeatherSnapshotDto latestSnapshot;

    public WeatherService(
            @Value("${app.weather.latitude}") double latitude,
            @Value("${app.weather.longitude}") double longitude) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.restClient = RestClient.builder()
                .baseUrl("https://api.open-meteo.com")
                .build();
        this.latestSnapshot = buildSimulatedSnapshot();
    }

    public WeatherSnapshotDto getCurrentWeather() {
        return latestSnapshot;
    }

    public double getMaxGust3h() {
        WeatherSnapshotDto snapshot = latestSnapshot;
        if (snapshot.hourlyForecast24h() == null || snapshot.hourlyForecast24h().isEmpty()) {
            return snapshot.gustKmh() != null ? snapshot.gustKmh() : 0.0;
        }
        return snapshot.hourlyForecast24h().stream()
                .limit(3)
                .mapToDouble(p -> p.gustKmh() != null ? p.gustKmh() : 0.0)
                .max()
                .orElse(0.0);
    }

    @Scheduled(fixedDelayString = "${app.weather.refresh-ms:900000}")
    public void refreshFromOpenMeteo() {
        try {
            JsonNode root = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/v1/forecast")
                            .queryParam("latitude", latitude)
                            .queryParam("longitude", longitude)
                            .queryParam("current", "temperature_2m,relative_humidity_2m,wind_speed_10m,wind_gusts_10m,uv_index")
                            .queryParam("hourly", "temperature_2m,relative_humidity_2m,wind_speed_10m,wind_gusts_10m,uv_index,weather_code,precipitation_probability")
                            .queryParam("daily", "temperature_2m_max,wind_speed_10m_max,wind_gusts_10m_max,uv_index_max,weather_code,precipitation_probability_max")
                            .queryParam("timezone", "UTC")
                            .build())
                    .retrieve()
                    .body(JsonNode.class);

            if (root != null && root.has("current")) {
                this.latestSnapshot = parseOpenMeteo(root);
            }
        } catch (Exception ex) {
            if (this.latestSnapshot != null && this.latestSnapshot.origin() == WeatherDataOrigin.LIVE_API) {
                WeatherSnapshotDto prev = this.latestSnapshot;
                this.latestSnapshot = new WeatherSnapshotDto(
                        prev.latitude(), prev.longitude(), WeatherDataOrigin.CACHE_STALE,
                        prev.fetchedAt(), prev.currentTempC(), prev.humidityPct(),
                        prev.windKmh(), prev.gustKmh(), prev.uvIndex(),
                        prev.stormRiskIn3h(), prev.heatRiskIndex(), prev.heatRiskLevel(),
                        prev.hourlyForecast24h(), prev.dailyForecast7d()
                );
            }
        }
    }

    public static double computeHeatRiskIndex(double tempC, double humidityPct) {
        return Math.round((tempC + 0.1 * humidityPct) * 10.0) / 10.0;
    }

    public static StatusLevel computeHeatRiskLevel(double heatRiskIndex, double tempC) {
        if (heatRiskIndex >= 45.0 || tempC >= 45.0) {
            return StatusLevel.CRITICAL;
        }
        if (heatRiskIndex >= 38.0 || tempC >= 38.0) {
            return StatusLevel.WARNING;
        }
        return StatusLevel.OK;
    }

    private WeatherSnapshotDto parseOpenMeteo(JsonNode root) {
        JsonNode current = root.get("current");
        double tempC = current.path("temperature_2m").asDouble(34.0);
        double humidity = current.path("relative_humidity_2m").asDouble(18.0);
        double wind = current.path("wind_speed_10m").asDouble(15.0);
        double gust = current.path("wind_gusts_10m").asDouble(24.0);
        double uv = current.path("uv_index").asDouble(8.0);

        List<WeatherForecastPointDto> hourly = parseHourly(root.path("hourly"));
        List<WeatherForecastPointDto> daily = parseDaily(root.path("daily"));

        double maxGust3h = hourly.stream().limit(3)
                .mapToDouble(p -> p.gustKmh() != null ? p.gustKmh() : 0.0)
                .max()
                .orElse(gust);
        boolean stormRisk = maxGust3h > 60.0;
        double heatIndex = computeHeatRiskIndex(tempC, humidity);
        StatusLevel heatLevel = computeHeatRiskLevel(heatIndex, tempC);

        return new WeatherSnapshotDto(
                latitude, longitude, WeatherDataOrigin.LIVE_API, Instant.now(),
                tempC, humidity, wind, gust, uv, stormRisk, heatIndex, heatLevel,
                hourly, daily
        );
    }

    private List<WeatherForecastPointDto> parseHourly(JsonNode hourly) {
        List<WeatherForecastPointDto> list = new ArrayList<>();
        JsonNode times = hourly.path("time");
        int count = Math.min(24, times.size());
        for (int i = 0; i < count; i++) {
            list.add(new WeatherForecastPointDto(
                    times.get(i).asText(),
                    hourly.path("temperature_2m").path(i).asDouble(32.0),
                    hourly.path("wind_speed_10m").path(i).asDouble(15.0),
                    hourly.path("wind_gusts_10m").path(i).asDouble(22.0),
                    hourly.path("relative_humidity_2m").path(i).asDouble(18.0),
                    hourly.path("uv_index").path(i).asDouble(0.0),
                    hourly.path("weather_code").path(i).asInt(0),
                    hourly.path("precipitation_probability").path(i).asDouble(0.0)
            ));
        }
        return list;
    }

    private List<WeatherForecastPointDto> parseDaily(JsonNode daily) {
        List<WeatherForecastPointDto> list = new ArrayList<>();
        JsonNode times = daily.path("time");
        int count = Math.min(7, times.size());
        for (int i = 0; i < count; i++) {
            list.add(new WeatherForecastPointDto(
                    times.get(i).asText(),
                    daily.path("temperature_2m_max").path(i).asDouble(38.0),
                    daily.path("wind_speed_10m_max").path(i).asDouble(20.0),
                    daily.path("wind_gusts_10m_max").path(i).asDouble(30.0),
                    null,
                    daily.path("uv_index_max").path(i).asDouble(8.0),
                    daily.path("weather_code").path(i).asInt(0),
                    daily.path("precipitation_probability_max").path(i).asDouble(0.0)
            ));
        }
        return list;
    }

    private WeatherSnapshotDto buildSimulatedSnapshot() {
        double tempC = 36.5;
        double humidity = 16.0;
        double heatIndex = computeHeatRiskIndex(tempC, humidity);
        return new WeatherSnapshotDto(
                latitude, longitude, WeatherDataOrigin.SIMULATED, Instant.now(),
                tempC, humidity, 18.0, 28.0, 9.2, false,
                heatIndex, computeHeatRiskLevel(heatIndex, tempC),
                List.of(
                        new WeatherForecastPointDto("T+1h", 37.0, 19.0, 29.0, 16.0, 9.0, 0, 0.0),
                        new WeatherForecastPointDto("T+2h", 38.2, 21.0, 32.0, 15.0, 8.5, 0, 0.0),
                        new WeatherForecastPointDto("T+3h", 39.0, 22.0, 34.0, 14.0, 7.0, 1, 0.0)
                ),
                List.of()
        );
    }
}
