package com.example.towdef;
import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;
import android.graphics.Color;
public class MainActivity extends Activity {
    @Override protected void onCreate(Bundle s) {
        super.onCreate(s);
        TextView t = new TextView(this);
        t.setText("HELLO - TOWDEF JALAN!");
        t.setTextSize(40);
        t.setTextColor(Color.BLACK);
        t.setBackgroundColor(Color.YELLOW);
        t.setPadding(100, 300, 100, 100);
        setContentView(t);
    }
}
