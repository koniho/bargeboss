package com.bargeboss.game;
import java.nio.charset.StandardCharsets;import java.nio.file.*;
/** Arcade materials reach the GPU as patch kinds 61..68 on Vulkan and Metal. Kind 60 is the world-grade
 * composite: an effect routed there samples the whole graded frame (white sheets and stalls on device). */
final class ArcadeRoutingTest {
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    private static String read(String p){try{return new String(Files.readAllBytes(Paths.get(p)),StandardCharsets.UTF_8);}catch(java.io.IOException e){throw new AssertionError(p);}}
    static void run(){
        check(ArcadeFx.FIRST+19==61 && ArcadeFx.LAST+19<=68,"arcade kinds fit the 61..68 GPU range");
        for(int k=ArcadeFx.FIRST;k<=ArcadeFx.LAST;k++)check(k+19!=60 && 11+k!=60 || ArcadeFx.arcade(k),"no arcade kind collides with the grade composite");
        String vk=read("android/com/bargeboss/game/VulkanPainter.java"),cpp=read("android/native/VulkanRenderer.cpp"),frag=read("android/native/scene.frag");
        String metal=read("ios/BargeBoss/BBShaders.metal"),mp=read("ios/BargeBoss/BBMetalPainter.m"),agsl=read("android/com/bargeboss/game/WaterFoamShader.java");
        check(vk.contains("ArcadeFx.arcade(kind)?kind+19:11+kind"),"Vulkan painter offsets arcade kinds by 19");
        check(cpp.contains("kind>=61 && kind<=68?3:") && cpp.indexOf("kind==60?12")<cpp.indexOf("kind>=61 && kind<=68?3:"),"Vulkan routes 61..68 to the effects pipeline");
        check(frag.contains("if(kind>60.5){result=arcadeShade(uv,kind-19.0"),"Vulkan effects shader dispatches arcade kinds");
        check(mp.contains("kind>=42 && kind<=49?kind+19:11+kind") && metal.contains("v.kind>=61 && v.kind<=68) return arcadeShade(v.uv,float(v.kind-19)"),"Metal maps and shades arcade kinds");
        check(agsl.contains("ArcadeFx.arcade(kind)?kind+158:kind+9") && agsl.contains("kind>199.5"),"Canvas AGSL maps arcade kinds above every other range");
        System.out.println("Arcade material routing avoids the grade composite on every GPU host");
    }
}
