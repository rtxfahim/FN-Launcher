const OWNER = "rtxfahim";
const REPO = "FN-Launcher";
const API = `https://api.github.com/repos/${OWNER}/${REPO}/releases/latest`;
const RELEASES = `https://github.com/${OWNER}/${REPO}/releases`;
const $ = (id) => document.getElementById(id);

$("year").textContent = new Date().getFullYear();

function prettySize(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) return "Size unavailable";
  const mb = bytes / (1024 * 1024);
  return mb >= 1024 ? `${(mb / 1024).toFixed(2)} GB` : `${mb.toFixed(1)} MB`;
}

function formatDate(value) {
  if (!value) return "Date not provided";
  return new Date(value).toLocaleDateString(undefined, { year: "numeric", month: "short", day: "numeric" });
}

function makeAssetRow(asset) {
  const row = document.createElement("div");
  row.className = "asset-row";
  const info = document.createElement("div");
  const name = document.createElement("div");
  name.className = "asset-name";
  name.textContent = asset.name;
  const meta = document.createElement("div");
  meta.className = "asset-meta";
  meta.textContent = `APK · ${prettySize(asset.size)} · ${asset.download_count ?? 0} downloads`;
  info.append(name, meta);
  const link = document.createElement("a");
  link.className = "asset-download";
  link.href = asset.browser_download_url;
  link.textContent = "DOWNLOAD ↗";
  link.target = "_blank";
  link.rel = "noopener";
  row.append(info, link);
  return row;
}

function showNoRelease(message) {
  $("hero-release").textContent = "OFFICIAL ANDROID LAUNCHER";
  $("release-version").textContent = "COMING SOON";
  $("release-name").textContent = "No public release found";
  $("release-date").textContent = "No published release";
  $("release-body").textContent = message;
  $("download-version").textContent = "NO APK PUBLISHED YET";
  $("download-info").textContent = "The official download link will appear here when an APK is published in GitHub Releases.";
  $("asset-list").textContent = "";
  $("asset-list").append(Object.assign(document.createElement("div"), {
    className: "asset-empty",
    textContent: "No APK is available yet. Check the official Releases page for updates."
  }));
}

async function loadLatestRelease() {
  try {
    const response = await fetch(API, {
      headers: { Accept: "application/vnd.github+json" },
      cache: "no-store"
    });
    if (response.status === 404) {
      showNoRelease("The latest version and its changes will appear here after the first official release is published.");
      return;
    }
    if (!response.ok) throw new Error(`GitHub returned ${response.status}`);

    const release = await response.json();
    const assets = (release.assets || []).filter((asset) => /\.apk$/i.test(asset.name));
    const version = release.tag_name || release.name || "Latest release";

    $("hero-release").textContent = `FN LAUNCHER · ${version.toUpperCase()}`;
    $("release-version").textContent = version;
    $("release-name").textContent = release.name || `FN Launcher ${version}`;
    $("release-date").textContent = `PUBLISHED ${formatDate(release.published_at).toUpperCase()}`;
    $("release-body").textContent = (release.body || "No release notes were added for this version.").trim();
    $("release-link").href = release.html_url || RELEASES;
    $("download-version").textContent = `LATEST RELEASE · ${version}`;
    $("download-info").textContent = assets.length
      ? `${assets.length} official APK file(s) are attached to this release. Choose the correct APK below.`
      : "This release does not include an APK attachment yet. Open the release page for details.";

    const list = $("asset-list");
    list.replaceChildren();
    if (assets.length) {
      assets.forEach((asset) => list.append(makeAssetRow(asset)));
      $("hero-download").href = assets[0].browser_download_url;
      $("download-button").href = assets[0].browser_download_url;
      $("download-button").textContent = "Download latest APK ↗";
      $("hero-download").target = "_blank";
      $("download-button").target = "_blank";
    } else {
      const empty = document.createElement("div");
      empty.className = "asset-empty";
      empty.textContent = "No APK is attached to this release yet. Open the release page to check available files.";
      list.append(empty);
      $("hero-download").href = release.html_url || RELEASES;
      $("download-button").href = release.html_url || RELEASES;
    }
  } catch (error) {
    showNoRelease("We could not load release information from GitHub right now. Please use the official Releases page to check the latest version.");
    $("release-date").textContent = "GITHUB CONNECTION UNAVAILABLE";
    console.error("FN Launcher release lookup failed:", error);
  }
}

loadLatestRelease();