"""Offline model of the case. No Android APIs, addresses or phone numbers."""
from collections import Counter


def classify(cards, titles, sources, has_rule=False):
    if len(set(cards)) < 2:
        return "already grouped"
    if len(set(titles)) < 2:
        return "no conflicting title"
    counts = Counter(sources)
    if has_rule or counts["Google"] != 1 or counts["WhatsApp"] != 1:
        return "hold"
    if len(set(cards)) != 2 or set(sources) - {"Google", "WhatsApp", "Meet", "Telegram"}:
        return "hold"
    return "review"


if __name__ == "__main__":
    for stage, cards, titles in (
        ("Before", "ABAB", ["preferred", "alternate"] * 2),
        ("After", "AAAA", ["preferred"] * 4),
        ("Leave alone", "AB", ["preferred"] * 2),
    ):
        decision = classify(cards, titles, ["Google", "WhatsApp"])
        print(f"{stage:12} {len(set(cards))} card(s), {len(set(titles))} title(s) -> {decision}")
