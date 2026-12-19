package win.fantest.topdonbridge;
final class Native {
 static {System.loadLibrary("usbrestore");}
 static void ensure(){}
 static native int reconnect(int fd,int intf);
}