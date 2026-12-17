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
    .replace(/&#(\\d+);/g, (_, n) => String.fromCharCode(Number(n)))
    .replace(/&#x([0-9a-f]+);/gi, (_, n) => String.fromCharCode(parseInt(n, 16)));
}

function plainText(html) {
  return decodeHtml(String(html || "")
    .replace(/<script[\\s\\S]*?<\\/script>/gi, " ")
    .replace(/<style[\\s\\S]*?<\\/style>/gi, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/\\s+/g, " "))
    .trim();
}

function absoluteUrl(href) {
  if (!href) return null;
  if (href.startsWith("https://") || href.startsWith("http://")) {
    try {
      const parsed = new URL(href);
      return parsed.hostname === "downloads.khinsider.com" ? parsed.href : null;
    } catch (_) { return null; }
  }
  if (!href.startsWith("/game-soundtracks/album/")) return null;
  return BASE + href.split("#")[0];
}

function albumSlug(url) {
  return url.substring(url.lastIndexOf("/") + 1).split("?")[0];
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
  const anchorPattern = /<a\\b[^>]*href=["']([^"']*\\/game-soundtracks\\/album\\/[^"'#?]+)["'][^>]*>([\\s\\S]*?)<\\/a>/gi;
  let match;

  while ((match = anchorPattern.exec(html)) !== null && results.length < 40) {
    const url = absoluteUrl(decodeHtml(match[1]));
    const name = plainText(match[2]);
    if (!url || !name || seen.has(url)) continue;
    seen.add(url);

    const slug = albumSlug(url);
    results.push({
      id: "khinsider:album:" + slug,
      type: "music",
      name: name,
      description: "Album listing on KHInsider. Open the original page for details.",
      links: [{ name: "Open on KHInsider", category: "website", url: url }]
    });
  }
  return results;
}

function safeAlbumUrl(id) {
  const prefix = "khinsider:album:";
  if (!String(id || "").startsWith(prefix)) return null;
  const slug = String(id).slice(prefix.length);
  if (!/^[a-z0-9][a-z0-9-]*$/i.test(slug)) return null;
  return BASE + "/game-soundtracks/album/" + slug;
}

function parseAlbumTitle(html, fallback) {
  const heading = html.match(/<h1\\b[^>]*>([\\s\\S]*?)<\\/h1>/i);
  if (heading) return plainText(heading[1]);
  const title = html.match(/<title[^>]*>([\\s\\S]*?)<\\/title>/i);
  if (title) return plainText(title[1]).replace(/\\s*[-|].*$/, "").trim();
  return fallback;
}

async function handle(request) {
  if (request.resource === "catalog" && request.type === "music") {
    const query = String((request.extra && request.extra.search) || "").trim();
    if (!query) return { metas: [] };
    try {
      const html = await getPage(SEARCH + encodeURIComponent(query));
      return { metas: parseSearchResults(html) };
    } catch (error) {
      console.error("KHInsider search failed:", error && error.message);
      return { metas: [] };
    }
  }

  if (request.resource === "meta" && request.type === "music") {
    const url = safeAlbumUrl(request.id);
    if (!url) return { meta: null };
    try {
      const html = await getPage(url);
      const name = parseAlbumTitle(html, request.id.slice("khinsider:album:".length));
      return {
        meta: {
          id: request.id,
          type: "music",
          name: name,
          description: "Album information is provided by KHInsider. Track availability and usage terms are shown on the original website.",
          links: [{ name: "View album on KHInsider", category: "website", url: url }]
        }
      };
    } catch (error) {
      console.error("KHInsider album lookup failed:", error && error.message);
      return { meta: null };
    }
  }

  return {};
}

module.exports = { handle };
