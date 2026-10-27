/* Device QA: read-only root-helper status, usable under run-as for UID isolation. */
#include <sys/socket.h>
#include <sys/un.h>
#include <unistd.h>
#include <signal.h>
#include <string.h>
#include <stdio.h>
#include <stddef.h>
int main(void) {
  signal(SIGPIPE, SIG_IGN);
  int s=socket(AF_UNIX, SOCK_STREAM, 0);
  struct sockaddr_un a={0};a.sun_family=AF_UNIX;
  const char *name="fantest.bluetoothrepair.v1";
  memcpy(a.sun_path+1,name,strlen(name));
  if(connect(s,(struct sockaddr*)&a,offsetof(struct sockaddr_un,sun_path)+1+strlen(name))) {perror("connect");return 2;}
  write(s,"STATUS\n",7);
  char b[2048];int n=read(s,b,sizeof(b)-1);
  if(n>0){b[n]=0;printf("uid=%u %s",getuid(),b);}
  else printf("uid=%u REJECTED: no status response\n",getuid());
  close(s);return 0;
}
