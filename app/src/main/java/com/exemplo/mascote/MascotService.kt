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

class MascotView(context: Context) : View(context) {
    var step = 0
    var facingLeft = false
    private val paint = Paint().apply { isFilterBitmap = false }
    private val sheet = context.assets.open("sprite.png").use { BitmapFactory.decodeStream(it) }
    private val frames = 17

    override fun onDraw(c: Canvas) {
        if (facingLeft) c.scale(-1f, 1f, width / 2f, height / 2f)
        val w = sheet.width / frames
        val i = (step / 2) % frames
        val drawW = height * w / sheet.height.toFloat()
        val left = (width - drawW) / 2
        c.drawBitmap(sheet, Rect(i * w, 0, (i + 1) * w, sheet.height),
            RectF(left, 0f, left + drawW, height.toFloat()), paint)
    }
}