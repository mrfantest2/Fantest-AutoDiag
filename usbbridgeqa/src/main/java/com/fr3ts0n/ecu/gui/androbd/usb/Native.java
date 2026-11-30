package com.fr3ts0n.ecu.gui.androbd.usb;
public final class Native {
 static { System.loadLibrary("restore"); }
 public static native int connect(int fd,int intf);
}
