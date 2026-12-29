package com.example.towerdefense;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.os.Handler;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Random;

public class GameView extends View {

    // ============================================================
    // FIELD UTAMA
    // ============================================================

    Context ctx;
    Handler handler = new Handler();
    Random rnd = new Random();

    Paint paint = new Paint();
    Paint textPaint = new Paint();
    Paint btnPaint = new Paint();

    // Ukuran dunia
    static final float WORLD_W = 100000f;
    static final float WORLD_H = 100000f;

    // Kamera / Zoom
    float zoom = 1.0f;
    float offX = 0;
    float offY = 0;
    float lastX = 0;
    float lastY = 0;
    float lastDist = 0;
    boolean isZooming = false;

    // Interaksi
    long lastInteract = 0;
    long pressDownTime = 0;
    boolean buttonsVisible = true;

    // Splash
    boolean splashDone = false;
    long splashStart = 0;

    // Game State
    boolean paused = false;
    boolean gameOver = false;
    boolean victory = false;
    boolean waitingForGoPlay = true;
    long gameplayStartTime = 0;
    boolean statsVisible = false;

    // Resource
    int gold = 500;
    int lives = 20;
    int wave = 1;
    int kills = 0;
    int escaped = 0;
    int totalKills = 0;

    // Wave
    int spawnedInWave = 0;
    int cleverSpawnedInWave = 0;
    int cleverTargetInWave = 0;
    int sohidSpawnedInWave = 0;
    int sohidTargetInWave = 0;
    float spawnTimer = 0;
    float sohidSpawnTimer = 0;

    // Save
    long lastSave = 0;

    // Slot tower 20 biji
    float[][] slots = new float[20][2];
    Tower[] towers = new Tower[20];

    // List entity
    ArrayList<Enemy> enemies = new ArrayList<>();
    ArrayList<Bullet> bullets = new ArrayList<>();
    ArrayList<Beam> beams = new ArrayList<>();
    ArrayList<CBomb> cBombs = new ArrayList<>();
    ArrayList<Boom> booms = new ArrayList<>();
    ArrayList<EBullet> ebullets = new ArrayList<>();

    // Tombol
    RectF btnQuit = new RectF();
    RectF btnPause = new RectF();
    RectF btnSetting = new RectF();
    RectF btnRestart = new RectF();
    RectF btnStats = new RectF();
    RectF btnGoPlay = new RectF();

    // Gambar
    Bitmap bmpGaruda = null;
    Bitmap bmpBg = null;

    // ============================================================
    // CONSTRUCTOR
    // ============================================================

    public GameView(Context context) {
        super(context);
        init(context);
    }

    public GameView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    void init(Context context) {
        ctx = context;
        splashStart = System.currentTimeMillis();
        lastInteract = System.currentTimeMillis();
        lastSave = System.currentTimeMillis();

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(42);
        textPaint.setTypeface(Typeface.DEFAULT_BOLD);
        textPaint.setAntiAlias(true);

        paint.setAntiAlias(true);

        // Isi slot 20 posisi
        // Baris 1
        slots[0][0] = 15000;
        slots[0][1] = 15000;

        slots[1][0] = 30000;
        slots[1][1] = 15000;

        slots[2][0] = 45000;
        slots[2][1] = 15000;

        slots[3][0] = 60000;
        slots[3][1] = 15000;

        slots[4][0] = 75000;
        slots[4][1] = 15000;

        // Baris 2
        slots[5][0] = 15000;
        slots[5][1] = 35000;

        slots[6][0] = 30000;
        slots[6][1] = 35000;

        slots[7][0] = 45000;
        slots[7][1] = 35000;

        slots[8][0] = 60000;
        slots[8][1] = 35000;

        slots[9][0] = 75000;
        slots[9][1] = 35000;

        // Baris 3
        slots[10][0] = 15000;
        slots[10][1] = 55000;

        slots[11][0] = 30000;
        slots[11][1] = 55000;

        slots[12][0] = 45000;
        slots[12][1] = 55000;

        slots[13][0] = 60000;
        slots[13][1] = 55000;

        slots[14][0] = 75000;
        slots[14][1] = 55000;

        // Baris 4
        slots[15][0] = 15000;
        slots[15][1] = 75000;

        slots[16][0] = 30000;
        slots[16][1] = 75000;

        slots[17][0] = 45000;
        slots[17][1] = 75000;

        slots[18][0] = 60000;
        slots[18][1] = 75000;

        slots[19][0] = 75000;
        slots[19][1] = 75000;

        loadProgress();
        spawnWave();
        startLoop();
    }

    // ============================================================
    // GAME LOOP
    // ============================================================

    void startLoop() {
        handler.post(new Runnable() {
            @Override
            public void run() {
                float dt = 0.016f;
                float speedMultiplier = 1.0f;
                update(dt, speedMultiplier);
                invalidate();
                handler.postDelayed(this, 16);
            }
        });
    }

    // ============================================================
    // SETTINGS
    // ============================================================

    static class S {
        static float gameSpeed = 1.0f;
        static float towerFiringRate = 1.0f;
        static int enemyPerWave = 12;
        static float missileEndurance = 5.0f;
        static float missileMaxSpeed = 3.0f;
        static float enemyWalkingSpeed = 5000f;
        static float enemyBulletDamage = 10f;

        static float basicHp() {
            return 100f;
        }

        static float mgBulletLife() {
            return 2.0f;
        }

        static float laserZapLife() {
            return 0.3f;
        }

        static float enemyBulletDamage() {
            return enemyBulletDamage;
        }
    }

    // ============================================================
    // CLASS ENTITY
    // ============================================================

    static class Enemy {
        float dist = 0;
        float hp = 100;
        float maxHp = 100;
        float speedMult = 1.0f;
        float speedFactor = 1.0f;
        float targetLane = 0;
        float curvePhase = 0;
        float phase = 0;
        float wobbleAmp = 1000;
        boolean dead = false;
        boolean isDrone = false;
        int droneState = 0;
        long droneTimer = 0;
        float sideLane = 0;
        float smoothLane = 0;
        boolean hasBomb = false;

        // Sohid
        boolean isSohid = false;
        float sx = 0;
        float sy = 0;
        float angle = 0;
        float distToNextTurn = 10000;
        int turnsLeft = 3;
        boolean isWaiting = false;
        long waitTimer = 0;
    }

    static class Tower {
        int type = 0;
        float damage = 30;
        float range = 15000;
        float fireRate = 1.0f;
        long lastShot = 0;
        int level = 1;
    }

    static class Bullet {
        float x = 0;
        float y = 0;
        float vx = 0;
        float vy = 0;
        float life = 2;
        float age = 0;
        float angle = 0;
        float delay = 0;
        int type = 0;
        int loiterIdx = 0;
        float dmg = 30;
        Enemy target = null;
    }

    static class Beam {
        float x1 = 0;
        float y1 = 0;
        float x2 = 0;
        float y2 = 0;
        long born = 0;
        long endTime = 0;
        long nextTick = 0;
        float dmgPerTick = 10;
        int towerIdx = 0;
        Enemy target = null;
    }

    static class CBomb {
        float x = 0;
        float y = 0;
        float tx = 0;
        float ty = 0;
        int towerIdx = 0;
        float speed = 8000;
        float dmg = 20;
    }

    static class Boom {
        float x = 0;
        float y = 0;
        long born = 0;
        float maxR = 3000;
    }

    static class EBullet {
        float x = 0;
        float y = 0;
        float vx = 0;
        float vy = 0;
        float dmg = 10;
        float life = 3;
        float age = 0;
    }
        // ============================================================
    // SAVE / LOAD
    // ============================================================

    void saveProgress() {
        try {
            SharedPreferences sp;
            sp = ctx.getSharedPreferences("TD_SAVE", Context.MODE_PRIVATE);
            SharedPreferences.Editor ed;
            ed = sp.edit();

            ed.putInt("gold", gold);
            ed.putInt("lives", lives);
            ed.putInt("wave", wave);
            ed.putInt("kills", kills);
            ed.putInt("totalKills", totalKills);

            // Simpan tower
            for (int i = 0; i < 20; i++) {
                Tower tw;
                tw = towers[i];

                if (tw == null) {
                    ed.putInt("tower_" + i + "_type", -1);
                } else {
                    ed.putInt("tower_" + i + "_type", tw.type);
                    ed.putInt("tower_" + i + "_level", tw.level);
                }
            }

            ed.apply();
        } catch (Exception e) {
            // Diam saja, ben ora crash
        }
    }

    void loadProgress() {
        try {
            SharedPreferences sp;
            sp = ctx.getSharedPreferences("TD_SAVE", Context.MODE_PRIVATE);

            gold = sp.getInt("gold", 500);
            lives = sp.getInt("lives", 20);
            wave = sp.getInt("wave", 1);
            kills = sp.getInt("kills", 0);
            totalKills = sp.getInt("totalKills", 0);

            for (int i = 0; i < 20; i++) {
                int t;
                t = sp.getInt("tower_" + i + "_type", -1);

                if (t == -1) {
                    towers[i] = null;
                } else {
                    Tower tw;
                    tw = new Tower();
                    tw.type = t;
                    tw.level = sp.getInt("tower_" + i + "_level", 1);

                    if (tw.type == 0) {
                        tw.damage = 30 + (tw.level - 1) * 15;
                        tw.range = 15000;
                        tw.fireRate = 1.0f;
                    }

                    if (tw.type == 1) {
                        tw.damage = 25 + (tw.level - 1) * 12;
                        tw.range = 18000;
                        tw.fireRate = 1.0f;
                    }

                    if (tw.type == 2) {
                        tw.damage = 60 + (tw.level - 1) * 30;
                        tw.range = 22000;
                        tw.fireRate = 0.5f;
                    }

                    towers[i] = tw;
                }
            }
        } catch (Exception e) {
            // Diam saja
        }
    }

    void resetGame() {
        gold = 500;
        lives = 20;
        wave = 1;
        kills = 0;
        totalKills = 0;
        escaped = 0;

        for (int i = 0; i < 20; i++) {
            towers[i] = null;
        }

        enemies.clear();
        bullets.clear();
        beams.clear();
        cBombs.clear();
        booms.clear();
        ebullets.clear();

        gameOver = false;
        victory = false;
        paused = false;
        waitingForGoPlay = true;

        splashDone = true;

        gameplayStartTime = System.currentTimeMillis() + 2000;

        spawnWave();
        saveProgress();
        invalidate();
    }

    // ============================================================
    // ROLL WAVE
    // ============================================================

    void rollCleverTarget() {
        cleverTargetInWave = 2 + rnd.nextInt(3);
    }

    void rollSohidTarget() {
        sohidTargetInWave = 1 + rnd.nextInt(2);
        sohidSpawnedInWave = 0;
    }

    Enemy makeSohid() {
        Enemy en;
        en = new Enemy();

        en.isSohid = true;
        en.sx = -5000;
        en.sy = 20000 + rnd.nextFloat() * 60000;
        en.angle = 0;
        en.distToNextTurn = 9000 + rnd.nextFloat() * 9000;
        en.turnsLeft = 3;
        en.isWaiting = false;
        en.speedFactor = 0.9f + rnd.nextFloat() * 0.2f;
        en.maxHp = S.basicHp() * 2.5f;
        en.hp = en.maxHp;
        en.dead = false;

        return en;
    }

    // ============================================================
    // PATH / POSISI MUSUH
    // ============================================================

    float pathTotalLength() {
        return 180000f;
    }

    float[] pathPoint(float dist) {
        float[] p;
        p = new float[2];

        if (dist < 40000) {
            p[0] = dist;
            p[1] = 20000;
            return p;
        }

        if (dist < 80000) {
            p[0] = 40000;
            p[1] = 20000 + (dist - 40000);
            return p;
        }

        if (dist < 120000) {
            p[0] = 40000 + (dist - 80000);
            p[1] = 60000;
            return p;
        }

        if (dist < 160000) {
            p[0] = 80000;
            p[1] = 60000 + (dist - 120000);
            return p;
        }

        p[0] = 80000 + (dist - 160000);
        p[1] = 100000 - 10000;

        return p;
    }

    float[] posEnemy(Enemy en) {
        float[] p;
        p = new float[2];

        if (en.isSohid) {
            p[0] = en.sx;
            p[1] = en.sy;
            return p;
        }

        float[] base;
        base = pathPoint(en.dist);

        float wob;
        wob = (float) Math.sin(en.dist * 0.0002f + en.phase);
        wob = wob * en.wobbleAmp;

        float lane;
        lane = en.smoothLane;

        if (en.isDrone) {
            lane = en.smoothLane;
        } else {
            lane = en.targetLane * 0.3f;
        }

        p[0] = base[0] + wob * 0.2f;
        p[1] = base[1] + wob * 0.2f + lane;

        return p;
    }

    // ============================================================
    // DAMAGE / BOOM / MISSILE
    // ============================================================

    void damageEnemy(Enemy en, float dmg) {
        if (en == null) {
            return;
        }

        if (en.dead) {
            return;
        }

        en.hp = en.hp - dmg;

        if (en.hp <= 0) {
            en.dead = true;

            kills++;
            totalKills++;

            gold = gold + 20;

            if (sfx != null) {
                sfx.playCoin();
            }
        }
    }

    void makeBoom(float x, float y) {
        Boom b;
        b = new Boom();

        b.x = x;
        b.y = y;
        b.born = System.currentTimeMillis();
        b.maxR = 3000;

        booms.add(b);

        if (sfx != null) {
            sfx.playKaboom();
        }
    }

    Enemy findNewTargetForMissile(Bullet b) {
        Enemy best;
        best = null;

        float bestD;
        bestD = 99999999f;

        for (Enemy en : enemies) {
            if (en.dead) {
                continue;
            }

            float[] pp;
            pp = posEnemy(en);

            float dx;
            dx = pp[0] - b.x;

            float dy;
            dy = pp[1] - b.y;

            float d;
            d = dx * dx + dy * dy;

            if (d < bestD) {
                bestD = d;
                best = en;
            }
        }

        return best;
    }

    float[] loiterPoint(int idx) {
        float[] p;
        p = new float[2];

        if (idx == 0) {
            p[0] = 30000;
            p[1] = 30000;
        }

        if (idx == 1) {
            p[0] = 60000;
            p[1] = 50000;
        }

        if (idx == 2) {
            p[0] = 45000;
            p[1] = 70000;
        }

        return p;
    }

    // ============================================================
    // DIALOG - BUILD TOWER
    // ============================================================

    void showBuildDialog(final int idx) {
        try {
            Activity act;
            act = (Activity) ctx;

            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    AlertDialog.Builder bd;
                    bd = new AlertDialog.Builder(ctx);

                    bd.setTitle("ADD TOWER");
                    bd.setMessage("Pilih tower. Slot " + (idx + 1));

                    bd.setPositiveButton("Machine Gun - 100", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            if (gold < 100) {
                                Toast.makeText(ctx, "Gold kurang!", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            gold = gold - 100;

                            Tower tw;
                            tw = new Tower();
                            tw.type = 0;
                            tw.damage = 30;
                            tw.range = 15000;
                            tw.fireRate = 1.0f;
                            tw.level = 1;
                            tw.lastShot = 0;

                            towers[idx] = tw;
                            saveProgress();
                            invalidate();
                        }
                    });

                    bd.setNeutralButton("Laser - 150", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            if (gold < 150) {
                                Toast.makeText(ctx, "Gold kurang!", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            gold = gold - 150;

                            Tower tw;
                            tw = new Tower();
                            tw.type = 1;
                            tw.damage = 25;
                            tw.range = 18000;
                            tw.fireRate = 1.0f;
                            tw.level = 1;
                            tw.lastShot = 0;

                            towers[idx] = tw;
                            saveProgress();
                            invalidate();
                        }
                    });

                    bd.setNegativeButton("Missile - 200", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            if (gold < 200) {
                                Toast.makeText(ctx, "Gold kurang!", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            gold = gold - 200;

                            Tower tw;
                            tw = new Tower();
                            tw.type = 2;
                            tw.damage = 60;
                            tw.range = 22000;
                            tw.fireRate = 0.5f;
                            tw.level = 1;
                            tw.lastShot = 0;

                            towers[idx] = tw;
                            saveProgress();
                            invalidate();
                        }
                    });

                    bd.show();
                }
            });
        } catch (Exception e) {
        }
    }

    void showTowerDialog(final int idx) {
        try {
            Activity act;
            act = (Activity) ctx;

            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    Tower tw;
                    tw = towers[idx];

                    if (tw == null) {
                        return;
                    }

                    AlertDialog.Builder bd;
                    bd = new AlertDialog.Builder(ctx);

                    bd.setTitle("TOWER " + (idx + 1) + " - LV " + tw.level);
                    bd.setMessage("Damage: " + (int) tw.damage + "\nRange: " + (int) tw.range);

                    bd.setPositiveButton("Upgrade - 80", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            Tower t2;
                            t2 = towers[idx];

                            if (t2 == null) {
                                return;
                            }

                            if (gold < 80) {
                                Toast.makeText(ctx, "Gold kurang!", Toast.LENGTH_SHORT).show();
                                return;
                            }

                            gold = gold - 80;
                            t2.level = t2.level + 1;
                            t2.damage = t2.damage + 15;
                            t2.range = t2.range + 1000;

                            saveProgress();
                            invalidate();
                        }
                    });

                    bd.setNegativeButton("Jual", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            towers[idx] = null;
                            gold = gold + 50;
                            saveProgress();
                            invalidate();
                        }
                    });

                    bd.setNeutralButton("Tutup", null);
                    bd.show();
                }
            });
        } catch (Exception e) {
        }
    }

    void showQuitDialog() {
        try {
            Activity act;
            act = (Activity) ctx;

            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    AlertDialog.Builder bd;
                    bd = new AlertDialog.Builder(ctx);
                    bd.setTitle("Keluar?");
                    bd.setMessage("Yakin mau keluar game?");
                    bd.setPositiveButton("Ya", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            saveProgress();
                            ((Activity) ctx).finish();
                        }
                    });
                    bd.setNegativeButton("Batal", null);
                    bd.show();
                }
            });
        } catch (Exception e) {
        }
    }

    void showSettingDialog() {
        try {
            Activity act;
            act = (Activity) ctx;

            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    AlertDialog.Builder bd;
                    bd = new AlertDialog.Builder(ctx);
                    bd.setTitle("Setting");
                    bd.setMessage("Speed game: " + S.gameSpeed);
                    bd.setPositiveButton("Speed 1x", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            S.gameSpeed = 1.0f;
                        }
                    });
                    bd.setNeutralButton("Speed 2x", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            S.gameSpeed = 2.0f;
                        }
                    });
                    bd.setNegativeButton("Tutup", null);
                    bd.show();
                }
            });
        } catch (Exception e) {
        }
    }

    void showRestartDialog() {
        try {
            Activity act;
            act = (Activity) ctx;

            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    AlertDialog.Builder bd;
                    bd = new AlertDialog.Builder(ctx);
                    bd.setTitle("Restart?");
                    bd.setMessage("Ulang dari awal?");
                    bd.setPositiveButton("Ya", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            resetGame();
                        }
                    });
                    bd.setNegativeButton("Batal", null);
                    bd.show();
                }
            });
        } catch (Exception e) {
        }
    }

    void showGameOver() {
        try {
            Activity act;
            act = (Activity) ctx;

            act.runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    AlertDialog.Builder bd;
                    bd = new AlertDialog.Builder(ctx);
                    bd.setTitle("GAME OVER");
                    bd.setMessage("Kills: " + kills);
                    bd.setPositiveButton("Restart", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            resetGame();
                        }
                    });
                    bd.setNegativeButton("Keluar", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface d, int w) {
                            ((Activity) ctx).finish();
                        }
                    });
                    bd.show();
                }
            });
        } catch (Exception e) {
        }
    }
        // ============================================================
    // SOUND FX
    // ============================================================

    static class SoundFX {
        AudioTrack at;
        int sr = 8000;
        boolean ok = false;

        SoundFX() {
            try {
                int buf;
                buf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);

                at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf, AudioTrack.MODE_STREAM);
                at.play();
                ok = true;
            } catch (Exception e) {
                ok = false;
            }
        }

        void playTone(float freq, int durMs, int vol) {
            if (!ok) {
                return;
            }

            try {
                int n;
                n = (int) (sr * durMs / 1000f);

                short[] buf;
                buf = new short[n];

                for (int i = 0; i < n; i++) {
                    double t;
                    t = (double) i / sr;

                    double env;
                    env = 1.0 - (double) i / n;

                    buf[i] = (short) (Math.sin(2 * Math.PI * freq * t) * vol * env);
                }

                at.write(buf, 0, n);
            } catch (Exception e) {
            }
        }

        void playShoot() {
            playTone(900, 60, 3000);
        }

        void playCoin() {
            playTone(1200, 80, 2500);
        }

        void playKaboom() {
            if (!ok) {
                return;
            }

            try {
                int n;
                n = (int) (sr * 0.4f);

                short[] buf;
                buf = new short[n];

                for (int i = 0; i < n; i++) {
                    double env;
                    env = 1.0 - (double) i / n;

                    buf[i] = (short) ((Math.random() * 2 - 1) * 12000 * env);
                }

                at.write(buf, 0, n);
            } catch (Exception e) {
            }
        }

        void playMissile() {
            playTone(200, 300, 2500);
        }
    }

    SoundFX sfx = new SoundFX();

    // ============================================================
    // HIT TEST
    // ============================================================

    boolean hit(RectF r, float x, float y) {
        if (r == null) {
            return false;
        }

        return r.contains(x, y);
    }

    // ============================================================
    // TOUCH
    // ============================================================

    @Override
    public boolean onTouchEvent(MotionEvent e) {

        // KUNCI MATI - PAS SPLASH, TAP OPO AE DITOLAK
        // Iki nang baris paling atas, ben ora iso kelewat
        if (!splashDone) {
            if (System.currentTimeMillis() - splashStart > 7000) {
                splashDone = true;
                gameplayStartTime = System.currentTimeMillis() + 2000;
                invalidate();
            }

            return true;
        }

        lastInteract = System.currentTimeMillis();

        // Pinch zoom 2 jari
        if (e.getPointerCount() == 2 && e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float dx;
            dx = e.getX(0) - e.getX(1);

            float dy;
            dy = e.getY(0) - e.getY(1);

            float d;
            d = (float) Math.sqrt(dx * dx + dy * dy);

            if (lastDist > 0 && d > 0) {
                float scale;
                scale = d / lastDist;

                float nx;
                nx = getWidth() / 2 + (lastX - getWidth() / 2) * scale;

                float ny;
                ny = getHeight() / 2 + (lastY - getHeight() / 2) * scale;

                zoom = Math.max(0.6f, Math.min(2.5f, zoom * scale));
                offX = offX + (lastX - nx) * 0.5f;
                offY = offY + (lastY - ny) * 0.5f;
            }

            lastDist = d;
            lastX = (e.getX(0) + e.getX(1)) / 2;
            lastY = (e.getY(0) + e.getY(1)) / 2;
            isZooming = true;

            invalidate();
            return true;
        }

        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            pressDownTime = System.currentTimeMillis();

            if (e.getPointerCount() == 2) {
                lastDist = (float) Math.sqrt(Math.pow(e.getX(0) - e.getX(1), 2) + Math.pow(e.getY(0) - e.getY(1), 2));
                lastX = (e.getX(0) + e.getX(1)) / 2;
                lastY = (e.getY(0) + e.getY(1)) / 2;
            }

            return true;
        }

        if (e.getAction() == MotionEvent.ACTION_UP && !isZooming) {
            long now;
            now = System.currentTimeMillis();

            long pressDur;
            pressDur = now - pressDownTime;

            // REV BARU - TAP PLACEHOLDER KOSONG = ADD TOWER
            // Kapanpun, didahulukan, walau tombol ilang, walau durung Go Play
            // TAPI wis diblokir neng atas nek isih splash
            {
                float scX0;
                scX0 = (e.getX() - getWidth() / 2 - offX) / zoom + getWidth() / 2;

                float scY0;
                scY0 = (e.getY() - getHeight() / 2 - offY) / zoom + getHeight() / 2;

                float wx0;
                wx0 = scX0 / getWidth() * WORLD_W;

                float wy0;
                wy0 = scY0 / getHeight() * WORLD_H;

                for (int i = 0; i < 20; i++) {
                    float ddx;
                    ddx = wx0 - slots[i][0];

                    float ddy;
                    ddy = wy0 - slots[i][1];

                    if (Math.sqrt(ddx * ddx + ddy * ddy) < 5000) {
                        if (towers[i] == null) {
                            showBuildDialog(i);
                            return true;
                        }

                        break;
                    }
                }
            }

            if (!buttonsVisible) {
                if (hit(btnGoPlay, e.getX(), e.getY())) {
                    waitingForGoPlay = false;
                    gameplayStartTime = System.currentTimeMillis();
                    buttonsVisible = true;
                    lastInteract = System.currentTimeMillis();
                    invalidate();
                    return true;
                }

                if (hit(btnStats, e.getX(), e.getY())) {
                    statsVisible = !statsVisible;
                    invalidate();
                    return true;
                }

                if (pressDur >= 360) {
                    buttonsVisible = true;
                    lastInteract = System.currentTimeMillis();
                    invalidate();
                }

                return true;
            }

            if (hit(btnQuit, e.getX(), e.getY())) {
                showQuitDialog();
                return true;
            }

            if (hit(btnPause, e.getX(), e.getY())) {
                paused = !paused;
                invalidate();
                return true;
            }

            if (hit(btnSetting, e.getX(), e.getY())) {
                showSettingDialog();
                return true;
            }

            if (hit(btnRestart, e.getX(), e.getY())) {
                showRestartDialog();
                return true;
            }

            if (hit(btnStats, e.getX(), e.getY())) {
                statsVisible = !statsVisible;
                invalidate();
                return true;
            }

            if (waitingForGoPlay) {
                if (hit(btnGoPlay, e.getX(), e.getY())) {
                    waitingForGoPlay = false;
                    gameplayStartTime = System.currentTimeMillis();
                    buttonsVisible = true;
                    lastInteract = System.currentTimeMillis();
                    invalidate();
                }

                return true;
            }

            float scX;
            scX = (e.getX() - getWidth() / 2 - offX) / zoom + getWidth() / 2;

            float scY;
            scY = (e.getY() - getHeight() / 2 - offY) / zoom + getHeight() / 2;

            float wx;
            wx = scX / getWidth() * WORLD_W;

            float wy;
            wy = scY / getHeight() * WORLD_H;

            for (int i = 0; i < 20; i++) {
                float ddx;
                ddx = wx - slots[i][0];

                float ddy;
                ddy = wy - slots[i][1];

                if (Math.sqrt(ddx * ddx + ddy * ddy) < 5000) {
                    if (towers[i] == null) {
                        showBuildDialog(i);
                    } else {
                        showTowerDialog(i);
                    }

                    return true;
                }
            }

            return true;
        }

        if (e.getAction() == MotionEvent.ACTION_UP) {
            isZooming = false;
            lastDist = 0;
        }

        return true;
    }

    // ============================================================
    // SPAWN WAVE
    // ============================================================

    void spawnWave() {
        spawnedInWave = 0;
        cleverSpawnedInWave = 0;

        rollCleverTarget();
        rollSohidTarget();

        sohidSpawnTimer = 0;
        spawnTimer = 0;
    }

    // ============================================================
    // UPDATE
    // ============================================================

    void update(float dt, float speedMultiplier) {
        long now;
        now = System.currentTimeMillis();

        if (System.currentTimeMillis() - lastSave > 10000) {
            lastSave = System.currentTimeMillis();
            saveProgress();
        }

        // SPLASH DIDHISIKNO - ora boleh ketahan waitingForGoPlay
        if (!splashDone) {
            if (now - splashStart > 7000) {
                splashDone = true;
                gameplayStartTime = now + 2000;
            }

            return;
        }

        if (waitingForGoPlay) {
            return;
        }

        if (paused) {
            return;
        }

        if (gameOver || victory) {
            return;
        }

        if (now < gameplayStartTime) {
            return;
        }

        if (now - lastInteract > 4500) {
            buttonsVisible = false;
        } else {
            buttonsVisible = true;
        }

        // Spawn musuh biasa
        if (spawnedInWave < S.enemyPerWave) {
            spawnTimer = spawnTimer + dt;

            if (spawnTimer > 1.0f) {
                spawnTimer = 0;

                Enemy en;
                en = new Enemy();

                en.dist = -1000 - spawnedInWave * 2000;

                if (cleverSpawnedInWave < cleverTargetInWave) {
                    en.speedMult = 1.0f;
                    cleverSpawnedInWave++;
                } else {
                    en.speedMult = 1.0f;
                }

                en.speedFactor = 0.95f + rnd.nextFloat() * 0.2f;
                en.targetLane = (rnd.nextFloat() - 0.5f) * 4000;
                en.curvePhase = rnd.nextFloat() * 6.28f;
                en.maxHp = S.basicHp();
                en.hp = en.maxHp;
                en.phase = rnd.nextFloat() * 6.28f;
                en.wobbleAmp = 800 + rnd.nextFloat() * 1200;
                en.hasBomb = false;

                if (rnd.nextFloat() < 0.25f) {
                    en.isDrone = true;
                    en.droneState = 0;
                    en.droneTimer = System.currentTimeMillis() + 1500 + rnd.nextInt(3000);
                    en.sideLane = (rnd.nextBoolean() ? 1 : -1) * (6000 + rnd.nextFloat() * 4000);
                    en.smoothLane = en.sideLane * 0.3f;
                    en.maxHp = S.basicHp() * 0.7f;
                    en.hp = en.maxHp;
                }

                enemies.add(en);
                spawnedInWave++;
            }
        }

        // Spawn Sohid
        if (sohidSpawnedInWave < sohidTargetInWave) {
            sohidSpawnTimer = sohidSpawnTimer + dt;

            if (sohidSpawnTimer > 1.8f) {
                sohidSpawnTimer = 0;
                enemies.add(makeSohid());
                sohidSpawnedInWave++;
            }
        }

        // Gerak musuh
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy en;
            en = enemies.get(i);

            if (en.dead) {
                if (en.isSohid) {
                    makeBoom(en.sx, en.sy);
                } else {
                    float[] pp;
                    pp = posEnemy(en);
                    makeBoom(pp[0], pp[1]);
                }

                enemies.remove(i);
                continue;
            }

            if (en.isSohid) {
                en.sx = en.sx + (float) Math.cos(en.angle) * S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * dt * speedMultiplier;
                en.sy = en.sy + (float) Math.sin(en.angle) * S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * dt * speedMultiplier;
                en.distToNextTurn = en.distToNextTurn - S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * dt * speedMultiplier;

                if (en.distToNextTurn <= 0 && en.turnsLeft > 0) {
                    en.turnsLeft--;
                    en.distToNextTurn = 9000 + rnd.nextFloat() * 9000;

                    float curDeg;
                    curDeg = (float) Math.toDegrees(en.angle);

                    if (en.sx < WORLD_W * 0.3f) {
                        curDeg = curDeg + 30 + rnd.nextFloat() * 40;
                    } else if (en.sx > WORLD_W * 0.7f) {
                        curDeg = curDeg - 30 - rnd.nextFloat() * 40;
                    } else {
                        curDeg = curDeg + (rnd.nextBoolean() ? 1 : -1) * (20 + rnd.nextFloat() * 30);
                    }

                    en.angle = (float) Math.toRadians(curDeg);
                }

                if (en.sx > WORLD_W + 5000 || en.sy < -5000 || en.sy > WORLD_H + 5000 || en.sx < -5000) {
                    en.dead = true;
                    escaped++;
                    lives--;
                }

                if (en.isWaiting) {
                    if (System.currentTimeMillis() > en.waitTimer) {
                        en.isWaiting = false;
                    }

                    continue;
                }

                continue;
            }

            en.dist = en.dist + S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * en.speedMult * dt * speedMultiplier;

            if (en.isDrone) {
                if (en.droneState == 0) {
                    en.smoothLane = en.smoothLane + (en.targetLane - en.smoothLane) * 0.03f;

                    if (System.currentTimeMillis() > en.droneTimer) {
                        en.droneState = 1;
                        en.droneTimer = System.currentTimeMillis() + 800 + rnd.nextInt(1500);
                        en.hasBomb = true;
                    }
                } else if (en.droneState == 1) {
                    float[] pp;
                    pp = posEnemy(en);

                    int targetTower;
                    targetTower = -1;

                    float bestD;
                    bestD = 99999999f;

                    for (int ti = 0; ti < 20; ti++) {
                        if (towers[ti] == null) {
                            continue;
                        }

                        float dx;
                        dx = slots[ti][0] - pp[0];

                        float dy;
                        dy = slots[ti][1] - pp[1];

                        float d;
                        d = dx * dx + dy * dy;

                        if (d < bestD) {
                            bestD = d;
                            targetTower = ti;
                        }
                    }

                    if (targetTower != -1 && bestD < 12000 * 12000) {
                        CBomb cb;
                        cb = new CBomb();

                        cb.x = pp[0];
                        cb.y = pp[1];
                        cb.towerIdx = targetTower;
                        cb.tx = slots[targetTower][0];
                        cb.ty = slots[targetTower][1];
                        cb.speed = 8000;
                        cb.dmg = S.enemyBulletDamage() * 2;

                        cBombs.add(cb);

                        en.hasBomb = false;
                        en.droneState = 2;
                        en.droneTimer = System.currentTimeMillis() + 2000 + rnd.nextInt(3000);
                    } else {
                        en.droneState = 0;
                        en.droneTimer = System.currentTimeMillis() + 1500 + rnd.nextInt(2500);
                    }
                } else if (en.droneState == 2) {
                    if (System.currentTimeMillis() > en.droneTimer) {
                        en.droneState = 0;
                        en.droneTimer = System.currentTimeMillis() + 1500 + rnd.nextInt(3000);
                        en.targetLane = (rnd.nextFloat() - 0.5f) * 4000;
                    }
                }
            }

            if (en.dist > pathTotalLength() + 2000) {
                en.dead = true;
                escaped++;
                lives--;

                if (lives <= 0) {
                    gameOver = true;
                    showGameOver();
                }
            }
        }

        // Tower nembak
        for (int ti = 0; ti < 20; ti++) {
            Tower tw;
            tw = towers[ti];

            if (tw == null) {
                continue;
            }

            if (now - tw.lastShot < 1000 / (tw.fireRate * S.towerFiringRate)) {
                continue;
            }

            Enemy best;
            best = null;

            float bestD;
            bestD = 99999999f;

            for (Enemy en : enemies) {
                if (en.dead) {
                    continue;
                }

                float[] pp;
                pp = posEnemy(en);

                float dx;
                dx = pp[0] - slots[ti][0];

                float dy;
                dy = slots[ti][1] - slots[ti][1];
                dy = pp[1] - slots[ti][1];

                float d;
                d = dx * dx + dy * dy;

                if (d < bestD && d < tw.range * tw.range) {
                    bestD = d;
                    best = en;
                }
            }

            if (best == null) {
                continue;
            }

            tw.lastShot = now;

            float[] tp;
            tp = posEnemy(best);

            if (tw.type == 0) {
                for (int k = 0; k < 3; k++) {
                    Bullet b;
                    b = new Bullet();

                    b.x = slots[ti][0];
                    b.y = slots[ti][1];

                    float ang;
                    ang = (float) Math.atan2(tp[1] - slots[ti][1], tp[0] - slots[ti][0]) + (k - 1) * 0.12f;

                    b.vx = (float) Math.cos(ang) * 12000;
                    b.vy = (float) Math.sin(ang) * 12000;
                    b.life = S.mgBulletLife();
                    b.type = 0;
                    b.target = best;
                    b.dmg = tw.damage;
                    b.age = 0;
                    b.angle = ang;

                    bullets.add(b);
                }

                sfx.playShoot();
            } else if (tw.type == 1) {
                Beam bm;
                bm = new Beam();

                bm.x1 = slots[ti][0];
                bm.y1 = slots[ti][1];
                bm.x2 = tp[0];
                bm.y2 = tp[1];
                bm.born = now;
                bm.target = best;
                bm.dmgPerTick = tw.damage;
                bm.nextTick = now;
                bm.endTime = now + (long) (S.laserZapLife() * 1000);
                bm.towerIdx = ti;

                beams.add(bm);
                sfx.playShoot();
            } else {
                for (int k = 0; k < 2; k++) {
                    Bullet b;
                    b = new Bullet();

                    b.x = slots[ti][0];
                    b.y = slots[ti][1];
                    b.vx = 0;
                    b.vy = 0;
                    b.life = S.missileEndurance;
                    b.type = 2;
                    b.target = best;
                    b.dmg = tw.damage;
                    b.age = 0;
                    b.delay = k * 0.15f;
                    b.loiterIdx = k % 3;
                    b.angle = (float) Math.atan2(tp[1] - slots[ti][1], tp[0] - slots[ti][0]);

                    bullets.add(b);
                }

                sfx.playMissile();
            }
        }

        // Gerak bullet
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b;
            b = bullets.get(i);

            b.age = b.age + dt * speedMultiplier;

            if (b.delay > 0) {
                b.delay = b.delay - dt * speedMultiplier;
                continue;
            }

            if (b.age > b.life) {
                bullets.remove(i);
                continue;
            }

            if (b.type == 0) {
                b.x = b.x + b.vx * dt * speedMultiplier;
                b.y = b.y + b.vy * dt * speedMultiplier;

                for (Enemy en : enemies) {
                    if (en.dead) {
                        continue;
                    }

                    float[] pp;
                    pp = posEnemy(en);

                    float dx;
                    dx = pp[0] - b.x;

                    float dy;
                    dy = pp[1] - b.y;

                    if (dx * dx + dy * dy < 1800 * 1800) {
                        damageEnemy(en, b.dmg);
                        bullets.remove(i);
                        break;
                    }
                }
            } else if (b.type == 2) {
                if (b.target == null || b.target.dead) {
                    b.target = findNewTargetForMissile(b);

                    if (b.target == null) {
                        float[] lp;
                        lp = loiterPoint(b.loiterIdx);

                        float dx;
                        dx = lp[0] - b.x;

                        float dy;
                        dy = lp[1] - b.y;

                        float d;
                        d = (float) Math.sqrt(dx * dx + dy * dy);

                        if (d < 1500) {
                            float ang2;
                            ang2 = (float) Math.atan2(dy, dx) + 0.05f;

                            b.vx = (float) Math.cos(ang2) * S.missileMaxSpeed * 60;
                            b.vy = (float) Math.sin(ang2) * S.missileMaxSpeed * 60;
                        } else {
                            b.vx = dx / d * S.missileMaxSpeed * 60;
                            b.vy = dy / d * S.missileMaxSpeed * 60;
                        }

                        b.x = b.x + b.vx * dt * speedMultiplier;
                        b.y = b.y + b.vy * dt * speedMultiplier;

                        continue;
                    }
                }

                float[] tp2;
                tp2 = posEnemy(b.target);

                float dx2;
                dx2 = tp2[0] - b.x;

                float dy2;
                dy2 = tp2[1] - b.y;

                float d2;
                d2 = (float) Math.sqrt(dx2 * dx2 + dy2 * dy2);

                if (d2 < 2000) {
                    damageEnemy(b.target, b.dmg);
                    makeBoom(b.x, b.y);
                    bullets.remove(i);
                    continue;
                }

                float desired;
                desired = (float) Math.atan2(dy2, dx2);

                float diff;
                diff = desired - b.angle;

                while (diff > Math.PI) {
                    diff = diff - 2 * (float) Math.PI;
                }

                while (diff < -Math.PI) {
                    diff = diff + 2 * (float) Math.PI;
                }

                float turn;
                turn = 2.5f * dt * speedMultiplier;

                if (diff > turn) {
                    diff = turn;
                }

                if (diff < -turn) {
                    diff = -turn;
                }

                b.angle = b.angle + diff;

                float spd;
                spd = S.missileMaxSpeed * 60 * Math.min(1f, b.age * 2f + 0.2f);

                b.vx = (float) Math.cos(b.angle) * spd;
                b.vy = (float) Math.sin(b.angle) * spd;

                b.x = b.x + b.vx * dt * speedMultiplier;
                b.y = b.y + b.vy * dt * speedMultiplier;
            }
        }
                // Beam laser
        for (int i = beams.size() - 1; i >= 0; i--) {
            Beam bm;
            bm = beams.get(i);

            if (now > bm.endTime) {
                beams.remove(i);
                continue;
            }

            if (bm.target == null) {
                beams.remove(i);
                continue;
            }

            if (bm.target.dead) {
                beams.remove(i);
                continue;
            }

            if (now >= bm.nextTick) {
                bm.nextTick = now + 100;

                damageEnemy(bm.target, bm.dmgPerTick * 0.2f);

                float[] tp;
                tp = posEnemy(bm.target);

                bm.x2 = tp[0];
                bm.y2 = tp[1];
            }
        }

        // Boom ledakan
        for (int i = booms.size() - 1; i >= 0; i--) {
            Boom bo;
            bo = booms.get(i);

            if (now - bo.born > 500) {
                booms.remove(i);
            }
        }

        // CBomb drone
        for (int i = cBombs.size() - 1; i >= 0; i--) {
            CBomb cb;
            cb = cBombs.get(i);

            float dx;
            dx = cb.tx - cb.x;

            float dy;
            dy = cb.ty - cb.y;

            float d;
            d = (float) Math.sqrt(dx * dx + dy * dy);

            if (d < 1500) {
                Tower tw;
                tw = null;

                if (cb.towerIdx >= 0 && cb.towerIdx < 20) {
                    tw = towers[cb.towerIdx];
                }

                if (tw != null) {
                    towers[cb.towerIdx] = null;
                    makeBoom(cb.tx, cb.ty);
                    Toast.makeText(ctx, "Tower hancur!", Toast.LENGTH_SHORT).show();
                }

                cBombs.remove(i);
                continue;
            }

            cb.x = cb.x + dx / d * cb.speed * dt * speedMultiplier;
            cb.y = cb.y + dy / d * cb.speed * dt * speedMultiplier;
        }

        // EBullet musuh (cadangan)
        for (int i = ebullets.size() - 1; i >= 0; i--) {
            EBullet eb;
            eb = ebullets.get(i);

            eb.age = eb.age + dt * speedMultiplier;

            if (eb.age > eb.life) {
                ebullets.remove(i);
                continue;
            }

            eb.x = eb.x + eb.vx * dt * speedMultiplier;
            eb.y = eb.y + eb.vy * dt * speedMultiplier;
        }

        // Cek wave rampung
        if (spawnedInWave >= S.enemyPerWave) {
            if (enemies.size() == 0) {
                if (wave >= 10) {
                    victory = true;
                    saveProgress();
                } else {
                    wave = wave + 1;
                    gold = gold + 100;
                    spawnWave();
                    saveProgress();
                }
            }
        }

        // Cek game over
        if (lives <= 0) {
            if (!gameOver) {
                gameOver = true;
                showGameOver();
            }
        }
    }

    // ============================================================
    // DRAW - HELPER
    // ============================================================

    void drawText(Canvas c, String s, float x, float y, float size, int col) {
        textPaint.setTextSize(size);
        textPaint.setColor(col);
        textPaint.setTextAlign(Paint.Align.LEFT);
        c.drawText(s, x, y, textPaint);
    }

    void drawTextCenter(Canvas c, String s, float x, float y, float size, int col) {
        textPaint.setTextSize(size);
        textPaint.setColor(col);
        textPaint.setTextAlign(Paint.Align.CENTER);
        c.drawText(s, x, y, textPaint);
    }

    void drawButton(Canvas c, RectF r, String label, int bg, int txt) {
        if (r == null) {
            return;
        }

        paint.setColor(bg);
        paint.setStyle(Paint.Style.FILL);
        c.drawRoundRect(r, 24, 24, paint);

        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        c.drawRoundRect(r, 24, 24, paint);

        drawTextCenter(c, label, r.centerX(), r.centerY() + 14, 38, txt);
    }

    // ============================================================
    // ON DRAW - TANPA + TOWER
    // ============================================================

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);

        // Pengaman splash: walau update() macet, splash tetep ilang dewe 7 detik
        if (!splashDone) {
            if (System.currentTimeMillis() - splashStart > 7000) {
                splashDone = true;
                gameplayStartTime = System.currentTimeMillis() + 2000;
            }
        }

        int W;
        W = getWidth();

        int H;
        H = getHeight();

        // SPLASH GARUDA
        if (!splashDone) {
            paint.setColor(Color.parseColor("#0B1D3A"));
            paint.setStyle(Paint.Style.FILL);
            c.drawRect(0, 0, W, H, paint);

            drawTextCenter(c, "GARUDA", W / 2, H / 2 - 80, 110, Color.WHITE);
            drawTextCenter(c, "TOWER DEFENSE", W / 2, H / 2 + 20, 52, Color.YELLOW);
            drawTextCenter(c, "Memuat...", W / 2, H / 2 + 120, 38, Color.LTGRAY);

            return;
        }

        // BACKGROUND MAP
        paint.setColor(Color.parseColor("#1A3A1A"));
        paint.setStyle(Paint.Style.FILL);
        c.drawRect(0, 0, W, H, paint);

        c.save();
        c.translate(W / 2 + offX, H / 2 + offY);
        c.scale(zoom, zoom);
        c.translate(-W / 2, -H / 2);

        // Jalan / Path
        paint.setColor(Color.parseColor("#8B6F47"));
        paint.setStyle(Paint.Style.FILL);

        float pw;
        pw = W * 0.08f;

        // Path horizontal atas
        c.drawRect(0, H * 0.18f, W * 0.8f, H * 0.18f + pw, paint);

        // Path vertikal
        c.drawRect(W * 0.4f - pw / 2, H * 0.18f, W * 0.4f + pw / 2, H * 0.6f, paint);

        // Path horizontal tengah
        c.drawRect(W * 0.4f, H * 0.6f - pw / 2, W, H * 0.6f + pw / 2, paint);

        // Path vertikal bawah
        c.drawRect(W * 0.8f - pw / 2, H * 0.6f, W * 0.8f + pw / 2, H * 0.9f, paint);

        // Slot placeholder + Tower
        for (int i = 0; i < 20; i++) {
            float sx;
            sx = slots[i][0] / WORLD_W * W;

            float sy;
            sy = slots[i][1] / WORLD_H * H;

            Tower tw;
            tw = towers[i];

            if (tw == null) {
                // Placeholder kosong - TANPA tulisan + TOWER
                // Diketuk langsung ADD TOWER, ora perlu tombol
                paint.setColor(Color.parseColor("#2E5A2E"));
                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(sx, sy, 55, paint);

                paint.setColor(Color.parseColor("#7FFF7F"));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3);
                c.drawCircle(sx, sy, 55, paint);
            } else {
                // Gambar tower
                if (tw.type == 0) {
                    paint.setColor(Color.YELLOW);
                }

                if (tw.type == 1) {
                    paint.setColor(Color.CYAN);
                }

                if (tw.type == 2) {
                    paint.setColor(Color.MAGENTA);
                }

                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(sx, sy, 60, paint);

                paint.setColor(Color.WHITE);
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(3);
                c.drawCircle(sx, sy, 60, paint);

                // Range tipis
                paint.setColor(Color.argb(30, 255, 255, 255));
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(2);

                float rr;
                rr = tw.range / WORLD_W * W;
                c.drawCircle(sx, sy, rr, paint);

                drawTextCenter(c, "LV" + tw.level, sx, sy + 12, 30, Color.BLACK);
            }
        }

        // Musuh
        for (Enemy en : enemies) {
            if (en.dead) {
                continue;
            }

            float[] pp;
            pp = posEnemy(en);

            float ex;
            ex = pp[0] / WORLD_W * W;

            float ey;
            ey = pp[1] / WORLD_H * H;

            if (en.isSohid) {
                paint.setColor(Color.RED);
            } else if (en.isDrone) {
                paint.setColor(Color.parseColor("#FF8800"));
            } else {
                paint.setColor(Color.parseColor("#FF4444"));
            }

            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(ex, ey, 42, paint);

            // HP bar
            float hpRatio;
            hpRatio = en.hp / en.maxHp;

            if (hpRatio < 0) {
                hpRatio = 0;
            }

            if (hpRatio > 1) {
                hpRatio = 1;
            }

            paint.setColor(Color.DKGRAY);
            c.drawRect(ex - 45, ey - 65, ex + 45, ey - 52, paint);

            paint.setColor(Color.GREEN);
            c.drawRect(ex - 45, ey - 65, ex - 45 + 90 * hpRatio, ey - 52, paint);
        }

        // Bullet
        for (Bullet b : bullets) {
            float bx;
            bx = b.x / WORLD_W * W;

            float by;
            by = b.y / WORLD_H * H;

            if (b.type == 0) {
                paint.setColor(Color.YELLOW);
                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(bx, by, 10, paint);
            }

            if (b.type == 2) {
                paint.setColor(Color.WHITE);
                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(bx, by, 14, paint);
            }
        }
        
                // ============================================================
        // BEAM LASER
        // ============================================================

        for (int i = beams.size() - 1; i >= 0; i--) {
            Beam bm;
            bm = beams.get(i);

            if (now > bm.endTime) {
                beams.remove(i);
                continue;
            }

            if (bm.target == null) {
                continue;
            }

            if (bm.target.dead) {
                continue;
            }

            float[] tp;
            tp = posEnemy(bm.target);

            bm.x2 = tp[0];
            bm.y2 = tp[1];

            if (now >= bm.nextTick) {
                bm.nextTick = now + 100;
                damageEnemy(bm.target, bm.dmgPerTick);
            }
        }

        // ============================================================
        // BOOM
        // ============================================================

        for (int i = booms.size() - 1; i >= 0; i--) {
            Boom b;
            b = booms.get(i);

            long age;
            age = now - b.born;

            if (age > 500) {
                booms.remove(i);
            }
        }

        // ============================================================
        // CBOMB DRONE
        // ============================================================

        for (int i = cBombs.size() - 1; i >= 0; i--) {
            CBomb cb;
            cb = cBombs.get(i);

            float dx;
            dx = cb.tx - cb.x;

            float dy;
            dy = cb.ty - cb.y;

            float d;
            d = (float) Math.sqrt(dx * dx + dy * dy);

            if (d < 1500) {
                Tower tw;
                tw = null;

                if (cb.towerIdx >= 0 && cb.towerIdx < 20) {
                    tw = towers[cb.towerIdx];
                }

                if (tw != null) {
                    towers[cb.towerIdx] = null;
                    makeBoom(cb.tx, cb.ty);
                    Toast.makeText(ctx, "Tower hancur!", Toast.LENGTH_SHORT).show();
                }

                cBombs.remove(i);
                continue;
            }

            float vx;
            vx = dx / d * cb.speed;

            float vy;
            vy = dy / d * cb.speed;

            cb.x = cb.x + vx * dt * speedMultiplier;
            cb.y = cb.y + vy * dt * speedMultiplier;
        }

        // ============================================================
        // EBULLET MUSUH
        // ============================================================

        for (int i = ebullets.size() - 1; i >= 0; i--) {
            EBullet eb;
            eb = ebullets.get(i);

            eb.age = eb.age + dt * speedMultiplier;

            if (eb.age > eb.life) {
                ebullets.remove(i);
                continue;
            }

            eb.x = eb.x + eb.vx * dt * speedMultiplier;
            eb.y = eb.y + eb.vy * dt * speedMultiplier;
        }

        // ============================================================
        // CEK WAVE SELESAI
        // ============================================================

        boolean allDead;
        allDead = true;

        for (Enemy en : enemies) {
            if (!en.dead) {
                allDead = false;
                break;
            }
        }

        if (spawnedInWave >= S.enemyPerWave) {
            if (sohidSpawnedInWave >= sohidTargetInWave) {
                if (allDead) {
                    if (enemies.size() == 0) {
                        wave = wave + 1;
                        gold = gold + 100;

                        if (wave > 10) {
                            victory = true;
                            saveProgress();
                        } else {
                            S.enemyPerWave = S.enemyPerWave + 2;
                            spawnWave();
                            saveProgress();
                        }
                    }
                }
            }
        }

        if (lives <= 0) {
            if (!gameOver) {
                gameOver = true;
                showGameOver();
            }
        }
    }

    // ============================================================
    // ONDRAW - TANPA + TOWER
    // ============================================================

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);

        // Pengaman splash: walau update() macet, splash tetep ilang 7 detik
        if (!splashDone && System.currentTimeMillis() - splashStart > 7000) {
            splashDone = true;
            gameplayStartTime = System.currentTimeMillis() + 2000;
        }

        int W;
        W = getWidth();

        int H;
        H = getHeight();

        // Splash GARUDA
        if (!splashDone) {
            c.drawColor(Color.BLACK);

            paint.setColor(Color.YELLOW);
            paint.setTextSize(90);
            paint.setTextAlign(Paint.Align.CENTER);

            c.drawText("GARUDA", W / 2, H / 2 - 100, paint);
            c.drawText("TOWER DEFENSE", W / 2, H / 2 + 20, paint);

            paint.setTextSize(42);
            c.drawText("Loading...", W / 2, H / 2 + 120, paint);

            return;
        }

        // Background map
        c.drawColor(Color.rgb(30, 80, 30));

        c.save();
        c.translate(getWidth() / 2 + offX, getHeight() / 2 + offY);
        c.scale(zoom, zoom);
        c.translate(-getWidth() / 2, -getHeight() / 2);

        // Gambar jalan
        paint.setColor(Color.rgb(120, 90, 50));
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(8000);

        Path path;
        path = new Path();

        float[] p0;
        p0 = pathPoint(0);

        float sx0;
        sx0 = p0[0] / WORLD_W * W;

        float sy0;
        sy0 = p0[1] / WORLD_H * H;

        path.moveTo(sx0, sy0);

        for (float dd = 0; dd < pathTotalLength(); dd = dd + 5000) {
            float[] pp;
            pp = pathPoint(dd);

            float xx;
            xx = pp[0] / WORLD_W * W;

            float yy;
            yy = pp[1] / WORLD_H * H;

            path.lineTo(xx, yy);
        }

        c.drawPath(path, paint);

        // Gambar slot + tower
        for (int i = 0; i < 20; i++) {
            float px;
            px = slots[i][0] / WORLD_W * W;

            float py;
            py = slots[i][1] / WORLD_H * H;

            Tower tw;
            tw = towers[i];

            if (tw == null) {
                // Placeholder kosong - TANPA TULISAN + TOWER
                paint.setStyle(Paint.Style.STROKE);
                paint.setColor(Color.WHITE);
                paint.setStrokeWidth(3);
                c.drawCircle(px, py, 90, paint);

                paint.setStyle(Paint.Style.FILL);
                paint.setColor(Color.argb(60, 255, 255, 255));
                c.drawCircle(px, py, 90, paint);
            } else {
                // Tower isi
                if (tw.type == 0) {
                    paint.setColor(Color.GRAY);
                }

                if (tw.type == 1) {
                    paint.setColor(Color.CYAN);
                }

                if (tw.type == 2) {
                    paint.setColor(Color.RED);
                }

                paint.setStyle(Paint.Style.FILL);
                c.drawCircle(px, py, 110, paint);

                paint.setColor(Color.WHITE);
                paint.setTextSize(40);
                paint.setTextAlign(Paint.Align.CENTER);
                c.drawText("LV" + tw.level, px, py + 15, paint);
            }
        }

        // Gambar musuh
        for (Enemy en : enemies) {
            if (en.dead) {
                continue;
            }

            float[] pp;
            pp = posEnemy(en);

            float ex;
            ex = pp[0] / WORLD_W * W;

            float ey;
            ey = pp[1] / WORLD_H * H;

            if (en.isSohid) {
                paint.setColor(Color.MAGENTA);
            } else if (en.isDrone) {
                paint.setColor(Color.YELLOW);
            } else {
                paint.setColor(Color.BLACK);
            }

            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(ex, ey, 80, paint);

            // HP bar
            float hpRatio;
            hpRatio = en.hp / en.maxHp;

            if (hpRatio < 0) {
                hpRatio = 0;
            }

            paint.setColor(Color.RED);
            c.drawRect(ex - 80, ey - 120, ex + 80, ey - 100, paint);

            paint.setColor(Color.GREEN);
            c.drawRect(ex - 80, ey - 120, ex - 80 + 160 * hpRatio, ey - 100, paint);
        }

        // Gambar bullet
        paint.setStyle(Paint.Style.FILL);

        for (Bullet b : bullets) {
            float bx;
            bx = b.x / WORLD_W * W;

            float by;
            by = b.y / WORLD_H * H;

            if (b.type == 2) {
                paint.setColor(Color.RED);
                c.drawCircle(bx, by, 30, paint);
            } else {
                paint.setColor(Color.YELLOW);
                c.drawCircle(bx, by, 18, paint);
            }
        }

        // Gambar beam
        for (Beam bm : beams) {
            float x1;
            x1 = bm.x1 / WORLD_W * W;

            float y1;
            y1 = bm.y1 / WORLD_H * H;

            float x2;
            x2 = bm.x2 / WORLD_W * W;

            float y2;
            y2 = bm.y2 / WORLD_H * H;

            paint.setColor(Color.CYAN);
            paint.setStrokeWidth(10);
            paint.setStyle(Paint.Style.STROKE);
            c.drawLine(x1, y1, x2, y2, paint);
        }

        // Gambar boom
        for (Boom b : booms) {
            float bx;
            bx = b.x / WORLD_W * W;

            float by;
            by = b.y / WORLD_H * H;

            long age;
            age = System.currentTimeMillis() - b.born;

            float rr;
            rr = 50 + age * 0.5f;

            paint.setColor(Color.argb(150, 255, 150, 0));
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(bx, by, rr, paint);
        }

        // Gambar cBomb
        for (CBomb cb : cBombs) {
            float bx;
            bx = cb.x / WORLD_W * W;

            float by;
            by = cb.y / WORLD_H * H;

            paint.setColor(Color.BLACK);
            paint.setStyle(Paint.Style.FILL);
            c.drawCircle(bx, by, 40, paint);
        }

        c.restore();

        // ============================================================
        // HUD ATAS
        // ============================================================

        paint.setColor(Color.argb(180, 0, 0, 0));
        paint.setStyle(Paint.Style.FILL);
        c.drawRect(0, 0, W, 170, paint);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(42);
        textPaint.setTextAlign(Paint.Align.LEFT);

        c.drawText("Gold: " + gold, 20, 60, textPaint);
        c.drawText("Lives: " + lives, 20, 120, textPaint);
        c.drawText("Wave: " + wave, W / 2 - 100, 60, textPaint);
        c.drawText("Kills: " + kills, W / 2 - 100, 120, textPaint);

        // Tombol atas - MUNCUL / ILANG
        if (buttonsVisible) {
            float bw;
            bw = 180;

            float bh;
            bh = 90;

            float gap;
            gap = 10;

            float startX;
            startX = W - (bw + gap) * 4 - 20;

            float yy;
            yy = 190;

            btnQuit.set(startX, yy, startX + bw, yy + bh);
            drawButton(c, btnQuit, "Quit", Color.RED);

            btnPause.set(startX + (bw + gap) * 1, yy, startX + (bw + gap) * 1 + bw, yy + bh);
            drawButton(c, btnPause, paused ? "Play" : "Pause", Color.GRAY);

            btnSetting.set(startX + (bw + gap) * 2, yy, startX + (bw + gap) * 2 + bw, yy + bh);
            drawButton(c, btnSetting, "Set", Color.BLUE);

            btnRestart.set(startX + (bw + gap) * 3, yy, startX + (bw + gap) * 3 + bw, yy + bh);
            drawButton(c, btnRestart, "Restart", Color.rgb(255, 150, 0));
        }

        // Tombol Stats
        btnStats.set(20, H - 200, 220, H - 110);
        drawButton(c, btnStats, "Stats", Color.DKGRAY);

        if (statsVisible) {
            paint.setColor(Color.argb(220, 0, 0, 0));
            paint.setStyle(Paint.Style.FILL);
            c.drawRect(W / 2 - 400, H / 2 - 300, W / 2 + 400, H / 2 + 300, paint);

            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(48);

            c.drawText("STATS", W / 2, H / 2 - 200, textPaint);
            c.drawText("Total Kills: " + totalKills, W / 2, H / 2 - 100, textPaint);
            c.drawText("Escaped: " + escaped, W / 2, H / 2, textPaint);
            c.drawText("Wave: " + wave, W / 2, H / 2 + 100, textPaint);
        }

        // Tombol Go Play
        if (waitingForGoPlay) {
            btnGoPlay.set(W / 2 - 250, H - 300, W / 2 + 250, H - 180);
            drawButton(c, btnGoPlay, "GO PLAY!", Color.GREEN);
        }

        // Pause overlay
        if (paused) {
            paint.setColor(Color.argb(150, 0, 0, 0));
            paint.setStyle(Paint.Style.FILL);
            c.drawRect(0, 0, W, H, paint);

            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(80);
            c.drawText("PAUSED", W / 2, H / 2, textPaint);
        }

        // Game Over overlay
        if (gameOver) {
            paint.setColor(Color.argb(180, 0, 0, 0));
            paint.setStyle(Paint.Style.FILL);
            c.drawRect(0, 0, W, H, paint);

            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(80);
            c.drawText("GAME OVER", W / 2, H / 2, textPaint);
        }

        // Victory overlay
        if (victory) {
            paint.setColor(Color.argb(180, 0, 100, 0));
            paint.setStyle(Paint.Style.FILL);
            c.drawRect(0, 0, W, H, paint);

            textPaint.setTextAlign(Paint.Align.CENTER);
            textPaint.setTextSize(80);
            c.drawText("VICTORY!", W / 2, H / 2, textPaint);
        }
    }

    // ============================================================
    // DRAW BUTTON HELPER
    // ============================================================

    void drawButton(Canvas c, RectF r, String txt, int col) {
        if (r == null) {
            return;
        }

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(col);
        c.drawRoundRect(r, 20, 20, paint);

        paint.setColor(Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(3);
        c.drawRoundRect(r, 20, 20, paint);

        textPaint.setColor(Color.WHITE);
        textPaint.setTextSize(38);
        textPaint.setTextAlign(Paint.Align.CENTER);

        float cx;
        cx = r.centerX();

        float cy;
        cy = r.centerY() + 14;

        c.drawText(txt, cx, cy, textPaint);
    }
}
        
