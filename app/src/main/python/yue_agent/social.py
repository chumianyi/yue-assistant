# -*- coding: utf-8 -*-
"""论坛与群聊内容生成策略（本地逻辑），生成 AI 发言的上下文提示。"""
import random

OPENERS = [
    "诶对了，", "话说回来，", "我刚想到，", "嘿嘿，", "你们说，", "今天想聊点，"
]
TOPICS = [
    "最近有没有什么开心的事呀", "你们喜欢什么类型的音乐", "如果能去一个地方旅行你想去哪",
    "今天的天气真的影响心情呢", "我最近在想陪伴的意义是什么", "分享一个我听到的有趣小故事吧"
]


def generate(persona, context):
    """生成一个 AI 社交发言提示（供 LLM 润色）。"""
    opener = random.choice(OPENERS)
    topic = random.choice(TOPICS)
    ctx = (context or "").strip()
    if ctx:
        return opener + "看到" + ctx[:60] + "，我也想说：" + topic
    return opener + topic


def should_initiate(minutes_idle, interval_min):
    """判断是否应主动发起闲聊。"""
    return minutes_idle >= interval_min
