# RAMMonitor

Androidデバイスのメモリ（RAM）使用状況をリアルタイムで監視するアプリです。

## 特徴
- **ステータスバー表示**: 通知領域に "Low", "Mid", "High" の文字で負荷状況を常時表示。
- **動的アイコン生成**: Androidの制約をクリアし、文字をBitmap化してアイコンとして表示。
- **バックグラウンド動作**: フォアグラウンドサービスにより、アプリを閉じても監視を継続。
- **低負荷**: 3秒間隔の更新と効率的なメモリ取得により、バッテリー消費を抑制。


- RAMMonitor
An Android app that monitors your device’s memory (RAM) usage in real time.

Features
Status bar display: Continuously shows the load level in the notification area using the text “Low”, “Mid”, or “High”.

Dynamic icon generation: Converts text into bitmaps and uses them as icons, working around Android’s restrictions.

Background operation: Uses a foreground service to keep monitoring even after the app is closed.

Low overhead: Updates every 3 seconds and retrieves memory usage efficiently to minimize battery consumption.
