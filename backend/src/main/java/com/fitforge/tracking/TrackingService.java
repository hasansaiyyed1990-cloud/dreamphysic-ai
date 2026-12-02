package com.fitforge.tracking;

import com.fitforge.auth.AppUserRepository;
import com.fitforge.nutrition.FoodDiaryEntry;
import com.fitforge.nutrition.NutritionTargets;
import com.fitforge.nutrition.NutritionTargetsRepository;
import com.fitforge.nutrition.FoodDiaryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Unified daily tracking: water, protein and creatine in one place.
 *
 * Protein eaten through the Diet module is summed from food_diary_entries on every read instead of
 * being copied into a tracking row, so a logged meal is never counted twice and edits/deletes in the
 * Diet module flow through automatically. Only protein that is not in the diet (for example a shake
 * taken without logging it) is stored as a separate manual figure.
 */
@Service
public class TrackingService {
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final int DEFAULT_WATER_TARGET_ML = 2500;
    private static final double DEFAULT_PROTEIN_TARGET_G = 120;
    private static final double DEFAULT_CREATINE_TARGET_G = 3;
    private static final int MAX_WATER_ML = 20000;
    private static final int MAX_HISTORY_DAYS = 400;

    private final AppUserRepository users;
    private final FoodDiaryRepository diary;
    private final DailyTrackingDayRepository days;
    private final CreatineLogRepository creatine;
    private final TrackingTargetsRepository customTargets;
    private final NutritionTargetsRepository nutritionTargets;

    public TrackingService(AppUserRepository users, FoodDiaryRepository diary, DailyTrackingDayRepository days,
                           CreatineLogRepository creatine, TrackingTargetsRepository customTargets,
                           NutritionTargetsRepository nutritionTargets) {
        this.users = users;
        this.diary = diary;
        this.days = days;
        this.creatine = creatine;
        this.customTargets = customTargets;
        this.nutritionTargets = nutritionTargets;
    }

    private Long uid(String email) {
        return users.findByEmail(email).orElseThrow(() -> new IllegalArgumentException("Authenticated user not found")).getId();
    }

    public TrackingDtos.Targets targets(String email) {
        Long id = uid(email);
        return customTargets.findByUserId(id).map(this::targetsDto).orElseGet(() -> defaultTargets(id));
    }

    /** Custom targets win; until the user saves any, the nutrition targets (or safe defaults) apply. */
    private TrackingDtos.Targets defaultTargets(Long userId) {
        NutritionTargets saved = nutritionTargets.findByUserId(userId).orElse(null);
        int water = saved == null || saved.getWaterMl() <= 0 ? DEFAULT_WATER_TARGET_ML : (int) Math.round(saved.getWaterMl());
        double protein = saved == null || saved.getProteinG() <= 0 ? DEFAULT_PROTEIN_TARGET_G : saved.getProteinG();
        return new TrackingDtos.Targets(water, protein, DEFAULT_CREATINE_TARGET_G, null);
    }

    @Transactional
    public TrackingDtos.Targets saveTargets(String email, TrackingDtos.TargetsInput input) {
        Long id = uid(email);
        TrackingTargets row = customTargets.findByUserId(id).orElseGet(() -> new TrackingTargets(id));
        row.apply(input.waterTargetMl(), input.proteinTargetG(), input.creatineTargetG());
        TrackingTargets saved = customTargets.save(row);
        // Days already written keep their snapshot; only today follows the new goal.
        LocalDate today = LocalDate.now(IST);
        days.findByUserIdAndTrackingDate(id, today).ifPresent(day -> {
            day.snapshotTargets(saved.snapshot());
            days.save(day);
        });
        return targetsDto(saved);
    }

    public TrackingDtos.DaySummary day(String email, LocalDate date) {
        Long id = uid(email);
        return summarize(id, date,
                days.findByUserIdAndTrackingDate(id, date).orElse(null),
                diary.findByUserIdAndEntryDateOrderByLoggedAtAsc(id, date),
                creatine.findByUserIdAndLogDate(id, date).orElse(null),
                effectiveSnapshot(id));
    }

    public TrackingDtos.History history(String email, LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from and to are required");
        if (from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        if (from.plusDays(MAX_HISTORY_DAYS).isBefore(to)) throw new IllegalArgumentException("History range is limited to " + MAX_HISTORY_DAYS + " days");
        Long id = uid(email);

        Map<LocalDate, DailyTrackingDay> dayRows = new LinkedHashMap<>();
        for (DailyTrackingDay row : days.findByUserIdAndTrackingDateBetweenOrderByTrackingDateAsc(id, from, to)) {
            dayRows.put(row.getTrackingDate(), row);
        }
        Map<LocalDate, List<FoodDiaryEntry>> entriesByDate = new HashMap<>();
        for (FoodDiaryEntry entry : diary.findByUserIdAndEntryDateBetweenOrderByEntryDateAscLoggedAtAsc(id, from, to)) {
            entriesByDate.computeIfAbsent(entry.getEntryDate(), k -> new ArrayList<>()).add(entry);
        }
        Map<LocalDate, CreatineLog> creatineByDate = new HashMap<>();
        for (CreatineLog log : creatine.findByUserIdAndLogDateBetweenOrderByLogDateAsc(id, from, to)) {
            creatineByDate.put(log.getLogDate(), log);
        }

        TrackingDtos.TargetsSnapshot current = effectiveSnapshot(id);
        List<TrackingDtos.DaySummary> result = new ArrayList<>();
        for (LocalDate date = from; !date.isAfter(to); date = date.plusDays(1)) {
            result.add(summarize(id, date, dayRows.get(date),
                    entriesByDate.getOrDefault(date, List.of()), creatineByDate.get(date), current));
        }
        return new TrackingDtos.History(result);
    }

    @Transactional
    public TrackingDtos.DaySummary setWater(String email, LocalDate date, int waterMl) {
        Long id = uid(email);
        DailyTrackingDay row = dayRow(id, date);
        row.setWaterMl(Math.max(0, Math.min(MAX_WATER_ML, waterMl)));
        return saveSummary(id, date, days.save(row));
    }

    @Transactional
    public TrackingDtos.DaySummary addWater(String email, LocalDate date, int deltaMl) {
        Long id = uid(email);
        DailyTrackingDay row = dayRow(id, date);
        row.setWaterMl(Math.max(0, Math.min(MAX_WATER_ML, row.getWaterMl() + deltaMl)));
        return saveSummary(id, date, days.save(row));
    }

    @Transactional
    public TrackingDtos.DaySummary setManualProtein(String email, LocalDate date, double proteinG) {
        Long id = uid(email);
        DailyTrackingDay row = dayRow(id, date);
        row.setManualProteinG(Math.max(0, proteinG));
        return saveSummary(id, date, days.save(row));
    }

    @Transactional
    public TrackingDtos.DaySummary setCreatine(String email, LocalDate date, TrackingDtos.CreatineInput input) {
        Long id = uid(email);
        double defaultDose = effectiveSnapshot(id).creatineTargetG();
        double dose = input.doseG() == null ? (input.taken() ? defaultDose : 0) : input.doseG();
        if (!input.taken()) dose = 0;
        final double finalDose = dose;
        CreatineLog log = creatine.findByUserIdAndLogDate(id, date).orElseGet(() -> new CreatineLog(id, date, input.taken(), finalDose));
        log.apply(input.taken(), finalDose);
        creatine.save(log);
        return day(email, date);
    }

    public List<TrackingDtos.CreatineDay> creatineHistory(String email, LocalDate from, LocalDate to) {
        if (from == null || to == null) throw new IllegalArgumentException("from and to are required");
        if (from.isAfter(to)) throw new IllegalArgumentException("from must be on or before to");
        if (from.plusDays(MAX_HISTORY_DAYS).isBefore(to)) throw new IllegalArgumentException("History range is limited to " + MAX_HISTORY_DAYS + " days");
        return creatine.findByUserIdAndLogDateBetweenOrderByLogDateAsc(uid(email), from, to).stream()
                .map(log -> new TrackingDtos.CreatineDay(log.getLogDate(), log.isTaken(), log.getDoseG()))
                .toList();
    }

    private DailyTrackingDay dayRow(Long userId, LocalDate date) {
        return days.findByUserIdAndTrackingDate(userId, date)
                .orElseGet(() -> new DailyTrackingDay(userId, date, effectiveSnapshot(userId)));
    }

    private TrackingDtos.DaySummary saveSummary(Long userId, LocalDate date, DailyTrackingDay row) {
        return summarize(userId, date, row,
                diary.findByUserIdAndEntryDateOrderByLoggedAtAsc(userId, date),
                creatine.findByUserIdAndLogDate(userId, date).orElse(null),
                effectiveSnapshot(userId));
    }

    private TrackingDtos.TargetsSnapshot effectiveSnapshot(Long userId) {
        return customTargets.findByUserId(userId).map(TrackingTargets::snapshot).orElseGet(() -> {
            TrackingDtos.Targets fallback = defaultTargets(userId);
            return new TrackingDtos.TargetsSnapshot(fallback.waterTargetMl(), fallback.proteinTargetG(), fallback.creatineTargetG());
        });
    }

    private TrackingDtos.DaySummary summarize(Long userId, LocalDate date, DailyTrackingDay row,
                                              List<FoodDiaryEntry> entries, CreatineLog log,
                                              TrackingDtos.TargetsSnapshot current) {
        TrackingDtos.TargetsSnapshot snapshot = row == null ? current : row.snapshot();
        double dietProtein = 0;
        for (FoodDiaryEntry entry : entries) dietProtein += entry.getProteinG();
        double manualProtein = row == null ? 0 : row.getManualProteinG();
        int waterMl = row == null ? 0 : row.getWaterMl();
        int percent = snapshot.waterTargetMl() <= 0 ? 0 : (int) Math.round(waterMl * 100.0 / snapshot.waterTargetMl());
        return new TrackingDtos.DaySummary(date, waterMl, snapshot.waterTargetMl(), percent,
                round(dietProtein + manualProtein), round(dietProtein), round(manualProtein), snapshot.proteinTargetG(),
                log != null && log.isTaken(), log == null ? 0 : log.getDoseG(), snapshot.creatineTargetG(), snapshot);
    }

    private static double round(double value) { return Math.round(value * 10.0) / 10.0; }

    private TrackingDtos.Targets targetsDto(TrackingTargets row) {
        return new TrackingDtos.Targets(row.getWaterTargetMl(), row.getProteinTargetG(), row.getCreatineTargetG(), row.getUpdatedAt());
    }
}
