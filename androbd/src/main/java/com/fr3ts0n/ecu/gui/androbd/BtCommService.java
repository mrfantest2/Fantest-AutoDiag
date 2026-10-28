/*
 * (C) Copyright 2015 by fr3ts0n <erwin.scheuch-heilig@gmx.at>
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License as
 * published by the Free Software Foundation; either version 2 of
 * the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 59 Temple Place, Suite 330, Boston,
 * MA 02111-1307 USA
 */

package com.fr3ts0n.ecu.gui.androbd;

import android.annotation.SuppressLint;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;

import com.fr3ts0n.prot.StreamHandler;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;

/**
 * This class does all the work for setting up and managing Bluetooth
 * connections with other devices. It has a thread that listens for incoming
 * connections, a thread for connecting with a device, and a thread for
 * performing data transmissions when connected.
 */
@SuppressLint("NewApi")
public class BtCommService extends CommService
{
	
	private BtConnectThread mBtConnectThread;
	private BtWorkerThread mBtWorkerThread;
	/** communication stream handler */
	private final StreamHandler ser = new StreamHandler();
	private final BluetoothIdentityGate identityGate = new BluetoothIdentityGate();
	private final BluetoothCommandWriter guardedWriter = new BluetoothCommandWriter(identityGate, ser);
	
	
	/**
	 * Constructor. Prepares a new Bluetooth Communication session.
	 *
	 * @param context The UI Activity Context
	 * @param handler A Handler to send messages back to the UI Activity
	 */
	BtCommService(Context context, Handler handler)
	{
		super(context, handler);

		// Always cancel discovery because it will slow down a connection
		// Member fields
		BluetoothAdapter mAdapter = BluetoothAdapter.getDefaultAdapter();
		if (mAdapter != null) {
            try { mAdapter.cancelDiscovery(); } catch (SecurityException e) { log.warning("Bluetooth permission required"); }
        }
		
		identityGate.resetForBluetoothTarget(null, null);
		// set up protocol handlers
		elm.addTelegramWriter(guardedWriter);
		ser.setMessageHandler(buffer -> {
			BluetoothIdentityGate.Result result = identityGate.onResponse(new String(buffer));
			if (result == BluetoothIdentityGate.Result.WAIT) return 0;
			if (result == BluetoothIdentityGate.Result.REJECTED) {
				connectionRejected("Bluetooth device did not report a supported ELM327/STN adapter identity. No vehicle requests were sent.");
				return 0;
			}
			if (result == BluetoothIdentityGate.Result.VERIFIED) adapterIdentityVerified(identityGate.identity());
			return elm.handleTelegram(buffer);
		});
	}

	/**
	 * Start the chat service. Specifically start AcceptThread to begin a session
	 * in listening (server) mode. Called by the Activity onResume()
	 */
	@Override
	public synchronized void start()
	{
		log.log(Level.FINE, "start");

		// Cancel any thread attempting to make a connection
		if (mBtConnectThread != null)
		{
			mBtConnectThread.cancel();
			mBtConnectThread = null;
		}

		// Cancel any thread currently running a connection
		if (mBtWorkerThread != null)
		{
			mBtWorkerThread.cancel();
			mBtWorkerThread = null;
		}

		setState(STATE.LISTEN);
	}

	/**
	 * start connection to specified device
	 *
	 * @param device The device to connect
	 * @param secure Socket Security type - Secure (true) , Insecure (false)
	 */
	@Override
	public synchronized void connect(Object device, boolean secure)
	{
        stop();
        if (!(device instanceof BluetoothDevice)) {
            connectionRejected("No Bluetooth device selected.");
            return;
        }
        BluetoothDevice target = (BluetoothDevice) device;
        try {
            identityGate.resetForBluetoothTarget(target.getName(), target.getAddress());
            if (!BluetoothProtocolPolicy.mayIdentify(target.getName(), target.getAddress())) {
                log.info("CP020 blocked unsupported Bluetooth selection before socket creation");
                connectionRejected(BluetoothProtocolPolicy.UNAVAILABLE);
                return;
            }
        } catch (SecurityException e) {
            connectionRejected("Bluetooth permission required. Grant Nearby devices access.");
            return;
        }
		log.log(Level.FINE, "connect to: " + device);

		// Cancel any thread attempting to make a connection
		if (mState == STATE.CONNECTING)
		{
			if (mBtConnectThread != null)
			{
				mBtConnectThread.cancel();
				mBtConnectThread = null;
			}
		}

		// Cancel any thread currently running a connection
		if (mBtWorkerThread != null)
		{
			mBtWorkerThread.cancel();
			mBtWorkerThread = null;
		}

		identityGate.reset();
		elm.removeTelegramWriter(guardedWriter);
		elm.addTelegramWriter(guardedWriter);
		setState(STATE.CONNECTING);

		// Start the thread to connect with the given device
		mBtConnectThread = new BtConnectThread((BluetoothDevice)device, secure);
		mBtConnectThread.start();
	}

	/**
	 * Start the BtWorkerThread to begin managing a Bluetooth connection
	 *
	 * @param socket The BluetoothSocket on which the connection was made
	 * @param device The BluetoothDevice that has been connected
	 */
	private synchronized void connected(BluetoothSocket socket, BluetoothDevice
		                                                            device, final String socketType)
	{
		log.log(Level.FINE, "connected, Socket Type:" + socketType);

		// Cancel the thread that completed the connection
		if (mBtConnectThread != null)
		{
			mBtConnectThread.cancel();
			mBtConnectThread = null;
		}

		// Cancel any thread currently running a connection
		if (mBtWorkerThread != null)
		{
			mBtWorkerThread.cancel();
			mBtWorkerThread = null;
		}

		// Delay connection for 500ms (Fix issue AndrOBD/#233)
		try
		{
			Thread.sleep(500);
		}
		catch (InterruptedException e)
		{
			e.printStackTrace();
		}

		// Start the thread to manage the connection and perform transmissions
		mBtWorkerThread = new BtWorkerThread(socket, socketType);
		mBtWorkerThread.start();

        // we are connected -> signal connection established
        String name = "Bluetooth adapter";
        try { if (device.getName() != null) name = device.getName(); }
        catch (SecurityException ignored) { }
        connectionEstablished(name);
    }

	/**
	 * Stop all threads
	 */
	@Override
	public synchronized void stop()
	{
		log.log(Level.FINE, "stop");
		elm.removeTelegramWriter(guardedWriter);

		if (mBtConnectThread != null)
		{
			mBtConnectThread.cancel();
			mBtConnectThread = null;
		}

		if (mBtWorkerThread != null)
		{
			mBtWorkerThread.cancel();
			mBtWorkerThread = null;
		}

		setState(STATE.OFFLINE);
	}

	/**
	 * Write to the BtWorkerThread in an un-synchronized manner
	 *
	 * @param out The bytes to write
	 * @see BtWorkerThread#write(byte[])
	 */
	@Override
	public synchronized void write(byte[] out)
	{
		if (mBtWorkerThread != null)
			guardedWriter.writeTelegram(new String(out).toCharArray());
	}

	/**
	 * This thread runs while attempting to make an outgoing connection with a
	 * device. It runs straight through; the connection either succeeds or fails.
	 */
	private class BtConnectThread extends Thread
	{
		private final BluetoothDevice mmDevice;
		private BluetoothSocket mmSocket;
		private final String mSocketType;
		private final boolean secure;
		private volatile boolean cancelled;

		BtConnectThread(BluetoothDevice device, boolean secure)
		{
			mmDevice = device;
			BluetoothSocket tmp = null;
			mSocketType = secure ? "Secure" : "Insecure";
			this.secure = secure;

			// Modified to work with SPP Devices
			final UUID SPP_UUID = UUID
				.fromString("00001101-0000-1000-8000-00805F9B34FB");
			
			// Get a BluetoothSocket for a connection with the
			// given BluetoothDevice
			try
			{
				if (secure)
				{
					tmp = device.createRfcommSocketToServiceRecord(SPP_UUID);
				} else
				{
					tmp = device.createInsecureRfcommSocketToServiceRecord(SPP_UUID);
				}
			} catch (IOException e)
			{
				log.log(Level.SEVERE, "Socket Type: " + mSocketType + "create() failed", e);
			}
			mmSocket = tmp;

			logSocketUuids(mmSocket, "BT socket");
		}
		
		/**
		 * Log supported UUIDs of specified BluetoothSocket
		 * @param socket Socket to log
		 * @param msg Message to prepend the UUIDs
		 */
		private void logSocketUuids(BluetoothSocket socket, String msg)
		{
            try {
			if(log.isLoggable(Level.INFO))
			{
				StringBuilder message = new StringBuilder(msg);
				// dump supported UUID's
				message.append(" - UUIDs:");
				if (socket != null)
				{
					ParcelUuid[] uuids = socket.getRemoteDevice().getUuids();
					if(uuids != null)
					{
						for (ParcelUuid uuid: uuids)
						{
							message.append(uuid.getUuid().toString()).append(",");
						}
					}
					else
					{
						message.append("NONE (Invalid BT implementation)");
					}
				}
				else
				{
					message.append("NONE (null socket)");
				}
				log.log(Level.INFO, message.toString());
			}
            } catch (SecurityException e) { log.warning("Cached Bluetooth services unavailable: permission required"); }
		}
		
		private BluetoothSocket createPreferredSocket() throws IOException
		{
			final UUID spp = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
			return secure ? mmDevice.createRfcommSocketToServiceRecord(spp)
					: mmDevice.createInsecureRfcommSocketToServiceRecord(spp);
		}

		private void connectWithTimeout() throws IOException
		{
			if (mmSocket == null) throw new IOException("Bluetooth socket could not be created");
			final BluetoothSocket socket = mmSocket;
			final AtomicBoolean timedOut = new AtomicBoolean(false);
			Handler main = new Handler(Looper.getMainLooper());
			Runnable timeout = () -> {
				timedOut.set(true);
				try { socket.close(); } catch (IOException ignored) { }
			};
			main.postDelayed(timeout, BluetoothAdapterPolicy.CONNECT_TIMEOUT_MS);
			try {
				socket.connect();
			} catch (IOException e) {
				if (timedOut.get()) throw new IOException("Bluetooth connection timed out", e);
				throw e;
			} finally {
				main.removeCallbacks(timeout);
			}
			if (timedOut.get()) throw new IOException("Bluetooth connection timed out");
		}

		public void run()
		{
			log.log(Level.INFO, "BEGIN mBtConnectThread SocketType:" + mSocketType);
			for (int retry = 0; !cancelled && retry <= BluetoothAdapterPolicy.MAX_RETRIES; retry++) {
				if (retry > 0) {
					long delay = BluetoothAdapterPolicy.retryDelayMs(retry - 1);
					try { Thread.sleep(delay); }
					catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
					if (cancelled) return;
					try {
						try { if (mmSocket != null) mmSocket.close(); } catch (IOException ignored) { }
						mmSocket = createPreferredSocket();
						logSocketUuids(mmSocket, "Retry SPP socket");
					} catch (Exception e) {
						log.log(Level.FINE, "Bluetooth retry socket setup failed", e);
						continue;
					}
				}
				try {
					connectWithTimeout();
					synchronized (BtCommService.this) {
                        if (cancelled || mBtConnectThread != this) {
                            try { mmSocket.close(); } catch (IOException ignored) { }
                            return;
                        }
                        mBtConnectThread = null;
                        connected(mmSocket, mmDevice, mSocketType);
                    }
					return;
				} catch (IOException | SecurityException | IllegalStateException e) {
					log.log(Level.WARNING, "Bluetooth connect attempt " + (retry + 1) + " failed", e);
				}
			}
			if (!cancelled) connectionFailed();
		}

		synchronized void cancel()
		{
			cancelled = true;
			interrupt();
			try
			{
				log.log(Level.INFO, "Closing BT socket");
				if (mmSocket != null) mmSocket.close();
			} catch (IOException e)
			{
				log.log(Level.SEVERE, e.getMessage());
			}
		}
	}

	/**
	 * This thread runs during a connection with a remote device. It handles all
	 * incoming and outgoing transmissions.
	 */
	private class BtWorkerThread extends Thread
	{
		private final BluetoothSocket mmSocket;
		private final InputStream mmInStream;
		private final OutputStream mmOutStream;

		BtWorkerThread(BluetoothSocket socket, String socketType)
		{
			log.log(Level.FINE, "create BtWorkerThread: " + socketType);
			mmSocket = socket;
			InputStream tmpIn = null;
			OutputStream tmpOut = null;

			// Get the BluetoothSocket input and output streams
			try
			{
				tmpIn = socket.getInputStream();
				tmpOut = socket.getOutputStream();
			} catch (IOException e)
			{
				log.log(Level.SEVERE, "temp sockets not created", e);
			}

			mmInStream = tmpIn;
			mmOutStream = tmpOut;
			// set streams
			ser.setStreams(mmInStream, mmOutStream);
		}

		/**
		 * run the main communication loop
		 */
		public void run()
		{
			log.log(Level.INFO, "BEGIN mBtWorkerThread");
			try
			{
				// run the communication thread
				ser.run();
			} catch (Exception ex)
			{
				// Intentionally ignore
                log.log(Level.SEVERE, "Comm thread aborted", ex);
			}
            synchronized (BtCommService.this) {
                if (mBtWorkerThread == this) connectionLost();
            }
		}

		/**
		 * Write to the connected OutStream.
		 *
		 * @param buffer The bytes to write
		 */
		synchronized void write(byte[] buffer)
		{
			ser.writeTelegram(new String(buffer).toCharArray());
		}
		
		synchronized void cancel()
		{
			try
			{
				log.log(Level.INFO, "Closing BT socket");
				if (mmSocket != null) mmSocket.close();
			} catch (IOException e)
			{
				log.log(Level.SEVERE, e.getMessage());
			}
		}

	}
}
