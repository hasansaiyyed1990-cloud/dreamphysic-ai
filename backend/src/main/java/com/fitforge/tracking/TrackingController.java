package com.fitforge.tracking;

import com.fitforge.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/tracking")
public class TrackingController {
    private final TrackingService service;

    public TrackingController(TrackingService service) { this.service = service; }

    @GetMapping("/days/{date}")
    public ApiResponse<TrackingDtos.DaySummary> day(Authentication a, @PathVariable LocalDate date) {
        return ApiResponse.ok(service.day(a.getName(), date));
    }

    @GetMapping("/days")
    public ApiResponse<TrackingDtos.History> history(Authentication a,
                                                     @RequestParam(required = false) LocalDate from,
                                                     @RequestParam(required = false) LocalDate to) {
        LocalDate end = to == null ? LocalDate.now(java.time.ZoneId.of("Asia/Kolkata")) : to;
        LocalDate start = from == null ? end.minusDays(29) : from;
        return ApiResponse.ok(service.history(a.getName(), start, end));
    }

    @PutMapping("/days/{date}/water")
    public ApiResponse<TrackingDtos.DaySummary> setWater(Authentication a, @PathVariable LocalDate date,
                                                         @Valid @RequestBody TrackingDtos.WaterSetInput input) {
        return ApiResponse.ok("Water updated", service.setWater(a.getName(), date, input.waterMl()));
    }

    @PostMapping("/days/{date}/water")
    public ApiResponse<TrackingDtos.DaySummary> addWater(Authentication a, @PathVariable LocalDate date,
                                                         @Valid @RequestBody TrackingDtos.WaterDeltaInput input) {
        return ApiResponse.ok("Water updated", service.addWater(a.getName(), date, input.deltaMl()));
    }

    @PutMapping("/days/{date}/protein")
    public ApiResponse<TrackingDtos.DaySummary> manualProtein(Authentication a, @PathVariable LocalDate date,
                                                              @Valid @RequestBody TrackingDtos.ManualProteinInput input) {
        return ApiResponse.ok("Protein updated", service.setManualProtein(a.getName(), date, input.proteinG()));
    }

    @PutMapping("/days/{date}/creatine")
    public ApiResponse<TrackingDtos.DaySummary> creatine(Authentication a, @PathVariable LocalDate date,
                                                         @Valid @RequestBody TrackingDtos.CreatineInput input) {
        return ApiResponse.ok("Creatine updated", service.setCreatine(a.getName(), date, input));
    }

    @GetMapping("/creatine")
    public ApiResponse<List<TrackingDtos.CreatineDay>> creatineHistory(Authentication a,
                                                                      @RequestParam LocalDate from,
                                                                      @RequestParam LocalDate to) {
        return ApiResponse.ok(service.creatineHistory(a.getName(), from, to));
    }

    @GetMapping("/targets")
    public ApiResponse<TrackingDtos.Targets> targets(Authentication a) {
        return ApiResponse.ok(service.targets(a.getName()));
    }

    @PutMapping("/targets")
    public ApiResponse<TrackingDtos.Targets> saveTargets(Authentication a, @Valid @RequestBody TrackingDtos.TargetsInput input) {
        return ApiResponse.ok("Tracking targets saved", service.saveTargets(a.getName(), input));
    }
}
