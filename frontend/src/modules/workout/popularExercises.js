// Curated popular gym exercises pinned at the top of Exercises · List for every muscle group.
// Every name here is always shown: if the loaded library does not have it, it is injected as a
// built-in selectable exercise with isPopular: true.

const POPULAR = {
  Chest: [
    ['Flat Barbell Bench Press', 'barbell', 'Mid Chest'],
    ['Incline Dumbbell Press', 'dumbbell', 'Upper Chest'],
    ['Pec Deck Fly', 'machine', 'Mid Chest'],
    ['Cable Crossover', 'cable', 'Mid Chest'],
    ['Seated Chest Press Machine', 'machine', 'Mid Chest'],
    ['Incline Barbell Bench Press', 'barbell', 'Upper Chest'],
    ['Chest Dips', 'bodyweight', 'Lower Chest'],
    ['Push-Ups', 'bodyweight', 'Mid Chest'],
  ],
  Back: [
    ['Wide-Grip Lat Pulldown', 'cable', 'Lats'],
    ['Seated Cable Row', 'cable', 'Middle Back'],
    ['Single-Arm Seated Cable Row', 'cable', 'Middle Back'],
    ['Chest-Supported Row', 'machine', 'Middle Back'],
    ['T-Bar Row', 'barbell', 'Middle Back'],
    ['Barbell Bent-Over Row', 'barbell', 'Middle Back'],
    ['Straight-Arm Cable Pulldown', 'cable', 'Lats'],
    ['Back Extension', 'bodyweight', 'Lower Back'],
  ],
  Shoulders: [
    ['Seated Dumbbell Overhead Press', 'dumbbell', 'Front Delts'],
    ['Machine Shoulder Press', 'machine', 'Front Delts'],
    ['Dumbbell Lateral Raise', 'dumbbell', 'Side Delts'],
    ['Cable Lateral Raise', 'cable', 'Side Delts'],
    ['Reverse Pec Deck', 'machine', 'Rear Delts'],
    ['Rope Face Pull', 'cable', 'Rear Delts'],
    ['Barbell Overhead Press', 'barbell', 'Front Delts'],
    ['Dumbbell Front Raise', 'dumbbell', 'Front Delts'],
  ],
  Biceps: [
    ['Dumbbell Bicep Curl', 'dumbbell', 'Biceps'],
    ['Dumbbell Hammer Curl', 'dumbbell', 'Brachialis'],
    ['EZ-Bar Curl', 'barbell', 'Biceps'],
    ['Preacher Curl', 'machine', 'Biceps'],
    ['Incline Dumbbell Curl', 'dumbbell', 'Biceps'],
    ['Cable Bicep Curl', 'cable', 'Biceps'],
    ['Concentration Curl', 'dumbbell', 'Biceps'],
  ],
  Triceps: [
    ['Tricep Rope Pushdown', 'cable', 'Triceps'],
    ['Straight-Bar Tricep Pushdown', 'cable', 'Triceps'],
    ['Overhead Cable Tricep Extension', 'cable', 'Triceps'],
    ['EZ-Bar Skull Crushers', 'barbell', 'Triceps'],
    ['Seated Tricep Dip Machine', 'machine', 'Triceps'],
    ['Close-Grip Bench Press', 'barbell', 'Triceps'],
    ['Single-Arm Cable Pushdown', 'cable', 'Triceps'],
  ],
  Legs: [
    ['Leg Press', 'machine', 'Quadriceps'],
    ['Barbell Back Squat', 'barbell', 'Quadriceps'],
    ['Leg Extension', 'machine', 'Quadriceps'],
    ['Seated Leg Curl', 'machine', 'Hamstrings'],
    ['Lying Leg Curl', 'machine', 'Hamstrings'],
    ['Romanian Deadlift', 'barbell', 'Hamstrings'],
    ['Hack Squat', 'machine', 'Quadriceps'],
    ['Walking Lunges', 'dumbbell', 'Quadriceps'],
    ['Bulgarian Split Squat', 'dumbbell', 'Quadriceps'],
  ],
  Glutes: [
    ['Barbell Hip Thrust', 'barbell', 'Glutes'],
    ['Cable Glute Kickback', 'cable', 'Glutes'],
    ['Glute Bridge', 'bodyweight', 'Glutes'],
  ],
  Calves: [
    ['Standing Calf Raise', 'machine', 'Calves'],
    ['Seated Calf Raise', 'machine', 'Calves'],
    ['Leg Press Calf Raise', 'machine', 'Calves'],
  ],
  Traps: [
    ['Dumbbell Shrugs', 'dumbbell', 'Traps'],
    ['Barbell Shrugs', 'barbell', 'Traps'],
    ['Smith Machine Shrugs', 'machine', 'Traps'],
  ],
  Forearms: [
    ['Dumbbell Wrist Curl', 'dumbbell', 'Forearms'],
    ['Reverse Barbell Curl', 'barbell', 'Forearms'],
    ['Hammer Curl', 'dumbbell', 'Forearms'],
    ["Farmer's Walk", 'dumbbell', 'Forearms'],
  ],
  Core: [
    ['Cable Crunch', 'cable', 'Abs'],
    ['Hanging Leg Raise', 'bodyweight', 'Abs'],
    ['Ab Crunch Machine', 'machine', 'Abs'],
    ['Decline Sit-Up', 'bodyweight', 'Abs'],
    ['Plank', 'bodyweight', 'Abs'],
    ['Russian Twist', 'bodyweight', 'Obliques'],
  ],
};

// Library-style muscle groups and body-part buckets per popular group/tab.
const GROUP_META = {
  Chest: { muscleGroup: 'Chest', muscle: 'Chest', trackingType: 'WEIGHT_REPS' },
  Back: { muscleGroup: 'Lats', muscle: 'Back', trackingType: 'WEIGHT_REPS' },
  Shoulders: { muscleGroup: 'Shoulders', muscle: 'Shoulders', trackingType: 'WEIGHT_REPS' },
  Biceps: { muscleGroup: 'Biceps', muscle: 'Biceps', trackingType: 'WEIGHT_REPS' },
  Triceps: { muscleGroup: 'Triceps', muscle: 'Triceps', trackingType: 'WEIGHT_REPS' },
  Legs: { muscleGroup: 'Quadriceps', muscle: 'Legs', trackingType: 'WEIGHT_REPS' },
  Glutes: { muscleGroup: 'Glutes', muscle: 'Legs', trackingType: 'WEIGHT_REPS' },
  Calves: { muscleGroup: 'Calves', muscle: 'Legs', trackingType: 'WEIGHT_REPS' },
  Traps: { muscleGroup: 'Traps', muscle: 'Back', trackingType: 'WEIGHT_REPS' },
  Forearms: { muscleGroup: 'Forearms', muscle: 'Biceps', trackingType: 'WEIGHT_REPS' },
  Core: { muscleGroup: 'Abdominals', muscle: 'Core', trackingType: 'BODYWEIGHT_REPS' },
};

const SETUP_TIPS = {
  Chest: 'Seat height aisi rakho ki handles chest ke middle par aayein; shoulder blades peeche locked.',
  Back: 'Chest up, shoulders neeche; grip wide rakho aur elbow ko body ke paas kheencho.',
  Shoulders: 'Ribs andar, kamar neutral; seat ko aisi set karo ki handles shoulder level par hon.',
  Biceps: 'Elbow body ke paas fix, seat height aisi ki armpit pad par ho; momentum nahi.',
  Triceps: 'Elbow fix rakho, seat itni neeche ki handles chest tak aayein; full extension squeeze.',
  Legs: 'Feet shoulder-width, knees toes ki direction me; seat/bad pad position comfortable rakho.',
  Glutes: 'Upper back bench par, chin tucked; feet flat aur drive heels se.',
  Calves: 'Poora sole pad par, heels full stretch tak neeche aur top par squeeze.',
  Traps: 'Stand tall, arms straight; shoulders ko kaan tak shrug karo, neck mat dabao.',
  Forearms: 'Forearm pad/bed par fixed; wrist ko slow full range me move karo.',
  Core: 'Lower back neutral, belly button andar; slow control, momentum nahi.',
};

function buildItem(group, raw) {
  const [name, equipment, subMuscle] = raw;
  const meta = GROUP_META[group];
  const muscleGroup = group === 'Back' && subMuscle === 'Lower Back' ? 'Lower Back'
    : group === 'Back' && subMuscle === 'Lats' ? 'Lats'
    : group === 'Legs' && subMuscle === 'Hamstrings' ? 'Hamstrings'
    : meta.muscleGroup;
  return {
    id: `popular-${name.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`,
    name,
    muscleTab: group,
    muscle: meta.muscle,
    muscleGroup,
    subMuscle,
    equipment,
    trackingType: group === 'Core' && /plank|twist/i.test(name) ? 'BODYWEIGHT_REPS' : meta.trackingType,
    setupTip: SETUP_TIPS[group] || SETUP_TIPS.Chest,
    primaryMuscles: [subMuscle],
    secondaryMuscles: [],
    instructions: [],
    imageUrls: [],
    isPopular: true,
  };
}

export const POPULAR_BY_GROUP = Object.fromEntries(
  Object.entries(POPULAR).map(([group, rows]) => [group, rows.map((row) => buildItem(group, row))]),
);

export const POPULAR_GROUPS = Object.keys(POPULAR_BY_GROUP);

const normalize = (value) => String(value || '').toLowerCase().replace(/[^a-z0-9]+/g, ' ').trim();

/** True when two exercise names refer to the same movement (flexible keyword match). */
export function namesMatch(popularName, libraryName) {
  const a = normalize(String(libraryName || '').split(' - ')[0]);
  const b = normalize(popularName);
  if (!a || !b) return false;
  if (a === b) return true;
  if (a.includes(b) || b.includes(a)) return true;
  const wordsA = a.split(' ').filter((w) => w.length > 2);
  const wordsB = b.split(' ').filter((w) => w.length > 2);
  if (!wordsA.length || !wordsB.length) return false;
  const shared = wordsB.filter((w) => wordsA.includes(w) || wordsA.some((x) => x.includes(w) || w.includes(x)));
  return shared.length / wordsB.length >= 0.6;
}

/** Merges popular exercises with library matches; missing names are injected as built-ins. */
export function resolvePopularForGroup(group, library = []) {
  const rows = POPULAR_BY_GROUP[group] || [];
  const used = new Set();
  return rows.map((pop) => {
    const match = (Array.isArray(library) ? library : []).find((ex) => {
      if (!ex || used.has(ex)) return false;
      if (namesMatch(pop.name, ex.name)) return true;
      // Keyword fallback within the same general body part (e.g. "Lat Pulldown" vs "Cable Bar Lateral Pulldown").
      const libTokens = normalize(String(ex.name || '').split(' - ')[0]).split(' ').filter((w) => w.length > 3);
      const popTokens = normalize(pop.name).split(' ').filter((w) => w.length > 3);
      const overlap = popTokens.filter((w) => libTokens.some((x) => x.includes(w) || w.includes(x)));
      return popTokens.length > 0 && overlap.length / popTokens.length >= 0.75;
    });
    if (!match) return pop;
    used.add(match);
    return {
      ...match,
      id: match.id || pop.id,
      name: match.name || pop.name,
      displayName: pop.name,
      muscle: pop.muscle,
      subMuscle: pop.subMuscle || match.subMuscles || '',
      setUupTip: pop.setupTip,
      setupTip: pop.setupTip,
      equipment: match.equipment || pop.equipment,
      trackingType: match.trackingType || pop.trackingType,
      primaryMuscles: (match.primaryMuscles && match.primaryMuscles.length) ? match.primaryMuscles : pop.primaryMuscles,
      secondaryMuscles: match.secondaryMuscles || [],
      imageUrls: match.imageUrls || [],
      isPopular: true,
      matchKey: pop.name,
    };
  });
}

/** Popular list for a muscle tab (and optional sub-muscle tab). */
export function popularForTab(muscleTab, subMuscle, library = []) {
  if (muscleTab === 'All') {
    const seen = new Set();
    const all = [];
    POPULAR_GROUPS.forEach((group) => {
      resolvePopularForGroup(group, library).forEach((item) => {
        const key = item.matchKey || item.name;
        if (seen.has(String(key).toLowerCase())) return;
        seen.add(String(key).toLowerCase());
        all.push(item);
      });
    });
    return all;
  }
  const base = resolvePopularForGroup(muscleTab, library);
  if (!subMuscle) return base;
  const sub = normalize(subMuscle);
  const matched = base.filter((item) => {
    const fields = [item.subMuscle, item.muscleGroup, ...(item.primaryMuscles || []), ...(item.secondaryMuscles || [])].map(normalize);
    return fields.some((f) => f === sub || f.includes(sub) || sub.includes(f));
  });
  return matched.length ? matched : base;
}
