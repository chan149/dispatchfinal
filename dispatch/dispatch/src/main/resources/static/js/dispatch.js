'use strict';

const PANABO_CENTER = [7.3084, 125.6847];

const TYPE_COLOR = {
    FIRE:    '#e8311a',
    POLICE:  '#1a8fe8',
    MEDICAL: '#22c55e',
    RESCUE:  '#f5a623',
};
const INCIDENT_COLORS = {
    FIRE:     '#e8311a',
    MEDICAL:  '#22c55e',
    ACCIDENT: '#f5a623',
    CRIME:    '#8b5cf6',
    FLOOD:    '#1a8fe8',
};

let map;
let stationMarkers   = {};
let incidentMarkers  = {};
let graphLayer       = null;
let activeControl    = null;
let activeIncidentId = null;
let currentFilter    = 'ALL';
let graphVisible     = false;
let tempIncidentMarker = null;
let pickingLocation = false;
let lastDijkstraDetails = null;
let lastDijkstraTotalKm = 0;
let lastDijkstraTotalMin = 0;

document.addEventListener('DOMContentLoaded', () => {
    // Hide developer overlay on click
    const devOverlay = document.getElementById('devOverlay');
    if (devOverlay) {
        devOverlay.addEventListener('click', () => {
            devOverlay.classList.add('hidden');
        });
    }

    renderIncidentList(SERVER_INCIDENTS);
    renderStationList(SERVER_STATIONS);
    startClock();
    setTimeout(initMap, 100);
    setupPickLocationButton();
    setupTypeChangeListener();
});

function initMap() {
    map = L.map('map').setView(PANABO_CENTER, 14);
    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
        maxZoom: 19,
        attribution: '© OpenStreetMap contributors',
    }).addTo(map);

    SERVER_STATIONS.forEach(placeStationMarker);
    SERVER_INCIDENTS.forEach(placeIncidentMarker);

    map.on('click', async (e) => {
        if (!pickingLocation) return;
        const { lat, lng } = e.latlng;

        if (tempIncidentMarker) map.removeLayer(tempIncidentMarker);
        tempIncidentMarker = L.marker([lat, lng], { draggable: true, autoPan: true, opacity: 1.0 }).addTo(map);
        tempIncidentMarker.bindPopup('📍 Drag marker to adjust location').openPopup();
        await updateLocationFields(lat, lng);

        tempIncidentMarker.on('dragend', async () => {
            const pos = tempIncidentMarker.getLatLng();
            await updateLocationFields(pos.lat, pos.lng);
            tempIncidentMarker.bindPopup('📍 Location updated').openPopup();
        });

        exitPickingMode();
    });

    const resizeHandler = () => map.invalidateSize(true);
    window.addEventListener('resize', resizeHandler);
    setTimeout(resizeHandler, 500);
    setTimeout(resizeHandler, 1000);
    setTimeout(resizeHandler, 2000);
}

function setupPickLocationButton() {
    const pickBtn = document.getElementById('pickLocationBtn');
    if (!pickBtn) return;
    pickBtn.addEventListener('click', enterPickingMode);
}

function setupTypeChangeListener() {
    const typeSelect = document.getElementById('incidentType');
    if (typeSelect) {
        typeSelect.addEventListener('change', async () => {
            const lat = parseFloat(document.getElementById('incidentLat').value);
            const lng = parseFloat(document.getElementById('incidentLng').value);
            if (!isNaN(lat) && !isNaN(lng) && lat !== 0 && lng !== 0) {
                await findNearestStationForCoords(lat, lng, typeSelect.value);
            }
        });
    }
}

async function findNearestStationForCoords(lat, lng, incidentType) {
    try {
        const res = await fetch('/api/route/nearest-station-by-coords', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ lat, lng, incidentType })
        });
        const data = await res.json();
        if (data.reachable) {
            displayNearestStationInfo(data);
        } else {
            displayNearestStationError(data.message || 'No station available');
        }
    } catch (err) {
        console.error(err);
        displayNearestStationError('Error finding nearest station');
    }
}

function displayNearestStationInfo(stationData) {
    let container = document.getElementById('nearestStationInfo');
    if (!container) {
        const modalBody = document.querySelector('#reportModal .modal__body');
        const existing = document.getElementById('nearestStationInfo');
        if (existing) existing.remove();
        container = document.createElement('div');
        container.id = 'nearestStationInfo';
        container.style.cssText = 'margin-top: 1rem; padding: 0.8rem; background: var(--bg3); border-radius: var(--radius); border-left: 3px solid var(--teal);';
        modalBody.appendChild(container);
    }
    container.innerHTML = `
        <div style="font-size:0.7rem; color:var(--teal); margin-bottom:0.3rem;">🚨 NEAREST STATION (Dijkstra)</div>
        <div style="font-weight:bold;">${stationData.selectedStationName}</div>
        <div>📏 Distance: ${stationData.totalDistanceKm.toFixed(2)} km</div>
        <div>⏱ ETA: ${stationData.totalTimeMinutes.toFixed(1)} min</div>
        <div>🚒 Available units: ${stationData.availableUnits || '?'}</div>
        <button id="quickDispatchBtn" class="btn btn--route" style="margin-top:0.5rem; font-size:0.7rem;">🚑 Report & Dispatch this station</button>
    `;
    const dispatchBtn = document.getElementById('quickDispatchBtn');
    if (dispatchBtn) {
        dispatchBtn.onclick = async () => {
            if (!tempIncidentMarker) {
                alert('Please pick a location first');
                return;
            }
            const payload = {
                type: document.getElementById('incidentType').value,
                severity: document.getElementById('incidentSeverity').value,
                address: document.getElementById('incidentAddress').value,
                latitude: parseFloat(document.getElementById('incidentLat').value),
                longitude: parseFloat(document.getElementById('incidentLng').value),
                description: document.getElementById('incidentDesc').value,
                reporterName: document.getElementById('reporterName').value,
                reporterContact: document.getElementById('reporterContact').value
            };
            try {
                const res = await fetch('/api/incidents', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) });
                const newIncident = await res.json();
                SERVER_INCIDENTS.push(newIncident);
                placeIncidentMarker(newIncident);
                renderIncidentList(SERVER_INCIDENTS);
                updateStatPills();
                if (tempIncidentMarker) map.removeLayer(tempIncidentMarker);
                tempIncidentMarker = null;
                closeReportModal();
                await dispatchNearestStation(newIncident.id);
                map.flyTo([newIncident.latitude, newIncident.longitude], 16);
            } catch(err) {
                alert('Failed to submit: ' + err.message);
            }
        };
    }
}

function displayNearestStationError(msg) {
    let container = document.getElementById('nearestStationInfo');
    if (!container) {
        const modalBody = document.querySelector('#reportModal .modal__body');
        const existing = document.getElementById('nearestStationInfo');
        if (existing) existing.remove();
        container = document.createElement('div');
        container.id = 'nearestStationInfo';
        container.style.cssText = 'margin-top: 1rem; padding: 0.8rem; background: var(--bg3); border-radius: var(--radius); border-left: 3px solid var(--accent);';
        modalBody.appendChild(container);
    }
    container.innerHTML = `<div style="color:var(--accent);">⚠ ${msg}</div>`;
}

function enterPickingMode() {
    if (pickingLocation) return;
    pickingLocation = true;

    const modal = document.getElementById('reportModal');
    if (modal) modal.classList.add('hidden');

    const legend = document.querySelector('.map-legend');
    if (legend) {
        const oldMsg = document.getElementById('pickingMsg');
        if (oldMsg) oldMsg.remove();
        const msg = document.createElement('div');
        msg.id = 'pickingMsg';
        msg.style.cssText = 'color: var(--green); font-size: 0.7rem; margin-top: 0.3rem;';
        msg.innerHTML = '🟢 PICKING MODE: Click on the map to place the incident pin.';
        legend.appendChild(msg);
    }

    const mapDiv = document.getElementById('map');
    if (mapDiv) mapDiv.style.cursor = 'crosshair';

    const btn = document.getElementById('pickLocationBtn');
    btn.textContent = '⌛ Click on the map to set pin…';
    btn.style.background = 'var(--green)';
    btn.disabled = true;
}

function exitPickingMode() {
    pickingLocation = false;

    const modal = document.getElementById('reportModal');
    if (modal) modal.classList.remove('hidden');

    const msg = document.getElementById('pickingMsg');
    if (msg) msg.remove();

    const mapDiv = document.getElementById('map');
    if (mapDiv) mapDiv.style.cursor = '';

    const btn = document.getElementById('pickLocationBtn');
    btn.textContent = '📍 Pick Location on Map';
    btn.style.background = 'var(--blue)';
    btn.disabled = false;

    const statusDiv = document.getElementById('locationStatus');
    if (statusDiv) {
        if (tempIncidentMarker) {
            statusDiv.innerHTML = '✅ Location set. You can drag the pin on the map to adjust.';
            statusDiv.style.color = 'var(--green)';
        } else {
            statusDiv.innerHTML = '🔴 No location selected. Click the button above, then click on the map.';
            statusDiv.style.color = 'var(--text3)';
        }
    }
}

async function updateLocationFields(lat, lng) {
    document.getElementById('incidentLat').value = lat.toFixed(6);
    document.getElementById('incidentLng').value = lng.toFixed(6);

    const addressInput = document.getElementById('incidentAddress');
    addressInput.value = 'Fetching address...';
    addressInput.disabled = true;

    try {
        const res = await fetch(`https://nominatim.openstreetmap.org/reverse?format=json&lat=${lat}&lon=${lng}&zoom=18&addressdetails=1`);
        const data = await res.json();
        if (data && data.display_name) {
            let addr = data.display_name;
            if (addr.endsWith(', Philippines')) addr = addr.slice(0, -13);
            addressInput.value = addr;
        } else {
            addressInput.value = 'Address not found';
        }
    } catch (err) {
        console.error(err);
        addressInput.value = 'Geocoding error';
    } finally {
        addressInput.disabled = false;
    }

    const incidentType = document.getElementById('incidentType').value;
    await findNearestStationForCoords(lat, lng, incidentType);
}

// ========== STATION & INCIDENT MARKERS ==========
function stationIcon(type) {
    const emoji = { FIRE: '🔴', POLICE: '🔵', MEDICAL: '🟢', RESCUE: '🟡' }[type] || '⚪';
    const color = TYPE_COLOR[type] || '#888';
    return L.divIcon({
        className: '',
        html: `<div style="background:${color};color:#fff;width:32px;height:32px;border-radius:50% 50% 50% 0;transform:rotate(-45deg);border:2px solid #fff;box-shadow:0 2px 8px rgba(0,0,0,.5);display:flex;align-items:center;justify-content:center;font-size:14px;"><span style="transform:rotate(45deg)">${emoji}</span></div>`,
        iconSize: [32,32], iconAnchor: [16,32], popupAnchor:[0,-34],
    });
}

function incidentIcon(type, severity) {
    const color = INCIDENT_COLORS[type] || '#8b5cf6';
    const pulse = severity === 'CRITICAL' ? 'animation:pulse 1s infinite;' : '';
    return L.divIcon({
        className: '',
        html: `<div style="background:${color};width:20px;height:20px;border-radius:50%;border:3px solid #fff;box-shadow:0 0 0 3px ${color}55,0 2px 8px rgba(0,0,0,.6);${pulse}"></div>`,
        iconSize: [20,20], iconAnchor: [10,10], popupAnchor:[0,-14],
    });
}

function placeStationMarker(station) {
    const marker = L.marker([station.latitude, station.longitude], { icon: stationIcon(station.type), title: station.name, zIndexOffset: 100 }).addTo(map);
    marker.bindPopup(stationPopupHtml(station), { maxWidth: 260 });
    stationMarkers[station.id] = marker;
}

function placeIncidentMarker(incident) {
    const marker = L.marker([incident.latitude, incident.longitude], { icon: incidentIcon(incident.type, incident.severity), title: `Incident #${incident.id}` }).addTo(map);
    marker.bindPopup(incidentPopupHtml(incident), { maxWidth: 280 });
    incidentMarkers[incident.id] = marker;
}

function stationPopupHtml(s) {
    return `<div style="font-family:'Rajdhani',sans-serif;min-width:200px"><div style="font-weight:700;font-size:1rem;margin-bottom:.4rem">${s.name}</div><div style="font-size:.75rem;color:#666;margin-bottom:.6rem">${s.address}</div><div style="font-size:.75rem;margin-bottom:.3rem">🚒 <b>${s.availableUnits}/${s.totalUnits}</b> units available</div><div style="font-size:.75rem;margin-bottom:.6rem">📞 ${s.contactNumber}</div><div style="display:flex;gap:.4rem;flex-wrap:wrap"><span style="background:${TYPE_COLOR[s.type]||'#888'};color:#fff;padding:.1rem .4rem;border-radius:3px;font-size:.65rem">${s.type}</span><span style="background:${s.status==='ACTIVE'?'#22c55e':'#888'};color:#fff;padding:.1rem .4rem;border-radius:3px;font-size:.65rem">${s.status}</span></div></div>`;
}

function incidentPopupHtml(i) {
    const statusColor = { PENDING:'#f5a623', DISPATCHED:'#1a8fe8', RESOLVED:'#22c55e' }[i.status];
    return `<div style="font-family:'Rajdhani',sans-serif;min-width:210px"><div style="font-weight:700;font-size:1rem;margin-bottom:.3rem">Incident #${i.id} — ${i.type}</div><div style="font-size:.75rem;color:#666;margin-bottom:.5rem">${i.address||'Unknown location'}</div><div style="font-size:.8rem;margin-bottom:.3rem">${i.description||''}</div><div style="display:flex;gap:.4rem;margin-bottom:.6rem;flex-wrap:wrap"><span style="background:${INCIDENT_COLORS[i.type]||'#888'};color:#fff;padding:.1rem .4rem;border-radius:3px;font-size:.65rem">${i.type}</span><span style="background:${statusColor};color:#fff;padding:.1rem .4rem;border-radius:3px;font-size:.65rem">${i.status}</span><span style="border:1px solid #ccc;padding:.1rem .4rem;border-radius:3px;font-size:.65rem">${i.severity}</span></div>${i.status === 'PENDING' ? `<div style="display:flex;gap:.4rem"><button onclick="openDispatchModal(${i.id})" style="background:#1a8fe8;color:#fff;border:none;border-radius:4px;padding:.3rem .6rem;cursor:pointer;font-size:.7rem;font-weight:600">🚒 Dispatch</button><button onclick="drawNearestRoute(${i.id})" style="background:#0fc4c4;color:#000;border:none;border-radius:4px;padding:.3rem .6rem;cursor:pointer;font-size:.7rem;font-weight:600">📍 Best Route (OSRM)</button></div>` : ''}</div>`;
}

// ========== ROUTING (OSRM with start+end only) ==========
async function drawRoute(stationId, incidentId) {
    clearActiveRoute();
    try {
        showRouteLoading(true);
        const res = await fetch('/api/route/station-to-incident', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ stationId, incidentId }) });
        const data = await res.json();
        if (!data.reachable) { showRouteError('No path found.'); return; }

        lastDijkstraDetails = data.edgeDetails;
        lastDijkstraTotalKm = data.totalDistanceKm;
        lastDijkstraTotalMin = data.totalTimeMinutes;

        // Use only first and last waypoint (let OSRM do the real routing)
        const waypoints = [];
        if (data.waypoints && data.waypoints.length >= 2) {
            waypoints.push(L.Routing.waypoint(L.latLng(data.waypoints[0][0], data.waypoints[0][1])));
            waypoints.push(L.Routing.waypoint(L.latLng(data.waypoints[data.waypoints.length-1][0], data.waypoints[data.waypoints.length-1][1])));
        }
        activeControl = L.Routing.control({
            waypoints: waypoints,
            router: L.Routing.osrmv1({ serviceUrl: 'https://router.project-osrm.org/route/v1', profile: 'driving' }),
            routeWhileDragging: false,
            addWaypoints: false,
            draggableWaypoints: false,
            fitSelectedRoutes: true,
            show: false,
            lineOptions: { styles: [{ color: '#0fc4c4', opacity: 0.4, weight: 10 }, { color: '#0fc4c4', opacity: 0.95, weight: 4 }], extendToWaypoints: true },
            createMarker: () => null
        }).addTo(map);

        activeControl.on('routesfound', (e) => {
            const route = e.routes[0];
            const osrmKm = (route.summary.totalDistance / 1000).toFixed(2);
            const osrmMin = Math.ceil(route.summary.totalTime / 60);
            showRoutePanel({
                title: `Station → Incident #${incidentId}`,
                distance: `${osrmKm} km (Dijkstra: ${data.totalDistanceKm.toFixed(2)} km)`,
                eta: `~${osrmMin} min (Dijkstra: ${data.totalTimeMinutes.toFixed(1)} min)`,
                roads: data.roadSegments || []
            });
        });

        activeControl.on('routingerror', (e) => { console.error(e.error); showRouteError('OSRM routing error.'); });
    } catch (err) { console.error(err); showRouteError('Failed to compute route.'); } finally { showRouteLoading(false); }
}

async function drawNearestRoute(incidentId) {
    clearActiveRoute();
    showRouteLoading(true);
    try {
        const res = await fetch('/api/route/nearest-station', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ incidentId }) });
        const data = await res.json();
        if (!data.reachable) { showRouteError('No station can reach this incident.'); return; }

        lastDijkstraDetails = data.edgeDetails;
        lastDijkstraTotalKm = data.totalDistanceKm;
        lastDijkstraTotalMin = data.totalTimeMinutes;

        const waypoints = [];
        if (data.waypoints && data.waypoints.length >= 2) {
            waypoints.push(L.Routing.waypoint(L.latLng(data.waypoints[0][0], data.waypoints[0][1])));
            waypoints.push(L.Routing.waypoint(L.latLng(data.waypoints[data.waypoints.length-1][0], data.waypoints[data.waypoints.length-1][1])));
        }
        activeControl = L.Routing.control({
            waypoints: waypoints,
            router: L.Routing.osrmv1({ serviceUrl: 'https://router.project-osrm.org/route/v1', profile: 'driving' }),
            routeWhileDragging: false,
            addWaypoints: false,
            draggableWaypoints: false,
            fitSelectedRoutes: true,
            show: false,
            lineOptions: { styles: [{ color: '#f5a623', opacity: 0.35, weight: 12 }, { color: '#f5a623', opacity: 1.0, weight: 4 }], extendToWaypoints: true },
            createMarker: () => null
        }).addTo(map);

        activeControl.on('routesfound', (e) => {
            const route = e.routes[0];
            const osrmKm = (route.summary.totalDistance / 1000).toFixed(2);
            const osrmMin = Math.ceil(route.summary.totalTime / 60);
            showRoutePanel({
                title: `Best: ${data.selectedStationName}`,
                distance: `${osrmKm} km`,
                eta: `~${osrmMin} min (Dijkstra: ${data.totalTimeMinutes.toFixed(1)} min)`,
                roads: data.roadSegments || []
            });
        });

        if (data.selectedStationId && stationMarkers[data.selectedStationId]) stationMarkers[data.selectedStationId].openPopup();
    } catch (err) { console.error(err); showRouteError('Failed to compute nearest route.'); } finally { showRouteLoading(false); }
}

async function dispatchNearestStation(incidentId) {
    try {
        const res = await fetch(`/api/route/incident/${incidentId}/dispatch-nearest`, { method: 'POST' });
        const data = await res.json();
        if (data.success) {
            const idx = SERVER_INCIDENTS.findIndex(i => i.id === incidentId);
            if (idx !== -1) {
                SERVER_INCIDENTS[idx] = data.incident;
                renderIncidentList(SERVER_INCIDENTS);
                updateStatPills();
            }
            drawRoute(data.stationId, incidentId);
            alert(`✅ Dispatched to ${data.stationName} (ETA ~${data.etaMinutes.toFixed(1)} min)`);
        } else {
            alert(`❌ Dispatch failed: ${data.message}`);
        }
    } catch (err) {
        console.error(err);
        alert('Error dispatching nearest station');
    }
}

function clearActiveRoute() {
    if (activeControl) { map.removeControl(activeControl); activeControl = null; }
    document.getElementById('routeInfo').classList.add('hidden');
}

async function toggleGraphOverlay() {
    if (graphVisible) { if (graphLayer) map.removeLayer(graphLayer); graphLayer = null; graphVisible = false; return; }
    try {
        const [nodesRes, edgesRes] = await Promise.all([ fetch('/api/route/graph/nodes').then(r=>r.json()), fetch('/api/route/graph/edges').then(r=>r.json()) ]);
        graphLayer = L.layerGroup();
        const drawn = new Set();
        edgesRes.forEach(e => {
            const key = [e.fromLat, e.fromLng, e.toLat, e.toLng].join(','); const rev = [e.toLat, e.toLng, e.fromLat, e.fromLng].join(',');
            if (drawn.has(rev)) return; drawn.add(key);
            const color = { HIGHWAY:'#e8311a', ARTERIAL:'#f5a623', COLLECTOR:'#1a8fe8', LOCAL:'#555' }[e.type] || '#555';
            L.polyline([[e.fromLat, e.fromLng], [e.toLat, e.toLng]], { color, weight: 2, opacity: 0.7, dashArray: '4 4' }).bindTooltip(`${e.road} — ${e.timeMin} min`, { sticky: true }).addTo(graphLayer);
        });
        nodesRes.forEach(n => {
            const color = { INTERSECTION:'#fff', STATION:'#0fc4c4', WAYPOINT:'#888', INCIDENT:'#e8311a' }[n.type] || '#fff';
            L.circleMarker([n.lat, n.lng], { radius: n.type === 'STATION' ? 6 : 4, color, fillColor: color, fillOpacity: 0.9, weight: 1 }).bindTooltip(`[${n.id}] ${n.name}`, { sticky: true }).addTo(graphLayer);
        });
        graphLayer.addTo(map);
        graphVisible = true;
    } catch (err) { console.error(err); }
}

function showDijkstraCalculation() {
    if (!lastDijkstraDetails || lastDijkstraDetails.length === 0) {
        alert('No Dijkstra route data available. Please compute a route first.');
        return;
    }

    const modalBody = document.getElementById('calcModalBody');
    let html = `
        <table style="width:100%; border-collapse: collapse; font-size: 0.8rem;">
            <thead>
                <tr><th style="text-align:left; border-bottom:1px solid var(--border);">Road Segment</th>
                    <th style="text-align:right; border-bottom:1px solid var(--border);">Dist (km)</th>
                    <th style="text-align:right; border-bottom:1px solid var(--border);">Time (min)</th>
                    <th style="text-align:right; border-bottom:1px solid var(--border);">Cumulative (min)</th>
                </tr>
            </thead>
            <tbody>
    `;
    for (let seg of lastDijkstraDetails) {
        html += `
            <tr>
                <td style="padding:4px 0;">${seg.roadName || '—'}</td>
                <td style="text-align:right;">${seg.distanceKm.toFixed(2)}</td>
                <td style="text-align:right;">${seg.timeMinutes.toFixed(1)}</td>
                <td style="text-align:right;">${seg.cumulativeTimeMinutes.toFixed(1)}</td>
            </tr>
        `;
    }
    html += `
            </tbody>
        </table>
        <div style="margin-top: 16px; padding-top: 8px; border-top: 1px solid var(--border);">
            <strong>Total distance (Dijkstra):</strong> ${lastDijkstraTotalKm.toFixed(2)} km<br>
            <strong>Total travel time (Dijkstra):</strong> ${lastDijkstraTotalMin.toFixed(1)} min
        </div>
    `;
    modalBody.innerHTML = html;

    document.getElementById('modalOverlay').classList.remove('hidden');
    document.getElementById('calcModal').classList.remove('hidden');
}

function closeCalcModal() {
    document.getElementById('modalOverlay').classList.add('hidden');
    document.getElementById('calcModal').classList.add('hidden');
}

// ========== SIDEBAR RENDERING ==========
function renderIncidentList(incidents) {
    const container = document.getElementById('incidentList');
    const filtered = currentFilter === 'ALL' ? incidents : incidents.filter(i => i.status === currentFilter);
    if (filtered.length === 0) { 
        container.innerHTML = `<div style="padding:1.5rem;text-align:center;color:var(--text3);font-size:.8rem">No incidents found</div>`; 
        return; 
    }
    container.innerHTML = filtered.map(i => { 
        const t = i.reportedAt ? new Date(i.reportedAt).toLocaleTimeString('en-PH',{hour:'2-digit',minute:'2-digit'}) : '—'; 
        return `<div class="incident-card" onclick="focusIncident(${i.id})">
            <div class="card-top">
                <span class="card-type-badge badge--${i.type}">${i.type}</span>
                <span class="card-severity sev--${i.severity}">${i.severity}</span>
                <span class="card-status status--${i.status}">${i.status}</span>
            </div>
            <div class="card-address">📍 ${i.address || 'Unknown location'}</div>
            <div class="card-desc">${i.description || ''}</div>
            <div class="card-time">🕐 ${t}</div>
            <div class="card-actions">
                ${i.status === 'PENDING' ? 
                    `<button class="btn btn--route" onclick="event.stopPropagation(); drawNearestRoute(${i.id})">🗺 Best Route (OSRM)</button>
                     <button class="btn btn--dispatch-nearest" onclick="event.stopPropagation(); dispatchNearestStation(${i.id})">🚨 Dispatch Nearest</button>
                     <button class="btn btn--dispatch" onclick="event.stopPropagation(); openDispatchModal(${i.id})">🚒 Choose Station</button>` : ''}
                ${i.status === 'DISPATCHED' ? 
                    `<button class="btn btn--route" onclick="event.stopPropagation(); drawRoute(${i.assignedStationId}, ${i.id})">🗺 View Route (OSRM)</button>
                     <button class="btn btn--resolve" onclick="event.stopPropagation(); resolveIncident(${i.id})">✓ Resolve</button>` : ''}
            </div>
        </div>`; 
    }).join('');
}

function filterIncidents(status) { 
    currentFilter = status; 
    document.querySelectorAll('.filter-btn').forEach(b=>b.classList.remove('filter-btn--active')); 
    event.target.classList.add('filter-btn--active'); 
    renderIncidentList(SERVER_INCIDENTS); 
}

function focusIncident(id) { 
    const marker = incidentMarkers[id]; 
    if(marker) { 
        map.flyTo(marker.getLatLng(),16,{duration:0.8}); 
        marker.openPopup(); 
    } 
}

function renderStationList(stations) { 
    const container = document.getElementById('stationList'); 
    container.innerHTML = stations.map(s => `<div class="station-card" onclick="focusStation(${s.id})">
        <div class="station-name"><span style="color:${TYPE_COLOR[s.type]||'#888'}">●</span> ${s.name}</div>
        <div class="station-meta">📍 ${s.address}</div>
        <div class="station-meta">📞 ${s.contactNumber}</div>
        <div class="station-units">Units: ${s.availableUnits}/${s.totalUnits} available</div>
    </div>`).join(''); 
}

function focusStation(id) { 
    const marker = stationMarkers[id]; 
    if(marker) { 
        map.flyTo(marker.getLatLng(),16,{duration:0.8}); 
        marker.openPopup(); 
    } 
}

function showTab(name) { 
    document.querySelectorAll('.tab-content').forEach(t=>t.classList.add('hidden')); 
    document.querySelectorAll('.tab').forEach(t=>t.classList.remove('tab--active')); 
    document.getElementById(`tab-${name}`).classList.remove('hidden'); 
    event.target.classList.add('tab--active'); 
}

// ========== MODAL FUNCTIONS ==========
function openReportModal() {
    if (tempIncidentMarker) { map.removeLayer(tempIncidentMarker); tempIncidentMarker = null; }
    pickingLocation = false;
    document.getElementById('incidentLat').value = '';
    document.getElementById('incidentLng').value = '';
    document.getElementById('incidentAddress').value = '';
    document.getElementById('incidentDesc').value = '';
    document.getElementById('reporterName').value = '';
    document.getElementById('reporterContact').value = '';
    const btn = document.getElementById('pickLocationBtn');
    if (btn) {
        btn.textContent = '📍 Pick Location on Map';
        btn.style.background = 'var(--blue)';
        btn.disabled = false;
    }
    const statusDiv = document.getElementById('locationStatus');
    if (statusDiv) {
        statusDiv.innerHTML = '🔴 No location selected. Click the button above, then click on the map.';
        statusDiv.style.color = 'var(--text3)';
    }
    const oldInfo = document.getElementById('nearestStationInfo');
    if (oldInfo) oldInfo.remove();
    document.getElementById('modalOverlay').classList.remove('hidden');
    document.getElementById('reportModal').classList.remove('hidden');
}

function closeReportModal() {
    if (tempIncidentMarker) { map.removeLayer(tempIncidentMarker); tempIncidentMarker = null; }
    pickingLocation = false;
    document.getElementById('map').style.cursor = '';
    const msg = document.getElementById('pickingMsg');
    if (msg) msg.remove();
    document.getElementById('modalOverlay').classList.add('hidden');
    document.getElementById('reportModal').classList.add('hidden');
}

async function submitIncident() {
    if (!tempIncidentMarker) {
        alert('Please pick a location on the map first (click "Pick Location" button, then click the map).');
        return;
    }
    const lat = parseFloat(document.getElementById('incidentLat').value);
    const lng = parseFloat(document.getElementById('incidentLng').value);
    if (isNaN(lat) || isNaN(lng)) { alert('Invalid coordinates.'); return; }
    const payload = {
        type: document.getElementById('incidentType').value,
        severity: document.getElementById('incidentSeverity').value,
        address: document.getElementById('incidentAddress').value,
        latitude: lat,
        longitude: lng,
        description: document.getElementById('incidentDesc').value,
        reporterName: document.getElementById('reporterName').value,
        reporterContact: document.getElementById('reporterContact').value
    };
    try {
        const res = await fetch('/api/incidents', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload) });
        const incident = await res.json();
        SERVER_INCIDENTS.push(incident);
        placeIncidentMarker(incident);
        renderIncidentList(SERVER_INCIDENTS);
        updateStatPills();
        if (tempIncidentMarker) { map.removeLayer(tempIncidentMarker); tempIncidentMarker = null; }
        closeReportModal();
        map.flyTo([incident.latitude, incident.longitude], 16);
        setTimeout(() => incidentMarkers[incident.id]?.openPopup(), 900);
    } catch(err) { alert('Failed to submit: ' + err.message); }
}

function openDispatchModal(incidentId) {
    activeIncidentId = incidentId;
    const container = document.getElementById('dispatchStationList');
    container.innerHTML = SERVER_STATIONS.filter(s=>s.status==='ACTIVE' && s.availableUnits>0).map(s=>`<div class="station-card" style="cursor:pointer" onclick="selectDispatchStation(${s.id})">
        <div class="station-name"><span style="color:${TYPE_COLOR[s.type]}">●</span> ${s.name}</div>
        <div class="station-meta">${s.type} · ${s.availableUnits} units available</div>
        <div style="margin-top:.4rem"><button class="btn btn--route" style="font-size:.7rem" onclick="event.stopPropagation(); drawRoute(${s.id}, ${incidentId}); closeDispatchModal()">🗺 Preview Route (OSRM)</button></div>
    </div>`).join('');
    document.getElementById('modalOverlay').classList.remove('hidden');
    document.getElementById('dispatchModal').classList.remove('hidden');
}

function closeDispatchModal() {
    document.getElementById('modalOverlay').classList.add('hidden');
    document.getElementById('dispatchModal').classList.add('hidden');
    activeIncidentId = null;
}

async function selectDispatchStation(stationId) {
    if (!activeIncidentId) return;
    try {
        await fetch(`/api/incidents/${activeIncidentId}/dispatch`, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ stationId }) });
        const incident = SERVER_INCIDENTS.find(i=>i.id===activeIncidentId);
        if (incident) { incident.status = 'DISPATCHED'; incident.assignedStationId = stationId; }
        renderIncidentList(SERVER_INCIDENTS);
        updateStatPills();
        closeDispatchModal();
        drawRoute(stationId, activeIncidentId);
    } catch(err) { alert('Dispatch failed: ' + err.message); }
}

async function resolveIncident(incidentId) {
    try {
        await fetch(`/api/incidents/${incidentId}/resolve`, { method: 'POST' });
        const incident = SERVER_INCIDENTS.find(i=>i.id===incidentId);
        if (incident) incident.status = 'RESOLVED';
        renderIncidentList(SERVER_INCIDENTS);
        updateStatPills();
        clearActiveRoute();
    } catch(err) { alert('Resolve failed: ' + err.message); }
}

function showRoutePanel({ title, distance, eta, roads }) {
    document.getElementById('routeTitle').textContent = title;
    document.getElementById('routeDistance').textContent = distance;
    document.getElementById('routeEta').textContent = eta;
    const roadEl = document.getElementById('routeRoad');
    if (roadEl) roadEl.textContent = roads.join(' → ') || 'Road network';
    document.getElementById('routeInfo').classList.remove('hidden');
}

function showRouteLoading(show) {
    if (show) {
        document.getElementById('routeInfo').classList.remove('hidden');
        document.getElementById('routeTitle').textContent = 'Computing route…';
        document.getElementById('routeDistance').textContent = '—';
        document.getElementById('routeEta').textContent = '—';
    }
}

function showRouteError(msg) {
    document.getElementById('routeInfo').classList.remove('hidden');
    document.getElementById('routeTitle').textContent = '⚠ Route Error';
    document.getElementById('routeDistance').textContent = msg;
    document.getElementById('routeEta').textContent = '—';
}

function updateStatPills() {
    const pending = SERVER_INCIDENTS.filter(i=>i.status==='PENDING').length;
    const dispatched = SERVER_INCIDENTS.filter(i=>i.status==='DISPATCHED').length;
    document.querySelector('#pill-pending .stat-pill__num').textContent = pending;
    document.querySelector('#pill-dispatched .stat-pill__num').textContent = dispatched;
    document.querySelector('#pill-stations .stat-pill__num').textContent = SERVER_STATIONS.length;
}

function startClock() {
    const tick = () => {
        document.getElementById('clock').textContent = new Date().toLocaleTimeString('en-PH', { hour12: false });
    };
    tick();
    setInterval(tick, 1000);
}

// Attach global event listeners
document.addEventListener('DOMContentLoaded', () => {
    document.getElementById('reportBtn').addEventListener('click', openReportModal);
    document.getElementById('closeModalBtn').addEventListener('click', closeReportModal);
    document.getElementById('cancelReportBtn').addEventListener('click', closeReportModal);
    document.getElementById('submitIncidentBtn').addEventListener('click', submitIncident);
    document.getElementById('closeDispatchBtn').addEventListener('click', closeDispatchModal);
    document.getElementById('cancelDispatchBtn').addEventListener('click', closeDispatchModal);
    document.getElementById('toggleGraphBtn').addEventListener('click', toggleGraphOverlay);
    document.getElementById('closeRouteBtn').addEventListener('click', clearActiveRoute);
    document.getElementById('modalOverlay').addEventListener('click', () => { closeReportModal(); closeDispatchModal(); closeCalcModal(); });

    document.getElementById('showCalcBtn').addEventListener('click', showDijkstraCalculation);
    document.getElementById('closeCalcBtn').addEventListener('click', closeCalcModal);
    document.getElementById('cancelCalcBtn').addEventListener('click', closeCalcModal);

    document.querySelectorAll('.tab').forEach(tab => {
        tab.addEventListener('click', () => {
            const target = tab.getAttribute('data-tab');
            document.querySelectorAll('.tab').forEach(t => t.classList.remove('tab--active'));
            tab.classList.add('tab--active');
            document.getElementById('tab-incidents').classList.add('hidden');
            document.getElementById('tab-stations').classList.add('hidden');
            if (target === 'incidents') document.getElementById('tab-incidents').classList.remove('hidden');
            else document.getElementById('tab-stations').classList.remove('hidden');
        });
    });

    document.querySelectorAll('.filter-btn').forEach(btn => {
        btn.addEventListener('click', (e) => {
            currentFilter = btn.getAttribute('data-filter');
            document.querySelectorAll('.filter-btn').forEach(b => b.classList.remove('filter-btn--active'));
            btn.classList.add('filter-btn--active');
            renderIncidentList(SERVER_INCIDENTS);
        });
    });
});

// Expose functions for dynamic HTML buttons
window.openDispatchModal = openDispatchModal;
window.selectDispatchStation = selectDispatchStation;
window.resolveIncident = resolveIncident;
window.drawNearestRoute = drawNearestRoute;
window.drawRoute = drawRoute;
window.focusIncident = focusIncident;
window.focusStation = focusStation;
window.dispatchNearestStation = dispatchNearestStation;