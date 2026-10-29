package com.fr3ts0n.ecu.gui.androbd;
import org.junit.Test;
import static org.junit.Assert.*;
public class BluetoothLaunchTest {
 @Test public void classicUsesRfcommTransport(){assertEquals("BLUETOOTH",BluetoothLaunch.requestedMedium("BLUETOOTH"));}
 @Test public void bleUsesGattTransport(){assertEquals("BLE",BluetoothLaunch.requestedMedium("BLE"));}
 @Test public void rejectsNonBluetoothRoutes(){for(String s:new String[]{"USB","DEMO","NETWORK","bluetooth",""," BLE"})assertNull(BluetoothLaunch.requestedMedium(s));}
 @Test public void noOverrideRetainsStoredTransport(){assertNull(BluetoothLaunch.requestedMedium(null));}
}
