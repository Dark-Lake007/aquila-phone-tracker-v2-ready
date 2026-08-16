from datetime import datetime, timezone
import os
from fastapi import FastAPI, Header, HTTPException
from fastapi.responses import HTMLResponse
from pydantic import BaseModel, Field

app = FastAPI(title="Aquila Phone Tracker v2", version="2.0.0")

TOKEN = os.getenv("AQUILA_DEVICE_TOKEN", "CHANGE-ME")
locations: dict[str, dict] = {}

class LocationUpdate(BaseModel):
    device_id: str = Field(min_length=1, max_length=100)
    latitude: float = Field(ge=-90, le=90)
    longitude: float = Field(ge=-180, le=180)
    accuracy_m: float | None = Field(default=None, ge=0)
    timestamp: datetime

def auth(value: str | None):
    if value != f"Bearer {TOKEN}":
        raise HTTPException(status_code=401, detail="Invalid device token.")

@app.get("/", response_class=HTMLResponse)
def dashboard():
    return DASHBOARD

@app.get("/health")
def health():
    return {"status": "ok", "devices": len(locations)}

@app.post("/api/v1/location")
def update_location(item: LocationUpdate, authorization: str | None = Header(default=None)):
    auth(authorization)
    data = item.model_dump()
    data["timestamp"] = data["timestamp"].astimezone(timezone.utc).isoformat()
    locations[item.device_id] = data
    return {"ok": True}

@app.get("/api/v1/devices")
def list_devices(authorization: str | None = Header(default=None)):
    auth(authorization)
    return {"devices": list(locations.values())}

@app.get("/api/v1/devices/{device_id}/latest")
def latest(device_id: str, authorization: str | None = Header(default=None)):
    auth(authorization)
    data = locations.get(device_id)
    if data is None:
        raise HTTPException(status_code=404, detail="No location shared for this device.")
    return data

DASHBOARD = r"""<!doctype html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>Aquila Phone Tracker v2</title>
<link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
<style>
html,body,#map{height:100%;margin:0}
#panel{position:fixed;z-index:1000;top:12px;left:12px;background:white;padding:12px;border-radius:8px;font:14px sans-serif;box-shadow:0 2px 8px #555}
</style>
</head>
<body>
<div id="panel">
  <b>Aquila Phone Tracker v2</b><br>
  Consent-based sharing only.<br>
  <button onclick="refresh()">Refresh</button>
  <span id="status"></span>
</div>
<div id="map"></div>
<script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
<script>
const map=L.map('map').setView([30,70],5);
L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{
  maxZoom:19,
  attribution:'&copy; OpenStreetMap contributors'
}).addTo(map);
let markers=[];
async function refresh(){
  const status=document.getElementById('status');
  status.textContent=' loading...';
  markers.forEach(m=>map.removeLayer(m)); markers=[];
  try{
    const r=await fetch('/api/v1/devices');
    if(!r.ok) throw new Error('Dashboard API requires server-side dashboard auth in production.');
    const data=await r.json();
    for(const d of data.devices){
      const m=L.marker([d.latitude,d.longitude]).addTo(map)
        .bindPopup(`<b>${escapeHtml(d.device_id)}</b><br>Accuracy: ${d.accuracy_m ?? 'unknown'} m<br>${escapeHtml(d.timestamp)}`);
      markers.push(m);
    }
    if(markers.length) map.fitBounds(L.featureGroup(markers).getBounds().pad(0.2));
    status.textContent=` ${markers.length} device(s)`;
  }catch(e){status.textContent=' '+e.message}
}
function escapeHtml(s){return String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]))}
refresh();
setInterval(refresh,10000);
</script>
</body>
</html>"""
