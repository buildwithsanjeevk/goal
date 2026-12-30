from groq import Groq
from sqlalchemy.orm import Session
from app.database.models import ChatSession, Message
from app.core.config import API_KEY, MODEL_NAME

client = Groq(api_key=API_KEY)

def create_chat_session(
        db: Session,
        user_id: int,
        title: str = "New Chat"
):
    new_session = ChatSession(
        user_id=user_id,
        title=title
    )
    db.add(new_session)
    db.commit()
    db.refresh(new_session)
    
    return new_session

def get_user_sessions(
    db: Session, 
    user_id: int
):
    return (
        db.query(ChatSession)
        .filter(ChatSession.user_id == user_id)
        .order_by(ChatSession.id.desc())
        .all() 
    )

def get_session_by_id(
    db: Session, 
    session_id: int,
    user_id: int
):
    return (
        db.query(ChatSession)
        .filter(
            ChatSession.id == session_id, 
            ChatSession.user_id == user_id
        )
        .first()
    )

def delete_chat_session(
    db: Session, 
    session_id: int,
    user_id: int
):
    session = db.query(ChatSession).filter(
                    ChatSession.id == session_id, 
                    ChatSession.user_id == user_id
                ).first()
    if session is None:
        return False
    
    db.delete(session)
    db.commit()
    return True

def save_message(
        db: Session,
        session_id: int,
        role: str,
        content: str
):
    message = Message(
        session_id=session_id,
        role=role,
        content=content
    )

    db.add(message)
    db.commit()
    db.refresh(message)

    return message

def get_session_messages(
    db: Session,
    session_id: int
):
    return (
        db.query(Message)
        .filter(Message.session_id == session_id)
        .order_by(Message.id.asc())
        .all()
    )

def build_llm_messages(history):
    messages = [
        {
            "role": "system",
            "content": "You are a helpful AI assistant. Answer in the user's language."
        }
    ]
    for msg in history:
        messages.append({
            "role": msg.role,
            "content": msg.content
        })

    return messages
    
def generate_ai_response(messages: list):
    response = client.chat.completions.create(
        model=MODEL_NAME,
        messages=messages,
        temperature=0.3,
        max_tokens=1000,

    )
    return response.choices[0].message.content

def get_session_messages_count(
    db: Session,
    session_id: int
):
    return (
        db.query(Message)
        .filter(Message.session_id == session_id)
        .count()
    )
