package dev.voicetutor;

import android.content.Context;
import android.content.SharedPreferences;
import dev.voicetutor.Course.Lesson;
import java.util.List;

/** Each numeral has two graded decisions and a separate self-assessment. */
final class Progress {
    static final String TERMS = "CO-ISO-2";
    private final SharedPreferences data;
    String name, recent;
    boolean dark, auto, sounds, cloud, temporary, transcribe, continuous, introHeard;
    int rate;
    static final float[] SPEEDS = {.8f, .95f, 1.1f, 1.25f};
    static final String[] RATES = {"0,8×", "0,95×", "1,1×", "1,25×"};

    Progress(Context c) {
        data = c.getSharedPreferences("iso2022", Context.MODE_PRIVATE);
        name = data.getString("name", "");
        recent = data.getString("recent", "0.1");
        dark = data.getBoolean("dark", false);
        auto = data.getBoolean("auto", true);
        sounds = data.getBoolean("sounds", true);
        transcribe = data.getBoolean("transcribe", false);
        cloud = data.getBoolean("cloud", false);
        continuous = data.getBoolean("continuous", false);
        introHeard = data.getBoolean("introHeard", false);
        rate = data.getInt("rate", 1);
    }

    boolean accepted() { return TERMS.equals(data.getString("terms", "")); }
    long acceptedAt() { return data.getLong("date", 0); }
    void accept(String alias) {
        name = alias;
        data.edit().putString("terms", TERMS).putLong("date", System.currentTimeMillis()).apply();
        save();
    }

    void save() {
        data.edit().putString("name", name).putString("recent", recent)
            .putBoolean("dark", dark).putBoolean("auto", auto).putBoolean("sounds", sounds)
            .putBoolean("continuous", continuous).putBoolean("introHeard", introHeard)
            .putBoolean("transcribe", transcribe && !temporary)
            .putBoolean("cloud", cloud && !temporary).putInt("rate", rate).apply();
    }

    int section(Lesson l) { return data.getInt("section/" + l.id(), 0); }
    void section(Lesson l, int n) {
        if (n < 0 || n > 3) throw new IllegalArgumentException();
        data.edit().putInt("section/" + l.id(), n).apply();
    }

    void erase() { data.edit().clear().apply(); }

    // Values: 0 pending, -1 needs review, 1 completed. First attempts are kept separately.
    int status(Lesson l, int part) { return data.getInt("result/" + l.id() + "/" + part, 0); }
    int first(Lesson l, int part) { return data.getInt("first/" + l.id() + "/" + part, 0); }
    int attempts(Lesson l, int part) { return data.getInt("tries/" + l.id() + "/" + part, 0); }

    void grade(Lesson l, int part, boolean correct) {
        int score = correct ? 1 : -1;
        String key = l.id() + "/" + part;
        SharedPreferences.Editor edit = data.edit().putInt("result/" + key, score)
            .putInt("tries/" + key, attempts(l, part) + 1);
        if (first(l, part) == 0 && part < 2) edit.putInt("first/" + key, score);
        edit.apply();
    }

    String note(Lesson l) { return data.getString("note/" + l.id(), ""); }

    void write(Lesson l, String answer) {
        if (!note(l).equals(answer)) {
            data.edit().putString("note/" + l.id(), answer)
                .remove("result/" + l.id() + "/2").apply();
        }
    }

    int count(Lesson l) {
        int n = 0;
        for (int p = 0; p < 3; p++) if (status(l, p) > 0) n++;
        return n;
    }

    boolean review(Lesson l) {
        for (int p = 0; p < 3; p++) if (status(l, p) < 0) return true;
        return false;
    }

    int done(List<Lesson> lessons) {
        int n = 0;
        for (Lesson l : lessons) if (count(l) == 3) n++;
        return n;
    }

    Lesson resume(Course course) {
        Lesson last = course.get(recent);
        if (last == null) return course.all.get(0);
        for (int i = 0; i < course.all.size(); i++) {
            Lesson next = course.all.get((i + last.index()) % course.all.size());
            if (count(next) < 3) return next;
        }
        return last;
    }
}
