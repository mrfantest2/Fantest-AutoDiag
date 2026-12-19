#include <jni.h>
#include <errno.h>
#include <sys/ioctl.h>
#include <linux/usbdevice_fs.h>
JNIEXPORT jint JNICALL Java_win_fantest_topdonbridge_Native_reconnect(JNIEnv *env,jclass cls,jint fd,jint intf) {
 if(intf<0||intf>1||fd<0)return -EINVAL;
 struct usbdevfs_ioctl request={.ifno=intf,.ioctl_code=USBDEVFS_CONNECT,.data=0};
 int r=ioctl(fd,USBDEVFS_IOCTL,&request);
 return r<0?-errno:r;
}
