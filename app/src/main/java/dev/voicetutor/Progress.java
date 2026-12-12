package dev.voicetutor;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class Progress {
    static final String TERMS = "CO-0.2";
    private final SharedPreferences data;
    private final Set<String> solved, review;
    String name, recent;
    boolean dark, auto, sounds, cloud, explore, temporary;
    VoiceRate rate;

    enum VoiceRate {
        AUTO("Auto"),
        SLOW("0,8×"),
        NORMAL("1×"),
        FAST("1,2×");

        final String label;

        VoiceRate(String label) {
            this.label = label;
        }

        float forLevel(Course.Level level) {
            return switch (this) {
                case AUTO -> level.automaticRate();
                case SLOW -> .8f;
                case NORMAL -> 1f;
                case FAST -> 1.2f;
            };
        }

        // Earlier betas saved 1 even when the user had never touched the speed control.
        static VoiceRate legacy(float rate) {
            if (rate == .8f) return SLOW;
            if (rate == 1.2f) return FAST;
            return AUTO;
        }
    }

    Progress(Context context) {
        data = context.getSharedPreferences("milo", Context.MODE_PRIVATE);
        solved = new HashSet<>(data.getStringSet("solved", new HashSet<>()));
        review = new HashSet<>(data.getStringSet("review", new HashSet<>()));
        name = data.getString("name", "");
        recent = data.getString("recent", "en");
        dark = data.getBoolean("dark", false);
        auto = data.getBoolean("auto", true);
        sounds = data.getBoolean("sounds", true);
        explore = data.getBoolean("explore", false);
        cloud = data.getBoolean("cloud", false);
        rate = VoiceRate.legacy(data.getFloat("rate", 1f));
        String saved = data.getString("voiceRate", "");
        for (VoiceRate candidate : VoiceRate.values()) {
            if (candidate.name().equals(saved)) rate = candidate;
        }
    }

    private LocalDate today() {
        return LocalDate.now(ZoneId.of("America/Bogota"));
    }

    private long gap() {
        try {
            return ChronoUnit.DAYS.between(LocalDate.parse(data.getString("day", "")), today());
        } catch (java.time.DateTimeException ignore) {
            return Long.MAX_VALUE;
        }
    }

    int streak() {
        return gap() <= 1 ? data.getInt("streak", 0) : 0;
    }

    int daily() {
        return gap() == 0 ? data.getInt("daily", 0) : 0;
    }

    int xp() {
        return solved.size() * 10;
    }

    boolean accepted() {
        return !name.isEmpty() && TERMS.equals(data.getString("terms", ""));
    }

    long acceptedAt() {
        return data.getLong("date", 0);
    }

    void accept(String alias) {
        name = alias;
        data.edit().putString("terms", TERMS).putLong("date", System.currentTimeMillis()).apply();
        save();
    }

    void save() {
        data.edit()
                .putString("recent", recent)
                .putString("name", name)
                .putBoolean("dark", dark)
                .putBoolean("auto", auto)
                .putBoolean("sounds", sounds)
                .putBoolean("cloud", cloud && !temporary)
                .putBoolean("explore", explore)
                .putString("voiceRate", rate.name())
                .putStringSet("solved", new HashSet<>(solved))
                .putStringSet("review", new HashSet<>(review))
                .apply();
    }

    boolean solved(Course c, int task) {
        return solved.contains(c.id + "/" + task);
    }

    boolean missed(Course c, int task) {
        return review.contains(c.id + "/" + task);
    }

    void miss(Course c, int task) {
        review.add(c.id + "/" + task);
        save();
    }

    boolean correct(Course c, int task, boolean practice, boolean independent) {
        if (independent) review.remove(c.id + "/" + task);
        boolean earned = !practice && solved.add(c.id + "/" + task);
        if (earned) {
            int days = gap() == 0 ? streak() : streak() + 1;
            data.edit()
                    .putInt("daily", daily() + 10)
                    .putInt("streak", days)
                    .putString("day", today().toString())
                    .apply();
        }
        save();
        return earned;
    }

    int done(Course c) {
        int count = 0;
        for (int n = 0; n < c.size(); n++) if (solved(c, n)) count++;
        return count;
    }

    int step(Course c, int unit) {
        for (int i = 0; i < 3; i++) if (!solved(c, unit * 3 + i)) return i;
        return 3;
    }

    int start(Course c) {
        return data.getInt("start." + c.id, 0);
    }

    void choose(Course c, int level) {
        recent = c.id;
        data.edit().putInt("start." + c.id, level).apply();
        save();
    }

    int next(Course c) {
        for (int i = 0; i < c.units.size(); i++) {
            int u = (start(c) * 2 + i) % c.units.size();
            if (step(c, u) < 3) return u;
        }
        return start(c) * 2;
    }

    boolean unlocked(Course c, int u) {
        return explore
                || u == 0
                || u == next(c)
                || u == 2 * start(c)
                || step(c, u) > 0
                || step(c, u - 1) == 3;
    }

    boolean imported() {
        return data.getBoolean("imported", false);
    }

    void erase() {
        data.edit().clear().putBoolean("imported", true).apply();
    }

    // Two challenges per unit in beta 0.1. New application tasks are never auto-credited.
    void importBeta(JSONObject old, List<Course> courses) {
        if (imported()) return;
        SharedPreferences.Editor edit = data.edit();
        if (old != null) {
            name = old.optString("name", "").trim();
            dark = old.optBoolean("amoled");
            auto = old.optBoolean("auto", true);
            sounds = old.optBoolean("sfx", true);
            explore = old.optBoolean("freeExplore");
            rate = VoiceRate.legacy((float) old.optDouble("rate", 1));
            JSONObject solvedMap = old.optJSONObject("solved");
            JSONObject levels = old.optJSONObject("start");
            for (Course c : courses) {
                if (c.id.equals(old.optString("recent"))) recent = c.id;
                int level = levels == null ? 0 : levels.optInt(c.id);
                if (level >= 0 && level < c.levels.size()) edit.putInt("start." + c.id, level);
                JSONArray items = solvedMap == null ? null : solvedMap.optJSONArray(c.id);
                if (items == null) continue;
                for (int i = 0; i < items.length(); i++) {
                    int n = items.optInt(i, -1);
                    if (n >= 0 && n < c.units.size() * 2)
                        solved.add(c.id + "/" + (n / 2 * 3 + n % 2));
                }
            }
            edit.putString("day", old.optString("lastDay"))
                    .putInt("streak", old.optInt("streak"))
                    .putInt("daily", old.optInt("dailyXP"));
            save();
        }
        edit.putBoolean("imported", true).apply();
    }
}
