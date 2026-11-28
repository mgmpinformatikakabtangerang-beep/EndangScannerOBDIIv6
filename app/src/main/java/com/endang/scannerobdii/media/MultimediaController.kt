package com.endang.scannerobdii.media

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import java.net.URLEncoder

class MultimediaController(private val context: Context) {
    private var mediaPlayer: MediaPlayer? = null
    var currentTrackUri: String? = null
        private set
    var currentTrackTitle: String = "Belum ada lagu dipilih"
        private set
    var isPlaying: Boolean = false
        private set

    fun playAudioUri(uriString: String, title: String): Boolean {
        return try {
            stopAudio()
            val mp = MediaPlayer().apply {
                setDataSource(context, Uri.parse(uriString))
                prepare()
                start()
                setOnCompletionListener {
                    this@MultimediaController.isPlaying = false
                }
            }
            mediaPlayer = mp
            currentTrackUri = uriString
            currentTrackTitle = title
            isPlaying = true
            true
        } catch (_: Exception) {
            isPlaying = false
            false
        }
    }

    fun togglePlayPause(): Boolean {
        val mp = mediaPlayer ?: return false
        return try {
            if (mp.isPlaying) {
                mp.pause()
                isPlaying = false
            } else {
                mp.start()
                isPlaying = true
            }
            isPlaying
        } catch (_: Exception) {
            false
        }
    }

    fun stopAudio() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {}
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {}
        mediaPlayer = null
        isPlaying = false
    }

    fun buildYouTubeUrl(queryOrInput: String): String {
        val trimmed = queryOrInput.trim()
        if (trimmed.isEmpty()) return "https://m.youtube.com"
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://m.youtube.com/results?search_query=$encoded"
    }

    fun buildGoogleMapsUrl(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        if (trimmed.isEmpty()) {
            return "https://www.openstreetmap.org/?mlat=-6.1783&mlon=106.6319#map=14/-6.1783/106.6319"
        }
        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        return "https://www.openstreetmap.org/search?query=$encoded"
    }

    fun buildEmbeddedMapHtml(destinationOrQuery: String, reloadNonce: Int): String {
        val safeQuery = destinationOrQuery.trim().ifEmpty { "Tangerang" }
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("'", "\\'")
            .replace("<", "&lt;")

        return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8" />
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
<style>
* { box-sizing: border-box; margin: 0; padding: 0; }
html, body {
  width: 100%;
  height: 100%;
  background: #172638;
  color: #ffffff;
  font-family: sans-serif;
  overflow: hidden;
  touch-action: none;
}
#mapStage {
  position: absolute;
  top: 0; left: 0; right: 0; bottom: 0;
  background-color: #172638;
  background-image:
    linear-gradient(rgba(0, 229, 255, 0.14) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 229, 255, 0.14) 1px, transparent 1px);
  background-size: 36px 36px;
  overflow: hidden;
}
#tileLayer {
  position: absolute;
  top: 0; left: 0;
  width: 100%; height: 100%;
}
.tile {
  position: absolute;
  width: 256px;
  height: 256px;
  border: 0;
  user-select: none;
  -webkit-user-drag: none;
}
#pin {
  position: absolute;
  left: 50%;
  top: 50%;
  width: 18px;
  height: 18px;
  margin-left: -9px;
  margin-top: -9px;
  border-radius: 50%;
  background: #ff3d00;
  border: 3px solid #ffffff;
  box-shadow: 0 0 12px rgba(255, 61, 0, 0.95);
  z-index: 20;
  pointer-events: none;
}
#topBar {
  position: absolute;
  top: 8px;
  left: 8px;
  right: 8px;
  background: rgba(10, 20, 34, 0.92);
  border: 1px solid #00e5ff;
  border-radius: 8px;
  padding: 6px 10px;
  font-size: 12px;
  color: #e0f7fa;
  z-index: 30;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
#bottomInfo {
  position: absolute;
  left: 8px;
  bottom: 8px;
  background: rgba(10, 20, 34, 0.90);
  border: 1px solid rgba(118, 255, 3, 0.6);
  border-radius: 6px;
  padding: 5px 9px;
  font-size: 11px;
  color: #76ff03;
  z-index: 30;
}
#ctrl {
  position: absolute;
  right: 8px;
  bottom: 8px;
  display: flex;
  gap: 6px;
  z-index: 30;
}
button {
  background: #0f253a;
  color: #00e5ff;
  border: 1px solid #00e5ff;
  border-radius: 6px;
  padding: 6px 12px;
  font-size: 14px;
  font-weight: bold;
}
</style>
</head>
<body data-nonce="$reloadNonce">
<div id="mapStage">
  <div id="tileLayer"></div>
  <div id="pin"></div>
</div>
<div id="topBar">Peta: $safeQuery</div>
<div id="bottomInfo" id="coordText">-6.1783, 106.6319 (Zoom 14)</div>
<div id="ctrl">
  <button id="btnIn">+</button>
  <button id="btnOut">-</button>
  <button id="btnGps">GPS</button>
</div>
<script>
(function() {
  var stage = document.getElementById("mapStage");
  var tileLayer = document.getElementById("tileLayer");
  var topBar = document.getElementById("topBar");
  var bottomInfo = document.getElementById("bottomInfo");

  var lat = -6.1783;
  var lon = 106.6319;
  var zoom = 14;
  var title = "$safeQuery";
  var dragging = false;
  var lastX = 0;
  var lastY = 0;

  var providers = [
    function(z, x, y) { return "https://a.basemaps.cartocdn.com/rastertiles/voyager/" + z + "/" + x + "/" + y + ".png"; },
    function(z, x, y) { return "https://tile.openstreetmap.org/" + z + "/" + x + "/" + y + ".png"; },
    function(z, x, y) { return "https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/" + z + "/" + y + "/" + x; }
  ];

  function lat2tile(a, z) {
    return (1 - Math.log(Math.tan(a * Math.PI / 180) + 1 / Math.cos(a * Math.PI / 180)) / Math.PI) / 2 * Math.pow(2, z);
  }
  function lon2tile(b, z) {
    return (b + 180) / 360 * Math.pow(2, z);
  }
  function tile2lat(y, z) {
    var n = Math.PI - 2 * Math.PI * y / Math.pow(2, z);
    return 180 / Math.PI * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)));
  }
  function tile2lon(x, z) {
    return x / Math.pow(2, z) * 360 - 180;
  }

  function renderTiles() {
    var w = stage.clientWidth || window.innerWidth || 640;
    var h = stage.clientHeight || window.innerHeight || 320;
    var n = Math.pow(2, zoom);
    var centerX = lon2tile(lon, zoom);
    var centerY = lat2tile(lat, zoom);
    var tileSize = 256;

    var startX = Math.floor(centerX - (w / 2) / tileSize) - 1;
    var endX = Math.floor(centerX + (w / 2) / tileSize) + 1;
    var startY = Math.floor(centerY - (h / 2) / tileSize) - 1;
    var endY = Math.floor(centerY + (h / 2) / tileSize) + 1;

    var frag = document.createDocumentFragment();
    for (var tx = startX; tx <= endX; tx++) {
      for (var ty = startY; ty <= endY; ty++) {
        if (ty < 0 || ty >= n) continue;
        var wrappedX = ((tx % n) + n) % n;
        var px = Math.round((w / 2) + (tx - centerX) * tileSize);
        var py = Math.round((h / 2) + (ty - centerY) * tileSize);

        var img = document.createElement("img");
        img.className = "tile";
        img.style.left = px + "px";
        img.style.top = py + "px";
        img.dataset.pIdx = "0";
        img.dataset.z = String(zoom);
        img.dataset.x = String(wrappedX);
        img.dataset.y = String(ty);
        img.onerror = function() {
          var idx = parseInt(this.dataset.pIdx || "0", 10) + 1;
          if (idx < providers.length) {
            this.dataset.pIdx = String(idx);
            this.src = providers[idx](this.dataset.z, this.dataset.x, this.dataset.y);
          } else {
            this.style.display = "none";
          }
        };
        img.src = providers[0](zoom, wrappedX, ty);
        frag.appendChild(img);
      }
    }
    tileLayer.innerHTML = "";
    tileLayer.appendChild(frag);
    bottomInfo.innerText = title + " | " + lat.toFixed(4) + ", " + lon.toFixed(4) + " (z" + zoom + ")";
  }

  stage.addEventListener("touchstart", function(e) {
    if (e.touches && e.touches.length > 0) {
      dragging = true;
      lastX = e.touches[0].clientX;
      lastY = e.touches[0].clientY;
    }
  }, { passive: true });

  stage.addEventListener("touchmove", function(e) {
    if (!dragging || !e.touches || e.touches.length === 0) return;
    var dx = e.touches[0].clientX - lastX;
    var dy = e.touches[0].clientY - lastY;
    lastX = e.touches[0].clientX;
    lastY = e.touches[0].clientY;
    var centerX = lon2tile(lon, zoom) - dx / 256;
    var centerY = lat2tile(lat, zoom) - dy / 256;
    var n = Math.pow(2, zoom);
    centerY = Math.max(0.1, Math.min(n - 0.1, centerY));
    lon = tile2lon(centerX, zoom);
    lat = tile2lat(centerY, zoom);
    renderTiles();
  }, { passive: true });

  stage.addEventListener("touchend", function() { dragging = false; });

  stage.addEventListener("mousedown", function(e) {
    dragging = true;
    lastX = e.clientX;
    lastY = e.clientY;
  });
  window.addEventListener("mousemove", function(e) {
    if (!dragging) return;
    var dx = e.clientX - lastX;
    var dy = e.clientY - lastY;
    lastX = e.clientX;
    lastY = e.clientY;
    var centerX = lon2tile(lon, zoom) - dx / 256;
    var centerY = lat2tile(lat, zoom) - dy / 256;
    var n = Math.pow(2, zoom);
    centerY = Math.max(0.1, Math.min(n - 0.1, centerY));
    lon = tile2lon(centerX, zoom);
    lat = tile2lat(centerY, zoom);
    renderTiles();
  });
  window.addEventListener("mouseup", function() { dragging = false; });

  document.getElementById("btnIn").onclick = function() {
    zoom = Math.min(18, zoom + 1);
    renderTiles();
  };
  document.getElementById("btnOut").onclick = function() {
    zoom = Math.max(3, zoom - 1);
    renderTiles();
  };
  document.getElementById("btnGps").onclick = function() {
    if (navigator.geolocation) {
      topBar.innerText = "Mencari GPS...";
      navigator.geolocation.getCurrentPosition(function(pos) {
        lat = pos.coords.latitude;
        lon = pos.coords.longitude;
        zoom = 15;
        title = "Lokasi GPS";
        topBar.innerText = "GPS Aktif: " + lat.toFixed(4) + ", " + lon.toFixed(4);
        renderTiles();
      }, function() {
        topBar.innerText = "GPS belum mengunci — menampilkan: " + title;
        renderTiles();
      });
    }
  };

  if (title && title.length > 0) {
    fetch("https://nominatim.openstreetmap.org/search?format=json&limit=1&q=" + encodeURIComponent(title))
      .then(function(r) { return r.json(); })
      .then(function(arr) {
        if (arr && arr.length > 0) {
          lat = parseFloat(arr[0].lat);
          lon = parseFloat(arr[0].lon);
          zoom = 15;
          title = arr[0].display_name.split(",")[0];
          topBar.innerText = "Lokasi: " + arr[0].display_name;
          renderTiles();
        }
      })
      .catch(function() {});
  }

  window.addEventListener("resize", renderTiles);
  renderTiles();
  setTimeout(renderTiles, 250);
  setTimeout(renderTiles, 900);
})();
</script>
</body>
</html>
""".trimIndent()
    }

    fun handleSpecialScheme(rawUrl: String): Boolean {
        val lower = rawUrl.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return false
        }
        return try {
            if (lower.startsWith("intent://")) {
                val parsed = Intent.parseUri(rawUrl, Intent.URI_INTENT_SCHEME)
                val fallbackUrl = parsed.getStringExtra("browser_fallback_url")
                if (!fallbackUrl.isNullOrBlank()) {
                    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    context.startActivity(webIntent)
                    return true
                }
                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(parsed)
                true
            } else {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(rawUrl)).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }
        } catch (_: Exception) {
            true
        }
    }

    fun launchExternalMapsNavigation(destinationOrQuery: String): String {
        val trimmed = destinationOrQuery.trim()
        val navUri = if (trimmed.isEmpty()) {
            Uri.parse("https://maps.google.com/?q=Indonesia")
        } else {
            Uri.parse("google.navigation:q=${Uri.encode(trimmed)}")
        }
        val primaryIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(primaryIntent)
            "Membuka aplikasi navigasi untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
        } catch (_: Exception) {
            try {
                val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildGoogleMapsUrl(trimmed))).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallbackIntent)
                "Membuka peta di browser untuk: ${if (trimmed.isEmpty()) "Peta" else trimmed}"
            } catch (_: Exception) {
                "Gagal membuka aplikasi peta eksternal. Gunakan peta bawaan di bawah."
            }
        }
    }
}
