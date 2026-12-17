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
    private static final long MENU_IDLE_MS = 60 * 1000;
    /** Scene names and one-line descriptions, {Arabic, English}. */
    private static final String[][] NAMES = {
            {"✨ النجوم", "✨ Stars"}, {"🌊 البحر والمية", "🌊 Water"}, {"🏖️ الرمل", "🏖️ Sand"},
            {"🧸 الأشكال", "🧸 Shapes"}, {"🫧 الفقاعات", "🫧 Bubbles"}, {"🎵 الإكسيليفون", "🎵 Xylophone"},
            {"🌈 الرسم بالنور", "🌈 Light painting"}, {"🐶 الحيوانات", "🐶 Animals"}, {"🌟 اليراعات", "🌟 Fireflies"},
            {"🧱 أشكال بتقع", "🧱 Falling shapes"}, {"🎹 البيانو", "🎹 Piano"}, {"🌷 الجنينة", "🌷 Garden"},
            {"📷 صور العيلة", "📷 Family photos"}, {"🎆 الصواريخ", "🎆 Fireworks"}, {"🎈 البلالين", "🎈 Balloons"},
            {"🚗 العربيات", "🚗 Cars"}, {"🌧️ المطر وقوس قزح", "🌧️ Rain and rainbow"}, {"🥁 الطبول", "🥁 Drums"},
            {"🔮 المشكال", "🔮 Kaleidoscope"}};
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
            {"صور العيلة بتكبر لما يلمسها", "Family photos grow when touched"},
            {"كل لمسة بتطلع صاروخ يفرقع ألوان", "Each tap sends up a sparkly firework"},
            {"بلالين بتطير وبتقول لونها لما تفرقع", "Balloons float up and say their colour when popped"},
            {"عربيات ضاحكة بتزمّر وتنط", "Smiling cars that beep and hop"},
            {"السحابة بتمطر وبيطلع ورد وقوس قزح", "Clouds rain, flowers grow, a rainbow appears"},
            {"٦ طبول كبيرة بأصوات مختلفة", "Six big drums with different sounds"},
            {"الرسم بيتكرر ٨ مرات زي الوردة", "Drawing is mirrored eight times like a flower"}};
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
                showMenu(0);
            } else {
                handler.postDelayed(this, 16);
            }
        }
    };

    private final Runnable autoNext = new Runnable() {
        @Override
        public void run() {
            if (menu == null && !sleeping) {
                int next = (sceneIndex + 1) % NAMES.length;
                if (next == PHOTOS && PhotoStore.list(MainActivity.this).length == 0) next = (next + 1) % NAMES.length;
                showScene(next);
            }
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
                    "تطبيق لمس للأطفال الصغيرين.\n" + "فيه ١٩ شاشة ملوّنة، وكل لمسة بتعمل صوت وحركة حلوة.\n\n"
                            + "مافيهوش إنترنت ولا إعلانات ولا مشتريات.",
                    "Welcome to Baby Playtime",
                    "A touch app for little ones.\n" + "19 colourful screens, and every touch makes a gentle sound and movement.\n\n"
                            + "No internet, no ads, no purchases."},
            {"🔒", L.t("قائمة الأهل", "Parent menu"),
                    "فوق على اليمين فيه دايرة صغيرة باهتة.\n\n"
                            + "اضغط عليها وسيب صباعك ٣ ثواني لحد ما الدايرة تتملي، هتفتحلك قائمة الأهل.\n\n"
                            + "فيها صفحتين: «الشاشات» تختار منها الشاشة، و«الإعدادات» فيها وقت اللعب والصوت واللغة والصور وقفل الخروج.",
                    "Parent menu",
                    "There is a small faint circle in the top corner.\n\n"
                            + "Press it and keep your finger there for 3 seconds until the circle fills up, and the parent menu opens.\n\n"
                            + "It has two pages: \"Screens\" to pick a screen, and \"Settings\" for play time, sound, language, photos and the app lock."},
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
        menuTimed = false;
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
            case 13: v = new FireworksScene(this); break;
            case 14: v = new BalloonsScene(this); break;
            case 15: v = new CarsScene(this); break;
            case 16: v = new RainScene(this); break;
            case 17: v = new DrumsScene(this); break;
            case 18: v = new KaleidoScene(this); break;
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
        if (menu != null && menuTimed) poke();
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

    /** Which page of the parent menu is showing: 0 = screens, 1 = settings. */
    private int menuTab;
    private ScrollView menuScroll;

    private void showMenu() {
        showMenu(menuTab);
    }

    private void showMenu(int tab) {
        if (menu != null) {
            handler.removeCallbacks(closeMenuRunnable);
            root.removeView(menu);
            menu = null;
        }
        menuTab = tab;
        FrameLayout overlay = new FrameLayout(this);
        overlay.setBackgroundColor(0xEE101025);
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

        // tabs: screens | settings
        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable tabsBg = new GradientDrawable();
        tabsBg.setColor(0xFF24244A);
        tabsBg.setCornerRadius(22 * dp);
        tabs.setBackground(tabsBg);
        int tp = (int) (4 * dp);
        tabs.setPadding(tp, tp, tp, tp);
        String[] tabNames = {L.t("🎮 الشاشات", "🎮 Screens"), L.t("⚙️ الإعدادات", "⚙️ Settings")};
        for (int k = 0; k < 2; k++) {
            final int which = k;
            TextView t = chip(tabNames[k], k == tab, 0xFFFFC234);
            t.setTextSize(16);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (which != menuTab) showMenu(which);
                }
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, (int) (44 * dp), 1f);
            tabs.addView(t, lp);
        }
        LinearLayout.LayoutParams tabsLp = new LinearLayout.LayoutParams(menuWidth(), ViewGroup.LayoutParams.WRAP_CONTENT);
        tabsLp.setMargins(0, (int) (12 * dp), 0, (int) (12 * dp));
        box.addView(tabs, tabsLp);

        if (tab == 0) buildScreensTab(box);
        else buildSettingsTab(box);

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
        menuScroll = scroll;
        overlay.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        menu = overlay;
        menuTimed = true;
        poke();
    }

    /** The parent menu closes by itself after a minute with no touches, so the baby is not left on it. */
    private boolean menuTimed;

    private void poke() {
        handler.removeCallbacks(closeMenuRunnable);
        if (menu != null && menuTimed) handler.postDelayed(closeMenuRunnable, MENU_IDLE_MS);
    }

    private void buildScreensTab(LinearLayout box) {
        int gridW = menuWidth();
        int cols = gridW > 520 * dp ? 3 : 2;
        int gap = (int) (4 * dp);
        int cardW = gridW / cols - 2 * gap;
        LinearLayout row = null;
        for (int n = 0; n < NAMES.length; n++) {
            if (n % cols == 0) {
                row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                box.addView(row, new LinearLayout.LayoutParams(gridW, ViewGroup.LayoutParams.WRAP_CONTENT));
            }
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(cardW, ViewGroup.LayoutParams.MATCH_PARENT);
            lp.setMargins(gap, gap, gap, gap);
            row.addView(sceneCard(n, cardW), lp);
        }
        TextView space = new TextView(this);
        space.setHeight((int) (8 * dp));
        box.addView(space);
    }

    private TextView chip(String text, boolean on, int onColor) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setGravity(Gravity.CENTER);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        styleChip(t, on, onColor);
        return t;
    }

    private void styleChip(TextView t, boolean on, int onColor) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(on ? onColor : 0x00000000);
        d.setCornerRadius(18 * dp);
        t.setBackground(d);
        t.setTextColor(on ? 0xFF1D1D35 : 0xCCFFFFFF);
    }

    private TextView sectionTitle(String text) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextColor(0xFFFFC234);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding((int) (6 * dp), (int) (14 * dp), (int) (6 * dp), (int) (6 * dp));
        t.setGravity(Gravity.START);
        return t;
    }

    /** A rounded card that holds a group of settings rows. */
    private LinearLayout section(LinearLayout box, String title) {
        TextView h = sectionTitle(title);
        box.addView(h, new LinearLayout.LayoutParams(menuWidth(), ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF24244A);
        bg.setCornerRadius(18 * dp);
        card.setBackground(bg);
        int p = (int) (6 * dp);
        card.setPadding(p, p, p, p);
        box.addView(card, new LinearLayout.LayoutParams(menuWidth(), ViewGroup.LayoutParams.WRAP_CONTENT));
        return card;
    }

    private TextView rowLabel(String title, String sub) {
        TextView t = new TextView(this);
        t.setText(sub == null ? title : title + "\n" + sub);
        t.setTextColor(Color.WHITE);
        t.setTextSize(16);
        t.setLineSpacing(0, 1.1f);
        t.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        if (sub != null) {
            android.text.SpannableString s = new android.text.SpannableString(t.getText());
            s.setSpan(new android.text.style.ForegroundColorSpan(0x99FFFFFF), title.length() + 1, s.length(), 0);
            s.setSpan(new android.text.style.RelativeSizeSpan(0.82f), title.length() + 1, s.length(), 0);
            t.setText(s);
        }
        return t;
    }

    private LinearLayout row() {
        LinearLayout r = new LinearLayout(this);
        r.setOrientation(LinearLayout.HORIZONTAL);
        r.setGravity(Gravity.CENTER_VERTICAL);
        int p = (int) (10 * dp);
        r.setPadding(p, p, p, p);
        r.setMinimumHeight((int) (56 * dp));
        return r;
    }

    /** One on/off row; flipping the switch (or tapping the row) applies it at once, the menu stays put. */
    private interface Toggle {
        void set(boolean on);
    }

    private void switchRow(LinearLayout card, String title, String sub, boolean on, final Toggle toggle) {
        LinearLayout r = row();
        r.addView(rowLabel(title, sub), new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final android.widget.Switch sw = new android.widget.Switch(this);
        sw.setChecked(on);
        tintSwitch(sw);
        sw.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton b, boolean checked) {
                toggle.set(checked);
                poke();
            }
        });
        r.addView(sw);
        r.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sw.toggle();
            }
        });
        card.addView(r);
    }

    private void tintSwitch(android.widget.Switch sw) {
        int[][] states = {{android.R.attr.state_checked}, {}};
        try {
            sw.setThumbTintList(new android.content.res.ColorStateList(states, new int[]{0xFF51CF66, 0xFFDDDDEE}));
            sw.setTrackTintList(new android.content.res.ColorStateList(states, new int[]{0x8851CF66, 0x55FFFFFF}));
        } catch (Throwable ignored) {
        }
    }

    /** A row of choices (like play-time minutes); the picked one lights up straight away. */
    private interface Choice {
        void pick(int index);
    }

    private void choiceRow(LinearLayout card, String title, String sub, String[] options, int selected, final Choice choice) {
        LinearLayout r = row();
        r.setOrientation(LinearLayout.VERTICAL);
        r.setGravity(Gravity.START);
        r.addView(rowLabel(title, sub), new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout chips = new LinearLayout(this);
        chips.setOrientation(LinearLayout.HORIZONTAL);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xFF1A1A38);
        bg.setCornerRadius(20 * dp);
        chips.setBackground(bg);
        int p = (int) (3 * dp);
        chips.setPadding(p, p, p, p);
        final TextView[] views = new TextView[options.length];
        for (int k = 0; k < options.length; k++) {
            final int idx = k;
            views[k] = chip(options[k], k == selected, 0xFF51CF66);
            views[k].setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    for (int j = 0; j < views.length; j++) styleChip(views[j], j == idx, 0xFF51CF66);
                    choice.pick(idx);
                    poke();
                }
            });
            chips.addView(views[k], new LinearLayout.LayoutParams(0, (int) (40 * dp), 1f));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(0, (int) (8 * dp), 0, 0);
        r.addView(chips, lp);
        card.addView(r);
    }

    private void actionRow(LinearLayout card, String title, String sub, int color, View.OnClickListener click) {
        LinearLayout r = row();
        TextView label = rowLabel(title, sub);
        label.setTextColor(color);
        r.addView(label, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView arrow = new TextView(this);
        arrow.setText(L.rtl() ? "‹" : "›");
        arrow.setTextColor(0x99FFFFFF);
        arrow.setTextSize(24);
        r.addView(arrow);
        r.setOnClickListener(click);
        android.util.TypedValue tv = new android.util.TypedValue();
        if (android.os.Build.VERSION.SDK_INT >= 23 && getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true)) r.setForeground(getDrawable(tv.resourceId));
        card.addView(r);
    }

    private void divider(LinearLayout card) {
        View v = new View(this);
        v.setBackgroundColor(0x22FFFFFF);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.max(1, (int) dp));
        lp.setMargins((int) (10 * dp), 0, (int) (10 * dp), 0);
        card.addView(v, lp);
    }

    private void buildSettingsTab(LinearLayout box) {
        // ----- play -----
        LinearLayout play = section(box, L.t("🎈 اللعب", "🎈 Play"));
        int minutes = prefs.getInt("timer", 0);
        int ti = 0;
        for (int k = 0; k < TIMER_OPTIONS.length; k++) if (TIMER_OPTIONS[k] == minutes) ti = k;
        String[] timerLabels = new String[TIMER_OPTIONS.length];
        for (int k = 0; k < TIMER_OPTIONS.length; k++) timerLabels[k] = TIMER_OPTIONS[k] == 0 ? L.t("مفتوح", "Off") : String.valueOf(TIMER_OPTIONS[k]);
        choiceRow(play, L.t("⏰ وقت اللعب (بالدقايق)", "⏰ Play time (minutes)"), L.t("لما الوقت يخلص تظهر شاشة نوم هادية", "When it ends, a calm sleep screen shows"), timerLabels, ti, new Choice() {
            @Override
            public void pick(int index) {
                prefs.edit().putInt("timer", TIMER_OPTIONS[index]).apply();
                scheduleSleep();
            }
        });
        divider(play);
        switchRow(play, L.t("🔄 غيّر الشاشة لوحدها", "🔄 Change screens by itself"), L.t("شاشة جديدة كل ٣ دقايق", "A new screen every 3 minutes"), prefs.getBoolean("auto", false), new Toggle() {
            @Override
            public void set(boolean on) {
                prefs.edit().putBoolean("auto", on).apply();
                handler.removeCallbacks(autoNext);
                if (on) handler.postDelayed(autoNext, AUTO_MS);
            }
        });
        divider(play);
        switchRow(play, L.t("🔒 قفل الخروج", "🔒 Lock the app"), L.t("زرار الهوم والرجوع مايشتغلوش (تثبيت التطبيق)", "Home and Back stay blocked (app pinning)"), prefs.getBoolean("lock", true), new Toggle() {
            @Override
            public void set(boolean on) {
                prefs.edit().putBoolean("lock", on).apply();
                if (on) {
                    startPinning();
                } else {
                    try {
                        stopLockTask();
                    } catch (Exception ignored) {
                    }
                }
            }
        });

        // ----- sound -----
        LinearLayout sound = section(box, L.t("🔊 الصوت والإحساس", "🔊 Sound and touch"));
        switchRow(sound, L.t("🔊 الصوت", "🔊 Sound"), null, Sfx.enabled, new Toggle() {
            @Override
            public void set(boolean on) {
                Sfx.enabled = on;
                prefs.edit().putBoolean("sound", on).apply();
            }
        });
        divider(sound);
        switchRow(sound, L.t("🗣️ أسامي الحيوانات والألوان", "🗣️ Say animal and colour names"), L.t("بصوت مسموع باللغة المختارة", "Spoken in the chosen language"), Sfx.talk, new Toggle() {
            @Override
            public void set(boolean on) {
                Sfx.talk = on;
                prefs.edit().putBoolean("talk", on).apply();
            }
        });
        divider(sound);
        switchRow(sound, L.t("📳 اهتزاز مع اللمس", "📳 Vibrate on touch"), null, prefs.getBoolean("vibrate", true), new Toggle() {
            @Override
            public void set(boolean on) {
                prefs.edit().putBoolean("vibrate", on).apply();
            }
        });
        divider(sound);
        actionRow(sound, L.t("🎙️ صوتك للبيبي", "🎙️ Your voice for the baby"), Voice.exists() ? L.t("متسجّل ✓  اضغط عشان تسمعه أو تغيّره", "Recorded ✓  tap to listen or change it") : L.t("سجّل اسمه أو كلمة حلوة", "Record the baby's name or a kind word"), Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showVoicePanel();
            }
        });

        // ----- photos -----
        LinearLayout photos = section(box, L.t("📷 صور العيلة", "📷 Family photos"));
        int photoCount = PhotoStore.list(this).length;
        actionRow(photos, photoCount == 0 ? L.t("📷 ضيف صور العيلة", "📷 Add family photos") : L.t("📷 ضيف صور تانية", "📷 Add more photos"),
                L.t(photoCount + " من " + PhotoStore.MAX + " صور", photoCount + " of " + PhotoStore.MAX + " photos"), Color.WHITE, new View.OnClickListener() {
                    @Override
                    public void onClick(View v) {
                        pickPhotos();
                    }
                });
        if (photoCount > 0) {
            divider(photos);
            actionRow(photos, L.t("🗑️ امسح صور العيلة", "🗑️ Delete family photos"), null, 0xFFFFA8A8, new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    PhotoStore.clear(MainActivity.this);
                    if (thumbs != null) thumbs[PHOTOS] = null;
                    if (sceneIndex == PHOTOS) showScene(PHOTOS);
                    showMenu(1);
                }
            });
        }

        // ----- language and help -----
        LinearLayout more = section(box, L.t("🌐 اللغة والمساعدة", "🌐 Language and help"));
        choiceRow(more, L.t("🌐 اللغة", "🌐 Language"), null, L.LABELS, L.lang, new Choice() {
            @Override
            public void pick(final int index) {
                if (index == L.lang) return;
                L.set(prefs, index);
                applyLanguage();
                handler.post(new Runnable() {
                    @Override
                    public void run() {
                        showMenu(1);
                    }
                });
            }
        });
        divider(more);
        actionRow(more, L.t("📖 طريقة الاستخدام وقفل الخروج", "📖 How to use and lock the app"), null, Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showIntro(0);
            }
        });
        divider(more);
        actionRow(more, L.t("⚙️ إعدادات الأمان في الموبايل", "⚙️ Phone security settings"), L.t("عشان تشغّل «تثبيت التطبيق»", "To turn on \"App pinning\""), Color.WHITE, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    stopLockTask();
                } catch (Exception ignored) {
                }
                openSecuritySettings();
            }
        });

        TextView space = new TextView(this);
        space.setHeight((int) (14 * dp));
        box.addView(space);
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
        menuTimed = false;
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

        Button back = button(L.t("→ رجوع للإعدادات", "← Back to settings"), 0x00000000, 0xCCFFFFFF);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showMenu(1);
            }
        });
        box.addView(back);

        ScrollView scroll = new ScrollView(this);
        scroll.addView(box);
        overlay.addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER));
        root.addView(overlay, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        menu = overlay;
        menuTimed = false;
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
