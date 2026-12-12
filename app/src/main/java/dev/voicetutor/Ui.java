package dev.voicetutor;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.animation.ValueAnimator;
import android.app.Activity;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.function.Consumer;

abstract class Ui extends Activity {
    static final int FOREST = 0xff114438, GOLD = 0xffffb341, CREAM = 0xfff9f6f0;
    boolean dark;
    int ink, muted, paper, card, line, soft, pine, terra, warm, onAccent;
    private Typeface heading, normal, bold;
    LinearLayout root, bar, content, tabs;
    ScrollView scroll;
    MiloView milo;

    int dp(int n) {
        return Math.round(getResources().getDisplayMetrics().density * n);
    }

    void palette(boolean amoled) {
        dark = amoled;
        ink = dark ? 0xfff6f4e9 : 0xff182722;
        muted = dark ? 0xffb1bfb9 : 0xff53635c;
        paper = dark ? Color.BLACK : CREAM;
        card = dark ? 0xff0d1110 : Color.WHITE;
        line = dark ? 0xff27312d : 0xffe5ded1;
        soft = dark ? 0xff102b22 : 0xffe2f0e9;
        pine = dark ? 0xff97e5bf : 0xff125442;
        terra = dark ? 0xffffa584 : 0xffb84123;
        warm = dark ? 0xff321d16 : 0xffffede4;
        onAccent = dark ? 0xff0c2018 : Color.WHITE;
        if (heading == null) {
            heading = getResources().getFont(R.font.fraunces);
            normal = getResources().getFont(R.font.jakarta);
            bold = getResources().getFont(R.font.jakarta_bold);
        }
        getWindow()
                .getDecorView()
                .setSystemUiVisibility(
                        dark
                                ? 0
                                : View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
                                        | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
    }

    void layout() {
        milo = null;
        FrameLayout safe = new FrameLayout(this);
        safe.setBackgroundColor(paper);
        safe.setFitsSystemWindows(true);
        root = column();
        safe.addView(root);
        bar = add(root, row(), 0);
        inset(bar, 17, 8);
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setFillViewport(true);
        root.addView(scroll, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
        content = column();
        int margin = Math.max(16, (getResources().getConfiguration().screenWidthDp - 610) / 2);
        content.setPadding(dp(margin), dp(6), dp(margin), dp(30));
        scroll.addView(content);
        tabs = add(root, row(), 0);
        tabs.setBackgroundColor(card);
        inset(tabs, 7, 6);
        setContentView(safe);
    }

    LinearLayout column() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        return box;
    }

    LinearLayout row() {
        LinearLayout box = new LinearLayout(this);
        box.setGravity(Gravity.CENTER_VERTICAL);
        return box;
    }

    void inset(View v, int x, int y) {
        v.setPadding(dp(x), dp(y), dp(x), dp(y));
    }

    <T extends View> T add(LinearLayout parent, T v, int gap) {
        return place(
                parent,
                v,
                parent.getOrientation() == LinearLayout.VERTICAL ? MATCH_PARENT : WRAP_CONTENT,
                WRAP_CONTENT,
                0,
                gap);
    }

    <T extends View> T flex(LinearLayout row, T v, int gap) {
        return place(row, v, 0, WRAP_CONTENT, 1, gap);
    }

    <T extends View> T place(
            LinearLayout parent, T view, int width, int height, float weight, int gap) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, height, weight);
        if (parent.getOrientation() == LinearLayout.VERTICAL) lp.topMargin = dp(gap);
        else lp.setMarginStart(dp(gap));
        parent.addView(view, lp);
        return view;
    }

    GradientDrawable shape(int fill, int radius, int outline) {
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(fill);
        bg.setCornerRadius(dp(radius));
        if (outline != 0) bg.setStroke(dp(1), outline);
        return bg;
    }

    void surface(View v, int fill, int radius, int stroke) {
        v.setBackground(shape(fill, radius, stroke));
    }

    LinearLayout panel(LinearLayout parent, int color, int gap) {
        LinearLayout view = add(parent, column(), gap);
        surface(view, color, 21, color == card ? line : 0);
        inset(view, 17, 16);
        return view;
    }

    void clickable(View v, Runnable action) {
        Drawable bg = v.getBackground();
        v.setBackground(
                new RippleDrawable(
                        ColorStateList.valueOf(0x33439879), bg, shape(Color.WHITE, 16, 0)));
        v.setOnClickListener(unused -> action.run());
        v.setFocusable(true);
    }

    TextView label(String text, int size, int color, boolean strong) {
        TextView v = new TextView(this);
        v.setText(text);
        v.setTextSize(TypedValue.COMPLEX_UNIT_SP, size);
        v.setTypeface(size >= 21 ? heading : strong ? bold : normal);
        v.setTextColor(color);
        v.setIncludeFontPadding(false);
        v.setLineSpacing(dp(3), 1);
        return v;
    }

    TextView text(LinearLayout parent, String s, int size, int color, int gap) {
        return add(parent, label(s, size, color, size != 15 && size != 14), gap);
    }

    TextView center(LinearLayout parent, String s, int size, int color, int gap) {
        TextView v = text(parent, s, size, color, gap);
        v.setGravity(Gravity.CENTER);
        return v;
    }

    Drawable icon(int id, int color, int size) {
        Drawable drawable = getDrawable(id).mutate();
        drawable.setBounds(0, 0, dp(size), dp(size));
        if (color != 0) drawable.setTint(color);
        return drawable;
    }

    ImageView art(LinearLayout parent, int res, int color, int size) {
        ImageView image = new ImageView(this);
        image.setImageDrawable(icon(res, color, size));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        return place(parent, image, dp(size), dp(size), 0, 0);
    }

    Button button(String value, int graphic, int bg, int fg, Runnable action) {
        Button v = new Button(this);
        v.setAllCaps(false);
        v.setTypeface(bold);
        v.setStateListAnimator(null);
        v.setElevation(0);
        v.setTextColor(fg);
        v.setTextSize(14);
        v.setMinWidth(0);
        v.setMinimumWidth(0);
        v.setMinHeight(dp(46));
        v.setMinimumHeight(dp(46));
        v.setText(value);
        v.setGravity(Gravity.CENTER);
        v.setCompoundDrawablePadding(dp(7));
        if (graphic != 0) v.setCompoundDrawablesRelative(icon(graphic, fg, 20), null, null, null);
        surface(v, bg, 15, bg == card ? line : 0);
        clickable(v, action);
        inset(v, 13, 9);
        return v;
    }

    Button primary(LinearLayout parent, String s, int graphic, Runnable action) {
        return add(parent, button(s, graphic, pine, onAccent, action), 12);
    }

    Button second(LinearLayout parent, String s, int graphic, Runnable action) {
        return add(parent, button(s, graphic, soft, pine, action), 10);
    }

    Button circle(LinearLayout row, int id, String description, int bg, int fg, Runnable action) {
        Button b = button("", 0, bg, fg, action);
        b.setContentDescription(description);
        b.setCompoundDrawablesRelative(icon(id, fg, 22), null, null, null);
        b.setCompoundDrawablePadding(0);
        inset(b, 12, 0);
        return place(row, b, dp(46), dp(46), 0, 6);
    }

    EditText input(String hint, String value) {
        EditText field = new EditText(this);
        field.setHint(hint);
        field.setContentDescription(hint);
        field.setSingleLine();
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        field.setTypeface(normal);
        field.setTextSize(16);
        field.setTextColor(ink);
        field.setHintTextColor(muted);
        field.setText(value);
        field.setSelection(value.length());
        field.setMinimumHeight(dp(50));
        field.setSaveEnabled(false);
        surface(field, card, 14, line);
        inset(field, 13, 11);
        return field;
    }

    CheckBox toggle(
            LinearLayout parent, String label, boolean enabled, Consumer<Boolean> onChange) {
        CheckBox check = new CheckBox(this);
        check.setText(label);
        check.setTextColor(ink);
        check.setTextSize(14);
        check.setTypeface(normal);
        check.setMinHeight(dp(46));
        check.setChecked(enabled);
        check.setButtonTintList(ColorStateList.valueOf(pine));
        check.setOnCheckedChangeListener((v, value) -> onChange.accept(value));
        return add(parent, check, 6);
    }

    void track(LinearLayout parent, int done, int total) {
        FrameLayout base = new FrameLayout(this);
        surface(base, line, 6, 0);
        place(parent, base, MATCH_PARENT, dp(8), 0, 12);
        View fill = new View(this);
        surface(fill, pine, 6, 0);
        base.addView(fill, new FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
        fill.setPivotX(0);
        fill.setScaleX(0);
        float fraction = (float) done / total;
        if (motion()) fill.animate().scaleX(fraction).setDuration(480).start();
        else fill.setScaleX(fraction);
    }

    boolean motion() {
        return ValueAnimator.areAnimatorsEnabled();
    }

    void appear(View v, int delay) {
        if (!motion()) return;
        v.setTranslationY(dp(9));
        v.setAlpha(.8f);
        v.animate().alpha(1).translationY(0).setStartDelay(delay).setDuration(260).start();
    }

    MiloView buddy(LinearLayout parent, MiloView.Mood mood, int size, boolean landscape) {
        milo = new MiloView(this, mood, landscape, dark);
        if (landscape) {
            surface(milo, card, 23, 0);
            milo.setClipToOutline(true);
        }
        return place(
                parent,
                milo,
                parent.getOrientation() == LinearLayout.VERTICAL ? MATCH_PARENT : dp(size),
                dp(size),
                0,
                0);
    }
}
