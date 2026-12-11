"""Rule-based analysis of advertisement text. Everything here is measurable; suggestions are general advice."""
import re
from collections import Counter

STOP = set("a an the and or but if of to in on for with at by from as is are was were be been it its this that these those you your we our i my me they their them he she his her not no so than then too very can will just do does did have has had about into over under more most".split())
CTA_PHRASES = ["buy now", "shop now", "order now", "sign up", "register now", "learn more", "get started", "call now", "book now",
               "book a demo", "subscribe", "download", "join now", "try free", "get offer", "claim", "contact us", "visit", "install now",
               "apply now", "get yours", "grab", "start now", "see more", "watch now"]
URGENCY = ["today", "limited", "hurry", "last chance", "ends", "don't miss", "exclusive", "while stocks last", "only", "now"]
OFFER_RE = re.compile(r"(\d+\s?%|\bfree\b|discount|\boff\b|\bsale\b|\boffer\b|\bdeal\b|cashback|\bbogo\b|₹\s?\d+|\$\s?\d+)", re.I)


def _syllables(word):
    return max(1, len(re.findall(r"[aeiouy]+", word.lower())))


def analyze_text(text="", headline=None, cta=None):
    """headline/cta are optional: pass them only when the user supplied those fields separately."""
    full = " ".join(p for p in [headline, text, cta] if p).strip()
    words = re.findall(r"[A-Za-z0-9']+", full)
    sentences = [s for s in re.split(r"[.!?]+", full) if s.strip()]
    n_words, n_sent = len(words), max(1, len(sentences))
    low = full.lower()
    if n_words == 0:
        return dict(word_count=0, observations=[], missing=[], suggestions=["No text was found to analyse."], keywords=[], cta_found=[])

    ease = 206.835 - 1.015 * (n_words / n_sent) - 84.6 * (sum(_syllables(w) for w in words) / n_words)
    ease = round(max(0, min(100, ease)), 1)
    counts = Counter(w.lower() for w in words if w.lower() not in STOP and len(w) > 2 and not w.isdigit())
    keywords = [w for w, _ in counts.most_common(8)]
    cta_found = [p for p in CTA_PHRASES if p in low]
    offers = OFFER_RE.findall(full)
    urgency = [u for u in URGENCY if re.search(r"\b" + re.escape(u) + r"\b", low)]
    excl = full.count("!")
    letters = [c for c in full if c.isalpha()]
    caps = round(sum(c.isupper() for c in letters) / len(letters) * 100, 1) if letters else 0

    obs = [dict(label="Word count", value=n_words), dict(label="Average words per sentence", value=round(n_words / n_sent, 1)),
           dict(label="Reading ease (Flesch, 0-100)", value=ease), dict(label="Call-to-action phrases found", value=", ".join(cta_found) or "none"),
           dict(label="Offer or price wording", value="yes" if offers else "none"), dict(label="Urgency wording", value=", ".join(urgency) or "none"),
           dict(label="Exclamation marks", value=excl), dict(label="Uppercase letters (%)", value=caps)]
    missing, tips = [], []
    if headline is not None:
        hw = len(re.findall(r"[A-Za-z0-9']+", headline))
        obs.append(dict(label="Headline length (words)", value=hw))
        if hw == 0: missing.append("headline")
        elif hw > 12: tips.append("Headline is long. Shorter headlines (about 5-10 words) are usually easier to scan.")
        elif hw < 3: tips.append("Headline is very short. Consider adding the main benefit.")
    if not cta_found and not (cta and cta.strip()): missing.append("call to action"); tips.append("Add a clear call to action such as 'Shop now' or 'Learn more'.")
    if not offers: missing.append("offer or price"); tips.append("Mention an offer, price or concrete benefit if you have one.")
    if not urgency: tips.append("Consider whether a deadline or limited-time note fits this campaign.")
    if ease < 50: tips.append("Text is fairly hard to read. Try shorter sentences and simpler words.")
    if excl > 2: tips.append("Several exclamation marks can look spammy. Consider using fewer.")
    if caps > 40: tips.append("A lot of uppercase text can reduce readability.")
    return dict(word_count=n_words, reading_ease=ease, keywords=keywords, cta_found=cta_found, has_offer=bool(offers),
                observations=obs, missing=missing, suggestions=tips)
