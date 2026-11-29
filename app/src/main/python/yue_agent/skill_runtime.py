# -*- coding: utf-8 -*-
"""Skill 技能本地运行时：在本地 Python 解释器中解析执行用户脚本，无远端服务器参与。"""
import json
import traceback


def run_script(script, entry_point, params):
    """在受限本地命名空间内执行脚本并调用入口函数，返回字符串结果。"""
    local_scope = {"__builtins__": __builtins__}
    try:
        exec(compile(script, "<yue_skill>", "exec"), local_scope)
        func = local_scope.get(entry_point)
        if func is None or not callable(func):
            return "技能入口函数不存在：" + str(entry_point)
        try:
            arg = json.loads(params) if params else {}
        except Exception:
            arg = params
        result = func(arg)
        if isinstance(result, (dict, list)):
            return json.dumps(result, ensure_ascii=False)
        return str(result) if result is not None else ""
    except Exception:
        return "技能执行异常：" + traceback.format_exc()
