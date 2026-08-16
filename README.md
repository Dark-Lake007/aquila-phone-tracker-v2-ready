# Aquila Phone Tracker v2

Consent-based live location sharing system:

- Android client obtains the device's own location after the user grants permission.
- The user explicitly starts/stops sharing.
- Linux FastAPI server receives authenticated location updates.
- Browser dashboard shows the latest location on a map.
- No phone-number-to-GPS lookup.
- No hidden tracking.
- No fake coordinates.
- OpenStreetMap attribution is included.

## Architecture

Android phone -> HTTPS POST -> FastAPI server -> browser dashboard

For continuous sharing, Android uses a visible foreground location service. Android
requires location permissions and a foreground-service `location` type for this use
case. Background access has additional platform restrictions.

## Server

```bash
sudo apt update
sudo apt install -y python3 python3-venv git
python3 -m venv .venv
source .venv/bin/activate
pip install -r server/requirements.txt
uvicorn server.main:app --host 0.0.0.0 --port 8000
```

Open:

http://SERVER_IP:8000/

The demo server uses a development token. Change `AQUILA_DEVICE_TOKEN` before any
real deployment and put the server behind HTTPS.

## Android

Open `android/` in Android Studio, set the server URL and token in `local.properties`,
then build the APK.

The app asks the user for location permission and has a visible Start sharing / Stop
sharing control. It does not silently start tracking.

## API

POST `/api/v1/location`

Header:

`Authorization: Bearer <device-token>`

JSON:

```json
{
  "device_id": "my-phone",
  "latitude": 31.5204,
  "longitude": 74.3587,
  "accuracy_m": 12.5,
  "timestamp": "2026-08-15T18:00:00Z"
}
```

GET `/api/v1/devices/{device_id}/latest`

## Map tiles

The dashboard uses OpenStreetMap tiles for normal interactive viewing and displays
the required attribution. Do not bulk-download or prefetch OSM tiles; see the OSM
Tile Usage Policy.

## Safety and privacy

Only enable sharing on a device whose owner has agreed to share its location.
The server stores only the latest location in this sample implementation.
For production, add authentication, HTTPS, retention controls, access logs, and
explicit consent records.
