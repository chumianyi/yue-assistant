# -*- coding: utf-8 -*-
"""变量记忆抽取：偏好、习惯、忌口、作息、爱好、宠物等碎片信息。"""
import json
import re

PATTERNS = {
    "忌口": r"(?:不吃|忌口|过敏|不能吃)([^，。！？\s]{1,12})",
    "爱好": r"(?:喜欢|爱好|爱)([^，。！？\s]{1,12})",
    "作息": r"(?:每天|通常|一般)([^，。！？\s]{1,12})(?:起床|睡觉|睡|起)",
    "习惯": r"(?:我习惯|我一般|我经常)([^，。！？\s]{1,15})",
    "城市": r"(?:我在|我住在)([^，。！？\s]{2,8})(?:市|城)",
    "职业": r"(?:我是|我做)([^，。！？\s]{2,10})(?:工作|职业|程序员|老师|学生|医生|设计)",
    "宠物": r"(?:我养|我家有)([^，。！？\s]{1,10})(?:猫|狗|宠物)",
}


def extract(text):
    """返回 JSON 数组，元素为 {"key","value","category"}。"""
    results = []
    for category, pattern in PATTERNS.items():
        for m in re.finditer(pattern, text):
            value = m.group(1).strip()
            if value and len(value) <= 30:
                results.append({
                    "key": category + "_" + str(abs(hash(value)) % 100000),
                    "value": value,
                    "category": category,
                })
    return json.dumps(results, ensure_ascii=False)
