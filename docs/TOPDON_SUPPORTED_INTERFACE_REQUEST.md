# TOPDON supported interface request

Status: prepared for review; not sent. No account identifiers, activation codes or device serial numbers are included.

To: support@topdon.com
Subject: TopScan07DS Android integration: supported SDK or documented read-only diagnostic interface

Hello TOPDON Support,

We are developing Fantest AutoDiag, an Android diagnostics application, and want to integrate our existing TopScan07DS through an officially supported interface.

The adapter is activated and has successfully read engine RPM and other generic OBD data in the official TopScan application. Android identifies Bluetooth Classic with the standard Serial Port Profile UUID and a vendor-specific service UUID. A transport connection alone does not establish the diagnostic protocol; we are not assuming ELM327 compatibility.

Could you confirm:

1. Is there an Android diagnostic SDK, developer/partner program, or documented API supporting TopScan07DS directly from a third-party Android application?
2. What integration license, authorization or application registration is required?
3. Does the supported interface provide read-only standard OBD measurements, adapter identity, protocol detection and ECU responses?
4. Are session initialization, supported request/response framing, timeouts, disconnect behavior and any required authorized authentication documented or encapsulated in an SDK?
5. Does this model expose genuine raw CAN frames to authorized integrations? We will keep raw CAN capability separate from decoded OBD measurements.
6. What are the supported Android versions/ABIs, distribution terms and offline/cloud dependencies?
7. If the public TOPDONOBD ELM327/BLE example is unrelated to this model, which supported integration should we use?

Our first acceptance target is read-only generic OBD telemetry. We do not need ECU writes, coding, flashing, actuation, firmware modification or any bypass of licensing/authentication.

Please provide the appropriate documentation or refer us to your developer/partner integration team.

Thank you,
Fantest AutoDiag project
