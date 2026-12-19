const BASE = "https://downloads.khinsider.com";
const SEARCH = BASE + "/search?search=";

function decodeHtml(value) {
  return String(value || "")
    .replace(/&amp;/gi, "&")
    .replace(/&quot;/gi, '"')
    .replace(/&#39;|&apos;/gi, "'")
    .replace(/&lt;/gi, "<")
    .replace(/&gt;/gi, ">")
    .replace(/&nbsp;/gi, " ")
    .replace(/&#(\d+);/g, (_, n) => String.fromCharCode(Number(n)))
    .replace(/&#x([0-9a-f]+);/gi, (_, n) => String.fromCharCode(parseInt(n, 16)));
}

function plainText(html) {
  return decodeHtml(String(html || "")
    .replace(/<script[\s\S]*?<\/script>/gi, " ")
    .replace(/<style[\s\S]*?<\/style>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/\s+/g, " "))
    .trim();
}

function getAttribute(tag, name) {
  const escaped = name.replace(/[.*+?^\x24{}()|[\]\\]/g, "\\$&");
  const match = String(tag || "").match(new RegExp("\\b" + escaped + "\\s*=\\s*([\"'])([\\s\\S]*?)\\1", "i"));
  return match ? decodeHtml(match[2]).trim() : "";
}

function safeImageUrl(value) {
  if (!value) return null;
  try {
    const url = new URL(value, BASE);
    if (url.protocol !== "https:") return null;
    if (url.hostname !== "downloads.khinsider.com") return null;
    return url.href;
  } catch (_) {
    return null;
  }
}

function absoluteAlbumUrl(href) {
  if (!href) return null;
  try {
    const url = new URL(href, BASE);
    if (url.protocol !== "https:" || url.hostname !== "downloads.khinsider.com") return null;
    if (!url.pathname.startsWith("/game-soundtracks/album/")) return null;
    return BASE + url.pathname;
  } catch (_) {
    return null;
  }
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

function parseSearchResults(html) {
  const results = [];
  const seen = new Set();
  const anchorPattern = /<a\b[^>]*href=["']([^"'#?]*\/game-soundtracks\/album\/[^"'#?]+)["'][^>]*>([\s\S]*?)<\/a>/gi;
  let match;

  while ((match = anchorPattern.exec(html)) !== null && results.length < 40) {
    const url = absoluteAlbumUrl(decodeHtml(match[1]));
    if (!url || seen.has(url)) continue;

    const openingTag = match[0].slice(0, match[0].indexOf(">") + 1);
    const imageMatch = match[2].match(/<img\b[^>]*>/i);
    const imageTag = imageMatch ? imageMatch[0] : "";
    const name = plainText(match[2]) ||
      getAttribute(openingTag, "title") ||
      getAttribute(imageTag, "alt");
    if (!name) continue;

    const imageValue = getAttribute(imageTag, "data-src") ||
      getAttribute(imageTag, "data-original") ||
      getAttribute(imageTag, "src");
    const poster = safeImageUrl(imageValue);

    seen.add(url);
    results.push({
      id: "khinsider:album:" + albumSlug(url),
      type: "music",
      name,
      poster: poster || undefined,
      description: "Video-game soundtrack album · KHInsider",
      links: [{ name: "Open album on KHInsider", category: "website", url }]
    });
  }
  return results;
}

function metaContent(html, property) {
  const tags = html.match(/<meta\b[^>]*>/gi) || [];
  for (const tag of tags) {
    if (getAttribute(tag, "property").toLowerCase() === property.toLowerCase() ||
        getAttribute(tag, "name").toLowerCase() === property.toLowerCase()) {
      return getAttribute(tag, "content");
    }
  }
  return "";
}

function parseAlbumDetails(html, fallback) {
  const heading = html.match(/<h1\b[^>]*>([\s\S]*?)<\/h1>/i);
  const titleTag = html.match(/<title[^>]*>([\s\S]*?)<\/title>/i);
  const title = heading
    ? plainText(heading[1])
    : titleTag
      ? plainText(titleTag[1]).replace(/\s*[-|].*$/, "").trim()
      : fallback;

  const poster = safeImageUrl(metaContent(html, "og:image"));
  const description = metaContent(html, "og:description") ||
    metaContent(html, "description") ||
    "Video-game soundtrack album listed on KHInsider.";

  return { title: title || fallback, poster, description: plainText(description) };
}

async function handle(request) {
  if (request.type !== "music") return {};

  if (request.resource === "catalog") {
    const query = String((request.extra && request.extra.search) || "").trim();
    if (!query) return { metas: [] };
    try {
      const html = await getPage(SEARCH + encodeURIComponent(query));
      return { metas: parseSearchResults(html) };
    } catch (error) {
      console.error("KHInsider search failed:", error && error.message);
      return { metas: [], error: "KHInsider search is temporarily unavailable." };
    }
  }

  if (request.resource === "meta") {
    const url = safeAlbumUrl(request.id);
    if (!url) return { meta: null };
    try {
      const html = await getPage(url);
      const details = parseAlbumDetails(html, request.id.slice("khinsider:album:".length));
      return {
        meta: {
          id: request.id,
          type: "music",
          name: details.title,
          poster: details.poster || undefined,
          description: details.description,
          links: [{ name: "View album on KHInsider", category: "website", url }]
        }
      };
    } catch (error) {
      console.error("KHInsider album lookup failed:", error && error.message);
      return { meta: null };
    }
  }

  if (request.resource === "stream") {
    const url = safeAlbumUrl(request.id);
    if (!url) return { streams: [] };

    // KHInsider remains the playback destination. This add-on does not
    // extract direct file URLs or bypass the source site's access controls.
    return {
      streams: [{
        name: "Play on KHInsider",
        description: "Open the album on KHInsider and use its built-in player.",
        externalUrl: url
      }]
    };
  }

  return {};
}

module.exports = { handle };
