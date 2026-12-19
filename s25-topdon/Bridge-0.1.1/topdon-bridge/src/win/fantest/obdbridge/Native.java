package win.fantest.obdbridge;
public final class Native {
 static { System.loadLibrary("restore"); }
 public static native int connect(int fd,int intf);
}
