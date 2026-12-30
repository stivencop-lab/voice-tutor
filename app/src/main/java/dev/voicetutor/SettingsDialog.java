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
                        : new Settings("https://api.openai.com/v1", "", "", "", "", Settings.DEVICE);
        label("IA personalizada · compatible con OpenAI (opcional)");
        EditText base = field("Endpoint HTTPS compatible con OpenAI", s.base, false);
        EditText model = field("Nombre del modelo", s.model, false);
        EditText key = field("Clave API del chat", s.chatKey, true);
        label("Compatible con OpenAI, Groq, OpenRouter, Gemini OpenAI o tu servidor HTTPS (admite /v1 o /chat/completions). Para estudiar sin IA deja vacíos el modelo y la clave.");
        label("Deepgram y voz del tutor · respuestas y prácticas");
        RadioGroup voices = new RadioGroup(context);
        String[] ids = {Settings.DEVICE, Settings.GLORIA, Settings.DEEPGRAM, Settings.MILO, Settings.GEMINI};
        String[] labels = {"Android · español", "Gloria · Colombia · Deepgram",
            "Celeste · Colombia · Deepgram", "Luciano · México · Deepgram", "Aoede · Gemini"};
        for (int i = 0; i < ids.length; i++) {
            RadioButton radio = new RadioButton(context);
            radio.setId(View.generateViewId());
            radio.setText(labels[i]);
            radio.setTag(ids[i]);
            voices.addView(radio);
            if (ids[i].equals(s.voice)) voices.check(radio.getId());
        }
        if (voices.getCheckedRadioButtonId() == -1) voices.check(voices.getChildAt(0).getId());
        form.addView(voices);
        EditText deepgram = field("Clave API de Deepgram · voz y dictado", s.deepgramKey, true);
        EditText gemini = field("Clave de Gemini · voz Aoede", s.geminiKey, true);
        CheckBox temporary = new CheckBox(context);
        temporary.setText(R.string.session_only);
        temporary.setChecked(!activity.storedKeys);
        form.addView(temporary);
        if (activity.storedKeys)
            label(
                    "Al usar una clave temporal se conservarán las anteriores desactivadas para el"
                        + " próximo inicio.");
        label("Al guardar se activan las conexiones elegidas. El chat recibe tu pregunta, hasta seis intercambios y las fichas relacionadas. La voz externa recibe el texto. Puedes activar la transcripción con Deepgram en Ajustes. Las grabaciones incluidas no usan esta clave. Usa datos ficticios y un servidor de confianza. Pueden aplicarse cargos.");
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
                                            Settings.endpoint(base.getText().toString()),
                                            model.getText().toString(),
                                            key.getText().toString(),
                                            deepgram.getText().toString(),
                                            gemini.getText().toString(),
                                            voice);
                            String error = next.error();
                            if (error == null
                                    && saved != null
                                    && !saved.base.equals(next.base)
                                    && !next.chatKey.isEmpty() && saved.chatKey.equals(next.chatKey)) {
                                error = "Al cambiar de URL, usa una clave propia de ese servidor.";
                            }
                            if (error != null)
                                Toast.makeText(activity, error, Toast.LENGTH_LONG).show();
                            else if (activity.configure(next, !temporary.isChecked()))
                                dialog.dismiss();
                        });
    }
}
