package com.example.towdef;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.AudioTrack;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Random;

public class GameView extends View {

    public static final String VERSION = "Garuda v199";

    public static class S {
        public static int towerHealth = 1000;
        public static int bulletDamage = 500;
        public static int basicTowerPrice = 1000;
        public static float gameSpeed = 1.0f;
        public static float missileEndurance = 14.3f;
        public static int playerInitialCoin = 12000;
        public static float detectionRange = 16500;
        public static float missileMaxSpeed = 200;
        public static float enemyWalkingSpeed = 210;
        public static int enemyBaselineStrength = 600;
        public static float towerFiringRate = 1.3f;
        public static int enemyPerWave = 20;
        public static int waveAmount = 3;
        public static float mgDamage() { return bulletDamage * 0.09f; }
        public static float laserDamage() { return bulletDamage * 0.43f; }
        public static float missileDamage() { return bulletDamage * 0.83f; }
        public static float mgCost() { return basicTowerPrice * 0.25f; }
        public static float laserCost() { return basicTowerPrice * 0.75f; }
        public static float missileCost() { return basicTowerPrice * 1.26f; }
        public static float mgRange() { return detectionRange * 0.80f; }
        public static float laserRange() { return detectionRange * 0.95f; }
        public static float missileRange() { return detectionRange * 0.75f; }
        public static float mgHp() { return towerHealth * 1.20f; }
        public static float laserHp() { return towerHealth * 1.00f; }
        public static float missileHp() { return towerHealth * 1.00f; }
        public static float mgRate() { return towerFiringRate * 1.27f; }
        public static float laserRate() { return towerFiringRate * 0.83f; }
        public static float missileRate() { return towerFiringRate * 0.86f; }
        public static float mgBulletLife() { return missileEndurance * 0.70f; }
        public static float laserZapLife() { return missileEndurance * 0.09f; }
        public static float enemyBulletLife() { return missileEndurance * 0.24f; }
        public static float enemyBulletDamage() { return bulletDamage * 0.03f; }
        public static float basicHp() { return towerHealth * 0.32f; }
        public static float cleverHp() { return towerHealth * 0.65f; }
        public static float sohidHp() { return towerHealth * 0.40f; }
        public static void resetToDefaults() {
            towerHealth = 1000; bulletDamage = 500; basicTowerPrice = 1000;
            gameSpeed = 1.0f; missileEndurance = 14.3f; playerInitialCoin = 12000;
            detectionRange = 16500; missileMaxSpeed = 200; enemyWalkingSpeed = 210;
            enemyBaselineStrength = 600; towerFiringRate = 1.3f; enemyPerWave = 20; waveAmount = 3;
        }
    }

    static class SoundFX {
        long lastMissile = 0, lastMG = 0, lastLaser = 0, lastKaboom = 0, lastCoin = 0;
        Random rnd = new Random();
        void tone(int type, float vol, int f1, int f2, int ms, float attack) {
            new Thread(() -> {
                try {
                    int sr = 22050, n = sr * ms / 1000;
                    short[] buf = new short[n];
                    for (int i = 0; i < n; i++) {
                        float t = (float) i / n;
                        float f = f1 + (f2 - f1) * t * t;
                        float phase = 2f * (float) Math.PI * f * i / sr;
                        float v;
                        if (type == 0) v = (float) Math.sin(phase);
                        else if (type == 1) v = (float) Math.tanh(Math.sin(phase) * 2.5f);
                        else v = (phase % (2 * Math.PI) < Math.PI) ? 1 : -1;
                        float env = t < attack ? t / attack : 1f - (t - attack) / (1f - attack);
                        if (env < 0) env = 0;
                        buf[i] = (short) (v * 15000 * vol * env);
                    }
                    AudioTrack at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf.length * 2, AudioTrack.MODE_STATIC);
                    at.write(buf, 0, buf.length); at.play(); Thread.sleep(ms + 20); at.release();
                } catch (Exception e) {}
            }).start();
        }
        void noise(float vol, int ms, int lowpass) {
            new Thread(() -> {
                try {
                    int sr = 22050, n = sr * ms / 1000;
                    short[] buf = new short[n];
                    float last = 0;
                    for (int i = 0; i < n; i++) {
                        float t = (float) i / n;
                        float white = rnd.nextFloat() * 2 - 1;
                        last = last + (white - last) * (lowpass / 1000f);
                        float decay = (1f - t) * (1f - t);
                        buf[i] = (short) (last * 18000 * vol * decay);
                    }
                    AudioTrack at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf.length * 2, AudioTrack.MODE_STATIC);
                    at.write(buf, 0, buf.length); at.play(); Thread.sleep(ms + 20); at.release();
                } catch (Exception e) {}
            }).start();
        }
        void playKaboom() {
            long now = System.currentTimeMillis();
            if (now - lastKaboom < 150) return;
            lastKaboom = now;
            tone(0, 0.9f, 90, 28, 450, 0.02f);
            noise(0.7f, 350, 250);
        }
        void playLaser() {
            long now = System.currentTimeMillis();
            if (now - lastLaser < 90) return; lastLaser = now;
            int start = 1500 + rnd.nextInt(400);
            tone(1, 0.4f, start, 180, 160, 0.05f);
            tone(0, 0.2f, start * 2, 300, 80, 0.02f);
        }
        void playMG() {
            long now = System.currentTimeMillis();
            if (now - lastMG < 80) return; lastMG = now;
            for (int s = 0; s < 3; s++) {
                final int delay = s * 45;
                new Thread(() -> {
                    try { Thread.sleep(delay); } catch (Exception e) {}
                    noise(0.45f, 60, 900);
                    tone(0, 0.25f, 180 + rnd.nextInt(60), 70, 60, 0.01f);
                }).start();
            }
        }
        void playMissile() {
            long now = System.currentTimeMillis();
            if (now - lastMissile < 900) return; lastMissile = now;
            noise(0.69f, 120, 1200);
            tone(0, 1.07f, 65, 42, 850, 0.02f);
            tone(1, 0.32f, 110, 75, 700, 0.05f);
            noise(0.48f, 800, 350);
        }
        void playBuild() { tone(1, 0.4f, 220, 110, 130, 0.02f); noise(0.3f, 80, 700); }
        void playUpgrade() { tone(0, 0.4f, 520, 520, 100, 0.05f); tone(0, 0.4f, 780, 780, 140, 0.05f); }
        void playSell() { tone(0, 0.4f, 900, 1400, 120, 0.05f); }
        void playCoin() {
            long now = System.currentTimeMillis();
            if (now - lastCoin < 250) return; lastCoin = now;
            tone(0, 0.25f, 1300 + rnd.nextInt(200), 1700, 90, 0.02f);
        }
        void playWave() { tone(1, 0.5f, 400, 800, 350, 0.1f); tone(1, 0.5f, 800, 1200, 350, 0.1f); }
        void playSohid() { tone(1, 0.45f, 1800, 2400, 400, 0.05f); tone(1, 0.3f, 900, 1400, 400, 0.05f); }
        void playLeak() { tone(0, 0.7f, 250, 60, 500, 0.02f); noise(0.3f, 300, 200); }
        void playClick() { tone(0, 0.25f, 800, 600, 50, 0.01f); }
        void playBomb() { tone(0, 0.6f, 300, 80, 400, 0.05f); noise(0.4f, 300, 400); }
        void playVictory() {
            int[] notes = {523, 659, 784, 1046};
            for (int i = 0; i < notes.length; i++) {
                final int f = notes[i]; final int d = i * 180;
                new Thread(() -> { try { Thread.sleep(d); } catch (Exception e) {} tone(0, 0.5f, f, f, 250, 0.05f); tone(1, 0.2f, f*2, f*2, 200, 0.05f); }).start();
            }
        }
        void playGameOver() {
            int[] notes = {400, 300, 200, 100};
            for (int i = 0; i < notes.length; i++) {
                final int f = notes[i]; final int d = i * 220;
                new Thread(() -> { try { Thread.sleep(d); } catch (Exception e) {} tone(0, 0.6f, f, f - 50, 300, 0.05f); }).start();
            }
        }
    }
    SoundFX sfx = new SoundFX();

    // SPLASH V4 - 0-1.7 fade in, 1.7-6.3 hold, 6.3-7.0 fade out, +2.0 wait
    long splashStart = 0;
    boolean splashDone = false;
    long gameplayStartTime = 0;

    float WORLD_W = 100000, WORLD_H = 40000;
    Bitmap[] maps = new Bitmap[4];
    Bitmap[][] towerIcons = new Bitmap[3][3];
    int mapId = 0;
    int lastMapId = -1;
    Random rnd = new Random();
    float zoom = 1.0f, offX = 0, offY = 0, lastDist = 0, lastX = 0, lastY = 0;
    boolean isZooming = false;
    long lastTapTime = 0;
    boolean paused = false;
    boolean gameOver = false;
    boolean gameOverShown = false;
    boolean victory = false;
    boolean victoryShown = false;
    int coin = S.playerInitialCoin;
    int wave = 1;
    int spawnedInWave = 0;
    int cleverSpawnedInWave = 0;
    int cleverTargetInWave = 5;
    int enemiesKilled = 0;
    int lives = 20;
    int escaped = 0;
    long lastInteract = System.currentTimeMillis();
    boolean buttonsVisible = true;
    long pressDownTime = 0;
    long lastSave = 0;
    Context ctxRef;
    int sohidTargetInWave = 5;
    int sohidSpawnedInWave = 0;
    float sohidSpawnTimer = 0;

    static class Enemy {
        float dist; float hp; float maxHp; boolean dead; float phase; float wobbleAmp;
        boolean isDrone = false; int droneState = 0; long droneTimer = 0; float sideLane = 0;
        float smoothLane = 0; float targetLane = 0; float curvePhase = 0;
        boolean hasBomb = false; long bombTimer = 0;
        boolean isSohid = false;
        float sx, sy; float angle; float speedMult;
        int turnsLeft; float distToNextTurn;
        float sohidAngleDeg;
        float speedFactor = 1f;
        long shootTimer = 0;
        float dodgeOffset = 0;
        int bombsLeft = 2;
        long waitTimer = 0;
        boolean isWaiting = false;
    }
    ArrayList<Enemy> enemies = new ArrayList<>();
    float spawnTimer = 0;
    static class Tower { int type; int level; float value; float damage; float range; long lastShot; float hp; float maxHp; float fireRate; }
    Tower[] towers = new Tower[20];
    static class Bullet { float x, y, vx, vy; float life; int type; Enemy target; float age; float angle; boolean ambush = false; float dmg = 0; float delay = 0; float speedFactor = 1f; }
    ArrayList<Bullet> bullets = new ArrayList<>();
    static class Beam { float x1, y1, x2, y2; long born; Enemy target; float dmgPerTick; long nextTick; long endTime; int towerIdx; }
    ArrayList<Beam> beams = new ArrayList<>();
    static class Boom { float x, y; long born; ArrayList<float[]> parts = new ArrayList<>(); ArrayList<float[]> bubbles = new ArrayList<>(); }
    ArrayList<Boom> booms = new ArrayList<>();
    static class CBomb { float x, y; int towerIdx; float tx, ty; float speed; float dmg; }
    ArrayList<CBomb> cBombs = new ArrayList<>();
    static class EBullet { float x, y, vx, vy; float life; float dmg; int towerIdx; }
    ArrayList<EBullet> ebullets = new ArrayList<>();

    float[][] slots = new float[20][2];
    Paint p = new Paint();
    float[][][] paths = {
        {{-2000,20000},{11000,20000},{17000,14000},{22000,11000},{28000,14000},{22000,20000},{17000,24000},{25000,27000},{39000,24000},{48000,20000},{54000,14000},{61000,11000},{67000,14000},{61000,20000},{55000,24000},{64000,27000},{79000,24000},{92000,20000},{102000,20000}},
        {{-2000,26000},{11000,26000},{21000,20000},{31000,14000},{42000,14000},{49000,19000},{42000,26000},{49000,31000},{63000,31000},{78000,24000},{88000,17000},{102000,17000}},
        {{-2000,9300},{14000,9300},{21000,18000},{11000,24000},{22000,31000},{39000,31000},{49000,22000},{39000,14000},{56000,11000},{68000,18000},{59000,28000},{73000,32000},{92000,32000},{102000,32000}},
        {{-2000,20000},{14000,20000},{25000,12000},{42000,9300},{59000,12000},{66000,20000},{59000,28000},{42000,31000},{31000,26000},{39000,19000},{50000,18000},{56000,21000},{50000,25000},{42000,24000},{49000,20000},{78000,20000},{102000,20000}}
    };

    public GameView(Context c) {
        super(c);
        ctxRef = c;
        p.setAntiAlias(true);
        splashStart = System.currentTimeMillis();
        splashDone = false;
        gameplayStartTime = splashStart + 7000 + 2000;
        loadSettings();
        try {
            maps[0] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map1);
            maps[1] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map2);
            maps[2] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map3);
            maps[3] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map4);
        } catch (Exception e) { }
        try {
            towerIcons[0][0] = loadIcon(c, "mg_0");
            towerIcons[0][1] = loadIcon(c, "mg_1");
            towerIcons[0][2] = loadIcon(c, "mg_2");
            towerIcons[1][0] = loadIcon(c, "laser_0");
            towerIcons[1][1] = loadIcon(c, "laser_1");
            towerIcons[1][2] = loadIcon(c, "laser_2");
            towerIcons[2][0] = loadIcon(c, "missile_0");
            towerIcons[2][1] = loadIcon(c, "missile_1");
            towerIcons[2][2] = loadIcon(c, "missile_2");
        } catch (Exception e) { }
        pickNewMap();
        if (!loadProgress()) { }
    }

    void saveSettings() {
        try {
            SharedPreferences sp = ctxRef.getSharedPreferences("garudha_settings", Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = sp.edit();
            ed.putInt("towerHealth", S.towerHealth);
            ed.putInt("bulletDamage", S.bulletDamage);
            ed.putInt("basicTowerPrice", S.basicTowerPrice);
            ed.putFloat("gameSpeed", S.gameSpeed);
            ed.putFloat("missileEndurance", S.missileEndurance);
            ed.putInt("playerInitialCoin", S.playerInitialCoin);
            ed.putFloat("detectionRange", S.detectionRange);
            ed.putFloat("missileMaxSpeed", S.missileMaxSpeed);
            ed.putFloat("enemyWalkingSpeed", S.enemyWalkingSpeed);
            ed.putFloat("towerFiringRate", S.towerFiringRate);
            ed.putInt("enemyPerWave", S.enemyPerWave);
            ed.putInt("waveAmount", S.waveAmount);
            ed.putInt("lastMapId", lastMapId);
            ed.apply();
        } catch (Exception e) { }
    }
    void loadSettings() {
        try {
            SharedPreferences sp = ctxRef.getSharedPreferences("garudha_settings", Context.MODE_PRIVATE);
            if (!sp.contains("towerHealth")) return;
            S.towerHealth = sp.getInt("towerHealth", 1000);
            S.bulletDamage = sp.getInt("bulletDamage", 500);
            S.basicTowerPrice = sp.getInt("basicTowerPrice", 1000);
            S.gameSpeed = sp.getFloat("gameSpeed", 1.0f);
            S.missileEndurance = sp.getFloat("missileEndurance", 14.3f);
            S.playerInitialCoin = sp.getInt("playerInitialCoin", 12000);
            S.detectionRange = sp.getFloat("detectionRange", 16500);
            S.missileMaxSpeed = sp.getFloat("missileMaxSpeed", 200);
            S.enemyWalkingSpeed = sp.getFloat("enemyWalkingSpeed", 210);
            S.towerFiringRate = sp.getFloat("towerFiringRate", 1.3f);
            S.enemyPerWave = sp.getInt("enemyPerWave", 20);
            S.waveAmount = sp.getInt("waveAmount", 3);
            lastMapId = sp.getInt("lastMapId", -1);
        } catch (Exception e) { }
    }
    void resetAllSettingsAndGame() {
        S.resetToDefaults();
        saveSettings();
        pickNewMapExcludeLast();
    }
    void pickNewMapExcludeLast() {
        int old = mapId;
        int nm = old;
        int tries = 0;
        while (nm == old && tries < 20) { nm = rnd.nextInt(4); tries++; }
        lastMapId = old;
        mapId = nm;
        randomizeSlots();
        rollCleverTarget();
        rollSohidTarget();
        enemies.clear(); bullets.clear(); beams.clear(); booms.clear(); cBombs.clear(); ebullets.clear();
        for (int i = 0; i < 20; i++) towers[i] = null;
        coin = S.playerInitialCoin; wave = 1; spawnedInWave = 0; enemiesKilled = 0; spawnTimer = 0;
        lives = 20; escaped = 0; gameOver = false; gameOverShown = false;
        victory = false; victoryShown = false;
        zoom = 1.0f; offX = 0; offY = 0; paused = false;
        lastInteract = System.currentTimeMillis(); buttonsVisible = true;
        clearSave(); saveSettings();
        invalidate();
    }

    void randomizeSlots() {
        Random r = new Random(System.currentTimeMillis() + rnd.nextInt(100000));
        int placed = 0;
        int tries = 0;
        while (placed < 20 && tries < 5000) {
            tries++;
            float x = 6000 + r.nextFloat() * (WORLD_W - 12000);
            float y = 5000 + r.nextFloat() * (WORLD_H - 10000);
            boolean ok = true;
            for (int i = 0; i < placed; i++) {
                float dx = x - slots[i][0], dy = y - slots[i][1];
                if (Math.sqrt(dx * dx + dy * dy) < 9500) { ok = false; break; }
            }
            if (!ok) continue;
            float minDistToPath = 999999;
            float[][] path = paths[mapId];
            for (int i = 0; i < path.length - 1; i++) {
                float px = path[i][0], py = path[i][1];
                float qx = path[i + 1][0], qy = path[i + 1][1];
                float segLen = (float) Math.sqrt((qx - px) * (qx - px) + (qy - py) * (qy - py));
                if (segLen == 0) continue;
                float t = ((x - px) * (qx - px) + (y - py) * (qy - py)) / (segLen * segLen);
                if (t < 0) t = 0; if (t > 1) t = 1;
                float cx = px + (qx - px) * t, cy = py + (qy - py) * t;
                float d = (float) Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy));
                if (d < minDistToPath) minDistToPath = d;
            }
            if (minDistToPath < 2800) continue;
            slots[placed][0] = x; slots[placed][1] = y;
            placed++;
        }
        if (placed < 20) {
            int idx = placed;
            for (int gy = 0; gy < 4 && idx < 20; gy++) {
                for (int gx = 0; gx < 5 && idx < 20; gx++) {
                    slots[idx][0] = 12000 + gx * 19000;
                    slots[idx][1] = 7000 + gy * 8500;
                    idx++;
                }
            }
        }
    }

    void rollCleverTarget() { cleverTargetInWave = 3 + rnd.nextInt(9); cleverSpawnedInWave = 0; }
    void rollSohidTarget() { sohidTargetInWave = 3 + rnd.nextInt(5); sohidSpawnedInWave = 0; sohidSpawnTimer = 1.0f; }
    float pickSohidAngle() {
        float[] base = {0, 15, 25, 37, 43};
        float b = base[rnd.nextInt(base.length)];
        float jitter = rnd.nextFloat() * 6f;
        float sign = rnd.nextBoolean() ? 1 : -1;
        if (b == 0) return (rnd.nextFloat() - 0.5f) * 10f;
        return sign * (b + jitter);
    }
    Enemy makeSohid() {
        Enemy en = new Enemy();
        en.isSohid = true;
        en.sx = -3000;
        en.sy = 6000 + rnd.nextFloat() * (WORLD_H - 12000);
        en.sohidAngleDeg = pickSohidAngle();
        en.angle = (float) Math.toRadians(en.sohidAngleDeg);
        en.speedMult = 1.0f;
        // SOHID V2: Speed 195% - 310% dari drone max speed di SETTING
        en.speedFactor = 1.95f + rnd.nextFloat() * (3.10f - 1.95f);
        en.turnsLeft = 3 + rnd.nextInt(5);
        en.distToNextTurn = 9000 + rnd.nextFloat() * 9000;
        en.maxHp = S.sohidHp();
        en.hp = en.maxHp;
        en.phase = rnd.nextFloat() * 6.28f;
        en.waitTimer = System.currentTimeMillis() + 1500 + rnd.nextInt(2500);
        return en;
    }
    Enemy findNewTargetForMissile(Bullet b) {
        Enemy best = null; float bestD = 99999999f;
        for (Enemy en : enemies) {
            if (en.dead) continue;
            float[] pos = posEnemy(en);
            float dx = pos[0] - b.x, dy = pos[1] - b.y;
            float d = dx * dx + dy * dy;
            if (d < bestD) { bestD = d; best = en; }
        }
        return best;
    }
    float[] enemyVelocity(Enemy en) {
        if (en.isSohid) {
            float spd = S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor;
            return new float[]{ (float) Math.cos(en.angle) * spd, (float) Math.sin(en.angle) * spd };
        }
        float[] p1 = posOnPath(Math.max(0, en.dist));
        float[] p2 = posOnPath(Math.max(0, en.dist + 2000));
        float dx = p2[0] - p1[0], dy = p2[1] - p1[1];
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1) return new float[]{0, 0};
        float spd = S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor;
        return new float[]{ dx / len * spd, dy / len * spd };
    }
    float upgradeBonusFor(int towerLevel) {
        if (towerLevel == 1) return 0.27f;
        if (towerLevel == 2) return 0.37f;
        return 0.45f;
    }
    float upgradeCostMultFor(int towerLevel) {
        if (towerLevel == 1) return 1.37f;
        if (towerLevel == 2) return 1.37f;
        return 1.35f;
    }
    void saveProgress() {
        try {
            SharedPreferences sp = ctxRef.getSharedPreferences("garudha_save", Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = sp.edit();
            ed.putBoolean("hasSave", true);
            ed.putInt("mapId", mapId); ed.putInt("coin", coin); ed.putInt("wave", wave);
            ed.putInt("spawnedInWave", spawnedInWave);
            ed.putInt("cleverSpawned", cleverSpawnedInWave);
            ed.putInt("cleverTarget", cleverTargetInWave);
            ed.putInt("sohidSpawned", sohidSpawnedInWave);
            ed.putInt("sohidTarget", sohidTargetInWave);
            ed.putInt("kills", enemiesKilled); ed.putInt("lives", lives); ed.putInt("escaped", escaped);
            ed.putBoolean("gameOver", gameOver);
            ed.putBoolean("victory", victory);
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 20; i++) {
                if (towers[i] == null) sb.append("x,");
                else sb.append(towers[i].type).append(":").append(towers[i].level).append(":").append((int) towers[i].value).append(":").append((int) towers[i].damage).append(":").append((int) towers[i].range).append(":").append((int) towers[i].hp).append(":").append(towers[i].fireRate).append(",");
            }
            ed.putString("towers", sb.toString());
            StringBuilder sb2 = new StringBuilder();
            for (int i = 0; i < 20; i++) sb2.append((int) slots[i][0]).append(":").append((int) slots[i][1]).append(",");
            ed.putString("slots", sb2.toString());
            ed.apply();
            saveSettings();
        } catch (Exception e) { }
    }
    public void saveProgressPublic() { saveProgress(); }
    boolean loadProgress() {
        try {
            SharedPreferences sp = ctxRef.getSharedPreferences("garudha_save", Context.MODE_PRIVATE);
            if (!sp.getBoolean("hasSave", false)) return false;
            if (sp.getBoolean("gameOver", false)) return false;
            if (sp.getBoolean("victory", false)) return false;
            mapId = sp.getInt("mapId", 0);
            coin = sp.getInt("coin", S.playerInitialCoin);
            wave = sp.getInt("wave", 1);
            spawnedInWave = sp.getInt("spawnedInWave", 0);
            cleverSpawnedInWave = sp.getInt("cleverSpawned", 0);
            cleverTargetInWave = sp.getInt("cleverTarget", 5);
            sohidSpawnedInWave = sp.getInt("sohidSpawned", 0);
            sohidTargetInWave = sp.getInt("sohidTarget", 5);
            enemiesKilled = sp.getInt("kills", 0);
            lives = sp.getInt("lives", 20);
            escaped = sp.getInt("escaped", 0);
            String ts = sp.getString("towers", "");
            if (!ts.isEmpty()) {
                String[] arr = ts.split(",");
                for (int i = 0; i < 20 && i < arr.length; i++) {
                    if (arr[i].equals("x")) { towers[i] = null; continue; }
                    String[] d = arr[i].split(":");
                    if (d.length >= 5) {
                        Tower tw = new Tower();
                        tw.type = Integer.parseInt(d[0]); tw.level = Integer.parseInt(d[1]);
                        tw.value = Float.parseFloat(d[2]); tw.damage = Float.parseFloat(d[3]); tw.range = Float.parseFloat(d[4]);
                        tw.maxHp = S.towerHealth; tw.hp = d.length >= 6 ? Float.parseFloat(d[5]) : S.towerHealth;
                        tw.fireRate = d.length >= 7 ? Float.parseFloat(d[6]) : S.towerFiringRate;
                        if (tw.type == 0) tw.maxHp = S.mgHp(); else if (tw.type == 1) tw.maxHp = S.laserHp(); else tw.maxHp = S.missileHp();
                        towers[i] = tw;
                    }
                }
            }
            String ss = sp.getString("slots", "");
            if (!ss.isEmpty()) {
                String[] arr = ss.split(",");
                for (int i = 0; i < 20 && i < arr.length; i++) {
                    String[] d = arr[i].split(":");
                    if (d.length >= 2) { slots[i][0] = Float.parseFloat(d[0]); slots[i][1] = Float.parseFloat(d[1]); }
                }
            }
            return true;
        } catch (Exception e) { return false; }
    }
    void clearSave() {
        try { ctxRef.getSharedPreferences("garudha_save", Context.MODE_PRIVATE).edit().clear().apply(); } catch (Exception e) { }
    }
    @Override protected void onDetachedFromWindow() { saveProgress(); super.onDetachedFromWindow(); }
    Bitmap loadIcon(Context c, String name) {
        try {
            int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
            if (id == 0) return null;
            return BitmapFactory.decodeResource(c.getResources(), id);
        } catch (Exception e) { return null; }
    }
    float priceFor(int type) { if (type == 0) return S.mgCost(); if (type == 1) return S.laserCost(); return S.missileCost(); }
    float damageFor(int type) { if (type == 0) return S.mgDamage(); if (type == 1) return S.laserDamage(); return S.missileDamage(); }
    float rangeFor(int type) { if (type == 0) return S.mgRange(); if (type == 1) return S.laserRange(); return S.missileRange(); }
    float hpFor(int type) { if (type == 0) return S.mgHp(); if (type == 1) return S.laserHp(); return S.missileHp(); }
    float rateFor(int type) { if (type == 0) return S.mgRate(); if (type == 1) return S.laserRate(); return S.missileRate(); }
    String towerName(int type) { if (type == 0) return "INTERCEPTOR - MACHINE GUN"; if (type == 1) return "INTERCEPTOR - LASER"; return "INTERCEPTOR - MISSILE DRONE"; }
    int towerColor(int type) { if (type == 0) return Color.rgb(255, 180, 0); if (type == 1) return Color.rgb(150, 255, 0); return Color.rgb(180, 80, 255); }
    public void pickNewMap() {
        int old = mapId;
        int nm = old;
        int tries = 0;
        while (nm == old && tries < 20) { nm = rnd.nextInt(4); tries++; }
        lastMapId = old;
        mapId = nm;
        randomizeSlots();
        rollCleverTarget();
        rollSohidTarget();
        enemies.clear(); bullets.clear(); beams.clear(); booms.clear(); cBombs.clear(); ebullets.clear();
        for (int i = 0; i < 20; i++) towers[i] = null;
        coin = S.playerInitialCoin; wave = 1; spawnedInWave = 0; enemiesKilled = 0; spawnTimer = 0;
        lives = 20; escaped = 0; gameOver = false; gameOverShown = false;
        victory = false; victoryShown = false;
        zoom = 1.0f; offX = 0; offY = 0; paused = false;
        lastInteract = System.currentTimeMillis(); buttonsVisible = true;
        clearSave();
    }
    public void restartGame() { pickNewMapExcludeLast(); invalidate(); }
    float sx(float wx) { return wx / WORLD_W * getWidth(); }
    float sy(float wy) { return wy / WORLD_H * getHeight(); }
    String mapName() { if (mapId == 0) return "SECTOR 1 - PANTAI"; if (mapId == 1) return "SECTOR 2 - PEDESAAN"; if (mapId == 2) return "SECTOR 3 - SALJU NATAL"; return "SECTOR 4 - JAKARTA"; }
    float[] posOnPath(float dist) {
        float[][] path = paths[mapId];
        float remain = dist;
        for (int i = 0; i < path.length - 1; i++) {
            float x1 = path[i][0], y1 = path[i][1];
            float x2 = path[i + 1][0], y2 = path[i + 1][1];
            float seg = (float) Math.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1));
            if (remain <= seg) {
                float t = seg == 0 ? 0 : remain / seg;
                return new float[]{ x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, x2 - x1, y2 - y1 };
            }
            remain -= seg;
        }
        float[] last = path[path.length - 1];
        return new float[]{ last[0], last[1], 1, 0 };
    }
    float[] posEnemy(Enemy en) {
        if (en.isSohid) return new float[]{ en.sx, en.sy };
        float[] base = posOnPath(Math.max(0, en.dist));
        float dx = base[2], dy = base[3];
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len == 0) len = 1;
        float nx = -dy / len, ny = dx / len;
        float wob = (float) Math.sin(en.dist * 0.00045f + en.phase) * en.wobbleAmp
                  + (float) Math.sin(en.dist * 0.0011f + en.phase * 2) * en.wobbleAmp * 0.4f;
        float extra = 0;
        if (en.isDrone) {
            float curve = (float) Math.sin(en.dist * 0.00012f + en.curvePhase) * 900f;
            extra = en.smoothLane + curve;
        } else {
            extra = en.dodgeOffset;
        }
        return new float[]{ base[0] + nx * (wob + extra), base[1] + ny * (wob + extra) };
    }
    float pathTotalLength() {
        float[][] path = paths[mapId];
        float total = 0;
        for (int i = 0; i < path.length - 1; i++) {
            float dx = path[i + 1][0] - path[i][0];
            float dy = path[i + 1][1] - path[i][1];
            total += Math.sqrt(dx * dx + dy * dy);
        }
        return total;
    }
    void makeBoom(float wx, float wy) {
        if (booms.size() > 6) booms.remove(0);
        Boom b = new Boom();
        b.x = wx; b.y = wy; b.born = System.currentTimeMillis();
        for (int i = 0; i < 12; i++) {
            float ang = (float) (Math.random() * Math.PI * 2);
            float sp = 1200 + rnd.nextFloat() * 3800;
            int col;
            if (i < 5) col = Color.rgb(255, 220, 0);
            else if (i < 9) col = Color.rgb(255, 120, 0);
            else col = Color.rgb(150, 150, 150);
            b.parts.add(new float[]{ (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp, col, 800 + rnd.nextFloat() * 1400 });
        }
        for (int i = 0; i < 6; i++) {
            float ang = (float) (Math.random() * Math.PI * 2);
            float d = rnd.nextFloat() * 3200;
            b.bubbles.add(new float[]{ (float) Math.cos(ang) * d, (float) Math.sin(ang) * d, 600 + rnd.nextFloat() * 1400, rnd.nextFloat() * 6.28f });
        }
        booms.add(b);
        sfx.playKaboom();
    }
    void damageTower(int idx, float dmg) {
        if (idx < 0 || idx >= 20) return;
        Tower tw = towers[idx]; if (tw == null) return;
        tw.hp -= dmg;
        if (tw.hp <= 0) {
            tw.hp = 0;
            makeBoom(slots[idx][0], slots[idx][1]);
            towers[idx] = null;
            saveProgress();
        }
    }
    void damageEnemy(Enemy en, float dmg) {
        if (en.dead) return;
        en.hp -= dmg;
        if (en.hp <= 0) { en.dead = true; enemiesKilled++; coin += 20; sfx.playCoin(); float[] pp = posEnemy(en); makeBoom(pp[0], pp[1]); }
    }
    void showGameOver() {
        if (gameOverShown) return;
        gameOverShown = true;
        sfx.playGameOver();
        clearSave();
        new AlertDialog.Builder(getContext()).setTitle("MISSION FAILED").setMessage("20 drone musuh lolos! Pertahanan jebol.\nDrone dihancurkan: " + enemiesKilled + "\nMain lagi?")
            .setCancelable(false)
            .setPositiveButton("MAIN LAGI", (d, w) -> restartGame())
            .setNegativeButton("QUIT", (d, w) -> ((Activity) getContext()).finish()).show();
    }
    void showVictory() {
        if (victoryShown) return;
        victoryShown = true;
        sfx.playVictory();
        clearSave();
        String oldMap = mapName();
        new AlertDialog.Builder(getContext()).setTitle("VICTORY! GARUDA MENANG!").setMessage("Kabeh " + S.waveAmount + " wave kelar! " + S.enemyPerWave * S.waveAmount + " drone dirilis.\nDrone dihancurkan: " + enemiesKilled + "\nDrone lolos: " + escaped + "\nMap tadi: " + oldMap + "\n\nMain lagi map BARU (beda karo map tadi)?")
            .setCancelable(false)
            .setPositiveButton("MAIN LAGI - MAP BARU", (d, w) -> pickNewMapExcludeLast())
            .setNegativeButton("QUIT", (d, w) -> ((Activity) getContext()).finish()).show();
    }
    RectF btnQuit, btnPause, btnSetting, btnRestart;
    boolean hit(RectF r, float x, float y) { return r != null && x >= r.left && x <= r.right && y >= r.top && y <= r.bottom; }
    void showQuitDialog() {
        new AlertDialog.Builder(getContext()).setTitle("QUIT MISSION?").setMessage("Yakin keluar? Progress kesimpen otomatis, besok resume lagi.")
            .setPositiveButton("YES", (d, w) -> { saveProgress(); ((Activity) getContext()).finish(); })
            .setNegativeButton("NO", null).show();
    }
    void showRestartDialog() {
        new AlertDialog.Builder(getContext()).setTitle("RESTART MISSION?").setMessage("Yakin restart? Coin + interceptor balek awal. Posisi interceptor placeholder diacak lagi. Save lama dihapus. Map bakal BEDA karo map saiki.")
            .setPositiveButton("SURE", (d, w) -> restartGame())
            .setNegativeButton("CANCEL", null).show();
    }
    void showResetConfirm() {
        new AlertDialog.Builder(getContext()).setTitle("RESET SETTING + GAME?")
            .setMessage("RESET akan:\n1. Balekno kabeh SETTING neng default awal (Health 1000, Damage 500, Cost 1000, Speed 1.0, Missile 14.3, Coin 12000, Detection 16500, Missile Speed 200, Drone Speed 210)\n2. Restart game fresh, map anyar (bedo karo map terakhir)\n\nYakin?")
            .setPositiveButton("YES, RESET", (d, w) -> { resetAllSettingsAndGame(); Toast.makeText(getContext(), "RESET done! Setting default + Map baru", Toast.LENGTH_SHORT).show(); })
            .setNegativeButton("CANCEL", null).show();
    }
    void showSettingDialog() {
        Context ctx = getContext();
        android.widget.ScrollView scroll = new android.widget.ScrollView(ctx);
        LinearLayout lay = new LinearLayout(ctx);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(40, 20, 40, 20); scroll.addView(lay);
        EditText e1 = addField(lay, "Basic drone / interceptor health HP", String.valueOf(S.towerHealth));
        EditText e2 = addField(lay, "Basic drone / interceptor bullet damage HP", String.valueOf(S.bulletDamage));
        EditText e3 = addField(lay, "Interceptor standard cost (coins)", String.valueOf(S.basicTowerPrice));
        EditText e4 = addField(lay, "Game speed (1.0 normal, 1.5 faster, 0.5 slower)", String.valueOf(S.gameSpeed));
        EditText e5 = addField(lay, "Interceptor missile life (seconds)", String.valueOf(S.missileEndurance));
        EditText e6 = addField(lay, "Player initial coins", String.valueOf(S.playerInitialCoin));
        EditText e7 = addField(lay, "Interceptor towers / enemy drones detection range (units)", String.valueOf((int) S.detectionRange));
        EditText e8 = addField(lay, "Interceptor missile max speed (unit/sec)", String.valueOf((int) S.missileMaxSpeed));
        EditText e9 = addField(lay, "Drone max speed (units/sec)", String.valueOf((int) S.enemyWalkingSpeed));
        EditText e10 = addField(lay, "Default rate of fire", String.valueOf(S.towerFiringRate));
        EditText e11 = addField(lay, "Drones per wave", String.valueOf(S.enemyPerWave));
        EditText e12 = addField(lay, "Wave amount", String.valueOf(S.waveAmount));
        new AlertDialog.Builder(ctx).setTitle("SETTING - GARUDA YUDHA " + VERSION).setView(scroll)
            .setPositiveButton("SAVE", (d, w) -> {
                try {
                    S.towerHealth = Integer.parseInt(e1.getText().toString());
                    S.bulletDamage = Integer.parseInt(e2.getText().toString());
                    S.basicTowerPrice = Integer.parseInt(e3.getText().toString());
                    S.gameSpeed = Float.parseFloat(e4.getText().toString());
                    S.missileEndurance = Float.parseFloat(e5.getText().toString());
                    S.playerInitialCoin = Integer.parseInt(e6.getText().toString());
                    S.detectionRange = Float.parseFloat(e7.getText().toString());
                    S.missileMaxSpeed = Float.parseFloat(e8.getText().toString());
                    S.enemyWalkingSpeed = Float.parseFloat(e9.getText().toString());
                    S.towerFiringRate = Float.parseFloat(e10.getText().toString());
                    S.enemyPerWave = Integer.parseInt(e11.getText().toString());
                    S.waveAmount = Integer.parseInt(e12.getText().toString());
                    saveSettings();
                    Toast.makeText(ctx, "Setting disimpen! RESTART ben kepake.", Toast.LENGTH_SHORT).show();
                } catch (Exception ex) { Toast.makeText(ctx, "Input salah", Toast.LENGTH_SHORT).show(); }
            })
            .setNeutralButton("RESET", (d, w) -> { showResetConfirm(); })
            .setNegativeButton("CANCEL", null).show();
    }
    EditText addField(LinearLayout lay, String label, String val) {
        TextView t = new TextView(getContext()); t.setText(label); lay.addView(t);
        EditText e = new EditText(getContext()); e.setText(val);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        lay.addView(e); return e;
    }
    void showBuildDialog(int idx) {
        String[] items = {
            "MG - " + (int) S.mgCost() + " coin | Dmg " + (int) S.mgDamage() + "/bullet x3 | Range " + (int) S.mgRange() + " | HP " + (int) S.mgHp(),
            "LASER - " + (int) S.laserCost() + " coin | Dmg " + (int) S.laserDamage() + "/zap | Range " + (int) S.laserRange() + " | HP " + (int) S.laserHp(),
            "MISSILE - " + (int) S.missileCost() + " coin | Dmg " + (int) S.missileDamage() + "/missile x2 | Range " + (int) S.missileRange() + " | HP " + (int) S.missileHp()
        };
        new AlertDialog.Builder(getContext()).setTitle("Pilih Interceptor - Coin: " + coin).setItems(items, (d, which) -> {
            float price = priceFor(which);
            if (coin < price) { Toast.makeText(getContext(), "Coin kurang! Butuh " + (int) price, Toast.LENGTH_SHORT).show(); return; }
            coin -= price;
            Tower tw = new Tower();
            tw.type = which; tw.level = 1; tw.value = price; tw.damage = damageFor(which); tw.range = rangeFor(which); tw.lastShot = 0;
            tw.maxHp = hpFor(which); tw.hp = tw.maxHp; tw.fireRate = rateFor(which);
            towers[idx] = tw; sfx.playBuild(); sfx.playCoin(); saveProgress(); invalidate();
        }).setNegativeButton("CANCEL", null).show();
    }
    void showTowerDialog(int idx) {
        Tower tw = towers[idx]; if (tw == null) return;
        float sell = tw.value * 0.78f;
        boolean isMax = tw.level >= 4;
        float bonus = isMax ? 0 : upgradeBonusFor(tw.level);
        float costMult = isMax ? 0 : upgradeCostMultFor(tw.level);
        float up = isMax ? 0 : tw.value * costMult;
        String msg = towerName(tw.type) + " Lv." + tw.level + (isMax ? " (MAX)" : "") + "\nNilai: " + (int) tw.value + "\nDamage: " + (int) tw.damage + " | Range: " + (int) tw.range + " | Rate: " + String.format("%.2f", tw.fireRate) + " | HP: " + (int) tw.hp + "/" + (int) tw.maxHp
            + (isMax ? "\n\nWIS MAX - Ora iso upgrade meneh (3x upgrade kelar)"
            : "\n\nUPGRADE Lv." + tw.level + " -> Lv." + (tw.level + 1) + " cost: " + (int) up + " coin\n+ " + (int)(bonus*100) + "% Damage, Range, Rate of Fire")
            + "\nSELL dapat: " + (int) sell + " coin (78%)";
        AlertDialog.Builder b = new AlertDialog.Builder(getContext()).setTitle("Interceptor - Upgrade / Sell").setMessage(msg);
        if (!isMax) {
            b.setPositiveButton("UPGRADE (" + (int) up + ")", (d, w) -> {
                if (coin < up) { Toast.makeText(getContext(), "Coin kurang!", Toast.LENGTH_SHORT).show(); return; }
                float bon = upgradeBonusFor(tw.level);
                coin -= up; tw.value += up; tw.level++;
                tw.damage *= (1f + bon); tw.range *= (1f + bon); tw.fireRate *= (1f + bon);
                sfx.playUpgrade();
                Toast.makeText(getContext(), "Upgrade! Lv." + tw.level + " Dmg " + (int) tw.damage + " Range " + (int) tw.range + " Rate " + String.format("%.2f", tw.fireRate), Toast.LENGTH_SHORT).show();
                saveProgress(); invalidate();
            });
        }
        b.setNeutralButton("SELL (+" + (int) sell + ")", (d, w) -> { coin += (int) sell; towers[idx] = null; sfx.playSell(); sfx.playCoin(); Toast.makeText(getContext(), "Didol +" + (int) sell, Toast.LENGTH_SHORT).show(); saveProgress(); invalidate(); })
            .setNegativeButton("CANCEL", null).show();
    }
    @Override public boolean onTouchEvent(MotionEvent e) {
        if (!splashDone) return true;
        if (System.currentTimeMillis() < gameplayStartTime) return true;
        if (e.getAction() == MotionEvent.ACTION_DOWN) { pressDownTime = System.currentTimeMillis(); }
        lastInteract = System.currentTimeMillis();
        if (e.getPointerCount() == 2) {
            float dx = e.getX(0) - e.getX(1), dy = e.getY(0) - e.getY(1);
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (e.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) { lastDist = dist; isZooming = true; }
            else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && lastDist > 0) {
                zoom *= dist / lastDist;
                if (zoom < 1.0f) zoom = 1.0f;
                if (zoom > 4.0f) zoom = 4.0f;
                lastDist = dist;
                if (zoom == 1.0f) { offX = 0; offY = 0; }
                invalidate();
            }
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_DOWN) { lastX = e.getX(); lastY = e.getY(); isZooming = false; }
        if (e.getAction() == MotionEvent.ACTION_MOVE && !isZooming && zoom > 1.0f) {
            offX += e.getX() - lastX; offY += e.getY() - lastY; lastX = e.getX(); lastY = e.getY();
            float maxX = getWidth() * (zoom - 1) / 2, maxY = getHeight() * (zoom - 1) / 2;
            if (offX > maxX) offX = maxX; if (offX < -maxX) offX = -maxX;
            if (offY > maxY) offY = maxY; if (offY < -maxY) offY = -maxY;
            return true;
        }
        if (e.getAction() == MotionEvent.ACTION_UP && !isZooming) {
            long now = System.currentTimeMillis();
            long pressDur = now - pressDownTime;
            if (!buttonsVisible) {
                if (pressDur >= 360) {
                    buttonsVisible = true; lastInteract = now; invalidate();
                }
                return true;
            }
            if (e.getPointerCount() == 1) {
                float tx = e.getX(), ty = e.getY();
                if (buttonsVisible) {
                    if (hit(btnQuit, tx, ty)) { showQuitDialog(); return true; }
                    if (hit(btnPause, tx, ty)) { paused = !paused; sfx.playClick(); Toast.makeText(getContext(), paused ? "PAUSED" : "RESUMED", Toast.LENGTH_SHORT).show(); invalidate(); return true; }
                    if (hit(btnSetting, tx, ty)) { showSettingDialog(); return true; }
                    if (hit(btnRestart, tx, ty)) { showRestartDialog(); return true; }
                }
            }
            if (now - lastTapTime < 300) { zoom = 1.0f; offX = 0; offY = 0; lastTapTime = 0; invalidate(); return true; }
            lastTapTime = now;
            float scX = (e.getX() - getWidth() / 2 - offX) / zoom + getWidth() / 2;
            float scY = (e.getY() - getHeight() / 2 - offY) / zoom + getHeight() / 2;
            float wx = scX / getWidth() * WORLD_W, wy = scY / getHeight() * WORLD_H;
            for (int i = 0; i < 20; i++) {
                float ddx = wx - slots[i][0], ddy = wy - slots[i][1];
                if (Math.sqrt(ddx * ddx + ddy * ddy) < 5000) {
                    if (towers[i] == null) showBuildDialog(i); else showTowerDialog(i);
                    break;
                }
            }
            invalidate();
        }
        return true;
    }
    void drawButton(Canvas cv, RectF r, String txt, int col) {
        p.setAlpha(255);
        p.setColor(col); cv.drawRoundRect(r, 22, 22, p);
        p.setColor(Color.BLACK); p.setStrokeWidth(4); p.setStyle(Paint.Style.STROKE);
        cv.drawRoundRect(r, 22, 22, p); p.setStyle(Paint.Style.FILL);
        p.setColor(Color.WHITE); p.setTextSize(34); p.setFakeBoldText(true);
        float tw = p.measureText(txt);
        cv.drawText(txt, r.centerX() - tw / 2, r.centerY() + 12, p);
    }
    int countDrones() { int c = 0; for (Enemy en : enemies) if (!en.dead && en.isDrone) c++; return c; }
    int countSohid() { int c = 0; for (Enemy en : enemies) if (!en.dead && en.isSohid) c++; return c; }
    int countAlive() { int c = 0; for (Enemy en : enemies) if (!en.dead) c++; return c; }
    void drawHpBar(Canvas cv, float mx, float my, float r, float hpRatio) {
        float bwHP = 52;
        p.setAlpha(255); p.setStyle(Paint.Style.FILL);
        p.setColor(Color.BLACK); cv.drawRect(mx - bwHP / 2, my - r - 14, mx + bwHP / 2, my - r - 8, p);
        p.setColor(Color.GREEN);
        cv.drawRect(mx - bwHP / 2, my - r - 14, mx - bwHP / 2 + bwHP * hpRatio, my - r - 8, p);
    }
    void drawSplash(Canvas cv, int W, int H, long nowMs) {
        long elapsed = nowMs - splashStart;
        if (elapsed >= 7000) { splashDone = true; return; }
        int alpha;
        if (elapsed < 1700) alpha = (int)(elapsed / 1700f * 255);
        else if (elapsed < 6300) alpha = 255;
        else alpha = (int)((7000 - elapsed) / 700f * 255);
        if (alpha < 0) alpha = 0; if (alpha > 255) alpha = 255;
        p.setAlpha(255); p.setStyle(Paint.Style.FILL);
        p.setColor(Color.BLACK); cv.drawRect(0, 0, W, H, p);
        p.setAlpha(alpha);
        p.setColor(Color.rgb(255, 200, 0));
        p.setTextSize(92); p.setFakeBoldText(true);
        String t1 = "GARUDA";
        float w1 = p.measureText(t1);
        cv.drawText(t1, W / 2f - w1 / 2, H / 2f - 60, p);
        p.setColor(Color.WHITE);
        p.setTextSize(92);
        String t2 = "YUDHA";
        float w2 = p.measureText(t2);
        cv.drawText(t2, W / 2f - w2 / 2, H / 2f + 40, p);
        p.setColor(Color.rgb(255, 200, 0));
        p.setTextSize(38);
        String t3 = "DRONE WARS + " + VERSION + " - rofi indonesa";
        float w3 = p.measureText(t3);
        cv.drawText(t3, W / 2f - w3 / 2, H / 2f + 110, p);
        p.setColor(Color.rgb(180, 180, 180));
        p.setTextSize(30);
        String t4 = "BELA LANGIT NUSANTARA";
        float w4 = p.measureText(t4);
        cv.drawText(t4, W / 2f - w4 / 2, H / 2f + 160, p);
        p.setAlpha(255);
        p.setStyle(Paint.Style.FILL);
    }
    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        int W = getWidth(), H = getHeight();
        if (W == 0 || H == 0) return;
        long nowMs = System.currentTimeMillis();
        if (!splashDone) {
            drawSplash(cv, W, H, nowMs);
            postInvalidateDelayed(16);
            return;
        }
        if (nowMs < gameplayStartTime) {
            p.setAlpha(255); p.setStyle(Paint.Style.FILL);
            p.setColor(Color.BLACK); cv.drawRect(0, 0, W, H, p);
            postInvalidateDelayed(16);
            return;
        }
        if (buttonsVisible && nowMs - lastInteract > 4300) buttonsVisible = false;
        if (gameOver) { showGameOver(); }
        if (victory) { showVictory(); }
        if (nowMs - lastSave > 3000 && !gameOver && !victory) { lastSave = nowMs; saveProgress(); }
        if (!paused && !gameOver && !victory) {
            float dt = 0.016f * S.gameSpeed;
            spawnTimer += dt;
            if (spawnedInWave < S.enemyPerWave && spawnTimer > 0.8f && countAlive() < S.enemyPerWave + 7) {
                spawnTimer = 0;
                spawnedInWave++;
                Enemy en = new Enemy();
                en.dist = -1000 - countAlive() * 1500;
                int remainingSlots = S.enemyPerWave - spawnedInWave;
                int cleverStillNeeded = cleverTargetInWave - cleverSpawnedInWave;
                boolean wantDrone = false;
                if (cleverStillNeeded > 0) {
                    if (remainingSlots <= cleverStillNeeded) wantDrone = true;
                    else if (rnd.nextFloat() < 0.45f) wantDrone = true;
                }
                if (wantDrone) {
                    cleverSpawnedInWave++;
                    en.isDrone = true;
                    en.maxHp = S.cleverHp();
                    en.hp = en.maxHp;
                    en.speedFactor = 0.86f + rnd.nextFloat() * (2.10f - 0.86f);
                    en.sideLane = (rnd.nextBoolean() ? 1 : -1) * (2600 + rnd.nextFloat() * 1800);
                    en.smoothLane = en.sideLane; en.targetLane = en.sideLane;
                    en.curvePhase = rnd.nextFloat() * 6.28f;
                    en.hasBomb = true;
                    en.bombsLeft = 2;
                    en.bombTimer = nowMs + 2000 + rnd.nextInt(4000);
                    en.wobbleAmp = 1600 + rnd.nextFloat() * 1200;
                } else {
                    en.maxHp = S.basicHp(); en.hp = en.maxHp;
                    en.speedFactor = 0.76f + rnd.nextFloat() * (1.30f - 0.76f);
                    en.wobbleAmp = 800 + rnd.nextFloat() * 1200;
                }
                en.phase = rnd.nextFloat() * 6.28f;
                en.droneState = 0; en.droneTimer = nowMs + 1200 + rnd.nextInt(2000);
                en.shootTimer = nowMs + 800 + rnd.nextInt(1000);
                enemies.add(en);
            }
            sohidSpawnTimer -= dt;
            if (sohidSpawnedInWave < sohidTargetInWave && sohidSpawnTimer <= 0) {
                sohidSpawnedInWave++;
                sohidSpawnTimer = 2.0f + rnd.nextFloat() * 4.0f;
                enemies.add(makeSohid());
            }
            if (spawnedInWave >= S.enemyPerWave && sohidSpawnedInWave >= sohidTargetInWave && countAlive() == 0) {
                if (wave >= S.waveAmount) {
                    victory = true;
                } else {
                    wave++;
                    spawnedInWave = 0;
                    rollCleverTarget();
                    rollSohidTarget();
                    spawnTimer = -2.0f;
                    sfx.playWave();
                    Toast.makeText(getContext(), "WAVE " + wave + "/" + S.waveAmount + " - Clever: " + cleverTargetInWave + " | Sohid: " + sohidTargetInWave, Toast.LENGTH_SHORT).show();
                }
            }
            float stepBase = S.enemyWalkingSpeed * 0.36f * S.gameSpeed;
            for (Enemy en : enemies) {
                if (en.dead) continue;
                float step = stepBase * en.speedFactor;
                if (en.isSohid) {
                    if (!en.isWaiting && nowMs > en.waitTimer) {
                        en.isWaiting = true;
                        // SOHID V2: mandek cuma 0.37 detik
                        en.waitTimer = nowMs + 370;
                    } else if (en.isWaiting && nowMs > en.waitTimer) {
                        en.isWaiting = false;
                        en.waitTimer = nowMs + 2500 + rnd.nextInt(3000);
                        en.sohidAngleDeg = pickSohidAngle();
                        en.angle = (float) Math.toRadians(en.sohidAngleDeg);
                        // SOHID V2: bar mandek langsung tancap gas +35%, max 400%
                        en.speedFactor = Math.min(4.0f, en.speedFactor * 1.35f);
                    }
                    float spd = en.isWaiting ? 0 : step;
                    en.sx += (float) Math.cos(en.angle) * spd;
                    en.sy += (float) Math.sin(en.angle) * spd;
                    en.distToNextTurn -= spd;
                    if (en.turnsLeft > 0 && en.distToNextTurn <= 0) {
                        en.turnsLeft--;
                        en.sohidAngleDeg = pickSohidAngle();
                        en.angle = (float) Math.toRadians(en.sohidAngleDeg);
                        en.distToNextTurn = 9000 + rnd.nextFloat() * 9000;
                    }
                    if (en.sy < 3000) { en.sohidAngleDeg = 15 + rnd.nextFloat() * 20; en.angle = (float) Math.toRadians(en.sohidAngleDeg); }
                    if (en.sy > WORLD_H - 3000) { en.sohidAngleDeg = -(15 + rnd.nextFloat() * 20); en.angle = (float) Math.toRadians(en.sohidAngleDeg); }
                    if (en.sx > WORLD_W + 3000) {
                        en.dead = true; escaped++; lives--;
                        sfx.playLeak();
                        if (lives <= 0) { lives = 0; gameOver = true; }
                    }
                } else if (en.isDrone) {
                    if (en.droneState == 0 && nowMs > en.droneTimer) {
                        en.droneState = 1;
                        en.droneTimer = nowMs + 700 + rnd.nextInt(500);
                    } else if (en.droneState == 1 && nowMs > en.droneTimer) {
                        en.droneState = 2;
                        en.targetLane = -en.targetLane;
                        en.droneTimer = nowMs + 1500 + rnd.nextInt(2000);
                    } else if (en.droneState == 2 && nowMs > en.droneTimer) {
                        en.droneState = 0;
                        en.targetLane = (rnd.nextBoolean() ? 1 : -1) * (2600 + rnd.nextFloat() * 1800);
                        en.droneTimer = nowMs + 1500 + rnd.nextInt(2500);
                    }
                    en.smoothLane += (en.targetLane - en.smoothLane) * 0.03f;
                    if (en.droneState == 1) en.dist -= step * 1.4f;
                    else if (en.droneState == 2) en.dist += step * 1.9f;
                    else en.dist += step * 1.15f;
                    if (en.dist < -2000) en.dist = -2000;
                    if (nowMs > en.bombTimer) {
                        float[] ep = posEnemy(en);
                        float detect = S.detectionRange * 0.66f;
                        int bestIdx = -1; float bestD = 99999999f;
                        for (int ti = 0; ti < 20; ti++) {
                            if (towers[ti] == null) continue;
                            float dx = slots[ti][0] - ep[0], dy = slots[ti][1] - ep[1];
                            float d = dx * dx + dy * dy;
                            if (d < bestD) { bestD = d; bestIdx = ti; }
                        }
                        if (bestIdx >= 0 && bestD < detect * detect && en.bombsLeft > 0) {
                            en.bombsLeft--;
                            CBomb cb = new CBomb();
                            cb.x = ep[0]; cb.y = ep[1]; cb.towerIdx = bestIdx;
                            cb.tx = slots[bestIdx][0]; cb.ty = slots[bestIdx][1]; cb.speed = 18000 * S.gameSpeed;
                            cb.dmg = S.bulletDamage * (0.23f + rnd.nextFloat() * (0.77f - 0.23f));
                            cBombs.add(cb);
                            sfx.playBomb();
                            if (en.bombsLeft > 0) {
                                en.bombTimer = nowMs + 400;
                            } else {
                                float reloadMs = 1000f / Math.max(0.1f, S.towerFiringRate * 0.80f);
                                en.bombTimer = nowMs + (long) reloadMs;
                                en.bombsLeft = 2;
                            }
                        } else {
                            en.bombTimer = nowMs + 1200 + rnd.nextInt(1500);
                        }
                    }
                } else {
                    float[] ep0 = posEnemy(en);
                    en.dodgeOffset *= 0.92f;
                    for (Bullet b : bullets) {
                        if (b.type != 0) continue;
                        float dx = b.x - ep0[0], dy = b.y - ep0[1];
                        if (dx * dx + dy * dy < 6000 * 6000) {
                            en.dodgeOffset = (rnd.nextBoolean() ? 1 : -1) * 2200;
                            break;
                        }
                    }
                    en.dist += step;
                    if (nowMs > en.shootTimer) {
                        float intervalMs = 1000f / Math.max(0.1f, S.towerFiringRate * 2.5f);
                        en.shootTimer = nowMs + (long) intervalMs;
                        float[] ep = posEnemy(en);
                        float detectB = S.detectionRange * 0.54f;
                        int bestIdx = -1; float bestD = 99999999f;
                        for (int ti = 0; ti < 20; ti++) {
                            if (towers[ti] == null) continue;
                            float dx = slots[ti][0] - ep[0], dy = slots[ti][1] - ep[1];
                            float d = dx * dx + dy * dy;
                            if (d < bestD) { bestD = d; bestIdx = ti; }
                        }
                        if (bestIdx >= 0 && bestD < detectB * detectB) {
                            for (int k = 0; k < 2; k++) {
                                EBullet eb = new EBullet();
                                eb.x = ep[0]; eb.y = ep[1]; eb.towerIdx = bestIdx;
                                float ang = (float) Math.atan2(slots[bestIdx][1] - ep[1], slots[bestIdx][0] - ep[0]) + (k == 0 ? -0.06f : 0.06f);
                                float sp = 22000 * S.gameSpeed;
                                eb.vx = (float) Math.cos(ang) * sp; eb.vy = (float) Math.sin(ang) * sp;
                                eb.life = S.enemyBulletLife(); eb.dmg = S.enemyBulletDamage();
                                ebullets.add(eb);
                            }
                            sfx.playMG();
                        }
                    }
                }
                if (!en.isSohid && en.dist > pathTotalLength()) {
                    en.dead = true; escaped++; lives--;
                    sfx.playLeak();
                    if (lives <= 0) { lives = 0; gameOver = true; }
                }
            }
            ArrayList<EBullet> keepEB = new ArrayList<>();
            for (EBullet eb : ebullets) {
                eb.x += eb.vx * 0.016f * S.gameSpeed; eb.y += eb.vy * 0.016f * S.gameSpeed; eb.life -= 0.016f * S.gameSpeed;
                if (eb.life <= 0) continue;
                if (eb.x < -2000 || eb.x > WORLD_W + 2000 || eb.y < -2000 || eb.y > WORLD_H + 2000) continue;
                if (eb.towerIdx >= 0 && eb.towerIdx < 20 && towers[eb.towerIdx] != null) {
                    float dx = eb.x - slots[eb.towerIdx][0], dy = eb.y - slots[eb.towerIdx][1];
                    if (Math.sqrt(dx * dx + dy * dy) < 2500) {
                        damageTower(eb.towerIdx, eb.dmg);
                        continue;
                    }
                }
                keepEB.add(eb);
            }
            ebullets = keepEB;
            ArrayList<CBomb> keepCB = new ArrayList<>();
            for (CBomb cb : cBombs) {
                float dx = cb.tx - cb.x, dy = cb.ty - cb.y;
                float d = (float) Math.sqrt(dx * dx + dy * dy);
                if (d < 2500) {
                    damageTower(cb.towerIdx, cb.dmg);
                    makeBoom(cb.tx, cb.ty);
                    continue;
                }
                float sp = cb.speed * 0.016f;
                cb.x += dx / Math.max(1, d) * sp;
                cb.y += dy / Math.max(1, d) * sp;
                keepCB.add(cb);
            }
            cBombs = keepCB;
            ArrayList<Beam> keepBeam2 = new ArrayList<>();
            for (Beam bm : beams) {
                if (nowMs > bm.endTime) continue;
                if (bm.target == null || bm.target.dead || towers[bm.towerIdx] == null) continue;
                float[] tpB = posEnemy(bm.target);
                bm.x2 = tpB[0]; bm.y2 = tpB[1];
                if (nowMs >= bm.nextTick) {
                    bm.nextTick = nowMs + 250;
                    damageEnemy(bm.target, bm.dmgPerTick);
                }
                keepBeam2.add(bm);
            }
            beams = keepBeam2;
            for (int i = 0; i < 20; i++) {
                Tower tw = towers[i]; if (tw == null) continue;
                float interval = 1000f / Math.max(0.1f, tw.fireRate);
                if (nowMs - tw.lastShot < interval) continue;
                Enemy target = null; float best = 999999;
                for (Enemy en : enemies) {
                    if (en.dead) continue;
                    float[] pos = posEnemy(en);
                    float dx = pos[0] - slots[i][0], dy = pos[1] - slots[i][1];
                    float d = (float) Math.sqrt(dx * dx + dy * dy);
                    if (d < tw.range && d < best) { best = d; target = en; }
                }
                if (target == null) continue;
                tw.lastShot = nowMs;
                float[] tp = posEnemy(target);
                if (tw.type == 0) {
                    sfx.playMG();
                    for (int k = 0; k < 3; k++) {
                        Bullet b = new Bullet();
                        b.type = 0; b.x = slots[i][0]; b.y = slots[i][1];
                        float ang = (float) Math.atan2(tp[1] - slots[i][1], tp[0] - slots[i][0]) + (rnd.nextFloat() - 0.5f) * 0.12f;
                        float sp = 28000 * S.gameSpeed;
                        b.vx = (float) Math.cos(ang) * sp; b.vy = (float) Math.sin(ang) * sp;
                        b.life = S.mgBulletLife(); b.target = target; b.dmg = tw.damage;
                        bullets.add(b);
                    }
                } else if (tw.type == 1) {
                    sfx.playLaser();
                    Beam bm = new Beam();
                    bm.x1 = slots[i][0]; bm.y1 = slots[i][1]; bm.x2 = tp[0]; bm.y2 = tp[1]; bm.born = nowMs;
                    bm.target = target; bm.towerIdx = i;
                    bm.dmgPerTick = tw.damage / 5f;
                    bm.nextTick = nowMs;
                    bm.endTime = nowMs + (long)(S.laserZapLife() * 1000);
                    beams.add(bm);
                } else {
                    sfx.playMissile();
                    for (int m = 0; m < 2; m++) {
                        Bullet b = new Bullet();
                        b.type = 2; b.x = slots[i][0] + (m == 0 ? -1500 : 1500); b.y = slots[i][1] - 3000;
                        b.angle = (float) (-Math.PI / 2 + (rnd.nextFloat() - 0.5f));
                        b.age = 0; b.target = target; b.life = S.missileEndurance; b.dmg = tw.damage;
                        b.delay = m * 0.35f;
                        b.speedFactor = 0.5f + rnd.nextFloat() * 0.9f;
                        bullets.add(b);
                    }
                }
            }
            ArrayList<Bullet> keepB = new ArrayList<>();
            for (Bullet b : bullets) {
                if (b.type == 0) {
                    b.x += b.vx * 0.016f * S.gameSpeed; b.y += b.vy * 0.016f * S.gameSpeed; b.life -= 0.016f * S.gameSpeed;
                    if (b.life <= 0) continue;
                    if (b.x < -2000 || b.x > WORLD_W + 2000 || b.y < -2000 || b.y > WORLD_H + 2000) continue;
                    boolean hit = false;
                    for (Enemy en : enemies) {
                        if (en.dead) continue;
                        float[] tp2 = posEnemy(en);
                        float dx = b.x - tp2[0], dy = b.y - tp2[1];
                        if (Math.sqrt(dx * dx + dy * dy) < 2500) {
                            damageEnemy(en, b.dmg);
                            makeBoom(tp2[0], tp2[1]);
                            hit = true; break;
                        }
                    }
                    if (!hit) keepB.add(b);
                } else {
                    if (b.delay > 0) {
                        b.delay -= 0.016f * S.gameSpeed;
                        keepB.add(b);
                        continue;
                    }
                    b.age += 0.016f * S.gameSpeed; b.life -= 0.016f * S.gameSpeed;
                    b.speedFactor += (rnd.nextFloat() - 0.5f) * 0.08f;
                    if (b.speedFactor < 0.5f) b.speedFactor = 0.5f;
                    if (b.speedFactor > 1.4f) b.speedFactor = 1.4f;
                    if (b.target == null || b.target.dead) {
                        Enemy nt = findNewTargetForMissile(b);
                        if (nt != null) { b.target = nt; b.ambush = false; }
                        else {
                            if (b.life <= 0) { makeBoom(b.x, b.y); continue; }
                            float toCx = (float) Math.atan2(WORLD_H / 2f - b.y, WORLD_W / 2f - b.x);
                            float diffC = toCx - b.angle;
                            while (diffC > Math.PI) diffC -= Math.PI * 2;
                            while (diffC < -Math.PI) diffC += Math.PI * 2;
                            b.angle += diffC * 0.08f;
                            float sp0 = S.missileMaxSpeed * 130 * 0.5f * S.gameSpeed * b.speedFactor;
                            b.x += (float) Math.cos(b.angle) * sp0 * 0.016f;
                            b.y += (float) Math.sin(b.angle) * sp0 * 0.016f;
                            keepB.add(b);
                            continue;
                        }
                    }
                    if (b.life <= 0) { makeBoom(b.x, b.y); continue; }
                    float nextX = b.x + (float) Math.cos(b.angle) * S.missileMaxSpeed * 130 * 0.2f;
                    float nextY = b.y + (float) Math.sin(b.angle) * S.missileMaxSpeed * 130 * 0.2f;
                    boolean nearEdge = nextX < 3000 || nextX > WORLD_W - 3000 || nextY < 3000 || nextY > WORLD_H - 3000;
                    float[] tp2 = posEnemy(b.target);
                    float[] vel = enemyVelocity(b.target);
                    float lead = 0.8f;
                    float predX = tp2[0] + vel[0] * lead;
                    float predY = tp2[1] + vel[1] * lead;
                    float distToTarget = (float) Math.sqrt((predX - b.x) * (predX - b.x) + (predY - b.y) * (predY - b.y));
                    float desired;
                    float sp;
                    if (nearEdge) {
                        Enemy nt2 = findNewTargetForMissile(b);
                        if (nt2 != null) b.target = nt2;
                        desired = (float) Math.atan2(WORLD_H / 2f - b.y, WORLD_W / 2f - b.x);
                        sp = S.missileMaxSpeed * 130 * S.gameSpeed * b.speedFactor;
                    } else if (distToTarget > 18000 && b.age > 1.0f && b.life > 2) {
                        b.ambush = true;
                        b.angle += 0.08f;
                        sp = S.missileMaxSpeed * 130 * 0.35f * S.gameSpeed * b.speedFactor;
                        desired = b.angle;
                    } else {
                        b.ambush = false;
                        desired = (float) Math.atan2(predY - b.y, predX - b.x);
                        sp = S.missileMaxSpeed * 130 * S.gameSpeed * b.speedFactor;
                    }
                    if (b.age < 0.7f) desired += 1.2f;
                    float diff = desired - b.angle;
                    while (diff > Math.PI) diff -= Math.PI * 2;
                    while (diff < -Math.PI) diff += Math.PI * 2;
                    float turnRate = nearEdge ? 0.25f : 0.12f;
                    b.angle += diff * turnRate;
                    b.x += (float) Math.cos(b.angle) * sp * 0.016f;
                    b.y += (float) Math.sin(b.angle) * sp * 0.016f;
                    if (b.x < 1000) b.x = 1000; if (b.x > WORLD_W - 1000) b.x = WORLD_W - 1000;
                    if (b.y < 1000) b.y = 1000; if (b.y > WORLD_H - 1000) b.y = WORLD_H - 1000;
                    float dx = b.x - tp2[0], dy = b.y - tp2[1];
                    if (Math.sqrt(dx * dx + dy * dy) < 3000) {
                        damageEnemy(b.target, b.dmg);
                        makeBoom(tp2[0], tp2[1]);
                        continue;
                    }
                    keepB.add(b);
                }
            }
            bullets = keepB;
        }
        cv.save();
        cv.translate(W / 2f + offX, H / 2f + offY);
        cv.scale(zoom, zoom);
        cv.translate(-W / 2f, -H / 2f);
        if (maps[mapId] != null) cv.drawBitmap(maps[mapId], null, new Rect(0, 0, W, H), p);
        else { p.setColor(Color.rgb(95, 180, 70)); p.setAlpha(255); cv.drawRect(0, 0, W, H, p); }
        for (int i = 0; i < 20; i++) {
            float cx = sx(slots[i][0]), cy = sy(slots[i][1]);
            float rad = W * 0.042f;
            if (towers[i] == null) {
                p.setAlpha(51);
                float pr = 30 * 0.55f * 0.70f;
                p.setColor(Color.rgb(30, 120, 255));
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(cx, cy, pr, p);
                p.setColor(Color.rgb(0, 30, 110));
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(1.5f);
                cv.drawCircle(cx, cy, pr, p);
                p.setStyle(Paint.Style.FILL);
                p.setAlpha(51);
                p.setColor(Color.WHITE); p.setTextSize(28 * 0.55f * 0.70f); p.setFakeBoldText(true);
                cv.drawText("+", cx - 3, cy + 4, p);
                p.setAlpha(255);
            } else {
                Tower tw = towers[i];
                p.setAlpha(255);
                p.setColor(Color.argb(90, 0, 0, 0));
                cv.drawOval(cx - rad * 0.7f, cy + rad * 0.6f, cx + rad * 0.7f, cy + rad * 0.9f, p);
                int iconIdx = tw.level <= 1 ? 0 : (tw.level == 2 ? 1 : 2);
                Bitmap icon = towerIcons[tw.type][iconIdx];
                p.setColor(Color.rgb(45, 45, 48));
                cv.drawCircle(cx, cy, rad * 0.42f, p);
                p.setColor(Color.WHITE); p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
                cv.drawCircle(cx, cy, rad * 0.42f, p); p.setStyle(Paint.Style.FILL);
                if (icon != null) {
                    p.setAlpha(255);
                    float s = rad * 1.4f * 0.30f;
                    cv.drawBitmap(icon, null, new RectF(cx - s, cy - s * 1.1f, cx + s, cy + s * 0.9f), p);
                    p.setAlpha(255);
                } else {
                    p.setColor(towerColor(tw.type));
                    cv.drawRect(cx - rad * 0.38f, cy - rad * 0.45f, cx + rad * 0.38f, cy + rad * 0.35f, p);
                }
                p.setAlpha(255); p.setStyle(Paint.Style.FILL);
                p.setColor(Color.BLACK); cv.drawRect(cx - 32, cy - rad - 18, cx + 32, cy - rad - 12, p);
                p.setColor(tw.hp / tw.maxHp > 0.4f ? Color.GREEN : Color.RED);
                cv.drawRect(cx - 32, cy - rad - 18, cx - 32 + 64 * (tw.hp / tw.maxHp), cy - rad - 12, p);
                p.setAlpha(255);
                p.setColor(Color.argb(255, 0, 0, 0));
                cv.drawRoundRect(new RectF(cx - 32, cy + rad * 0.55f, cx + 32, cy + rad * 0.55f + 32), 8, 8, p);
                p.setColor(Color.WHITE); p.setTextSize(24); p.setFakeBoldText(true);
                cv.drawText("Lv" + tw.level, cx - 18, cy + rad * 0.55f + 24, p);
            }
        }
        for (CBomb cb : cBombs) {
            float bx = sx(cb.x), by = sy(cb.y);
            p.setAlpha(255); p.setColor(Color.BLACK); cv.drawCircle(bx, by, 10, p);
            p.setColor(Color.rgb(255, 120, 0)); cv.drawCircle(bx, by, 5, p);
            p.setColor(Color.YELLOW); cv.drawCircle(bx, by, 2, p);
        }
        for (EBullet eb : ebullets) {
            float bx = sx(eb.x), by = sy(eb.y);
            p.setAlpha(255); p.setColor(Color.rgb(255, 80, 80)); cv.drawCircle(bx, by, 3, p);
            p.setColor(Color.WHITE); cv.drawCircle(bx, by, 1.5f, p);
        }
        for (Beam bm : beams) {
            float x1 = sx(bm.x1), y1 = sy(bm.y1), x2 = sx(bm.x2), y2 = sy(bm.y2);
            p.setAlpha(255);
            p.setColor(Color.argb(60, 150, 255, 0)); p.setStrokeWidth(22); p.setStyle(Paint.Style.STROKE);
            cv.drawLine(x1, y1, x2, y2, p);
            p.setColor(Color.rgb(200, 255, 60)); p.setStrokeWidth(10);
            cv.drawLine(x1, y1, x2, y2, p);
            p.setColor(Color.WHITE); p.setStrokeWidth(3);
            cv.drawLine(x1, y1, x2, y2, p);
            p.setStyle(Paint.Style.FILL);
            p.setColor(Color.rgb(200, 255, 60)); cv.drawCircle(x2, y2, 14, p);
            p.setColor(Color.WHITE); cv.drawCircle(x2, y2, 6, p);
        }
        for (Bullet b : bullets) {
            float bx = sx(b.x), by = sy(b.y);
            if (b.type == 0) {
                p.setAlpha(255); p.setColor(Color.rgb(255, 220, 0)); cv.drawCircle(bx, by, 5, p);
                p.setColor(Color.WHITE); cv.drawCircle(bx, by, 2, p);
            } else {
                float ang = b.angle;
                float dx = (float) Math.cos(ang), dy = (float) Math.sin(ang);
                float m = 0.44f;
                p.setAlpha(255); p.setColor(Color.rgb(255, 150, 0)); cv.drawCircle(bx - dx * 22 * m, by - dy * 22 * m, 9 * m, p);
                p.setColor(Color.YELLOW); cv.drawCircle(bx - dx * 22 * m, by - dy * 22 * m, 4 * m, p);
                p.setColor(Color.rgb(220, 220, 220)); p.setStrokeWidth(10 * m); p.setStyle(Paint.Style.STROKE);
                cv.drawLine(bx - dx * 18 * m, by - dy * 18 * m, bx + dx * 18 * m, by + dy * 18 * m, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.rgb(255, 50, 50)); cv.drawCircle(bx + dx * 18 * m, by + dy * 18 * m, 6 * m, p);
            }
        }
        ArrayList<Boom> keepBoom = new ArrayList<>();
        for (Boom bo : booms) {
            long age = nowMs - bo.born;
            if (age < 650) {
                keepBoom.add(bo);
                float prog = age / 650f;
                float bx = sx(bo.x), by = sy(bo.y);
                p.setAlpha(255);
                for (int w = 0; w < 2; w++) {
                    float wr = (20 + prog * 90) + w * 22;
                    float wob = (float) Math.sin(prog * 18 + w * 2) * 4;
                    p.setColor(Color.argb((int) (160 * (1 - prog)), 255, 180 + w * 20, 0));
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6 - w);
                    cv.drawCircle(bx, by, wr + wob, p);
                    p.setStyle(Paint.Style.FILL);
                }
                p.setColor(Color.argb((int) (200 * (1 - prog)), 255, 200, 0));
                cv.drawCircle(bx, by, 20 + prog * 55, p);
                p.setColor(Color.argb((int) (180 * (1 - prog)), 255, 120, 0));
                cv.drawCircle(bx, by, 12 + prog * 38, p);
                for (float[] pt : bo.parts) {
                    float px = bx + sx(pt[0] * prog * 0.016f * 8) - sx(0);
                    float py = by + sy(pt[1] * prog * 0.016f * 8) - sy(0);
                    p.setColor((int) pt[2]);
                    p.setAlpha((int) (255 * (1 - prog)));
                    cv.drawCircle(px, py, pt[3] / 300 * (1 - prog) + 3, p);
                    p.setAlpha(255);
                }
                for (float[] bb : bo.bubbles) {
                    float bbx = bx + sx(bb[0] * prog) - sx(0);
                    float bby = by + sy(bb[1] * prog) - sy(0) - prog * 12;
                    float br = (bb[2] / 300 * (1 - prog * 0.5f) + 2) * (1 + 0.3f * (float) Math.sin(prog * 20 + bb[3]));
                    p.setColor(Color.argb((int) (200 * (1 - prog)), 255, 220, 80));
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
                    cv.drawCircle(bbx, bby, br, p);
                    p.setStyle(Paint.Style.FILL);
                    p.setColor(Color.argb((int) (90 * (1 - prog)), 255, 255, 255));
                    cv.drawCircle(bbx - br * 0.3f, bby - br * 0.3f, br * 0.4f, p);
                }
            }
        }
        booms = keepBoom;
        p.setAlpha(255);
        p.setStyle(Paint.Style.FILL);
        float rBase = 11.2f;
        for (Enemy en : enemies) {
            if (en.dead) continue;
            float[] pos = posEnemy(en);
            float mx = sx(pos[0]), my = sy(pos[1]);
            p.setAlpha(255);
            p.setColor(Color.argb(60, 0, 0, 0));
            if (en.isSohid) {
                float r = rBase * 1.35f;
                cv.drawOval(mx - r * 1.1f, my + r * 0.9f, mx + r * 1.1f, my + r * 1.4f, p);
                p.setStyle(Paint.Style.FILL);
                Path tri = new Path();
                float a = en.angle;
                float nx = (float) Math.cos(a), ny = (float) Math.sin(a);
                float px = -ny, py = nx;
                tri.moveTo(mx + nx * r * 1.6f, my + ny * r * 1.6f);
                tri.lineTo(mx - nx * r * 0.9f + px * r * 1.0f, my - ny * r * 0.9f + py * r * 1.0f);
                tri.lineTo(mx - nx * r * 0.9f - px * r * 1.0f, my - ny * r * 0.9f - py * r * 1.0f);
                tri.close();
                p.setColor(Color.rgb(255, 140, 0));
                cv.drawPath(tri, p);
                p.setColor(Color.rgb(255, 200, 0));
                Path tri2 = new Path();
                tri2.moveTo(mx + nx * r * 1.2f, my + ny * r * 1.2f);
                tri2.lineTo(mx - nx * r * 0.6f + px * r * 0.6f, my - ny * r * 0.6f + py * r * 0.6f);
                tri2.lineTo(mx - nx * r * 0.6f - px * r * 0.6f, my - ny * r * 0.6f - py * r * 0.6f);
                tri2.close();
                cv.drawPath(tri2, p);
                p.setColor(Color.YELLOW);
                cv.drawCircle(mx, my, r * 0.22f, p);
                drawHpBar(cv, mx, my, r, en.hp / en.maxHp);
            } else if (en.isDrone) {
                float r = rBase * 1.06f * 1.45f;
                cv.drawOval(mx - r * 1.6f, my + r * 0.55f, mx + r * 1.6f, my + r * 0.85f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.rgb(0, 40, 160));
                cv.drawRect(mx - r * 1.55f, my - r * 0.14f, mx + r * 1.55f, my + r * 0.14f, p);
                p.setColor(Color.rgb(0, 70, 220));
                cv.drawCircle(mx - r * 1.55f, my, r * 0.16f, p);
                cv.drawCircle(mx + r * 1.55f, my, r * 0.16f, p);
                p.setColor(Color.rgb(200, 210, 220));
                cv.drawRoundRect(new RectF(mx - r * 0.85f, my - r * 0.30f, mx + r * 0.85f, my + r * 0.30f), r * 0.30f, r * 0.30f, p);
                p.setColor(Color.rgb(240, 245, 250));
                cv.drawCircle(mx + r * 0.75f, my - r * 0.05f, r * 0.34f, p);
                p.setColor(Color.rgb(20, 30, 40));
                cv.drawCircle(mx + r * 0.85f, my - r * 0.08f, r * 0.12f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(5); p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(Color.rgb(0, 40, 160));
                cv.drawLine(mx - r * 0.85f, my, mx - r * 1.15f, my - r * 0.45f, p);
                cv.drawLine(mx - r * 0.85f, my, mx - r * 1.15f, my + r * 0.45f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.YELLOW);
                cv.drawCircle(mx, my, r * 0.26f, p);
                p.setColor(Color.rgb(255, 200, 0));
                cv.drawCircle(mx, my, r * 0.13f, p);
                if (en.bombsLeft > 0) {
                    p.setColor(Color.BLACK); cv.drawCircle(mx, my + r * 0.55f, r * 0.18f, p);
                    p.setColor(Color.rgb(255, 120, 0)); cv.drawCircle(mx, my + r * 0.55f, r * 0.09f, p);
                }
                if (en.droneState == 1) { p.setColor(Color.YELLOW); p.setTextSize(20); p.setFakeBoldText(true); cv.drawText("<<", mx - 28, my - r - 10, p); }
                drawHpBar(cv, mx, my, r, en.hp / en.maxHp);
            } else {
                float r = rBase * 1.15f * 1.30f;
                cv.drawOval(mx - r * 1.15f, my + r * 0.85f, mx + r * 1.15f, my + r * 1.25f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7); p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(Color.rgb(230, 30, 30));
                cv.drawLine(mx - r * 0.85f, my - r * 0.85f, mx + r * 0.85f, my + r * 0.85f, p);
                cv.drawLine(mx - r * 0.85f, my + r * 0.85f, mx + r * 0.85f, my - r * 0.85f, p);
                p.setStyle(Paint.Style.FILL);
                float[][] tips = {{-r*0.85f,-r*0.85f},{r*0.85f,r*0.85f},{-r*0.85f,r*0.85f},{r*0.85f,-r*0.85f}};
                for (float[] tp : tips) {
                    p.setColor(Color.rgb(60, 60, 60));
                    cv.drawCircle(mx + tp[0], my + tp[1], r * 0.28f, p);
                    p.setColor(Color.rgb(200, 200, 200));
                    cv.drawCircle(mx + tp[0], my + tp[1], r * 0.14f, p);
                    p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(2);
                    p.setColor(Color.argb(150, 255, 255, 255));
                    cv.drawLine(mx + tp[0] - r * 0.35f, my + tp[1], mx + tp[0] + r * 0.35f, my + tp[1], p);
                    p.setStyle(Paint.Style.FILL);
                }
                p.setColor(Color.rgb(45, 45, 48));
                cv.drawRoundRect(new RectF(mx - r * 0.42f, my - r * 0.42f, mx + r * 0.42f, my + r * 0.42f), r * 0.18f, r * 0.18f, p);
                p.setColor(Color.WHITE);
                cv.drawCircle(mx, my, r * 0.20f, p);
                p.setColor(Color.rgb(230, 30, 30));
                cv.drawCircle(mx, my, r * 0.12f, p);
                p.setColor(Color.GREEN);
                cv.drawCircle(mx - r * 0.30f, my + r * 0.30f, r * 0.07f, p);
                p.setColor(Color.RED);
                cv.drawCircle(mx + r * 0.30f, my + r * 0.30f, r * 0.07f, p);
                drawHpBar(cv, mx, my, r, en.hp / en.maxHp);
            }
        }
        cv.restore();
        if (buttonsVisible) {
            p.setAlpha(255);
            p.setColor(Color.argb(220, 0, 0, 0));
            cv.drawRoundRect(new RectF(15, 15, W - 15, 95), 20, 20, p);
            p.setColor(Color.WHITE); p.setTextSize(32); p.setFakeBoldText(true);
            cv.drawText(mapName() + " | " + VERSION + " | Coin: " + coin + " | Wave " + wave + "/" + S.waveAmount + " | Drone Down: " + enemiesKilled, 30, 58, p);
            p.setColor(lives <= 5 ? Color.RED : Color.YELLOW);
            p.setTextSize(30);
            cv.drawText("Lives: " + lives + "  |  Drone Lolos: " + escaped + "/20  |  Clever: " + countDrones() + " | Sohid: " + countSohid() + " | Target Clever: " + cleverTargetInWave + " Sohid: " + sohidTargetInWave, 30, 88, p);
        }
        if (paused) { p.setColor(Color.YELLOW); p.setTextSize(46); cv.drawText("PAUSED - Pencet RESUME", W / 2f - 220, H / 2f, p); }
        if (gameOver) { p.setColor(Color.RED); p.setTextSize(56); cv.drawText("MISSION FAILED", W / 2f - 180, H / 2f - 20, p); }
        if (victory) { p.setColor(Color.GREEN); p.setTextSize(56); cv.drawText("VICTORY! GARUDA MENANG!", W / 2f - 260, H / 2f - 20, p); }
        float bw = (W - 60) / 4f * 0.55f, bh = 90 * 0.55f, by = 110;
        btnQuit = new RectF(15, by, 15 + bw, by + bh);
        btnPause = new RectF(25 + bw, by, 25 + 2 * bw, by + bh);
        btnSetting = new RectF(35 + 2 * bw, by, 35 + 3 * bw, by + bh);
        btnRestart = new RectF(45 + 3 * bw, by, 45 + 4 * bw, by + bh);
        if (buttonsVisible) {
            drawButton(cv, btnQuit, "QUIT", Color.rgb(180, 40, 40));
            drawButton(cv, btnPause, paused ? "RESUME" : "PAUSE", Color.rgb(220, 160, 0));
            drawButton(cv, btnSetting, "SETTING", Color.rgb(60, 100, 200));
            drawButton(cv, btnRestart, "RESTART", Color.rgb(40, 160, 80));
        }
        postInvalidateDelayed(16);
    }
}
