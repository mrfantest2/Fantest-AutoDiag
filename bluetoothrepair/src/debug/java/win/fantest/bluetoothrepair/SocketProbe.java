package win.fantest.bluetoothrepair;

/** Device QA entry point, never exported as an Android component. */
public final class SocketProbe {
    public static void main(String[] args) throws Exception {
        try(android.net.LocalSocket socket=new android.net.LocalSocket()) {
            socket.connect(new android.net.LocalSocketAddress(RootBridge.SOCKET));
            socket.setSoTimeout(15000);
            String command=args.length==0?"STATUS":args[0];
            socket.getOutputStream().write((command+"\n").getBytes(java.nio.charset.StandardCharsets.UTF_8));
            java.io.BufferedReader r=new java.io.BufferedReader(new java.io.InputStreamReader(socket.getInputStream()));
            String answer=r.readLine();
            System.out.println(answer==null?"REJECTED: no response to this UID":answer);
        }
    }
}
