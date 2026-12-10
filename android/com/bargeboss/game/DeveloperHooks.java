package com.bargeboss.game;

import android.app.Activity;

/** Optional development adapter. Normal releases omit the scenario class entirely. */
final class DeveloperHooks {
    interface Session {
        Game game();
        void configure(float width,float height);
        void advance(double seconds);
        void beforeDraw();
        void afterDraw();
        void stop();
        boolean running();
    }
    private static final Class<?> PROFILE=profileClass();
    private static Class<?> profileClass(){
        try{return Class.forName("com.bargeboss.game.AndroidProfileSession",false,DeveloperHooks.class.getClassLoader());}
        catch(ClassNotFoundException absent){return null;}
    }
    static boolean available(){return PROFILE!=null;}
    /** Local builds install as the separate Barge Boss Dev app (build-android.sh renames the package to
     * com.bargeboss.game.dev unless it is release-signed or unsigned for the store bundle), so they never
     * conflict with the store app and always show developer tools. */
    static final String DEV_PACKAGE="com.bargeboss.game.dev";
    static boolean localBuild(android.content.Context context){return DEV_PACKAGE.equals(context.getPackageName());}
    static Session create(Activity activity,CanvasPainter painter) {
        if(!available() || !activity.getIntent().hasExtra("bb_scene"))return null;
        try {
            return (Session)PROFILE
                    .getConstructor(Activity.class,CanvasPainter.class).newInstance(activity,painter);
        } catch(ReflectiveOperationException e) {
            throw new IllegalArgumentException("Invalid or unavailable developer profiling session",e);
        }
    }
}
