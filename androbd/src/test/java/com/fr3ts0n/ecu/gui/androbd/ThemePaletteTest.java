package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import static org.junit.Assert.*;
public class ThemePaletteTest {
 @Test public void defaultAndUnknownPreserveDark(){assertTrue(ThemePalette.isDark(null,false));assertTrue(ThemePalette.isDark("invalid",false));}
 @Test public void explicitChoiceOverridesSystem(){assertFalse(ThemePalette.isDark("light",true));assertTrue(ThemePalette.isDark("dark",false));}
 @Test public void systemFollowsDevice(){assertFalse(ThemePalette.isDark("system",false));assertTrue(ThemePalette.isDark("system",true));}
 @Test public void darkColorsStayUnchanged(){assertEquals(0xff09131d,ThemePalette.color(true,0xff09131d));}
 @Test public void lightBackgroundAndTextHaveContrast(){assertEquals(0xfffafcfe,ThemePalette.color(false,0xff09131d));assertEquals(0xff172b3a,ThemePalette.color(false,0xfff0f5fa));assertTrue(contrast(ThemePalette.color(false,0xfff0f5fa),ThemePalette.color(false,0xff09131d))>=7);}
 @Test public void lightSecondaryTextAndAccentAreReadable(){int bg=ThemePalette.color(false,0xff152633);assertTrue(contrast(ThemePalette.color(false,0xffa2b4c5),bg)>=4.5);assertTrue(contrast(ThemePalette.color(false,0xff20d4f0),bg)>=4.5);}
 @Test public void unrelatedColorsArePreserved(){assertEquals(0xffaa1188,ThemePalette.color(false,0xffaa1188));}
 private double luminance(int c){double sum=0;double[] w={.2126,.7152,.0722};for(int i=0;i<3;i++){double v=((c>>(16-8*i))&255)/255.0;sum+=w[i]*(v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4));}return sum;}
 private double contrast(int a,int b){double x=luminance(a),y=luminance(b);return (Math.max(x,y)+.05)/(Math.min(x,y)+.05);}
}
