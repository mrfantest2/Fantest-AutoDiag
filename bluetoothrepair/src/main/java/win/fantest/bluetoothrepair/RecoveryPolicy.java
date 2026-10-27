package win.fantest.bluetoothrepair;

/** Pure policy: deliberate OFF and unknown status never cause automatic repair. */
public final class RecoveryPolicy {
    private int consecutiveFaults;
    private long lastAttempt=-1;
    private final java.util.ArrayDeque<Long> attempts=new java.util.ArrayDeque<>();
    public synchronized boolean shouldRepair(boolean enabled, boolean desiredOn, String state, long now) {
        if(!enabled||!desiredOn||!"OFF".equals(state)) {
            consecutiveFaults=0;
            return false;
        }
        consecutiveFaults=Math.min(2,consecutiveFaults+1);
        if(consecutiveFaults<2)return false;
        while(!attempts.isEmpty()&&now-attempts.peekFirst()>=3600000)attempts.removeFirst();
        if(attempts.size()>=3||(lastAttempt>=0&&now-lastAttempt<300000))return false;
        attempts.addLast(now);lastAttempt=now;
        return true;
    }
}
