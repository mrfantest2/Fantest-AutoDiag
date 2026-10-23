#include <jni.h>
#include <sys/ioctl.h>
#include <linux/usbdevice_fs.h>
#include <errno.h>
JNIEXPORT jint JNICALL Java_com_fr3ts0n_ecu_gui_androbd_usb_Native_connect(JNIEnv* e,jclass c,jint fd,jint i) {
 struct usbdevfs_ioctl cmd={.ifno=i,.ioctl_code=USBDEVFS_CONNECT,.data=0};
 int result=ioctl(fd,USBDEVFS_IOCTL,&cmd);
 return result<0 ? -errno : result;
}

