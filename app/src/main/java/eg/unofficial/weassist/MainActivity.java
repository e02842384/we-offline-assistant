package eg.unofficial.weassist;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    private Matcher matcher;
    private TextView chat;
    private ScrollView scroll;

    private byte[] asset(String name) throws IOException {
        try (InputStream in = getAssets().open(name)) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[65536];
            for (int n; (n = in.read(buf)) > 0; ) out.write(buf, 0, n);
            return out.toByteArray();
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setFitsSystemWindows(true);
        root.setPadding(32, 32, 32, 32);

        chat = new TextView(this);
        chat.setTextSize(18);
        chat.setTextIsSelectable(true);
        chat.setText("مساعد بيانات WE (تطبيق غير رسمي، بيشتغل أوفلاين)\nالأسعار حسب المنشور في ديسمبر 2026، اتأكد من 111.\n");
        scroll = new ScrollView(this);
        scroll.addView(chat);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        EditText input = new EditText(this);
        input.setHint("اكتب سؤالك");
        Button send = new Button(this);
        send.setText("اسأل");
        send.setEnabled(false);
        root.addView(input);
        root.addView(send);
        setContentView(root);

        new Thread(() -> {
            String note = "";
            try {
                matcher = new Matcher(new String(asset("kb.txt"), StandardCharsets.UTF_8));
                try {
                    if (Needle.load(asset("needle3.cact"))) {
                        matcher.useEmbedder(Needle::embed);
                        note = "\nنموذج Needle 3 اتحمل (للترجيح بين الإجابات المتقاربة فقط).";
                    } else note = "\nتعذر تحميل Needle، البحث النصي شغال.";
                } catch (Throwable t) { note = "\nتعذر تشغيل Needle، البحث النصي شغال."; }
            } catch (IOException e) { note = "\nتعذر قراءة البيانات."; }
            final String status = note;
            runOnUiThread(() -> { chat.append(status + "\n"); send.setEnabled(matcher != null); });
        }).start();

        send.setOnClickListener(v -> {
            String q = input.getText().toString().trim();
            if (q.isEmpty()) return;
            chat.append("\nأنت: " + q + "\nالمساعد: " + matcher.answer(q) + "\n");
            input.setText("");
            scroll.post(() -> scroll.fullScroll(View.FOCUS_DOWN));
        });
    }
}
