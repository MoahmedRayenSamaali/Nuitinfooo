package com.nuitinfo.explorer.controller;

import com.nuitinfo.explorer.dto.TelemetryDtos.WeatherSnapshotDto;
import com.nuitinfo.explorer.service.WeatherService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/weather")
public class WeatherController {

    private final WeatherService weatherService;

    public WeatherController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    @GetMapping("/current")
    public WeatherSnapshotDto getCurrentWeather() {
        return weatherService.getCurrentWeather();
    }
}
