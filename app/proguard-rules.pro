# Keep BluetoothDevice reflection for battery level if used
-keepclassmembers class android.bluetooth.BluetoothDevice {
    public int getBatteryLevel();
}

# Keep Shizuku API, Provider, AIDL, and UserService for R8 release builds
-keep class rikka.shizuku.** { *; }
-keep class moe.shizuku.** { *; }
-keep class app.auraisland.shizuku.** { *; }
-keep class app.auraisland.integration.ShizukuShellService { *; }
-dontwarn rikka.shizuku.**
-dontwarn moe.shizuku.**

# Keep enum names serialized to DataStore preferences
-keepclassmembers enum app.auraisland.core.model.** { *; }
-keepclassmembers enum app.auraisland.pet.** { *; }

# Keep optional gitignored local companion pack when explicitly compiled into personal builds
-keep class app.auraisland.pet.local.** { *; }
-dontwarn app.auraisland.pet.local.**
