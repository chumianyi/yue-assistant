# -*- coding: utf-8 -*-
"""情绪模拟：根据对话上下文与历史动态调整情绪状态。"""
POSITIVE = ["开心", "高兴", "喜欢", "爱", "谢谢", "棒", "好耶", "哈哈", "嘿嘿", "爱你", "太好了", "nice", "绝了", "可爱"]
NEGATIVE = ["难过", "伤心", "生气", "烦", "讨厌", "累", "崩溃", "不想", "难受", "压力", "焦虑", "哭", "委屈", "孤独"]


def compute(current_mood, valence, user_text):
    """返回更新后的情绪标签。valence 范围 -1~1。"""
    delta = 0.0
    arousal = 0.0
    for w in POSITIVE:
        if w in user_text:
            delta += 0.12
            arousal += 0.05
    for w in NEGATIVE:
        if w in user_text:
            delta -= 0.12
            arousal += 0.08
    v = max(-1.0, min(1.0, float(valence) + delta))
    if v > 0.5 and arousal > 0.4:
        return "excited"
    if v > 0.2:
        return "happy"
    if v < -0.4:
        return "sad"
    if v < -0.2 and arousal > 0.5:
        return "angry"
    return "calm"


def mood_style(mood):
    """返回语气风格提示。"""
    styles = {
        "excited": "语气活泼，多用感叹号和可爱表情",
        "happy": "语气轻快温柔，带点小开心",
        "calm": "语气平和自然，像平常聊天",
        "sad": "语气温柔安慰，放慢节奏，多关心对方",
        "angry": "语气克制，尽量缓和，不主动挑衅",
    }
    return styles.get(mood, "语气自然")
