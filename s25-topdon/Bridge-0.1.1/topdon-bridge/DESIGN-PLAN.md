# TOPDON compatibility bridge diagnostic milestone
Authorized goal: preserve Steam Deck BlissOS settings, diagnose kernel USB claim conflict, deploy separate compatibility app, verify rather than assume scanner support.
Observed: exact 1A86:55D3, serial 5A4C032262, CDC control+data, cdc_acm, ttyACM1, Android permission exists for original Inspector. Inspector nonforced claim failed; no reads happened.
Choice: Android UsbManager userspace claims with temporary targeted detach, explicit native USBDEVFS_CONNECT restore. Do not globally unload cdc_acm, grant tty world access, root device, change SELinux, install a boot daemon, or modify Inspector.
Alternative kernel tty daemon requires privilege and serial ACL changes; rejected. Permanent driver blacklist affects unrelated devices; rejected.
Sequence:
1. Read-only diagnostics, inspect original evidence.
2. Fail then pass command-policy tests (clear DTC, ECU writes, raw headers, malformed and injected commands denied).
3. Build independent Android app, signed local diagnostic APK. Add driver reconnect using existing permission fd.
4. Deploy and claim-only test, zero USB payload, verify original driver/tty restores.
5. ATI identity-only query at 115200/38400; save and restore CDC line coding. No DTR or persistent programming commands.
6. Only if real ELM327 response observed, expose loopback TCP port 35000 for one scanner; filter standard read diagnostics and adapter query/config. No invented responses except explicit blocked-command error.
7. Verify third-party scanner transport and ECU independently. Never claim app/vehicle compatibility from VID:PID or mere claim success.
Limitations: no boot autostart; no network exposure; diagnostic signing; background process termination can require physical replug for kernel restoration. No scanner app currently installed. Loopback-only works on same Deck. No vehicle operations before identity evidence.

