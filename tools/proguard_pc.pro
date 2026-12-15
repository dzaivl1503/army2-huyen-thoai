# ProGuard rules for Army2Promax PC Desktop JAR (LibGDX + LWJGL3)
# Input/Output/Library jars are supplied by lwjgl3/build.gradle

-dontshrink
-dontoptimize
-dontusemixedcaseclassnames
-overloadaggressively
-repackageclasses o
-allowaccessmodification
-renamesourcefileattribute ""
-classobfuscationdictionary class_dict.txt
-obfuscationdictionary member_dict.txt
-packageobfuscationdictionary class_dict.txt

# Keep PC Launcher entrypoint
-keep public class screen.lwjgl3.Lwjgl3Launcher {
    public static void main(java.lang.String[]);
}

# Keep LibGDX lifecycle & callback interfaces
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

-keepclassmembers class * implements com.badlogic.gdx.Screen {
    *;
}

-keepclassmembers class * implements com.badlogic.gdx.InputProcessor {
    *;
}

-keepclassmembers class * implements java.lang.Runnable {
    public void run();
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

-keepclassmembers class * {
    public void a_();
    public void b_();
}

-dontwarn
-ignorewarnings
