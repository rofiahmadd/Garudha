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

    public static class S {
        public static int basicTowerPrice = 100;
        public static int enemyBaselineStrength = 600;
        public static int mgDamage = 64;
        public static int laserDamage = 77;
        public static int missileDamage = 180;
        public static float towerFiringRate = 1.3f;
        public static float enemyWalkingSpeed = 200;
        public static int enemyPerWave = 20;
        public static int waveAmount = 3;
        public static float missileMaxSpeed = 205;
        public static float missileEndurance = 14.5f;
        public static int playerInitialCoin = 700;
    }

    static class SoundFX {
        long lastMissile = 0;
        void playKaboom() { playNoise(0.45f, 350); }
        void playLaser() { playSweep(0.35f, 1400, 250, 110); }
        void playMG() { playBurst(0.35f, 3); }
        void playMissile() {
            long now = System.currentTimeMillis();
            if (now - lastMissile < 900) return;
            lastMissile = now;
            playWhirr(0.34f, 700);
        }
        void playNoise(float vol, int ms) {
            new Thread(() -> {
                try {
                    int sr = 22050, n = sr * ms / 1000;
                    short[] buf = new short[n];
                    Random r = new Random();
                    for (int i = 0; i < n; i++) {
                        float decay = 1f - (float) i / n;
                        buf[i] = (short) ((r.nextFloat() * 2 - 1) * 16000 * vol * decay);
                    }
                    AudioTrack t = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf.length * 2, AudioTrack.MODE_STATIC);
                    t.write(buf, 0, buf.length); t.play(); Thread.sleep(ms + 20); t.release();
                } catch (Exception e) { }
            }).start();
        }
        void playSweep(float vol, int f1, int f2, int ms) {
            new Thread(() -> {
                try {
                    int sr = 22050, n = sr * ms / 1000;
                    short[] buf = new short[n];
                    for (int i = 0; i < n; i++) {
                        float t = (float) i / n;
                        float f = f1 + (f2 - f1) * t;
                        buf[i] = (short) (Math.sin(2 * Math.PI * f * i / sr) * 14000 * vol * (1 - t));
                    }
                    AudioTrack at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf.length * 2, AudioTrack.MODE_STATIC);
                    at.write(buf, 0, buf.length); at.play(); Thread.sleep(ms + 20); at.release();
                } catch (Exception e) { }
            }).start();
        }
        void playBurst(float vol, int shots) {
            new Thread(() -> {
                try {
                    for (int s = 0; s < shots; s++) {
                        int sr = 22050, n = sr * 60 / 1000;
                        short[] buf = new short[n];
                        Random r = new Random();
                        for (int i = 0; i < n; i++) buf[i] = (short) ((r.nextFloat() * 2 - 1) * 13000 * vol * (1f - (float) i / n));
                        AudioTrack at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf.length * 2, AudioTrack.MODE_STATIC);
                        at.write(buf, 0, buf.length); at.play(); Thread.sleep(70); at.release();
                    }
                } catch (Exception e) { }
            }).start();
        }
        void playWhirr(float vol, int ms) {
            new Thread(() -> {
                try {
                    int sr = 22050, n = sr * ms / 1000;
                    short[] buf = new short[n];
                    for (int i = 0; i < n; i++) {
                        float t = (float) i / n;
                        float f = 280 + (float) Math.sin(t * Math.PI) * 420 + t * 180;
                        float env = (float) Math.sin(t * Math.PI);
                        buf[i] = (short) (Math.sin(2 * Math.PI * f * i / sr) * 12000 * vol * env);
                    }
                    AudioTrack at = new AudioTrack(AudioManager.STREAM_MUSIC, sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT, buf.length * 2, AudioTrack.MODE_STATIC);
                    at.write(buf, 0, buf.length); at.play(); Thread.sleep(ms + 20); at.release();
                } catch (Exception e) { }
            }).start();
        }
    }
    SoundFX sfx = new SoundFX();

    float WORLD_W = 100000, WORLD_H = 40000;
    Bitmap[] maps = new Bitmap[4];
    Bitmap[][] towerIcons = new Bitmap[3][3];
    int mapId = 0;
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
    boolean hudVisible = false;
    long lastSave = 0;
    Context ctxRef;
    int sohidTargetInWave = 5;
    int sohidSpawnedInWave = 0;
    float sohidSpawnTimer = 0;
    long pressStartTime = 0;
    float pressStartX = 0, pressStartY = 0;
    boolean pressHolding = false;
    boolean pressHoldFired = false;
    Runnable pressHoldRunnable = null;

    static class Enemy {
        float dist; float hp; float maxHp; boolean dead; float phase; float wobbleAmp;
        boolean isDrone = false; int droneState = 0; long droneTimer = 0; float sideLane = 0;
        boolean isSohid = false;
        float sx, sy; float angle; float speedMult;
        int turnsLeft; float distToNextTurn;
        float sohidAngleDeg;
    }
    ArrayList<Enemy> enemies = new ArrayList<>();
    float spawnTimer = 0;
    static class Tower { int type; int level; float value; float damage; float range; long lastShot; }
    Tower[] towers = new Tower[20];
    static class Bullet { float x, y, vx, vy; float life; int type; Enemy target; float age; float angle; }
    ArrayList<Bullet> bullets = new ArrayList<>();
    static class Beam { float x1, y1, x2, y2; long born; }
    ArrayList<Beam> beams = new ArrayList<>();
    static class Boom { float x, y; long born; ArrayList<float[]> parts = new ArrayList<>(); ArrayList<float[]> bubbles = new ArrayList<>(); }
    ArrayList<Boom> booms = new ArrayList<>();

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
        // FULL SAVE: coba load dulu, nek ono save mid-game, lanjutno. Nek ora ono, game anyar.
        boolean loaded = false;
        try { loaded = loadProgress(); } catch (Exception e) { loaded = false; }
        if (!loaded) pickNewMap();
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
    float rollSohidSpeed() { return 2.85f + rnd.nextFloat() * 2.92f; }

    Enemy makeSohid() {
        Enemy en = new Enemy();
        en.isSohid = true;
        en.sx = -3000;
        en.sy = 6000 + rnd.nextFloat() * (WORLD_H - 12000);
        en.sohidAngleDeg = pickSohidAngle();
        en.angle = (float) Math.toRadians(en.sohidAngleDeg);
        en.speedMult = rollSohidSpeed();
        en.turnsLeft = 3 + rnd.nextInt(5);
        en.distToNextTurn = 9000 + rnd.nextFloat() * 9000;
        en.maxHp = S.enemyBaselineStrength * (0.20f + rnd.nextFloat() * 0.15f);
        en.hp = en.maxHp;
        en.phase = rnd.nextFloat() * 6.28f;
        return en;
    }

    // ============ FULL SAVE - KABEH KONDISI ============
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
            ed.putBoolean("paused", paused);
            ed.putFloat("spawnTimer", spawnTimer);
            ed.putFloat("sohidSpawnTimer", sohidSpawnTimer);
            // Towers: type:level:value:damage:range
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 20; i++) {
                if (towers[i] == null) sb.append("x,");
                else sb.append(towers[i].type).append(":").append(towers[i].level).append(":").append((int) towers[i].value).append(":").append((int) towers[i].damage).append(":").append((int) towers[i].range).append(",");
            }
            ed.putString("towers", sb.toString());
            // Slots
            StringBuilder sb2 = new StringBuilder();
            for (int i = 0; i < 20; i++) sb2.append((int) slots[i][0]).append(":").append((int) slots[i][1]).append(",");
            ed.putString("slots", sb2.toString());
            // ENEMIES - kabeh sing isih urip, posisi terakhir
            // format per musuh: kind|dist|hp|maxHp|phase|wobble|sideLane|droneState|droneTimerLeft|sx|sy|angleDeg|speedMult|turnsLeft|distToNextTurn
            // kind: 0=biasa, 1=Clever, 2=Sohid
            StringBuilder sbE = new StringBuilder();
            long now = System.currentTimeMillis();
            for (Enemy en : enemies) {
                if (en.dead) continue;
                int kind = en.isSohid ? 2 : (en.isDrone ? 1 : 0);
                long droneLeft = en.droneTimer > now ? (en.droneTimer - now) : 0;
                sbE.append(kind).append("|")
                    .append((int) en.dist).append("|")
                    .append((int) en.hp).append("|").append((int) en.maxHp).append("|")
                    .append(en.phase).append("|").append((int) en.wobbleAmp).append("|").append((int) en.sideLane).append("|")
                    .append(en.droneState).append("|").append(droneLeft).append("|")
                    .append((int) en.sx).append("|").append((int) en.sy).append("|")
                    .append(en.sohidAngleDeg).append("|").append(en.speedMult).append("|")
                    .append(en.turnsLeft).append("|").append((int) en.distToNextTurn)
                    .append(";");
            }
            ed.putString("enemies", sbE.toString());
            ed.apply();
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
            paused = sp.getBoolean("paused", false);
            spawnTimer = sp.getFloat("spawnTimer", 0);
            sohidSpawnTimer = sp.getFloat("sohidSpawnTimer", 1.0f);
            gameOver = false; gameOverShown = false; victory = false; victoryShown = false;
            zoom = 1.0f; offX = 0; offY = 0;
            hudVisible = false; lastInteract = System.currentTimeMillis();
            // Slots dulu, baru towers
            String ss = sp.getString("slots", "");
            if (!ss.isEmpty()) {
                String[] arr = ss.split(",");
                for (int i = 0; i < 20 && i < arr.length; i++) {
                    String[] d = arr[i].split(":");
                    if (d.length >= 2) { slots[i][0] = Float.parseFloat(d[0]); slots[i][1] = Float.parseFloat(d[1]); }
                }
            } else {
                randomizeSlots();
            }
            String ts = sp.getString("towers", "");
            for (int i = 0; i < 20; i++) towers[i] = null;
            if (!ts.isEmpty()) {
                String[] arr = ts.split(",");
                for (int i = 0; i < 20 && i < arr.length; i++) {
                    if (arr[i].equals("x")) { towers[i] = null; continue; }
                    String[] d = arr[i].split(":");
                    if (d.length >= 5) {
                        Tower tw = new Tower();
                        tw.type = Integer.parseInt(d[0]); tw.level = Integer.parseInt(d[1]);
                        tw.value = Float.parseFloat(d[2]); tw.damage = Float.parseFloat(d[3]); tw.range = Float.parseFloat(d[4]);
                        towers[i] = tw;
                    }
                }
            }
            // ENEMIES - restore posisi terakhir persis
            enemies.clear(); bullets.clear(); beams.clear(); booms.clear();
            String es = sp.getString("enemies", "");
            if (es != null && !es.isEmpty()) {
                long now = System.currentTimeMillis();
                String[] arr = es.split(";");
                for (String one : arr) {
                    if (one == null || one.isEmpty()) continue;
                    String[] d = one.split("\\|");
                    if (d.length < 15) continue;
                    try {
                        Enemy en = new Enemy();
                        int kind = Integer.parseInt(d[0]);
                        en.isSohid = (kind == 2);
                        en.isDrone = (kind == 1);
                        en.dist = Float.parseFloat(d[1]);
                        en.hp = Float.parseFloat(d[2]);
                        en.maxHp = Float.parseFloat(d[3]);
                        en.phase = Float.parseFloat(d[4]);
                        en.wobbleAmp = Float.parseFloat(d[5]);
                        en.sideLane = Float.parseFloat(d[6]);
                        en.droneState = Integer.parseInt(d[7]);
                        long droneLeft = Long.parseLong(d[8]);
                        en.droneTimer = now + droneLeft;
                        en.sx = Float.parseFloat(d[9]);
                        en.sy = Float.parseFloat(d[10]);
                        en.sohidAngleDeg = Float.parseFloat(d[11]);
                        en.angle = (float) Math.toRadians(en.sohidAngleDeg);
                        en.speedMult = Float.parseFloat(d[12]);
                        en.turnsLeft = Integer.parseInt(d[13]);
                        en.distToNextTurn = Float.parseFloat(d[14]);
                        en.dead = false;
                        enemies.add(en);
                    } catch (Exception ex) { }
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

    float priceFor(int type) { if (type == 0) return S.basicTowerPrice * 0.75f; if (type == 1) return S.basicTowerPrice * 1.05f; return S.basicTowerPrice * 1.27f; }
    float damageFor(int type) { if (type == 0) return S.mgDamage; if (type == 1) return S.laserDamage; return S.missileDamage; }
    String towerName(int type) { if (type == 0) return "INTERCEPTOR - MACHINE GUN"; if (type == 1) return "INTERCEPTOR - LASER"; return "INTERCEPTOR - MISSILE DRONE"; }
    int towerColor(int type) { if (type == 0) return Color.rgb(255, 180, 0); if (type == 1) return Color.rgb(150, 255, 0); return Color.rgb(180, 80, 255); }

    public void pickNewMap() {
        mapId = rnd.nextInt(4);
        randomizeSlots();
        rollCleverTarget();
        rollSohidTarget();
        enemies.clear(); bullets.clear(); beams.clear(); booms.clear();
        for (int i = 0; i < 20; i++) towers[i] = null;
        coin = S.playerInitialCoin; wave = 1; spawnedInWave = 0; enemiesKilled = 0; spawnTimer = 0;
        lives = 20; escaped = 0; gameOver = false; gameOverShown = false;
        victory = false; victoryShown = false;
        zoom = 1.0f; offX = 0; offY = 0; paused = false;
        lastInteract = System.currentTimeMillis(); hudVisible = false;
        clearSave();
    }
    public void restartGame() { pickNewMap(); invalidate(); }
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
        float extra = en.isDrone ? en.sideLane : 0;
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
        Boom b = new Boom();
        b.x = wx; b.y = wy; b.born = System.currentTimeMillis();
        for (int i = 0; i < 28; i++) {
            float ang = (float) (Math.random() * Math.PI * 2);
            float sp = 1200 + rnd.nextFloat() * 3800;
            int col;
            if (i < 10) col = Color.rgb(255, 220, 0);
            else if (i < 20) col = Color.rgb(255, 120, 0);
            else col = Color.rgb(150, 150, 150);
            b.parts.add(new float[]{ (float) Math.cos(ang) * sp, (float) Math.sin(ang) * sp, col, 800 + rnd.nextFloat() * 1400 });
        }
        for (int i = 0; i < 18; i++) {
            float ang = (float) (Math.random() * Math.PI * 2);
            float d = rnd.nextFloat() * 3200;
            b.bubbles.add(new float[]{ (float) Math.cos(ang) * d, (float) Math.sin(ang) * d, 600 + rnd.nextFloat() * 1400, rnd.nextFloat() * 6.28f });
        }
        booms.add(b);
        sfx.playKaboom();
    }

    void showGameOver() {
        if (gameOverShown) return;
        gameOverShown = true;
        clearSave();
        new AlertDialog.Builder(getContext()).setTitle("MISSION FAILED").setMessage("20 drone musuh lolos! Pertahanan jebol.\nDrone dihancurkan: " + enemiesKilled + "\nMain lagi?")
            .setCancelable(false)
            .setPositiveButton("MAIN LAGI", (d, w) -> restartGame())
            .setNegativeButton("QUIT", (d, w) -> ((Activity) getContext()).finish()).show();
    }
    void showVictory() {
        if (victoryShown) return;
        victoryShown = true;
        clearSave();
        new AlertDialog.Builder(getContext()).setTitle("VICTORY! GARUDA MENANG!").setMessage("Kabeh " + S.waveAmount + " wave kelar! " + S.enemyPerWave * S.waveAmount + " drone dirilis.\nDrone dihancurkan: " + enemiesKilled + "\nDrone lolos: " + escaped + "\n\nMain lagi map anyar?")
            .setCancelable(false)
            .setPositiveButton("MAIN LAGI", (d, w) -> restartGame())
            .setNegativeButton("QUIT", (d, w) -> ((Activity) getContext()).finish()).show();
    }

    RectF btnQuit, btnPause, btnSetting, btnRestart;
    boolean hit(RectF r, float x, float y) { return r != null && x >= r.left && x <= r.right && y >= r.top && y <= r.bottom; }
    void showQuitDialog() {
        new AlertDialog.Builder(getContext()).setTitle("QUIT MISSION?").setMessage("Yakin keluar? Kabeh kondisi kesimpen: posisi drone, HP drone, map, interceptor. Besok resume persis neng kene.")
            .setPositiveButton("YES", (d, w) -> { saveProgress(); ((Activity) getContext()).finish(); })
            .setNegativeButton("NO", null).show();
    }
    void showRestartDialog() {
        new AlertDialog.Builder(getContext()).setTitle("RESTART MISSION?").setMessage("Yakin restart? Coin + interceptor balek awal. Posisi interceptor placeholder diacak lagi. Save lama dihapus.")
            .setPositiveButton("SURE", (d, w) -> restartGame())
            .setNegativeButton("CANCEL", null).show();
    }
    void showSettingDialog() {
        Context ctx = getContext();
        android.widget.ScrollView scroll = new android.widget.ScrollView(ctx);
        LinearLayout lay = new LinearLayout(ctx);
        lay.setOrientation(LinearLayout.VERTICAL); lay.setPadding(40, 20, 40, 20); scroll.addView(lay);
        EditText e1 = addField(lay, "Interceptor Base Price", String.valueOf(S.basicTowerPrice));
        EditText e2 = addField(lay, "Drone baseline strength (HP)", String.valueOf(S.enemyBaselineStrength));
        EditText e3 = addField(lay, "MG Interceptor Damage", String.valueOf(S.mgDamage));
        EditText e4 = addField(lay, "Laser Interceptor Damage", String.valueOf(S.laserDamage));
        EditText e5 = addField(lay, "Missile Drone Damage", String.valueOf(S.missileDamage));
        EditText e6 = addField(lay, "Interceptor Firing Rate", String.valueOf(S.towerFiringRate));
        EditText e7 = addField(lay, "Drone Speed", String.valueOf(S.enemyWalkingSpeed));
        EditText e8 = addField(lay, "Drones per wave", String.valueOf(S.enemyPerWave));
        EditText e9 = addField(lay, "Wave amount", String.valueOf(S.waveAmount));
        EditText e10 = addField(lay, "Missile max speed", String.valueOf(S.missileMaxSpeed));
        EditText e11 = addField(lay, "Missile endurance (detik)", String.valueOf(S.missileEndurance));
        EditText e12 = addField(lay, "Player initial coin", String.valueOf(S.playerInitialCoin));
        new AlertDialog.Builder(ctx).setTitle("SETTING - GARUDA YUDHA").setView(scroll)
            .setPositiveButton("SAVE", (d, w) -> {
                try {
                    S.basicTowerPrice = Integer.parseInt(e1.getText().toString());
                    S.enemyBaselineStrength = Integer.parseInt(e2.getText().toString());
                    S.mgDamage = Integer.parseInt(e3.getText().toString());
                    S.laserDamage = Integer.parseInt(e4.getText().toString());
                    S.missileDamage = Integer.parseInt(e5.getText().toString());
                    S.towerFiringRate = Float.parseFloat(e6.getText().toString());
                    S.enemyWalkingSpeed = Float.parseFloat(e7.getText().toString());
                    S.enemyPerWave = Integer.parseInt(e8.getText().toString());
                    S.waveAmount = Integer.parseInt(e9.getText().toString());
                    S.missileMaxSpeed = Float.parseFloat(e10.getText().toString());
                    S.missileEndurance = Float.parseFloat(e11.getText().toString());
                    S.playerInitialCoin = Integer.parseInt(e12.getText().toString());
                    Toast.makeText(ctx, "Setting disimpen! RESTART ben kepake.", Toast.LENGTH_SHORT).show();
                } catch (Exception ex) { Toast.makeText(ctx, "Input salah", Toast.LENGTH_SHORT).show(); }
            })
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
            "INTERCEPTOR MG - " + (int) priceFor(0) + " coin | Dmg " + S.mgDamage,
            "INTERCEPTOR LASER - " + (int) priceFor(1) + " coin | Dmg " + S.laserDamage,
            "INTERCEPTOR MISSILE DRONE - " + (int) priceFor(2) + " coin | Dmg " + S.missileDamage
        };
        new AlertDialog.Builder(getContext()).setTitle("Pilih Interceptor - Coin: " + coin).setItems(items, (d, which) -> {
            float price = priceFor(which);
            if (coin < price) { Toast.makeText(getContext(), "Coin kurang! Butuh " + (int) price, Toast.LENGTH_SHORT).show(); return; }
            coin -= price;
            Tower tw = new Tower();
            tw.type = which; tw.level = 1; tw.value = price; tw.damage = damageFor(which); tw.range = 15000; tw.lastShot = 0;
            towers[idx] = tw; saveProgress(); invalidate();
        }).setNegativeButton("CANCEL", null).show();
    }
    void showTowerDialog(int idx) {
        Tower tw = towers[idx]; if (tw == null) return;
        float up = tw.value * 1.26f, sell = tw.value * 0.78f;
        String msg = towerName(tw.type) + " Lv." + tw.level + "\nNilai: " + (int) tw.value + "\nDamage: " + (int) tw.damage + " | Range: " + (int) tw.range
            + "\n\nUPGRADE cost: " + (int) up + " coin -> Damage, Range, Power x1.39\nSELL dapat: " + (int) sell + " coin (78%)";
        new AlertDialog.Builder(getContext()).setTitle("Interceptor - Upgrade / Sell").setMessage(msg)
            .setPositiveButton("UPGRADE (" + (int) up + ")", (d, w) -> {
                if (coin < up) { Toast.makeText(getContext(), "Coin kurang!", Toast.LENGTH_SHORT).show(); return; }
                coin -= up; tw.value += up; tw.level++; tw.damage *= 1.39f; tw.range *= 1.39f;
                Toast.makeText(getContext(), "Upgrade! Lv." + tw.level + " Dmg " + (int) tw.damage, Toast.LENGTH_SHORT).show();
                saveProgress(); invalidate();
            })
            .setNeutralButton("SELL (+" + (int) sell + ")", (d, w) -> { coin += (int) sell; towers[idx] = null; Toast.makeText(getContext(), "Didol +" + (int) sell, Toast.LENGTH_SHORT).show(); saveProgress(); invalidate(); })
            .setNegativeButton("CANCEL", null).show();
    }

    boolean isOnSlot(float wx, float wy) {
        for (int i = 0; i < 20; i++) {
            float ddx = wx - slots[i][0], ddy = wy - slots[i][1];
            if (Math.sqrt(ddx * ddx + ddy * ddy) < 5000) return true;
        }
        return false;
    }
    float[] screenToWorld(float scX, float scY) {
        float x = (scX - getWidth() / 2 - offX) / zoom + getWidth() / 2;
        float y = (scY - getHeight() / 2 - offY) / zoom + getHeight() / 2;
        return new float[]{ x / getWidth() * WORLD_W, y / getHeight() * WORLD_H };
    }

    @Override public boolean onTouchEvent(MotionEvent e) {
        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            pressStartTime = System.currentTimeMillis();
            pressStartX = e.getX(); pressStartY = e.getY();
            pressHolding = true; pressHoldFired = false;
            pressHoldRunnable = () -> {
                if (pressHolding && !pressHoldFired) {
                    pressHoldFired = true;
                    float[] w = screenToWorld(pressStartX, pressStartY);
                    if (!isOnSlot(w[0], w[1]) && !hit(btnQuit, pressStartX, pressStartY) && !hit(btnPause, pressStartX, pressStartY) && !hit(btnSetting, pressStartX, pressStartY) && !hit(btnRestart, pressStartX, pressStartY)) {
                        hudVisible = true;
                        lastInteract = System.currentTimeMillis();
                        invalidate();
                    }
                }
            };
            postDelayed(pressHoldRunnable, 333);
        }
        if (e.getAction() == MotionEvent.ACTION_MOVE) {
            if (pressHolding) {
                float dx = e.getX() - pressStartX, dy = e.getY() - pressStartY;
                if (Math.sqrt(dx * dx + dy * dy) > 30) pressHolding = false;
            }
        }
        if (e.getAction() == MotionEvent.ACTION_UP || e.getAction() == MotionEvent.ACTION_CANCEL) {
            pressHolding = false;
            if (pressHoldRunnable != null) removeCallbacks(pressHoldRunnable);
        }
        lastInteract = System.currentTimeMillis();
        if (e.getAction() == MotionEvent.ACTION_UP && e.getPointerCount() == 1 && !isZooming) {
            float tx = e.getX(), ty = e.getY();
            if (hudVisible) {
                if (hit(btnQuit, tx, ty)) { showQuitDialog(); return true; }
                if (hit(btnPause, tx, ty)) { paused = !paused; Toast.makeText(getContext(), paused ? "PAUSED" : "RESUMED", Toast.LENGTH_SHORT).show(); invalidate(); return true; }
                if (hit(btnSetting, tx, ty)) { showSettingDialog(); return true; }
                if (hit(btnRestart, tx, ty)) { showRestartDialog(); return true; }
            }
        }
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
            if (pressHoldFired) { pressHoldFired = false; return true; }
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

    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        int W = getWidth(), H = getHeight();
        if (W == 0 || H == 0) return;
        long nowMs = System.currentTimeMillis();
        if (hudVisible && nowMs - lastInteract > 4000) hudVisible = false;
        if (gameOver) { showGameOver(); }
        if (victory) { showVictory(); }
        if (nowMs - lastSave > 1000 && !gameOver && !victory) { lastSave = nowMs; saveProgress(); }

        if (!paused && !gameOver && !victory) {
            spawnTimer += 0.016f;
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
                    en.maxHp = S.enemyBaselineStrength * 1.8f;
                    en.hp = en.maxHp;
                    en.sideLane = (rnd.nextBoolean() ? 1 : -1) * (2600 + rnd.nextFloat() * 1800);
                    en.wobbleAmp = 1600 + rnd.nextFloat() * 1200;
                } else {
                    en.maxHp = S.enemyBaselineStrength; en.hp = en.maxHp;
                    en.wobbleAmp = 800 + rnd.nextFloat() * 1200;
                }
                en.phase = rnd.nextFloat() * 6.28f;
                en.droneState = 0; en.droneTimer = nowMs + 1200 + rnd.nextInt(2000);
                enemies.add(en);
            }
            sohidSpawnTimer -= 0.016f;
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
                    Toast.makeText(getContext(), "WAVE " + wave + "/" + S.waveAmount + " - Clever: " + cleverTargetInWave + " | Sohid: " + sohidTargetInWave, Toast.LENGTH_SHORT).show();
                }
            }
            float step = S.enemyWalkingSpeed * 0.36f;
            for (Enemy en : enemies) {
                if (en.dead) continue;
                if (en.isSohid) {
                    float spd = step * en.speedMult;
                    en.sx += (float) Math.cos(en.angle) * spd;
                    en.sy += (float) Math.sin(en.angle) * spd;
                    en.distToNextTurn -= spd;
                    if (en.turnsLeft > 0 && en.distToNextTurn <= 0) {
                        en.turnsLeft--;
                        en.sohidAngleDeg = pickSohidAngle();
                        en.angle = (float) Math.toRadians(en.sohidAngleDeg);
                        en.speedMult = rollSohidSpeed();
                        en.distToNextTurn = 9000 + rnd.nextFloat() * 9000;
                    }
                    if (en.sy < 3000) { en.sohidAngleDeg = 15 + rnd.nextFloat() * 20; en.angle = (float) Math.toRadians(en.sohidAngleDeg); en.speedMult = rollSohidSpeed(); }
                    if (en.sy > WORLD_H - 3000) { en.sohidAngleDeg = -(15 + rnd.nextFloat() * 20); en.angle = (float) Math.toRadians(en.sohidAngleDeg); en.speedMult = rollSohidSpeed(); }
                    if (en.sx > WORLD_W + 3000) {
                        en.dead = true; escaped++; lives--;
                        if (lives <= 0) { lives = 0; gameOver = true; }
                    }
                } else if (en.isDrone) {
                    if (en.droneState == 0 && nowMs > en.droneTimer) {
                        en.droneState = 1;
                        en.droneTimer = nowMs + 700 + rnd.nextInt(500);
                    } else if (en.droneState == 1 && nowMs > en.droneTimer) {
                        en.droneState = 2;
                        en.sideLane = -en.sideLane;
                        en.droneTimer = nowMs + 1500 + rnd.nextInt(2000);
                    } else if (en.droneState == 2 && nowMs > en.droneTimer) {
                        en.droneState = 0;
                        en.droneTimer = nowMs + 1500 + rnd.nextInt(2500);
                    }
                    if (en.droneState == 1) en.dist -= step * 1.4f;
                    else if (en.droneState == 2) en.dist += step * 1.9f;
                    else en.dist += step * 1.15f;
                    if (en.dist < -2000) en.dist = -2000;
                } else {
                    en.dist += step;
                }
                if (!en.isSohid && en.dist > pathTotalLength()) {
                    en.dead = true; escaped++; lives--;
                    if (lives <= 0) { lives = 0; gameOver = true; }
                }
            }
            float interval = 1000f / Math.max(0.1f, S.towerFiringRate);
            for (int i = 0; i < 20; i++) {
                Tower tw = towers[i]; if (tw == null) continue;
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
                        float sp = 28000;
                        b.vx = (float) Math.cos(ang) * sp; b.vy = (float) Math.sin(ang) * sp; b.life = 1.2f; b.target = target;
                        bullets.add(b);
                    }
                    target.hp -= tw.damage * 0.4f;
                    if (target.hp <= 0 && !target.dead) { target.dead = true; enemiesKilled++; coin += 20; makeBoom(tp[0], tp[1]); }
                } else if (tw.type == 1) {
                    sfx.playLaser();
                    Beam bm = new Beam();
                    bm.x1 = slots[i][0]; bm.y1 = slots[i][1]; bm.x2 = tp[0]; bm.y2 = tp[1]; bm.born = nowMs;
                    beams.add(bm);
                    target.hp -= tw.damage;
                    if (target.hp <= 0 && !target.dead) { target.dead = true; enemiesKilled++; coin += 20; makeBoom(tp[0], tp[1]); }
                } else {
                    sfx.playMissile();
                    Bullet b = new Bullet();
                    b.type = 2; b.x = slots[i][0]; b.y = slots[i][1] - 3000;
                    b.angle = (float) (-Math.PI / 2 + (rnd.nextFloat() - 0.5f));
                    b.age = 0; b.target = target; b.life = S.missileEndurance;
                    bullets.add(b);
                }
            }
            ArrayList<Bullet> keepB = new ArrayList<>();
            for (Bullet b : bullets) {
                if (b.type == 0) {
                    b.x += b.vx * 0.016f; b.y += b.vy * 0.016f; b.life -= 0.016f;
                    if (b.target != null && !b.target.dead) {
                        float[] tp2 = posEnemy(b.target);
                        float dx = b.x - tp2[0], dy = b.y - tp2[1];
                        if (Math.sqrt(dx * dx + dy * dy) < 2500) { makeBoom(tp2[0], tp2[1]); continue; }
                    }
                    if (b.life > 0) keepB.add(b);
                } else {
                    b.age += 0.016f; b.life -= 0.016f;
                    if (b.target == null || b.target.dead || b.life <= 0) { makeBoom(b.x, b.y); continue; }
                    float[] tp2 = posEnemy(b.target);
                    float desired = (float) Math.atan2(tp2[1] - b.y, tp2[0] - b.x);
                    if (b.age < 0.7f) desired += 1.2f;
                    float diff = desired - b.angle;
                    while (diff > Math.PI) diff -= Math.PI * 2;
                    while (diff < -Math.PI) diff += Math.PI * 2;
                    b.angle += diff * 0.12f;
                    float sp = S.missileMaxSpeed * 130;
                    b.x += (float) Math.cos(b.angle) * sp * 0.016f;
                    b.y += (float) Math.sin(b.angle) * sp * 0.016f;
                    float dx = b.x - tp2[0], dy = b.y - tp2[1];
                    if (Math.sqrt(dx * dx + dy * dy) < 3000) {
                        b.target.hp -= S.missileDamage;
                        makeBoom(tp2[0], tp2[1]);
                        if (b.target.hp <= 0 && !b.target.dead) { b.target.dead = true; enemiesKilled++; coin += 20; makeBoom(tp2[0], tp2[1]); }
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
                p.setAlpha(255);
                p.setColor(Color.argb(255, 0, 0, 0));
                cv.drawRoundRect(new RectF(cx - 32, cy + rad * 0.55f, cx + 32, cy + rad * 0.55f + 32), 8, 8, p);
                p.setColor(Color.WHITE); p.setTextSize(24); p.setFakeBoldText(true);
                cv.drawText("Lv" + tw.level, cx - 18, cy + rad * 0.55f + 24, p);
            }
        }

        ArrayList<Beam> keepBeam = new ArrayList<>();
        for (Beam bm : beams) {
            if (nowMs - bm.born < 160) {
                keepBeam.add(bm);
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
        }
        beams = keepBeam;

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
                for (int w = 0; w < 3; w++) {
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
                float bwHP = 52;
                p.setAlpha(255); p.setStyle(Paint.Style.FILL);
                p.setColor(Color.BLACK); cv.drawRect(mx - bwHP / 2, my - r - 14, mx + bwHP / 2, my - r - 8, p);
                p.setColor(Color.GREEN);
                cv.drawRect(mx - bwHP / 2, my - r - 14, mx - bwHP / 2 + bwHP * (en.hp / en.maxHp), my - r - 8, p);
            } else if (en.isDrone) {
                float r = rBase * 1.06f;
                cv.drawOval(mx - r * 1.1f, my + r * 0.9f, mx + r * 1.1f, my + r * 1.4f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(6); p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(Color.rgb(0, 40, 160));
                cv.drawLine(mx - r, my, mx + r, my, p);
                cv.drawLine(mx - r * 0.5f, my - r * 0.87f, mx + r * 0.5f, my + r * 0.87f, p);
                cv.drawLine(mx - r * 0.5f, my + r * 0.87f, mx + r * 0.5f, my - r * 0.87f, p);
                p.setStyle(Paint.Style.FILL);
                float[][] tips = {{-r,0},{r,0},{-r*0.5f,-r*0.87f},{r*0.5f,r*0.87f},{-r*0.5f,r*0.87f},{r*0.5f,-r*0.87f}};
                p.setColor(Color.rgb(0, 70, 220));
                for (float[] tp : tips) cv.drawCircle(mx + tp[0], my + tp[1], r * 0.28f, p);
                p.setColor(Color.YELLOW);
                cv.drawCircle(mx, my, r * 0.38f, p);
                p.setColor(Color.rgb(255, 200, 0));
                cv.drawCircle(mx, my, r * 0.20f, p);
                if (en.droneState == 1) { p.setColor(Color.YELLOW); p.setTextSize(20); p.setFakeBoldText(true); cv.drawText("<<", mx - 28, my - r - 10, p); }
                float bwHP = 48;
                p.setAlpha(255); p.setStyle(Paint.Style.FILL);
                p.setColor(Color.BLACK); cv.drawRect(mx - bwHP / 2, my - r - 14, mx + bwHP / 2, my - r - 8, p);
                p.setColor(Color.GREEN);
                cv.drawRect(mx - bwHP / 2, my - r - 14, mx - bwHP / 2 + bwHP * (en.hp / en.maxHp), my - r - 8, p);
            } else {
                float r = rBase * 1.15f;
                cv.drawOval(mx - r * 1.1f, my + r * 0.9f, mx + r * 1.1f, my + r * 1.4f, p);
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(7); p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(Color.rgb(230, 30, 30));
                cv.drawLine(mx - r * 0.75f, my - r * 0.75f, mx + r * 0.75f, my + r * 0.75f, p);
                cv.drawLine(mx - r * 0.75f, my + r * 0.75f, mx + r * 0.75f, my - r * 0.75f, p);
                p.setStyle(Paint.Style.FILL);
                p.setColor(Color.WHITE);
                cv.drawCircle(mx - r * 0.75f, my - r * 0.75f, r * 0.26f, p);
                cv.drawCircle(mx + r * 0.75f, my + r * 0.75f, r * 0.26f, p);
                cv.drawCircle(mx - r * 0.75f, my + r * 0.75f, r * 0.26f, p);
                cv.drawCircle(mx + r * 0.75f, my - r * 0.75f, r * 0.26f, p);
                p.setColor(Color.rgb(230, 30, 30));
                cv.drawCircle(mx, my, r * 0.22f, p);
                float bwHP = 36;
                p.setAlpha(255); p.setStyle(Paint.Style.FILL);
                p.setColor(Color.BLACK); cv.drawRect(mx - bwHP / 2, my - r - 14, mx + bwHP / 2, my - r - 8, p);
                p.setColor(Color.GREEN);
                cv.drawRect(mx - bwHP / 2, my - r - 14, mx - bwHP / 2 + bwHP * (en.hp / en.maxHp), my - r - 8, p);
            }
        }
        cv.restore();

        if (hudVisible) {
            p.setAlpha(255);
            p.setColor(Color.argb(220, 0, 0, 0));
            cv.drawRoundRect(new RectF(15, 15, W - 15, 95), 20, 20, p);
            p.setColor(Color.WHITE); p.setTextSize(32); p.setFakeBoldText(true);
            cv.drawText(mapName() + " | Coin: " + coin + " | Wave " + wave + "/" + S.waveAmount + " | Drone " + spawnedInWave + "/" + S.enemyPerWave + " | Drone Down: " + enemiesKilled, 30, 58, p);
            p.setColor(lives <= 5 ? Color.RED : Color.YELLOW);
            p.setTextSize(30);
            cv.drawText("Lives: " + lives + "  |  Drone Lolos: " + escaped + "/20  |  Clever: " + countDrones() + " | Sohid: " + countSohid() + " | Target Clever: " + cleverTargetInWave + " Sohid: " + sohidTargetInWave, 30, 88, p);
            float bw = (W - 60) / 4f * 0.55f, bh = 90 * 0.55f, by = 110;
            btnQuit = new RectF(15, by, 15 + bw, by + bh);
            btnPause = new RectF(25 + bw, by, 25 + 2 * bw, by + bh);
            btnSetting = new RectF(35 + 2 * bw, by, 35 + 3 * bw, by + bh);
            btnRestart = new RectF(45 + 3 * bw, by, 45 + 4 * bw, by + bh);
            drawButton(cv, btnQuit, "QUIT", Color.rgb(180, 40, 40));
            drawButton(cv, btnPause, paused ? "RESUME" : "PAUSE", Color.rgb(220, 160, 0));
            drawButton(cv, btnSetting, "SETTING", Color.rgb(60, 100, 200));
            drawButton(cv, btnRestart, "RESTART", Color.rgb(40, 160, 80));
        } else {
            btnQuit = null; btnPause = null; btnSetting = null; btnRestart = null;
        }
        if (paused) { p.setColor(Color.YELLOW); p.setTextSize(46); cv.drawText("PAUSED - Pencet RESUME", W / 2f - 220, H / 2f, p); }
        if (gameOver) { p.setColor(Color.RED); p.setTextSize(56); cv.drawText("MISSION FAILED", W / 2f - 180, H / 2f - 20, p); }
        if (victory) { p.setColor(Color.GREEN); p.setTextSize(56); cv.drawText("VICTORY! GARUDA MENANG!", W / 2f - 260, H / 2f - 20, p); }
        postInvalidateDelayed(16);
    }
}
