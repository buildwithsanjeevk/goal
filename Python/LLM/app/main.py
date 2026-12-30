from fastapi import FastAPI

app = FastAPI(
    title="Multi User AI Chatbot",
    description="AI Chatbot with Authentication",
    version="1.0.0"
)

@app.get("/")
def home():
    return {
        "message":"AI Chatbot is running"
    }

@app.get("/")
def home():
    return {
        "message": "AI Chatbot API is running!"
    }


@app.get("/health")
def health_check():
    return {
        "status": "healthy"
    }