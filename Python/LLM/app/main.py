from fastapi import FastAPI

from app.database.database import engine, Base
from app.auth.router import router as auth_router
from app.chat.router import router as chat_router

# Create the database tables
Base.metadata.create_all(bind=engine)

app = FastAPI(
    title="Multi User AI Chatbot",
    description="AI Chatbot with Authentication",
    version="1.0.0",
)

app.include_router(auth_router)
app.include_router(chat_router)
@app.get("/")
def home():
    return {
        "message": "AI Chatbot API is running!"
    }
