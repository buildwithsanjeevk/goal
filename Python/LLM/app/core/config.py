import os
from dotenv import load_dotenv

load_dotenv()

JWT_SECRET_KEY = os.getenv("JWT_SECRET_KEY", "your_default_secret_key")
JWT_ALGORITHM = os.getenv("JWT_ALGORITHM", "HS256")

API_KEY = os.getenv("GROQ_API_KEY")
MODEL_NAME = os.getenv("GROQ_MODEL", "openai/gpt-oss-20b")


ACCESS_TOKEN_EXPIRE_MINUTES = int(os.getenv("ACCESS_TOKEN_EXPIRE_MINUTES", 30))

if not JWT_SECRET_KEY or not JWT_ALGORITHM:
    raise ValueError("JWT_SECRET_KEY and JWT_ALGORITHM must be set in the environment variables.")