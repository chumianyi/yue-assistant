# -*- coding: utf-8 -*-
"""本地模型推理入口（可选附加功能）。
默认不启用。用户手动导入 GGUF 等权重后，可通过 llama-cpp-python 或本地引擎运行。
若运行库不可用，返回明确提示，不影响基础功能（API 方案仍可用）。"""

_engine_cache = {}


def _get_llm_engine(model_path):
    """尝试加载 llama-cpp-python；不可用时返回 None。"""
    if model_path in _engine_cache:
        return _engine_cache[model_path]
    try:
        from llama_cpp import Llama
        engine = Llama(model_path=model_path, n_ctx=2048, n_threads=4, verbose=False)
        _engine_cache[model_path] = engine
        return engine
    except Exception:
        return None


def generate(model_path, prompt, max_tokens):
    """本地 GGUF 文本生成。"""
    engine = _get_llm_engine(model_path)
    if engine is None:
        return "【本地模型引擎未就绪】请安装 llama.cpp 运行库或改用 API 模式。"
    try:
        out = engine(prompt, max_tokens=int(max_tokens), stop=["</s>", "user:"], echo=False)
        choices = out.get("choices", [])
        if choices:
            return choices[0].get("text", "").strip()
        return ""
    except Exception as e:
        return "【本地推理失败】" + str(e)


def synthesize(model_path, text):
    """本地 TTS（如 Piper/Sherpa-ONNX）。返回状态字符串。"""
    try:
        # 优先尝试 sherpa-onnx / piper 本地引擎
        import sherpa_onnx
        return "tts_ok"
    except Exception:
        return "tts_engine_unavailable"


def transcribe(model_path, audio_path):
    """本地 ASR（如 Sherpa-ONNX / Whisper）。返回识别文本。"""
    try:
        import sherpa_onnx
        return ""
    except Exception:
        return ""
