const BASE = "https://downloads.khinsider.com";
const SEARCH = BASE + "/search?search=";

function decodeHtml(value) {
  return String(value || "")
    .replace(/&amp;/gi, "&").replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'").replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">").replace(/&nbsp;/gi, " ")
    .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(Number(n)))
    .replace(/&#x([0-9a-f]+);/gi, (_, n) => String.fromCharCode(parseInt(n, 16)));
}

function plainText(html) {
  return decodeHtml(String(html || "")
    .replace(/<script[\s\S]*?<\/script>/gi, " ")
    .replace(/<style[\s\S]*?<\/style>/gi, " ")
    .replace(/<[^>]+>/g, " ").replace(/\s+/g, " ")).trim();
}

function getAttribute(tag, name) {
  const escaped = name.replace(/[.*+?^\x24{}()|[\]\\]/g, "\\$&");
  const match = String(tag || "").match(new RegExp("\\b" + escaped + "\\s*=\\s*([\"'])([\\s\\S]*?)\\1", "i"));
  return match ? decodeHtml(match[2]).trim() : "";
}

function safeSiteUrl(value, requiredPrefix) {
  if (!value) return null;
  try {
    const url = new URL(value, BASE);
    if (url.protocol !== "https:" || url.hostname !== "downloads.khinsider.com") return null;
    if (requiredPrefix && !url.pathname.startsWith(requiredPrefix)) return null;
    return url.href;
  } catch (_) { return null; }
}

function safeImageUrl(value) {
  return safeSiteUrl(value, null);
}

function albumSlug(url) {
  return url.substring(url.lastIndexOf("/") + 1).split("?")[0];
}

function safeAlbumUrl(id) {
  const prefix = "khinsider:album:";
  if (!String(id || "").startsWith(prefix)) return null;
  const slug = String(id).slice(prefix.length);
  if (!/^[a-z0-9][a-z0-9_-]*$/i.test(slug)) return null;
  return BASE + "/game-soundtracks/album/" + slug;
}

async function getPage(url) {
  const response = await fetch(url, {
    method: "GET",
    headers: { "Accept": "text/html,application/xhtml+xml" }
  });
  if (!response.ok) throw new Error("KHInsider returned HTTP " + response.status);
  return await response.text();
}

function metaContent(html, property) {
  for (const tag of html.match(/<meta\b[^>]*>/gi) || []) {
    if (getAttribute(tag, "property").toLowerCase() === property.toLowerCase() ||
        getAttribute(tag, "name").toLowerCase() === property.toLowerCase()) {
      return getAttribute(tag, "content");
    }
  }
  return "";
}

function parseSearchResults(html) {
  const results = [], seen = new Set();
  const pattern = /<a\b[^>]*href=["']([^"'#?]*\/game-soundtracks\/album\/[^"'#?]+)["'][^>]*>([\s\S]*?)<\/a>/gi;
  let match;
  while ((match = pattern.exec(html)) !== null && results.length < 40) {
    const url = safeSiteUrl(decodeHtml(match[1]), "/game-soundtracks/album/");
    if (!url || seen.has(url)) continue;
    const opening = match[0].slice(0, match[0].indexOf(">") + 1);
    const image = (match[2].match(/<img\b[^>]*>/i) || [""])[0];
    const name = plainText(match[2]) || getAttribute(opening, "title") || getAttribute(image, "alt");
    if (!name) continue;
    const poster = safeImageUrl(getAttribute(image, "data-src") ||
      getAttribute(image, "data-original") || getAttribute(image, "src"));
    seen.add(url);
    results.push({
      id: "khinsider:album:" + albumSlug(url), type: "music", name,
      poster: poster || undefined,
      description: "Video-game soundtrack album · KHInsider",
      links: [{ name: "Open album on KHInsider", category: "website", url }]
    });
  }
  return results;
}

function firstTextAfter(html, label) {
  const escaped = label.replace(/[.*+?^\x24{}()|[\]\\]/g, "\\$&");
  const match = html.match(new RegExp(escaped + "\\s*:?\\s*(?:<b>)?([\\s\\S]*?)(?:<\\/b>|<br\\s*\\/?\\s*>|<\\/p>|<\\/td>)", "i"));
  return match ? plainText(match[1]) : "";
}

function safeAudioUrl(value) {
  if (!value) return null;
  try {
    const url = new URL(value, BASE);
    const host = url.hostname.toLowerCase();
    const allowedHost = host === "vgmtreasurechest.com" || host.endsWith(".vgmtreasurechest.com");
    const extension = url.pathname.toLowerCase().match(/\.(mp3|ogg|oga|flac|wav|m4a|aac)$/);
    return url.protocol === "https:" && allowedHost && extension ? url.href : null;
  } catch (_) { return null; }
}

function extractAudioUrl(html) {
  const candidates = [];
  for (const tag of html.match(/<(?:audio|source)\b[^>]*>/gi) || []) {
    candidates.push(getAttribute(tag, "src"));
  }
  for (const tag of html.match(/<a\b[^>]*>/gi) || []) {
    const href = getAttribute(tag, "href");
    if (/\.(mp3|ogg|oga|flac|wav|m4a|aac)(?:[?#]|$)/i.test(href)) candidates.push(href);
  }
  for (const candidate of candidates) {
    const safe = safeAudioUrl(candidate);
    if (safe) return safe;
  }
  return null;
}

function parseTracks(html, albumUrl) {
  const tracks = [];
  const tables = html.match(/<table\\b[^>]*>[\\s\\S]*?<\\/table>/gi) || [];
  const table = tables.find(value =>
    /\\bid=["']songlist["']/i.test(value.slice(0, value.indexOf(">"))) ||
    /playlistDownloadSong|album-track-number|songlist_header/i.test(value)
  );
  if (!table) return tracks;

  const albumPath = new URL(albumUrl).pathname.replace(/\\/$/, "") + "/";
  const rows = table.match(/<tr\\b[\\s\\S]*?<\\/tr>/gi) || [];
  const seen = new Set();

  for (const row of rows) {
    // Inspect every link: rows can contain title, duration, file-size and
    // download-control anchors, so the first anchor is not always the song.
    const anchors = row.match(/<a\\b[^>]*>[\\s\\S]*?<\\/a>/gi) || [];
    let selected = null;
    for (const tag of anchors) {
      const url = safeSiteUrl(getAttribute(tag, "href"), albumPath);
      const title = plainText(tag.replace(/^<a\\b[^>]*>/i, "").replace(/<\\/a>$/i, ""));
      if (url && title && !/^get_app|download$/i.test(title)) {
        selected = { url, title };
        break;
      }
    }
    if (!selected || seen.has(selected.url)) continue;

    const disc = plainText((row.match(/<td[^>]*class=["'][^"']*album-disc-number[^"']*["'][^>]*>([\\s\\S]*?)<\\/td>/i) || [,""])[1]);
    const track = plainText((row.match(/<td[^>]*class=["'][^"']*album-track-number[^"']*["'][^>]*>([\\s\\S]*?)<\\/td>/i) || [,""])[1]);
    const duration = plainText((row.match(/<td[^>]*class=["'][^"']*album-track-duration[^"']*["'][^>]*>([\\s\\S]*?)<\\/td>/i) || [,""])[1]);
    tracks.push({
      name: selected.title,
      disc: disc || undefined,
      track: track || undefined,
      duration: duration || undefined,
      url: selected.url
    });
    seen.add(selected.url);
  }
  return tracks;
}

function parseAlbum(html, fallback, albumUrl) {
  const heading = html.match(/<div\b[^>]*id=["']pageContent["'][^>]*>[\s\S]*?<h2\b[^>]*>([\s\S]*?)<\/h2>/i) ||
    html.match(/<h1\b[^>]*>([\s\S]*?)<\/h1>/i);
  const titleTag = html.match(/<title[^>]*>([\s\S]*?)<\/title>/i);
  const title = heading ? plainText(heading[1]) :
    titleTag ? plainText(titleTag[1]).replace(/\s*[-|].*$/, "").trim() : fallback;
  const platformsMatch = html.match(/Platforms:\s*([\s\S]*?)(?:<\/p>|<br)/i);
  const platforms = platformsMatch ? plainText(platformsMatch[1]) : "";
  const year = firstTextAfter(html, "Year");
  const developers = firstTextAfter(html, "Developed by");
  const publishers = firstTextAfter(html, "Published by");
  const fileCount = firstTextAfter(html, "Number of Files");
  const descriptionHeading = html.match(/<h2[^>]*>\s*Description\s*<\/h2>([\s\S]*?)(?:<h2|$)/i);
  const description = descriptionHeading ? plainText(descriptionHeading[1]) :
    plainText(metaContent(html, "og:description") || metaContent(html, "description"));
  const imageBlock = html.match(/<div\b[^>]*class=["'][^"']*albumImage[^"']*["'][^>]*>([\s\S]*?)<\/div>/i);
  const imageAnchor = imageBlock && imageBlock[1].match(/<a\b[^>]*href=["']([^"']+)["']/i);
  const imageTag = imageBlock && imageBlock[1].match(/<img\b[^>]*>/i);
  const poster = safeImageUrl((imageTag && (getAttribute(imageTag[0], "src") ||
    getAttribute(imageTag[0], "data-src"))) || (imageAnchor && imageAnchor[1]) || metaContent(html, "og:image"));
  return { title: title || fallback, poster, description, platforms, year, developers,
    publishers, fileCount, tracks: parseTracks(html, albumUrl) };
}

async function handle(request) {
  if (request.type !== "music") return {};
  if (request.resource === "catalog") {
    const query = String((request.extra && request.extra.search) || "").trim();
    if (!query) return { metas: [] };
    try { return { metas: parseSearchResults(await getPage(SEARCH + encodeURIComponent(query))) }; }
    catch (error) {
      console.error("KHInsider search failed:", error && error.message);
      return { metas: [], error: "KHInsider search is temporarily unavailable." };
    }
  }
  if (request.resource === "meta") {
    const url = safeAlbumUrl(request.id);
    if (!url) return { meta: null };
    try {
      const html = await getPage(url);
      if (/account-control-panel account-error|No such album/i.test(html)) return { meta: null };
      const data = parseAlbum(html, request.id.slice("khinsider:album:".length), url);
      const info = [data.platforms && "Platforms: " + data.platforms,
        data.year && "Year: " + data.year, data.developers && "Developer: " + data.developers,
        data.publishers && "Publisher: " + data.publishers,
        data.fileCount && "Files: " + data.fileCount].filter(Boolean).join(" · ");
      const links = [{ name: "View album on KHInsider", category: "website", url }];
      for (const track of data.tracks) links.push({
        name: (track.disc ? "Disc " + track.disc + " · " : "") +
          (track.track ? track.track + " · " : "") + track.name +
          (track.duration ? " (" + track.duration + ")" : ""),
        category: "website", url: track.url
      });
      return { meta: { id: request.id, type: "music", name: data.title,
        poster: data.poster || undefined,
        description: [info, data.description].filter(Boolean).join("\n\n") ||
          "Video-game soundtrack album listed on KHInsider.",
        links } };
    } catch (error) {
      console.error("KHInsider album lookup failed:", error && error.message);
      return { meta: null };
    }
  }
  if (request.resource === "stream") {
    const albumUrl = safeAlbumUrl(request.id);
    if (!albumUrl) return { streams: [] };
    try {
      const albumHtml = await getPage(albumUrl);
      const tracks = parseTracks(albumHtml, albumUrl);
      const streams = [];
      for (const track of tracks) {
        try {
          const trackHtml = await getPage(track.url);
          const audioUrl = extractAudioUrl(trackHtml);
          if (audioUrl) streams.push({
            name: track.name,
            title: track.name,
            description: [track.disc && "Disc " + track.disc, track.track && "Track " + track.track,
              track.duration].filter(Boolean).join(" · "),
            url: audioUrl
          });
        } catch (error) {
          console.error("KHInsider track lookup failed:", error && error.message);
        }
      }
      return { streams };
    } catch (error) {
      console.error("KHInsider stream lookup failed:", error && error.message);
      return { streams: [] };
    }
  }
  return {};
}

module.exports = { handle };
