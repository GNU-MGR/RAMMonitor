package com.mgr.rammonitor

import android.app.ActivityManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat

/**
 * RAMの使用状況をバックグラウンドで監視し、ステータスバーに通知するサービス。
 * フォアグラウンドサービスとして動作し、アプリが閉じても監視を継続する。
 */
class MemoryUsageService : Service() {
    // メモリ情報を格納するためのオブジェクト（再利用してメモリ負荷を抑える）
    private val memoryInfo = ActivityManager.MemoryInfo()
    
    // 一定間隔で処理を実行するためのタイマー(Handler)
    private val handler = Handler(Looper.getMainLooper())
    
    // システムのメモリ状況を取得するためのマネージャー
    private lateinit var activityManager: ActivityManager

    override fun onCreate() {
        super.onCreate()
        activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        
        // Android 8.0以降では、開始から数秒以内に startForeground を呼び出す必要がある。
        // 初回起動時は「計算中」として表示を開始。
        startForeground(1, createNotification("Low", "RAM使用率を計算中..."))

        // 3秒おきにメモリチェックを繰り返すループを開始
        handler.post(object : Runnable {
            override fun run() {
                updateMemoryUsage()
                handler.postDelayed(this, 3000) // 3000ms = 3秒
            }
        })
    }

    /**
     * サービスがバインドされた時の処理。今回は使わないので null を返す。
     */
    override fun onBind(intent: Intent?): IBinder? = null

    /**
     * 現在のメモリ使用率を取得し、通知を更新する。
     */
    private fun updateMemoryUsage() {
        // システムから最新のメモリ情報を取得
        activityManager.getMemoryInfo(memoryInfo)
        
        // 使用率(%)を計算: (全容量 - 空き容量) / 全容量 * 100
        val usedMemPercentage = ((memoryInfo.totalMem - memoryInfo.availMem).toFloat() / memoryInfo.totalMem) * 100
        val percentageInt = usedMemPercentage.toInt()
        
        // 使用率に応じて表示ラベル（Low/Mid/High）を切り替え
        val statusLabel = when {
            percentageInt < 50 -> "Low"
            percentageInt < 75 -> "Mid"
            else -> "High"
        }

        // 通知マネージャーを取得して、既存の通知(ID: 1)を上書き更新
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(1, createNotification(statusLabel, "現在の使用率: ${percentageInt}% ($statusLabel)"))
    }

    /**
     * 表示用の通知オブジェクトを作成する。
     * @param label ステータスバーアイコンに表示する文字 (Low/Mid/High)
     * @param contentText 通知詳細に表示するメッセージ
     */
    private fun createNotification(label: String, contentText: String): android.app.Notification {
        // 通知をタップした時にアプリのメイン画面を開くための設定
        val notificationIntent = Intent(this, MainActivity::class.java)
        val pendingIntent = PendingIntent.getActivity(
            this, 0, notificationIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        // 文字を画像化したものをアイコンとして使用
        val bitmap = createTextBitmap(label)
        val iconCompat = IconCompat.createWithBitmap(bitmap)

        return NotificationCompat.Builder(this, "memory_usage")
            .setContentTitle("RAM Monitor")
            .setContentText(contentText)
            .setContentIntent(pendingIntent)
            .setSmallIcon(iconCompat) // ステータスバーに表示されるアイコン
            .setOngoing(true)         // ユーザーがスワイプで消せないように設定
            .setPriority(NotificationCompat.PRIORITY_LOW) // 通知の重要度を低めに設定（音を鳴らさない）
            .setSilent(true)          // 更新のたびに音が鳴るのを防ぐ
            .build()
    }

    /**
     * 文字列をステータスバー用のビットマップ画像に変換する。
     * Androidの仕様上、通知アイコンは「透明な背景に白一色」である必要がある。
     */
    private fun createTextBitmap(text: String): Bitmap {
        val size = 64 // アイコンのキャンバスサイズ
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT) // 背景は透明にしないと、ステータスバーで白丸になる

        val paint = Paint().apply {
            color = Color.WHITE // ステータスバーのアイコン色は白で描画（システムが適切に処理する）
            
            // 見切れ防止のため文字数でサイズを微調整。wなどの幅広文字に配慮。
            textSize = if (text.length <= 3) 32f else 26f
            
            isAntiAlias = true      // 文字の縁を滑らかにする
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true   // 太字にして視認性を高める
        }

        // 文字をキャンバスの上下左右中央に配置するための計算
        val bounds = Rect()
        paint.getTextBounds(text, 0, text.length, bounds)
        val y = (size / 2f) - bounds.centerY()
        canvas.drawText(text, size / 2f, y, paint)
        
        return bitmap
    }

    /**
     * サービスが停止される時のクリーンアップ処理。
     */
    override fun onDestroy() {
        super.onDestroy()
        // タイマーのループを確実に止める（メモリリーク防止）
        handler.removeCallbacksAndMessages(null)
    }
}
