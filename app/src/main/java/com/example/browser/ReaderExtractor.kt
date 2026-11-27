package com.example.browser

import org.json.JSONArray
import org.json.JSONObject

sealed class ReaderBlock {
    data class Heading(val level: Int, val text: String) : ReaderBlock()
    data class Paragraph(val text: String) : ReaderBlock()
    data class Quote(val text: String) : ReaderBlock()
}

data class ReaderArticle(
    val url: String,
    val title: String,
    val domain: String,
    val byline: String,
    val excerpt: String,
    val blocks: List<ReaderBlock>,
    val plainText: String,
    val wordCount: Int,
    val readingTimeMinutes: Int
)

object ReaderExtractor {

    const val EXTRACTION_SCRIPT: String = """
        (function() {
            try {
                var title = '';
                var ogTitle = document.querySelector('meta[property="og:title"]');
                if (ogTitle && ogTitle.content) title = ogTitle.content.trim();
                if (!title) {
                    var h1 = document.querySelector('h1');
                    if (h1 && h1.innerText) title = h1.innerText.trim();
                }
                if (!title) title = document.title || window.location.hostname;

                var byline = '';
                var authorMeta = document.querySelector('meta[name="author"], meta[property="article:author"]');
                if (authorMeta && authorMeta.content) byline = authorMeta.content.trim();
                if (!byline) {
                    var siteMeta = document.querySelector('meta[property="og:site_name"]');
                    if (siteMeta && siteMeta.content) byline = siteMeta.content.trim();
                }

                var root = document.querySelector('article')
                    || document.querySelector('[role="main"]')
                    || document.querySelector('main')
                    || document.body;

                var clone = root.cloneNode(true);
                var removeSelectors = [
                    'script', 'style', 'noscript', 'nav', 'header', 'footer',
                    'aside', 'form', 'button', 'input', 'iframe', 'svg',
                    '[role="navigation"]', '[role="banner"]', '[role="complementary"]',
                    '.ad', '.ads', '.advertisement', '.sidebar', '.comments', '.social-share'
                ];
                removeSelectors.forEach(function(sel) {
                    clone.querySelectorAll(sel).forEach(function(el) { el.remove(); });
                });

                var blocks = [];
                var seen = {};
                var nodes = clone.querySelectorAll('h1, h2, h3, h4, p, blockquote, li');
                nodes.forEach(function(node) {
                    var text = (node.innerText || node.textContent || '').replace(/\s+/g, ' ').trim();
                    if (!text || text.length < 20) return;
                    if (seen[text]) return;
                    seen[text] = true;

                    var tag = node.tagName.toLowerCase();
                    if (tag === 'h1' || tag === 'h2' || tag === 'h3' || tag === 'h4') {
                        if (text === title) return;
                        blocks.push({ type: 'heading', level: parseInt(tag.substring(1), 10), text: text });
                    } else if (tag === 'blockquote') {
                        blocks.push({ type: 'quote', level: 0, text: text });
                    } else if (tag === 'li') {
                        blocks.push({ type: 'paragraph', level: 0, text: '• ' + text });
                    } else {
                        blocks.push({ type: 'paragraph', level: 0, text: text });
                    }
                });

                if (blocks.length === 0) {
                    var fallbackText = (clone.innerText || '').trim();
                    fallbackText.split(/\n+/).forEach(function(line) {
                        var cleaned = line.replace(/\s+/g, ' ').trim();
                        if (cleaned.length >= 25 && !seen[cleaned]) {
                            seen[cleaned] = true;
                            blocks.push({ type: 'paragraph', level: 0, text: cleaned });
                        }
                    });
                }

                return JSON.stringify({
                    title: title,
                    byline: byline,
                    blocks: blocks.slice(0, 220)
                });
            } catch (e) {
                return JSON.stringify({ error: String(e) });
            }
        })();
    """

    fun parseExtractedJson(
        rawJsonResult: String?,
        url: String,
        fallbackTitle: String
    ): ReaderArticle? {
        if (rawJsonResult.isNullOrBlank() || rawJsonResult == "null") return null
        return try {
            // evaluateJavascript returns a JSON-encoded string literal
            val unescaped = if (rawJsonResult.startsWith("\"")) {
                org.json.JSONTokener(rawJsonResult).nextValue() as? String ?: return null
            } else {
                rawJsonResult
            }
            val root = JSONObject(unescaped)
            if (root.has("error")) return null

            val title = root.optString("title").ifBlank { fallbackTitle.ifBlank { UrlUtils.extractDomain(url) } }
            val byline = root.optString("byline")
            val jsonBlocks = root.optJSONArray("blocks") ?: JSONArray()
            val blocks = parseBlocks(jsonBlocks)
            if (blocks.isEmpty()) return null

            val plainText = blocks.joinToString("\n\n") { block ->
                when (block) {
                    is ReaderBlock.Heading -> block.text
                    is ReaderBlock.Paragraph -> block.text
                    is ReaderBlock.Quote -> "\"${block.text}\""
                }
            }
            val wordCount = plainText.split(Regex("\\s+")).count { it.isNotBlank() }
            val readingMinutes = (wordCount / 200).coerceAtLeast(1)
            val excerpt = blocks.firstOrNull { it is ReaderBlock.Paragraph }
                ?.let { (it as ReaderBlock.Paragraph).text.take(150) }
                ?: plainText.take(150)

            ReaderArticle(
                url = url,
                title = title,
                domain = UrlUtils.extractDomain(url),
                byline = byline,
                excerpt = excerpt,
                blocks = blocks,
                plainText = plainText,
                wordCount = wordCount,
                readingTimeMinutes = readingMinutes
            )
        } catch (_: Exception) {
            null
        }
    }

    fun serializeBlocks(blocks: List<ReaderBlock>): String {
        val arr = JSONArray()
        for (block in blocks) {
            val obj = JSONObject()
            when (block) {
                is ReaderBlock.Heading -> {
                    obj.put("type", "heading")
                    obj.put("level", block.level)
                    obj.put("text", block.text)
                }
                is ReaderBlock.Paragraph -> {
                    obj.put("type", "paragraph")
                    obj.put("level", 0)
                    obj.put("text", block.text)
                }
                is ReaderBlock.Quote -> {
                    obj.put("type", "quote")
                    obj.put("level", 0)
                    obj.put("text", block.text)
                }
            }
            arr.put(obj)
        }
        return arr.toString()
    }

    fun deserializeBlocks(json: String): List<ReaderBlock> {
        return try {
            parseBlocks(JSONArray(json))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseBlocks(arr: JSONArray): List<ReaderBlock> {
        val result = ArrayList<ReaderBlock>(arr.length())
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val text = item.optString("text").trim()
            if (text.isEmpty()) continue
            when (item.optString("type")) {
                "heading" -> result.add(ReaderBlock.Heading(item.optInt("level", 2), text))
                "quote" -> result.add(ReaderBlock.Quote(text))
                else -> result.add(ReaderBlock.Paragraph(text))
            }
        }
        return result
    }
}
