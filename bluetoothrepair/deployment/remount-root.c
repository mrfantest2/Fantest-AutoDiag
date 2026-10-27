#include <sys/mount.h>
#include <stdio.h>
int main(void) {
 if (mount("/dev/loop0", "/", 0, MS_REMOUNT|MS_NODEV|MS_NOATIME, 0)) {perror("remount"); return 1;}
 puts("Root remounted writable");
 return 0;
}
