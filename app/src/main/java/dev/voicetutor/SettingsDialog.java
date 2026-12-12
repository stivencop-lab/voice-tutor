package dev.voicetutor;

import android.app.AlertDialog;
import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

final class SettingsDialog {
    private final MainActivity activity;
    private final LinearLayout form;
    private final AlertDialog.Builder builder;
    private final Context context;

    SettingsDialog(MainActivity activity) {
        this.activity = activity;
        builder =
                new AlertDialog.Builder(
                        activity,
                        activity.dark
                                ? android.R.style.Theme_Material_Dialog_Alert
                                : android.R.style.Theme_Material_Light_Dialog_Alert);
        context = builder.getContext();
        form = new LinearLayout(context);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * activity.getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad, pad, 0);
    }

    private void label(String text) {
        TextView label = new TextView(context);
        label.setText(text);
        form.addView(label);
    }

    private EditText field(String title, String value, boolean secret) {
        label(title);
        EditText edit = new EditText(context);
        edit.setSingleLine();
        edit.setInputType(
                InputType.TYPE_CLASS_TEXT
                        | (secret
                                ? InputType.TYPE_TEXT_VARIATION_PASSWORD
                                : InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        edit.setSaveEnabled(false);
        edit.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        edit.setText(value);
        edit.setContentDescription(title);
        form.addView(edit);
        return edit;
    }

    void show(Settings saved) {
        Settings s =
                saved != null
                        ? saved
                        : new Settings("https://api.openai.com/v1", "", "", "", "", Settings.MILO);
        label("Voz del tutor");
        RadioGroup voices = new RadioGroup(context);
        for (String provider : new String[] {Settings.MILO, Settings.DEEPGRAM, Settings.GEMINI}) {
            RadioButton radio = new RadioButton(context);
            radio.setId(View.generateViewId());
            radio.setText(
                    provider.equals(Settings.MILO)
                            ? "Milo · Luciano de Deepgram"
                            : provider.equals(Settings.GEMINI)
                                    ? "Gemini · Aoede"
                                    : "Deepgram · Celeste");
            radio.setTag(provider);
            voices.addView(radio);
            if (provider.equals(s.voice)) voices.check(radio.getId());
        }
        form.addView(voices);
        label(
                "Para escuchar a Milo basta con tu clave de Deepgram. Las consultas al tutor local"
                    + " usan el catálogo.");
        EditText deepgram = field("Clave de Deepgram · micrófono y voz", s.deepgramKey, true);
        CheckBox temporary = new CheckBox(context);
        temporary.setText(R.string.session_only);
        temporary.setChecked(!activity.storedKeys);
        form.addView(temporary);
        if (activity.storedKeys)
            label(
                    "Al usar una clave temporal se conservarán las anteriores desactivadas para el"
                        + " próximo inicio.");
        label("Opcional · conversación con IA");
        EditText gemini = field("Clave de Gemini · solo para su voz", s.geminiKey, true);
        EditText base = field("URL base de la IA compatible con OpenAI", s.base, false);
        EditText model = field("ID del modelo de chat", s.model, false);
        EditText key = field("Clave de la IA", s.chatKey, true);
        label(
                "Deepgram recibe tu audio. La IA recibe la conversación y el servicio de voz recibe"
                    + " la respuesta. Usa solo una URL de confianza. Si decides guardar las claves,"
                    + " se cifran en el teléfono. Cada servicio puede aplicar cuotas y cargos.");
        ScrollView scroll = new ScrollView(context);
        scroll.addView(form);
        AlertDialog dialog =
                builder.setTitle("Conexiones")
                        .setView(scroll)
                        .setNegativeButton("Cancelar", null)
                        .setNeutralButton(
                                "Borrar claves", (d, which) -> activity.configure(null, false))
                        .setPositiveButton("Guardar", null)
                        .create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(
                        v -> {
                            String voice =
                                    (String)
                                            voices.findViewById(voices.getCheckedRadioButtonId())
                                                    .getTag();
                            Settings next =
                                    new Settings(
                                            base.getText().toString(),
                                            model.getText().toString(),
                                            key.getText().toString(),
                                            deepgram.getText().toString(),
                                            gemini.getText().toString(),
                                            voice);
                            String error = next.error();
                            if (error == null
                                    && saved != null
                                    && !saved.base.equals(next.base)
                                    && saved.chatKey.equals(next.chatKey)) {
                                error = "Al cambiar de URL, usa una clave propia de ese servidor.";
                            }
                            if (error != null)
                                Toast.makeText(activity, error, Toast.LENGTH_LONG).show();
                            else if (activity.configure(next, !temporary.isChecked()))
                                dialog.dismiss();
                        });
    }
}
