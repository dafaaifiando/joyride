package inc.fun.joyride.skydive;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.MotionEvent;
import android.widget.TextView;
import java.util.HashSet;

/** Lives in the test package, so the real window exclusion rules stay in force. */
public final class TestTouchReceiver extends Activity {
    private final HashSet<Integer> ids = new HashSet<>();
    private int peak;
    private TextView report;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        report = new TextView(this);
        report.setText("Test pad ready");
        report.setGravity(Gravity.CENTER);
        report.setTextSize(22);
        setContentView(report);
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e) {
        if (e.getActionMasked() == MotionEvent.ACTION_DOWN) { ids.clear(); peak = 0; }
        for (int i = 0; i < e.getPointerCount(); i++) ids.add(e.getPointerId(i));
        peak = Math.max(peak, e.getPointerCount());
        if (e.getActionMasked() == MotionEvent.ACTION_UP)
            report.setText("Received " + ids.size() + " contacts, peak " + peak);
        return true;
    }
}
