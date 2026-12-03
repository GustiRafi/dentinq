# Keep Eclipse Paho MQTT client classes used via reflection / SSL / logging
-keep class org.eclipse.paho.client.mqttv3.** { *; }
-dontwarn org.eclipse.paho.client.mqttv3.**

# Keep ZXing QR code encoder
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Keep app entry points and Android components
-keep class com.gustirafi.dentiq.PaySoundApplication { *; }
-keep class com.gustirafi.dentiq.MainActivity { *; }
-keep class com.gustirafi.dentiq.PaymentNotificationListener { *; }
-keep class com.gustirafi.dentiq.service.SpeakerRelayService { *; }
-keep class com.gustirafi.dentiq.service.ListenerGuardJob { *; }
-keep class com.gustirafi.dentiq.service.ListenerBootReceiver { *; }

# Keep enum values() / valueOf() used in serialization
-keepclassmembers enum com.gustirafi.dentiq.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
