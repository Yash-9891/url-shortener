package com.urlshortener.analyticsservice.controller;

import com.urlshortener.analyticsservice.service.AnalyticsService;
import com.urlshortener.analyticsservice.service.AnalyticsService.UrlStats;
import com.urlshortener.analyticsservice.service.AnalyticsService.TimeSeriesPoint;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * REST controller for analytics endpoints.
 */
@RestController
@RequestMapping("/api/v1/analytics")
@Tag(name = "Analytics API", description = "URL analytics and statistics")
@CrossOrigin(origins = "*")
public class AnalyticsController {
    
    private final AnalyticsService analyticsService;
    
    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }
    
    @GetMapping("/{shortCode}/stats")
    @Operation(summary = "Get URL statistics")
    public ResponseEntity<UrlStats> getStats(
            @PathVariable String shortCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        UrlStats stats = analyticsService.getUrlStats(shortCode, startDate, endDate);
        return ResponseEntity.ok(stats);
    }
    
    @GetMapping("/{shortCode}/timeseries")
    @Operation(summary = "Get click time series")
    public ResponseEntity<List<TimeSeriesPoint>> getTimeSeries(
            @PathVariable String shortCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "hour") String granularity) {
        
        List<TimeSeriesPoint> series = analyticsService.getClickTimeSeries(
            shortCode, startDate, endDate, granularity);
        return ResponseEntity.ok(series);
    }
    
    @GetMapping("/{shortCode}/countries")
    @Operation(summary = "Get clicks by country")
    public ResponseEntity<Map<String, Long>> getClicksByCountry(
            @PathVariable String shortCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        Map<String, Long> breakdown = analyticsService.getClicksByCountry(shortCode, startDate, endDate);
        return ResponseEntity.ok(breakdown);
    }
    
    @GetMapping("/{shortCode}/devices")
    @Operation(summary = "Get clicks by device type")
    public ResponseEntity<Map<String, Long>> getClicksByDevice(
            @PathVariable String shortCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        Map<String, Long> breakdown = analyticsService.getClicksByDevice(shortCode, startDate, endDate);
        return ResponseEntity.ok(breakdown);
    }
    
    @GetMapping("/{shortCode}/browsers")
    @Operation(summary = "Get clicks by browser")
    public ResponseEntity<Map<String, Long>> getClicksByBrowser(
            @PathVariable String shortCode,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        
        Map<String, Long> breakdown = analyticsService.getClicksByBrowser(shortCode, startDate, endDate);
        return ResponseEntity.ok(breakdown);
    }
}
