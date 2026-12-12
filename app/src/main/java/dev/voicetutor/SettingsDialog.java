package dev.voicetutor;

import android.app.AlertDialog;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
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

    SettingsDialog(MainActivity activity) {
        this.activity = activity;
        form = new LinearLayout(activity);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (20 * activity.getResources().getDisplayMetrics().density);
        form.setPadding(pad, pad, pad, 0);
    }

    private void label(String text) {
        TextView label = new TextView(activity);
        label.setText(text);
        form.addView(label);
    }

    private EditText field(String title, String value, boolean secret) {
        label(title);
        EditText edit = new EditText(activity);
        edit.setSingleLine();
        edit.setInputType(InputType.TYPE_CLASS_TEXT | (secret ? InputType.TYPE_TEXT_VARIATION_PASSWORD
                : InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        edit.setSaveEnabled(false);
        edit.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        edit.setText(value);
        edit.setContentDescription(title);
        form.addView(edit);
        return edit;
    }

    void show(Settings saved) {
        Settings s = saved != null ? saved : new Settings("https://api.openai.com/v1", "", "", "", "", Settings.GEMINI);
        label("Voz del tutor");
        RadioGroup voices = new RadioGroup(activity);
        for (String provider : new String[]{Settings.GEMINI, Settings.DEEPGRAM}) {
            RadioButton radio = new RadioButton(activity);
            radio.setId(View.generateViewId());
            radio.setText(provider.equals(Settings.GEMINI) ? "Gemini · Aoede" : "Deepgram · Celeste");
            radio.setTag(provider);
            voices.addView(radio);
            if (provider.equals(s.voice)) voices.check(radio.getId());
        }
        form.addView(voices);
        EditText deepgram = field("Clave de Deepgram · micrófono y voz", s.deepgramKey, true);
        EditText gemini = field("Clave de Gemini · solo para su voz", s.geminiKey, true);
        EditText base = field("URL base de la IA compatible con OpenAI", s.base, false);
        EditText model = field("ID del modelo de chat", s.model, false);
        EditText key = field("Clave de la IA", s.chatKey, true);
        label("Deepgram recibe tu audio. La IA recibe la conversación y el servicio de voz recibe "
                + "la respuesta. Usa solo una URL de confianza. Las claves se cifran en este teléfono. "
                + "Cada servicio puede aplicar cuotas y cargos.");
        ScrollView scroll = new ScrollView(activity);
        scroll.addView(form);
        AlertDialog dialog = new AlertDialog.Builder(activity).setTitle("Conexiones").setView(scroll)
                .setNegativeButton("Cancelar", null)
                .setNeutralButton("Borrar claves", (d, which) -> activity.configure(null))
                .setPositiveButton("Guardar", null).create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String voice = (String) voices.findViewById(voices.getCheckedRadioButtonId()).getTag();
            Settings next = new Settings(base.getText().toString(), model.getText().toString(),
                    key.getText().toString(), deepgram.getText().toString(), gemini.getText().toString(), voice);
            String error = next.error();
            if (error == null && saved != null && !saved.base.equals(next.base) && saved.chatKey.equals(next.chatKey)) {
                error = "Al cambiar de URL, usa una clave propia de ese servidor.";
            }
            if (error != null) Toast.makeText(activity, error, Toast.LENGTH_LONG).show();
            else if (activity.configure(next)) dialog.dismiss();
        });
    }
}
