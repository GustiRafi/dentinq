# Keep Eclipse Paho MQTT client classes used via reflection / SSL / logging
-keep class org.eclipse.paho.client.mqttv3.** { *; }
-dontwarn org.eclipse.paho.client.mqttv3.**

# Keep ZXing QR code encoder
-keep class com.google.zxing.** { *; }
-dontwarn com.google.zxing.**

# Keep app entry points and Android components
-keep class com.gustirafi.gopaysoundlistener.PaySoundApplication { *; }
-keep class com.gustirafi.gopaysoundlistener.MainActivity { *; }
-keep class com.gustirafi.gopaysoundlistener.PaymentNotificationListener { *; }
-keep class com.gustirafi.gopaysoundlistener.service.SpeakerRelayService { *; }

# Keep enum values() / valueOf() used in serialization
-keepclassmembers enum com.gustirafi.gopaysoundlistener.data.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
