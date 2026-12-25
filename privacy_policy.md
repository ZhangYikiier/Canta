# Privacy Policy for CantaNeo

## Introduction
This Privacy Policy describes how CantaNeo ("we", "our", or "app") handles information.
CantaNeo is a FOSS (Free and Open Source Software) debloater app supporting **Root**, **Shizuku**, and **Dhizuku** that allows users to uninstall, hide, disable, or suspend applications and clean OEM telemetry components locally on their device.

## Information Collection and Use
CantaNeo does not collect, store, transmit, or share any personal information.
The app includes **no** analytics, advertising, or telemetry SDKs. Aside from optionally fetching the public Universal Android Debloater list from GitHub (which can be disabled in Settings), all processing happens locally on your device.

## App Permissions
CantaNeo may use the following permissions/capabilities:

- **Root / Shizuku / Dhizuku access**: Required only when enabled by the user to perform authorized app management operations (uninstall, hide, disable, suspend, restore, and hidden-package/telemetry detection).
- **Package visibility**: Required to list installed, restricted, uninstalled, and OEM telemetry packages locally on your device.
- **Media save (user-initiated only)**: When the user long-presses a QR code on the Sponsor screen to save it to the gallery, the image is written strictly to local device storage.

These permissions are used solely for the core functionality of the app and never for data collection.

## Third-Party Libraries & Data Sources
CantaNeo uses the following third-party libraries and public reference lists:

- **Shizuku & Dhizuku**: APIs that enable apps to perform operations requiring elevated permissions without root. We do not share any data with Shizuku or Dhizuku developers. For more information about Shizuku's privacy practices, please visit [https://shizuku.rikka.app/](https://shizuku.rikka.app/).
- **Universal Android Debloater Next Generation**: Public app descriptions and safety badges, optionally downloaded from GitHub and stored compressed (GZIP) on-device.
- **TelemetryCleaner**: Reference list of OEM carrier-registration and telemetry package names checked strictly offline on your device.

## Data Storage
CantaNeo stores settings, presets, and the optional compressed bloat-list cache locally on your device. In-app diagnostic logs are kept in memory for the current session only and cleared automatically when the app closes.
This information **never leaves your device** and is **not** accessible to us or any third parties.

## Changes to This Privacy Policy
If needed, we may update our Privacy Policy from time to time.
Thus, you are advised to review this page periodically for any changes.
We will notify you of any changes by posting the new Privacy Policy on this page.

## Contact Us
If you have any questions or suggestions about this Privacy Policy, do not hesitate to contact us through our GitHub repository at [https://github.com/ZhangYikiier/CantaNeo](https://github.com/ZhangYikiier/CantaNeo).
