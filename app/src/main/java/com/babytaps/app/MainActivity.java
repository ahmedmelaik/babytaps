package com.babytaps.app;

import android.app.Activity;
import android.app.ActivityManager;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final long HOLD_MS = 3000;
    private static final long AUTO_MS = 3 * 60 * 1000;
    /** Scene names and one-line descriptions, {Arabic, English}. */
    private static final String[][] NAMES = {
            {"✨ النجوم", "✨ Stars"}, {"🌊 البحر والمية", "🌊 Water"}, {"🏖️ الرمل", "🏖️ Sand"},
            {"🧸 الأشكال", "🧸 Shapes"}, {"🫧 الفقاعات", "🫧 Bubbles"}, {"🎵 الإكسيليفون", "🎵 Xylophone"},
            {"🌈 الرسم بالنور", "🌈 Light painting"}, {"🐶 الحيوانات", "🐶 Animals"}, {"🌟 اليراعات", "🌟 Fireflies"},
            {"🧱 أشكال بتقع", "🧱 Falling shapes"}, {"🎹 البيانو", "🎹 Piano"}, {"🌷 الجنينة", "🌷 Garden"},
            {"📷 صور العيلة", "📷 Family photos"}};
    private static final String[][] DESCS = {
            {"كل لمسة بتفرقع نجوم ملوّنة", "Every tap bursts into colourful stars"},
            {"موجات مية وسمك بيعوم", "Water ripples and swimming fish"},
            {"الصباع بيرسم في الرمل", "Draw with a finger in the sand"},
            {"أشكال ضاحكة تتسحب وتترمي", "Smiling shapes to drag and throw"},
            {"فقاعات صابون تتفرقع", "Soap bubbles to pop"},
            {"أعمدة ملوّنة بتعزف نوتات", "Rainbow bars that play notes"},
            {"رسم بنور بيلمع ويختفي", "Glowing paint that fades away"},
            {"حيوانات بتطلع من ورا الشجر", "Animals peek out of the bushes"},
            {"يراعات منورة بتمشي ورا الصباع", "Glowing fireflies follow the finger"},
            {"أشكال بتقع وتتنطط", "Shapes drop and bounce"},
            {"بيانو كبير بقلوب ونوتات", "A big piano with hearts and notes"},
            {"ورد بيطلع وفراشات", "Flowers grow and butterflies visit"},
            {"صور العيلة بتكبر لما يلمسها", "Family photos grow when touched"}};
    private static final int PHOTOS = 12;
    private static final int REQ_PHOTOS = 1, REQ_MIC = 2;
    private static final int[] TIMER_OPTIONS = {0, 10, 20, 30, 45};
    private static final int SLEEP = -1;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private FrameLayout root, sceneHolder;
    private GateView gate;
    private View menu;
    private SharedPreferences prefs;
    private int sceneIndex;
    private boolean exiting;
    private boolean sleeping;
    private float dp;
    private android.os.Vibrator vibrator;
    private long lastBuzz;

    private int gatePointer = -1;
    private long gateStart;
    private float gateX, gateY;

    private final Runnable gateTick = new Runnable() {
        @Override
        public void run() {
            if (gatePointer < 0) return;
            float p = (SystemClock.uptimeMillis() - gateStart) / (float) HOLD_MS;
            gate.setProgress(p);
            if (p >= 1f) {
                gatePointer = -1;
                gate.setProgress(0);
                showMenu();
            } else {
                handler.postDelayed(this, 16);
            }
        }
    };

    private final Runnable autoNext = new Runnable() {
        @Override
        public void run() {
            if (menu == null && !sleeping) showScene((sceneIndex + 1) % NAMES.length);
            handler.postDelayed(this, AUTO_MS);
        }
    };

    private final Runnable closeMenuRunnable = new Runnable() {
        @Override
        public void run() {
            closeMenu();
        }
    };

    private final Runnable sleepRunnable = new Runnable() {
        @Override
        public void run() {
            sleeping = true;
            handler.removeCallbacks(autoNext);
            setSceneView(new SleepScene(MainActivity.this));
        }
    };

    private final Runnable hideBars = new Runnable() {
        @Override
        public void run() {
            hideSystemUi();
        }
    };

    private final Runnable lockRunnable = new Runnable() {
        @Override
        public void run() {
            startPinning();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        dp = getResources().getDisplayMetrics().density;
        prefs = getSharedPreferences("babytaps", MODE_PRIVATE);
        Sfx.enabled = prefs.getBoolean("sound", true);
        Sfx.talk = prefs.getBoolean("talk", true);
        L.load(prefs);
        Sfx.init(this);
        Voice.init(this);
        Voice.enabled = prefs.getBoolean("voice", true);
        vibrator = (android.os.Vibrator) getSystemService(VIBRATOR_SERVICE);

        Window win = getWindow();
        win.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON | WindowManager.LayoutParams.FLAG_FULLSCREEN);
        try {
            // Draw under the camera notch on Android 9+ (LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES = 1).
            WindowManager.LayoutParams lp = win.getAttributes();
            lp.getClass().getField("layoutInDisplayCutoutMode").setInt(lp, 1);
            win.setAttributes(lp);
        } catch (Throwable ignored) {
        }

        root = new FrameLayout(this);
        sceneHolder = new FrameLayout(this);
        root.addView(sceneHolder, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        gate = new GateView(this);
        root.addView(gate, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);

        win.getDecorView().setOnSystemUiVisibilityChangeListener(new View.OnSystemUiVisibilityChangeListener() {
            @Override
            public void onSystemUiVisibilityChange(int visibility) {
                if ((visibility & View.SYSTEM_UI_FLAG_FULLSCREEN) == 0) {
                    handler.removeCallbacks(hideBars);
                    handler.postDelayed(hideBars, 1500);
                }
            }
        });

        showScene(prefs.getInt("scene", 0));
        scheduleSleep();
        if (!prefs.getBoolean("intro_done", false)) showIntro(0);
    }

    // ---------- first-run introduction for the parent ----------

    private static final String[][] INTRO = {
            {"👶", "أهلاً بيك في Baby Playtime",
                    "تطبيق لمس للأطفال الصغيرين.\n" + "فيه ١٣ شاشة ملوّنة، وكل لمسة بتعمل صوت وحركة حلوة.\n\n"
                            + "مافيهوش إنترنت ولا إعلانات ولا مشتريات.",
                    "Welcome to Baby Playtime",
                    "A touch app for little ones.\n" + "13 colourful screens, and every touch makes a gentle sound and movement.\n\n"
                            + "No internet, no ads, no purchases."},
            {"🔒", L.t("قائمة الأهل", "Parent menu"),
                    "فوق على اليمين فيه دايرة صغيرة باهتة.\n\n"
                            + "اضغط عليها وسيب صباعك ٣ ثواني لحد ما الدايرة تتملي، هتفتحلك قائمة الأهل.\n\n"
                            + "منها تختار الشاشة، وتحدد وقت اللعب، وتقفل الصوت، وتغيّر اللغة، وتخرج من التطبيق.",
                    "Parent menu",
                    "There is a small faint circle in the top corner.\n\n"
                            + "Press it and keep your finger there for 3 seconds until the circle fills up, and the parent menu opens.\n\n"
                            + "From there you pick the screen, set play time, turn sound off, change the language and leave the app."},
            {"📌", "عشان البيبي مايخرجش من التطبيق",
                    "مرة واحدة بس:\n\n"
                            + "١. افتح إعدادات الأمان، وشغّل «تثبيت التطبيق» (App pinning). في سامسونج اسمها «تثبيت النوافذ».\n\n"
                            + "٢. شغّل كمان «طلب رمز PIN قبل إلغاء التثبيت».\n\n"
                            + "٣. لما تضغط «ابدأ اللعب»، أندرويد هيسألك «تثبيت التطبيق؟»، اضغط موافق.\n\n"
                            + "كده زرار الهوم والرجوع مش هيشتغلوا لحد ما تخرج من قائمة الأهل.",
                    "Keep the baby inside the app",
                    "Just once:\n\n"
                            + "1. Open security settings and turn on \"App pinning\" (on Samsung: \"Pin windows\").\n\n"
                            + "2. Also turn on \"Ask for PIN before unpinning\".\n\n"
                            + "3. When you tap \"Start playing\", Android asks \"Pin this app?\". Tap OK.\n\n"
                            + "Home and Back then stay blocked until you exit from the parent menu."}
    };

    private void showIntro(final int page) {
        if (menu != null) {
            handler.removeCallbacks(closeMenuRunnable);
            root.removeView(menu);
            menu = null;
        }
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xF2141433);
        overlay.setClickable(true);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = (int) (24 * dp);
        box.setPadding(pad, pad, pad, pad);

        TextView icon = new TextView(this);
        icon.setText(INTRO[page][0]);
        icon.setTextSize(64);
        icon.setGravity(Gravity.CENTER);
        box.addView(icon);

        TextView title = new TextView(this);
        title.setText(L.t(INTRO[page][1], INTRO[page][3]));
        title.setTextColor(Color.WHITE);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, (int) (8 * dp), 0, (int) (12 * dp));
        box.addView(title);

        TextView body = new TextView(this);
        body.setText(L.t(INTRO[page][2], INTRO[page][4]));
        body.setTextColor(0xDDFFFFFF);
        body.setTextSize(18);
        body.setGravity(Gravity.CENTER);
        body.setLineSpacing(0, 1.2f);
        box.addView(body, new LinearLayout.LayoutParams(menuWidth(), ViewGroup.LayoutParams.WRAP_CONTENT));

        // page dots
        TextView dots = new TextView(this);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < INTRO.length; i++) sb.append(i == page ? "● " : "○ ");
        dots.setText(sb.toString().trim());
        dots.setTextColor(0xAAFFFFFF);
        dots.setTextSize(16);
        dots.setGravity(Gravity.CENTER);
        dots.setPadding(0, (int) (16 * dp), 0, (int) (8 * dp));
        box.addView(dots);

        boolean last = page == INTRO.length - 1;
        if (last) {
            Button settings = button(L.t("⚙️ افتح إعدادات الأمان", "⚙️ Open security settings"), 0xFF3B3B6B, Color.WHITE);
            settings.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    openSecuritySettings();
                }
            });
            box.addView(settings);
        }
        Button next = button(last ? L.t("🎉 ابدأ اللعب", "🎉 Start playing") : L.t("التالي ←", "Next →"), 0xFF51CF66, Color.WHITE);
        next.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (page < INTRO.length - 1) {
                    showIntro(page + 1);
                } else {
                    prefs.edit().putBoolean("intro_done", true).apply();
                    closeMenu();
                    startPinning();
                }
            }
        });
        box.addView(next);
        if (page > 0) {
            Button back = button(L.t("→ رجوع", "← Back"), 0x00000000, 0xCCFFFFFF);
            back.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    showIntro(page - 1);
                }
            });
            box.addView(back);
        }

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        overlay.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        menu = overlay; // blocks the parent gate and the scene underneath while it is open
    }

    private void openSecuritySettings() {
        try {
            startActivity(new Intent(Settings.ACTION_SECURITY_SETTINGS));
        } catch (Exception e) {
            try {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            } catch (Exception ignored) {
            }
        }
    }

    /** Starts (or restarts) the play-time timer chosen in the parent menu. */
    private void scheduleSleep() {
        handler.removeCallbacks(sleepRunnable);
        int minutes = prefs.getInt("timer", 0);
        if (minutes > 0) handler.postDelayed(sleepRunnable, minutes * 60000L);
    }

    private void showScene(int i) {
        if (i < 0 || i >= NAMES.length) i = 0;
        sceneIndex = i;
        sleeping = false;
        prefs.edit().putInt("scene", i).apply();
        setSceneView(createScene(i));
    }

    private SceneView createScene(int i) {
        SceneView v;
        switch (i) {
            case 1: v = new WaterScene(this); break;
            case 2: v = new SandScene(this); break;
            case 3: v = new ToysScene(this); break;
            case 4: v = new BubblesScene(this); break;
            case 5: v = new XyloScene(this); break;
            case 6: v = new PaintScene(this); break;
            case 7: v = new AnimalsScene(this); break;
            case 8: v = new FirefliesScene(this); break;
            case 9: v = new FallingScene(this); break;
            case 10: v = new PianoScene(this); break;
            case 11: v = new GardenScene(this); break;
            case PHOTOS: v = new PhotosScene(this); break;
            default: v = new StarsScene(this); break;
        }
        return v;
    }

    // ---------- small pictures of each screen for the parent menu ----------

    private static android.graphics.Bitmap[] thumbs;

    /**
     * Draws a still picture of a screen: lays it out at half the screen size, plays a few
     * pretend touches with the sound muted, lets it run for a moment, then paints one frame.
     */
    private android.graphics.Bitmap thumbnail(int i, int tw, int th) {
        if (thumbs == null) thumbs = new android.graphics.Bitmap[NAMES.length];
        if (thumbs[i] != null) return thumbs[i];
        android.graphics.Bitmap bmp = android.graphics.Bitmap.createBitmap(tw, th, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas c = new android.graphics.Canvas(bmp);
        boolean sound = Sfx.enabled;
        Sfx.enabled = false;
        try {
            int w = Math.max(tw, getResources().getDisplayMetrics().widthPixels / 2);
            int h = Math.max(1, Math.round(w * th / (float) tw));
            SceneView v = createScene(i);
            v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY));
            v.layout(0, 0, w, h);
            float dt = 1f / 30f;
            float[][] taps = {{0.3f, 0.35f}, {0.7f, 0.6f}, {0.5f, 0.75f}, {0.2f, 0.7f}, {0.8f, 0.3f}};
            for (int k = 0; k < 45; k++) {
                if (k < taps.length * 4 && k % 4 == 0) {
                    float[] p = taps[k / 4];
                    v.onDown(k, p[0] * w, p[1] * h);
                }
                if (k % 4 == 1 && k / 4 < taps.length) {
                    float[] p = taps[k / 4];
                    v.onMove(k - 1, p[0] * w + 0.08f * w, p[1] * h + 0.03f * h);
                }
                if (k % 4 == 3 && k / 4 < taps.length) v.onUp(k - 3, taps[k / 4][0] * w + 0.1f * w, taps[k / 4][1] * h);
                v.time += dt;
                v.update(dt);
            }
            c.scale(tw / (float) w, th / (float) h);
            v.render(c);
        } catch (Throwable t) {
            c.drawColor(0xFF3B3B6B);
        } finally {
            Sfx.enabled = sound;
        }
        thumbs[i] = bmp;
        return bmp;
    }

    /** A card in the parent menu: picture of the screen, its name and what it does. */
    private View sceneCard(final int i, int cardW) {
        boolean current = i == sceneIndex && !sleeping;
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (6 * dp);
        card.setPadding(pad, pad, pad, (int) (10 * dp));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(current ? 0xFFFFC234 : 0xFFFFFFFF);
        bg.setCornerRadius(16 * dp);
        card.setBackground(bg);

        int imgW = cardW - 2 * pad, imgH = Math.round(imgW * 0.62f);
        android.widget.ImageView img = new android.widget.ImageView(this);
        img.setImageBitmap(thumbnail(i, imgW, imgH));
        img.setScaleType(android.widget.ImageView.ScaleType.CENTER_CROP);
        GradientDrawable clip = new GradientDrawable();
        clip.setCornerRadius(12 * dp);
        clip.setColor(0xFF000000);
        img.setBackground(clip);
        img.setClipToOutline(true);
        card.addView(img, new LinearLayout.LayoutParams(imgW, imgH));

        TextView name = new TextView(this);
        name.setText(L.t(NAMES[i][0], NAMES[i][1]));
        name.setTextColor(0xFF1D1D35);
        name.setTextSize(16);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.setPadding((int) (4 * dp), (int) (8 * dp), (int) (4 * dp), 0);
        card.addView(name);

        TextView desc = new TextView(this);
        desc.setText(L.t(DESCS[i][0], DESCS[i][1]));
        desc.setTextColor(0xFF55557A);
        desc.setTextSize(13);
        desc.setPadding((int) (4 * dp), (int) (2 * dp), (int) (4 * dp), 0);
        card.addView(desc);

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showScene(i);
                scheduleSleep();
                closeMenu();
            }
        });
        return card;
    }

    /** Swaps the scene with a short fade from black so changes feel soft. */
    private void setSceneView(View v) {
        sceneHolder.removeAllViews();
        sceneHolder.addView(v, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        final View fade = new View(this);
        fade.setBackgroundColor(Color.BLACK);
        sceneHolder.addView(fade, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fade.animate().alpha(0f).setDuration(600).withEndAction(new Runnable() {
            @Override
            public void run() {
                sceneHolder.removeView(fade);
            }
        });
    }

    @SuppressWarnings("deprecation")
    private void hideSystemUi() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    /** Pins the app to the screen, so Home / Recents / Back cannot leave it. */
    private void startPinning() {
        if (exiting || !prefs.getBoolean("lock", true) || !prefs.getBoolean("intro_done", false)) return;
        try {
            ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
            if (am.getLockTaskModeState() == ActivityManager.LOCK_TASK_MODE_NONE) startLockTask();
        } catch (Exception ignored) {
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUi();
        handler.postDelayed(lockRunnable, 600);
        handler.removeCallbacks(autoNext);
        if (prefs.getBoolean("auto", false) && !sleeping) handler.postDelayed(autoNext, AUTO_MS);
    }

    @Override
    protected void onPause() {
        handler.removeCallbacks(lockRunnable);
        handler.removeCallbacks(autoNext);
        cancelGate();
        super.onPause();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        // Ignored on purpose: the baby must not leave by pressing Back.
    }

    @Override
    public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_MENU || keyCode == KeyEvent.KEYCODE_SEARCH) return true;
        return super.onKeyDown(keyCode, event);
    }

    // ---------- parent gate: hold the faint circle in the top corner for 3 seconds ----------

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        if (menu == null) {
            int a = e.getActionMasked();
            if ((a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) && !sleeping) {
                buzz();
                Voice.onTouch();
            }
            if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_POINTER_DOWN) {
                int i = e.getActionIndex();
                float x = e.getX(i), y = e.getY(i);
                float dx = x - gate.centerX(), dy = y - gate.centerY();
                if (gatePointer < 0 && dx * dx + dy * dy < (40 * dp) * (40 * dp)) {
                    gatePointer = e.getPointerId(i);
                    gateStart = SystemClock.uptimeMillis();
                    gateX = x;
                    gateY = y;
                    handler.removeCallbacks(gateTick);
                    handler.post(gateTick);
                }
            } else if (a == MotionEvent.ACTION_MOVE && gatePointer >= 0) {
                int i = e.findPointerIndex(gatePointer);
                if (i < 0 || Math.hypot(e.getX(i) - gateX, e.getY(i) - gateY) > 30 * dp) cancelGate();
            } else if ((a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_POINTER_UP)
                    && e.getPointerId(e.getActionIndex()) == gatePointer) {
                cancelGate();
            } else if (a == MotionEvent.ACTION_CANCEL) {
                cancelGate();
            }
        }
        return super.dispatchTouchEvent(e);
    }

    /** A tiny vibration on each new touch, if the parent turned it on. */
    @SuppressWarnings("deprecation")
    private void buzz() {
        if (vibrator == null || !prefs.getBoolean("vibrate", true)) return;
        long now = SystemClock.uptimeMillis();
        if (now - lastBuzz < 70) return;
        lastBuzz = now;
        try {
            vibrator.vibrate(18);
        } catch (Exception ignored) {
        }
    }

    private void cancelGate() {
        gatePointer = -1;
        handler.removeCallbacks(gateTick);
        if (gate != null) gate.setProgress(0);
    }

    // ---------- parent menu ----------

    private int menuWidth() {
        return (int) Math.min(getResources().getDisplayMetrics().widthPixels - 40 * dp, 560 * dp);
    }

    private Button button(String text, int bg, int fg) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(18);
        b.setTextColor(fg);
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable d = new GradientDrawable();
        d.setColor(bg);
        d.setCornerRadius(16 * dp);
        b.setBackground(d);
        b.setPadding((int) (16 * dp), (int) (12 * dp), (int) (16 * dp), (int) (12 * dp));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(menuWidth(), ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, (int) (5 * dp), 0, (int) (5 * dp));
        b.setLayoutParams(lp);
        return b;
    }

    private void showMenu() {
        if (menu != null) return;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xDD101025);
        overlay.setClickable(true);

        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = (int) (20 * dp);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(L.t("قائمة الأهل", "Parent menu"));
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView hint = new TextView(this);
        hint.setText(L.t("اختار الشاشة", "Pick a screen"));
        hint.setTextColor(0xAAFFFFFF);
        hint.setTextSize(15);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, (int) (4 * dp), 0, (int) (8 * dp));
        box.addView(hint);

        int gridW = menuWidth();
        int cols = gridW > 520 * dp ? 3 : 2;
        int gap = (int) (4 * dp);
        int cardW = gridW / cols - 2 * gap;
        LinearLayout row = null;
        for (int i = 0; i < NAMES.length; i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                box.addView(row, new LinearLayout.LayoutParams(gridW, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, ViewGroup.LayoutParams.MATCH_PARENT);
            lp.setMargins(gap, gap, gap, gap);
            row.addView(sceneCard(i, cardW), lp);
        }
        TextView space = new TextView(this);
        space.setHeight((int) (8 * dp));
        box.addView(space);

        Button langB = button("🌐 " + L.t("اللغة", "Language") + ": " + L.LABELS[L.lang], 0xFF3B3B6B, Color.WHITE);
        langB.setTextSize(15);
        langB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                L.set(prefs, L.lang == L.AR ? L.EN : L.AR);
                applyLanguage();
                closeMenu();
                showMenu();
            }
        });
        box.addView(langB);

        int minutes = prefs.getInt("timer", 0);
        int ti = 0;
        for (int k = 0; k < TIMER_OPTIONS.length; k++) if (TIMER_OPTIONS[k] == minutes) ti = k;
        final int nextMinutes = TIMER_OPTIONS[(ti + 1) % TIMER_OPTIONS.length];
        Button timerB = button(minutes == 0 ? L.t("⏰ وقت اللعب: مفتوح", "⏰ Play time: unlimited") : L.t("⏰ وقت اللعب: " + minutes + " دقيقة، وبعدها شاشة النوم", "⏰ Play time: " + minutes + " minutes, then the sleep screen"), 0xFF3B3B6B, Color.WHITE);
        timerB.setTextSize(15);
        timerB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().putInt("timer", nextMinutes).apply();
                scheduleSleep();
                closeMenu();
                showMenu();
            }
        });
        box.addView(timerB);

        final boolean auto = prefs.getBoolean("auto", false);
        Button autoB = button(auto ? L.t("تغيير الشاشة لوحدها كل ٣ دقايق: شغّال", "Change screen every 3 minutes: on") : L.t("تغيير الشاشة لوحدها كل ٣ دقايق: مقفول", "Change screen every 3 minutes: off"), 0xFF3B3B6B, Color.WHITE);
        autoB.setTextSize(15);
        autoB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().putBoolean("auto", !auto).apply();
                handler.removeCallbacks(autoNext);
                if (!auto) handler.postDelayed(autoNext, AUTO_MS);
                closeMenu();
                showMenu();
            }
        });
        box.addView(autoB);

        Button soundB = button(Sfx.enabled ? L.t("الصوت: شغّال 🔊", "Sound: on 🔊") : L.t("الصوت: مقفول 🔇", "Sound: off 🔇"), 0xFF3B3B6B, Color.WHITE);
        soundB.setTextSize(15);
        soundB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sfx.enabled = !Sfx.enabled;
                prefs.edit().putBoolean("sound", Sfx.enabled).apply();
                closeMenu();
                showMenu();
            }
        });
        box.addView(soundB);

        Button talkB = button(Sfx.talk ? L.t("🗣️ أسامي الحيوانات والألوان: شغّال", "🗣️ Animal and colour names: on") : L.t("🗣️ أسامي الحيوانات والألوان: مقفول", "🗣️ Animal and colour names: off"), 0xFF3B3B6B, Color.WHITE);
        talkB.setTextSize(15);
        talkB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Sfx.talk = !Sfx.talk;
                prefs.edit().putBoolean("talk", Sfx.talk).apply();
                closeMenu();
                showMenu();
            }
        });
        box.addView(talkB);

        final boolean vib = prefs.getBoolean("vibrate", true);
        Button vibB = button(vib ? L.t("📳 اهتزاز مع اللمس: شغّال", "📳 Vibrate on touch: on") : L.t("📳 اهتزاز مع اللمس: مقفول", "📳 Vibrate on touch: off"), 0xFF3B3B6B, Color.WHITE);
        vibB.setTextSize(15);
        vibB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                prefs.edit().putBoolean("vibrate", !vib).apply();
                closeMenu();
                showMenu();
            }
        });
        box.addView(vibB);

        Button voiceB = button(L.t("🎙️ سجّل صوتك للبيبي", "🎙️ Record your voice for the baby"), 0xFF3B3B6B, Color.WHITE);
        voiceB.setTextSize(15);
        voiceB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showVoicePanel();
            }
        });
        box.addView(voiceB);

        int photoCount = PhotoStore.list(this).length;
        Button photosB = button(photoCount == 0 ? L.t("📷 ضيف صور العيلة", "📷 Add family photos") : L.t("📷 ضيف صور تانية (" + photoCount + " من " + PhotoStore.MAX + ")", "📷 Add more photos (" + photoCount + " of " + PhotoStore.MAX + ")"), 0xFF3B3B6B, Color.WHITE);
        photosB.setTextSize(15);
        photosB.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                pickPhotos();
            }
        });
        box.addView(photosB);
        if (photoCount > 0) {
            Button clearB = button(L.t("🗑️ امسح صور العيلة", "🗑️ Delete family photos"), 0xFF3B3B6B, 0xFFFFA8A8);
            clearB.setTextSize(15);
            clearB.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    PhotoStore.clear(MainActivity.this);
                    if (thumbs != null) thumbs[PHOTOS] = null;
                    if (sceneIndex == PHOTOS) showScene(PHOTOS);
                    closeMenu();
                    showMenu();
                }
            });
            box.addView(clearB);
        }

        Button help = button(L.t("📖 طريقة الاستخدام وقفل الخروج", "📖 How to use and lock the app"), 0xFF3B3B6B, Color.WHITE);
        help.setTextSize(15);
        help.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showIntro(0);
            }
        });
        box.addView(help);

        Button resume = button(sleeping ? L.t("▶ صحّي ورجوع للعب", "▶ Wake up and play") : L.t("▶ رجوع للعب", "▶ Back to play"), 0xFF51CF66, Color.WHITE);
        resume.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (sleeping) {
                    showScene(sceneIndex);
                    scheduleSleep();
                }
                closeMenu();
            }
        });
        box.addView(resume);

        Button exit = button(L.t("خروج من التطبيق", "Exit the app"), 0xFFFF5A5F, Color.WHITE);
        exit.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                exitApp();
            }
        });
        box.addView(exit);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        overlay.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        menu = overlay;
        handler.removeCallbacks(closeMenuRunnable);
        handler.postDelayed(closeMenuRunnable, 20000);
    }

    /** Mirrors the layout for Arabic and redraws screens that show text. */
    private void applyLanguage() {
        root.setLayoutDirection(L.rtl() ? View.LAYOUT_DIRECTION_RTL : View.LAYOUT_DIRECTION_LTR);
        if (thumbs != null && thumbs[PHOTOS] != null) thumbs[PHOTOS] = null; // its empty-state text is translated
        if (sceneIndex == PHOTOS && !sleeping) showScene(PHOTOS);
        if (sleeping) setSceneView(new SleepScene(this));
    }

    private void closeMenu() {
        handler.removeCallbacks(closeMenuRunnable);
        if (menu != null) {
            root.removeView(menu);
            menu = null;
        }
        hideSystemUi();
    }

    // ---------- family photos ----------

    private void pickPhotos() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("image/*");
        i.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        // The picker is another app, so leave pinning for a moment; it comes back in onResume.
        try {
            stopLockTask();
        } catch (Exception ignored) {
        }
        try {
            startActivityForResult(i, REQ_PHOTOS);
        } catch (Exception e) {
            startPinning();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, final Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_PHOTOS || resultCode != RESULT_OK || data == null) return;
        closeMenu();
        final java.util.ArrayList<android.net.Uri> uris = new java.util.ArrayList<android.net.Uri>();
        if (data.getClipData() != null) {
            for (int k = 0; k < data.getClipData().getItemCount() && k < PhotoStore.MAX; k++) uris.add(data.getClipData().getItemAt(k).getUri());
        } else if (data.getData() != null) {
            uris.add(data.getData());
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                for (android.net.Uri u : uris) PhotoStore.add(MainActivity.this, u);
                if (thumbs != null) thumbs[PHOTOS] = null;
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        showScene(PHOTOS);
                    }
                });
            }
        }).start();
    }

    // ---------- parent voice recording ----------

    private void showVoicePanel() {
        if (menu != null) {
            handler.removeCallbacks(closeMenuRunnable);
            root.removeView(menu);
            menu = null;
        }
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xF2141433);
        overlay.setClickable(true);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        int pad = (int) (24 * dp);
        box.setPadding(pad, pad, pad, pad);

        TextView title = new TextView(this);
        title.setText(L.t("🎙️ صوتك للبيبي", "🎙️ Your voice for the baby"));
        title.setTextColor(Color.WHITE);
        title.setTextSize(24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setGravity(Gravity.CENTER);
        box.addView(title);

        TextView body = new TextView(this);
        body.setText(L.t("سجّل كلمة قصيرة، زي اسمه أو «برافو يا حبيبي».\nهتطلع كل شوية وهو بيلعب، وكمان لما يلمس صورة من صور العيلة.", "Record a short word, like the baby's name or \"Well done!\".\nIt plays now and then during play, and when a family photo is touched."));
        body.setTextColor(0xDDFFFFFF);
        body.setTextSize(17);
        body.setGravity(Gravity.CENTER);
        body.setPadding(0, (int) (10 * dp), 0, (int) (14 * dp));
        box.addView(body, new LinearLayout.LayoutParams(menuWidth(), ViewGroup.LayoutParams.WRAP_CONTENT));

        final Button rec = button(Voice.exists() ? L.t("⏺ سجّل تاني (٣ ثواني)", "⏺ Record again (3 seconds)") : L.t("⏺ سجّل (٣ ثواني)", "⏺ Record (3 seconds)"), 0xFFFF5A5F, Color.WHITE);
        rec.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Voice.isRecording()) return;
                if (android.os.Build.VERSION.SDK_INT >= 23
                        && checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                    requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO}, REQ_MIC);
                    return;
                }
                record(rec);
            }
        });
        box.addView(rec);
        recordButton = rec;

        if (Voice.exists()) {
            Button play = button(L.t("▶ اسمع التسجيل", "▶ Play the recording"), 0xFF51CF66, Color.WHITE);
            play.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    boolean was = Voice.enabled;
                    Voice.enabled = true;
                    Voice.play();
                    Voice.enabled = was;
                }
            });
            box.addView(play);

            Button onoff = button(Voice.enabled ? L.t("صوتك مع اللعب: شغّال", "Your voice during play: on") : L.t("صوتك مع اللعب: مقفول", "Your voice during play: off"), 0xFF3B3B6B, Color.WHITE);
            onoff.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Voice.enabled = !Voice.enabled;
                    prefs.edit().putBoolean("voice", Voice.enabled).apply();
                    showVoicePanel();
                }
            });
            box.addView(onoff);

            Button del = button(L.t("🗑️ امسح التسجيل", "🗑️ Delete the recording"), 0xFF3B3B6B, 0xFFFFA8A8);
            del.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    Voice.delete();
                    showVoicePanel();
                }
            });
            box.addView(del);
        }

        Button back = button(L.t("رجوع للعب", "Back to play"), 0x00000000, 0xCCFFFFFF);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                closeMenu();
            }
        });
        box.addView(back);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        overlay.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        menu = overlay;
    }

    private Button recordButton;

    private void record(final Button rec) {
        if (!Voice.startRecording()) {
            rec.setText(L.t("مقدرتش أسجّل، جرّب تاني", "Could not record, try again"));
            return;
        }
        final long start = SystemClock.uptimeMillis();
        handler.post(new Runnable() {
            @Override
            public void run() {
                long left = 3000 - (SystemClock.uptimeMillis() - start);
                if (left > 0) {
                    rec.setText(L.t("🔴 بيسجّل... ", "🔴 Recording... ") + (left / 1000 + 1));
                    handler.postDelayed(this, 200);
                } else {
                    Voice.stopRecording();
                    showVoicePanel();
                    Voice.enabled = true;
                    prefs.edit().putBoolean("voice", true).apply();
                    Voice.play();
                }
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        if (requestCode == REQ_MIC && grantResults.length > 0 && grantResults[0] == android.content.pm.PackageManager.PERMISSION_GRANTED
                && recordButton != null && menu != null) {
            record(recordButton);
        }
    }

    private void exitApp() {
        exiting = true;
        handler.removeCallbacksAndMessages(null);
        try {
            stopLockTask();
        } catch (Exception ignored) {
        }
        finish();
    }
}
