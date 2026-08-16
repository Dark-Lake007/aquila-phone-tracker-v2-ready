# Android client

Open this directory with Android Studio.

The user must grant location permission and press **Start sharing location**.
The app displays a foreground notification while sharing.

For Android 12+ and especially Android 10+, background/continuous location is
subject to Android permission and foreground-service rules. This sample keeps
sharing user-initiated and visible.

Before deployment:
- use HTTPS;
- replace the development token;
- add secure authentication/token provisioning;
- consider encrypted local storage;
- implement explicit consent records and retention controls.
