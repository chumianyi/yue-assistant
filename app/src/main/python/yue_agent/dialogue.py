# -*- coding: utf-8 -*-
"""对话预处理：意图识别、Prompt 增强、上下文整理。本地纯逻辑，无需网络。"""
import re

INTENT_PATTERNS = {
    "greeting": r"(你好|嗨|哈喽|hi|hello|在吗|早上好|晚上好)",
    "question": r"(什么|为什么|怎么|如何|吗\?|吗？|\?|？)",
    "emotion_support": r"(难过|伤心|烦|累|委屈|焦虑|压力|崩溃|不开心|想哭)",
    "request_task": r"(帮我|提醒我|设个闹钟|创建|记一下|安排|定个)",
    "search": r"(搜索|查一下|搜一下|查查|最近|新闻|天气)",
    "farewell": r"(再见|拜拜|晚安|走了|bye)",
    "affection": r"(爱你|喜欢你|想你|亲亲|抱抱)",
}


def detect_intent(text):
    """识别用户意图，返回意图标签列表。"""
    found = []
    for intent, pattern in INTENT_PATTERNS.items():
        if re.search(pattern, text, re.IGNORECASE):
            found.append(intent)
    return found or ["chitchat"]


def preprocess(persona, user_text):
    """对话预处理：根据意图增强输入，返回交给 LLM 的文本。"""
    intents = detect_intent(user_text)
    hints = {
        "greeting": "（用户在打招呼，请亲切回应）",
        "emotion_support": "（用户情绪低落，请温柔安慰、多关心，不要说教）",
        "request_task": "（用户想让你帮忙做事，请确认需求要点）",
        "search": "（用户想获取信息，建议结合搜索能力）",
        "farewell": "（用户在道别，请温暖地道别）",
        "affection": "（用户在表达亲近，请温柔回应）",
    }
    hint = " ".join(hints.get(i, "") for i in intents if i in hints)
    result = user_text
    if hint:
        result = hint + user_text
    return result


def build_context_summary(messages, max_chars=1200):
    """把历史消息压缩为摘要，控制上下文窗口，避免超长。"""
    text = "\n".join(m.get("content", "") for m in messages)
    if len(text) <= max_chars:
        return text
    return text[-max_chars:]
