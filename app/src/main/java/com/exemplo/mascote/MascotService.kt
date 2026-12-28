package com.exemplo.mascote

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.*
import android.view.*

class MascotService : Service() {
    private lateinit var wm: WindowManager
    private var view: MascotView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var speed = 5
    private var dragging = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel("m", "Mascote", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, Notification.Builder(this, "m")
            .setContentTitle("Mascote passeando")
            .setSmallIcon(android.R.drawable.star_on).build())
        if (view == null) addMascot()
        return START_STICKY
    }

    private fun addMascot() {
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        val size = (90 * resources.displayMetrics.density).toInt()
        val p = WindowManager.LayoutParams(
            size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT)
        p.gravity = Gravity.TOP or Gravity.START
        p.y = resources.displayMetrics.heightPixels * 3 / 4

        val v = MascotView(this)
        var dx = 0f
        var dy = 0f
        v.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { dragging = true; dx = e.rawX - p.x; dy = e.rawY - p.y }
                MotionEvent.ACTION_MOVE -> {
                    p.x = (e.rawX - dx).toInt()
                    p.y = (e.rawY - dy).toInt()
                    wm.updateViewLayout(v, p)
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> dragging = false
            }
            true
        }
        wm.addView(v, p)
        view = v

        handler.post(object : Runnable {
            override fun run() {
                if (!dragging) {
                    val max = resources.displayMetrics.widthPixels - size
                    p.x += speed
                    if (p.x >= max) { p.x = max; speed = -5 }
                    if (p.x <= 0) { p.x = 0; speed = 5 }
                    v.facingLeft = speed < 0
                    v.step++
                    v.invalidate()
                    wm.updateViewLayout(v, p)
                }
                handler.postDelayed(this, 33)
            }
        })
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        view?.let { wm.removeView(it) }
        view = null
        super.onDestroy()
    }
}

// Aventureiro original, desenhado numa grade de 100 x 100
class MascotView(context: Context) : View(context) {
    var step = 0
    var facingLeft = false
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private fun box(c: Canvas, color: Long, l: Float, t: Float, r: Float, b: Float, round: Float = 6f) {
        paint.color = color.toInt()
        c.drawRoundRect(l, t, r, b, round, round, paint)
    }

    override fun onDraw(c: Canvas) {
        c.scale(width / 100f, height / 100f)
        if (facingLeft) c.scale(-1f, 1f, 50f, 50f)
        val swing = if ((step / 6) % 2 == 0) 6f else -6f
        box(c, 0xFF5D4037, 38f + swing, 75f, 50f + swing, 96f)   // perna
        box(c, 0xFF3E2723, 50f - swing, 75f, 62f - swing, 96f)   // perna
        box(c, 0xFF1565C0, 20f, 46f, 40f, 72f)                   // mochila
        box(c, 0xFF2E9E8F, 34f, 46f, 66f, 80f, 12f)              // casaco
        box(c, 0xFFFFCC99, 33f, 18f, 69f, 50f, 16f)              // cabeça
        box(c, 0xFF212121, 57f, 30f, 62f, 37f, 3f)               // olho
        box(c, 0xFFFBC02D, 22f, 18f, 80f, 25f)                   // aba do chapéu
        box(c, 0xFFFBC02D, 34f, 4f, 68f, 22f, 12f)               // copa
    }
}