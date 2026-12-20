package com.example.towdef;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.Random;

public class GameView extends View {

    // ===== DUNIA =====
    float WORLD_W = 70000;
    float WORLD_H = 43000;

    // ===== 4 MAP ARTWORK =====
    Bitmap[] maps = new Bitmap[4];
    int mapId = 0;
    Random rnd = new Random();

    // ===== ZOOMABLE - KANGGO 4 MAP KABEH =====
    float zoom = 1.0f;
    float offX = 0, offY = 0;
    float lastDist = 0;
    float lastX = 0, lastY = 0;
    boolean isZooming = false;
    long lastTapTime = 0;

    // ===== MUSUH =====
    float ex = -2000;
    float enemySpeed = 500;

    // ===== 20 SLOT TOWER =====
    float[][] slots = {
        {5500,8500},{15500,6500},{25500,8500},{35500,6500},{45500,8500},{55500,6500},{65000,8500},
        {8000,21500},{20000,21500},{32000,21500},{44000,21500},{56000,21500},{65000,21500},
        {5500,34500},{15500,36500},{25500,34500},{35500,36500},{45500,34500},{55500,36500},{65000,34500}
    };
    boolean[] slotIsi = new boolean[20];

    Paint p = new Paint();

    public GameView(Context c) {
        super(c);
        p.setAntiAlias(true);
        // Load 4 gambar - kudu ono neng drawable: map1, map2, map3, map4
        try {
            maps[0] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map1);
            maps[1] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map2);
            maps[2] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map3);
            maps[3] = BitmapFactory.decodeResource(c.getResources(), R.drawable.map4);
        } catch (Exception e) { }
        pickNewMap();
    }

    // ===== GONTA-GANTI MAP TIAP RESTART - OJO LALI =====
    public void pickNewMap() {
        mapId = rnd.nextInt(4); // 0,1,2,3 acak
        ex = -2000;
        zoom = 1.0f;
        offX = 0; offY = 0;
        for (int i = 0; i < 20; i++) slotIsi[i] = false;
    }

    public void restartWave() {
        pickNewMap();
        invalidate();
    }

    // ===== KONVERSI DUNIA -> LAYAR =====
    float sx(float wx) { return wx / WORLD_W * getWidth(); }
    float sy(float wy) { return wy / WORLD_H * getHeight(); }

    // ===== JALUR MUSUH BEDO TIAP MAP =====
    float pathY(float wx) {
        float t = wx / WORLD_W;
        if (t < 0) t = 0;
        if (t > 1) t = 1;
        if (mapId == 0) { // 1. DOUBLE LOOP
            return 21500 + (float) Math.sin(t * Math.PI * 3) * 6500 + (float) Math.sin(t * Math.PI * 9) * 1800;
        } else if (mapId == 1) { // 2. S-CURVE
            return 21500 + (float) Math.sin(t * Math.PI * 2) * 8500;
        } else if (mapId == 2) { // 3. ZIGZAG - 2 KRETEK
            float tri = 1 - Math.abs(1 - (t * 6 % 2));
            return 8000 + tri * 27000;
        } else { // 4. SPIRAL
            return 21500 + (float) Math.sin(t * Math.PI * 5) * 9000 + (float) Math.cos(t * Math.PI * 3) * 3000;
        }
    }

    String mapName() {
        if (mapId == 0) return "MAP 1 - DOUBLE LOOP";
        if (mapId == 1) return "MAP 2 - S-CURVE";
        if (mapId == 2) return "MAP 3 - ZIGZAG 2 KRETEK";
        return "MAP 4 - SPIRAL";
    }

    // ===== TOUCH: CUBIT = ZOOM, GESER = PAN, TAP = TOWER, TAP 2X = RESET =====
    @Override public boolean onTouchEvent(MotionEvent e) {

        // --- 2 DRIJI: ZOOM ---
        if (e.getPointerCount() == 2) {
            float dx = e.getX(0) - e.getX(1);
            float dy = e.getY(0) - e.getY(1);
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (e.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN) {
                lastDist = dist;
                isZooming = true;
            } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE && lastDist > 0) {
                float scale = dist / lastDist;
                zoom *= scale;
                if (zoom < 1.0f) zoom = 1.0f;
                if (zoom > 4.0f) zoom = 4.0f;
                lastDist = dist;
                if (zoom == 1.0f) { offX = 0; offY = 0; }
                invalidate();
            }
            return true;
        }

        if (e.getAction() == MotionEvent.ACTION_DOWN) {
            lastX = e.getX();
            lastY = e.getY();
            isZooming = false;
        }

        // --- 1 DRIJI GESER: PAN (mung nek lagi zoom) ---
        if (e.getAction() == MotionEvent.ACTION_MOVE && !isZooming && zoom > 1.0f) {
            offX += e.getX() - lastX;
            offY += e.getY() - lastY;
            lastX = e.getX();
            lastY = e.getY();
            float maxX = getWidth() * (zoom - 1) / 2;
            float maxY = getHeight() * (zoom - 1) / 2;
            if (offX > maxX) offX = maxX;
            if (offX < -maxX) offX = -maxX;
            if (offY > maxY) offY = maxY;
            if (offY < -maxY) offY = -maxY;
            return true;
        }

        // --- TAP: TOWER / DOUBLE TAP: RESET ZOOM ---
        if (e.getAction() == MotionEvent.ACTION_UP && !isZooming) {
            long now = System.currentTimeMillis();
            if (now - lastTapTime < 300) {
                zoom = 1.0f; offX = 0; offY = 0;
                lastTapTime = 0;
                invalidate();
                return true;
            }
            lastTapTime = now;

            // Konversi layar -> dunia, ben tap e pas meskipun lagi zoom
            float scX = (e.getX() - getWidth() / 2 - offX) / zoom + getWidth() / 2;
            float scY = (e.getY() - getHeight() / 2 - offY) / zoom + getHeight() / 2;
            float wx = scX / getWidth() * WORLD_W;
            float wy = scY / getHeight() * WORLD_H;

            for (int i = 0; i < 20; i++) {
                float ddx = wx - slots[i][0];
                float ddy = wy - slots[i][1];
                if (Math.sqrt(ddx * ddx + ddy * ddy) < 4000) {
                    slotIsi[i] = !slotIsi[i];
                    break;
                }
            }
            invalidate();
        }
        return true;
    }

    // ===== GAMBAR =====
    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        int W = getWidth();
        int H = getHeight();
        if (W == 0 || H == 0) return;

        // --- ZOOM + PAN ---
        cv.save();
        cv.translate(W / 2f + offX, H / 2f + offY);
        cv.scale(zoom, zoom);
        cv.translate(-W / 2f, -H / 2f);

        // 1. BACKGROUND - gambar artwork asli 4 map
        if (maps[mapId] != null) {
            cv.drawBitmap(maps[mapId], null, new Rect(0, 0, W, H), p);
        } else {
            p.setColor(Color.rgb(95, 180, 70));
            cv.drawRect(0, 0, W, H, p);
        }

        // 2. 20 SLOT TOWER
        for (int i = 0; i < 20; i++) {
            float cx = sx(slots[i][0]);
            float cy = sy(slots[i][1]);
            float rad = W * 0.042f;
            p.setColor(Color.argb(60, 0, 0, 0));
            cv.drawOval(cx - rad, cy + rad * 0.5f, cx + rad, cy + rad * 0.9f, p);
            p.setColor(Color.rgb(170, 170, 175));
            cv.drawCircle(cx, cy, rad, p);
            p.setColor(Color.rgb(195, 195, 200));
            cv.drawCircle(cx, cy, rad * 0.68f, p);
            p.setColor(Color.rgb(120, 120, 125));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(3);
            cv.drawCircle(cx, cy, rad * 0.5f, p);
            p.setStyle(Paint.Style.FILL);
            if (slotIsi[i]) {
                p.setColor(Color.rgb(40, 100, 220));
                cv.drawRect(cx - rad * 0.4f, cy - rad * 0.6f, cx + rad * 0.4f, cy + rad * 0.3f, p);
                p.setColor(Color.rgb(180, 30, 30));
                Path a = new Path();
                a.moveTo(cx - rad * 0.55f, cy - rad * 0.6f);
                a.lineTo(cx, cy - rad * 1.15f);
                a.lineTo(cx + rad * 0.55f, cy - rad * 0.6f);
                a.close();
                cv.drawPath(a, p);
            }
        }

        // 3. MUSUH - mlaku ngetutno jalur map sing kepilih
        ex += enemySpeed;
        if (ex > WORLD_W + 3000) {
            pickNewMap(); // musuh tekan finish = ganti map anyar
        }
        float mx = sx(ex);
        float my = sy(pathY(Math.max(0, ex)));
        p.setColor(Color.argb(60, 0, 0, 0));
        cv.drawOval(mx - 35, my + 30, mx + 35, my + 45, p);
        p.setColor(Color.rgb(200, 60, 60));
        cv.drawCircle(mx, my, 32, p);
        p.setColor(Color.WHITE);
        cv.drawCircle(mx - 10, my - 5, 8, p);
        cv.drawCircle(mx + 10, my - 5, 8, p);
        p.setColor(Color.BLACK);
        cv.drawCircle(mx - 10, my - 5, 3, p);
        cv.drawCircle(mx + 10, my - 5, 3, p);

        cv.restore();

        // 4. HUD - tetep ora melu zoom
        p.setColor(Color.argb(170, 0, 0, 0));
        cv.drawRoundRect(new RectF(15, 15, 720, 85), 20, 20, p);
        p.setColor(Color.WHITE);
        p.setTextSize(34);
        p.setFakeBoldText(true);
        cv.drawText(mapName() + " - Cubit=Zoom | Geser=Pan | Tap2x=Reset", 30, 62, p);

        postInvalidateDelayed(16);
    }
}
