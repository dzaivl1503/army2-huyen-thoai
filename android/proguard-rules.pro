# Hardened R8/ProGuard rules for Army2Promax Android Release APK
-overloadaggressively
-repackageclasses o
-allowaccessmodification
-renamesourcefileattribute ""

-classobfuscationdictionary ../tools/class_dict.txt
-obfuscationdictionary ../tools/member_dict.txt
-packageobfuscationdictionary ../tools/class_dict.txt

# Keep Android launcher activity
-keep public class screen.AndroidLauncher extends com.badlogic.gdx.backends.android.AndroidApplication {
    *;
}

# Keep LibGDX native/JNI bindings & backend reflection
-keep class com.badlogic.gdx.backends.android.** { *; }
-keep class com.badlogic.gdx.graphics.g2d.freetype.** { *; }
-keep class com.badlogic.gdx.physics.box2d.** { *; }
-keepclasseswithmembernames class * {
    native <methods>;
}

-keepclassmembers class * implements com.badlogic.gdx.ApplicationListener {
    public void create();
    public void resize(int, int);
    public void render();
    public void pause();
    public void resume();
    public void dispose();
}

-keepclassmembers class * extends com.badlogic.gdx.ApplicationAdapter {
    public void create();
    public void resize(int, int);
    public void render();
    public void pause();
    public void resume();
    public void dispose();
}

-keepclassmembers class * implements com.badlogic.gdx.Screen { *; }
-keepclassmembers class * implements com.badlogic.gdx.InputProcessor { *; }
-keepclassmembers class * implements java.lang.Runnable { public void run(); }

-keepclassmembers class * {
    public void a_();
    public void b_();
}

# Keep J2ME MIDlet / Canvas / CommandListener overrides used inside core tabs
-keepclassmembers class * extends javax.microedition.midlet.MIDlet {
    public <init>();
    public void startApp();
    public void pauseApp();
    public void destroyApp(boolean);
}

-keepclassmembers class * extends javax.microedition.lcdui.Canvas {
    public void paint(javax.microedition.lcdui.Graphics);
    public void keyPressed(int);
    public void keyReleased(int);
    public void pointerPressed(int, int);
    public void pointerReleased(int, int);
    public void pointerDragged(int, int);
}

-keepclassmembers class * implements javax.microedition.lcdui.CommandListener {
    public void commandAction(javax.microedition.lcdui.Command, javax.microedition.lcdui.Displayable);
}

-dontwarn com.badlogic.gdx.**
-dontwarn javax.microedition.**
-dontwarn org.lwjgl.**
-dontwarn java.awt.**
-dontwarn javax.swing.**
-dontwarn javax.sound.**
-dontwarn java.lang.management.**
-dontwarn sun.**
