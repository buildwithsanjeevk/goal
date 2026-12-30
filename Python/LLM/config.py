import os
from dotenv import load_dotenv

load_dotenv()

API_KEY = os.getenv("GROQ_API_KEY")
MODEL_NAME = os.getenv("GROQ_MODEL", "openai/gpt-oss-20b")


SYSTEM_PROMPT = """
You are a helpful AI assistant.
you are an experienced backend developer.
Explain technical concepts in simple English,   with practical examples.

Keep answers clear and easy to understand.
"""