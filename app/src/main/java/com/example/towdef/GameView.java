package com.example.towdef;
import android.content.Context;
import android.graphics.*;
import android.view.View;
import java.util.*;
public class GameView extends View {
    Paint p = new Paint();
    Random r = new Random(12345);
    int[][] map = new int[8][14];
    float ex = 0; int uang = 200;
    public GameView(Context c) {
        super(c);
        for (int y = 0; y < 8; y++) for (int x = 0; x < 14; x++) map[y][x] = r.nextInt(3);
    }
    @Override protected void onDraw(Canvas cv) {
        super.onDraw(cv);
        int w = getWidth() / 14, h = getHeight() / 8;
        for (int y = 0; y < 8; y++) for (int x = 0; x < 14; x++) {
            if (map[y][x] == 0) p.setColor(Color.rgb(34,139,34));
            else if (map[y][x] == 1) p.setColor(Color.rgb(60,160,60));
            else p.setColor(Color.rgb(20,110,20));
            cv.drawRect(x*w, y*h, (x+1)*w, (y+1)*h, p);
        }
        p.setColor(Color.YELLOW);
        cv.drawRect(0, 3*h, getWidth(), 4*h, p);
        p.setColor(Color.BLUE);
        cv.drawCircle(2*w, 2*h, w/2, p);
        cv.drawCircle(8*w, 5*h, w/2, p);
        ex += 3; if (ex > getWidth()) ex = 0;
        p.setColor(Color.RED);
        cv.drawCircle(ex, 3*h + h/2, 30, p);
        p.setColor(Color.WHITE); p.setTextSize(50);
        cv.drawText("UANG: " + uang, 20, 60, p);
        postInvalidateDelayed(16);
    }
}
