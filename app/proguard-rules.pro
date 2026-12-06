-keep class * extends android.appwidget.AppWidgetProvider { *; }
-keep class * extends android.service.notification.NotificationListenerService { *; }
-keep class * extends android.app.Service { *; }
-keep class * extends android.content.BroadcastReceiver { *; }
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-dontwarn org.json.**
