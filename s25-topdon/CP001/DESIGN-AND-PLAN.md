# TOPDON compatibility bridge
Goal: Verify Android USB transport then test genuine ELM scanner compatibility on Steam Deck BlissOS 13.
Baseline: RDC device 07e4c70c-d03a-4333-ac2d-1c58c79dc403, Valve Jupiter, 1A86:55D3 serial 5A4C032262 at 1-1.4 /dev/ttyACM1. Inspector 2.3 claimInterface non-forced failed. cdc_acm owns control0/data1. Permission granted to inspector UID10292. No installed third-party scanner identified.
Choice: Separate Android Java app with a device-scoped, temporary forced claim; local TCP read-query bridge gated by real ATI ELM signature. Native USBDEVFS_CONNECT restores previously bound driver after release. Existing inspector/settings unchanged.
Alternatives: global cdc_acm blacklist rejected because Steam Controller also uses CDC; root tty permissions rejected because persistent privilege changes are unnecessary; direct third-party USB only cannot fix apps whose drivers do not support this device.
Plan:
1. Test VID isolation, read allowlist, unsafe commands, framing and ELM signature.
2. Implement session lifecycle, snapshot/restore line coding, release and driver reconnection. Build/sign separate package.
3. Deploy new package, test 5-second passive claim then verify driver restoration.
4. Run ATI at explicit baud rates, restoring old settings each time. No vehicle commands unless real ELM identity.
5. If ELM succeeds, test a genuine third-party TCP scanner; otherwise record protocol incompatibility as unresolved and leave session stopped.
Constraints: no root, no persistent USB/SELinux changes, no boot receiver, loopback only, one client, 5-minute cap, no fake adapter responses, no vehicle-changing commands.
Review risks: app killed while holding USB, disconnect during session, missing identity, failed restoration, scanner initialization commands outside safe allowlist.
