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
        public static float missileCost() { return basicTowerPrice * 1.5f; }
        public static float mgRange() { return detectionRange * 0.62f; }
        public static float laserRange() { return detectionRange * 0.72f; }
        public static float missileRange() { return detectionRange * 1.0f; }
        public static float mgHp() { return towerHealth * 1.0f; }
        public static float laserHp() { return towerHealth * 1.2f; }
        public static float missileHp() { return towerHealth * 1.4f; }
        public static float basicHp() { return towerHealth * 0.60f; }
        public static float cleverHp() { return towerHealth * 0.85f; }
        public static float sohidHp() { return towerHealth * 0.40f; }
        public static float mgBulletLife() { return missileEndurance * 0.70f; }
        public static float laserZapLife() { return 0.45f; }
        public static float enemyBulletLife() { return missileEndurance * 0.24f; }
        public static float enemyBulletDamage() { return bulletDamage * 0.10f; }
        public static float upgradeCostMultFor(int towerLevel) {
            if (towerLevel == 1) return 1.37f;
            if (towerLevel == 2) return 1.37f;
            return 1.35f;
        }
    }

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
    boolean waitingForGoPlay = true;
    boolean statsVisible = true;
    RectF btnGoPlay, btnStats;
    RectF btnQuit, btnPause, btnSetting, btnRestart;
    long pressDownTime = 0;
    long lastSave = 0;
    Context ctxRef;
    int sohidTargetInWave = 5;
    int sohidSpawnedInWave = 0;
    float sohidSpawnTimer = 0;
    float spawnTimer = 0;

    float[] loiterPoint(int idx) {
        if (idx == 0) return new float[]{ WORLD_W * 0.5f, WORLD_H * 0.25f };
        if (idx == 2) return new float[]{ WORLD_W * 0.5f, WORLD_H * 0.75f };
        return new float[]{ WORLD_W * 0.5f, WORLD_H * 0.5f };
    }

    static class Enemy {
        float dist;
        float hp;
        float maxHp;
        boolean dead;
        float phase;
        float wobbleAmp;
        boolean isDrone = false;
        int droneState = 0;
        long droneTimer = 0;
        float sideLane = 0;
        float smoothLane = 0;
        float targetLane = 0;
        float curvePhase = 0;
        boolean hasBomb = false;
        long bombTimer = 0;
        boolean isSohid = false;
        float sx, sy;
        float angle;
        float speedMult;
        int turnsLeft;
        float distToNextTurn;
        float sohidAngleDeg;
        float speedFactor = 1f;
        long shootTimer = 0;
        float dodgeOffset = 0;
        int bombsLeft = 2;
        long waitTimer = 0;
        boolean isWaiting = false;
    }
    ArrayList<Enemy> enemies = new ArrayList<>();

    static class Tower {
        int type;
        int level;
        float value;
        float damage;
        float range;
        long lastShot;
        float hp;
        float maxHp;
        float fireRate;
    }
    Tower[] towers = new Tower[20];

    static class Bullet {
        float x, y, vx, vy;
        float life;
        int type;
        Enemy target;
        float age;
        float angle;
        boolean ambush = false;
        float dmg = 0;
        float delay = 0;
        float speedFactor = 1f;
        int loiterIdx = 0;
    }
    ArrayList<Bullet> bullets = new ArrayList<>();

    static class Beam {
        float x1, y1, x2, y2;
        long born;
        Enemy target;
        float dmgPerTick;
        long nextTick;
        long endTime;
        int towerIdx;
    }
    ArrayList<Beam> beams = new ArrayList<>();

    static class Boom {
        float x, y;
        long born;
        ArrayList<float[]> parts = new ArrayList<>();
        ArrayList<float[]> bubbles = new ArrayList<>();
    }
    ArrayList<Boom> booms = new ArrayList<>();

    static class CBomb {
        float x, y;
        int towerIdx;
        float tx, ty;
        float speed;
        float dmg;
    }
    ArrayList<CBomb> cBombs = new ArrayList<>();

    static class EBullet {
        float x, y, vx, vy;
        float life;
        float dmg;
        int towerIdx;
    }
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

    Bitmap loadIcon(Context c, String name) {
        try {
            int id = c.getResources().getIdentifier(name, "drawable", c.getPackageName());
            if (id != 0) return BitmapFactory.decodeResource(c.getResources(), id);
        } catch (Exception e) { }
        return null;
    }

    void saveSettings() {
        try {
            SharedPreferences sp = getContext().getSharedPreferences("garudha_settings", 0);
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
            ed.apply();
        } catch (Exception e) { }
    }

    void loadSettings() {
        try {
            SharedPreferences sp = getContext().getSharedPreferences("garudha_settings", 0);
            S.towerHealth = sp.getInt("towerHealth", S.towerHealth);
            S.bulletDamage = sp.getInt("bulletDamage", S.bulletDamage);
            S.basicTowerPrice = sp.getInt("basicTowerPrice", S.basicTowerPrice);
            S.gameSpeed = sp.getFloat("gameSpeed", S.gameSpeed);
            S.missileEndurance = sp.getFloat("missileEndurance", S.missileEndurance);
            S.playerInitialCoin = sp.getInt("playerInitialCoin", S.playerInitialCoin);
            S.detectionRange = sp.getFloat("detectionRange", S.detectionRange);
            S.missileMaxSpeed = sp.getFloat("missileMaxSpeed", S.missileMaxSpeed);
            S.enemyWalkingSpeed = sp.getFloat("enemyWalkingSpeed", S.enemyWalkingSpeed);
            S.towerFiringRate = sp.getFloat("towerFiringRate", S.towerFiringRate);
            S.enemyPerWave = sp.getInt("enemyPerWave", S.enemyPerWave);
            S.waveAmount = sp.getInt("waveAmount", S.waveAmount);
        } catch (Exception e) { }
    }

    public void saveProgressPublic() { saveProgress(); }

    void saveProgress() {
        try {
            SharedPreferences sp = ctxRef.getSharedPreferences("garudha_save", Context.MODE_PRIVATE);
            SharedPreferences.Editor ed = sp.edit();
            ed.putBoolean("hasSave", true);
            ed.putInt("mapId", mapId);
            ed.putInt("coin", coin);
            ed.putInt("wave", wave);
            ed.putInt("spawnedInWave", spawnedInWave);
            ed.putInt("cleverSpawned", cleverSpawnedInWave);
            ed.putInt("cleverTarget", cleverTargetInWave);
            ed.putInt("sohidSpawned", sohidSpawnedInWave);
            ed.putInt("sohidTarget", sohidTargetInWave);
            ed.putInt("lives", lives);
            ed.putInt("killed", enemiesKilled);
            ed.putBoolean("gameOver", gameOver);
            ed.putBoolean("victory", victory);
            StringBuilder sb2 = new StringBuilder();
            for (int i = 0; i < 20; i++) sb2.append((int) slots[i][0]).append(":").append((int) slots[i][1]).append(",");
            ed.putString("slots", sb2.toString());
            ed.apply();
            saveSettings();
        } catch (Exception e) { }
    }

    boolean loadProgress() {
        try {
            SharedPreferences sp = ctxRef.getSharedPreferences("garudha_save", Context.MODE_PRIVATE);
            if (!sp.getBoolean("hasSave", false)) return false;
            if (sp.getBoolean("gameOver", false)) return false;
            if (sp.getBoolean("victory", false)) return false;
            mapId = sp.getInt("mapId", 0);
            coin = sp.getInt("coin", S.playerInitialCoin);
            wave = sp.getInt("wave", 1);
            lives = sp.getInt("lives", 20);
            enemiesKilled = sp.getInt("killed", 0);
            return true;
        } catch (Exception e) { return false; }
    }

    void clearSave() {
        try { getContext().getSharedPreferences("garudha_save", 0).edit().clear().apply(); } catch (Exception e) { }
    }

    String mapName() {
        if (mapId == 0) return "SECTOR 1 - PANTAI";
        if (mapId == 1) return "SECTOR 2 - PEDESAAN";
        if (mapId == 2) return "SECTOR 3 - SALJU NATAL";
        return "SECTOR 4 - JAKARTA";
    }

    void rollCleverTarget() {
        cleverTargetInWave = 4 + rnd.nextInt(3);
        cleverSpawnedInWave = 0;
    }

    void rollSohidTarget() {
        sohidTargetInWave = 4 + rnd.nextInt(3);
        sohidSpawnedInWave = 0;
    }

    void resetState() {
        enemies.clear();
        bullets.clear();
        beams.clear();
        booms.clear();
        cBombs.clear();
        ebullets.clear();
        for (int i = 0; i < 20; i++) towers[i] = null;
        coin = S.playerInitialCoin;
        wave = 1;
        spawnedInWave = 0;
        enemiesKilled = 0;
        spawnTimer = 0;
        lives = 20;
        escaped = 0;
        gameOver = false;
        gameOverShown = false;
        victory = false;
        victoryShown = false;
        zoom = 1.0f;
        offX = 0;
        offY = 0;
        paused = false;
        lastInteract = System.currentTimeMillis();
        buttonsVisible = true;
        waitingForGoPlay = true;
        statsVisible = true;
        clearSave();
        saveSettings();
        invalidate();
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
        resetState();
    }

    void pickNewMap() {
        mapId = rnd.nextInt(4);
        randomizeSlots();
        rollCleverTarget();
        rollSohidTarget();
    }

    public void restartGame() {
        pickNewMapExcludeLast();
        invalidate();
    }

    float sx(float wx) { return wx / WORLD_W * getWidth(); }
    float sy(float wy) { return wy / WORLD_H * getHeight(); }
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
                float dx = x - slots[i][0];
                float dy = y - slots[i][1];
                if (Math.sqrt(dx * dx + dy * dy) < 9500) {
                    ok = false;
                    break;
                }
            }
            if (!ok) continue;
            float minDistToPath = 999999;
            float[][] path = paths[mapId];
            for (int i = 0; i < path.length - 1; i++) {
                float px = path[i][0];
                float py = path[i][1];
                float qx = path[i + 1][0];
                float qy = path[i + 1][1];
                float segLen = (float) Math.sqrt((qx - px) * (qx - px) + (qy - py) * (qy - py));
                if (segLen == 0) continue;
                float t = ((x - px) * (qx - px) + (y - py) * (qy - py)) / (segLen * segLen);
                if (t < 0) t = 0;
                if (t > 1) t = 1;
                float cx = px + (qx - px) * t;
                float cy = py + (qy - py) * t;
                float d = (float) Math.sqrt((x - cx) * (x - cx) + (y - cy) * (y - cy));
                if (d < minDistToPath) minDistToPath = d;
            }
            if (minDistToPath < 2800) continue;
            slots[placed][0] = x;
            slots[placed][1] = y;
            placed++;
        }
    }

    float[] posOnPath(float d) {
        float[][] path = paths[mapId];
        float acc = 0;
        for (int i = 0; i < path.length - 1; i++) {
            float dx = path[i + 1][0] - path[i][0];
            float dy = path[i + 1][1] - path[i][1];
            float seg = (float) Math.sqrt(dx * dx + dy * dy);
            if (acc + seg >= d) {
                float t = seg == 0 ? 0 : (d - acc) / seg;
                return new float[]{ path[i][0] + dx * t, path[i][1] + dy * t };
            }
            acc += seg;
        }
        return new float[]{ path[path.length - 1][0], path[path.length - 1][1] };
    }

    float[] posEnemy(Enemy en) {
        if (en.isSohid) return new float[]{ en.sx, en.sy };
        float[] base = posOnPath(Math.max(0, en.dist));
        float[][] path = paths[mapId];
        int segIdx = 0;
        float acc = 0;
        for (int i = 0; i < path.length - 1; i++) {
            float dx = path[i + 1][0] - path[i][0];
            float dy = path[i + 1][1] - path[i][1];
            float seg = (float) Math.sqrt(dx * dx + dy * dy);
            if (acc + seg >= Math.max(0, en.dist)) {
                segIdx = i;
                break;
            }
            acc += seg;
        }
        float dx = path[Math.min(segIdx + 1, path.length - 1)][0] - path[segIdx][0];
        float dy = path[Math.min(segIdx + 1, path.length - 1)][1] - path[segIdx][1];
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1) len = 1;
        float nx = -dy / len;
        float ny = dx / len;
        float wob = (float) Math.sin(en.phase + en.dist / 3000f) * en.wobbleAmp * 0.35f;
        float extra;
        if (en.isDrone) {
            float curve = (float) Math.sin(en.curvePhase + en.dist / 8000f) * 1200f;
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
        b.x = wx;
        b.y = wy;
        b.born = System.currentTimeMillis();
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
        Tower tw = towers[idx];
        if (tw == null) return;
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
        if (en.hp <= 0) {
            en.dead = true;
            enemiesKilled++;
            coin += 120;
            sfx.playCoin();
        }
    }

    int pickSohidAngle() {
        float[] base = {0, 15, 25, 37, 43};
        float b = base[rnd.nextInt(base.length)];
        float jitter = rnd.nextFloat() * 6f;
        float sign = rnd.nextBoolean() ? 1 : -1;
        if (b == 0) return (int) ((rnd.nextFloat() - 0.5f) * 10f);
        return (int) (sign * (b + jitter));
    }

    Enemy makeSohid() {
        Enemy en = new Enemy();
        en.isSohid = true;
        en.sx = -3000;
        en.sy = 6000 + rnd.nextFloat() * (WORLD_H - 12000);
        en.sohidAngleDeg = pickSohidAngle();
        en.angle = (float) Math.toRadians(en.sohidAngleDeg);
        en.speedMult = 1.0f;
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
        Enemy best = null;
        float bestD = 99999999f;
        for (Enemy en : enemies) {
            if (en.dead) continue;
            float[] pos = posEnemy(en);
            float dx = pos[0] - b.x;
            float dy = pos[1] - b.y;
            float d = dx * dx + dy * dy;
            if (d < bestD) {
                bestD = d;
                best = en;
            }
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
        float dx = p2[0] - p1[0];
        float dy = p2[1] - p1[1];
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1) return new float[]{0, 0};
        float spd = S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor;
        return new float[]{ dx / len * spd, dy / len * spd };
    }

    float priceFor(int which) {
        if (which == 0) return S.mgCost();
        if (which == 1) return S.laserCost();
        return S.missileCost();
    }

    void showQuitDialog() {
        new AlertDialog.Builder(getContext()).setTitle("QUIT?").setMessage("Progress autosave. Yakin quit?")
        .setPositiveButton("QUIT", (d, w) -> { saveProgress(); ((Activity) getContext()).finish(); })
        .setNegativeButton("CANCEL", null).show();
    }

    void showRestartDialog() {
        new AlertDialog.Builder(getContext()).setTitle("RESTART?").setMessage("Map baru, progress reset.")
        .setPositiveButton("RESTART", (d, w) -> restartGame())
        .setNegativeButton("CANCEL", null).show();
    }

    void showGameOver() {
        if (gameOverShown) return;
        gameOverShown = true;
        new AlertDialog.Builder(getContext()).setTitle("MISSION FAILED").setMessage("Garuda jatuh. Main lagi map baru?")
        .setPositiveButton("MAIN LAGI - MAP BARU", (d, w) -> pickNewMapExcludeLast())
        .setNegativeButton("QUIT", (d, w) -> { ((Activity) getContext()).finish(); }).setCancelable(false).show();
    }

    void showVictory() {
        if (victoryShown) return;
        victoryShown = true;
        new AlertDialog.Builder(getContext()).setTitle("VICTORY! GARUDA MENANG!").setMessage("Map tadi: " + mapName())
        .setPositiveButton("MAIN LAGI - MAP BARU", (d, w) -> pickNewMapExcludeLast())
        .setNegativeButton("QUIT", (d, w) -> { ((Activity) getContext()).finish(); }).setCancelable(false).show();
    }

    void showResetConfirm() {
        new AlertDialog.Builder(getContext()).setTitle("RESET SETTING?").setMessage("Balik ke default?")
        .setPositiveButton("RESET", (d, w) -> {
            S.towerHealth = 1000;
            S.bulletDamage = 500;
            S.basicTowerPrice = 1000;
            S.gameSpeed = 1.0f;
            S.missileEndurance = 14.3f;
            S.playerInitialCoin = 12000;
            S.detectionRange = 16500;
            S.missileMaxSpeed = 200;
            S.enemyWalkingSpeed = 210;
            S.towerFiringRate = 1.3f;
            S.enemyPerWave = 20;
            S.waveAmount = 3;
            saveSettings();
            Toast.makeText(ctxRef, "Setting direset", Toast.LENGTH_SHORT).show();
        })
        .setNegativeButton("CANCEL", null).show();
    }

    void showSettingDialog() {
        LinearLayout lay = new LinearLayout(getContext());
        lay.setOrientation(LinearLayout.VERTICAL);
        EditText e1 = addField(lay, "towerHealth", String.valueOf(S.towerHealth));
        EditText e2 = addField(lay, "bulletDamage", String.valueOf(S.bulletDamage));
        EditText e3 = addField(lay, "basicTowerPrice", String.valueOf(S.basicTowerPrice));
        EditText e4 = addField(lay, "gameSpeed", String.valueOf(S.gameSpeed));
        EditText e5 = addField(lay, "missileEndurance", String.valueOf(S.missileEndurance));
        EditText e6 = addField(lay, "coin", String.valueOf(S.playerInitialCoin));
        EditText e7 = addField(lay, "detection", String.valueOf(S.detectionRange));
        EditText e8 = addField(lay, "missileSpeed", String.valueOf(S.missileMaxSpeed));
        EditText e9 = addField(lay, "enemySpeed", String.valueOf(S.enemyWalkingSpeed));
        EditText e10 = addField(lay, "fireRate", String.valueOf(S.towerFiringRate));
        EditText e11 = addField(lay, "enemyPerWave", String.valueOf(S.enemyPerWave));
        EditText e12 = addField(lay, "waveAmount", String.valueOf(S.waveAmount));
        new AlertDialog.Builder(getContext()).setTitle("SETTING").setView(lay)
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
                Toast.makeText(ctxRef, "Setting disimpen! RESTART ben kepake.", Toast.LENGTH_SHORT).show();
            } catch (Exception ex) { Toast.makeText(ctxRef, "Input salah", Toast.LENGTH_SHORT).show(); }
        })
        .setNeutralButton("RESET", (d, w) -> showResetConfirm())
        .setNegativeButton("CANCEL", null).show();
    }

    EditText addField(LinearLayout lay, String label, String val) {
        TextView t = new TextView(getContext());
        t.setText(label);
        lay.addView(t);
        EditText e = new EditText(getContext());
        e.setText(val);
        e.setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        lay.addView(e);
        return e;
    }

    void showBuildDialog(int idx) {
        String[] items = {
            "MG - " + (int) S.mgCost() + " coin | Dmg " + (int) S.mgDamage() + "/bullet x3 | Range " + (int) S.mgRange() + " | HP " + (int) S.mgHp(),
            "LASER - " + (int) S.laserCost() + " coin | Dmg " + (int) S.laserDamage() + "/zap | Range " + (int) S.laserRange() + " | HP " + (int) S.laserHp(),
            "MISSILE - " + (int) S.missileCost() + " coin | Dmg " + (int) S.missileDamage() + "/missile x2 | Range " + (int) S.missileRange() + " | HP " + (int) S.missileHp()
        };
        new AlertDialog.Builder(getContext()).setTitle("Pilih Interceptor - Coin: " + coin).setItems(items, (d, which) -> {
            float price = priceFor(which);
            if (coin < price) { Toast.makeText(getContext(), "Coin kurang!", Toast.LENGTH_SHORT).show(); return; }
            coin -= price;
            Tower tw = new Tower();
            tw.type = which;
            tw.level = 1;
            if (which == 0) { tw.damage = S.mgDamage(); tw.range = S.mgRange(); tw.maxHp = S.mgHp(); }
            else if (which == 1) { tw.damage = S.laserDamage(); tw.range = S.laserRange(); tw.maxHp = S.laserHp(); }
            else { tw.damage = S.missileDamage(); tw.range = S.missileRange(); tw.maxHp = S.missileHp(); }
            tw.hp = tw.maxHp;
            tw.fireRate = S.towerFiringRate;
            tw.lastShot = 0;
            tw.value = price;
            towers[idx] = tw;
            saveProgress();
            invalidate();
        }).setNegativeButton("CANCEL", null).show();
    }

    void showTowerDialog(int idx) {
        Tower tw = towers[idx];
        if (tw == null) return;
        String[] items = {"UPGRADE Lv." + (tw.level + 1) + " - " + (int) (tw.value * 0.8f) + " coin", "SELL - dapat " + (int) (tw.value * 0.78f) + " coin"};
        new AlertDialog.Builder(getContext()).setTitle("Interceptor Lv." + tw.level + " HP " + (int) tw.hp + "/" + (int) tw.maxHp).setItems(items, (d, which) -> {
            if (which == 0) {
                if (tw.level >= 4) { Toast.makeText(getContext(), "Max Lv.4", Toast.LENGTH_SHORT).show(); return; }
                int cost = (int) (tw.value * 0.8f);
                if (coin < cost) { Toast.makeText(getContext(), "Coin kurang!", Toast.LENGTH_SHORT).show(); return; }
                coin -= cost;
                tw.level++;
                tw.value += cost;
                tw.damage *= 1.6f;
                tw.maxHp *= 1.4f;
                tw.hp = tw.maxHp;
                tw.fireRate *= 1.15f;
            } else {
                coin += (int) (tw.value * 0.78f);
                towers[idx] = null;
            }
            saveProgress();
            invalidate();
        }).setNegativeButton("CANCEL", null).show();
    }
            static class SoundFX {
        AudioTrack at;
        int sr = 8000;
        boolean ok = false;
        SoundFX() {
            try {
                int buf = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
                at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf, AudioTrack.MODE_STREAM);
                at.play();
                ok = true;
            } catch (Exception e) {
                ok = false;
            }
        }
        void playTone(float freq, int durMs, int vol) {
            if (!ok) return;
            try {
                int n = (int) (sr * durMs / 1000f);
                short[] buf = new short[n];
                for (int i = 0; i < n; i++) {
                    double t = (double) i / sr;
                    double env = 1.0 - (double) i / n;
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
            if (!ok) return;
            try {
                int n = (int) (sr * 0.4f);
                short[] buf = new short[n];
                for (int i = 0; i < n; i++) {
                    double env = 1.0 - (double) i / n;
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
    
    boolean hit(RectF r, float x, float y) {
        if (r == null) return false;
        return r.contains(x, y);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        lastInteract = System.currentTimeMillis();
        if (e.getPointerCount() == 2 && e.getActionMasked() == MotionEvent.ACTION_MOVE) {
            float dx = e.getX(0) - e.getX(1);
            float dy = e.getY(0) - e.getY(1);
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (lastDist > 0 && d > 0) {
                float scale = d / lastDist;
                float nx = getWidth() / 2 + (lastX - getWidth() / 2) * scale;
                float ny = getHeight() / 2 + (lastY - getHeight() / 2) * scale;
                zoom = Math.max(0.6f, Math.min(2.5f, zoom * scale));
                offX += (lastX - nx) * 0.5f;
                offY += (lastY - ny) * 0.5f;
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
            long now = System.currentTimeMillis();
            long pressDur = now - pressDownTime;
            // REV BARU - Tap placeholder kosong = ADD TOWER, kapanpun, didahulukan
            {
                float scX0 = (e.getX() - getWidth() / 2 - offX) / zoom + getWidth() / 2;
                float scY0 = (e.getY() - getHeight() / 2 - offY) / zoom + getHeight() / 2;
                float wx0 = scX0 / getWidth() * WORLD_W;
                float wy0 = scY0 / getHeight() * WORLD_H;
                for (int i = 0; i < 20; i++) {
                    float ddx = wx0 - slots[i][0];
                    float ddy = wy0 - slots[i][1];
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
            float scX = (e.getX() - getWidth() / 2 - offX) / zoom + getWidth() / 2;
            float scY = (e.getY() - getHeight() / 2 - offY) / zoom + getHeight() / 2;
            float wx = scX / getWidth() * WORLD_W;
            float wy = scY / getHeight() * WORLD_H;
            for (int i = 0; i < 20; i++) {
                float ddx = wx - slots[i][0];
                float ddy = wy - slots[i][1];
                if (Math.sqrt(ddx * ddx + ddy * ddy) < 5000) {
                    if (towers[i] == null) showBuildDialog(i);
                    else showTowerDialog(i);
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

    void spawnWave() {
        spawnedInWave = 0;
        cleverSpawnedInWave = 0;
        rollCleverTarget();
        rollSohidTarget();
        sohidSpawnTimer = 0;
        spawnTimer = 0;
    }

    void update(float dt, float speedMultiplier) {
        long now = System.currentTimeMillis();
        if (System.currentTimeMillis() - lastSave > 10000) {
            lastSave = System.currentTimeMillis();
            saveProgress();
        }
                if (!splashDone) {
            if (now - splashStart > 7000) {
                splashDone = true;
                gameplayStartTime = now + 2000;
            }
            return;
        }
        if (waitingForGoPlay) return;
        if (paused) return;
        if (gameOver || victory) return;
        if (now < gameplayStartTime) return;
        if (now - lastInteract > 4500) buttonsVisible = false;
        else buttonsVisible = true;
        if (spawnedInWave < S.enemyPerWave) {
            spawnTimer += dt;
            if (spawnTimer > 1.0f) {
                spawnTimer = 0;
                Enemy en = new Enemy();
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
        if (sohidSpawnedInWave < sohidTargetInWave) {
            sohidSpawnTimer += dt;
            if (sohidSpawnTimer > 1.8f) {
                sohidSpawnTimer = 0;
                enemies.add(makeSohid());
                sohidSpawnedInWave++;
            }
        }
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy en = enemies.get(i);
            if (en.dead) {
                if (en.isSohid) makeBoom(en.sx, en.sy);
                else {
                    float[] pp = posEnemy(en);
                    makeBoom(pp[0], pp[1]);
                }
                enemies.remove(i);
                continue;
            }
            if (en.isSohid) {
                en.sx += Math.cos(en.angle) * S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * dt * speedMultiplier;
                en.sy += Math.sin(en.angle) * S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * dt * speedMultiplier;
                en.distToNextTurn -= S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * dt * speedMultiplier;
                if (en.distToNextTurn <= 0 && en.turnsLeft > 0) {
                    en.turnsLeft--;
                    en.distToNextTurn = 9000 + rnd.nextFloat() * 9000;
                    float curDeg = (float) Math.toDegrees(en.angle);
                    if (en.sx < WORLD_W * 0.3f) curDeg += 30 + rnd.nextFloat() * 40;
                    else if (en.sx > WORLD_W * 0.7f) curDeg -= 30 + rnd.nextFloat() * 40;
                    else curDeg += (rnd.nextBoolean() ? 1 : -1) * (20 + rnd.nextFloat() * 30);
                    en.angle = (float) Math.toRadians(curDeg);
                }
                if (en.sx > WORLD_W + 5000 || en.sy < -5000 || en.sy > WORLD_H + 5000 || en.sx < -5000) {
                    en.dead = true;
                    escaped++;
                    lives--;
                }
                if (en.isWaiting) {
                    if (System.currentTimeMillis() > en.waitTimer) en.isWaiting = false;
                    continue;
                }
                continue;
            }
            en.dist += S.enemyWalkingSpeed * 0.36f * S.gameSpeed * en.speedFactor * en.speedMult * dt * speedMultiplier;
            if (en.isDrone) {
                if (en.droneState == 0) {
                    en.smoothLane += (en.targetLane - en.smoothLane) * 0.03f;
                    if (System.currentTimeMillis() > en.droneTimer) {
                        en.droneState = 1;
                        en.droneTimer = System.currentTimeMillis() + 800 + rnd.nextInt(1500);
                        en.hasBomb = true;
                    }
                } else if (en.droneState == 1) {
                    float[] pp = posEnemy(en);
                    int targetTower = -1;
                    float bestD = 99999999f;
                    for (int ti = 0; ti < 20; ti++) {
                        if (towers[ti] == null) continue;
                        float dx = slots[ti][0] - pp[0];
                        float dy = slots[ti][1] - pp[1];
                        float d = dx * dx + dy * dy;
                        if (d < bestD) {
                            bestD = d;
                            targetTower = ti;
                        }
                    }
                    if (targetTower != -1 && bestD < 12000 * 12000) {
                        CBomb cb = new CBomb();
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
        for (int ti = 0; ti < 20; ti++) {
            Tower tw = towers[ti];
            if (tw == null) continue;
            if (now - tw.lastShot < 1000 / (tw.fireRate * S.towerFiringRate)) continue;
            Enemy best = null;
            float bestD = 99999999f;
            for (Enemy en : enemies) {
                if (en.dead) continue;
                float[] pp = posEnemy(en);
                float dx = pp[0] - slots[ti][0];
                float dy = pp[1] - slots[ti][1];
                float d = dx * dx + dy * dy;
                if (d < bestD && d < tw.range * tw.range) {
                    bestD = d;
                    best = en;
                }
            }
            if (best == null) continue;
            tw.lastShot = now;
            float[] tp = posEnemy(best);
            if (tw.type == 0) {
                for (int k = 0; k < 3; k++) {
                    Bullet b = new Bullet();
                    b.x = slots[ti][0];
                    b.y = slots[ti][1];
                    float ang = (float) Math.atan2(tp[1] - slots[ti][1], tp[0] - slots[ti][0]) + (k - 1) * 0.12f;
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
                Beam bm = new Beam();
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
                    Bullet b = new Bullet();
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
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet b = bullets.get(i);
            b.age += dt * speedMultiplier;
            if (b.delay > 0) {
                b.delay -= dt * speedMultiplier;
                continue;
            }
            if (b.age > b.life) {
                bullets.remove(i);
                continue;
            }
            if (b.type == 0) {
                b.x += b.vx * dt * speedMultiplier;
                b.y += b.vy * dt * speedMultiplier;
                for (Enemy en : enemies) {
                    if (en.dead) continue;
                    float[] pp = posEnemy(en);
                    float dx = pp[0] - b.x;
                    float dy = pp[1] - b.y;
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
                        float[] lp = loiterPoint(b.loiterIdx);
                        float dx = lp[0] - b.x;
                        float dy = lp[1] - b.y;
                        float d = (float) Math.sqrt(dx * dx + dy * dy);
                        if (d < 1500) {
                            float ang2 = (float) Math.atan2(dy, dx) + 0.05f;
                            b.vx = (float) Math.cos(ang2) * S.missileMaxSpeed * 60;
                            b.vy = (float) Math.sin(ang2) * S.missileMaxSpeed * 60;
                        } else {
                            b.vx = dx / d * S.missileMaxSpeed * 60;
                            b.vy = dy / d * S.missileMaxSpeed * 60;
                        }
                        b.x += b.vx * dt * speedMultiplier;
                        b.y += b.vy * dt * speedMultiplier;
                        continue;
                    }
                }
                float[] tp2 = posEnemy(b.target);
                float dx2 = tp2[0] - b.x;
                float dy2 = tp2[1] - b.y;
                float d2 = (float) Math.sqrt(dx2 * dx2 + dy2 * dy2);
                if (d2 < 2000) {
                    damageEnemy(b.target, b.dmg);
                    makeBoom(b.x, b.y);
                    bullets.remove(i);
                    continue;
                }
                float desired = (float) Math.atan2(dy2, dx2);
                float diff = desired - b.angle;
                while (diff > Math.PI) diff -= 2 * Math.PI;
                while (diff < -Math.PI) diff += 2 * Math.PI;
                b.angle += Math.max(-2.5f * dt * speedMultiplier, Math.min(2.5f * dt * speedMultiplier, diff));
                float spd = S.missileMaxSpeed * 60 * Math.min(1f, b.age * 2f + 0.2f);
                b.vx = (float) Math.cos(b.angle) * spd;
                b.vy = (float) Math.sin(b.angle) * spd;
                b.x += b.vx * dt * speedMultiplier;
                b.y += b.vy * dt * speedMultiplier;
            }
        }
                for (int i = beams.size() - 1; i >= 0; i--) {
            Beam bm = beams.get(i);
            if (now > bm.endTime) {
                beams.remove(i);
                continue;
            }
            if (bm.target == null || bm.target.dead) {
                beams.remove(i);
                continue;
            }
            float[] tp3 = posEnemy(bm.target);
            bm.x2 = tp3[0];
            bm.y2 = tp3[1];
            if (now >= bm.nextTick) {
                bm.nextTick = now + 100;
                damageEnemy(bm.target, bm.dmgPerTick);
            }
        }
        for (int i = cBombs.size() - 1; i >= 0; i--) {
            CBomb cb = cBombs.get(i);
            float dx = cb.tx - cb.x;
            float dy = cb.ty - cb.y;
            float d = (float) Math.sqrt(dx * dx + dy * dy);
            if (d < 800) {
                damageTower(cb.towerIdx, cb.dmg);
                makeBoom(cb.x, cb.y);
                cBombs.remove(i);
                continue;
            }
            cb.x += dx / d * cb.speed * dt * speedMultiplier;
            cb.y += dy / d * cb.speed * dt * speedMultiplier;
        }
        for (int i = ebullets.size() - 1; i >= 0; i--) {
            EBullet eb = ebullets.get(i);
            eb.life -= dt;
            if (eb.life <= 0) {
                ebullets.remove(i);
                continue;
            }
            eb.x += eb.vx * dt * speedMultiplier;
            eb.y += eb.vy * dt * speedMultiplier;
            float dx = slots[eb.towerIdx][0] - eb.x;
            float dy = slots[eb.towerIdx][1] - eb.y;
            if (dx * dx + dy * dy < 1500 * 1500) {
                damageTower(eb.towerIdx, eb.dmg);
                ebullets.remove(i);
            }
        }
        for (int i = booms.size() - 1; i >= 0; i--) {
            Boom b = booms.get(i);
            if (now - b.born > 900) booms.remove(i);
        }
        if (spawnedInWave >= S.enemyPerWave && sohidSpawnedInWave >= sohidTargetInWave && enemies.isEmpty()) {
            if (wave >= S.waveAmount) {
                victory = true;
                showVictory();
            } else {
                wave++;
                spawnWave();
            }
        }
        if (lives <= 0 && !gameOver) {
            gameOver = true;
            showGameOver();
        }
    }

    void drawButton(Canvas cv, RectF r, String txt, int col) {
        p.setColor(col);
        p.setStyle(Paint.Style.FILL);
        cv.drawRoundRect(r, 18, 18, p);
        p.setColor(Color.WHITE);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3);
        cv.drawRoundRect(r, 18, 18, p);
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(32);
        p.setTextAlign(Paint.Align.CENTER);
        cv.drawText(txt, r.centerX(), r.centerY() + 12, p);
    }

    void drawCenterText(Canvas cv, String txt, float x, float y, float size, int col) {
        p.setColor(col);
        p.setTextSize(size);
        p.setTextAlign(Paint.Align.CENTER);
        p.setStyle(Paint.Style.FILL);
        cv.drawText(txt, x, y, p);
    }

    void drawMap(Canvas cv) {
        Bitmap m = maps[mapId];
        if (m != null) {
            Rect dst = new Rect(0, 0, getWidth(), getHeight());
            cv.drawBitmap(m, null, dst, p);
        } else {
            cv.drawColor(Color.rgb(20, 60, 20));
        }
    }

    void drawStats(Canvas cv) {
        if (!statsVisible) return;
        p.setColor(Color.argb(160, 0, 0, 0));
        p.setStyle(Paint.Style.FILL);
        cv.drawRect(10, 10, 520, 180, p);
        p.setColor(Color.WHITE);
        p.setTextSize(30);
        p.setTextAlign(Paint.Align.LEFT);
        cv.drawText("Coin: " + coin, 25, 50, p);
        cv.drawText("Wave: " + wave + "/" + S.waveAmount, 25, 85, p);
        cv.drawText("Lives: " + lives + " | Kills: " + enemiesKilled, 25, 120, p);
        cv.drawText(mapName() + " | " + VERSION, 25, 155, p);
    }

    void drawSlots(Canvas cv) {
        for (int i = 0; i < 20; i++) {
            float px = sx(slots[i][0]);
            float py = sy(slots[i][1]);
            Tower tw = towers[i];
            if (tw == null) {
                p.setColor(Color.argb(120, 0, 150, 255));
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(px, py, 38, p);
                p.setColor(Color.WHITE);
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3);
                cv.drawCircle(px, py, 38, p);
                p.setStyle(Paint.Style.FILL);
                p.setTextSize(28);
                p.setTextAlign(Paint.Align.CENTER);
                cv.drawText("+", px, py + 10, p);
            } else {
                float r = 52 + tw.level * 4;
                p.setColor(Color.argb(90, 0, 0, 0));
                p.setStyle(Paint.Style.FILL);
                cv.drawOval(new RectF(px - r - 6, py - 14, px + r + 6, py + 14), p);
                Bitmap ic = null;
                if (tw.type >= 0 && tw.type < 3) {
                    int lv = Math.max(0, Math.min(2, tw.level - 1));
                    ic = towerIcons[tw.type][lv];
                }
                if (ic != null) {
                    Rect dst = new Rect((int) (px - r), (int) (py - r), (int) (px + r), (int) (py + r));
                    cv.drawBitmap(ic, null, dst, p);
                } else {
                    if (tw.type == 0) p.setColor(Color.rgb(255, 200, 0));
                    else if (tw.type == 1) p.setColor(Color.rgb(0, 200, 255));
                    else p.setColor(Color.rgb(255, 60, 60));
                    p.setStyle(Paint.Style.FILL);
                    cv.drawCircle(px, py, r, p);
                }
                float hpFrac = tw.maxHp > 0 ? tw.hp / tw.maxHp : 0;
                p.setColor(Color.rgb(200, 0, 0));
                cv.drawRect(px - 50, py - r - 18, px + 50, py - r - 8, p);
                p.setColor(Color.rgb(0, 220, 0));
                cv.drawRect(px - 50, py - r - 18, px - 50 + 100 * hpFrac, py - r - 8, p);
                p.setColor(Color.WHITE);
                p.setTextSize(24);
                p.setTextAlign(Paint.Align.CENTER);
                cv.drawText("Lv" + tw.level, px, py + r + 26, p);
            }
        }
    }

    void drawEnemies(Canvas cv) {
        for (Enemy en : enemies) {
            if (en.dead) continue;
            float[] pp = posEnemy(en);
            float px = sx(pp[0]);
            float py = sy(pp[1]);
            if (en.isSohid) {
                p.setColor(Color.rgb(255, 255, 255));
                p.setStyle(Paint.Style.FILL);
                cv.save();
                cv.translate(px, py);
                cv.rotate((float) Math.toDegrees(en.angle));
                cv.drawRect(-55, -18, 55, 18, p);
                cv.drawCircle(55, 0, 14, p);
                p.setColor(Color.rgb(255, 0, 0));
                cv.drawCircle(-40, 0, 10, p);
                cv.restore();
            } else if (en.isDrone) {
                p.setColor(Color.rgb(180, 180, 180));
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(px, py, 38, p);
                p.setColor(Color.rgb(60, 60, 60));
                cv.drawCircle(px, py, 16, p);
                p.setColor(Color.rgb(255, 0, 0));
                cv.drawCircle(px - 12, py - 12, 8, p);
            } else {
                p.setColor(Color.rgb(255, 80, 80));
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(px, py, 34, p);
                p.setColor(Color.rgb(255, 255, 255));
                cv.drawCircle(px, py, 16, p);
            }
            float hpF = en.maxHp > 0 ? en.hp / en.maxHp : 0;
            p.setColor(Color.rgb(200, 0, 0));
            cv.drawRect(px - 40, py - 58, px + 40, py - 48, p);
            p.setColor(Color.rgb(0, 220, 0));
            cv.drawRect(px - 40, py - 58, px - 40 + 80 * hpF, py - 48, p);
        }
    }

    void drawBullets(Canvas cv) {
        for (Bullet b : bullets) {
            float px = sx(b.x);
            float py = sy(b.y);
            if (b.type == 0) {
                p.setColor(Color.rgb(255, 220, 0));
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(px, py, 10, p);
            } else if (b.type == 2) {
                p.setColor(Color.rgb(255, 255, 255));
                p.setStyle(Paint.Style.FILL);
                cv.save();
                cv.translate(px, py);
                cv.rotate((float) Math.toDegrees(b.angle));
                cv.drawRect(-28, -8, 28, 8, p);
                p.setColor(Color.rgb(255, 120, 0));
                cv.drawCircle(-28, 0, 10, p);
                cv.restore();
            }
        }
        for (Beam bm : beams) {
            p.setColor(Color.rgb(0, 240, 255));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(6);
            cv.drawLine(sx(bm.x1), sy(bm.y1), sx(bm.x2), sy(bm.y2), p);
            p.setStyle(Paint.Style.FILL);
        }
        for (CBomb cb : cBombs) {
            p.setColor(Color.rgb(255, 0, 0));
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(sx(cb.x), sy(cb.y), 16, p);
        }
        for (EBullet eb : ebullets) {
            p.setColor(Color.rgb(255, 100, 0));
            p.setStyle(Paint.Style.FILL);
            cv.drawCircle(sx(eb.x), sy(eb.y), 12, p);
        }
    }

    void drawBooms(Canvas cv) {
        long now = System.currentTimeMillis();
        for (Boom b : booms) {
            float age = (now - b.born) / 900f;
            if (age > 1) age = 1;
            float px = sx(b.x);
            float py = sy(b.y);
            for (float[] pt : b.parts) {
                float lx = px + sx(pt[0] * age) - sx(0);
                float ly = py + sy(pt[1] * age) - sy(0);
                p.setColor((int) pt[2]);
                p.setStyle(Paint.Style.FILL);
                cv.drawCircle(lx, ly, 18 * (1 - age) + 6, p);
            }
            for (float[] bb : b.bubbles) {
                float lx = px + sx(bb[0] * age) - sx(0);
                float ly = py + sy(bb[1] * age) - sy(0);
                p.setColor(Color.argb(120, 200, 200, 200));
                p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(3);
                cv.drawCircle(lx, ly, bb[2] * 0.02f * (0.5f + age), p);
                p.setStyle(Paint.Style.FILL);
            }
        }
    }

    @Override
    protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        if (!splashDone) {
            cv.drawColor(Color.rgb(10, 20, 40));
            drawCenterText(cv, "GARUDA", getWidth() / 2, getHeight() / 2 - 60, 120, Color.WHITE);
            drawCenterText(cv, "TOWER DEFENSE", getWidth() / 2, getHeight() / 2 + 20, 56, Color.rgb(255, 220, 0));
            drawCenterText(cv, VERSION, getWidth() / 2, getHeight() / 2 + 90, 36, Color.rgb(180, 180, 180));
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastInteract > 4500) buttonsVisible = false;
        else buttonsVisible = true;
        update(0.016f, 1.0f);
        cv.save();
        cv.translate(getWidth() / 2 + offX, getHeight() / 2 + offY);
        cv.scale(zoom, zoom);
        cv.translate(-getWidth() / 2, -getHeight() / 2);
        drawMap(cv);
        drawSlots(cv);
        drawEnemies(cv);
        drawBullets(cv);
        drawBooms(cv);
        cv.restore();
        drawStats(cv);
        float W = getWidth();
        float H = getHeight();
        float tbw = 150;
        float tbh = 90;
        if (buttonsVisible) {
            btnQuit = new RectF(W - tbw - 15, 15, W - 15, 15 + tbh);
            drawButton(cv, btnQuit, "QUIT", Color.rgb(180, 30, 30));
            btnPause = new RectF(W - 2 * tbw - 30, 15, W - tbw - 30, 15 + tbh);
            drawButton(cv, btnPause, paused ? "PLAY" : "PAUSE", Color.rgb(80, 80, 80));
            btnSetting = new RectF(W - 3 * tbw - 45, 15, W - 2 * tbw - 45, 15 + tbh);
            drawButton(cv, btnSetting, "SETTING", Color.rgb(60, 120, 60));
            btnRestart = new RectF(W - 4 * tbw - 60, 15, W - 3 * tbw - 60, 15 + tbh);
            drawButton(cv, btnRestart, "RESTART", Color.rgb(180, 120, 0));
        }
        float abw = 240;
        float abh = 90;
        btnGoPlay = new RectF(W - abw - 15, H - abh - 15, W - 15, H - 15);
        if (waitingForGoPlay) {
            drawButton(cv, btnGoPlay, "(( Go Play! ))", Color.rgb(0, 160, 0));
        }
        // + TOWER dihapus - gantine tap placeholder
        btnStats = new RectF(15, H - abh - 15, 15 + abw, H - 15);
        drawButton(cv, btnStats, statsVisible ? "HIDE STAT" : "SHOW STAT", Color.rgb(80, 80, 80));
        if (waitingForGoPlay) {
            drawCenterText(cv, "Tap (( Go Play! )) pojok kanan bawah", W / 2, H / 2 + 120, 44, Color.WHITE);
        }
        if (paused) {
            drawCenterText(cv, "PAUSED", W / 2, H / 2, 100, Color.WHITE);
        }
        if (gameOver) {
            drawCenterText(cv, "MISSION FAILED", W / 2, H / 2, 80, Color.RED);
        }
        if (victory) {
            drawCenterText(cv, "VICTORY!", W / 2, H / 2, 100, Color.rgb(255, 220, 0));
        }
        postInvalidateDelayed(16);
    }
}
