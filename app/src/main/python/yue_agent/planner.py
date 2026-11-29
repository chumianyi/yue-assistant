# -*- coding: utf-8 -*-
"""任务规划：把复杂需求拆解为多步子任务。纯本地规则 + 结构化输出。"""
import json
import re

CONNECTORS = r"(然后|接着|之后|再|第一步|第二步|第三步|首先|其次|最后|,|，|;|；|。|、)"


def plan_steps(goal):
    """返回 JSON 字符串数组，供 Kotlin 层解析为 TaskStepEntity。"""
    segments = [s.strip() for s in re.split(CONNECTORS, goal) if s and s.strip()]
    # 过滤掉纯连接词
    segments = [s for s in segments if s not in ("然后", "接着", "之后", "再", "第一步", "第二步", "第三步", "首先", "其次", "最后")]
    if len(segments) < 2:
        segments = [
            "理解需求：" + goal[:40],
            "准备所需信息与工具",
            "执行并产出结果",
            "向用户反馈完成情况",
        ]
    # 去重
    seen = set()
    unique = []
    for s in segments:
        if s not in seen:
            seen.add(s)
            unique.append(s)
    return json.dumps(unique, ensure_ascii=False)


def estimate_complexity(goal):
    """估算需求复杂度，返回 1-5 级。"""
    score = 1
    if len(goal) > 50:
        score += 1
    if len(re.findall(CONNECTORS, goal)) >= 3:
        score += 1
    if any(k in goal for k in ("并且", "同时", "还要", "另外")):
        score += 1
    if any(k in goal for k in ("计划", "方案", "安排", "规划")):
        score += 1
    return min(score, 5)
