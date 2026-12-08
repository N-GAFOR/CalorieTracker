package com.example.lab6;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class CalorieCircleView extends View {

    private Paint backgroundPaint;
    private Paint progressPaint;
    private RectF rectF;

    private float progress = 0f;
    private float strokeWidth;

    public CalorieCircleView(Context context) {
        super(context);
        init(context);
    }

    public CalorieCircleView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public CalorieCircleView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        strokeWidth = 30f * context.getResources().getDisplayMetrics().density;

        backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        backgroundPaint.setColor(Color.parseColor("#E0E0E0"));
        backgroundPaint.setStyle(Paint.Style.STROKE);
        backgroundPaint.setStrokeWidth(strokeWidth);

        progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        progressPaint.setColor(Color.parseColor("#5EBF3A"));
        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokeWidth);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        rectF = new RectF();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);

        float padding = strokeWidth / 2f;

        rectF.set(
                padding,
                padding,
                getWidth() - padding,
                getHeight() - padding
        );

        canvas.drawArc(rectF, 0, 360, false, backgroundPaint);

        float sweepAngle = 360 * Math.max(0, Math.min(progress, 1));

        canvas.drawArc(rectF, -90, sweepAngle, false, progressPaint);
    }

    public void setProgress(float progress) {
        this.progress = Math.max(0, Math.min(progress, 1));
        invalidate();
    }
}