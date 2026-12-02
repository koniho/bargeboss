package com.bargeboss.game;

import java.io.File;
import java.net.URL;
import java.net.URLClassLoader;
import java.lang.reflect.Method;

/** Host check: shipping without the optional adapter must disable every developer entry. */
public final class DeveloperHooksTest {
    public static void main(String[] args)throws Exception {
        boolean expected=Boolean.parseBoolean(args[2]);
        if(DeveloperHooks.available()!=expected)throw new AssertionError("Developer capability does not match packaged sources");
        URL[] paths={new File(args[0]).toURI().toURL(),new File(args[1]).toURI().toURL()};
        try(URLClassLoader release=new URLClassLoader(paths,null){
            protected Class<?> loadClass(String name,boolean resolve)throws ClassNotFoundException{
                if(name.equals("com.bargeboss.game.AndroidProfileSession"))throw new ClassNotFoundException(name);
                return super.loadClass(name,resolve);
            }
        }){
            Class<?> hooks=release.loadClass("com.bargeboss.game.DeveloperHooks");
            Method available=hooks.getDeclaredMethod("available");available.setAccessible(true);
            if((Boolean)available.invoke(null))throw new AssertionError("Normal release exposes developer tools");
            for(Method method:hooks.getDeclaredMethods())if(method.getName().equals("create")){
                method.setAccessible(true);
                if(method.invoke(null,new Object[]{null,null})!=null)throw new AssertionError("Normal release accepts profiling extras");
            }
        }
        System.out.println("Packaged developer capability and normal-release profiling isolation passed");
    }
}
