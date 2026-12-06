package com.example.ascendlite;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;
import androidx.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class LineChartView extends View {
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pointPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final Path fillPath = new Path();
    private List<Float> dataPoints = new ArrayList<>();
    private float maxValue = 100f;

    public LineChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        linePaint.setColor(Color.parseColor("#00D2FF"));
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeWidth(6f);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeJoin(Paint.Join.ROUND);

        fillPaint.setStyle(Paint.Style.FILL);

        pointPaint.setColor(Color.WHITE);
        pointPaint.setStyle(Paint.Style.FILL);
    }

    public void setData(List<Float> data) {
        this.dataPoints = data;
        this.maxValue = 0;
        for (float val : data) if (val > maxValue) maxValue = val;
        if (maxValue == 0) maxValue = 10f;
        maxValue *= 1.2f; // Padding top
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (dataPoints.isEmpty()) return;

        float width = getWidth();
        float height = getHeight();
        float stepX = width / (dataPoints.size() - 1);

        path.reset();
        fillPath.reset();

        for (int i = 0; i < dataPoints.size(); i++) {
            float x = i * stepX;
            float y = height - (dataPoints.get(i) / maxValue * height);

            if (i == 0) {
                path.moveTo(x, y);
                fillPath.moveTo(x, height);
                fillPath.lineTo(x, y);
            } else {
                path.lineTo(x, y);
                fillPath.lineTo(x, y);
            }

            if (i == dataPoints.size() - 1) {
                fillPath.lineTo(x, height);
                fillPath.close();
            }
        }

        // Apply Gradient to fill
        fillPaint.setShader(new LinearGradient(0, 0, 0, height,
                Color.parseColor("#4400D2FF"), Color.TRANSPARENT, Shader.TileMode.CLAMP));

        canvas.drawPath(fillPath, fillPaint);
        canvas.drawPath(path, linePaint);

        // Draw points
        for (int i = 0; i < dataPoints.size(); i++) {
            float x = i * stepX;
            float y = height - (dataPoints.get(i) / maxValue * height);
            canvas.drawCircle(x, y, 8f, pointPaint);
            
            Paint innerPoint = new Paint();
            innerPoint.setColor(Color.parseColor("#060B14"));
            canvas.drawCircle(x, y, 4f, innerPoint);
        }
    }
}